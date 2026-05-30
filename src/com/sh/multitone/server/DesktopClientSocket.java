package com.sh.multitone.server;

import java.lang.reflect.Type;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;

import javax.websocket.CloseReason;
import javax.websocket.CloseReason.CloseCodes;
import javax.websocket.EndpointConfig;
import javax.websocket.OnClose;
import javax.websocket.OnError;
import javax.websocket.OnMessage;
import javax.websocket.OnOpen;
import javax.websocket.Session;
import javax.websocket.server.ServerEndpoint;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.extjs.gxt.ui.client.data.BaseModel;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;
import com.sh.multitone.server.daemons.EventsDaemon;
import com.sh.multitone.server.util.DbUtils;
import com.sh.multitone.server.util.Tools;
import com.sh.multitone.shared.User;
import com.sh.multitone.shared.User.UserRights;

@ServerEndpoint(value = "/socket")
public class DesktopClientSocket {
	private static final Logger LOG = LoggerFactory.getLogger(DesktopClientSocket.class.getName());
		
	public class Agent {		
		private final String name;
		private final Session session;
		public Agent(String name, Session session) {
			this.name = name; this.session = session;;
		}
	}
	private Agent agent;
	
	private static class BaseModelTypeAdapter implements JsonSerializer<BaseModel>{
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
	
	private static Gson gson = new GsonBuilder().registerTypeAdapter(BaseModel.class, new BaseModelTypeAdapter()).create();

	private static final ConcurrentHashMap<Session, Agent> connections = new ConcurrentHashMap<Session, Agent>();

	public DesktopClientSocket() {
		LOG.debug("AgentSocket created");
	}

	@OnOpen
	public void start(Session session, EndpointConfig config) {
		try {	
			if (!(authorize(session))) {
				LOG.error("[{}] Permission denied", session.getQueryString());
				session.close(new CloseReason(CloseCodes.UNEXPECTED_CONDITION, "Acesso negado"));
				return;
			} 

			User user = (User) session.getUserProperties().get("usr");
			agent = new Agent(user.getLogin(), session);
			connections.put(session, agent);
			LOG.info("[{}] connected", agent.name);
			LOG.trace("Connections map: {}", connections.toString());
			
			BaseModel m = new BaseModel();
			m.set("type", "EVENT");
			m.set("action", "ALL_EVENTS");
			List<BaseModel> list = EventsDaemon.getInstance().toModelList();
			Iterator<BaseModel> it = list.iterator();
			while (it.hasNext()) {
				if (!isEventAllowed(session, it.next())) {
					it.remove();
				}
			}
			m.set("events", list);
			sendToAgent(agent, gson.toJson(m));
		}
		catch (Exception e) {
			LOG.error("Agent start", e);
		}
	}

	private boolean authorize(Session session) {
		LOG.debug("authorize: {} {}", session.getRequestURI(), session.getRequestParameterMap());
		
		Connection con = null;
		PreparedStatement ps = null;
		ResultSet r = null;
		String q = "";  

		try {  
			con = Tools.getCon();
			q = "SELECT * FROM view_users WHERE login=? AND md5_pwd=?";
			User login = null;
			ps = con.prepareStatement(q);
			ps.setString(1, session.getRequestParameterMap().get("user").get(0));
			ps.setString(2, session.getRequestParameterMap().get("pwd").get(0));
			LOG.debug(Tools.stripObject(ps));
			r = ps.executeQuery();
			if (r.first()) {
				Integer idRights = (Integer) r.getObject("id_user_rights");
				if (null == idRights || UserRights.fromId(idRights) == null || UserRights.fromId(idRights) == UserRights.DESABILITADO)
					return false;
				login = new User();
				login.setLogin(r.getString("login"));
				login.setName(r.getString("name"));
				login.setIdUserRights(idRights);
				login.setIdUser(r.getInt("id_user"));
				login.setIdEventTypes(r.getString("id_event_types"));
				login.setIdLocations(r.getString("id_beds"));
				login.setIdAlarmTypes(r.getString("id_alarm_types"));
				session.getUserProperties().put("usr", login);
				return true;
			}			
			return false;			
		} catch(Exception e) {
			LOG.error(q, e);
			return false;
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}  
	}

