package com.sh.multitone.shared;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class BroadcastConfig implements Serializable {
	private static final long serialVersionUID = 1L;
	private List<String> destinations = new ArrayList<String>();
	public BroadcastConfig() {}
	public List<String> getDestinations() { return destinations; }
}
