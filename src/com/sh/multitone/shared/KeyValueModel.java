package com.sh.multitone.shared;

import com.extjs.gxt.ui.client.data.BaseModel;

@SuppressWarnings("serial")
public class KeyValueModel extends BaseModel {
	public KeyValueModel() {		
	}
	public KeyValueModel(Integer key, String value) {
		set("id", key);
		set("value", value);
	}
	
	public void setKey(int i) {set("id",i);}
	public Integer getKey() {return get("id");}
	public void setValue(String s) {set("value",s);}
	public String getValue() {return get("value");}
	
	@Override
	public String toString() {
		return "[" + getKey() + ": " + getValue();
	}
}