package com.sh.multitone.server.mobile.model;

import com.sh.multitone.server.daemons.EventsDaemon.EventItem;

@SuppressWarnings("unused")
public class Event {
	private Location location;
	private String type;
	public Event(EventItem eventItem) {
		location = new Location(eventItem.getBed());
		type = eventItem.getEventType().getEventType();
	}
}
