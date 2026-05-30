package com.sh.multitone.server.rauland;


import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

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

public class TapRemoteEntryDeviceProtocol extends AbstractProtocol {
	private static final Logger LOG = LoggerFactory.getLogger(TapRemoteEntryDeviceProtocol.class.getName());

	public interface TapRemoteEntryDeviceListener extends TransportListener {
		public void requestCompleted(TapRemoteEntryDeviceProtocol handler, TapRequest request);
	}
	
	private TapRemoteEntryDeviceListener listener;
	
	public static class TapRequest {
		public static final String REQUEST_ABORTED = "ABORTED";
		public static final String REQUEST_REFUSED = "REFUSED";
		public static final String REQUEST_TIMEOUT = "TIMEOUT";
		public static final String REQUEST_FAILED = "FAILED";
		
		private String response;
		private String address;
		private String message;
		private String source;
		private Object user;
		public Object getUser() { return user; }
		private long time;
		private int ttl;
		public TapRequest(String source, String address, String message, int ttl, Object user) {
			this.source = source;
			this.address = address; 
			this.message = message; 
			this.ttl = ttl;
			this.user = user;
			time = System.currentTimeMillis();
		}
		public String getSource() {return source;}
		public String getAddress() {return address;}
		public String getMessage() {return message;}
		public long getTime() {return time;}
		public int getTtl() {return ttl;}
		
		public boolean decTtl() {return ttl-- > 0;}
		public synchronized void setResponse(String response) {
			if (response == null)
				response = "";
			this.response = response;
			try {this.notifyAll();} catch (Exception e) { }
		}
		public synchronized String getResponse() {
			while (response == null)
				try { wait(); } catch (InterruptedException e) { }
			return response;
		}
		@Override
		public String toString() {
			return "[" + source + "]:[" + address + "]:[" + message + "] TTL: " + ttl;
		}
	}
	
	private List<TapRequest> queue = new CopyOnWriteArrayList<TapRequest>();
	private TapRequest currentRequest;

	/* TAP Control Characters */
	private final static char T_STX =         0x02;        /* Start of text */
	private final static char T_ETX =         0x03;        /* End of text */
	private final static char T_EOT =         0x04;        /* End of transmission */
	private final static char T_ACK =         0x06;        /* Acknowledge */
	private final static char T_NAK =         0x08;        /* Negative acknowledge */
	private final static char T_CR  =         0x0d;        /* Carriage return */
	//	private final static char T_ETB =         0x17;        /* End of transmission block */
	//	private final static char T_SUB =         0x1a;        /* Substitute */
	private final static char T_ESC =         0x1b;        /* Escape */
	//	private final static char T_US  =         0x1f;        /* Unit separator */
	private final static char T_RS  =         0x1e;        /* Record separator */

	/* TAP Timeouts (milliseconds) */
	private final static int t1 = 2000;
	//	private final static int t2 = 1000;
	private final static int t3 = 10000;
	//	private final static int t4 = 4000;
	//	private final static int t5 = 8000;

	/* TAP Retries */
	//	private final static int n1 = 3;
	//	private final static int n2 = 3;
	//	private final static int n3 = 3;

	/* Protocol flags */
	enum ProtocolFlags {
		tfNotImplemented(0x01);      /* No flags implemented yet */
		private int flag;
		private ProtocolFlags(int flag) {this.flag = flag;}
		public int getFlag() {return flag;}
		boolean isSet(int mask) {return (mask & flag) == flag;}
	};

	/* Protocol status */
	enum ProtocolStatus {
		tapNull,        /* Not initialized or aborted */
		tapIdle,        /* Ready to be polled */
		tapLogin,       /* Login request sent */
		tapSend,        /* Ready to receive data */
		tapDisconnect   /* EOT received */
	};

	private ProtocolStatus ps;          /* Current status */

	private int flags = 3;              /* Protocol flags */

	private StringBuffer buffer = new StringBuffer();         /* Byte array protocol buffer */

	private long lastTimer = 0;
	private int activeTimer = 0;
	private int ttl = 1;
	private String prefix = "";
	
	public TapRemoteEntryDeviceProtocol(String label, int tapFlags, String key, String address, int port, NioClientManager manager, TapRemoteEntryDeviceListener listener) {
		super(label);
		flags = tapFlags;
		this.listener = listener;
		transport = new PdsClientTransport(key, address, port, this, listener, manager);
	}

