package com.sh.multitone.client.ws.events;

import com.google.gwt.event.shared.GwtEvent;

public class SocketOpenEvent extends GwtEvent<SocketOpenEventHandler>{

	public static final Type<SocketOpenEventHandler> TYPE = new Type<SocketOpenEventHandler>();
	
	@Override
	public com.google.gwt.event.shared.GwtEvent.Type<SocketOpenEventHandler> getAssociatedType() {
		return TYPE;
	}

	@Override
	protected void dispatch(SocketOpenEventHandler handler) {
		handler.onOpen(this);
	}

}
