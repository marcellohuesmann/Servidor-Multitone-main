package com.sh.multitone.shared;

import com.extjs.gxt.ui.client.data.BaseModel;

public class TextApplication extends BaseModel {

	private static final long serialVersionUID = 1L;
		
	public void setTextApplicationId(int i) {set("id_text_application", i);}
	public int getTextApplicationId() {return get("id_text_application");}
	public void setTextApplication(String s) {set("text_application", s);}
	public String getTextApplication() {return get("text_application");}
	public void setCode(String s) {set("code", s);}
	public String getCode() {return get("code");}
	@Override
	public String toString() {
		return getTextApplication() + ":" + getTextApplicationId();
	}
} 
 