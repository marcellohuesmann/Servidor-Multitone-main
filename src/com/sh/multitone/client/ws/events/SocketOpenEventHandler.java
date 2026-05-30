package com.sh.multitone.client.ws.events;

import com.google.gwt.event.shared.EventHandler;

public interface SocketOpenEventHandler extends EventHandler {
	public void onOpen(SocketOpenEvent event);
}
