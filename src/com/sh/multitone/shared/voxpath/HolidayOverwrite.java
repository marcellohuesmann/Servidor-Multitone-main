package com.sh.multitone.shared.voxpath;

import java.io.Serializable;

import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.data.ModelData;

public class HolidayOverwrite implements Serializable {
	private static final long serialVersionUID = 1L;

	public int idTimeTableHoliday;
	public int idTimeTable;
	public int idHoliday;
	public String key;
	public TimeRange range = new TimeRange();
	public String extraMessage;	
	
	public ModelData toModel() {
		BaseModel m = new BaseModel();
		m.set("ho", this);
		m.set("id", idTimeTableHoliday);
		m.set("id_holiday", idHoliday);
		m.set("id_time_table", idTimeTable);
		m.set("key", key);
		m.set("msg", extraMessage);
		m.set("overwrite", range.toString());
		return m;
	}
	
	public void fromModel(ModelData m) {
		idTimeTableHoliday= m.get("id");
		idHoliday= m.get("id_holiday");
		idTimeTable = m.get("id_time_table");
		key = m.get("key");
		extraMessage = m.get("msg");
		range.parseTimeRange((String) m.get("overwrite"));
	}

}