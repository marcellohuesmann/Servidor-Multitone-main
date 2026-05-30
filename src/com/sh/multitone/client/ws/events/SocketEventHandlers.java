package com.sh.multitone.client.ws.events;

public interface SocketEventHandlers extends
	SocketCloseEventHandler, SocketMessageEventHandler, SocketErrorEventHandler, SocketOpenEventHandler {
}
