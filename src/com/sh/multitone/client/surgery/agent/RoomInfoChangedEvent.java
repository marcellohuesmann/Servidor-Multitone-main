package com.sh.multitone.client.surgery.agent;

import com.google.gwt.event.shared.GwtEvent;

public class RoomInfoChangedEvent extends GwtEvent<RoomInfoChangedEventHandler>{

	public static final Type<RoomInfoChangedEventHandler> TYPE = new Type<RoomInfoChangedEventHandler>();
	
	public RoomInfoChangedEvent() { }
	
	@Override
	public com.google.gwt.event.shared.GwtEvent.Type<RoomInfoChangedEventHandler> getAssociatedType() {
		return TYPE;
	}

	@Override
	protected void dispatch(RoomInfoChangedEventHandler handler) {
		handler.onRoomInfoChanged(this);
	}

}
