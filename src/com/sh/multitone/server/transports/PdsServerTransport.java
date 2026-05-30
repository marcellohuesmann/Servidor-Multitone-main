package com.sh.multitone.server.transports;

import java.util.Arrays;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.sh.multitone.server.util.HexDump;
import com.sh.multitone.server.util.HexDump.Line;

public class PdsServerTransport extends NioServerTransport {
	private static final Logger LOG = LoggerFactory.getLogger(PdsServerTransport.class.getName());

	private static final byte IEC = (byte) 255;
	private static final byte STX = 2;
	private static final byte CR = 13;
	private static final byte[] PDSVERSIONREQ = {IEC,STX,'X',CR};
	
	protected byte[] readBuffer = new byte[0];
	
	public PdsServerTransport(String host, int port, int readTimeout, AbstractProtocol protocol, TransportListener listener) {
		super(host, port, readTimeout, protocol, listener);
	}
	
	@Override
	protected void dataArrival(byte[] response) {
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
						for (Line l : HexDump.chunks(0, readBuffer, 16)) {
							LOG.error("{} {}", toString(), l.getLn(16));
						}
						readBuffer = new byte[0];						
					}
					else {
						int posCr = find(readBuffer, CR, posIec);
						if (posCr == -1) {
							LOG.trace("{} Partial response. Waiting...", toString());
							return;
						} else {
							// processa solicitação da interface
							String ack = new String(Arrays.copyOfRange(readBuffer, posIec+2, posCr));
							LOG.trace("{} PDS: {}", toString(), ack);
							// remove solicitação do buffer:
							byte[] beforeIec = Arrays.copyOfRange(readBuffer, 0, posIec); // bytes antes de IEC
							byte[] afterCr = Arrays.copyOfRange(readBuffer, posCr+1, readBuffer.length); // bytes após CR
							readBuffer = new byte[beforeIec.length + afterCr.length]; // novo buffer
							System.arraycopy(beforeIec, 0, readBuffer, 0, beforeIec.length);
							System.arraycopy(afterCr, 0, readBuffer, beforeIec.length, afterCr.length);
							// responder
							write(PDSVERSIONREQ);
						}
					}
				} 
				else {
					break;
				}
			} catch (Exception e) {
				invalidPacketCount++;
				LOG.error(toString() + " Discarding buffer", e);
				for (Line l : HexDump.chunks(0, readBuffer, 16)) {
					LOG.error("{} {}", toString(), l.getLn(16));	
				}
				readBuffer = new byte[0];				
			}					
		}
		
		if (readBuffer.length > 0) {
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
