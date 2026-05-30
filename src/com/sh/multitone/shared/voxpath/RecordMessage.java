package com.sh.multitone.shared.voxpath;

public class RecordMessage extends AppState {
	
	private static final long serialVersionUID = 1L;
	private String file;
	private String stopDigits;
	private int maxSilence;
	private int maxTime;
	private boolean preRecordBeep;
	private boolean appendAudio;
	private MessageList msg = new MessageList();
	
	public RecordMessage() {
		super(StateTypes.RECORD);
		file = "";
		stopDigits = "";
		maxSilence = 10;
		maxTime = 120;
		preRecordBeep = true;
		appendAudio = false;
	}
		
	public void setFile(String s) {file = s;}
	public String getFile() {return file;}
	public void setStopDigits(String s) {stopDigits = s;}
	public String getStopDigits() {return stopDigits;}
	public void setMaxSilence(int i) {maxSilence = i;}
	public int getMaxSilence() {return maxSilence;}
	public void setMaxTime(int i) {maxTime = i;}
	public int getMaxTime() {return maxTime;}
	public void setPreRecordBeep(boolean b) {preRecordBeep = b;}
	public boolean isPreRecordBeep() {return preRecordBeep;} 
	public void setAppendAudio(boolean b) {appendAudio = b;}
	public boolean isAppendAudio() {return appendAudio;} 
	public MessageList getMsg() {return msg;}
	
}