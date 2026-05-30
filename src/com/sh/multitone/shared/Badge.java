package com.sh.multitone.shared;

import com.extjs.gxt.ui.client.data.BaseModel;

public class Badge extends BaseModel {

	private static final long serialVersionUID = 1L;
	private boolean allocated;
	public void setIdBadge(int i) {set("id_badge",i);}
	public Integer getIdBadge() {return get("id_badge");}
	public void setBadge(Long l) {set("badge",l);}
	public Long getBadge() {return get("badge");}
	public void setBadgeName(String s) {set("badge_name",s);}
	public String getBadgeName() {return get("badge_name");}
	public boolean isAllocated() {return allocated;}
	public void setAllocated(boolean allocated) { this.allocated = allocated; }
	
	@Override
	public String toString() {
		return "{" + getBadge() + " (" + getBadgeName() + ")}";
	}
}