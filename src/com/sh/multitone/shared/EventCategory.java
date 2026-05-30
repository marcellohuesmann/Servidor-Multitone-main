package com.sh.multitone.shared;

import com.extjs.gxt.ui.client.data.BaseModel;

public class EventCategory extends BaseModel {
			
	private static final long serialVersionUID = 1L;

	public EventCategory() {}
	
	public void setIdEventCategory(Integer i) {set("id_event_category",i);}
	public Integer getIdEventCategory() {return get("id_event_category");}
	public void setEventCategory(String s) {set("event_category",s);}
	public String getEventCategory() {return get("event_category");}
	@Override
	public String toString() {return getEventCategory();}

	
}