package com.sh.multitone.shared;

import com.extjs.gxt.ui.client.data.BaseModel;

public class Card extends BaseModel {

	private static final long serialVersionUID = 1L;

	public enum ExitReasons {
		NORMAL("Normal"),
		TIMEOUT("Tempo excedido para saída"),
		DOUBLE_ENTER("Nova entrada sem saída"),
		NEW_EVENT("Sobreposição de eventos");
		private String desc;
		private ExitReasons(String desc) {this.desc = desc;}
		public String getDesc() {return desc;}
	}	
	
	public Card() {setBadge(null);}
	public void setIdStaffMember(int i) {set("id_staff_member",i);}
	public Integer getIdStaffMember() {return get("id_staff_member");} 
	public void setCard(Long l) {set("card",l);}
	public Long getCard() {return get("card");}
	public void setUserName(String s) {set("staff_member",s);}
	public String getUserName() {return get("staff_member");}

	public void setBadge(Badge badge) {set("badge", badge);}
	public Badge getBadge() {return get("badge");}

	public void setIdReader(int i) {set("id_reader",i);}
	public Integer getIdReader() {return get("id_reader");}	
	
	public void setTime(long l) {set("time",l);}
	public Long getTime() {return get("time");}
	public void setElapsedTime(String s) {set("elapsed_time", s);}
	public String getElapsedTime() {return get("elapsed_time");}	
	
	@Override
	public String toString() {
		return "{" + getCard() + " (" + getUserName() + ")}";
	}
}