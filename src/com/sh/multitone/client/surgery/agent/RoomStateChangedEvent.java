package com.sh.multitone.client.surgery.agent;

import com.google.gwt.event.shared.GwtEvent;

public class RoomStateChangedEvent extends GwtEvent<RoomStateChangedEventHandler>{

	public static final Type<RoomStateChangedEventHandler> TYPE = new Type<RoomStateChangedEventHandler>();
	
	public RoomStateChangedEvent() { }
	
	@Override
	public com.google.gwt.event.shared.GwtEvent.Type<RoomStateChangedEventHandler> getAssociatedType() {
		return TYPE;
	}

	@Override
	protected void dispatch(RoomStateChangedEventHandler handler) {
		handler.onRoomStateChanged(this);
	}

}
