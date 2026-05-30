package com.sh.multitone.shared;

import com.extjs.gxt.ui.client.data.BaseModel;

public class CentrakTag extends BaseModel {
			
	private static final long serialVersionUID = 1L;
	
	public enum TagTypes {
		PATIENT(1, "Paciente"),
		STAFF(2, "Equipe"),
		ASSET(3, "Equipamento");
		public final int id;
		public final String desc;
		TagTypes(int id, String desc) {this.id=id; this.desc = desc;}
		public static TagTypes fromId(int id) {
			for (TagTypes s : TagTypes.values()) {
				if (s.id == id) return s;
			}
			return null;
		}
	}

	public CentrakTag() { }
	
	public void setCentrakTagId(Integer i) {set("id_centrak_tag",i);}
	public Integer getCentrakTagId() {return get("id_centrak_tag");}
	public void setCentrakTagTypeId(int i) {set("id_centrak_tag_type", i);}
	public int getCentrakTagTypeId() {return get("id_centrak_tag_type");}
	public TagTypes getTagType() { return TagTypes.fromId(getCentrakTagTypeId()); }
	public void setTag(int i) {set("tag", i);}
	public int getTag() {return get("tag");}
	public void setSurgeryId(int surgeryId) { set("id_surgery", surgeryId); }
	public int getSurgeryId() { return get("id_surgery"); }
	public void setStaffMemberId(int staffMemberId) { set("id_staff_member", staffMemberId); }
	public int getStaffMemberId() { return get("id_staff_member"); }
	public void setAssetId(int assetId) { set("id_asset", assetId); }
	public int getAssetId() { return get("id_asset"); }
	public void setData(String data) { set("data", data); }
	public String getData() { return get("data"); }
		
	@Override
	public String toString() {return getData() + " (" + getTag() + ")"; }
	
}