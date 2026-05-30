package com.sh.multitone.client.ws.events;

import com.google.gwt.event.shared.GwtEvent;

public class SocketCloseEvent extends GwtEvent<SocketCloseEventHandler>{

	public static final Type<SocketCloseEventHandler> TYPE = new Type<SocketCloseEventHandler>();
	
	private final int code;
	private final String reason;
	private final boolean wasClean;
	
	public SocketCloseEvent(int code, String reason, boolean wasClean) {this.code = code; this.reason = reason; this.wasClean = wasClean;}
	public int getCode() {return code;}
	public String getReason() {return reason;}
	public boolean wasClean() {return wasClean;}
	
	@Override
	public com.google.gwt.event.shared.GwtEvent.Type<SocketCloseEventHandler> getAssociatedType() {
		return TYPE;
	}

	@Override
	protected void dispatch(SocketCloseEventHandler handler) {
		handler.onClose(this);
	}

}
