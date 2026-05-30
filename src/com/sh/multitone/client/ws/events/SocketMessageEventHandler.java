package com.sh.multitone.client.ws.events;

import com.google.gwt.event.shared.EventHandler;

public interface SocketMessageEventHandler extends EventHandler {
	public void onMessage(SocketMessageEvent event);
}
