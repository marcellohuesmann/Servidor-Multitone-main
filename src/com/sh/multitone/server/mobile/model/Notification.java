package com.sh.multitone.server.mobile.model;

import com.sh.multitone.server.daemons.EventsDaemon.EventItem;
import com.sh.multitone.server.handset.HandsetTask;
import com.sh.multitone.shared.MetaException;

@SuppressWarnings("unused")
public class Notification {
	public enum NotificationTypes { EVENT, TRANSPORT, GENERIC }
	public enum NotificationStatus { PENDING, WAITING, SENT }
	
	private int id;
	private NotificationTypes type;
	private Transport transport;
	private Event event;
	private String title;
	private String message;

	private transient NotificationStatus status = NotificationStatus.PENDING;
	private transient long validity;
	private transient HandsetTask task;
	private transient long sentTime;
	
	public NotificationStatus getStatus() { return status; }
	public void setStatus(NotificationStatus status) { this.status = status; sentTime = System.currentTimeMillis(); }
	public long getValidity() { return validity; }
	public long getSentTime() { return sentTime; }
	public HandsetTask getTask() { return task; }
	
	public Notification(int id, HandsetTask task, String message) {
		if (task.getUser() instanceof EventItem) {
			type = NotificationTypes.EVENT;
			this.event = new Event((EventItem) task.getUser());
		} else if (task.getUser() instanceof com.sh.multitone.server.daemons.TransportsDaemon.Transport) {
			this.transport = new Transport((com.sh.multitone.server.daemons.TransportsDaemon.Transport) task.getUser());
			type = NotificationTypes.TRANSPORT;
		} else {
			throw new IllegalArgumentException("Unknown user object supplied");
		}
		this.id = id;
		this.message = message;
	}

	public Notification(int id, String title, String message, long validity) {
		type = NotificationTypes.GENERIC;
		this.id = id;
		this.title = title;
		this.message = message;
		this.validity = validity;
	}
	
}