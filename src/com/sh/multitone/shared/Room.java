package com.sh.multitone.shared;
import com.extjs.gxt.ui.client.data.BaseModel;

public class Room extends BaseModel {
	private static final long serialVersionUID = 1L;

	public void setIdWing(int i) {set("id_wing",i);}
	public Integer getIdWing() {return get("id_wing");}
	public void setWing(String s) {set("wing", s);}
	public String getWing() {return get("wing");}
 	public void setIdRoom(int i) {set("id_room",i);}
	public Integer getIdRoom() {return get("id_room");}
	public void setRoom(String s) {set("room", s);}
	public String getRoom() {return get("room");}
	public void setIdRauland(String s) {set("r4", s);}
	public String getIdRauland() {return get("r4");}
	public void setBedsCount(int i) {set("beds_count",i);}
	public int GetBedsCount() {return get("beds_count");}
}
