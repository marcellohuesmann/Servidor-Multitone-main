package com.sh.multitone.client.calendar;

import com.google.gwt.event.shared.GwtEvent;

public class ClickedEvent extends GwtEvent<ClickedEventHandler>{

	public static final Type<ClickedEventHandler> TYPE = new Type<ClickedEventHandler>();
	
	private final Event event;
	public ClickedEvent(Event event) {
		this.event = event;
	}
	public Event getEvent() { return event; }
	
	@Override
	public com.google.gwt.event.shared.GwtEvent.Type<ClickedEventHandler> getAssociatedType() {
		return TYPE;
	}

	@Override
	protected void dispatch(ClickedEventHandler handler) {
		handler.onClick(this);
	}
}
