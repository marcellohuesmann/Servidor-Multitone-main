package com.sh.multitone.client.ws.events;

import com.google.gwt.event.shared.EventHandler;

public interface SocketCloseEventHandler extends EventHandler {
	public void onClose(SocketCloseEvent event);
}
