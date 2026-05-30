package com.sh.multitone.server.rauland;

import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.sh.multitone.server.transports.AbstractProtocol;
import com.sh.multitone.server.transports.AbstractTransport.TransportListener;
import com.sh.multitone.server.transports.NioClientManager;
import com.sh.multitone.server.transports.PdsClientTransport;
import com.sh.multitone.server.transports.PdsServerTransport;
import com.sh.multitone.server.transports.SerialTransport;
import com.sh.multitone.server.util.HexDump;
import com.sh.multitone.server.util.HexDump.Line;

public class MarqueeControllerProtocol extends AbstractProtocol {

	private static final Logger LOG = LoggerFactory.getLogger(MarqueeControllerProtocol.class.getName());

	private static final int MSG_TIMEOUT = 5000;
	private static final int EVENT_PRESENCE_TIMEOUT = 5000;

	public static final byte NUL = 0x0;
	public static final byte SOH = 0x1;
	public static final byte STX = 0x2;
	public static final byte EOT = 0x4;	

	private int indexOf(byte b, byte[] array) {
		for (int i = 0; i < array.length; i++) {
			if (array[i] == b) return i;
		}
		return -1;
	}
	
	private static final byte[] HDR = {NUL, NUL, NUL, NUL, NUL, NUL, NUL, SOH, 'Z', '0', '0', STX};
	private static final byte[] HDR2 = {NUL, NUL, NUL, NUL, NUL, NUL, NUL, SOH, '1', '0', '0', STX};
	private static final byte WS_CL = 0x1c;
	private static final byte[] TC_WS = {'G', '1', WS_CL};
	private static final byte[] TC_WS2 = {'G', '2', WS_CL};
	private static final byte[] TC_RS = {'F', '*'};
	private static final byte[] TC_SM = {'E', '$'};
	private static final byte[] TC_WT = {'A', 'A'};
	
	private ByteBuffer in;
	private long lastRead;
	
	private class MarqueeEvent {
		private long timestamp = System.currentTimeMillis();
		final String data;
		public MarqueeEvent(String data) { this.data = data.trim(); }
		public void update() { timestamp = System.currentTimeMillis(); }
//		public long getTimestamp() { return timestamp; }
		public boolean isTimeout() { return System.currentTimeMillis() - timestamp > EVENT_PRESENCE_TIMEOUT; }
		@Override
		public String toString() { 
			return data;
		}
	}

	private Map<String, MarqueeEvent> events = new LinkedHashMap<String, MarqueeEvent>();
	
	public interface MarqueeControllerListener extends TransportListener {
		public void eventAdded(MarqueeControllerProtocol handler, String data);
		public void eventRemoved(MarqueeControllerProtocol handler, String data);
	}

	private MarqueeControllerListener listener;

	private MarqueeControllerProtocol(String label) {
		super(label);
	}
	
	public MarqueeControllerProtocol(String label, String key, String address, int port, NioClientManager manager, MarqueeControllerListener listener) {
		this(label);
		this.listener = listener;
		transport = new PdsClientTransport(key, address, port, this, (TransportListener) listener, manager);
	}

	public MarqueeControllerProtocol(String label, String address, int port, int readTimeout, MarqueeControllerListener listener) {
		this(label);
		this.listener = listener;
		transport = new PdsServerTransport(address, port, readTimeout, this, (TransportListener) listener);
	}

	public MarqueeControllerProtocol(String label, String commPort, int baudRate, int dataBits, int parity, int stopBits, MarqueeControllerListener listener) {
		this(label);
		this.listener = listener;
		transport = new SerialTransport(commPort, baudRate, dataBits, parity, stopBits, this, (TransportListener) listener);
	}

