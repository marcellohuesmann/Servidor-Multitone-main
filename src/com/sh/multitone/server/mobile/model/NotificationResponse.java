package com.sh.multitone.server.mobile.model;

import com.sh.multitone.server.daemons.EventsDaemon.EventItem;

@SuppressWarnings("unused")
public class NotificationResponse {
	static class Result {
		private int id;
		private String response;
	}
	private Result notification;
	public int getId() { return notification.id; }
	public String getResponse() { return notification.response; }
}