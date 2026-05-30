package com.sh.multitone.server.rauland;


import java.nio.charset.StandardCharsets;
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

public class TapPagingTerminalProtocol extends AbstractProtocol {
	private static final Logger LOG = LoggerFactory.getLogger(TapPagingTerminalProtocol.class.getName());
	
	public interface TapPagingTerminalListener extends TransportListener {
		public boolean messageReceived(TapPagingTerminalProtocol handler, String address, String msg);
	}
    private TapPagingTerminalListener listener;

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
//	private final static int t1 = 2000;
//	private final static int t2 = 1000;
//	private final static int t3 = 10000;
	private final static int t4 = 4000;
	private final static int t5 = 8000;

	/* TAP Retries */
//	private final static int n1 = 3;
//	private final static int n2 = 3;
	private final static int n3 = 3;
	
    /* Protocol flags */
    enum ProtocolFlags {
        tfNoChecksum(0x01),    /* Ignores checksum */
        tfNoRcvTimeout(0x02),  /* Disables EOT / Message arrival timer */
        tfNoLogin(0x4),        /* Skips login sequence */
        tfForceLogin(0x8),	   /* Force loin sequence */
        tfIdleLogin(0x10);	   /* Receive ESC PG1 EOT when Idle */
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
        tapReceive,     /* Ready to receive data */
        tapDisconnect   /* EOT received */
    };
    	
    private ProtocolStatus ps;          /* Current status */

    private String pager;
    private int flags = 3;              /* Protocol flags */
    private int tapRetries;             /* Tap retries */

    private StringBuffer buffer = new StringBuffer();         /* Byte array protocol buffer */
    
    private long lastTimer = 0;
    private int activeTimer = 0;
        
	public TapPagingTerminalProtocol(String label, int tapFlags, String key, String address, int port, NioClientManager manager, TapPagingTerminalListener listener) {
		super(label);
		flags = tapFlags;
		this.listener = listener;
		transport = new PdsClientTransport(key, address, port, this, (TransportListener) listener, manager);
	}

	public TapPagingTerminalProtocol(String label, int tapFlags, String address, int port, int readTimeout, TapPagingTerminalListener listener) {
		super(label);
		flags = tapFlags;
		this.listener = listener;
		transport = new PdsServerTransport(address, port, readTimeout, this, (TransportListener) listener);
	}

	public TapPagingTerminalProtocol(String label, int tapFlags, String commPort, int baudRate, int dataBits, int parity, int stopBits, TapPagingTerminalListener listener) {
		super(label);
		flags = tapFlags;
		this.listener = listener;
		transport = new SerialTransport(commPort, baudRate, dataBits, parity, stopBits, this, (TransportListener) listener);
	}

	public void setPager(String pager) {this.pager = pager;}
	public String getPager() {return pager;}

