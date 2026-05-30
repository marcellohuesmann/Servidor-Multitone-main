package com.sh.multitone.shared;

public class ReaderInterface extends InterfaceBase {
	
	private static final long serialVersionUID = 1L;

	public ReaderInterface() {}
	public void setIdInterface(int i) {set("id_interface",i);}
	public Integer getIdInterface() {return get("id_interface");}		
	public void setReadersCount(int i) {set("readers_count",i);}
	public Integer getReadersCount() {return get("readers_count");}

	public void setReadCount(int i) {set("read_count",i);}
	public void setIgnoredReadCount(int i) {set("ignored_read_count", i);}
	public void setInvalidCardCount(int i) {set("invalid_card_count", i);}
	public void setLastCardRead(String lastCardRead) {set("last_card_read", lastCardRead);}
	public void setLastReader(String lastReader) {set("last_reader", lastReader);}
	
}