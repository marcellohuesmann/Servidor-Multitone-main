package com.sh.multitone.shared;

import com.extjs.gxt.ui.client.data.BaseModel;

public class MsfStateReason extends BaseModel {

	private static final long serialVersionUID = 1L;
	
	public enum MsfStateReasonTypes {
		REJECTION("Rejeição"),
		OBSTACLE("Obstáculo");
		public final String name;
		MsfStateReasonTypes(String name) {
			this.name = name;
		}
	}
	
	public int getId() { return get("id_msf_state_reason"); }
	public void setId(int id) { set("id_msf_state_reason", id); }
	public int getTypeId() { return get("id_msf_state_reason_type"); }
	public void setTypeId(int typeId) { set("id_msf_state_reason_type", typeId); }
	public String getName() { return get("msf_state_reason"); } 
	public void setName(String name) { set("msf_state_reason", name); }
	
}
	
