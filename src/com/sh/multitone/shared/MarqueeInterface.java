package com.sh.multitone.shared;

import java.util.ArrayList;
import java.util.List;

import com.extjs.gxt.ui.client.data.BaseModel;

public class MarqueeInterface extends BaseModel {
	
	private static final long serialVersionUID = 1L;
	
	public static final byte MARQUEE_STATIC = (byte) 0xca;
	public static final byte MARQUEE_SHOW = (byte) 0xc4;
	public static final byte MARQUEE_SCROLL_UP = (byte) 0xcc;
	public static final byte MARQUEE_SCROLL_DN = (byte) 0xc9;

	public static final byte MARQUEE_PAUSE = (byte) 0xb0;	
	public static final byte MARQUEE_BLINK = (byte) 0xb1;
	
	public static final byte MARQUEE_RAM = (byte) 0x6c;

	public static final byte MARQUEE_SPEED_BASE = (byte) 0xd4;
	public static final int MARQUEE_SPEED_MAX = 6;

	
	public enum MarqueeDisplays {
		SCROLL_UP("Rola acima", MARQUEE_SCROLL_UP),
		SCROLL_DOWN("Rola abaixo", MARQUEE_SCROLL_DN),
		SHOW("Normal", MARQUEE_SHOW),
		STATIC("Estático", MARQUEE_STATIC);
		public final String desc;
		public final byte op;
		MarqueeDisplays(final String desc, final byte op) { this.desc = desc; this.op = op;}
	}

	private List<Integer> eventCategories = new ArrayList<Integer>();
	private List<Integer> locations = new ArrayList<Integer>();

	private transient int sent;
	private transient int errors;
	private transient List<BaseModel> events = new ArrayList<BaseModel>();
	
	private transient byte[] currentBuffer = null;
	private transient byte[] lastBuffer = null;
	private transient long lastBufferTime = 0;
	private transient boolean busy = false;
	private transient List<byte[]> displayUpdates; // GWT Client not compatible: new CopyOnWriteArrayList<byte[]>();
	
	public MarqueeInterface() {
		set("sent", 0);
		set("last_sent", "");
		set("errors", 0);
		set("last_error", "");
	}
	
	public synchronized void setDisplayList(List<byte[]> list) { displayUpdates = list; }
	public synchronized void addNewBuffer(byte[] newBuffer) { displayUpdates.add(newBuffer); }
	public synchronized byte[] updateCurrentBuffer() { 
		if (displayUpdates.isEmpty()) return null;
		currentBuffer = displayUpdates.get(displayUpdates.size()-1);
		displayUpdates.clear();
		return currentBuffer;
	}
	
	public synchronized byte[] getCurrentBuffer() { return currentBuffer; }
	public synchronized void setBusy(boolean busy) { this.busy = busy; }
	public synchronized boolean isBusy() { return busy; }
	public synchronized byte[] getLastBuffer() { return lastBuffer; }
	public synchronized long getLastBufferTime() { return lastBufferTime; }
	
	public synchronized void updateResult(byte[] buffer) {
		lastBuffer = buffer;
		lastBufferTime = System.currentTimeMillis();
		busy = false;
	}
	
	public void setIdMarquee(int i) {set("id_marquee",i);}
	public Integer getIdMarquee() {return get("id_marquee");}	
	public void setName(String s) {set("name",s);}
	public String getName() {return get("name");}
	public void setAddress(String s) {set("address", s);}
	public String getAddress() {return get("address");}
	public Integer getPort() { return get("port"); }
	public String getFormat() { return get("format"); }
	public String getEmptyText() { return get("empty_text"); }
	public void setPort(Integer port) { set("port", port); }
	public void setFormat(String format) { set("format", format); }
	public void setEmptyText(String emptyText) { set("empty_text", emptyText); }
	public void setEventCategories(String list) { set("marquee_event_categories", list);}
	public String getEventCategories() { return get("marquee_event_categories");}
	public void setIdEventCategories(String list) { setListFromString(eventCategories, list ); } 
	public void setIdEventCategories(List<Integer> list) { eventCategories.clear(); if (list != null) eventCategories.addAll(list); }	
	public List<Integer> getIdEventCategories() {return eventCategories;}
	public void setIdLocations(String list) { setListFromString(locations, list ); set("locations", locations.size()); } 
	public void setIdLocations(List<Integer> list) { locations.clear(); if (list != null) locations.addAll(list); set("locations", locations.size());}	
	public List<Integer> getIdLocations() {return locations;}
	
	public List<BaseModel> getEvents() { return events; }
	public boolean isEmpty() {return displayUpdates.isEmpty(); }
		
	private void setListFromString(List<Integer> list, String string) {
		list.clear();
		if (string != null) {
			for (String id : string.split(",")) {
				try { list.add(Integer.parseInt(id)); } catch (Exception e) {}
			} 
		}		
	}	
	
	public void incSent(String date) { 
		sent++;
		set("sent", sent);
		set("last_sent", date);
	}
	
	public void incErrors(String date) { 
		errors++;
		set("errors", errors);
		set("last_error", date);
	}
	
	@Override
	public String toString() {return getName() + " [" + getAddress() + ":" + getPort() + "]";}

}
