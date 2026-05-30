package com.sh.multitone.server.rfid;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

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
import com.sh.multitone.shared.Reader;

public class CardReaderProtocol extends AbstractProtocol {
	private static final Logger LOG = LoggerFactory.getLogger(CardReaderProtocol.class.getName());
	
	public interface ReaderProtocolListener extends TransportListener {
		public void cardRead(CardReaderProtocol handler, long card, int addr);
	}

	private ReaderProtocolListener listener;

	private int id;
	private int ignoredReadCount = 0;
	private int invalidCardCount = 0;
	private int readCount = 0;
	private String lastCardRead = "";
	private String lastReader = "";
	private byte[] buffer = new byte[0];	
	private Map<Integer, Reader> readers = new LinkedHashMap<Integer, Reader>();
	private Map<Integer, Reader> addresses = new LinkedHashMap<Integer, Reader>();
	
	public CardReaderProtocol(String label, String key, String address, int port, NioClientManager manager, ReaderProtocolListener listener) {
		super(label);
		this.listener = listener;
		transport = new PdsClientTransport(key, address, port, this, listener, manager);
	}

	public CardReaderProtocol(String label, String address, int port, int readTimeout, ReaderProtocolListener listener) {
		super(label);
		this.listener = listener;
		transport = new PdsServerTransport(address, port, readTimeout, this, listener);
	}

	public CardReaderProtocol(String label, String commPort, int baudRate, int dataBits, int parity, int stopBits, ReaderProtocolListener listener) {
		super(label);
		this.listener = listener;
		transport = new SerialTransport(commPort, baudRate, dataBits, parity, stopBits, this, listener);
	}

	public void setId(int i) { id = i; }
	public int getId() {return id;}
	public void incIgnoredReadCount() {ignoredReadCount++;}
	public int getIgnoredReadCount() {return ignoredReadCount;}
	public void incInvalidCardCount() {invalidCardCount++;}
	public int getInvalidCardCount() {return invalidCardCount;}
	public void incReadCount() {readCount++;}
	public int getReadCount() {return readCount;}
	public String getLastCardRead() { return lastCardRead; }
	public String getLastReader() { return lastReader; }

	public Map<Integer, Reader> getReaders() {return readers;}
	public Map<Integer, Reader> getAddresses() {return addresses;}

	@Override
	public void setReady(boolean ready) {
		if (ready) {
			// clears all counters
			errors = 0;
			messages = 0;
			lastMessageTime = 0;
			ignoredReadCount = 0;
			invalidCardCount = 0;
			lastCardRead = lastReader = "";
			buffer = new byte[0];
		}		
	}

	@Override
	public void dataArrival(byte[] dataReceived) {		
		int it = 0;
		
		byte[] newBuffer = new byte[buffer.length + dataReceived.length];
		System.arraycopy(buffer, 0, newBuffer, 0, buffer.length);
		System.arraycopy(dataReceived, 0, newBuffer, buffer.length, dataReceived.length);
		buffer = newBuffer;
		
		while (buffer.length > 0) {
			try {
				if (LOG.isTraceEnabled()) {
					LOG.trace("{} CURRENT [{}]:", toString(), it);
					for (Line l : HexDump.chunks(0, buffer, 16))
						LOG.trace("{} {}", toString(), l.getLn(16));
				}

				if (buffer[0] == '#') { // encontrar início da leitura RFID
					String packet = new String(buffer);
					int pos = packet.indexOf('@'); // encontrar final da leitura RFID
					if (pos == -1) {
						LOG.trace("{} Partial response. Waiting...", toString());
						return;
					}
					// Leitura RFID válida: #aHHHH..@
					int address = buffer[1] & 0xff;
					String hex = "";
//					for (int i = 2; i < pos; i++)
//						hex+= String.valueOf((char) buffer[i]);
					for (int i = pos-1; i >=2; i--) 
						hex+= String.valueOf((char) buffer[i]);
					String temp = "";
					for (int i = 0; i < hex.length() - 1; i += 2) {
						String swap = hex.substring(i+1,i+2) + hex.substring(i,i+1);
						temp += swap;
					}
					hex = temp;
					Long card = Long.decode("#" + hex);
					LOG.info("{} Addr:{} Card:{} Number:{}", toString(), address, hex, card);
					if (listener != null) {
						listener.cardRead(this, card, address);
					}
					lastCardRead = card + "";
					lastReader = address + "";
					messages++;
					lastMessageTime = System.currentTimeMillis();
					buffer = Arrays.copyOfRange(buffer, pos+1, buffer.length); 
				} else {
					errors++;
					LOG.error("{} Discarding buffer: unknown start byte. CURRENT [{}]:", toString(), it++);
					for (Line l : HexDump.chunks(0, buffer, 16))
						LOG.error("{} {}", toString(), l.getLn(16));
					buffer = new byte[0];				
				}
			} catch (Exception e) {
				errors++;
				LOG.error(toString() + " Discarding buffer", e);
				for (Line l : HexDump.chunks(0, buffer, 16))
					LOG.error("{} {}", toString(), l.getLn(16));				
				buffer = new byte[0];				
			}					
		}
	}
	
	@Override
	public void checkTimeout() {
		// N/A
	}
}
