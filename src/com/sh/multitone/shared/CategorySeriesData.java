package com.sh.multitone.shared;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class CategorySeriesData implements Serializable {

	private static final long serialVersionUID = 1L;
	
	public CategorySeriesData() {} 
	public List<String> categories = new ArrayList<String>();
	public Map<String, List<Integer>> series = new LinkedHashMap<String, List<Integer>>();

}
