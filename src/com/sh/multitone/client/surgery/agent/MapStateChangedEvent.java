package com.sh.multitone.client.surgery.agent;

import com.google.gwt.event.shared.GwtEvent;
import com.sh.multitone.shared.SurgeryMap.SurgeryMapStates;

public class MapStateChangedEvent extends GwtEvent<MapStateChangedEventHandler>{

	public static final Type<MapStateChangedEventHandler> TYPE = new Type<MapStateChangedEventHandler>();
	
	private SurgeryMapStates state;
	private int userId;
	
	public MapStateChangedEvent(SurgeryMapStates state, int userId) {
		this.state = state;
		this.userId = userId;
	}

	public SurgeryMapStates getMapState() { return state; }
	public int getUserId() { return userId; }
	
	@Override
	public com.google.gwt.event.shared.GwtEvent.Type<MapStateChangedEventHandler> getAssociatedType() {
		return TYPE;
	}

	@Override
	protected void dispatch(MapStateChangedEventHandler handler) {
		handler.onMapStateChanged(this);
	}

}
