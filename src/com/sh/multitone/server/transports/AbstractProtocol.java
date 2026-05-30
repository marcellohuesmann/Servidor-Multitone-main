package com.sh.multitone.server.transports;

public abstract class AbstractProtocol {	
	private String label;
    protected AbstractTransport transport;

	protected int messages;               /* Message count */
	protected int timeouts;               /* Timeout count */
	protected int errors;                 /* Error count */
	protected long lastMessageTime;
	
	protected AbstractProtocol(String label) {this.label = label;}

	public int getMessageCount() {return messages;}
	public int getTimeoutCount() {return timeouts;}
	public int getErrorCount() {return errors;}
	public long getLastMessageTime() {return lastMessageTime;}
	
	public abstract void dataArrival(byte[] data);
	public abstract void checkTimeout();
	public abstract void setReady(boolean ready);
	
	public void setLabel(String s) { label = s; }
	public String getLabel() {return label;}
	public AbstractTransport getTransport() {return transport;}
	
	@Override
	public String toString() {
		return label + "[" + transport.type + "]";
	}
}
