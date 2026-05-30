package com.sh.multitone.server.transports;

public abstract class AbstractTransport {
	public interface TransportListener {
		public void connectionError(AbstractTransport iface, String error);
		public void connected(AbstractTransport iface);
	}
	
	public enum TransportTypes {
		TcpClient("TCP/IP"), PdsClient("PDS"), Serial("RS232"), TcpServer("TCP/IP Server");
		public final String label;
		TransportTypes(String label) {this.label = label;}
		@Override
		public String toString() {return label;}
	}
	
	protected AbstractProtocol protocol;
	protected TransportListener listener;
	protected TransportTypes type;
	protected Object userData;
	AbstractTransport(AbstractProtocol protocol, TransportListener listener, TransportTypes type) {
		this.type = type;
		this.protocol = protocol;
		this.listener = listener;
	}
	public abstract void write(byte[] data);
	
	protected long connectTime;
	protected String lastError = "";
	public boolean isConnected() {return connectTime != 0;}
	public long getConnectTime() {return connectTime;}
	public String getLastError() {return lastError;}
	public void setUserData(Object userData) {this.userData = userData;}
	public Object getUserData() {return userData;}
	
	@Override
	public String toString() {return protocol.getLabel() + "[" + type + "]";}
}
