package com.sh.multitone.client.surgery.agent;

import com.google.gwt.event.shared.GwtEvent;

public class SurgeryRemovedEvent extends GwtEvent<SurgeryRemovedEventHandler>{

	public static final Type<SurgeryRemovedEventHandler> TYPE = new Type<SurgeryRemovedEventHandler>();
	
	private final int surgeryId;
	public SurgeryRemovedEvent(int notificationIds) { this.surgeryId = notificationIds; }
	public int getSurgeryId() {return surgeryId;}
	
	@Override
	public com.google.gwt.event.shared.GwtEvent.Type<SurgeryRemovedEventHandler> getAssociatedType() {
		return TYPE;
	}

	@Override
	protected void dispatch(SurgeryRemovedEventHandler handler) {
		handler.onSurgeryRemoved(this);
	}

}
