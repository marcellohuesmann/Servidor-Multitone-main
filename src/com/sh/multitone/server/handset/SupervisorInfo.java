package com.sh.multitone.server.handset;

import java.util.ArrayList;
import java.util.List;

public class SupervisorInfo {
	private boolean notified;
	private List<Handset> members = new ArrayList<>();
	public SupervisorInfo() { }
	
	public boolean isNotified() { return notified; }
	public void setNotified(boolean notified) { this.notified = notified; }
	public List<Handset> getMembers() { return members; }
	public void addMembers(List<Handset> handsets) { 
		for (Handset h : handsets) {
			boolean skip = false;
			for (Handset m : members) {
				if (m.getAddress().equals(h.getAddress())) {
					skip = true;
					break;
				}
			}
			if (skip) continue;
			members.add(h);
		}
	}	
}