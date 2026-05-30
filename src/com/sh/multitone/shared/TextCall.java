package com.sh.multitone.shared;

import com.extjs.gxt.ui.client.data.BaseModel;

public class TextCall extends BaseModel {

	private static final long serialVersionUID = 1L;
		
	public void setTextCallId(int i) {set("id_text_call", i);}
	public int getTextCallId() {return get("id_text_call");}
	public void setTextApplicationId(int i) {set("id_text_application", i);}
	public int getTextApplicationId() {return get("id_text_application");}
	public void setTextCall(String s) {set("text_call", s);}
	public String getTextCall() {return get("text_call");}
	public void setDestination(String s) {set("destination", s);}
	public String getDestination() {return get("destination");}
	public void setArguments(String s) {set("arguments", s);}
	public String getArguments() {return get("arguments");}
} 
 