	@OnClose
	public void end() {
		if (agent == null)
			return;
		disconnectAgent(agent);
	}

	@OnMessage
	public void incoming(String message) {
		LOG.info("[{}] received: {}", agent.name, message);
		try {
			JsonObject json = new JsonParser().parse(message).getAsJsonObject();
			if (json.has("action")) {
				String action = json.get("action").getAsString();
//				String value = json.get("value").getAsString();
				switch (action) {
				default:
					agent.session.close(new CloseReason(CloseCodes.UNEXPECTED_CONDITION, "Invalid arguments"));
					disconnectAgent(agent);
				}			
			} else {
				agent.session.close(new CloseReason(CloseCodes.UNEXPECTED_CONDITION, "Unsupported command"));
				disconnectAgent(agent);
			}
		} catch (Exception e) {
			LOG.error("incoming", e);
		} 	
	}

	@OnError
	public void onError(Throwable t) throws Throwable {
		LOG.error("[{}] websocket error: {}", agent.name, t.toString());
 	}

	public static void sendToAgent(Object agent, String msg) {
		Agent a = null;
		if (agent instanceof Agent)
			a = (Agent) agent;
		else {
			a = connections.get(agent);
		}

		if (a == null) {
			LOG.error("Invalid agent supplied: {}", agent);
			return;
		}
		
		try {
			LOG.info("[{}] sending: {}", a.name, msg);
			a.session.getBasicRemote().sendText(msg);
		} catch (Exception e) {
			LOG.error("[{}] error {} sending: {}", a.name, e.getMessage(), msg);
			disconnectAgent(a);
		}		
	}	

	public static void disconnectAgent(Agent agent) {
		connections.remove(agent.session);
		try {agent.session.close();} catch (Exception e) {}
		LOG.info("[{}] disconnected", agent.name); 
		LOG.trace("Connections map: {}", connections.toString());
	}
	
	private static boolean isEventAllowed(Session s, BaseModel m) {
		if (s.getUserProperties().get("usr") instanceof User) {
			User user = (User) s.getUserProperties().get("usr");
			boolean locationOK = user.getIdUserRights() == UserRights.ADMIN.getId() || user.getIdLocations().contains(m.get("bed.id_bed"));
			boolean categoryOK = user.getIdUserRights() == UserRights.ADMIN.getId() || user.getIdEventTypes().contains(m.get("event_type.id_event_type"));
			return locationOK && categoryOK;
		}
		return false;
	}
	
	private static boolean isAlarmAllowed(Session s, BaseModel m) {
		if (s.getUserProperties().get("usr") instanceof User) {
			User user = (User) s.getUserProperties().get("usr");
			return user.getIdUserRights() == UserRights.ADMIN.getId() || user.getIdAlarmTypes().contains(m.get("id"));
		}
		return false;
	}

	public static void broadcastEvent(BaseModel m) {
		try {
			Iterator<Entry<Session, Agent>> it = connections.entrySet().iterator();
			while (it.hasNext()) {
				Agent a = it.next().getValue();
				if ("STARTED".equals(m.get("action")) && !isEventAllowed(a.session, m)) continue;
				sendToAgent(a, gson.toJson(m));
			}
		} catch (Exception e) {
			LOG.error("broadcastEvent" ,e);
		}
	}
	
	public static void broadcastAlarm(BaseModel m) {
		try {
			Iterator<Entry<Session, Agent>> it = connections.entrySet().iterator();
			while (it.hasNext()) {
				Agent a = it.next().getValue();
				if (!isAlarmAllowed(a.session, m)) continue;
				sendToAgent(a, gson.toJson(m));
			}
		} catch (Exception e) {
			LOG.error("broadcastAlarm" ,e);
		}
	}
	
}