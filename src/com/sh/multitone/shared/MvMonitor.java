package com.sh.multitone.shared;

import java.io.Serializable;
import java.util.List;

public class MvMonitor implements Serializable {

	private static final long serialVersionUID = 1L;
	public List<MvExchange> rx;
	public List<MvExchange> tx;
}
