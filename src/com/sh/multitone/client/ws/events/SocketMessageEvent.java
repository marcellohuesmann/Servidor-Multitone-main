package com.sh.multitone.client.ws.events;

import com.google.gwt.event.shared.GwtEvent;

public class SocketMessageEvent extends GwtEvent<SocketMessageEventHandler>{

	public static final Type<SocketMessageEventHandler> TYPE = new Type<SocketMessageEventHandler>();
	
	private final String message;
	
	public SocketMessageEvent(String message) {this.message = message;}
	public String getMessage() {return message;}
	
	@Override
	public com.google.gwt.event.shared.GwtEvent.Type<SocketMessageEventHandler> getAssociatedType() {
		return TYPE;
	}

	@Override
	protected void dispatch(SocketMessageEventHandler handler) {
		handler.onMessage(this);
	}

}
