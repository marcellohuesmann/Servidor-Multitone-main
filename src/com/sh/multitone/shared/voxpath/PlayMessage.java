package com.sh.multitone.shared.voxpath;


public class PlayMessage extends AppState {
	private static final long serialVersionUID = 1L;

	private MessageList msg = new MessageList();
	
	public PlayMessage() {
		super(StateTypes.MESSAGE);
	}
		
	public MessageList getMsg() {return msg;}
	
}