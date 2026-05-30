package com.sh.multitone.shared;


public class TapPagingTerminalInterface extends InterfaceBase {
	
	private static final long serialVersionUID = 1L;

	public void setIdInterface(int i) {set("id_interface",i);}
	public Integer getIdInterface() {return get("id_interface");}	
	public void setFlags(int i) {set("flags",i);}
	public int getFlags() {return get("flags");}
	public void setPager(String s) {set("pager",s);}
	public String getPager() {return get("pager");}

	public void setInvalidPagerCount(int i) {set("invalid_pager_count", i);}

}