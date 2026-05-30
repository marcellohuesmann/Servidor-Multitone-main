package com.sh.multitone.shared;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.extjs.gxt.ui.client.data.FilterConfig;
import com.extjs.gxt.ui.client.data.SortInfo;

public class GridSettings implements Serializable {
	private static final long serialVersionUID = 1L;
	private SortInfo sortInfo = new SortInfo();
	private List<FilterConfig> filterConfigs = new ArrayList<FilterConfig>();
	private List<GridColumns> columns = new ArrayList<GridColumns>();
	private int pageSize = 25;
	public GridSettings() { }
	public List<FilterConfig> getFilterConfigs() { return filterConfigs; }
	public void setFilterConfigs(List<FilterConfig> filterConfigs) { this.filterConfigs = filterConfigs; }
	public List<GridColumns> getColumns() { return columns; }
	public void setColumns(List<GridColumns> columns) { this.columns = columns; }
	public SortInfo getSortInfo() { return sortInfo; }
	public void setSortInfo(SortInfo sortInfo) { this.sortInfo = sortInfo; }
	public int getPageSize() { return pageSize; }
	public void setPageSize(int pageSize) { this.pageSize = pageSize; }
	public Map<String, List<FilterConfig>> getFilterConfigsMap() {
		Map<String, List<FilterConfig>> map = new LinkedHashMap<String, List<FilterConfig>>();
		for (FilterConfig cfg : filterConfigs) {
			List<FilterConfig> list = map.get(cfg.getField());
			if (list == null) {
				list = new ArrayList<FilterConfig>();
				map.put(cfg.getField(), list);
			}
			list.add(cfg);
		}
		return map;		
	}
}
