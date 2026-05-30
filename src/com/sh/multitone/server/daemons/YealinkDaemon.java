package com.sh.multitone.server.daemons;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLConnection;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.data.ModelData;
import com.mycila.xmltool.XMLDoc;
import com.mycila.xmltool.XMLDocBuilder;
import com.mycila.xmltool.XMLTag;
import com.sh.multitone.server.util.Config;
import com.sh.multitone.server.util.DbUtils;
import com.sh.multitone.server.util.Tools;
import com.sh.multitone.shared.ConsoleButton;
import com.sh.multitone.shared.ConsoleCategory;
import com.sh.multitone.shared.ConsoleInterface;
import com.sh.multitone.shared.ConsolePriorityConfig;

public class YealinkDaemon implements Runnable {
	private static final Logger LOG = LoggerFactory.getLogger(YealinkDaemon.class.getName());

	private static YealinkDaemon instance = null;
	public static YealinkDaemon createInstance() { return instance == null ? (instance = new YealinkDaemon()) : null; }
	public static YealinkDaemon getInstance() { return instance; }
	public static void shutdown() { 
		if (instance == null) return;
		try {
			instance.terminate();
			instance = null;
			LOG.info("Updater thread stopped");
		} catch (InterruptedException e) {
			LOG.error("Shutdown", e);
		}
	}
	private Thread thread;
	private boolean running;
	private ExecutorService executor = Executors.newCachedThreadPool(); 
	private List<ConsoleInterface> extensions = new ArrayList<ConsoleInterface>();

	private class PrioritySort implements Comparator<ModelData> { 
	    public int compare(ModelData a, ModelData b) { 
	        Integer p0 = a.get("event_type.priority");
	        Integer p1 = b.get("event_type.priority");
	        return p1.compareTo(p0);
	    } 
	} 

	private YealinkDaemon() {

		reloadConsoles();
		
		thread = new Thread(this, "YealinkUpdater");
		thread.setDaemon(true);
		thread.start();
	}

	public void reloadConsoles() {
		synchronized(extensions) {
//			if (executor != null) {
//				executor.shutdownNow();
//			}
			extensions.clear();
			
			Connection con = null;
			Statement s = null;
			ResultSet r = null;
			String q = "SELECT * FROM view_consoles";
			try {
				con = Tools.getConnection();
				s = con.createStatement();
				r = s.executeQuery(q);
				LOG.debug(q);
				while (r.next()) {
					ConsoleInterface iface = new ConsoleInterface();
					iface.setIdConsole(r.getInt("id_console"));
					iface.setName(r.getString("console"));
					iface.setAddress(r.getString("address"));
					iface.setWebAddress(r.getString("web_address"));
					iface.setSipAddress(r.getString("sip_address"));
					iface.setSipUser(r.getString("sip_user"));
					iface.setSipPassword(r.getString("sip_pwd"));
					iface.setEventFormat(r.getString("event_format"));
					iface.setAutoSetup(r.getBoolean("auto_setup"));
					iface.getEventCategories().clear();
					String eventCategories = r.getString("event_categories");
					if (eventCategories != null) {
						String[] ecArray = eventCategories.split(",");
						for (String ec : ecArray) {
							String[] ecArgs = ec.split(";");
							ConsoleCategory cc = new ConsoleCategory();
							cc.setCategory(ecArgs[0]);
							cc.setCategoryId(Integer.parseInt(ecArgs[1]));
							cc.setTimeout(Integer.parseInt(ecArgs[2]));
							iface.getEventCategories().add(cc);
						}
					}
					iface.setIdLocations(r.getString("id_beds"));
					iface.setWebServer(iface.getWebAddress() == null ? Config.get("console.web_server") : iface.getWebAddress());									
					iface.setSipServer(iface.getSipAddress() == null ? Config.get("console.sip_server") : iface.getSipAddress());
					iface.setVolume(r.getInt("volume"));
//					loadConsoleButtons(iface, con);
					
					extensions.add(iface);
				}
				
				if (!extensions.isEmpty()) {
//					executor = Executors.newFixedThreadPool(extensions.size());
				}
				
				updateSettings();
				
				for (ConsoleInterface console: extensions) {
					executor.submit(new PostRequest(console, getBootstrap(console)));
				}
				
			} catch (Exception e) {
				LOG.error("reloadConsoles", e);			
			} finally {
				DbUtils.closeQuietly(con, s, r);
			}	
		}
	}