	public TapRemoteEntryDeviceProtocol(String label, int tapFlags, String address, int port, int readTimeout, TapRemoteEntryDeviceListener listener) {
		super(label);
		flags = tapFlags;
		this.listener = listener;
		transport = new PdsServerTransport(address, port, readTimeout, this, listener);
	}

	public TapRemoteEntryDeviceProtocol(String label, int tapFlags, String commPort, int baudRate, int dataBits, int parity, int stopBits, TapRemoteEntryDeviceListener listener) {
		super(label);
		flags = tapFlags;
		this.listener = listener;
		transport = new SerialTransport(commPort, baudRate, dataBits, parity, stopBits, this, listener);
	}

	public void setFlags(int flags) {this.flags = flags;}	
	public int getFlags() {return flags;}
	public void setTtl(int ttl) {this.ttl = ttl;}
	public int getTtl() {return ttl;}
	public void setPrefix(String prefix) {this.prefix = prefix;}
	public String getPrefix() {return prefix;}	
	public List<TapRequest> getQueue() {return queue;}
	
	public TapRequest addRequest(String source, String address, StringBuffer msg, Object user) {
		String message = msg.toString();			
		message = Normalizer.normalize(message, Normalizer.Form.NFD);		
		message = message.replaceAll("\\p{InCombiningDiacriticalMarks}+", "");				
		message = message.replaceAll("[^\\x20-\\x7f]", "");
		msg.setLength(0);
		msg.append(message);
		
		TapRequest request = new TapRequest(source, address, message, ttl, user);
		queue.add(request);
		LOG.trace("New TAP request: {} Queue size: {}", request, queue.size());
		return request;
	}

	@Override
	public void setReady(boolean ready) {
		if (ready) {
			reset();
		} else {
			abort();
		}
	}

	/* Changes to a new state with logging */
	private void stateTransition(ProtocolStatus newState) {
		LOG.debug("{}: {} > {}", this, ps, newState);
		ps = newState;
	}

	/* Aborts the protocol */
	private void abort() {
		// clears all counters
		errors = timeouts = messages = 0;
		lastMessageTime = 0;

		// if is already reset, do nothing
		if (ps == ProtocolStatus.tapNull)
			return;

		// clears the buffer
		LOG.info("{}: Protocol abort", this);

		buffer.setLength(0);
		// transitions to the null state
		stateTransition(ProtocolStatus.tapNull);
		// stops timeout timer
		setTimeout(0);

		// flush the queue
		for (TapRequest tr : queue)
			requestFinished(tr, TapRequest.REQUEST_ABORTED);
		queue.clear();

		// no request pending
		currentRequest = null;
	}

	/* Resets the protocol */
	private void reset() {
		LOG.info("{}: Protocol reset", this);
		// clears the buffer
		buffer.setLength(0);
		// transitions to idle
		stateTransition(ProtocolStatus.tapNull);
		// stops timeout timer
		setTimeout(0);

		// no request pending
		currentRequest = null;		
	}

	@Override
	public void checkTimeout() {
		if (ProtocolStatus.tapNull == ps && queue.size() > 0) {
			stateTransition(ProtocolStatus.tapIdle);
			sendData(new StringBuffer().append(T_CR));
			setTimeout(t1);
			return;
		} else if (activeTimer == 0)
			return;

		if (System.currentTimeMillis() - lastTimer > activeTimer)
			protocolTimeout();
	}

	/* A protocol timeout occurred */
	private void protocolTimeout() {
		LOG.warn("{}: {} Protocol timeout", this, ps);

		// increments the timeouts counter
		timeouts++;

		// resends CR
		if (ps == ProtocolStatus.tapIdle) {
			buffer.setLength(0);
			sendData(new StringBuffer().append(T_CR));
			setTimeout(t1);
			return;
		} else if (ps == ProtocolStatus.tapSend && currentRequest != null) {
			requestFinished(currentRequest, TapRequest.REQUEST_TIMEOUT);
			queue.add(0, currentRequest);
			LOG.trace("{}: Message reinserted into queue {}", this, currentRequest);
		}

		// resets the protocol
		reset();
	}

