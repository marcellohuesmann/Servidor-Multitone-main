package com.sh.multitone.client.calendar;

import com.google.gwt.event.shared.GwtEvent;

public class ResizedEvent extends GwtEvent<ResizedEventHandler>{

	public static final Type<ResizedEventHandler> TYPE = new Type<ResizedEventHandler>();
	
	private final Event event;
	public ResizedEvent(Event event) {
		this.event = event;
	}
	public Event getEvent() { return event; }
	
	@Override
	public com.google.gwt.event.shared.GwtEvent.Type<ResizedEventHandler> getAssociatedType() {
		return TYPE;
	}

	@Override
	protected void dispatch(ResizedEventHandler handler) {
		handler.onResized(this);
	}
}
