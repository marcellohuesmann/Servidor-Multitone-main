package com.sh.multitone.client.ws.events;

import com.google.gwt.event.shared.GwtEvent;

public class SocketErrorEvent extends GwtEvent<SocketErrorEventHandler>{

	public static final Type<SocketErrorEventHandler> TYPE = new Type<SocketErrorEventHandler>();
	
	private final String error;
	
	public SocketErrorEvent(String error) {this.error = error;}
	public String getError() {return error;}
	
	@Override
	public com.google.gwt.event.shared.GwtEvent.Type<SocketErrorEventHandler> getAssociatedType() {
		return TYPE;
	}

	@Override
	protected void dispatch(SocketErrorEventHandler handler) {
		handler.onError(this);
	}

}
