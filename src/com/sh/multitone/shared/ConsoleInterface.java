package com.sh.multitone.shared;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.extjs.gxt.ui.client.data.BaseModel;

public class ConsoleInterface extends BaseModel {

	private static final long serialVersionUID = 1L;

	private List<ConsoleCategory> eventCategories = new ArrayList<ConsoleCategory>();
	private List<Integer> locations = new ArrayList<Integer>();
	private transient int sent;
	private transient int received;
	private transient int errors;

	private transient List<ConsolePriorityConfig> priorities = new ArrayList<ConsolePriorityConfig>();
	private transient String lastXmlButtons;
	private transient String lastXmlEvents;
	private transient List<BaseModel> events = new ArrayList<BaseModel>();
	private transient Map<Integer, ConsoleButton> eventButtons = new LinkedHashMap<Integer, ConsoleButton>();
	private transient String lastSound;
	private transient long lastSentTime;
	private transient boolean changed;

	private List<ConsoleButton> buttons = new ArrayList<ConsoleButton>();

	public ConsoleInterface() {
		for (int i = 0; i < 10; i++) {
			buttons.add(new ConsoleButton());
		}
		setAutoSetup(true);
		setVolume(15);
		set("sent", 0);
		set("received", 0);
		set("last_sent", "");
		set("last_received", "");
		set("errors", 0);
		set("last_error", "");
		set("event_format", "$u $w-$r:$b $e");
		set("console_event_categories", eventCategories);
	}

	public void setIdConsole(int i) {
		set("id_console", i);
	}

	public Integer getIdConsole() {
		return get("id_console");
	}

	public void setName(String s) {
		set("name", s);
	}

	public String getName() {
		return get("name");
	}

	public void setAddress(String s) {
		set("address", s);
	}

	public String getAddress() {
		return get("address");
	}

	public void setWebAddress(String s) {
		set("web_address", s);
	}

	public String getWebAddress() {
		return get("web_address");
	}

	public void setSipAddress(String s) {
		set("sip_address", s);
	}

	public String getSipAddress() {
		return get("sip_address");
	}

	public void setSipUser(String s) {
		set("sip_user", s);
	}

	public String getSipUser() {
		return get("sip_user");
	}

	public void setSipPassword(String s) {
		set("sip_pwd", s);
	}

	public String getSipPassword() {
		return get("sip_pwd");
	}

	public List<ConsoleCategory> getEventCategories() {
		return eventCategories;
	}

	public void setIdLocations(String list) {
		setListFromString(locations, list);
		set("locations", locations.size());
	}

	public void setIdLocations(List<Integer> list) {
		locations.clear();
		if (list != null)
			locations.addAll(list);
		set("locations", locations.size());
	}

	public List<Integer> getIdLocations() {
		return locations;
	}

	public void setAutoSetup(boolean autoSetup) {
		set("auto_setup", autoSetup);
	}

	public boolean isAutoSetup() {
		return get("auto_setup");
	}

	public void setVolume(int volume) {
		set("volume", volume);
	}

	public int getVolume() {
		return get("volume");
	}

	public void setWebServer(String serverAddress) {
		set("web_server", serverAddress);
	}

	public String getWebServer() {
		return get("web_server");
	}

	public void setSipServer(String serverAddress) {
		set("sip_server", serverAddress);
	}

	public String getSipServer() {
		return get("sip_server");
	}

	public void setEventFormat(String eventFormat) {
		set("event_format", eventFormat);
	}

	public String getEventFormat() {
		return get("event_format");
	}

	public List<ConsoleButton> getButtons() {
		return buttons;
	}

	public List<ConsolePriorityConfig> getPriorities() {
		return priorities;
	}

	public ConsolePriorityConfig getMaxPriorityConfig() {
		int priority = Math.min(events.isEmpty() ? 0 : ((Number) events.get(0).get("event_type.priority")).intValue(),
				9);
		return priorities.get(priority);
	}

	public ConsolePriorityConfig getMinPriorityConfig() {
		return priorities.get(0);
	}

	public List<BaseModel> getEvents() {
		return events;
	}

	public boolean compare(List<BaseModel> events, String xml) {
		changed = !xml.equals(lastXmlEvents);
		if (changed) {
			lastXmlEvents = xml;
			this.events = events;
		}
		return changed;
	}

	public Map<Integer, ConsoleButton> getEventButtons() {
		return eventButtons;
	}

	public String getLastSound() {
		return lastSound;
	}

	public void setLastSound(String lastSound) {
		this.lastSound = lastSound;
	}

	public void setLastXmlButtons(String xmlButtons) {
		lastXmlButtons = xmlButtons;
	}

	public String getLastXmlButtons() {
		return lastXmlButtons;
	}

	public String getLastXmlEvents() {
		changed = false;
		return lastXmlEvents;
	}

	public boolean isChanged() {
		return changed;
	}

	public long getLastSentTime() {
		return lastSentTime;
	}

	public void setLastSentTime(long time) {
		lastSentTime = time;
	}

	private void setListFromString(List<Integer> list, String string) {
		list.clear();
		if (string != null) {
			for (String id : string.split(",")) {
				try {
					list.add(Integer.parseInt(id));
				} catch (Exception e) {
				}
			}
		}

	}

	public void incSent(String date) {
		sent++;
		set("sent", sent);
		set("last_sent", date);
	}

	public void incReceived(String date) {
		received++;
		set("received", received);
		set("last_received", date);
	}

	public void incErrors(String date) {
		errors++;
		set("errors", errors);
		set("last_error", date);
	}

	public boolean matchesCategoryAndDelay(int categoryId, long delay) {
		for (ConsoleCategory cc : eventCategories) {
			if (cc.getCategoryId() == categoryId && delay >= cc.getTimeout() * 1000)
				return true;
		}
		return false;
	}

	@Override
	public String toString() {
		return getName() + " [" + getAddress() + "]";
	}
}