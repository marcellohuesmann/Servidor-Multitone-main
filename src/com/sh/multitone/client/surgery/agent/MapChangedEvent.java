package com.sh.multitone.client.surgery.agent;

import com.google.gwt.event.shared.GwtEvent;

public class MapChangedEvent extends GwtEvent<MapChangedEventHandler>{

	public static final Type<MapChangedEventHandler> TYPE = new Type<MapChangedEventHandler>();
	
	private final int mapId;
	public MapChangedEvent(int mapId) { this.mapId = mapId; }
	public int getMapId() {return mapId;}
	
	@Override
	public com.google.gwt.event.shared.GwtEvent.Type<MapChangedEventHandler> getAssociatedType() {
		return TYPE;
	}

	@Override
	protected void dispatch(MapChangedEventHandler handler) {
		handler.onMapChanged(this);
	}

}
