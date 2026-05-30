package com.sh.multitone.shared;

import com.extjs.gxt.ui.client.data.BaseModel;

public class LoggerRecord extends BaseModel {
	
	private static final long serialVersionUID = 1L;	
	
	public enum LogLevel {
		TRACE,
		DEBUG,
		INFO,
		WARN,
		ERROR,
		OFF
	}
	
	public LogLevel forceSerialization;
	
	public LoggerRecord() {}
	public void setLogger(String s) {set("logger",s);}
	public String getLogger() {return get("logger");}
	public void setLogLevel(LogLevel l) {set("level",l);}	
	public LogLevel getLogLevel() {return get("level");}
	public void setEffectiveLevel(LogLevel l) {set("effective", l);}
	public LogLevel getEffectiveLevel(LogLevel l) {return get("effective");}
	
}