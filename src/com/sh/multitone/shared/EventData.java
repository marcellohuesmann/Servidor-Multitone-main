package com.sh.multitone.shared;

import java.io.Serializable;

import com.sh.multitone.shared.EventType.EventSources;

public class EventData implements Serializable {

	private static final long serialVersionUID = 1L;
	protected EventSources type;
	protected String data;
	protected String date;
	public EventData() { }
	public EventData(EventSources type, String data, String date) { this.type = type; this.data = data; this.date = date; }
	public EventSources getType() { return type; }
	public String getData() { return data; }
	public void setType(EventSources type) { this.type = type; }
	public void setData(String data) { this.data = data; }
	public String getDate() { return date; }
	public void setDate(String date) { this.date = date; }
	public boolean isSet() { return date != null; }
}
