package com.sh.multitone.client.draw2d;

import com.google.gwt.event.shared.GwtEvent;
import com.sh.multitone.shared.voxpath.AppState;

public class ShapeDblClickEvent extends GwtEvent<ShapeDblClickedEventHandler>{

	public static final Type<ShapeDblClickedEventHandler> TYPE = new Type<ShapeDblClickedEventHandler>();
	
	private final AppState state;
	
	public ShapeDblClickEvent(AppState state) {this.state = state;}
	public AppState getState() {return state;}
	
	@Override
	public com.google.gwt.event.shared.GwtEvent.Type<ShapeDblClickedEventHandler> getAssociatedType() {
		return TYPE;
	}

	@Override
	protected void dispatch(ShapeDblClickedEventHandler handler) {
		handler.onShapeDblClicked(this);
	}

}
