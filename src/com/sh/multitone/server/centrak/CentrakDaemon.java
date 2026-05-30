package com.sh.multitone.server.centrak;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.DatagramChannel;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Future;

import org.mozilla.javascript.Context;
import org.mozilla.javascript.ImporterTopLevel;
import org.mozilla.javascript.ScriptableObject;
import org.mozilla.javascript.tools.shell.Global;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.data.ModelData;
import com.sh.multitone.server.daemons.AlarmsDaemon;
import com.sh.multitone.server.daemons.EventsDaemon;
import com.sh.multitone.server.daemons.InterfacesDaemon;
import com.sh.multitone.server.daemons.TapDaemon;
import com.sh.multitone.server.freeswitch.FreeSwitchController;
import com.sh.multitone.server.handset.HandsetTaskManager;
import com.sh.multitone.server.spectralink.Spectralink;
import com.sh.multitone.server.surgery.SurgicalCenterDaemon;
import com.sh.multitone.server.util.AlarmEmail;
import com.sh.multitone.server.util.Config;
import com.sh.multitone.server.util.DbUtils;
import com.sh.multitone.server.util.HexDump;
import com.sh.multitone.server.util.HexDump.Line;
import com.sh.multitone.server.util.Tools;
import com.sh.multitone.shared.Alarm.AlarmTypes;
import com.sh.multitone.shared.Asset;
import com.sh.multitone.shared.Bed;
import com.sh.multitone.shared.CentrakMonitor;
import com.sh.multitone.shared.CentrakMonitor.MonitorTypes;
import com.sh.multitone.shared.CentrakTag;
import com.sh.multitone.shared.CentrakTag.TagTypes;
import com.sh.multitone.shared.MetaException;
import com.sh.multitone.shared.StaffMember;
import com.sh.multitone.shared.Surgery;

public class CentrakDaemon implements Runnable {
	private static final Logger LOG = LoggerFactory.getLogger(CentrakDaemon.class.getName());

	public interface UDPServerListener {
		public void started();
		public void error(String error);
		public void dataArrival(byte[] buffer);
	}

	public static class SendInfo {
		final byte[] buffer;
		final InetSocketAddress sa;

		public SendInfo(byte[] buffer, String address) throws URISyntaxException {
			this.buffer = buffer;
			URI uri = new URI("my://" + address);
			String host = uri.getHost();
			int port = uri.getPort();
			this.sa = new InetSocketAddress (host, port);
		}
	}

	private static final int POLL_TIMEOUT = 100;
	private static final int BUF_SZ = 2048;

	private List<Future<Void>> pending = new ArrayList<Future<Void>>();
	private boolean running = false;
	private List<SendInfo> immediateSendList = new CopyOnWriteArrayList<SendInfo>();

	private int port;
	private UDPServerListener listener;

	public CentrakDaemon(int port, UDPServerListener listener) {
		this.port = port;
		this.listener = listener;
	}

	@Override
	public void run() {		
		running = true;
		LOG.debug("Thread enter");
		DatagramChannel channel = null;
		Selector selector = null;
		try {		            
			selector = Selector.open();
			channel = DatagramChannel.open();
			InetSocketAddress isa = new InetSocketAddress(port);
			channel.socket().bind(isa);
			channel.configureBlocking(false);
			SelectionKey k = channel.register(selector, SelectionKey.OP_READ);
			// clientKey.attach(new Con());
			listener.started(); 
			while (running) {
				try {
					selector.select(POLL_TIMEOUT);
					Iterator<SelectionKey> selectedKeys = selector.selectedKeys().iterator();
					while (selectedKeys.hasNext()) {
						try {
							SelectionKey key = (SelectionKey) selectedKeys.next();
							selectedKeys.remove();

							if (!key.isValid()) {
								continue;
							}

							if (key.isReadable()) {
								Future<Void> f = read(key);
								if (f != null) pending.add(f); 
							} else if (key.isWritable()) {
								write(key);
							} 
						} catch (Exception e) {
							LOG.error("selector switch", e);
						}
					}
					if (immediateSendList.size() > 0) {
						k.interestOps(SelectionKey.OP_WRITE);
					} else {
						for (Future<Void> f : pending) {
							if (f.isDone()) k.interestOps(SelectionKey.OP_WRITE);
							break;
						}
					}
				} catch (Exception e) {
					LOG.error("main loop", e);
				}
			}
		} catch (Exception e) {
			listener.error(e.getMessage());
			LOG.error("Fatal", e);
		} finally {
			try { selector.close(); } catch (Exception e) { }
			try { channel.socket().close(); } catch (Exception e) { }
		}

		LOG.debug("Thread exit");
		running = false;
	}

	public void terminate() {running = false;}

	private Future<Void> read(SelectionKey key) throws IOException {
		DatagramChannel chan = (DatagramChannel)key.channel();
		ByteBuffer data = ByteBuffer.allocate(BUF_SZ);
		chan.receive(data);
		byte[] buffer = new byte[data.position()];
		data.flip();
		data.get(buffer,0, buffer.length);

		listener.dataArrival(buffer);

		return null;
	}

	private void write(SelectionKey key) throws IOException {
		DatagramChannel chan = (DatagramChannel)key.channel();

		for (SendInfo si : immediateSendList) {
			write(chan, si);
		}
		immediateSendList.clear();

		Iterator<Future<Void>> it = pending.iterator();
		while (it.hasNext()) {
			Future<Void> f = it.next();
			if (!f.isDone()) continue;					
			try { f.get(); } catch (Exception e) { }
			//			if (cs != null) {
			//				write(chan, cs);
			//			}
			it.remove();
		}
		key.interestOps(SelectionKey.OP_READ);
	}

