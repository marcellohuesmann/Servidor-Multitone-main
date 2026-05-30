package com.sh.multitone.shared;

import java.io.Serializable;
import java.util.Date;

public class GraphFilter implements Serializable {

	private static final long serialVersionUID = 1L;

	public String eventTypeFilter;
	public String bedFilter;
	public Date d0;
	public Date d1;
	public String sectorsFilter0;
	public String sectorsFilter1;
	public String groupFilter;
	public String agentFilter;
	public String shiftFilter;
	public boolean hasGroupFilter() { 
		if (groupFilter != null && !groupFilter.isEmpty()) return true;
		if (agentFilter != null && !agentFilter.isEmpty()) return true;
		return false;
	}
	public String getGroupFilter() {
		String q = "";
		if (!groupFilter.isEmpty()) q+= groupFilter;
		if (!agentFilter.isEmpty()) {
			if (!groupFilter.isEmpty()) q+= " AND ";
			q += agentFilter;
		}
		return q;
	}
}
