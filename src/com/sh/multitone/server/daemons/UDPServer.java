package com.sh.multitone.server.daemons;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.DatagramChannel;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Scanner;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Future;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.sh.multitone.server.util.HexDump;
import com.sh.multitone.server.util.HexDump.Line;
import com.sh.multitone.server.util.Tools;

public class UDPServer implements Runnable {
	private static final Logger LOG = LoggerFactory.getLogger(UDPServer.class.getName());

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

	public UDPServer(int port, UDPServerListener listener) {
		this.port = port;
		this.listener = listener;
	}

	@Override
	public void run() {		
		running = true;
		LOG.debug("Thread enter");
		try {		            
			Selector selector = Selector.open();
			DatagramChannel channel = DatagramChannel.open();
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
		
		final int tag;
		final int command;
		final int data;
		final int rssi;
		final int monitor;
		final int buttons;
		final boolean motion;
		final int retries;
		final boolean lbi;
		static final int SIZE = 10;
		public CentrakTagData(ByteBuffer buffer) {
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
			return String.format("[%d]@[%d] %02.0fdb [%d:%d] B1:%d B2:%d B3:%d B4:%d M:%b R:%d L:%b", 
					tag, monitor, getRssi(), 
					command, data, 
					buttons & B1, (buttons & B2) >> 1, (buttons & B3) >> 2, (buttons & B4) >> 3,
					motion, retries, lbi);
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
		public CentrakMonitorData(ByteBuffer buffer) {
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
		final long time;
		public TagTracking(CentrakTagData tag) {
			this.tag = tag;
			this.time = System.currentTimeMillis();
		}
		@Override
		public String toString() {
			long elapsed = System.currentTimeMillis() - time;
			return String.format("%s@%s\t%s", getMapValue(tag.tag, tagNames), getMapValue(tag.monitor, monitorNames), Tools.formatElapsedTime(elapsed));	
		}
	}

	private static ByteBuffer in = null;
	private static CentrakHeader hdr = null;
	
	private static Map<Integer, String> monitorNames = new HashMap<Integer, String>();
	private static Map<Integer, String> tagNames = new HashMap<Integer, String>();
	private static Map<Integer, TagTracking> tracking = new HashMap<Integer, TagTracking>();
	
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
	
	public static void main(String[] args) throws InterruptedException {
		
		
		UDPServer server = new UDPServer(7166, new UDPServerListener() {

			@Override
			public void started() {
				LOG.debug("STARTED");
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
								CentrakMonitorData cmd = new CentrakMonitorData(in);
								LOG.debug("MONITOR: {}", cmd);
								break;
							case PACKET_TAG:
								CentrakTagData ctd = new CentrakTagData(in);
								LOG.debug("TAG: {}", ctd);
								if (ctd.monitor != 0) {
									TagTracking tt = tracking.get(ctd.tag);
									if (tt == null) {
										System.out.println("* NEW TAG");
										tt = new TagTracking(ctd);
										tracking.put(ctd.tag, tt);
										dumpItem("TAG ADDED", ctd.tag, tracking);
									} else if (tt.tag.monitor != ctd.monitor) {
										System.out.println("* TAG LOCATION CHANGE");
										dumpItem("TAG OLD LOCATION", ctd.tag, tracking);
										tt = new TagTracking(ctd);
										tracking.put(ctd.tag, tt);
										dumpItem("TAG NEW LOCATION", ctd.tag, tracking);
									}
								}
								break;
							default:
								LOG.error("DATA: Invalid Centrak Packet Identifier: {}", pid);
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

		Thread thread = new Thread(server);
		thread.setName("UDPServer");
		thread.setDaemon(true);
		thread.start();

		String text = null;
		Scanner scanner = new Scanner(System.in);
		boolean running = true;
		while (running) {						
			if (text == null) {
				System.out.println("* Commands:");
				for (Commands c : Commands.values()) System.out.println(c.toString());
			} 
			
			text = scanner.nextLine();
			
			try {
				Commands cmd = Commands.fromCmdline(text);
				String[] p = cmd.length == 0 ? null : text.substring(cmd.name().length()+1).split(",");
				switch (cmd) {
				case MONITOR_SET:
					monitorNames.put(parseNum(p[0]), p[1]);
					break;
				case MONITOR_UNSET:
					if ("all".equals(p[0])) {
						monitorNames.clear();
					} else {
						monitorNames.remove(parseNum(p[0]));
					}
					break;
				case TAG_SET:
					tagNames.put(parseNum(p[0]), p[1]);
					break;
				case TAG_UNSET:
					if ("all".equals(p[0])) {
						tagNames.clear();
					} else {
						tagNames.remove(parseNum(p[0]));
					}
					break;
				case TRACKING_RESET:
					if ("all".equals(p[0])) {
						tracking.clear();
					} else {
						tracking.remove(parseNum(p[0]));
					}
					dumpMap("TRACKING", tracking);
					break;
				case MONITOR_LIST:
					if ("all".equals(p[0])) {
						dumpMap("MONITORS", monitorNames);
					} else {
						dumpItem("MONITOR", parseNum(p[0]), monitorNames);
					}
					break;
				case TAG_LIST:
					if ("all".equals(p[0])) {
						dumpMap("TAGS", tagNames);
					} else {
						dumpItem("TAG", parseNum(p[0]), tagNames);
					}
					break;
				case TAGS:
					dumpMap("TRACKING", tracking);
					break;
				case QUIT:
					running = false;
					break;
				default:
					break;
				}				
			} catch (Exception e) {
				System.out.println("* Commands:");
				for (Commands c : Commands.values()) System.out.println(c.toString());
			}
		}
		scanner.close();

		server.terminate();
		thread.join();
	}
	
	private static String getMapValue(int id, Map<Integer, String> map) {
		String name = map.get(id);
		return name == null ? id + "": name;
	}
	
	private static void dumpItem(String title, int key, Map<Integer, ?> map) {
		Object value = map.get(key);
		System.out.println(String.format("* %s: %d\t%s", title, key, value.toString()));		
	}

	private static void dumpMap(String title, Map<Integer,?> map) {
		System.out.println("* " + title);
		Iterator<?> it = map.entrySet().iterator();
		while (it.hasNext()) {
			@SuppressWarnings("unchecked")
			Entry<Integer,?> e = (Entry<Integer, ?>) it.next();
			System.out.println(String.format("%d\t%s", e.getKey(), e.getValue().toString()));
		}
	}
	
	private static int parseNum(String n) {
		if (n.startsWith("0x")) {
			return Integer.parseInt(n.substring(2), 16);
		} else if (n.startsWith("b")) {
			return Integer.parseInt(n.substring(1), 2);
		} else {
			return Integer.parseInt(n);
		}
	}

}