	@SuppressWarnings("unused")
	private void loadConsoleButtons(ConsoleInterface console, Connection con) throws SQLException {
		PreparedStatement ps = null;
		ResultSet r = null;
		try {
			ps = con.prepareStatement("SELECT * FROM console_buttons WHERE id_console=? ORDER BY id_console_button");
			ps.setInt(1, console.getIdConsole());
			LOG.debug(Tools.stripObject(ps));
			r = ps.executeQuery();
			while (r.next()) {
				int button = r.getInt("button");
				ConsoleButton b = console.getButtons().get(button);
				b.setBedId(r.getInt("id_bed"));
				b.setRoomId(r.getInt("id_room"));
				b.setValue(r.getString("destination"));
				b.setLabel(r.getString("label"));
			}
		} finally {
			if (ps != null) {try {ps.close();} catch(SQLException se) {};ps = null;}
			if (r != null) {try {r.close();} catch(SQLException se) {};r = null;}
		}
	}
	
	public List<ConsoleInterface> getMonitorData() { return extensions; }

	@Override
	public void run() {
		running = true;
		LOG.info("{} Running", thread.getName());
		try {
			while(running) {
				Thread.sleep(100);
				synchronized(extensions) {
					long now = System.currentTimeMillis();
					for (ConsoleInterface console : extensions) {
						ConsolePriorityConfig cp = console.getMaxPriorityConfig();
						if (cp.getUpdateInterval() == 0 || console.getLastSentTime() == 0) continue;
						try {
							if (now - console.getLastSentTime() >= cp.getUpdateInterval() * 1000) {
								executor.submit(new PostRequest(console, getUpdate(console, null, true)));
								console.setLastSentTime(now);
							}
						} catch (Exception e) {
							LOG.warn("run-inner try", e);
						}
					}
				}
			}
		} catch (Exception e) {
			LOG.error("run-outer try", e);
		} 
		LOG.warn("{} Finished", thread.getName());
	}

	public void updateSettings() {
		synchronized(extensions) {
			for (ConsoleInterface console : extensions) {
				console.getPriorities().clear();
				for (int i = 0; i <= 9; i++) {
					console.getPriorities().add(new ConsolePriorityConfig(Config.get("console.priority." + i)));
				}
			}
		}
	}
	
	public void update() {
		synchronized(extensions) {
			List<BaseModel> events = EventsDaemon.getInstance().toModelListUnsafe();
			Collections.sort(events, new PrioritySort());
			for (ConsoleInterface console : extensions) {				
				executor.submit(new PostRequest(console, getUpdate(console, events, true)));
			}
		}
	}

	private class PostRequest implements Callable<Boolean> {
		private String xml;
		private ConsoleInterface console;
		public PostRequest(ConsoleInterface console, String xml) { this.console = console; this.xml = xml; }

		@Override
		public Boolean call() throws Exception {
			LOG.debug("SENDING [{}]: {}", console.getAddress(), xml);
			
			try {
				URL url = new URL(String.format("http://%1$s", console.getAddress()));
				URLConnection con = url.openConnection();
				HttpURLConnection http = (HttpURLConnection)con;
				http.setRequestMethod("POST");
				http.setDoOutput(true);
	
				String body = "xml=" + xml;
				byte[] out = body.getBytes(StandardCharsets.UTF_8);
				int length = out.length;
	
				http.setFixedLengthStreamingMode(length);
				http.setRequestProperty("Content-Type", "text/xml; charset=UTF-8");
				http.connect();
				OutputStream os = http.getOutputStream();
				os.write(out);
				LOG.trace("[{}] HTTP response: {}", xml, console.getAddress(), http.getResponseCode());
				if (http.getResponseCode() == 200) {
					console.incSent(getStatDate());
					return true;
				} else {				
					console.incErrors(getStatDate());
					return false;
				}
			} catch (Exception e) {
				console.incErrors(getStatDate());
				LOG.error("Error sending {} to [{}]: {}", xml, console.getAddress(), e.getMessage());
				return false;
			}
		}		
	}
	public String getStatDate() { return new SimpleDateFormat("dd/MM/YYYY hh:mm:ss").format(new Date()); }
	public boolean isRunning() { return running; }