	private void write(DatagramChannel chan, SendInfo si) throws IOException {
		String address = si.sa.getAddress().getHostAddress();
		ByteBuffer buf = ByteBuffer.wrap(si.buffer);
		for (Line l : HexDump.chunks(0, buf.array(), 16)) {
			LOG.debug("[{}:{}]: TX {}", address, si.sa.getPort(), l.getLn(16));
		}
		chan.send(buf, si.sa);
	}
	/* END UDP SERVER */

	/*
	 * CENTRAK STATIC FUNCTIONS BELOW TODO: CREATE A SEPARATE CLASS
	 */
	public static final int PACKET_TAG = 1;
	public static final int PACKET_MONITOR = 3;	
	public static final int TAG_ID_MASK = 0x400000;
	public static final int MONITOR_ID_MASK = 0xC00000;

	public static class CentrakHeader {
		static final int SIZE = 13;

		final int cycleCounter;
		final byte[] mac;
		final int dataLength;
		final int dataChecksum;
		final int headerChecksum;
		final int calculatedChecksum;
		public CentrakHeader(ByteBuffer buffer) {
			calculatedChecksum = centrakChecksum(buffer.array(), SIZE - 2);
			cycleCounter = buffer.get() & 0xff;
			mac = new byte[6];
			buffer.get(mac);
			dataLength = buffer.getShort();
			dataChecksum = buffer.getShort();
			headerChecksum = buffer.getShort();
		}
		public String getMac() {
			StringBuilder sb = new StringBuilder(mac.length * 2);
			for(byte b: mac) sb.append(String.format("%02x", b).toUpperCase());
			return sb.toString();
		}
		@Override
		public String toString() {
			return String.format("%d [%s] LEN:%d DCS:%d HCS:%d (%s) ",
					cycleCounter, getMac(), dataLength,
					dataChecksum, headerChecksum, calculatedChecksum);					
		}
	}

	public static class CentrakTagData {
		public static final int B1 = 0x01;
		public static final int B2 = 0x02;
		public static final int B3 = 0x04;
		public static final int B4 = 0x08;

		final boolean restored;
		final int tag;
		final int command;
		final int data;
		final int rssi;
		int monitor;
		final int buttons;
		final boolean motion;
		final int retries;
		final Boolean lbi;
		final Long time;
		static final int SIZE = 10;
		public CentrakTagData(int tag, int monitor) {
			restored = true;
			time = null;

			this.tag = tag;
			this.monitor = monitor;
			this.command = -1;
			this.data = -1;
			this.rssi = -1;
			this.buttons = -1;
			this.motion = false;
			this.retries= -1;
			this.lbi = null;
		}

		public CentrakTagData(ByteBuffer buffer) {
			restored = false;
			time = System.currentTimeMillis();

			int used = 1; // Packet Identifier already consumed

			tag = parseCentrakId(buffer);
			used += 3;
			rssi = buffer.get() & 0xff;
			used += 1;
			monitor = parseCentrakId(buffer);
			used += 3;
			int commandData = buffer.get() & 0xff;	// AAAA BBBB > AAAA: COMMAND BBBB: DATA
			used += 1;
			data = commandData & 0x0f;
			command = (commandData & 0xf0) >> 4;
			int tagStatus = buffer.get() & 0xff; 	// ABCD EFFG > A:B4 B:B3 C:B2 D:B1 E:MOTION FF:RETRIES G:LBI
			used += 1;
			buttons = (tagStatus & 0xf0) >> 4;
			motion = (tagStatus & 0x80) == 0x80;
			retries = (tagStatus & 0x06) >> 1;
			lbi = (tagStatus & 0x01) == 0x01;			
			
			if (SIZE-used > 0) {
				byte[] consume = new byte[SIZE-used];
				buffer.get(consume);
			}
		}
		public float getRssi() {
			return rssi >= 128 ? (rssi - 256 ) / 2.0f - 78 : rssi / 2.0f - 78;
		}
		@Override
		public String toString() {
			if (restored) {
				return String.format("[%d]@[%d]", tag, monitor);
			} else {
				return String.format("[%d]@[%d] %02.0fdb [%d:%d] B1:%d B2:%d B3:%d B4:%d M:%b R:%d L:%b", 
						tag, monitor, getRssi(), 
						command, data, 
						buttons & B1, (buttons & B2) >> 1, (buttons & B3) >> 2, (buttons & B4) >> 3,
						motion, retries, lbi);
			}
		}
	}

	public static class CentrakMonitorData {
		static final int SIZE = 13;
		final int monitor;
		final int command;
		final int data;
		final int rssi;
		boolean lbi;
		boolean trigger;
		int retries;
		int counter;
		byte[] mac;
		final long time;
		public CentrakMonitorData(ByteBuffer buffer) {
			time = System.currentTimeMillis();

			int used = 1; // Packet Identifier already consumed

			monitor = parseCentrakId(buffer);
			used += 3;
			int commandData = buffer.get() & 0xff;		// AAAA BBBB > AAAA:COMMAND BBBB:DATA
			used += 1;
			data = commandData & 0x0f;
			command = (commandData & 0xf0) >> 4;
			rssi = buffer.get() & 0xff;
			used += 1;
			int monitorStatus = buffer.get() & 0xff;	// ABCC DDDD > A:LBI B:TRIGGER CC:RETRIES DDDD:COUNTER
			used += 1;
			lbi = (monitorStatus & 0x80) == 0x80;
			trigger = (monitorStatus & 0x40) == 0x40;
			retries = (monitorStatus & 0x30) >> 4;
			counter = monitorStatus & 0x0f;
			mac = new byte[6];
			buffer.get(mac);
			used += 6;
			
			if (SIZE-used > 0) {
				byte[] consume = new byte[SIZE-used];
				buffer.get(consume);
			}
		}
		public float getRssi() {
			return rssi >= 128 ? (rssi - 256) / 2.0f - 78 : rssi / 2.0f - 78;
		}
		public String getMac() {
			StringBuilder sb = new StringBuilder(mac.length * 2);
			for(byte b: mac) sb.append(String.format("%02x", b).toUpperCase());
			return sb.toString();
		}	
		@Override
		public String toString() {
			return String.format("%d [%d]@[%s] [%d:%d] %02.0fdb L:%b T:%b R:%d",
					counter, monitor, getMac(), 
					command, data, getRssi(), 
					lbi, trigger, retries);
		}
	}

