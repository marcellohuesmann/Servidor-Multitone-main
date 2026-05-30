package com.sh.multitone.server.handset;

import java.util.Calendar;

import com.sh.multitone.shared.task.HandsetScreen;

public class MessageItem {
	private String address;
	private HandsetTask handsetTask;
	private long validity;
	private HandsetScreen handsetScreen;
	private String text;
	private int alertType;
	private int id;

	
	public MessageItem(String address, String text, HandsetTask handsetTask, int validityInSeconds) {
		this.address = address;
		this.text = text;
		this.handsetTask = handsetTask;
		Calendar cal = Calendar.getInstance();
		cal.add(Calendar.SECOND, validityInSeconds);
		this.validity = cal.getTimeInMillis();
	}
	
	public MessageItem(String address, HandsetScreen handsetScreen, HandsetTask handsetTask, int validityInSeconds) {
		this.address = address;
		this.handsetScreen = handsetScreen;
		this.handsetTask = handsetTask;
		Calendar cal = Calendar.getInstance();
		cal.add(Calendar.SECOND, validityInSeconds);
		this.validity = cal.getTimeInMillis();
	}

	public MessageItem(String address, String text, int alertType, HandsetTask handsetTask, int validityInSeconds) {
		this.address = address;
		this.text = text;
		this.alertType = alertType;
		this.handsetTask = handsetTask;
		Calendar cal = Calendar.getInstance();
		cal.add(Calendar.SECOND, validityInSeconds);
		this.validity = cal.getTimeInMillis();
	}

	public MessageItem(String address, int id, int validityInSeconds) {
		this.address = address;
		this.id = id;
		Calendar cal = Calendar.getInstance();
		cal.add(Calendar.SECOND, validityInSeconds);
		this.validity = cal.getTimeInMillis();
	}

	public String getText() { return text; }
	public HandsetScreen getHandsetScreen() { return handsetScreen; }
	public String getAddress() { return address; }
	public long getValidity() { return validity; }
	public HandsetTask getHandsetTask() { return handsetTask; }
	public int getAlertType() { return alertType; }
	public int getId() { return id; }
	public void setId(int id) { this.id = id; }
}