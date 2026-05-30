package com.sh.multitone.shared;
import com.extjs.gxt.ui.client.data.BaseModel;

public class Bed extends BaseModel {
	private static final long serialVersionUID = 1L;
	private transient MvIntegration integration = new MvIntegration();
	
	public void setIdBuilding(int i) {set("id_building", i);}
	public Integer getIdBuilding() {return get("id_building");}
	public void setBuilding(String s) {set("building", s);}
	public String getBuilding() {return get("building");}
	public void setIdWing(int i) {set("id_wing",i);}
	public Integer getIdWing() {return get("id_wing");}
	public void setWing(String s) {set("wing", s);}
	public String getWing() {return get("wing");}
	public void setIdRoom(int i) {set("id_room",i);}
	public Integer getIdRoom() {return get("id_room");}
	public void setRoom(String s) {set("room", s);}
	public String getRoom() {return get("room");}
	public void setIdBed(int i) {set("id_bed",i);}
	public Integer getIdBed() {return get("id_bed");}
	public void setBed(String s) {set("bed", s);}
	public String getBed() {return get("bed");}
	public void setBeds(int beds) { set("beds", beds); }
	public int getBeds() { return get("beds"); }
	public void setIdRauland(String s) {set("r4", s);}
	public String getIdRauland() {return get("r4");}
	public void setIdRaulandRoom(String s) {set("r4_room", s);}
	public String getIdRaulandRoom() {return get("r4_room");}
	public void setIdRaulandWing(String s) {set("r4_wing", s);}
	public String getIdRaulandWing() {return get("r4_wing");}
	public void setExtension(String s) {set("extension", s);}
	public String getExtension() {return get("extension");}
	public void setIdMv(String id) {set("id_mv_bed", id);}
	public String getIdMv() {return get("id_mv_bed");}
	public void setHl7(String s) { set("hl7", s); }
	public String getHl7() {return get("hl7");}
	public void setIdReader(Integer i) {set("id_reader",i);}
	public Integer getIdReader() {return get("id_reader");}
	public MvIntegration getMvIntegration() { return integration; }
	public void setR5Ext(String extension) { set("r5_ext", extension); }
	public String getR5Ext() { return get("r5_ext"); }
	public void setR5ExtRoom(String extension) { set("r5_ext_room", extension); }
	public String getR5ExtRoom() { return get("r5_ext_room"); }
	public void setR5ExtWing(String extension) { set("r5_ext_wing", extension); }
	public String getR5ExtWing() { return get("r5_ext_wing"); }
	public void setSmartHospitality(String sh) { set("smart_hospitality", sh); }
	public String getSmartHospitality() { return get("smart_hospitality"); }
	public void setTransportMaxTime(int maxTime) { set("transport_max_time", maxTime); }
	public int getTransportMaxTime() { return get("transport_max_time"); }
	public void setSurgicalCenterId(int surgicalCenterId) { set("id_surgical_center", surgicalCenterId); }
	public int getSurgicalCenterId() { return get("id_surgical_center"); }
	
	@Override
	public String toString() {return getWing() + "-" + getRoom() + ":" + getBed();}
}
