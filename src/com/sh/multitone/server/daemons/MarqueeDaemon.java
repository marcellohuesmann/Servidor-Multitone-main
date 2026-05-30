package com.sh.multitone.server.daemons;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.text.Normalizer;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.data.ModelData;
import com.sh.multitone.server.util.Config;
import com.sh.multitone.server.util.DbUtils;
import com.sh.multitone.server.util.HexDump;
import com.sh.multitone.server.util.HexDump.Line;
import com.sh.multitone.server.util.Tools;
import com.sh.multitone.shared.MarqueeInterface;
import com.sh.multitone.shared.MarqueeInterface.MarqueeDisplays;

public class MarqueeDaemon implements Runnable {
	private static final Logger LOG = LoggerFactory.getLogger(MarqueeDaemon.class.getName());

	private static MarqueeDaemon instance = null;
	public static MarqueeDaemon createInstance() { return instance == null ? (instance = new MarqueeDaemon()) : null; }
	public static MarqueeDaemon getInstance() { return instance; }
	public static void shutdown() { 
		if (instance == null) return;
		try {
			instance.terminate();
			instance = null;
			LOG.info("Updater thread stopped");
		} catch (InterruptedException e) {
			LOG.error("Shutdown", e);
		}
	}
	private Thread thread;
	private boolean running;
	private ExecutorService executor = Executors.newCachedThreadPool(); 
	private List<MarqueeInterface> marquees = new ArrayList<MarqueeInterface>();
	private static final char[] RESPONSE = {0x03, 0x00, 0x4f, 0x4b, 0x21};
	private static final int UPDATE_INTERVAL = 1000;
	private long lastUpdate = System.currentTimeMillis();
	
	private MarqueeDisplays firstTransition;
	private MarqueeDisplays transition;
	private int connectTimeout;
	private int readTimeout;
	private int refreshInterval;
	private int delay;
	private int speed;
	
	private class PrioritySort implements Comparator<ModelData> { 
	    public int compare(ModelData a, ModelData b) { 
	        Integer p0 = a.get("event_type.priority");
	        Integer p1 = b.get("event_type.priority");
	        return p1.compareTo(p0);
	    } 
	} 

	private MarqueeDaemon() {

		reloadMarquees();
		
		thread = new Thread(this, "MarqueeUpdater");
		thread.setDaemon(true);
		thread.start();
	}

	public void reloadMarquees() {
		synchronized(marquees) {
			marquees.clear();
			
			Connection con = null;
			Statement s = null;
			ResultSet r = null;
			String q = "SELECT * FROM view_marquees";
			try {
				con = Tools.getConnection();
				s = con.createStatement();
				r = s.executeQuery(q);
				LOG.debug(q);
				while (r.next()) {
					MarqueeInterface iface = new MarqueeInterface();
					iface.setIdMarquee(r.getInt("id_marquee"));
					iface.setName(r.getString("marquee"));
					String settings = r.getString("settings");
					String[] args = settings.split(":");
					iface.setAddress(args[0]);
					iface.setPort(Integer.parseInt(args.length == 2 ? args[1] : "44818"));
					iface.setFormat(r.getString("format"));
					iface.setEmptyText(r.getString("empty_text"));
					iface.setEventCategories(r.getString("event_categories"));
					iface.setIdEventCategories(r.getString("id_event_categories"));
					iface.setIdLocations(r.getString("id_beds"));
					iface.setDisplayList(new CopyOnWriteArrayList<byte[]>());
					marquees.add(iface);
				}
				
				updateSettings();
				update();
				
			} catch (Exception e) {
				LOG.error("reloadMarquees", e);			
			} finally {
				DbUtils.closeQuietly(con, s, r);
			}	
		}
	}

	public List<MarqueeInterface> getMonitorData() { return marquees; }

