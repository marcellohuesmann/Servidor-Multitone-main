package com.sh.multitone.shared;

import com.extjs.gxt.ui.client.data.BaseModel;

public class InterfaceBase extends BaseModel {
	
	private static final long serialVersionUID = 1L;

	public void setInterface(String s) {set("interface", s);}
	public String getInterface() {return get("interface");}
	public void setSettings(String s) {set("settings", s);}
	public String getSettings() {return get("settings");}
	public void setType(String s) {
		if (s.startsWith("//./"))
			set("type", s.substring(4));
		else
			set("type", s);
	}
	public String getType() { return get("type"); }
	
	public boolean isConnected() {return !((String)get("uptime")).isEmpty();}
	public void setUpTime(String s) {set("uptime",s);}
	public void setLastError(String s) {set("last_error",s);}
	public void setErrorCount(int i) {set("error_count", i);}
	public void setTimeoutCount(int i) {set("timeout_count", i);}
	public void setLastMessageTime(String s) {set("last_message_time",s);}
	public void setMessageCount(int i) {set("message_count",i);}
}