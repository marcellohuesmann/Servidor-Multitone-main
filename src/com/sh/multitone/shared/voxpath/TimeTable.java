package com.sh.multitone.shared.voxpath;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.data.ModelData;

public class TimeTable implements Serializable {
	private static final long serialVersionUID = 1L;
	
	public int idTimeTable;
	public String key;
	public List<TimeRange> ranges = new ArrayList<TimeRange>();
	public TimeTable() {}
	
	public ModelData toModel() {
		BaseModel m = new BaseModel();
		m.set("tt", this);
		m.set("id", idTimeTable);
		m.set("key", key);
		int w = 0;
		for (TimeRange tr : ranges) {
			m.set("w" + w++, tr.toString());
		}
		return m;
	}
	
	public void fromModel(ModelData m) {
		idTimeTable = m.get("id");
		key = m.get("key");
		int w = 0;
		for (TimeRange tr : ranges) {
			tr.parseTimeRange((String) m.get("w" + w++));
		}
	}
}