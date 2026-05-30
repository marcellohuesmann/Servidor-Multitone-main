package com.sh.multitone.client.calendar;

import com.google.gwt.core.client.JavaScriptObject;
import com.google.gwt.event.shared.GwtEvent;

public class DroppedEvent extends GwtEvent<DroppedEventHandler>{

	public static final Type<DroppedEventHandler> TYPE = new Type<DroppedEventHandler>();
	
	private final String oldResourceId;
	private final String newResourceId;
	private final Event event;
	private final JavaScriptObject control;
	public DroppedEvent(String oldResourceId, String newResourceId, Event event, JavaScriptObject control) {
		this.oldResourceId = oldResourceId; 
		this.newResourceId =  newResourceId;
		this.event = event;
		this.control = control;
	}
	public String getOldResourceId() { return oldResourceId; }
	public String getNewResourceId() { return newResourceId; }
	public Event getEvent() { return event; }
	public JavaScriptObject getDragAndDropControl() { return control; }
	
	@Override
	public com.google.gwt.event.shared.GwtEvent.Type<DroppedEventHandler> getAssociatedType() {
		return TYPE;
	}

	@Override
	protected void dispatch(DroppedEventHandler handler) {
		handler.onEventDrop(this);
	}
}
