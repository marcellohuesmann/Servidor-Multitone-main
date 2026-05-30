package com.sh.multitone.server.mobile.model;

import com.sh.multitone.shared.Bed;

@SuppressWarnings("unused")
public class Location {
	private String building;
	private String ward;
	private String room;
	private String bed;
	public Location(Bed bed) {
		building = bed.getBuilding();
		ward = bed.getWing();
		room = bed.getRoom();
		this.bed = bed.getBed();
	}
}
