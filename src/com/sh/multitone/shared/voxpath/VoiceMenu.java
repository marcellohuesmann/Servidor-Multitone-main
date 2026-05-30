package com.sh.multitone.shared.voxpath;

public class VoiceMenu extends AppState {

	private static final long serialVersionUID = 1L;
	
	public enum EchoTypes {
		NO_ECHO("Sem eco"),
		DIGIT("Dígito"),
		BEEP("Bipe");
		private String desc;
		private EchoTypes(String desc) {
			this.desc=desc;
		}
		@Override
		public String toString() {return desc;}
	}
	
	private int timeout;
	private int retries;
	private boolean exitOnTimeout;
	private EchoTypes echoType;
	private MessageList msg = new MessageList();
	private MessageList msgError = new MessageList();
	private MessageList msgTimeout = new MessageList();
	
	public VoiceMenu() {
		super(StateTypes.MENU);
		timeout = 5;
		retries = 3;
		exitOnTimeout = false;
		echoType = EchoTypes.NO_ECHO;
	}
	
	public void setTimeout(int i) {timeout = i;}
	public int getTimeout() {return timeout;}
	public void setRetries(int i) {retries = i;}
	public int getRetries() {return retries;}
	public void setExitOnTimeout(boolean b) {exitOnTimeout = b;}
	public boolean isExitOnTimeout() {return exitOnTimeout;}
	public void setEchoType(EchoTypes e) {echoType = e;}
	public EchoTypes getEchoType() {return echoType;} 
	public MessageList getMsg() {return msg;}
	public MessageList getMsgError() {return msgError;}
	public MessageList getMsgTimeout() {return msgTimeout;}
	
}