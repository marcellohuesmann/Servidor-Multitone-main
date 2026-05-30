package com.sh.multitone.client.surgery.agent;

import com.google.gwt.event.shared.EventHandler;

public interface RoomStateChangedEventHandler extends EventHandler {
	public void onRoomStateChanged(RoomStateChangedEvent event);
}
