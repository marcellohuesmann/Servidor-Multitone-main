package com.sh.multitone.client.surgery.agent;

import com.google.gwt.event.shared.EventHandler;

public interface NotificationReceivedEventHandler extends EventHandler {
	public void onNotificationReceived(NotificationReceivedEvent event);
}
