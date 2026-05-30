package com.sh.multitone.shared;

import com.extjs.gxt.ui.client.data.BaseModel;

public class BedTask extends BaseModel {
	private static final long serialVersionUID = 1L;
	public void setIdBed(Integer i) {set("id_bed", i);}
	public Integer getIdBed() {return get("id_bed");}
	public void setIdEventType(Integer i) {set("id_event_type",i);}
	public Integer getIdEventType() {return get("id_event_type");}
	public void setIdTask(Integer i) {set("id_task",i);}
	public Integer getIdTask() {return get("id_task");}
}