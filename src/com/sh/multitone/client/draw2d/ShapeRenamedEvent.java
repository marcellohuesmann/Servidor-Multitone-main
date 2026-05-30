package com.sh.multitone.client.draw2d;

import com.google.gwt.event.shared.GwtEvent;
import com.sh.multitone.shared.voxpath.AppState;

public class ShapeRenamedEvent extends GwtEvent<ShapeRenamedEventHandler>{

	public static final Type<ShapeRenamedEventHandler> TYPE = new Type<ShapeRenamedEventHandler>();
	
	private final String newName;
	private final AppState state;
	
	public ShapeRenamedEvent(String newName, AppState state) {this.newName = newName; this.state = state;}
	public String getNewName() {return newName;}
	public AppState getState() {return state;}
	
	@Override
	public com.google.gwt.event.shared.GwtEvent.Type<ShapeRenamedEventHandler> getAssociatedType() {
		return TYPE;
	}

	@Override
	protected void dispatch(ShapeRenamedEventHandler handler) {
		handler.onShapeRenamed(this);
	}

}
