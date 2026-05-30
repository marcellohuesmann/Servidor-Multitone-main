package com.sh.multitone.shared.voxpath;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class MessageList implements Serializable {
	private static final long serialVersionUID = 1L;

	private String stopDigits;
	private List<MessageItem> messages = new ArrayList<MessageItem>();

	public MessageList() {
		stopDigits = "@";
	}
			
	public List<MessageItem> getMessages() {
		return messages;
	}
	
	public void setStopDigits(String s) {stopDigits = s;}
	public String getStopDigits() {return stopDigits;}
	public void clone(MessageList that) {
		this.stopDigits = that.stopDigits;
		this.messages.clear();
		for (MessageItem m : that.messages) {
			this.messages.add(new MessageItem(m.getType(), m.getValue()));
		}
	}
}