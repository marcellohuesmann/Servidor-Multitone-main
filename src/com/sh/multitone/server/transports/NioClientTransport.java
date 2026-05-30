package com.sh.multitone.server.transports;

import java.nio.channels.SocketChannel;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class NioClientTransport extends AbstractTransport {
	@SuppressWarnings("unused")
	private static final Logger LOG = LoggerFactory.getLogger(NioClientTransport.class.getName());
	
	// setup properties
	protected String key;
	protected String address;
	protected int port;
	// statistics properties
	private int connectionErrors;
	protected int invalidPacketCount;
//	private AlarmConnectionEmail alarmInterfaceConnection;

	// client properties
	private NioClientManager client;
	private SocketChannel socket;
	private List<byte[]> writeBuffers = new ArrayList<byte[]>();
	private boolean markForDeletion;
	
	public NioClientTransport(String key, String address, int port, AbstractProtocol protocol, TransportListener listener, NioClientManager client) {
		super(protocol, listener, TransportTypes.TcpClient);
		this.key = key;
		this.address = address;
		this.port = port;
		this.client = client;
		client.addClient(this);
	}
		
	public String getKey() {return key;}
	public String getAddress() {return address;}
	public int getPort() {return port;}
	
	public int getConnectionErrors() {return connectionErrors;}
	public int getInvalidPacketCount() {return invalidPacketCount;}
	public List<byte[]> getWriteBuffers() {return writeBuffers;}
	
	public boolean checkTimeout() {
		protocol.checkTimeout();
		return true;
	}	
	
	@Override
	public synchronized void write(byte[] data) {
		writeBuffers.add(data);
		client.requestWrite(socket);
	}
	
	public void connecting() {
		lastError = "Conectando...";
	}		

	public void connectionError(String error) {
		setConnected(false);
		lastError = "Não foi possível estabelecer uma conexão (" + error + ")";
		if (listener != null)
			listener.connectionError(this, lastError);		
	}
	public void connectionDropped() {
		setConnected(false);
		lastError = "A conexão foi encerrada inesperadamente";
		if (listener != null)
			listener.connectionError(this, lastError);		
	}

	public void connectionClosed() {
		setConnected(false);
		lastError = "A interface encerrou a conexão";
		if (listener != null)
			listener.connectionError(this, lastError);		
	}

	public void connectionTimedOut() {
		setConnected(false);
		lastError = "Tempo excedido aguardando reposta da interface";
		if (listener != null)
			listener.connectionError(this, lastError);				
	}

	public void connected(SocketChannel socketChannel) {
		socket = socketChannel;
		setConnected(true);
		listener.connected(this);
	}

	protected void setConnected(boolean connected) {
		protocol.setReady(connected);
		
		if (connected) {
			connectTime = System.currentTimeMillis();
			connectionErrors = 0;
			lastError = "";
		} else {
			connectTime = 0;			
			invalidPacketCount = 0;
			connectionErrors++;
			writeBuffers.clear();
			socket = null;
		}		
	}
	
	public void dataArrival(byte[] response) {		
		protocol.dataArrival(response);
	}

	public void markForDeletion() { markForDeletion = true; }	
	public boolean isMarkedFormDeletion() { return markForDeletion; }
}
