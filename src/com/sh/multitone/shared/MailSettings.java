package com.sh.multitone.shared;

import com.extjs.gxt.ui.client.data.BaseModel;

public class MailSettings extends BaseModel {
	
	private static final long serialVersionUID = 1L;

	public enum MailSecurity {
		NENHUMA,
		TLS_SSL,
		STARTTLS
	}
	public MailSecurity forceSerialization;
	
	public MailSettings() {}
	public void setServer(String s) {set("server",s);}
	public String getServer() {return get("server");}	
	public void setPort(int i) {set("port",i);}
	public Integer getPort() {return get("port");}
	public void setUser(String s) {set("user",s);}
	public String getUser() {return get("user");}
	public void setPassword(String s) {set("password",s);}
	public String getPassword() {return get("password");}
	public void setFrom(String s) {set("from",s);}
	public String getFrom() {return get("from");}
	public void setSecurity(MailSecurity s) {set("security",s);}
	public MailSecurity getSecurity() {return get("security");}
}