package com.sh.multitone.shared;

import java.io.Serializable;
import java.util.List;

import com.extjs.gxt.ui.client.data.BaseTreeModel;

public class BedSetupData implements Serializable {
	private static final long serialVersionUID = 1L;
	public List<KeyValueModel> sectors;
	public List<KeyValueModel> surgicalSuits;
	public List<KeyValueModel> centrakMonitors;
	public BaseTreeModel tree;
	public BedSetupData() { }
}
