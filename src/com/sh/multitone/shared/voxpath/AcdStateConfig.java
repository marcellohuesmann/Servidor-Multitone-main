package com.sh.multitone.shared.voxpath;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

import com.sh.multitone.shared.KeyValueModel;

public class AcdStateConfig implements Serializable {
	private static final long serialVersionUID = 1L;
	public List<KeyValueModel> queues = new ArrayList<KeyValueModel>();
	public List<String> announceScripts = new ArrayList<String>();
	public List<String> localSteams = new ArrayList<String>();
}