	/*
	    Protocol write

	    Should be overridden by a subclass.
	    After actually writing to the media, the subclass must call the base class to log the data and start a timeout timer.
	 */
	private void sendData(StringBuffer data) {
		byte[] b = data.toString().getBytes();
		transport.write(b);
		for (Line l : HexDump.chunks(0, b, 16))
			LOG.debug("{}: TX {}", this, l.getLn(16));
	}

	/*
	    Protocol read
	    Called by the transport
	 */
	public void dataArrival(byte[] dataReceived) {
		if (dataReceived.length == 0)
			return;

		lastMessageTime = System.currentTimeMillis();
		
		for (Line l : HexDump.chunks(0, dataReceived, 16))
			LOG.debug("{}: RX {}", this, l.getLn(16));

		// adds data to the protocol buffer
		buffer.append(new String(dataReceived, StandardCharsets.UTF_8));

		// process TAP protocol
		tapProtocol();		
	}

	private void setTimeout(int t) {
		lastTimer = System.currentTimeMillis();
		activeTimer = t;
	}

	private void sendNextMessage() {
		while (!queue.isEmpty()) {
			currentRequest = queue.get(0);
			queue.remove(0);

			if (currentRequest.decTtl()) {
				LOG.info("{}: Sending {}", this, currentRequest);

				stateTransition(ProtocolStatus.tapSend);
				setTimeout(t3);

				Charset utf8charset = Charset.forName("UTF-8");
				Charset iso88591charset = Charset.forName("ISO-8859-1");

				ByteBuffer inputBuffer = ByteBuffer.wrap(currentRequest.message.getBytes());

				// decode UTF-8
				CharBuffer data = utf8charset.decode(inputBuffer);

				// encode ISO-8559-1
				ByteBuffer outputBuffer = iso88591charset.encode(data);
				byte[] outputData = outputBuffer.array();

				ByteBuffer block = ByteBuffer.allocate(1024);
				block.put((byte) T_STX);
				block.put((prefix + currentRequest.address).getBytes());
				block.put((byte) T_CR);
				block.put(outputData);
				block.put((byte) T_CR);
				block.put((byte) T_ETX);
				block.put(checkSum(block).getBytes());
				block.put((byte) T_CR);

				byte[] ar = new byte[block.position()];
				System.arraycopy(block.array(), 0, ar, 0, block.position());

				for (Line l : HexDump.chunks(0, ar, 16))
					LOG.debug("{}: TX {}", this, l.getLn(16));
				transport.write(ar);

				messages++;
				lastMessageTime = System.currentTimeMillis();
				
				return;

				/*
					StringBuffer block = new StringBuffer().append(T_STX).
							append(currentRequest.address).append(T_CR).
							append(currentRequest.message).append(T_CR).append(T_ETX);
					block.append(checkSum(block.toString().getBytes())).append(T_CR);
					sendData(block);
				 */
			} else {
				LOG.warn("{}: Message NOT sent {}", this, currentRequest);
				if (listener != null) {
					currentRequest.setResponse(TapRequest.REQUEST_FAILED);
					listener.requestCompleted(this, currentRequest);
				}
				currentRequest = null;
			}
		}

		LOG.debug("{}: Nothing else to send. EOT", this);
		sendData(new StringBuffer().append(T_EOT).append(T_CR));
		stateTransition(ProtocolStatus.tapDisconnect);
		setTimeout(t3);

	}

	private void requestFinished(TapRequest request, String response) {
		request.setResponse(response);
		if (listener != null)
			listener.requestCompleted(this, request);
	}
	
