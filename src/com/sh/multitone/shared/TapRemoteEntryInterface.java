package com.sh.multitone.shared;

public class TapRemoteEntryInterface extends InterfaceBase {
	private static final long serialVersionUID = 1L;
	
	public void setTtl(int i) {set("ttl",i);}
	public int getTtl() {return get("ttl");}
	public void setPrefix(String s) {set("prefix", s);}
	public String getPrefix() {return get("prefix");}
	public void setLength(int i) {set("length",i);}
	public int getLength() {return get("length");}
}