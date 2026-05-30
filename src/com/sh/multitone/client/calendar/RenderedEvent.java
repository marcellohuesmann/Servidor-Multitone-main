package com.sh.multitone.client.calendar;

import com.google.gwt.event.shared.GwtEvent;

public class RenderedEvent extends GwtEvent<RenderedEventHandler>{

	public static final Type<RenderedEventHandler> TYPE = new Type<RenderedEventHandler>();
	
	private final Event event;
	public RenderedEvent(Event event) {
		this.event = event;
	}
	public Event getEvent() { return event; }
	
	@Override
	public com.google.gwt.event.shared.GwtEvent.Type<RenderedEventHandler> getAssociatedType() {
		return TYPE;
	}

	@Override
	protected void dispatch(RenderedEventHandler handler) {
		handler.onRendered(this);
	}
}