	@Override
	public void run() {
		running = true;
		LOG.info("{} Running", thread.getName());
		try {
			while(running) {
				Thread.sleep(100);
				if (System.currentTimeMillis() - lastUpdate < UPDATE_INTERVAL) continue;
				lastUpdate = System.currentTimeMillis();
				synchronized(marquees) {
					for (MarqueeInterface marquee : marquees) {
						if (marquee.isBusy()) continue;
						marquee.updateCurrentBuffer();
						if (isPending(marquee, refreshInterval)) {
							executor.submit(new PostRequest(marquee));
						}
					}
				}
			}
		} catch (Exception e) {
			LOG.error(thread.getName(), e);
		}
		LOG.warn("{} Finished", thread.getName());
	}
	
	private boolean isPending(MarqueeInterface marquee, int timeout) {
		if (marquee.isBusy()) {
			LOG.debug("[{}]: WAIT (BUSY)", marquee);
			return false;
		} else if (marquee.getCurrentBuffer() == null) {
			LOG.debug("[{}]: WAIT (NOTHING TO UPDATE)", marquee);
			return false;
		} else if (marquee.getLastBuffer() == null) {
			LOG.debug("[{}]: REFRESH (NOT RECENTLY UPDATED)", marquee);
			return true;
		} else if (!Arrays.equals(marquee.getLastBuffer(), marquee.getCurrentBuffer())) {
			LOG.debug("[{}]: REFRESH (NEW BUFFER)", marquee);
			return true;
		} else if (timeout == 0) {
			LOG.trace("[{}]: WAIT (NEVER EXPIRE)", marquee);
			return false;
		} else if (System.currentTimeMillis() - marquee.getLastBufferTime() >= timeout) {
			LOG.debug("[{}]: WAIT (FORCE UPDATE)", marquee);
			marquee.addNewBuffer(updateEvents(marquee, null));
			marquee.updateCurrentBuffer();
			return true;
		} else {
			LOG.trace("[{}]: WAIT (NOT EXPIRED)", marquee);
			return false;
		}
	}


	public void updateSettings() {
		try { firstTransition = MarqueeDisplays.valueOf(Config.get("marquee.first_transition")); } catch (Exception e) { firstTransition = null; }
		try { transition = MarqueeDisplays.valueOf(Config.get("marquee.transition")); } catch (Exception e) { transition = null; }
		try { connectTimeout = Integer.valueOf(Config.get("marquee.connect_timeout") ) * 1000; } catch (Exception e) { connectTimeout = 2000; }
		try { readTimeout = Integer.valueOf(Config.get("marquee.response_timeout") ) * 1000; } catch (Exception e) { connectTimeout = 5000; }
		try { refreshInterval = Integer.valueOf(Config.get("marquee.refresh_interval") ) * 1000; } catch (Exception e) { connectTimeout = 10000; }
		try { delay = Integer.valueOf(Config.get("marquee.delay")) ; } catch (Exception e) { delay = 0; }
		try { speed = Integer.valueOf(Config.get("marquee.speed")) - 1 ; } catch (Exception e) { speed = 0; }
	}
	
	public void update() {
		synchronized(marquees) {
			List<BaseModel> events = EventsDaemon.getInstance().toModelListUnsafe();
			Collections.sort(events, new PrioritySort());
			for (MarqueeInterface marquee : marquees) {
				marquee.addNewBuffer(updateEvents(marquee, events));				
			}
		}
	}

	private class PostRequest implements Callable<Boolean> {
		private MarqueeInterface marquee;
		public PostRequest(MarqueeInterface marquee) { this.marquee = marquee; marquee.setBusy(true); }