	public static int parseCentrakId(ByteBuffer buffer) {		
		int b0 = buffer.get() & 0xff;
		int b1 = buffer.get() & 0xff;
		int b2 = buffer.get() & 0xff;
		String hexString = String.format("0x%02x%02x%02x", b2,b1,b0);
		int centrakId = Integer.decode(hexString);
		return centrakId;
	}

	public static int centrakChecksum(byte[] buffer, int length) {
		int checksum = 0;
		for (int i = 0; i < length; i++) {
			checksum += (buffer[i] & 0xff);
		}
		return checksum & 0xffff;
	}

	public static class TagTracking {
		final CentrakTagData tag;
		long time;
		public TagTracking(CentrakTagData tag) {
			this.tag = tag;
			this.time = System.currentTimeMillis();
		}
		public TagTracking(CentrakTagData tag, long time) {
			this.tag = tag;
			this.time = time;
		}
		@Override
		public String toString() {
			long elapsed = System.currentTimeMillis() - time;
			return String.format("%s@%s\t%s", getTagData(tag.tag), getMonitorData(tag.monitor), Tools.formatElapsedTime(elapsed));	
		}
	}

	private static ByteBuffer in = null;
	private static CentrakHeader hdr = null;

	private static Map<Integer, CentrakMonitor> monitors = new HashMap<Integer, CentrakMonitor>();
	private static Map<Integer, CentrakTag> tags = new HashMap<Integer, CentrakTag>();
	private static Map<Integer, TagTracking> tracking = new HashMap<Integer, TagTracking>();

	enum TagRead { ADD,EXIT,ENTER }

	enum Commands {
		TAGS(null),
		TAG_LIST("id|all"),
		TAG_SET("id,name"),
		TAG_UNSET("id|all"),
		MONITOR_LIST("id|all"),
		MONITOR_SET("id,name"),
		MONITOR_UNSET("id|all"),
		TRACKING_RESET("id|all"),
		QUIT(null);
		final String args;
		final int length;
		Commands(String args) {
			this.args = args;
			this.length = args == null ? 0 : args.split(",").length;
		}
		public static Commands fromCmdline(String cmdline) {
			String cmd;
			int length = 0;
			int pos = cmdline.indexOf(" ");			
			if (pos == -1) {
				cmd = cmdline;
			} else {
				cmd = cmdline.substring(0, pos);
				String args = cmdline.substring(cmd.length()+1);
				length = args.split(",").length;
			}
			for (Commands c : Commands.values()) {
				if (c.name().toLowerCase().equals(cmd)) return length == c.length ? c : null; 
			}
			return null;
		}
		@Override
		public String toString() {
			return length == 0 ? name().toLowerCase() : (name().toLowerCase() + " " + args).trim();
		}
	};


	private static CentrakDaemon server;
	private static Thread thread;
	private static int centrakPort = 7166;
	private static int errors;
	private static int reads;
	private static long lastRead;
	private static final SimpleDateFormat SDF = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss");
	public static void config() {
		synchronized(tracking) {
			Connection con = null;
			PreparedStatement ps = null;
			ResultSet r = null;
			try {							
				monitors.clear();
				tags.clear();
				
				con = Tools.getCon();
				ps = con.prepareStatement("SELECT * FROM view_bed_centrak_monitors");
				LOG.debug(Tools.stripObject(ps));
				r = ps.executeQuery();
				while (r.next()) {
					Bed bed = new Bed();
					bed.setBuilding(r.getString("building"));
					bed.setWing(r.getString("wing"));
					bed.setRoom(r.getString("room"));
					bed.setBed(r.getString("bed"));
					bed.setIdBed(r.getInt("id_bed"));
					bed.setBeds(r.getInt("beds"));
					bed.setIdMv(r.getString("id_mv_bed"));
					CentrakMonitor monitor = new CentrakMonitor();
					monitor.setCentrakMonitorId(r.getInt("id_centrak_monitor"));
					monitor.setCentrakMonitor(r.getString("centrak_monitor"));
					monitor.setCentrakMonitorTypeId(r.getInt("id_centrak_monitor_type"));
					monitor.setMonitor(r.getInt("monitor"));
					monitor.setBed(bed);
					monitor.setData(Tools.getDefaultLocation(bed));
					monitor.setOutOfRange(r.getBoolean("out_of_range"));
					monitor.setLbi((Boolean) r.getObject("lbi"));
					monitor.setLastRead((Long) r.getObject("last_read"));
					monitors.put(monitor.getMonitor(), monitor);
				}
				ps.close();			
				r.close();

				ps = con.prepareStatement("SELECT * FROM view_centrak_tags WHERE checkout IS NULL");
				LOG.debug(Tools.stripObject(ps));
				r = ps.executeQuery();
				while (r.next()) {
					CentrakTag tag = new CentrakTag();
					tag.setCentrakTagId(r.getInt("id_centrak_tag"));
					tag.setCentrakTagTypeId(r.getInt("id_centrak_tag_type"));
					tag.setTag(r.getInt("tag"));
					tag.setSurgeryId(r.getInt("id_surgery"));
					tag.setStaffMemberId(r.getInt("id_staff_member"));
					tag.setAssetId(r.getInt("id_asset"));
					if (tag.getSurgeryId() != 0) {
						tag.setData(String.format("%d - %s - %s", r.getInt("id_mv"), r.getString("patient"), r.getString("surgery_date")));
					} else if (tag.getStaffMemberId() != 0) {
						tag.setData(String.format("%s - %s", r.getString("staff_member"), r.getString("registration")));
					} else if (tag.getAssetId() != 0) {
						tag.setData(String.format("%s - %s", r.getString("asset"), r.getString("code")));
					}
					tags.put(tag.getTag(), tag);
				}

			} catch (Exception e) {
				LOG.error("config", e);
			} finally {
				DbUtils.closeQuietly(con, ps, r);
			}
		}
	}

