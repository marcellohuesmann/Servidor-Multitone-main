package com.sh.multitone.client.surgery.agent;

import com.google.gwt.event.shared.GwtEvent;

public class NotificationReceivedEvent extends GwtEvent<NotificationReceivedEventHandler>{

	public static final Type<NotificationReceivedEventHandler> TYPE = new Type<NotificationReceivedEventHandler>();
	
	private final int notificationId;
	public NotificationReceivedEvent(int notificationIds) { this.notificationId = notificationIds; }
	public int getNotificationId() {return notificationId;}
	
	@Override
	public com.google.gwt.event.shared.GwtEvent.Type<NotificationReceivedEventHandler> getAssociatedType() {
		return TYPE;
	}

	@Override
	protected void dispatch(NotificationReceivedEventHandler handler) {
		handler.onNotificationReceived(this);
	}

}
