package com.sh.multitone.shared;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import com.extjs.gxt.ui.client.data.BaseModel;
import com.sh.multitone.shared.StaffGroup.StaffGroupTypes;

public class HandsetRecord extends BaseModel {
	public enum HandsetModels { 
		GENERIC("76xx, 77xx", 1),
		MANDOWN("7640, 7740", 2),
		MOBILE("Mobile", 3);
		public final String desc;
		public final int id;
		HandsetModels(String desc, int id) { this.desc = desc; this.id = id; }
		public static HandsetModels fromId(int id) {
			for (HandsetModels hm : values()) {
				if (hm.id == id) return hm;
			}
			return null;
		}
	}
	
	private static final long serialVersionUID = 1L;
	
	private List<BroadcastGroup> groups = new ArrayList<BroadcastGroup>();
	
	public HandsetRecord() { set("groups", groups); }

	public void setHandsetId(int i) {set("id_handset", i);}
	public int getHandsetId() {return get("id_handset");}
	public void setHandset(String s) {set("handset",s);}
	public String getHandset() {return get("handset");}
	public void setAddress(String s) {set("address", s);}
	public String getAddress() {return get("address");}
	
	public List<BroadcastGroup> getGroups() { return get("groups"); }
	
//	public void setGroupList(String s) {set("group_list", s);}
//	public String getGroupList() {return get("group_list");}
//	public void setGroupIds(String s) {set("group_ids", s);}
//	public String getGroupIds() {return get("group_ids");}
		
	public void setCheckDate(String s) {set("check_date", s);}
	public void setCheckElapsed(String s) {set("check_elapsed", s);}
	public void setBattery(Integer i) {set("battery",i);}
	public void setCharging(Boolean b) {set("charging",b);}
	public void setSensor(Integer s) {set("sensor",s);}
	public void setRpn(int i, String l) {set("rpn" + i, l);}
	public void setRssi(int i, Integer l) {set("rssi" + i, l);}
	public void setUserName(String username) {set("staff_member", username); }
	public void setLoginId(Integer i) { set("id_staff_member", i); }
	public Integer getLoginId() { return get("id_staff_member"); }
	public void setHandsetModelId(int handsetModelId) { set("id_handset_model", handsetModelId); }
	public int getHandsetModelId() { return get("id_handset_model"); }
	
	public void setGroups(String names, String ids, String transports) {
		List<BroadcastGroup> g = new ArrayList<BroadcastGroup>();
		try {			
			String an[] = names.split(",");
			String ai[] = ids.split(",");
			String at[] = transports.split(",");
			for (int i = 0; i < an.length; i++ ) {
				BroadcastGroup group = new BroadcastGroup();
				group.setGroup(an[i]);
				group.setIdGroup(Integer.parseInt(ai[i]));
				group.setGroupTypeId(at[i].equals("1") ? StaffGroupTypes.TRANSPORT.ordinal() : StaffGroupTypes.CODES.ordinal());
				g.add(group);
			}
		} catch (Exception e) {			
		}
		
		if (g.size() > 0) {
			groups.clear();
			groups.addAll(g);
		}
	}
	
	public String getGroupNames() {
		String g = "";
		Iterator<BroadcastGroup> it = groups.iterator();
		while (it.hasNext()) {
			g += it.next().getGroup();
			if (it.hasNext()) g += ",";
		}
		return g;
	}

	public String getGroupNames(StaffGroupTypes groupType) {
		String g = "";
		Iterator<BroadcastGroup> it = groups.iterator();
		while (it.hasNext()) {
			BroadcastGroup bg = it.next();			
			if (bg.getGroupTypeId() != groupType.ordinal()) continue;
			if (!g.isEmpty()) g+= ",";
			g += bg.getGroup();
		}
		return g;
	}

	public List<Integer> getGroupIds() {
		List<Integer> ids = new ArrayList<Integer>();
		for (BroadcastGroup g : groups) {
			ids.add(g.getIdGroup());
		}
		return ids;
	}
	
	public List<Integer> getGroupIds(StaffGroupTypes groupType) {
		List<Integer> ids = new ArrayList<Integer>();
		for (BroadcastGroup g : groups) {
			if (g.getGroupTypeId() == groupType.ordinal()) ids.add(g.getIdGroup());
		}
		return ids;
	}

	public boolean isMember(int id) {
		for (BroadcastGroup g : groups) {
			if (g.getIdGroup() == id) return true;
		}
		return false;
	}
	
	public boolean isStaffGroupType(StaffGroupTypes groupType) {
		for (BroadcastGroup g : groups) {
			if (g.getGroupTypeId() == groupType.ordinal()) return true;
		}
		return false;		
	}	
}