	@Override
	public void dataArrival(byte[] data) {
		try {
			if (in == null) {
				in = ByteBuffer.allocate(data.length).put(data);
				dumpBuffer(in, "NEW");
			} else {
				in.flip();
				dumpBuffer(in, "BEFORE_APPEND");
				in = ByteBuffer.allocate(in.remaining() + data.length).put(in).put(data);
				dumpBuffer(in, "APPEND");
			}
			int writePos = in.position();
			in.flip();
			dumpBuffer(in, "FLIP");
			lastRead = System.currentTimeMillis();
			
			if (indexOf(EOT, in.array()) == -1) {
				in.position(writePos);
				in.limit(in.capacity());
				dumpBuffer(in, "NEED_DATA");
				return; // MessageDecoderResult.NEED_DATA;
			}
					
			if (in.remaining() < HDR.length) {
				throw new IllegalArgumentException(String.format("Data too short: %d", in.remaining()));
			} else if (Arrays.equals(HDR, Arrays.copyOf(in.array(), HDR.length))) {
				byte b[] = new byte[HDR.length];
				in.get(b);
			} else if (Arrays.equals(HDR2, Arrays.copyOf(in.array(), HDR2.length))) {
				byte b[] = new byte[HDR2.length];
				in.get(b);
			} else {
				throw new IllegalArgumentException("Invalid header");
			}				
			
			byte type;
			if (in.remaining() < Math.min(TC_WS.length, TC_RS.length)) {
				throw new IllegalArgumentException(String.format("Data too short: %d", in.remaining()));
			} else if (in.remaining() >= TC_WS.length && Arrays.equals(TC_WS, Arrays.copyOfRange(in.array(), in.position(), in.position() + TC_WS.length))) {
				byte b[] = new byte[TC_WS.length];
				in.get(b);
				type = 'G';
			} else if (in.remaining() >= TC_WS.length && Arrays.equals(TC_WS2, Arrays.copyOfRange(in.array(), in.position(), in.position() + TC_WS.length))) {
				byte b[] = new byte[TC_WS.length];
				in.get(b);
				type = 'G';
			} else if (in.remaining() >= TC_RS.length && Arrays.equals(TC_RS, Arrays.copyOfRange(in.array(), in.position(), in.position() + TC_RS.length))) {
				byte b[] = new byte[TC_RS.length];
				in.get(b);
				type = 'F';
			} else if (in.remaining() >= TC_SM.length && Arrays.equals(TC_SM, Arrays.copyOfRange(in.array(), in.position(), in.position() + TC_RS.length))) {
				byte b[] = new byte[TC_RS.length];
				in.get(b);
				type = 'E';
			} else if (in.remaining() >= TC_WT.length && Arrays.equals(TC_WT, Arrays.copyOfRange(in.array(), in.position(), in.position() + TC_RS.length))) {
				byte b[] = new byte[TC_RS.length];
				in.get(b);
				type = 'A';
			} else {
				throw new IllegalArgumentException("Unsupported type");				
			}
			
			switch (type) {
			case 'G':
				WriteStringMessage event;
				LOG.debug( (event = new WriteStringMessage(in)).toString());
				eventReceived(new MarqueeEvent(event.text));
				break; // MessageDecoderResult.OK;
			case 'F':
				LOG.debug(new ReadStatusMessage(in).toString());
				break; // MessageDecoderResult.OK;
			case 'E':
				LOG.debug(new UnsupportedMessage(in).toString());
				break; // MessageDecoderResult.OK;
			case 'A':
				LOG.debug(new UnsupportedMessage(in).toString());
				break; // MessageDecoderResult.OK;
			default:
				throw new IllegalArgumentException(String.format("Invalid type: 0x%02x", type));
			}
			
			if (in.remaining() == 0) {
				in = null;
			} else {
				in = ByteBuffer.allocate(in.remaining()).put(in);
			}
		} catch (Exception e) {
			LOG.error(e.getMessage());
			LOG.error("pos: {} rem: {} cap: {} lim: {}", in.position(), in.remaining(), in.capacity(), in.limit());
			for (Line l : HexDump.chunks(0, in.array(), 16)) {
				LOG.error(l.getLn(16));
			}
			listener.connectionError(transport, e.getMessage());
			errors++;			
			in = null;
		}
	}

	private void eventReceived(MarqueeEvent marqueeEvent) {
		synchronized(events) {
			MarqueeEvent event = events.get(marqueeEvent.data);
			if (event != null) {
				event.update();
			} else {
				if (marqueeEvent.data.isEmpty()) {
					Iterator<Entry<String, MarqueeEvent>> it = events.entrySet().iterator();
					while (it.hasNext()) {
						MarqueeEvent e = it.next().getValue();
						it.remove();
						LOG.info("[{}]: REMOVED {}", e.data, events.values().toString());
						listener.eventRemoved(this, e.data);
					}
				} else {
					events.put(marqueeEvent.data, marqueeEvent);
					LOG.info("[{}]: ADDED {}", marqueeEvent.data, events.values().toString());
					listener.eventAdded(this, marqueeEvent.data);
					messages++;
					lastMessageTime = System.currentTimeMillis();
				}
			}
		}
	}

	@Override
	public void checkTimeout() {
		if (lastRead != 0 && System.currentTimeMillis() - lastRead > MSG_TIMEOUT) {
			listener.connectionError(transport, "Timeout");
			timeouts++;			
			in = null;
			
			// while disconnected, update event timestamp
			synchronized(events) {
				for (MarqueeEvent e : events.values()) {
					e.update();
				}
			}
			return;			
		}
		
		synchronized(events) {
			Iterator<Entry<String, MarqueeEvent>> it = events.entrySet().iterator();
			while (it.hasNext()) {
				Entry<String, MarqueeEvent> e = it.next();
				if (e.getValue().isTimeout()) {
					MarqueeEvent event = e.getValue();
					it.remove();
					LOG.info("[{}]: TIMEOUT {}", event.data, events.values().toString());
					listener.eventRemoved(this, event.data);
				}
			}
		}
	}
	
	@Override
	public void setReady(boolean ready) {
		messages = errors = timeouts = (int) (lastMessageTime = 0);
	}
	
	private static void dumpBuffer(ByteBuffer b, String prefix) {
		LOG.trace("[{}] pos: {} rem: {} cap: {} lim: {}", prefix, b.position(),b.remaining(), b.capacity(), b.limit());
		for (Line l : HexDump.chunks(0, b.array(), 16)) {
			LOG.trace(l.getLn(16));
		}
	}
}
