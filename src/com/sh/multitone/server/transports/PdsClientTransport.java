package com.sh.multitone.server.transports;

import java.util.Arrays;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.sh.multitone.server.util.HexDump;
import com.sh.multitone.server.util.HexDump.Line;

public class PdsClientTransport extends NioClientTransport {
	private static final Logger LOG = LoggerFactory.getLogger(PdsClientTransport.class.getName());
	
	private static final byte IEC = (byte) 255;
	private static final byte STX = 2;
	private static final byte CR = 13;
	private static final byte[] PDSVERSIONREQ = {IEC,STX,'X',CR};
	
	private long heartBeatInterval = 10000;
	private long heartBeatTimeout = 2000;
	private boolean heartBeatPending;
	private long lastHeartBeatTime;
	
	protected byte[] readBuffer = new byte[0];
	
	public PdsClientTransport(String key, String address, int port, AbstractProtocol protocol, TransportListener listener, NioClientManager client) {
		super(key ,address, port, protocol, listener, client);
		type = TransportTypes.PdsClient;
	}
	
	public void setHeartBeatInterval(long heartBeatInterval) {this.heartBeatInterval = heartBeatInterval;}
	public void setHeartBeatTimeout(long heartBeatTimeout) {this.heartBeatTimeout = heartBeatTimeout;}
//	public AlarmConnectionEmail getAlarmInterfaceConnection() {return alarmInterfaceConnection;}
//	public void setAlarmInterfaceConnection(AlarmConnectionEmail alarm) {alarmInterfaceConnection = alarm;}
	
	@Override
	public boolean checkTimeout() {
		protocol.checkTimeout();
		
		if (heartBeatInterval == 0 || !isConnected())
			return true;
		long now = System.currentTimeMillis();

		if (lastHeartBeatTime == 0) {
			lastHeartBeatTime = now;
			heartBeatPending = false;
			return true;
		} 

		if (heartBeatPending) {
			if ( (now - lastHeartBeatTime) > heartBeatTimeout) {
				heartBeatPending = false;
				return false;
			}
		} else {
			if ( (now - lastHeartBeatTime) > heartBeatInterval) {
				lastHeartBeatTime = now;
				heartBeatPending = true;
				write(PDSVERSIONREQ);
			}
		}
		
		return true;
	}	
	
	@Override
	protected void setConnected(boolean connected) {
		super.setConnected(connected);
		if (!connected) {
			heartBeatPending = false;
			lastHeartBeatTime = 0;
			invalidPacketCount = 0;
			readBuffer = new byte[0];
		}		
	}
	
	public void dataArrival(byte[] response) {
		byte[] newBuffer = new byte[readBuffer.length + response.length];
		System.arraycopy(readBuffer, 0, newBuffer, 0, readBuffer.length);
		System.arraycopy(response, 0, newBuffer, readBuffer.length, response.length);
		readBuffer = newBuffer;

		int it = 0;
		while (readBuffer.length > 0) {
			try {
				if (LOG.isTraceEnabled()) {
					LOG.trace("{} CURRENT [{}]:", toString(), it);
					for (Line l : HexDump.chunks(0, readBuffer, 16))
						LOG.trace("{} {}", toString(), l.getLn(16));
				}

				// encontrar IEC em qualquer posição do pacote
				int posIec = find(readBuffer, IEC, -1);
				if (posIec != -1) {				
					if (posIec == readBuffer.length-1) {
						LOG.trace("{} Partial response. Waiting...", toString());
						return;
					}
					else if (readBuffer[posIec+1] != STX) {
						invalidPacketCount++;
						LOG.error("{} Discarding buffer: unexpected response. CURRENT [{}]:", toString(), it++);
						for (Line l : HexDump.chunks(0, readBuffer, 16))
							LOG.error("{} {}", toString(), l.getLn(16));
						readBuffer = new byte[0];						
					}
					else {
						int posCr = find(readBuffer, CR, posIec);
						if (posCr == -1) {
							LOG.trace("{} Partial response. Waiting...", toString());
							return;
						} else {
							// processa resposta da interface
							String ack = new String(Arrays.copyOfRange(readBuffer, posIec+2, posCr));
							LOG.trace("{} PDS: {}", toString(), ack);
							heartBeatPending = false;
							lastHeartBeatTime = System.currentTimeMillis();
							// remove resposta do buffer:
							byte[] beforeIec = Arrays.copyOfRange(readBuffer, 0, posIec); // bytes antes de IEC
							byte[] afterCr = Arrays.copyOfRange(readBuffer, posCr+1, readBuffer.length); // bytes após CR
							readBuffer = new byte[beforeIec.length + afterCr.length]; // novo buffer
							System.arraycopy(beforeIec, 0, readBuffer, 0, beforeIec.length);
							System.arraycopy(afterCr, 0, readBuffer, beforeIec.length, afterCr.length);							
						}
					}
				} 
				else {
					break;
				}
			} catch (Exception e) {
				invalidPacketCount++;
				LOG.error(toString() + " Discarding buffer", e);
				for (Line l : HexDump.chunks(0, readBuffer, 16))
					LOG.error("{} {}", toString(), l.getLn(16));				
				readBuffer = new byte[0];				
			}					
		}
		
		if (readBuffer.length > 0) {
			if (heartBeatInterval != 0)
				lastHeartBeatTime = System.currentTimeMillis();

			protocol.dataArrival(readBuffer);
			readBuffer = new byte[0];
		}		
	}
	
	private int find(byte[] src, byte b, int start) {
		try {
			for (int i = start+1; i < src.length; i++)
				if (src[i] == b)
					return i;
		} catch (Exception e) {
			LOG.error("find", e);
		}
		return -1;
	}
}