	public void setFlags(int flags) {this.flags = flags;}	
	public int getFlags() {return flags;}
	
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
	    // check NoLogin flag 1st
	    if (newState == ProtocolStatus.tapIdle && ProtocolFlags.tfNoLogin.isSet(flags)) {
	        LOG.trace("{}: tfNoLogin set: ignoring tapIdle, jumping to tapReceive", this);
	        newState = ProtocolStatus.tapReceive;
	    }
	    LOG.debug("{}: {} > {}", this, ps, newState);
	    ps = newState;
	    tapRetries = 0;
	}
	
	/* Aborts the protocol */
	private void abort() {
	    // clears all counters
	    errors = timeouts = messages = tapRetries = 0;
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
	}

	/* Resets the protocol */
	private void reset() {
	    LOG.info("{}: Protocol reset", this);
	    // clears the buffer
	    buffer.setLength(0);
	    // transitions to idle
	    stateTransition(ProtocolStatus.tapIdle);
	    // stops timeout timer
	    setTimeout(0);
	}

	@Override
	public void checkTimeout() {		
		if (activeTimer == 0)
			return;
		
		if (System.currentTimeMillis() - lastTimer > activeTimer)
			protocolTimeout();
	}
	
	/* A protocol timeout occurred */
	private void protocolTimeout() {
	    LOG.warn("{}: {} Protocol timeout", this, ps);

	    // increments the timeouts counter
	    timeouts++;

	    // tapLogin: resends ID= up to n3 times
	    if (ps == ProtocolStatus.tapLogin && ProtocolFlags.tfForceLogin.isSet(flags)) {
	        if (++tapRetries < n3) {
	        	buffer.setLength(0);
	            sendData(new StringBuffer("ID="));
	            setTimeout(t5);
	            return;
	        }
	    }

	    // send timeout
	    sendData(new StringBuffer("501 Timeout").append(T_CR).append(T_ESC).append(T_EOT).append(T_CR));
	    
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
	
	/* TAP protocol */
	private void tapProtocol() {
	    if (ps == ProtocolStatus.tapLogin || (ps == ProtocolStatus.tapIdle && ProtocolFlags.tfIdleLogin.isSet(flags))) {
	        // expects a PG1 login response
	        if (buffer.toString().equals( new StringBuffer().append(T_ESC).append("PG1").append(T_CR).toString())) {
	            buffer.setLength(0);
	            sendData(new StringBuffer("110 1.8").append(T_CR).append("Multitone Pager Gateway").append(T_CR).append(T_ACK).append(T_CR).append(T_ESC).append("[p").append(T_CR));
	            stateTransition(ProtocolStatus.tapReceive);
	            // enables receive timeout
	            if (ProtocolFlags.tfNoRcvTimeout.isSet(flags))
	                setTimeout(0);
	            else
	                setTimeout(t4);
	        }
	        // expects an EOT	        
	        else if (buffer.toString().endsWith( new StringBuffer().append(T_EOT).append(T_CR).toString())) {
	            buffer.setLength(0);
	            sendData(new StringBuffer("115 Disconnected").append(T_CR).append(T_ESC).append(T_EOT).append(T_CR));
	            stateTransition(ProtocolStatus.tapIdle);
	            setTimeout(0);
	        }
	        // Unexpected data	        
	        else if (!new StringBuffer().append(T_ESC).append("PG1").append(T_CR).toString().contains(buffer.toString()) && !buffer.toString().contains(String.valueOf(T_EOT))) {
	            LOG.error("{}: {} Unexpected data", this, ps);
	            errors++;
	            // resends ID= up to n3 times
	            if (++tapRetries < n3) {
	                buffer.setLength(0);
	                sendData(new StringBuffer("ID="));
	                setTimeout(t5);
	            }
	            else {
	                sendData(new StringBuffer("507 Invalid logon").append(T_CR).append(T_ESC).append(T_EOT).append(T_CR));
	                reset();
	            }
	        }
	        else
	            LOG.trace("{}: {} Incomplete data received", this, ps);
	    }
	    else if (ps == ProtocolStatus.tapIdle) {
	        // Idle state expects only CR
	        if (!buffer.toString().equals(String.valueOf(T_CR))) {
	            LOG.error("{}: {} Unexpected data", this, ps);
	            // increment error count
	            errors++;
	            if (ProtocolFlags.tfForceLogin.isSet(flags) && ++tapRetries < n3) {
	                // if not exceeded, force a login sequence
	                buffer.setLength(0);
	                sendData(new StringBuffer("ID="));
	                setTimeout(t5);
	                stateTransition(ProtocolStatus.tapLogin);
	            }
	            else
	                reset();
	        }
	        else {
	            // CR OK, login
	            buffer.setLength(0);
	            sendData(new StringBuffer("ID="));	            
	            setTimeout(t5);
	            stateTransition(ProtocolStatus.tapLogin);
	        }
	    }
	    else if (ps == ProtocolStatus.tapReceive) {
	        //Expected: STX field1 CR field2 CR ETX checksum CR
			Pattern rx = Pattern.compile("\\x02(.*)\\r(.*)\\r\\x03(.*)\\r+");
			Matcher m = rx.matcher(buffer.toString());
	        if (m.matches()) {
	            LOG.debug("{}: Field 1: {} Field 2: {} Checksum: {}", this, m.group(1), m.group(2), m.group(3));
	            if (checkSum(buffer.toString(), m.group(3))) {
	                // increment request counter
	                messages++;
	                lastMessageTime = System.currentTimeMillis();
	                // message received:
	                boolean accepted = true;
	                if (listener != null) {
	                	try {
	                		accepted = listener.messageReceived(this, m.group(1), m.group(2));
	                	} catch (Exception e) {
	                		LOG.error("messageReceived", e);
	                	}
	                }
	                
	                if (accepted)
	                	sendData(new StringBuffer("211 Page accepted").append(T_CR).append(T_ACK).append(T_CR));
	                else
	                	sendData(new StringBuffer("511 Invalid Pager ID").append(T_CR).append(T_RS).append(T_CR));
	                // reenable the timeout timer
	                if (ProtocolFlags.tfNoRcvTimeout.isSet(flags))
	                    setTimeout(0);
	                else
	                    setTimeout(t4);
	            }
	            else {
	                // checksum error
	                sendData(new StringBuffer("514 Checksum error").append(T_CR).append(T_NAK).append(T_CR));
	                // reenable the timeout timer
	                if (ProtocolFlags.tfNoRcvTimeout.isSet(flags))
	                    setTimeout(0);
	                else
	                    setTimeout(t4);
	                errors++;
	            }
	            buffer.setLength(0);	            
	        }
//	        else if (buffer.toString().endsWith(new StringBuffer().append(T_EOT).append(T_CR).toString()))  {
	        else if (buffer.toString().contains(new StringBuffer().append(T_EOT).append(T_CR).toString()))  {
	            // no more messages, disconnect
	            buffer.setLength(0);
	            sendData(new StringBuffer("115 Disconnected").append(T_CR).append(T_ESC).append(T_EOT).append(T_CR));
	            stateTransition(ProtocolStatus.tapIdle);
	            setTimeout(0);
	        }
	        else if (buffer.toString().startsWith(new StringBuffer().append(T_STX).toString()) || buffer.toString().contains(new StringBuffer().append(T_EOT).toString())) {
	            // partial msg received - wait for more
	            LOG.trace("{}: {} Incomplete data received", this, ps);
	        } 
	        else if (ProtocolFlags.tfNoRcvTimeout.isSet(flags) && (buffer.toString().equals( new StringBuffer().append(T_ESC).append("PG1").append(T_CR).toString()))) {
	            buffer.setLength(0);
	            sendData(new StringBuffer("110 1.8").append(T_CR).append("Multitone Pager Gateway").append(T_CR).append(T_ACK).append(T_CR).append(T_ESC).append("[p").append(T_CR));
	            stateTransition(ProtocolStatus.tapReceive);
	            // enables receive timeout
	            if (ProtocolFlags.tfNoRcvTimeout.isSet(flags))
	                setTimeout(0);
	            else
	                setTimeout(t4);
	        } else {
	            // unexpected data received
	            LOG.error("{}: {} Unexpected data", this, ps);
	            sendData(new StringBuffer("502 Bad transaction block").append(T_CR).append(T_EOT).append(T_CR));
	            errors++;
	            reset();
	        }
	    }

	}

	/* TAP checksum */
	boolean checkSum(String ba, String cs) {
	    // ignore it?
	    if (ProtocolFlags.tfNoChecksum.isSet(flags))
	        return true;
	    // as described in specs
	    int sum = 0;
	    for (int i = 0; i < ba.length(); i++) {
	        sum += ba.charAt(i) & 0x7f;
	        if (ba.charAt(i) == T_ETX)
	            break;
	    }

	    int c3 = (sum & 0x0f) & 0xff;
	    int c2 = ((sum & 0xf0) >> 4) & 0xff;
	    int c1 = ((sum & 0xf00) >> 8) & 0xff;

	    StringBuffer check = new StringBuffer();
		check.append((char) (c1 + 0x30)).append((char) (c2 + 0x30)).append((char) (c3 + 0x30));

		if (!cs.contentEquals(check)) {
			LOG.error("{}: cs={} sum={} c1={} c2={} c3={} check={}",this, cs, sum, c1, c2, c3, check);
			return false;
		}

	    return true;
	}
}
