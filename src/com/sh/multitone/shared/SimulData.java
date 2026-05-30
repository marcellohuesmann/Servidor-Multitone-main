package com.sh.multitone.shared;

import java.io.Serializable;
import java.util.List;

public class SimulData implements Serializable {

	private static final long serialVersionUID = 1L;

	public TreeFolder beds;
	public List<EventType> events;
	public List<HandsetRecord> handsets;
	public List<KeyValueModel> categoryFilters;
	public List<KeyValueModel> transportTypes;
	public List<KeyValueModel> transportReasons;
}
