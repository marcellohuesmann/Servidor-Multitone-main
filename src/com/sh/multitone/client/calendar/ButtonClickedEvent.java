package com.sh.multitone.client.calendar;

import com.google.gwt.event.shared.GwtEvent;

public class ButtonClickedEvent extends GwtEvent<ButtonClickedEventHandler>{

	public static final Type<ButtonClickedEventHandler> TYPE = new Type<ButtonClickedEventHandler>();
	
	private final String button;
	public ButtonClickedEvent(String button) {
		this.button = button;
	}
	public String getButton() { return button; }
	
	@Override
	public com.google.gwt.event.shared.GwtEvent.Type<ButtonClickedEventHandler> getAssociatedType() {
		return TYPE;
	}

	@Override
	protected void dispatch(ButtonClickedEventHandler handler) {
		handler.onClick(this);
	}
}