		@Override
		public Boolean call() throws Exception {
			byte[] buffer = marquee.getCurrentBuffer();
			for (Line l : HexDump.chunks(0, buffer, 16)) {
				LOG.debug("[{}:{}]: TX {}", marquee.getAddress(), marquee.getPort(), l.getLn(16));
			}
			Socket socket = null;
			try {
				socket = new Socket();
				socket.connect(new InetSocketAddress(marquee.getAddress(), marquee.getPort()), connectTimeout);
				socket.getOutputStream().write(buffer);
				
				BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));				
				socket.setSoTimeout(readTimeout);
				char[] response = new char[5];
				in.read(response);
				if (Arrays.equals(response, RESPONSE)) {
					LOG.trace("[{}] OK: {}", marquee, response);
					marquee.updateResult(buffer);
					marquee.incSent(getStatDate());
					return true;
				} else {
					LOG.error("[{}] Invalid response: {}", marquee, response);
					marquee.incErrors(getStatDate());
					marquee.updateResult(null);
					return false;
				}
			} catch (Exception e) {
				marquee.incErrors(getStatDate());
				marquee.updateResult(null);
				LOG.error("[{}:{}]: ERROR {}", marquee.getAddress(), marquee.getPort(), e.getMessage());
				return false;
			} finally {
				try { socket.close(); } catch (Exception e) { } finally { socket = null; }
			}
		}		
	}
	
	public String getStatDate() { return new SimpleDateFormat("dd/MM/YYYY hh:mm:ss").format(new Date()); }
	public boolean isRunning() { return running; }

	private void terminate() throws InterruptedException { 
		running = false ; 
		thread.join(); 
		if (executor != null) executor.shutdownNow(); 
	}
		
	public MarqueeInterface getMarquee(int id) {
		synchronized(marquees) {
			for (MarqueeInterface e : marquees) {
				if (id == e.getIdMarquee()) return e;
			}
			return null;
		}
	}
	
	private byte[] updateEvents(MarqueeInterface marquee, List<BaseModel> events) {
		if (events == null) {
			events = EventsDaemon.getInstance().toModelListUnsafe();
			Collections.sort(events, new PrioritySort());
		}

		ByteBuffer buffer = ByteBuffer.allocate(0xffff);
		buffer.order(ByteOrder.LITTLE_ENDIAN);
		
		buffer.position(2); // skip size
		buffer.put(MarqueeInterface.MARQUEE_RAM);		
		buffer.put((byte) (MarqueeInterface.MARQUEE_SPEED_BASE + speed));
		List<BaseModel> filtered = new ArrayList<BaseModel>();
		for (BaseModel event : events) {			
			if (!marquee.getIdLocations().isEmpty() && !marquee.getIdLocations().contains(event.get("bed.id_bed"))) {
				continue;
			}
			if (!marquee.getIdEventCategories().isEmpty() && !marquee.getIdEventCategories().contains(event.get("event_type.id_event_category"))) {
				continue;
			}
			
			String message = Tools.getLocationEvent(event.get("bed"), event.get("event_type"), marquee.getFormat());
			// 0123456789012345678
			// dd/MM/yyyy HH:mm:ss
			message = message.replace("$h", event.get("event_date").toString().substring(11, 16));
			if (filtered.isEmpty()) {
				if (firstTransition != null) buffer.put(firstTransition.op);
			} else {
				if (transition != null) buffer.put(transition.op);
			}
			buffer.put(normalizeMessage(message).getBytes());
			for (int i = 0; i < delay; i++) {
				buffer.put(MarqueeInterface.MARQUEE_PAUSE);
			}
			filtered.add(event);
		}
		
		if (filtered.isEmpty()) {
//			if (firstTransition != null) buffer.put(firstTransition.op);
			String message = marquee.getEmptyText() == null ? marquee.getName() : marquee.getEmptyText();
			buffer.put(normalizeMessage(message).getBytes());
		} 
		
		int size = buffer.position() - 2;
		buffer.putShort(0, (short) size);
		
		buffer.flip();
		byte[] data = new byte[buffer.remaining()];
		buffer.get(data);
				
		return data;		
	}
	
	private String normalizeMessage(String message) {
		message = Normalizer.normalize(message, Normalizer.Form.NFD);		
		message = message.replaceAll("\\p{InCombiningDiacriticalMarks}+", "");				
		message = message.replaceAll("[^\\x20-\\x7f]", "");
		
		int blanks = 8;// + message.length() % 8;
		message += new String(new char[blanks]).replace("\0", " ");
		
		return message;
	}
}
