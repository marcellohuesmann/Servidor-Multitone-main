package com.sh.multitone.shared.voxpath;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class App implements Serializable  {
	private static final long serialVersionUID = 1L;
	public static final String CURRENT_VERSION = "1.1";

	private int id;
	private String name;
	private String version;
	private String initialState;
	private String messagePath;
	private boolean hangupScriptEnabled;
	private String hangupScript;
	private LinkedHashMap<String,String> vars = new LinkedHashMap<String,String>();
	private List<AppState> states = new ArrayList<AppState>();
	public App() { name = "Nova aplicação"; }		
	public String getVersion() { return version; }
	public void setVersion(String version) { this.version = version; }	
	public void setName(String s) {name=s;}
	public String getName() {return name;}
	public void setId(int id) { this.id = id;}
	public int getId() { return id; }
	public void setInitialState(String s) {initialState=s;}
	public String getInitialState() {return initialState;}
	public void setMessagePath(String s) {messagePath=s;}
	public String getMessagePath() {return messagePath;}
	public void setHangupScriptEnabled(boolean b) {hangupScriptEnabled = b;}
	public boolean isHangupScriptEnabled() {return hangupScriptEnabled;}
	public void setHangupScript(String s) {hangupScript = s;}
	public String getHangupScript() {return hangupScript;}
	public Map<String,String> getVars() {return vars;}
	public List<AppState> getStates() {return states;}
	
	public boolean isUniqueName(String name) {
		for (AppState s : states) {
			if (name.equals(s.getName())) return false;
		}
		return true;
	}	
	public String getUniqueName(String name) {
		int counter = 0;
		String newName = name;
		while (!isUniqueName(newName)) {
			newName = name + "_" + counter++;
		}		
		return newName;
	}
}
