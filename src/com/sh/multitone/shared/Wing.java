package com.sh.multitone.shared;
import com.extjs.gxt.ui.client.data.BaseModel;

public class Wing extends BaseModel {
	private static final long serialVersionUID = 1L;

	public void setIdWing(int i) {set("id_wing",i);}
	public Integer getIdWing() {return get("id_wing");}
	public void setWing(String s) {set("wing", s);}
	public String getWing() {return get("wing");}
	public void setIdRauland(String s) {set("r4", s);}
	public String getIdRauland() {return get("r4");}
	public void setIdBuilding(int i) {set("id_building", i);}
	public int getIdBuilding() {return get("id_building");}
	public void setBuilding(String s) {set("building", s);}
	public String getBuilding() {return get("building");}
	public int getRoomsCount() {return get("rooms_count");}
	public void setRoomsCount(int i) {set("rooms_count", i);}
	public int getBedsCount() {return get("beds_count");}
	public void setBedsCount(int i) {set("beds_count", i);}
	

}
