package com.sh.multitone.client.calendar;

import com.google.gwt.event.shared.GwtEvent;

public class PositionedEvent extends GwtEvent<PositionedEventHandler>{

	public static final Type<PositionedEventHandler> TYPE = new Type<PositionedEventHandler>();
	
	private final Event event;
	public PositionedEvent(Event event) {
		this.event = event;
	}
	public Event getEvent() { return event; }
	
	@Override
	public com.google.gwt.event.shared.GwtEvent.Type<PositionedEventHandler> getAssociatedType() {
		return TYPE;
	}

	@Override
	protected void dispatch(PositionedEventHandler handler) {
		handler.onPositioned(this);
	}
}
