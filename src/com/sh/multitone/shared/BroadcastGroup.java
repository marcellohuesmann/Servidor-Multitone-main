package com.sh.multitone.shared;

import com.extjs.gxt.ui.client.data.BaseModel;

public class BroadcastGroup extends BaseModel {
	private static final long serialVersionUID = 1L;
	public void setIdGroup(int i) {set("id_broadcast_group", i);}
	public int getIdGroup() {return get("id_broadcast_group");}
	public void setGroup(String s) {set("broadcast_group",s);}
	public String getGroup() {return get("broadcast_group");}	
	public void setHandsetList(String s) {set("handset_list", s);}
	public String getHandsetList() {return get("handset_list");}
	public void setGroupTypeId(int groupTypeId) { set("id_staff_group_type", groupTypeId); }
	public int getGroupTypeId() { return get("id_staff_group_type"); }
	public void setGroupType(String groupType) { set("staff_group_type", groupType); }
	public String getGroupType() { return get("staff_group_type"); }
}
