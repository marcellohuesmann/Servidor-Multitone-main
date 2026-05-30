package com.sh.multitone.shared;

import java.io.Serializable;
import java.util.List;

public class FilterData implements Serializable {

	private static final long serialVersionUID = 1L;
	
	public TreeFolder beds;
	public TreeFolder eventTypes;
	public List<KeyValueModel> eventCategories;	
	public List<KeyValueModel> sectors;
	public List<KeyValueModel> logins;
	public List<KeyValueModel> staffGroups;
	public List<KeyValueModel> transportGroups;
}

