package com.sh.multitone.shared;

import com.extjs.gxt.ui.client.data.BaseModel;

public class SupervisorAlarm extends BaseModel {
	private static final long serialVersionUID = 1L;
	public void setIdSupervisorProfile(int i) {set("id_supervisor_profile", i);}
	public int getIdSupervisorProfile() {return get("id_supervisor_profile");}
	public void setHandset(String s) {set("handset",s);}
	public String getHandset() {return get("handset");}
	public void setAddress(String s) {set("address", s);}
	public String getAddress() {return get("address");}
	public void setGroupList(String s) {set("group_list", s);}
	public String getGroupList() {return get("group_list");}
	public void setGroupIds(String s) {set("group_ids", s);}
	public String getGroupIds() {return get("group_ids");}
}
