package com.sh.multitone.client.ws.events;

import com.google.gwt.event.shared.EventHandler;

public interface SocketErrorEventHandler extends EventHandler {
	public void onError(SocketErrorEvent event);
}
