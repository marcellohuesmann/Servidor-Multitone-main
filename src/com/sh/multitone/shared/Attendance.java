package com.sh.multitone.shared;

import com.extjs.gxt.ui.client.data.BaseModel;

public class Attendance extends BaseModel {

	private static final long serialVersionUID = 1L;
	
	public void setCard(Card c) {set("card",c);}
	public Card getCard() {return get("card");}
	public void setIdEvent(int i) {set("id_event",i);}
	public Integer getIdEvent() {return get("id_event");}
	public void setIdAttendance(int i) {set("id_attendance",i);}
	public Integer getIdAttendance() {return get("id_attendance");}
	@Override
	public String toString() {return getCard() + " [event: " + getIdEvent() + " attendance: " + getIdAttendance() + "]";} 
}