	public static void createInstance() {
		if (server != null) return;

		config();
		try { centrakPort = Integer.parseInt(Config.get("centrak.port")); } catch (Exception e) { }

		restoreTracking();

		server = new CentrakDaemon(centrakPort, new UDPServerListener() {

			@Override
			public void started() {
				LOG.debug("STARTED: listening on port {}", centrakPort);
			}

			@Override
			public void error(String error) {
				LOG.debug("ERROR: {}", error);
			}

			@Override
			public void dataArrival(byte[] buffer) {
				for (Line l : HexDump.chunks(0, buffer, 16)) {
					LOG.debug("DATA: {}", l.getLn(16));
				}

				if (in == null) {
					in = ByteBuffer.allocate(buffer.length).put(buffer);
				} else {
					in.flip();
					in = ByteBuffer.allocate(in.remaining() + buffer.length).put(in).put(buffer);
				}
				in.order(ByteOrder.LITTLE_ENDIAN);
				int writePos = in.position();
				in.flip();

				while (in != null) {
					if (hdr == null) {
						if (in.remaining() < CentrakHeader.SIZE) {
							in.position(writePos);
							in.limit(in.capacity());
							LOG.warn("HDR: NEED {} BYTES. CURRENT: {}", CentrakHeader.SIZE, in.remaining());
							break;
						}

						hdr = new CentrakHeader(in);
						if (hdr.calculatedChecksum != hdr.headerChecksum) {
							LOG.error("HDR: calculatedChecksum: {} checkSum: {}", hdr.calculatedChecksum, hdr.headerChecksum);
							in = null;
							hdr = null;
							break;
						}

						LOG.debug("HDR: {}", hdr);

						if (in.remaining() == 0) {
							in = null;
						} else {
							in = ByteBuffer.allocate(in.remaining()).put(in);
						}
					} else {
						if (in.remaining() < hdr.dataLength) {
							in.position(writePos);
							in.limit(in.capacity());
							LOG.warn("DATA: NEED {} BYTES. CURRENT: {}", hdr.dataLength, in.remaining());
							break;
						}
						int calculatedChecksum = 0;
						if (hdr.dataChecksum != (calculatedChecksum = centrakChecksum(in.array(), hdr.dataLength))) {
							LOG.error("DATA: calculatedChecksum: {} checkSum: {}", calculatedChecksum, hdr.dataChecksum);
							in = null;
							hdr = null;
							break;
						}
						// TODO: process the data
						while (in != null && in.remaining() > 0) {							
							int pid = in.get() & 0xff;
							switch (pid) {
							case PACKET_MONITOR:
								lastRead = System.currentTimeMillis();
								reads++;
								CentrakMonitorData cmd = new CentrakMonitorData(in);
								LOG.debug("MONITOR: {}", cmd);
								updateCentrakMonitor(cmd);
								break;
							case PACKET_TAG:
								lastRead = System.currentTimeMillis();
								reads++;
								CentrakTagData ctd = new CentrakTagData(in);
								LOG.debug("TAG: {}", ctd);
								updateCentrakTag(ctd);
								if (ctd.monitor != 0) {
									TagTracking tt = tracking.get(ctd.tag);
									if (tt == null) {
										tt = new TagTracking(ctd);
										tracking.put(ctd.tag, tt);
										tagRead(TagRead.ADD, ctd.tag, tracking);
									} else if (tt.tag.monitor != ctd.monitor) {
										CentrakMonitor oldMonitor = monitors.get(tt.tag.monitor);
										CentrakMonitor newMonitor = monitors.get(ctd.monitor);
										tagRead(TagRead.EXIT, ctd.tag, tracking);
										tt = new TagTracking(ctd);										
										tracking.put(ctd.tag, tt);
										tagRead(TagRead.ENTER, ctd.tag, tracking);
										
										CentrakTag ct = tags.get(ctd.tag);
										if (ct != null && ct.getSurgeryId() != 0) {
											try {
												SurgicalCenterDaemon.getInstance().tagLocationChanged(ct.getSurgeryId(), oldMonitor, newMonitor);
											} catch (Exception e) {
												LOG.error("tagLocationChanged", e);
											}
										}
										processScript(ct, oldMonitor, newMonitor);
									} else { 
										CentrakMonitor monitor = monitors.get(tt.tag.monitor);
										if (monitor != null && monitor.getMonitorType() == MonitorTypes.DIM_CHECKIN) {
											CentrakAgentSocket.broadcastTagRead(tt.tag.tag, getTagData(tt.tag.tag),  tt.tag.monitor, getMonitorData(tt.tag.monitor));
										}
									}
									
									// out of range check
									CentrakMonitor monitor = monitors.get(ctd.monitor);
									if (monitor != null && monitor.isOutOfRange()) {
										try {
											CentrakTag ct = tags.get(ctd.tag);
											if (ct != null && ct.getSurgeryId() != 0) {
												String data = "Tag: " + ctd.tag;
												data += " (" + ct.getData() + ")";
												data += " Monitor: " + monitor.getMonitor() + " (" + monitor.getData() + ")";
												AlarmEmail alarm = new AlarmEmail(AlarmTypes.TAG_OUT_OF_RANGE); 
												Map<String,String> vars = new HashMap<String,String>();
												vars.put("$data", data);								
												AlarmsDaemon.getInstance().alarm(alarm, true, vars);
											}
										} catch (Exception e) {
											LOG.error("OutOfRange alarm", e);
										}
									}
								}
								break;
							default:
								try {
									AlarmEmail alarm = new AlarmEmail(AlarmTypes.INVALID_CENTRAK_DATA); 
									Map<String,String> vars = new HashMap<String,String>();
									StringBuilder sb = new StringBuilder(in.remaining() * 2 + 2);
									sb.append(String.format("%02x", pid));
									for(byte b: in.array()) sb.append(String.format("%02x", b));									
									vars.put("$data", String.format("{%s}", sb.toString()));								
									AlarmsDaemon.getInstance().alarm(alarm, true, vars);
								} catch (Exception e) {
									LOG.error("InvalidCentrakData", e);
								}

								errors++;
								LOG.error("DATA: Invalid Centrak packet identifier: {}", pid);
								in = null;
								hdr = null;
								break;
							}
						}

						if (in != null) {
							if (in.remaining() == 0) {
								in = null;
							} else {
								in = ByteBuffer.allocate(in.remaining()).put(in);
							}						
							hdr = null;
						}
					}
				}
			}
		});

		thread = new Thread(server);
		thread.setName("Centrak");
		thread.setDaemon(true);
		thread.start();		
	}

