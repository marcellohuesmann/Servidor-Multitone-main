package com.sh.multitone.shared;

import java.util.ArrayList;
import java.util.List;

import com.extjs.gxt.ui.client.data.BaseModel;

public class StaffMember extends BaseModel {

	private static final long serialVersionUID = 1L;

	public enum StaffDevices { 
		REGISTRATION("Matrícula", "registration"), 
		CARD("Cartão", "card"), 
		PAGER("Pager", "pager");
		public final String desc;
		public final String field;
		StaffDevices(String desc, String field) { this.desc = desc; this.field = field;}
	}
	private List<StaffGroup> staffGroups = new ArrayList<StaffGroup>();
	
	public StaffMember() { 
		setTimeouts(0);
		setRejections(0);
		setCalls(0);
		setTagId(0);
		setTag(0);
	}
	
	public void setIdStaff(int i) {set("id_staff_member", i);}
	public int getIdStaff() {return get("id_staff_member");}
	public void setStaff(String s) {set("staff_member", s);}
	public String getStaff() {return get("staff_member");}
	public void setRegistration(String s) {set("registration",s);}
	public String getRegistration() {return get("registration");}	
	public void setPassword(String s) {set("password",s);}
	public String getPassword() {return get("password");}	
	public void setPager(String s) {set("pager",s);}
	public String getPager() {return get("pager");}
	public void setCard(Long l) {set("card",l);}
	public Long getCard() {return get("card");}
	public void setRemarks(String remarks) { set("remarks", remarks); }
	public String getRemarks() { return get("remarks"); }
	public void setLastTask(Long t) { set("last_task", t); }
	public Long getLastTask() { return get("last_task"); }
	public void setLoginData(String s) { set("login_data", s); }
	public String getLoginData() { return get("login_data"); }
	public void setDataLabel(String s) { set("data_label", s); }
	public String getDataLabel() { return get("data_label"); }
	public void setTimeouts(int i) { set("timeouts", i); }
	public int getTimeouts() { return get("timeouts"); }
	public void setRejections(int i) { set("rejections", i); }
	public int getRejections() { return get("rejections"); }
	public void setCalls(int i) { set("calls", i); }
	public int getCalls() { return get("calls"); }	
	public void setLoginTime(Long i) { set("login_time", i); }
	public Long getLoginTime() { return get("login_time"); } 
	public void setLoginDate(String s) { set("login_date", s); }
	public void setPauseLimit(Long pauseLimit) { set("pause_limit", pauseLimit); }
	public Long getPauseLimit() { return get("pause_limit"); }
	public void setPauseRemaining(String s) { set("pause_remaining", s); }
	public Long getPauseRemaining() { return get("pause_remaining"); }
	public void setHandsetAlarmSetupId(Integer i) {set("id_handset_alarm_setup", i);}
	public Integer getHandsetAlarmSetupId() {return get("id_handset_alarm_setup");}
	public void setTagId(int tagId) { set("centrak_tag_id", tagId); }
	public int getTagId() { return get("centrak_tag_id"); }
	public void setTag(int tag) { set("tag", tag); }
	public int getTag() { return get("tag"); }	
	public List<StaffGroup> getStaffGroups() { return staffGroups; }
	public void setLocation(String location) { set("location", location); }
	public String getLocation() { return get("location"); }
	public void setLogins(int i) { set("logins", i); }
	public Integer getLogins() { return get("logins"); }
	public void setFirstLogin(String s) { set("first_login", s); }
	public String getFirstLogin() { return get("first_login"); }
	
	public StaffDevices forceSerialization;
}