	/* TAP protocol */
	private void tapProtocol() {
		if (ps == ProtocolStatus.tapIdle) {
			// Idle state expects only ID=
			if (buffer.toString().endsWith("ID=") || buffer.toString().endsWith("ID=\r") || buffer.toString().endsWith("ID=\r\n")) {
				// ID=, login
				buffer.setLength(0);
				sendData(new StringBuffer().append(T_ESC).append("PG1").append(T_CR));	            
				setTimeout(t3);
				stateTransition(ProtocolStatus.tapLogin);
			}
			else {
				LOG.trace("{}: {} Incomplete data received", this, ps);
			}
		}
		else if (ps == ProtocolStatus.tapLogin) {
			// expects a CR ACK CR
			if (buffer.toString().endsWith(new StringBuffer().append(T_CR).append(T_ACK).append(T_CR).append(T_ESC).append("[p").append(T_CR).toString())) {
				buffer.setLength(0);
				sendNextMessage();
			}
			// expects a CR NAK CR
			else if (buffer.toString().endsWith(new StringBuffer().append(T_CR).append(T_NAK).append(T_CR).toString())) {
				buffer.setLength(0);
				LOG.warn("{}: Logon sequence not accepted", this);
				stateTransition(ProtocolStatus.tapIdle);
			} 
			// expects a CR ESC EOT CR	        
			else if (buffer.toString().endsWith( new StringBuffer().append(T_CR).append(T_ESC).append(T_EOT).append(T_CR).toString())) {
				buffer.setLength(0);
				LOG.warn("{}: Logon sequence aborted by Paging Terminal", this);
				stateTransition(ProtocolStatus.tapIdle);
			}
			else {
				LOG.trace("{}: {} Incomplete data received", this, ps);
			}
		}
		else if (ps == ProtocolStatus.tapSend) {
			// expects a CR ESC EOT CR	        
			if (buffer.toString().endsWith( new StringBuffer().append(T_CR).append(T_ESC).append(T_EOT).append(T_CR).toString())) {
				LOG.warn("{}: Message reception aborted by Paging Terminal", this);
				// unblock requester
				requestFinished(currentRequest, TapRequest.REQUEST_REFUSED);
				queue.add(0, currentRequest);
				currentRequest = null;
				buffer.setLength(0);
				setTimeout(0);
				stateTransition(ProtocolStatus.tapIdle);
			} else {
				//Expected: TEXT<CR><ACK>|<NAK>|<RS><CR>
				Pattern rx = Pattern.compile("(.*)\\r(\\x06|\\x08|\\x1e)\\r");
				Matcher m = rx.matcher(buffer.toString());
				if (m.matches()) {
					if (m.group(2).equals(String.valueOf(T_ACK))) {
						LOG.info("{}: Message accepted {}", this, currentRequest);
						buffer.setLength(0);
						// unblock requester
						requestFinished(currentRequest, m.group(1));
						sendNextMessage();
					} else if (m.group(2).equals(String.valueOf(T_NAK))) {
						LOG.warn("{}: Message not acknowledged {}", this, currentRequest);
						buffer.setLength(0);
						// unblock requester
						requestFinished(currentRequest, m.group(1));
						LOG.trace("{}: Message reinserted into queue {}", this, currentRequest);
						queue.add(0, currentRequest);
						currentRequest = null;
						sendNextMessage();
					} else if (m.group(2).equals(String.valueOf(T_RS))) {						
						LOG.warn("{}: Message rejected {}", this, currentRequest);
						buffer.setLength(0);
						// unblock requester
						requestFinished(currentRequest, m.group(1));
						sendNextMessage();
					} else {
						LOG.trace("{}: {} Incomplete data received", this, ps);
					}
				} else {
					LOG.trace("{}: {} Incomplete data received", this, ps);
				}
			}
		} else if (ps == ProtocolStatus.tapDisconnect) {
			if (buffer.toString().endsWith( new StringBuffer().append(T_ESC).append(T_EOT).append(T_CR).toString())) {
				buffer.setLength(0);
				stateTransition(ProtocolStatus.tapNull);
				setTimeout(0);
			} else {
				LOG.trace("{}: {} Incomplete data received", this, ps);
			}			
		} else {
			// unexpected data received
			LOG.error("{}: {} Unexpected data", this, ps);
			buffer.setLength(0);
			errors++;
		}
	}

	/* TAP checksum */
	private String checkSum(ByteBuffer msg) {
		// as described in specs
		int sum = 0;
		for (int i = 0; i < msg.position() ; i++) {
			sum += msg.get(i) & 0x7f;
			if (msg.get(i) == T_ETX)
				break;
		}

		int c3 = (sum & 0x0f) & 0xff;
		int c2 = ((sum & 0xf0) >> 4) & 0xff;
		int c1 = ((sum & 0xf00) >> 8) & 0xff;

		StringBuffer check = new StringBuffer();
		check.append((char) (c1 + 0x30)).append((char) (c2 + 0x30)).append((char) (c3 + 0x30));
		return check.toString();
	}
}
