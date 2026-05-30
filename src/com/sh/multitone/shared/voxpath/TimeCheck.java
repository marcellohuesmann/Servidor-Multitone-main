package com.sh.multitone.shared.voxpath;

public class TimeCheck extends AppState {
	
	private static final long serialVersionUID = 1L;

	private int timeCheckId;
	private boolean playExtraMessage;
	
	public TimeCheck() {
		super(StateTypes.TIME_CHECK);
		playExtraMessage = false;
	}
		
	public void setTimeCheckId(int i) {timeCheckId = i;}
	public int getTimeCheckId() {return timeCheckId;}
	public void setPlayExtraMessage(boolean b) {playExtraMessage = b;}
	public boolean isPlayExtraMessage() {return playExtraMessage;} 
	
}