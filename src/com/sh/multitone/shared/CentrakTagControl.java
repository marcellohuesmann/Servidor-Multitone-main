package com.sh.multitone.shared;

import com.extjs.gxt.ui.client.data.BaseModel;
import com.sh.multitone.shared.CentrakTag.TagTypes;

public class CentrakTagControl extends BaseModel {
			
	private static final long serialVersionUID = 1L;	

	public CentrakTagControl() { }
	
	public void setCentrakTagControlId(Integer i) {set("id_centrak_tag_control",i);}
	public Integer getCentrakTagControlId() {return get("id_centrak_tag_control");}
	public void setCentrakTagTypeId(int i) {set("id_centrak_tag_type", i);}
	public int getCentrakTagTypeId() {return get("id_centrak_tag_type");}
	public TagTypes getTagType() { return TagTypes.fromId(getCentrakTagTypeId()); }
	public void setTag(int i) {set("tag", i);}
	public int getTag() {return get("tag");}
	public void setRemarks(String s) { set("remarks", s); }
	public String getRemarks() { return get("remarks"); }	
	public void setCreated(long l) { set("created", l); }
	public long getCreated() { return get("created"); }
	public void setLbi(Boolean b) { set("lbi", b); }
	public Boolean getLbi() { return get("lbi"); }
	public void setLastRead(Long l) { set("last_read", l); }
	public Long getLastRead() { return get("last_read"); }
	public void setMonitor(Integer i) { set("monitor", i); }
	public Integer getMonitor() { return get("monitor"); }
	public void setLocation(String s) { set("location", s); }
	public String getLocation() { return get("location"); }	
	public void setAssociation(String s) { set("association", s); }
	public String getAssoctiation() { return get("association"); }
	public void setCheckin(Long l) { set("checkin",l); } 
	public Long getCheckin() { return get("checkin"); }
	
//	public void setSurgeryId(int surgeryId) { set("id_surgery", surgeryId); }
//	public int getSurgeryId() { return get("id_surgery"); }
//	public void setStaffMemberId(int staffMemberId) { set("id_staff_member", staffMemberId); }
//	public int getStaffMemberId() { return get("id_staff_member"); }
//	public void setAssetId(int assetId) { set("id_asset", assetId); }
//	public int getAssetId() { return get("id_asset"); }
//	public void setData(String data) { set("data", data); }
//	public String getData() { return get("data"); }		
	
}