	private void terminate() throws InterruptedException { 
		running = false ; 
		thread.join(); 
		if (executor != null) executor.shutdownNow(); 
	}
	
	public ConsoleInterface getConsole(String address) {
		synchronized(extensions) {
			for (ConsoleInterface e : extensions) {
				String[] args = e.getAddress().split("\\:");
				if (address.equals(args[0])) return e;
			}
			return null;
		}
	}
	public ConsoleInterface getConsole(int id) {
		synchronized(extensions) {
			for (ConsoleInterface e : extensions) {
				if (id == e.getIdConsole()) return e;
			}
			return null;
		}
	}
		
	private String getServerUrl(ConsoleInterface console) {
		return String.format("http://%s/multitone/yealink?id=%d&action=", 
				console.getWebServer(), console.getIdConsole());
	}
	
	public String getBootstrap(ConsoleInterface console) {
		String url = getServerUrl(console);
		
		XMLDocBuilder doc = XMLDoc.newDocument(true);
		XMLTag root = doc.addRoot("YealinkIPPhoneExecute")
				.addAttribute("Beep", "no")
				.addTag("ExecuteItem").addAttribute("URI", url + "splash").gotoParent();
		if (console.isAutoSetup()) {
			root.addTag("ExecuteItem").addAttribute("URI", url + "setup").gotoParent();
		}
		root.addTag("ExecuteItem").addAttribute("URI", url + "refresh").gotoParent();
		root.addTag("ExecuteItem").addAttribute("URI", "Key:CANCEL");
		
		return root.toString();
	}
	
	public String getSplash(ConsoleInterface console) {
		XMLDocBuilder doc = XMLDoc.newDocument(true);
		XMLTag root = doc.addRoot("YealinkIPPhoneImageScreen")	
				.addAttribute("Beep", "no")
				.addAttribute("Timeout", "2")
				.addAttribute("mode", "fullscreen" /*"regular"*/)
				.addTag("Image")
					.addAttribute("horizontalAlign", "middle")
					.addAttribute("verticalAlign", "middle")
					.setText(String.format("http://%s/yealink/logo.png", console.getWebServer()));
//					.setText(String.format("http://%s/logo/%s", console.getWebServer(), Config.get("custom.logo")));
		
		return root.toString();
	}

	public String getSetup(ConsoleInterface console) {
		Map<String, String> config = new LinkedHashMap<String, String>();
		config.put("phone_setting.warnings_display.mode", "0");
		
		config.put("features.xml_browser.loading_tip.delay", LOG.isTraceEnabled() ? "1" : "0");
		
		config.put("action_url.show_msgbox", "0");
		config.put("action_url.setup_completed", getServerUrl(console) + "bootstrap");
		config.put("action_url.on_hook", getServerUrl(console) + "update");
		config.put("action_url.cancel_callout", getServerUrl(console) + "update");
		config.put("action_url.call_terminated", getServerUrl(console) + "update");
		config.put("action_url.busy_to_idle", getServerUrl(console) + "update");

		String account = "account.1.";
		config.put(account + "enable", "1");
		config.put(account + "label", console.getName());
		config.put(account + "display_name", console.getName());
		config.put(account + "user_name", console.getSipUser());
		config.put(account + "auth_name", console.getSipUser());
		config.put(account + "password", console.getSipPassword());
		String sip[] = console.getSipServer().split("\\:");
		config.put(account + "sip_server.1.address", sip[0]);
		config.put(account + "sip_server.1.port", sip.length == 1 ? "5060" : sip[1]);
		config.put(account + "label", console.getName());
		/*
		String eventsLine = Config.get("console.events_line");
		if (!"0".equals(eventsLine)) {
			String lineKey = String.format("linekey.%s.", eventsLine);
			config.put(lineKey + "type", "27");
			config.put(lineKey + "value", getServerUrl(console) + "events_menu");
			config.put(lineKey + "line", "0");
			config.put(lineKey + "label", "Eventos");
		}
		*/
		String eventsSoftKey = Config.get("console.events_softkey");
		if (!"0".equals(eventsSoftKey)) {
			String softKey = String.format("programablekey.%s.", eventsSoftKey);
			config.put(softKey + "type", "27");
			config.put(softKey + "value", getServerUrl(console) + "events_menu");
			config.put(softKey + "line", "0");
			config.put(softKey + "label", "Eventos");
		}
		
		/*
		for (ConsoleButton b : console.getButtons()) {
			if (!b.isValid()) continue;
			String line = String.format("linekey.%d.", console.getButtons().indexOf(b) + 1);
			config.put(line + "type", "13");
			config.put(line + "value", b.getValue());
			config.put(line + "line", "1");
			config.put(line + "label", b.getLabel());		
		}
		*/
		
		XMLDocBuilder doc = XMLDoc.newDocument(true);
		XMLTag root = doc.addRoot("YealinkIPPhoneConfiguration")
					.addAttribute("Beep", "no");
		
		Iterator<Entry<String, String>> it = config.entrySet().iterator();
		while (it.hasNext()) {
			Entry<String, String> e = it.next();
			root.addTag("Item").setText(String.format("%s=%s", e.getKey(), e.getValue())).gotoParent();
		}
		
		return root.gotoRoot().toString();
	}

