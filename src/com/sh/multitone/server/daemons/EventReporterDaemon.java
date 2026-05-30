package com.sh.multitone.server.daemons;

import java.io.OutputStream;
import java.lang.reflect.Type;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.data.ModelData;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;
import com.sh.multitone.server.DesktopClientSocket;
import com.sh.multitone.server.SystemBootstrap;
import com.sh.multitone.server.daemons.EventsDaemon.EventItem;
import com.sh.multitone.server.util.Config;

public class EventReporterDaemon {
	private static final Logger LOG = LoggerFactory.getLogger(EventReporterDaemon.class.getName());
	private static final int CONNECT_TIMEOUT = 10000;
	private static final int READ_TIMEOUT = 5000;
	
	private class BaseModelTypeAdapter implements JsonSerializer<BaseModel>{
		@Override
		public JsonElement serialize(BaseModel model, Type type, JsonSerializationContext context) {
			JsonObject json = new JsonObject();
			for (String key : model.getPropertyNames()) {
				Object data = model.get(key);
				JsonElement e;
				if (data instanceof BaseModel) {
					e = gson.toJsonTree(((BaseModel) data).getProperties());
				} else {
					e = gson.toJsonTree(data);
				}
				json.add(key, e);				
			}
			return json;
		}
	}
	
	private Gson gson = new GsonBuilder().registerTypeAdapter(BaseModel.class, new BaseModelTypeAdapter()).create();
	private List<BaseModel> eventList = new CopyOnWriteArrayList<BaseModel>();
	
	private class EventQueue implements Runnable {
		
		private boolean running = true;
		@Override
		public void run() {
			try {
				while(running) {
					for (BaseModel m : eventList) {
						String url = Config.get("api.eventUrl");
						String postData = gson.toJson(m);
						try {
							LOG.info("Forwarding event to {}", url);
							LOG.debug("POST: {}", postData);
							URL obj = new URL(url);
							HttpURLConnection con = (HttpURLConnection) obj.openConnection();
							con.setConnectTimeout(CONNECT_TIMEOUT);
							con.setReadTimeout(READ_TIMEOUT);
							con.setRequestMethod("POST");
							con.setRequestProperty("User-Agent", "MULTITONE SERVER");
							con.setRequestProperty("Content-Type", "application/json");
							con.setDoOutput(true);
							OutputStream os = con.getOutputStream();
							os.write(postData.getBytes());
							os.flush();
							os.close();

							int responseCode = con.getResponseCode();
							if (responseCode == HttpURLConnection.HTTP_OK) {
								LOG.info("SUCCESS");
							} else {
								LOG.error("ERROR sending {} to {}: {}", postData, url, responseCode);
							}												
						} catch (Exception e) {
							LOG.error("ERROR sending {} to {}: {}", postData, url, e.getMessage());
						} finally {
							eventList.remove(m);
						}
					}
					Thread.sleep(100);
				}
			} catch (InterruptedException e) {				
				LOG.error("EventQueue Thread", e);
			}
		}

		public void terminate() {running = false;}
	}

	private EventQueue timer;
	private Thread thread;		
	
	private static EventReporterDaemon instance;	
	
	public static EventReporterDaemon getInstance() { return instance; }
	
	public static boolean createInstance() {
		if (instance != null) return false;
		instance = new EventReporterDaemon();
		return true;
	}

	public static void shutdown() {
		if (instance == null) return;
		try {
			instance.timer.terminate();
			instance.thread.join();
			LOG.info("EventQueue stopped");
		} catch (InterruptedException e) {
			LOG.error("Shutdown", e);
		}
	}

	private EventReporterDaemon() {
		timer = new EventQueue();
		thread = new Thread(timer);
		thread.setDaemon(true);
		thread.setName("EventQueue");
		thread.start();		
	}
	
	public void addEventStarted(BaseModel model) {
		try {
			BaseModel m = new BaseModel();
			m.setProperties(model.getProperties());
			m.set("type", "EVENT");
			m.set("action", "STARTED");
	
			if (Config.get("api.eventUrl") == null || Config.get("api.eventUrl").isEmpty()) {
				LOG.trace("STARTED: api.eventUrl NOT DEFINED");
			} else {
				eventList.add(m);			
			}		
			DesktopClientSocket.broadcastEvent(m);
			if (SystemBootstrap.settings.isYealink()) YealinkDaemon.getInstance().update();
			if (SystemBootstrap.settings.isMarquee()) MarqueeDaemon.getInstance().update();
			if (SystemBootstrap.settings.isHl7()) HL7Daemon.getInstance().broadcastEvent(m);
		} catch (Exception e) {
			LOG.error("addEventStarted", e);			
		}
	}
	
	public void addEventFinished(int eventId) {
		try {
			BaseModel m = new BaseModel();
			m.set("type", "EVENT");
			m.set("action", "FINISHED");
			m.set("id_event", eventId);		
			if (Config.get("api.eventUrl") == null || Config.get("api.eventUrl").isEmpty()) {
				LOG.trace("FINISHED: api.eventUrl NOT DEFINED");
			} else {
				eventList.add(m);
			}		
			DesktopClientSocket.broadcastEvent(m);
			if (SystemBootstrap.settings.isYealink()) YealinkDaemon.getInstance().update();
			if (SystemBootstrap.settings.isMarquee()) MarqueeDaemon.getInstance().update();
			if (SystemBootstrap.settings.isHl7()) {
				EventItem event = EventsDaemon.getInstance().getEventById(eventId);
				ModelData model = event.toModel();
				model.set("type", "EVENT");
				model.set("action", "FINISHED");				
				HL7Daemon.getInstance().broadcastEvent(model);
			}
		} catch (Exception e) {
			LOG.error("addEventFinished", e);
		}
	}

}