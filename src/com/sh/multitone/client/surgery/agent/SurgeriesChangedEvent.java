package com.sh.multitone.client.surgery.agent;

import java.util.ArrayList;
import java.util.List;

import com.google.gwt.event.shared.GwtEvent;

public class SurgeriesChangedEvent extends GwtEvent<SurgeriesChangedEventHandler>{

	public static final Type<SurgeriesChangedEventHandler> TYPE = new Type<SurgeriesChangedEventHandler>();

	private List<Integer> surgeriesIds = new ArrayList<Integer>();
	
	public SurgeriesChangedEvent(String ids) {
		for (String s : ids.split(",")) {
			surgeriesIds.add(Integer.parseInt(s.trim()));
		}
	}
	
	public List<Integer> getSurgeriesIds() { return surgeriesIds; }
	
	@Override
	public com.google.gwt.event.shared.GwtEvent.Type<SurgeriesChangedEventHandler> getAssociatedType() {
		return TYPE;
	}

	@Override
	protected void dispatch(SurgeriesChangedEventHandler handler) {
		handler.onSurgeriesChanged(this);
	}

}
