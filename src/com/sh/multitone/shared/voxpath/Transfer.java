package com.sh.multitone.shared.voxpath;

public class Transfer extends AppState {
	
	private static final long serialVersionUID = 1L;

	private int timeout;
	private boolean dialplan;
	private String destination;
	private MessageList msg = new MessageList();
	
	public Transfer() {
		super(StateTypes.TRANSFER);
		timeout = 30;
		dialplan = true;
		destination = "";
	}
	
	public void setTimeout(int i) {timeout = i;}
	public int getTimeout() {return timeout;}
	public void setUseDiaplan(boolean b) {dialplan = b;}
	public boolean isUseDialplan() {return dialplan;}
	public void setDestination(String s) {destination = s;}
	public String getDestination() {return destination;}
	public MessageList getMsg() {return msg;}
	
}