package com.sh.multitone.server.mobile;

import java.util.Calendar;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.sh.multitone.server.handset.HandsetTask;
import com.sh.multitone.server.mobile.model.Notification;
import com.sh.multitone.server.mobile.model.Notification.NotificationStatus;

public class MessageControl {
	private static final Logger LOG = LoggerFactory.getLogger(MessageControl.class.getName());
	private static final int ACK_TIMEOUT = 5000;
	private static final MobileTaskManager MTM = MobileTaskManager.getInstance();
	
	private static int ID_BASE = Math.abs(new Random().nextInt());	
	
	private class Message {
		final String address;
		final Notification notification;
		public Message(String address, Notification notification) {
			this.address = address;
			this.notification = notification;
		}
	}
	private Map<Integer, Message> messages = new ConcurrentHashMap<>();
	
	private synchronized int getNextId() { return ID_BASE++; }
			
	private void remove(int id, String reason) {
		messages.remove(id);
		LOG.info("MSGCTRL: {} [{}]", reason, id);
		LOG.info("MSGCTRL: SIZE={}", messages.size());
	}
	
	public void addMessage(String address, HandsetTask task, String text) {
		int id = getNextId();
		Notification notification = new Notification(id, task, text);
		Message message = new Message(address, notification);
		messages.put(getNextId(), message);
	}
	
	public void addMessage(String address, String title, String text, int validityInSeconds) {
		int id = getNextId();
		Calendar cal = Calendar.getInstance();
		cal.add(Calendar.SECOND, validityInSeconds);
		Notification notification = new Notification(id, title, text, cal.getTimeInMillis());
		Message message = new Message(address, notification);
		messages.put(getNextId(), message);
	}

	public void responseReceived(int id) {			
		Message message = messages.get(id);
		if (message == null) return;
		LOG.debug("MSGCTRL: RESPONSE RECEIVED [{}]", id);
		remove(id, "MESSAGE SENT");
		LOG.info("MSGCTRL: SIZE={}", messages.size());
	}
	
	public void processMessages() {
		for (Entry<Integer, Message> e : messages.entrySet()) {
			int id = e.getKey();
			Message message = e.getValue();
			if (message.notification.getStatus() == NotificationStatus.PENDING) {
				if (MobileHandsetSocket.isReady(message.address)) {
					MobileHandsetSocket.sendNotification(message.address, message.notification);				
				} else if (message.notification.getTask() != null && !MTM.tasks.values().contains(message.notification.getTask())) {
					remove(id, "TASK ENDED");
				} else if (System.currentTimeMillis() > message.notification.getValidity()) {
					remove(id, "NOTIFICATION EXPIRED");								
				}
			} else if (System.currentTimeMillis() - message.notification.getSentTime() > ACK_TIMEOUT) {
				remove(id, "ACK TIMED OUT");
			}
		}
	}
			
	public void clear() { 
		messages.clear();
		LOG.info("MSGCTRL: SIZE={}", messages.size());
	}		
}