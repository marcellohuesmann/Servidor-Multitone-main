package com.sh.multitone.shared.voxpath;

import java.io.Serializable;
import java.util.Date;

import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.data.ModelData;
import com.google.gwt.i18n.client.DateTimeFormat;

public class Holiday implements Serializable {
	private static final long serialVersionUID = 1L;

	public int idHoliday;
	public String holiday;
	public String date;
	public String extraMessage;
	
	public ModelData toModel() {
		BaseModel m = new BaseModel();
		m.set("h", this);
		m.set("id", idHoliday);
		m.set("holiday", holiday);
		m.set("msg", extraMessage);
		DateTimeFormat dtf = DateTimeFormat.getFormat("yyyy-MM-dd");
		m.set("date", dtf.parse(date));
		return m;
	}
	
	public void fromModel(ModelData m) {
		idHoliday= m.get("id");
		holiday = m.get("holiday");
		extraMessage = (String) (m.get("msg") == null ? "" : m.get("msg"));
		DateTimeFormat dtf = DateTimeFormat.getFormat("yyyy-MM-dd");
		date = dtf.format((Date) m.get("date"));
	}

}