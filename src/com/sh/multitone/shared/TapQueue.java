package com.sh.multitone.shared;

import com.extjs.gxt.ui.client.data.BaseModel;

public class TapQueue extends BaseModel {
	
	private static final long serialVersionUID = 1L;

	public void setSource(String s) {set("source", s);}
	public void setMessage(String s) {set("message", s);}
	public void setAddress(String s) {set("address", s);}
	public void setTtl(int i) {set("ttl",i);}
	public void setTime(String s) {set("time",s);}
}