	public String getUpdate(ConsoleInterface console, List<BaseModel> events, boolean force) {
		if (events == null) {
			events = EventsDaemon.getInstance().toModelListUnsafe();
			Collections.sort(events, new PrioritySort());
		}
		
		getEvents(console, events);

		ConsolePriorityConfig pcMax = console.getMaxPriorityConfig();
		ConsolePriorityConfig pcMin = console.getMinPriorityConfig();
		
		XMLDocBuilder doc = XMLDoc.newDocument(true);
		XMLTag root = doc.addRoot("YealinkIPPhoneExecute")
				.addAttribute("Beep", "no");
/*
		root.addTag("ExecuteItem")
			.addAttribute("URI", String.format("Led:LINE%s_%s=%s", Config.get("console.events_line"), cp.getLineColor(), cp.getLineLed().name().toLowerCase()))
			.gotoParent();
*/
		root.addTag("ExecuteItem")
			.addAttribute("URI", String.format("Led:POWER=%s", pcMax.getPowerLed().name().toLowerCase()))
			.gotoParent();

		Iterator<Entry<Integer, ConsoleButton>> it = console.getEventButtons().entrySet().iterator();
		while (it.hasNext()) {
			Entry<Integer, ConsoleButton> e = it.next();
			ConsoleButton b = e.getValue();
			if (b.getRoomId() == -1) {
				root.addTag("ExecuteItem")
				.addAttribute("URI", String.format("Led:LINE%d_%s=%s", e.getKey(), pcMax.getLineColor(), pcMax.getLineLed().name().toLowerCase()))
				.gotoParent();
				continue;
			} else if (b.getRoomId() == 0) {
				root.addTag("ExecuteItem")
				.addAttribute("URI", String.format("Led:LINE%d_%s=%s", e.getKey(), pcMin.getLineColor(), pcMin.getLineLed().name().toLowerCase()))
				.gotoParent();
				continue;
			}

			ModelData found = null;
			for (ModelData m : console.getEvents()) {				
				if (b.getBedId() != 0 && b.getBedId() == (Integer) m.get("bed.id_bed")) {
					found = m;
					break;
				} else if (b.getRoomId() == (Integer) m.get("bed.id_room")) {
					found = m;
					break;
				}
			}
			
			ConsolePriorityConfig cpc = null;
			if (found == null) {
				cpc = pcMin;
			} else {
				int priority = found.get("event_type.priority");
				cpc = console.getPriorities().get(priority);
			}
			root.addTag("ExecuteItem")
			.addAttribute("URI", String.format("Led:LINE%d_%s=%s", e.getKey(), cpc.getLineColor(), cpc.getLineLed().name().toLowerCase()))
			.gotoParent();				
		}
/*
		for (ConsoleButton b : console.getButtons()) {
			if (!b.isValid()) continue;
			ModelData found = null;
			for (ModelData m : console.getEvents()) {				
				if (b.getBedId() != 0 && b.getBedId() == (Integer) m.get("bed.id_bed")) {
					found = m;
					break;
				} else if (b.getRoomId() == (Integer) m.get("bed.id_room")) {
					found = m;
					break;
				}
			}
			
			ConsolePriorityConfig cpc = null;
			if (found == null) {
				cpc = console.getPriorities().get(0);
			} else {
				int priority = found.get("event_type.priority");
				cpc = console.getPriorities().get(priority);
			}
			root.addTag("ExecuteItem")
			.addAttribute("URI", String.format("Led:LINE%d_%s=%s", console.getButtons().indexOf(b) + 1, cpc.getLineColor(), cpc.getLineLed().name().toLowerCase()))
			.gotoParent();				
		}
*/		
		if (console.getLastSound() != null) {
			root.addTag("ExecuteItem")
			.addAttribute("URI", String.format("Wav.Stop:http://%s/yealink/audio/%s.wav", console.getWebServer(), console.getLastSound()))
			.gotoParent();
		}
		if (pcMax.getSound() != null) {
			root.addTag("ExecuteItem")
				.addAttribute("URI", String.format("Wav.Play:http://%s/yealink/audio/%s.wav", console.getWebServer(), pcMax.getSound()))
				.gotoParent();
			console.setLastSound(pcMax.getSound());
		} else if (pcMax.getSound() == null){
			console.setLastSound(null);
		}

		if (console.isChanged() || force) {
			root.addTag("ExecuteItem")
			.addAttribute("URI", getServerUrl(console) + "events")
			.gotoParent();

			root.addTag("ExecuteItem")
			.addAttribute("URI", getServerUrl(console) + "buttons")
			.gotoParent();
		}
		
		return root.gotoRoot().toString();
	}
	
