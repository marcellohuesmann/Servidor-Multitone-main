package com.sh.multitone.shared;

import com.extjs.gxt.ui.client.data.BaseFilterConfig;
import com.extjs.gxt.ui.client.data.ModelData;

public class NullFilterConfig extends BaseFilterConfig {
	private static final long serialVersionUID = 1L;

	public NullFilterConfig() { }
	@Override
	public boolean isFiltered(ModelData model, Object test,String compariosn, Object value) {
		return false;
	}
	
}