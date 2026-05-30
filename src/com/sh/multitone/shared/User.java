package com.sh.multitone.shared;

import java.util.ArrayList;
import java.util.List;

import com.extjs.gxt.ui.client.data.BaseModel;

public class User extends BaseModel {
	
	private static final long serialVersionUID = 1L;

	public enum UserRights {
		DESABILITADO(-1,"Desabilitado"), 
		AUXILIAR(0,"Auxiliar"), 
		ANALISTA(1,"Analista"),
		GESTOR(2,"Gestor"),
		SUPERVISOR(3,"Supervisor"), 
		ADMIN(4,"Administrador"),
		TRANSPORT(5, "Transporte"),
		TRANSPORT_REQ(6, "Solicitação transporte"),
		PAINEL(7, "Painéis cirurgias");
		private int id;
		private String desc;
		private UserRights(int id, String desc) {this.id = id; this.desc = desc;}
		public int getId() {return id;}
		public String getDesc() {return desc;}
		public static UserRights[] all() { return new UserRights[] {UserRights.AUXILIAR, UserRights.ANALISTA, UserRights.GESTOR, UserRights.SUPERVISOR, UserRights.ADMIN, UserRights.TRANSPORT, UserRights.TRANSPORT_REQ, UserRights.PAINEL};}
		public static UserRights fromId(int i) {
			for (UserRights u : values()) {
				if (u.getId() == i) return u;
			}
			return null;
		}
	}
	
	public enum UserChildTables {
		LOCATIONS("Localidades", "user_beds", "id_bed"),
		EVENT_CATEGORIES("Categorias de eventos", "user_event_categories", "id_event_category"),
		EVENT_TYPES("Tipos de eventos", "user_event_types", "id_event_type"),
		ALARM_TYPES("Tipos de alarme", "user_alarm_types", "id_alarm_type"),
		STAFF_GROUPS("Grupos de agentes", "user_staff_groups", "id_staff_group");
		public final String title;
		public final String childTable;
		public final String idField;
		UserChildTables(String title, String childTable, String idField) {
			this.title = title;
			this.childTable = childTable;
			this.idField = idField;
		}
	}
	
	public UserRights forceSerialization;
	public UserChildTables forceSerialization2;
	
	private List<Integer> eventTypes = new ArrayList<Integer>();
	private List<Integer> locations = new ArrayList<Integer>();
	private List<Integer> alarmTypes= new ArrayList<Integer>();
	private List<Integer> staffGroups = new ArrayList<Integer>();
	private Preferences preferences = new Preferences();
	public User() { setIdUserRights(UserRights.AUXILIAR.getId());}
	public void setIdUser(int i) {set("id_user",i);}
	public Integer getIdUser() {return get("id_user");}	
	public void setLogin(String s) {set("login", s);}
	public String getLogin() {return get("login");}
	public void setName(String s) {set("name",s);}
	public String getName() {return get("name");}
	public void setIdUserRights(int i) {set("id_user_rights",i);}
	public Integer getIdUserRights() {return get("id_user_rights");}
	public void setMd5Pwd(String s) {set("md5_pwd",s);}
	public String getMd5Pwd() {return get("md5_pwd");}
	public UserRights getUserRights() {return UserRights.fromId(getIdUserRights());}
	public void setIdEventTypes(String list) { setListFromString(eventTypes, list ); } 
	public void setIdEventTypes(List<Integer> list) { eventTypes.clear(); if (list != null) eventTypes.addAll(list); }	
	public List<Integer> getIdEventTypes() {return eventTypes;}
	public void setIdLocations(String list) { setListFromString(locations, list ); } 
	public void setIdLocations(List<Integer> list) { locations.clear(); if (list != null) locations.addAll(list); }	
	public List<Integer> getIdLocations() {return locations;}
	public void setIdAlarmTypes(String list) { setListFromString(alarmTypes, list ); } 
	public void setIdAlarmTypes(List<Integer> list) { alarmTypes.clear(); if (list != null) alarmTypes.addAll(list); }	
	public List<Integer> getIdAlarmTypes() {return alarmTypes;}
	public void setIdStaffGroups(String list) { setListFromString(staffGroups, list ); } 
	public void setIdStaffGroups(List<Integer> list) { staffGroups.clear(); if (list != null) staffGroups.addAll(list); }	
	public List<Integer> getIdStaffGroups() {return staffGroups;}
	public Preferences getPreferences() { return preferences; }
	public void setPreferences(Preferences preferences) { this.preferences = preferences; }
	public String getIpRegExp() { return get("ip_regexp"); }
	public void setIpRegExp(String ipRegExp) { set("ip_regexp", ipRegExp); }
	public String getUserAgent() { return get("user_agent"); }
	public void setUserAgent(String ua) { set("user_agent", ua); }
	public String getRemoteAddr() { return get("remote_addr"); }
	public void setRemoteAddr(String remoteAddr) { set("remote_addr", remoteAddr); }
	public void setLoginTime(long time) { set("login_time", time); }
	public long getLoginTime() { return get("login_time"); }
	public void setElapsed(long elapsed) { set("elapsed", elapsed); }
	public long getElapsed() { return get("elapsed"); }
	
	private void setListFromString(List<Integer> list, String string) {
		list.clear();
		if (string != null) {
			for (String id : string.split(",")) {
				try { list.add(Integer.parseInt(id)); } catch (Exception e) {}
			}
		}		
	}
	@Override
	public String toString() {return getLogin() + "@" + getRemoteAddr() + " [" + getUserRights().name() + "]";}
}