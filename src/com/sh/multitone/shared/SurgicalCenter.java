package com.sh.multitone.shared;

import com.extjs.gxt.ui.client.data.BaseModel;

public class SurgicalCenter extends BaseModel {
	
	private static final long serialVersionUID = 1L;
	
	public void setId(int i) {set("id_surgical_center",i);}
	public Integer getId() {return get("id_surgical_center");}	
	public void setName(String s) {set("surgical_center",s);}
	public String getName() {return get("surgical_center");}
	
}