	public String getEvents(ConsoleInterface console, List<BaseModel> events) {
		if (events == null) {
			events = EventsDaemon.getInstance().toModelListUnsafe();
			Collections.sort(events, new PrioritySort());
		}

		XMLDocBuilder doc = XMLDoc.newDocument(true);
		XMLTag root = doc.addRoot("YealinkIPPhoneStatus")
				.addAttribute("Beep", "no")
				.addAttribute("SessionID", console.getIdConsole() + "")
				.addAttribute("Timeout", "0");	
		List<BaseModel> current = new ArrayList<BaseModel>();
		for (BaseModel event : events) {			
			if (!console.getIdLocations().isEmpty() && !console.getIdLocations().contains(event.get("bed.id_bed"))) {
				continue;
			}
			if (!console.getEventCategories().isEmpty() && !console.matchesCategoryAndDelay(event.get("event_type.id_event_category"), event.get("elapsed_t2_ms"))) {
				continue;
			}
			if (Boolean.FALSE.equals(event.get("tap_active"))) {
				continue;
			}
			String item = Tools.getLocationEvent(event.get("bed"), event.get("event_type"), console.getEventFormat());
			root.addTag("Message")
				.addAttribute("Size", "normal")
				.addAttribute("Align", "left")
				.addAttribute("Color", "white")
				.setText(item);								
			current.add(event);
		}
		if (current.isEmpty()) {
			root.addTag("Message")
			.addAttribute("Size", "normal")
			.addAttribute("Align", "center")
			.addAttribute("Color", "white")
			.setText("Sem eventos");								
		} 
		
		String xml = root.toString();		
		console.compare(current, xml);
		String xmlButtons = getButtons(console, current);
		console.setLastXmlButtons(xmlButtons);
		
		return root.toString();
	}		

