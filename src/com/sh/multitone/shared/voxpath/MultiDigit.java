package com.sh.multitone.shared.voxpath;

import com.sh.multitone.shared.voxpath.VoiceMenu.EchoTypes;

public class MultiDigit extends AppState {
	private static final long serialVersionUID = 1L;

	private int timeout;
	private int digits;
	private String stopDigits;
	private EchoTypes echoType;
	private MessageList msg = new MessageList();
	
	public MultiDigit() {
		super(StateTypes.MULTI_DIGIT);
		timeout = 5;
		digits = 5;
		stopDigits = "";
		echoType = EchoTypes.NO_ECHO;
	}
	
	public void setTimeout(int i) {timeout = i;}
	public int getTimeout() {return timeout;}
	public void setDigits(int i) {digits = i;}
	public int getDigits() {return digits;}
	public void setStopDigits(String s) {stopDigits = s;}
	public String getStopDigits() {return stopDigits;}
	public void setEchoType(EchoTypes e) {echoType = e;}
	public EchoTypes getEchoType() {return echoType;} 
	public MessageList getMsg() {return msg;}
	
}