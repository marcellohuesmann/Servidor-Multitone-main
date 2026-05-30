package com.sh.multitone.server.mobile.model;

import java.util.ArrayList;
import java.util.List;

@SuppressWarnings("unused")
public class Agent {
	private int id;
	private String name;
	private List<Group> groups = new ArrayList<>();
	private Pause pause = new Pause();
	public void setId(int id) { this.id = id; }
	public void setName(String name) { this.name = name; }
	public List<Group> getGroups() { return groups; }
	public Pause getPause() { return pause; }
}