	public String getButtons(ConsoleInterface console, List<BaseModel> events) {
		if (events == null) {
			events = EventsDaemon.getInstance().toModelListUnsafe();
			Collections.sort(events, new PrioritySort());
		}
		
		Map<String, BaseModel> unique = new LinkedHashMap<String, BaseModel>();
		for (BaseModel m : events) {
			String key = getR5Extension(m, false);
			if (key == null || unique.containsKey(key)) continue;
			unique.put(key, m);			
		}
		
		Map<String, String> config = new LinkedHashMap<String, String>();
		config.put("voice.ring_vol", console.getVolume() + "");
		
		console.getEventButtons().clear();
		
		// TODO: console parameter
		int l0 = 1;
		int l1 = 10;
		
		int size = l1 - l0 + 1;
		Iterator<Entry<String, BaseModel>> uit = unique.entrySet().iterator();
		int i;
		for (i = 0; i < size && uit.hasNext(); i++) {
			ConsoleButton b = new ConsoleButton();
			console.getEventButtons().put(i + l0, b);
			
			Entry<String, BaseModel> e = uit.next();
			if (i + l0 == l1 && uit.hasNext()) {
				String lineKey = String.format("linekey.%s.", i + l0);
				config.put(lineKey + "type", "27");
				config.put(lineKey + "value", getServerUrl(console) + "events_menu");
				config.put(lineKey + "line", "0");
				config.put(lineKey + "label", "Eventos");
				b.setRoomId(-1);
				
			} else {
				String line = String.format("linekey.%d.", i + l0);
				config.put(line + "type", "13");
				config.put(line + "value", e.getKey());
				config.put(line + "line", "1");
				config.put(line + "label", e.getValue().get("bed.room"));
				b.setRoomId(e.getValue().get("bed.id_room"));
			}			
		}
		while (i < size) {
			ConsoleButton b = new ConsoleButton();
			console.getEventButtons().put(i + l0, b);			
			String line = String.format("linekey.%d.", i + l0);
			config.put(line + "value", "");
			config.put(line + "label", "");
			config.put(line + "type", "0");
			config.put(line + "line", "0");
			i++;
		}
						
		XMLDocBuilder doc = XMLDoc.newDocument(true);
		XMLTag root = doc.addRoot("YealinkIPPhoneConfiguration")
					.addAttribute("Beep", "no");
		
		Iterator<Entry<String, String>> it = config.entrySet().iterator();
		while (it.hasNext()) {
			Entry<String, String> e = it.next();
			root.addTag("Item").setText(String.format("%s=%s", e.getKey(), e.getValue())).gotoParent();
		}
		
		return root.gotoRoot().toString();		
	}

	public String getEventsMenu(ConsoleInterface console, List<BaseModel> events) {
		if (events == null) {
			events = EventsDaemon.getInstance().toModelListUnsafe();
			Collections.sort(events, new PrioritySort());
		}

		XMLDocBuilder doc = XMLDoc.newDocument(true);
		XMLTag root = doc.addRoot("YealinkIPPhoneTextMenu")
				.addAttribute("Beep", "no")
				.addAttribute("wrapList", "yes")
				.addAttribute("Timeout", "0")	
				.addTag("Title").setText(String.format("%1$s - Eventos Multitone", console.getName()));
		List<BaseModel> current = new ArrayList<BaseModel>();
		for (BaseModel event : events) {			
			if (!console.getIdLocations().isEmpty() && !console.getIdLocations().contains(event.get("bed.id_bed"))) {
				continue;
			}
			if (!console.getEventCategories().isEmpty() && !console.matchesCategoryAndDelay(event.get("event_type.id_event_category"), event.get("elapsed_t2_ms"))) {
				continue;
			}
			root.addTag("MenuItem")		
			.addTag("Prompt").setText(String.format("%1$s %2$s-%3$s:%4$s %5$s",
					event.get("bed.building"),
					event.get("bed.wing"),
					event.get("bed.room"),
					event.get("bed.bed"),
					event.get("event_type.event_type")))								
			.addTag("Dial").setText(getR5Extension(event, false))
			.gotoParent();
			current.add(event);
		}
		if (current.isEmpty()) {
			root.addTag("MenuItem")
				.addTag("Prompt").setText("Sem eventos");
			root.gotoRoot().addAttribute("style", "none");		
		} else {
			root.gotoRoot().addAttribute("style", "numbered");
		}

//		String xml = root.toString();
		
//		console.compare(current, xml);
		
		return root.toString();
	}
	
	private String getR5Extension(BaseModel event, boolean roomOnly) {
		 String wing = event.get("bed.r5_ext_wing");
		 if (wing == null || wing.isEmpty()) return null;
		 String room = event.get("bed.r5_ext_room");
		 if (room == null || room.isEmpty()) return null;
		 String ext = wing + "*" + room;
		 if (roomOnly) return ext;
		 String bed = event.get("bed.r5_ext");
		 if (bed == null || bed.isEmpty()) return null;
		 return ext + "*" + bed; 
	}
	
	
}
