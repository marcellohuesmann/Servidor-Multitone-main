package com.sh.multitone.shared;

import com.extjs.gxt.ui.client.data.BaseModel;

public class StaffGroup extends BaseModel {

	private static final long serialVersionUID = 1L;

	public enum StaffGroupTypes { 
		CODES("Códigos"),
		TRANSPORT("Transporte");
		public final String desc;
		StaffGroupTypes(String desc) { this.desc = desc;}		
	};
	
	public StaffGroup() { }
	
	public void setIdStaffGroup(int i) {set("id_staff_group", i);}
	public int getIdStaffGroup() {return get("id_staff_group");}
	public void setIdStaffGroupType(int i) {set("id_staff_group_type", i);}
	public int getIdStaffGroupType() {return get("id_staff_group_type");}
	public void setStaffGroup(String s) {set("staff_group",s);}
	public String getStaffGroup() {return get("staff_group");}
	
	public StaffGroupTypes forceSerialization;
}
