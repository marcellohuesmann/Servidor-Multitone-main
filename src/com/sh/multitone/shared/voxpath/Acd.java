package com.sh.multitone.shared.voxpath;

public class Acd extends AppState {
	private static final long serialVersionUID = 1L;

	private int queueId;
	private int legTimeout;
	private boolean autoAnswer;
	private boolean eavesDrop;
	private String announceScript;
	private MessageList waitList = new MessageList();
	public Acd() {
		super(StateTypes.ACD);
		legTimeout = 10;
	}
			
	public void setQueueIdId(int i) {queueId = i;}
	public int getQueueIdId() {return queueId;}
	public void setLegTimeout(int i) {legTimeout = i;}
	public int getLegTimeout() {return legTimeout;}
	public void setAutoAnswer(boolean b) {autoAnswer = b;}
	public boolean isAutoAnswer() {return autoAnswer;}
	public void setEavesDrop(boolean b) {eavesDrop = b;}
	public boolean isEavesDrop() {return eavesDrop;}
	public void setAnnounceScript(String s) {announceScript = s;}
	public String getAnnounceScript() {return announceScript;}
	public MessageList getWaitList() {return waitList;}
}