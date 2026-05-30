package com.sh.multitone.server.mobile.model;

import java.util.ArrayList;
import java.util.List;

@SuppressWarnings("unused")
public class Pause {
	private long current;
	private long last;
	private List<Integer> minutes = new ArrayList<>();

	public void setCurrent(long current) { this.current = current; }
	public void setLast(long last) { this.last = last; }
	public List<Integer> getMinutes() { return minutes; }
}