	private static void restoreTracking() {
		Connection con = null;
		PreparedStatement ps = null;
		ResultSet r = null;
		try {
			con = Tools.getCon();
			ps = con.prepareStatement("SELECT a.t0, b.tag, c.monitor FROM centrak_tag_tracking a " + 
					"INNER JOIN centrak_tags b ON a.id_centrak_tag=b.id_centrak_tag " + 
					"INNER JOIN centrak_monitors c ON a.id_centrak_monitor=c.id_centrak_monitor " + 
					"WHERE t1 IS NULL ORDER BY t0 DESC");
			LOG.debug(Tools.stripObject(ps));
			r = ps.executeQuery();
			while (r.next()) {
				CentrakTagData ctd = new CentrakTagData(r.getInt("tag"), r.getInt("monitor"));
				tracking.put(ctd.tag, new TagTracking(ctd, r.getLong("t0")));
			}
		} catch (Exception e) {
			LOG.error("restoreTracking", e);
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}

	public static CentrakDaemon getInstance() { return server; }

	public static void shutdown() {
		if (server == null) return;
		try {
			server.terminate();
			thread.join();
		} catch (Exception e) {
			LOG.error("shutdown" ,e);
		} finally {
			server = null;
		}
	}

	private static void tagRead(TagRead oper, int key, Map<Integer, TagTracking> map) {
		Connection con = null;
		PreparedStatement ps = null;

		try {			
			TagTracking value = map.get(key);
			String info = String.format("* %s: %d\t%s", oper.name(), key, value.toString());
			LOG.info(info);
			int tag = value.tag.tag;
			int monitor = value.tag.monitor;

			CentrakAgentSocket.broadcastTagRead(tag, getTagData(tag),  monitor, getMonitorData(monitor));

			con = Tools.getCon();
			if (oper == TagRead.EXIT) {
				ps = con.prepareStatement("UPDATE centrak_tag_tracking a "
						+ "INNER JOIN centrak_tags b ON a.id_centrak_tag=b.id_centrak_tag "
						+ "SET t1=? "
						+ "WHERE tag=? AND t1 IS NULL");
				ps.setLong(1, System.currentTimeMillis());
				ps.setInt(2, tag);
				LOG.debug(Tools.stripObject(ps));
				ps.executeUpdate();
			} else {
				CentrakMonitor cm = monitors.get(monitor);
				if (cm != null && cm.getMonitorType() == MonitorTypes.DIM_CHECKOUT) {
					checkoutTagAndReferences(tag, null);
				}
				ps = con.prepareStatement("INSERT INTO centrak_tag_tracking (id_centrak_tag, id_bed, id_centrak_monitor, t0) "
						+ "SELECT a.id_centrak_tag, b.id_bed, b.id_centrak_monitor, ? FROM "
						+ "centrak_tags a, view_bed_centrak_monitors b WHERE a.tag=? AND a.checkout IS NULL AND b.monitor=?");
				ps.setLong(1, System.currentTimeMillis());
				ps.setInt(2, tag);
				ps.setInt(3, monitor);
				LOG.debug(Tools.stripObject(ps));
				ps.executeUpdate();

				CentrakAgentSocket.broadcastTagLocationChanged(tag, getTagData(tag),  monitor, getMonitorData(monitor));
			}
		} catch (Exception e) {
			LOG.error("tagRead", e);
		} finally {
			DbUtils.closeQuietly(con, ps, null);
		}
	}

	public static String getTagData(int tag) {
		synchronized(tracking) {
			CentrakTag ct = tags.get(tag);
			return ct == null ? "?" : ct.getData();
		}
	}

	public static String getMonitorData(int monitor) {
		synchronized(tracking) {
			CentrakMonitor cm = monitors.get(monitor);
			return cm == null ? "?|?" : cm.getCentrakMonitor() + "|" + cm.getData();
		}
	}

	public static TagTracking getTracking(int tag) {
		synchronized(tracking) {
			return tracking.get(tag);
		}
	}

	private static void updateCentrakTag(CentrakTagData ctd) {
		Connection con = null;
		PreparedStatement ps = null;
		try {
			con = Tools.getCon();
			ps = con.prepareStatement("UPDATE centrak_tag_control SET lbi=?, last_read=?, monitor=? WHERE tag=?");
			int i = 1;
			ps.setBoolean(i++, ctd.lbi);
			ps.setLong(i++, ctd.time);
			ps.setInt(i++, ctd.monitor);
			ps.setInt(i++, ctd.tag);
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
		} catch (Exception e) {
			LOG.error("updateCentrakTag", e);
		} finally {
			DbUtils.closeQuietly(con, ps, null);
		}
	}
	
	private static void updateCentrakMonitor(CentrakMonitorData cmd) {
		Connection con = null;
		PreparedStatement ps = null;
		try {
			con = Tools.getCon();
			ps = con.prepareStatement("UPDATE centrak_monitors SET lbi=?, last_read=? WHERE monitor=?");
			int i = 1;
			ps.setBoolean(i++, cmd.lbi);
			ps.setLong(i++, cmd.time);
			ps.setInt(i++, cmd.monitor);
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
		} catch (Exception e) {
			LOG.error("updateCentrakMonitor", e);
		} finally {
			DbUtils.closeQuietly(con, ps, null);
		}
	}

	public static int associateTag(Surgery surgery, StaffMember agent, Asset asset, int tag, int monitor, boolean force) throws MetaException {
		Connection con = Tools.getCon();
		PreparedStatement ps = null;
		ResultSet r = null;

		String tagQuery = "SELECT " + 
				"ct.id_centrak_tag AS id_centrak_tag," + 
				"ct.id_centrak_tag_type AS id_centrak_tag_type," + 
				"ct.tag AS tag," + 
				"ct.checkin AS checkin," + 
				"ct.checkout AS checkout," + 
				"ct.id_surgery AS id_surgery," + 
				"s.id_mv AS id_mv," + 
				"s.patient AS patient," + 
				"DATE_FORMAT(FROM_UNIXTIME((s.setup_start / 1000)), '%d/%m/%Y %H:%i:%s') AS surgery_date," + 
				"sm.id_staff_member AS id_staff_member," + 
				"sm.staff_member AS staff_member," + 
				"sm.registration AS registration," + 
				"a.id_asset AS id_asset," + 
				"a.asset AS asset," + 
				"a.code AS code " + 
				"FROM " + 
				"centrak_tags ct " + 
				"LEFT JOIN surgeries s ON ct.id_surgery = s.id_surgery " + 
				"LEFT JOIN staff_members sm ON ct.id_staff_member = sm.id_staff_member " + 
				"LEFT JOIN assets a ON ct.id_asset = a.id_asset ";					

		try {
			if (force) { 
				checkoutTagAndReferences(tag, null);
				
				if (surgery != null) {
					ps = con.prepareStatement(tagQuery + "WHERE ct.checkout IS NULL AND s.id_mv=? ");
					ps.setInt(1, surgery.getMvId());
					LOG.debug(Tools.stripObject(ps));
					r = ps.executeQuery();			
					while (r.next()) {
						checkoutTagAndReferences(r.getInt("tag"), null);
					}
				} else if (agent != null) {
					ps = con.prepareStatement(tagQuery + "WHERE ct.checkout IS NULL AND sm.id_staff_member=? ");
					ps.setInt(1, agent.getIdStaff());
					LOG.debug(Tools.stripObject(ps));
					r = ps.executeQuery();			
					while (r.next()) {
						checkoutTagAndReferences(r.getInt("tag"), null);
					}
				} else if (asset != null) {
					ps = con.prepareStatement(tagQuery + "WHERE ct.checkout IS NULL AND a.id_asset=? ");
					ps.setInt(1, asset.getAssetId());
					LOG.debug(Tools.stripObject(ps));
					r = ps.executeQuery();			
					while (r.next()) {
						checkoutTagAndReferences(r.getInt("tag"), null);
					}
				}
				DbUtils.closeQuietly(null, ps, r);
			} else {				
				// check in surgeries, staff_members, assets
				if (surgery != null) {
					ps = con.prepareStatement(tagQuery + "WHERE ct.checkout IS NULL AND s.id_mv=? ");
					ps.setInt(1, surgery.getMvId());
					LOG.debug(Tools.stripObject(ps));
					r = ps.executeQuery();			
					if (r.next()) {
						throw new MetaException(String.format("E:Aviso [%d] já está associado à %stag [%d]",
								r.getInt("id_mv"),
								surgery.getMvId() != r.getInt("id_mv") ? "outra " : "",
								r.getInt("tag")));
					}
				} else if (agent != null) {
					ps = con.prepareStatement(tagQuery + "WHERE ct.checkout IS NULL AND sm.id_staff_member=? ");
					ps.setInt(1, agent.getIdStaff());
					LOG.debug(Tools.stripObject(ps));
					r = ps.executeQuery();			
					if (r.next()) {
						throw new MetaException(String.format("E:Agente [%s] já está associado à %stag [%d]",
								r.getString("staff_member"),
								agent.getIdStaff() != r.getInt("id_staff_member") ? "outra " : "",
								r.getInt("tag")));
					}
				} else if (asset != null) {
					ps = con.prepareStatement(tagQuery + "WHERE ct.checkout IS NULL AND a.id_asset=? ");
					ps.setInt(1, asset.getAssetId());
					LOG.debug(Tools.stripObject(ps));
					r = ps.executeQuery();			
					if (r.next()) {
						throw new MetaException(String.format("E:Equipamento [%s] já está associado à %stag [%d]",
								r.getString("asset"),
								asset.getAssetId() != r.getInt("id_asset") ? "outra " : "",
								r.getInt("tag")));
					}
				}

				DbUtils.closeQuietly(null, ps, r);

				ps = con.prepareStatement(tagQuery + "WHERE ct.checkout IS NULL AND ct.tag=? ");					 
				ps.setInt(1, tag);
				LOG.debug(Tools.stripObject(ps));
				r = ps.executeQuery();			
				if (r.next()) {
					if (r.getObject("id_mv") != null) {
						if (surgery != null && surgery.getMvId() == r.getInt("id_mv")) {
							throw new MetaException(String.format("E:Tag [%d] já está associada ao aviso [%d]", 
									r.getInt("tag"),
									r.getInt("id_mv")));
						} else {
							throw new MetaException(String.format("E:Tag [%d] ainda associada ao aviso [%d (%s)]", 
									r.getInt("tag"),
									r.getInt("id_mv"),
									r.getString("surgery_date")));
						}
					} else if (r.getObject("id_staff_member") != null) {
						if (agent != null && agent.getIdStaff() == r.getInt("id_staff_member")) {
							throw new MetaException(String.format("E:Tag [%d] já está associada ao agente [%s]", 
									r.getInt("tag"),
									r.getString("staff_member")));
						} else {
							throw new MetaException(String.format("E:Tag [%d] ainda associada ao agente [%s (%s)]", 
									r.getInt("tag"),
									r.getString("staff_member"),
									r.getString("registration")));
						}
					} else if (r.getObject("id_asset") != null) {
						if (asset != null && asset.getAssetId() == r.getInt("id_asset")) {
							throw new MetaException(String.format("E:Tag [%d] já está associada ao equipamento [%s]", 
									r.getInt("tag"),
									r.getString("asset")));
						} else {
							throw new MetaException(String.format("E:Tag [%d] ainda associada ao equipamento [%s (%s)]", 
									r.getInt("tag"),
									r.getString("asset"),
									r.getString("code")));
						}
					}
				}
			}

			ps = con.prepareStatement("INSERT INTO centrak_tags (id_centrak_tag_type, tag, checkin, id_surgery, id_staff_member, id_asset) "
					+ "VALUES (?,?,?,?,?,?)", PreparedStatement.RETURN_GENERATED_KEYS);
			int i = 1;
			if (surgery != null) {
				ps.setInt(i++, TagTypes.PATIENT.id);
			} else if (agent != null) {
				ps.setInt(i++, TagTypes.STAFF.id);
			} else {
				ps.setInt(i++, TagTypes.ASSET.id);
			}
			ps.setInt(i++, tag);
			ps.setLong(i++, System.currentTimeMillis());
			ps.setObject(i++, surgery == null ? null : surgery.getId());
			ps.setObject(i++, agent == null ? null : agent.getIdStaff());
			ps.setObject(i++, asset == null ? null : asset.getAssetId());
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
			r = ps.getGeneratedKeys();
			r.next();
			int newTagId = r.getInt(1);
			ps.close();

			ps = con.prepareStatement("INSERT INTO centrak_tag_tracking (id_centrak_tag, id_bed, id_centrak_monitor, t0) " +
					"SELECT ?, a.id_bed, b.id_centrak_monitor, ? " +
					"FROM bed_centrak_monitors a " + 
					"INNER JOIN centrak_monitors b ON a.id_centrak_monitor=b.id_centrak_monitor " + 
					"WHERE b.monitor=?");
			ps.setInt(1, newTagId);
			ps.setLong(2, System.currentTimeMillis());
			ps.setInt(3, monitor);
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();

			config();

			// FIXME: use tagRead(ADD|EXIT+ADD)
			int m;
			TagTracking tt = tracking.get(tag);
			if (tt == null) {
				CentrakTagData ctd = new CentrakTagData(tag, monitor);
				tt = new TagTracking(ctd);
				tracking.put(tag, tt);
			} else {
				LOG.info("While associating {}: oldmon [{}] newmon [{}]", tag, tt.tag.monitor, monitor);
				tt.tag.monitor = monitor;
				tt.time = System.currentTimeMillis();
			}
			m = tracking.get(tag).tag.monitor;
			CentrakAgentSocket.broadcastTagLocationChanged(tag, getTagData(tag), m, getMonitorData(m));

			return newTagId;			
		} catch (Exception e) {
			LOG.error(Tools.stripObject(ps), e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}		
	}

	public static int updateTagLocation(int tag, int monitor) throws MetaException {
		TagTracking tt = tracking.get(tag);
		if (tt == null) {
			throw new MetaException("E: A tag " + tag + " não está ativa");
		} else if (tt.tag.monitor != monitor) {
			CentrakMonitor oldMonitor = monitors.get(tt.tag.monitor);
			CentrakMonitor newMonitor = monitors.get(monitor);
			tagRead(TagRead.EXIT, tag, tracking);
			tt = new TagTracking(new CentrakTagData(tag, monitor));										
			tracking.put(tag, tt);
			tagRead(TagRead.ENTER, tag, tracking);
			
			CentrakTag ct = tags.get(tag);
			if (ct != null && ct.getSurgeryId() != 0) {
				try {
					SurgicalCenterDaemon.getInstance().tagLocationChanged(ct.getSurgeryId(), oldMonitor, newMonitor);
				} catch (Exception e) {
					LOG.error("updateTagLocation", e);
				}
			}
			
			processScript(ct, oldMonitor, newMonitor);
			
			return oldMonitor.getMonitor();
		} else {
			return monitor;
		}
	}
	
	public static void checkoutTag(int tag) {
		Connection con = null;
		PreparedStatement ps = null;
		try {
			con = Tools.getCon();
			ps = con.prepareStatement("UPDATE centrak_tags SET checkout=? WHERE tag=? AND checkout IS NULL");
			ps.setLong(1, System.currentTimeMillis());
			ps.setInt(2, tag);
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
			ps.close();

			ps = con.prepareStatement("UPDATE centrak_tag_tracking SET t1=?, checkout=TRUE " +
					"WHERE t1 IS NULL " +
					"AND id_centrak_tag IN (SELECT id_centrak_tag FROM centrak_tags WHERE tag=?)");
			ps.setLong(1,System.currentTimeMillis());
			ps.setInt(2, tag);
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
			ps.close();		
			
			ps = con.prepareStatement("UPDATE surgeries SET id_centrak_tag=NULL "
					+ "WHERE id_centrak_tag IN (SELECT id_centrak_tag FROM centrak_tags WHERE tag=?)");
			ps.setInt(1, tag);
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
			ps.close();		

			ps = con.prepareStatement("UPDATE staff_members SET id_centrak_tag=NULL "
					+ "WHERE id_centrak_tag IN (SELECT id_centrak_tag FROM centrak_tags WHERE tag=?)");
			ps.setInt(1, tag);
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
			ps.close();		

			ps = con.prepareStatement("UPDATE assets SET id_centrak_tag=NULL "
					+ "WHERE id_centrak_tag IN (SELECT id_centrak_tag FROM centrak_tags WHERE tag=?)");
			ps.setInt(1, tag);
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
			ps.close();		

			config();
		} catch (Exception e) {
			LOG.error("checkoutTag", e);
		} finally {
			DbUtils.closeQuietly(con, ps, null);
		}
	}

	public static String checkoutTagAndReferences(int tag, String code) {
		CentrakTag ct = tags.get(tag);
		if (ct == null) {
			return null;
		}
			
		Connection con = null;
		PreparedStatement ps = null;
		try {
			con = Tools.getCon();
			if (ct.getSurgeryId() != 0) {
				ps = con.prepareStatement("UPDATE surgeries SET id_centrak_tag=NULL WHERE id_surgery=?");
				ps.setInt(1, ct.getSurgeryId());
				SurgicalCenterDaemon.getInstance().tagCheckedOut(ct.getSurgeryId(), code);
			} else if (ct.getStaffMemberId() != 0) {
				ps = con.prepareStatement("UPDATE staff_members SET id_centrak_tag=NULL WHERE id_staff_member=?");
				ps.setInt(1, ct.getStaffMemberId());
			} else if (ct.getAssetId() != 0) {
				ps = con.prepareStatement("UPDATE assets SET id_centrak_tag=NULL WHERE id_asset=?");
				ps.setInt(1, ct.getAssetId());
			} else {
				return null;
			}
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();				
			return ct.getData();
		} catch (Exception e) {
			LOG.error("checkoutTagAndReferences", e);
			return null;
		} finally {
			DbUtils.closeQuietly(con, ps, null);
			checkoutTag(tag);
		}
		
			
	}
	public static List<ModelData> getTrackingData() {
		List<ModelData> list = new ArrayList<ModelData>();
		Iterator<Entry<Integer, TagTracking>> it = tracking.entrySet().iterator();
		while (it.hasNext()) {
			Entry<Integer, TagTracking> e = it.next();
			TagTracking tt = e.getValue();
			CentrakTag tag = tags.get(tt.tag.tag);
			CentrakMonitor monitor = monitors.get(tt.tag.monitor);
			
			BaseModel m = new BaseModel();
			m.set("centrak_tag", tag);
			m.set("centrak_monitor", monitor);
			m.set("tag", tt.tag.tag);
			m.set("elapsed", Tools.formatElapsedTime(System.currentTimeMillis() - tt.time));
			m.set("monitor", tt.tag.monitor);
			m.set("epoch", tt.time);
			m.set("lbi", tt.tag.lbi);
			m.set("last_read", tt.tag.time == null ? "" : Tools.formatElapsedTime(System.currentTimeMillis() - tt.tag.time));
			list.add(m);
		}
		return list;
	}

	public static ModelData getInterfaceStatus() {
		BaseModel m = new BaseModel();
		m.set("port", centrakPort);
		m.set("last_message_time", lastRead == 0 ? "" : SDF.format(new Date(lastRead)));
		m.set("message_count", reads);
		m.set("error_count", errors);
		return m;
	}

	public static boolean matchSurgeryLocation(Surgery surgery, String regex) {
		Iterator<Entry<Integer, TagTracking>> it = tracking.entrySet().iterator();
		while (it.hasNext()) {
			Entry<Integer, TagTracking> e = it.next();
			TagTracking tt = e.getValue();
			CentrakTag tag = tags.get(tt.tag.tag);
			if (tag == null) continue;
			if (tag.getSurgeryId() != surgery.getId()) continue;
			CentrakMonitor monitor = monitors.get(tt.tag.monitor);
			if (monitor == null) continue;
			return monitor.getData().matches(regex);
		}
		return false;
	}
	
	private static void processScript(CentrakTag ct, CentrakMonitor oldMonitor, CentrakMonitor newMonitor) {
		String code = Config.get("centrak.script");
		if (code == null || code.isEmpty()) return;
		
		Context cx = Context.enter();
		try {
			// Set version to JavaScript1.2 so that we get object-literal style
			// printing instead of "[object Object]"
			cx.setLanguageVersion(Context.VERSION_1_2);

			// Initialize the standard objects (Object, Function, etc.)
			// This must be done before scripts can be executed.
			ScriptableObject scope = new ImporterTopLevel(cx); //cx.initStandardObjects();
			scope.defineFunctionProperties( new String[] {"defineClass"}, Global.class, ScriptableObject.DONTENUM);
			ScriptableObject.putConstProperty(scope, "SC", SurgicalCenterDaemon.getInstance());
			ScriptableObject.putConstProperty(scope, "IFACES", InterfacesDaemon.getInstance());
			ScriptableObject.putConstProperty(scope, "EVENTS", EventsDaemon.getInstance());
			ScriptableObject.putConstProperty(scope, "LOG", LOG);
			ScriptableObject.putConstProperty(scope, "HTM", HandsetTaskManager.getInstance());
			ScriptableObject.putConstProperty(scope, "SL", Spectralink.getInstance());
			ScriptableObject.putConstProperty(scope, "TAP", TapDaemon.getInstance());
			ScriptableObject.putConstProperty(scope, "FS", FreeSwitchController.getInstance());
			ScriptableObject.putConstProperty(scope, "CTAG", ct);
			ScriptableObject.putConstProperty(scope, "COLD", oldMonitor);
			ScriptableObject.putConstProperty(scope, "CNEW", newMonitor);
			
			LOG.trace("SCRIPT: {}", code);
			Object result = null;
			try {
				cx.evaluateString(scope, Config.get("script.global"), "GLOBALS", 1, null);
				result = cx.evaluateString(scope, code, "CENTRAK", 1, null);
				LOG.info("SCRIPT returned: {}", result);
			} catch (Exception e) {
				LOG.error("[" + result + "]", e);
			}
		} catch (Exception e) {
			LOG.error("processScript", e);
		} finally {
			Context.exit();
		}
	}
}