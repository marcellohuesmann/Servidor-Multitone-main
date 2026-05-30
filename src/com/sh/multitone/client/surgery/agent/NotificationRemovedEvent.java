package com.sh.multitone.client.surgery.agent;

import com.google.gwt.event.shared.GwtEvent;

public class NotificationRemovedEvent extends GwtEvent<NotificationRemovedEventHandler>{

	public static final Type<NotificationRemovedEventHandler> TYPE = new Type<NotificationRemovedEventHandler>();
	
	private final int notificationId;
	public NotificationRemovedEvent(int notificationIds) { this.notificationId = notificationIds; }
	public int getNotificationId() {return notificationId;}
	
	@Override
	public com.google.gwt.event.shared.GwtEvent.Type<NotificationRemovedEventHandler> getAssociatedType() {
		return TYPE;
	}

	@Override
	protected void dispatch(NotificationRemovedEventHandler handler) {
		handler.onNotificationRemoved(this);
	}

}
