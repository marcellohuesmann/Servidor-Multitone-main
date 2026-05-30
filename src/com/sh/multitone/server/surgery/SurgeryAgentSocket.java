package com.sh.multitone.server.surgery;

import java.io.IOException;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

import javax.servlet.http.HttpSession;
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

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sh.multitone.server.surgery.SurgicalCenterDaemon.AgentRequest.RequestTypes;
import com.sh.multitone.server.util.HttpSessionConfigurator;
import com.sh.multitone.shared.Surgery;
import com.sh.multitone.shared.SurgeryMap;
import com.sh.multitone.shared.SurgeryNotification;
import com.sh.multitone.shared.User;

@ServerEndpoint(value = "/websocket/surgery", configurator = HttpSessionConfigurator.class)
public class SurgeryAgentSocket {
	private static final Logger LOG = LoggerFactory.getLogger(SurgeryAgentSocket.class.getName());
	
	private Agent agent;
	private static final ConcurrentHashMap<String, Agent> connections = new ConcurrentHashMap<String, Agent>();
	
	public class Agent {		
		private final String name;
		private final Session session;
		private final HttpSession httpSession;
		private final User user;
		private final String ip;
		private final int port;
		private final long time;
		public Agent(String name, Session session, HttpSession httpSession, User user) {
			this.name = name; 
			this.session = session; 
			this.httpSession = httpSession;
			this.user = user;
			this.ip = (String) httpSession.getAttribute("remote_ip");
			this.port = (int) httpSession.getAttribute("remote_port");
			this.time = System.currentTimeMillis();
		}
		public User getUser() {return user;}
		public HttpSession getHttpSession() {return httpSession;}

		public void newNotification(SurgeryNotification notification) {
			sendToAgent(this, createResponse("notification-new", notification.getId() + "", null));
		}

		public void deleteNotification(SurgeryNotification notification) {
			sendToAgent(this, createResponse("notification-del", notification.getId() + "", null));
		}
		
		public void newMap(int id) {
			sendToAgent(this, createResponse("map-new", id + "", null));
		}
		public void roomStateChanged() {
			sendToAgent(this, createResponse("room-state-changed", "", ""));
		}
		public void roomInfoChanged() {
			sendToAgent(this, createResponse("room-info-changed", "", ""));		
		}
		public void surgeriesChanged(List<Integer> changedIds) {
			String ids = changedIds.toString().replaceAll("\\[|\\]", ""); 
			sendToAgent(this, createResponse("surgeries-changed", ids, ""));
		}
		public void surgeryRemoved(Surgery surgery) {
			sendToAgent(this, createResponse("surgery-del", surgery.getId() + "", null));			
		}
		public void mapStateChanged(SurgeryMap map, User user) {
			sendToAgent(this, createResponse("map-state-changed", map.getState().id + "", user == null ? "0" : user.getIdUser() + ""));
		}		
		
		public void sessionRefresh() {
			sendToAgent(this, createResponse("session-refresh", "", ""));
		}
		public void sessionKick(String reason) {
			sendToAgent(this, createResponse("session-kick", reason, ""));
		}
		@Override
		public String toString() {return name;}
	}
	
	public SurgeryAgentSocket() {
		LOG.debug("AgentSocket created");
	}

	@OnOpen
	public void start(Session session, EndpointConfig config) {  
        HttpSession httpSession = (HttpSession) config.getUserProperties().get(HttpSession.class.getName());
        String name = null;
        String origin = httpSession.getAttribute("remote_ip") + ":" + httpSession.getAttribute("remote_port");
		try {			
			User user = null;
			if (httpSession.getAttribute("usr") instanceof User) {
				user = (User) httpSession.getAttribute("usr");
				name = user.getLogin();
			}
			
			if (name == null) {
				LOG.error("[{}] Permission denied", user);
				session.close(new CloseReason(CloseCodes.UNEXPECTED_CONDITION, "Acesso negado"));
				return;
			} else if (connections.contains(name)) {
				LOG.error("[{}:{}] Duplicate login", user, name);
				session.close(new CloseReason(CloseCodes.UNEXPECTED_CONDITION, "Usuário já logado"));
				return;
			}
			agent = new Agent(name, session, httpSession, user);
			for (Agent a : connections.values()) {
				if (a.getUser().getIdUser().equals(user.getIdUser())) {
//					a.sessionKick();
					try {
						a.session.close(new CloseReason(CloseCodes.VIOLATED_POLICY, "Operador fez login em outra sessão (" + origin + ")"));
					} catch (IOException e) {
						LOG.error("start: {}", e.getMessage());
					}
				}
			}
			connections.put(name, agent);
			LOG.info("[{}:{}] connected", user, name);
			LOG.trace("Connections map: {}", connections.toString());

			SurgicalCenterDaemon.getInstance().agentSocketOperation(agent, RequestTypes.CONNECT);			
		}
		catch (Exception e) {
			LOG.error("Agent start", e);
		}
	}

	@OnClose
	public void end() {
		if (agent == null) return;
		disconnectAgent(agent);
	}

	@OnMessage
	public void incoming(String message) {
		LOG.info("[{}] received: {}", agent.name, message);
		try {
			JsonObject json = new JsonParser().parse(message).getAsJsonObject();
			if (json.has("action")) {
				String action = json.get("action").getAsString();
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

	public static String createResponse(String context, String data, String extra) {
		JsonObject json = new JsonObject();
		json.addProperty("context", context);
		json.addProperty("data", data);
		if (extra != null) json.addProperty("extra", extra);
		LOG.debug("createResponse: {} {}", context, data, json.toString());
		return json.toString();		
	}
	
	public static String createResponse(String context, JsonElement element) {
		JsonObject json = new JsonObject();
		json.addProperty("context", context);
		json.add("data", element);
		LOG.debug("createResponse: {} {}", context, json.toString());
		return json.toString();		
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
		connections.remove(agent.name);
		try {agent.session.close();} catch (Exception e1) {}
		String origin = agent.ip + ":" + agent.port;
		int time = (int) (System.currentTimeMillis() - agent.time);
		LOG.info("[{}] disconnected [{}:{}ms]", agent.name, origin, time); 
		LOG.trace("Connections map: {}", connections.toString());
		SurgicalCenterDaemon.getInstance().agentSocketOperation(agent, RequestTypes.DISCONNECT);
	}

	public static Collection<Agent> getAgents() { return connections.values(); }
	
	public static void checkAgents() {
		for (Agent a :connections.values()) {
			a.sessionRefresh();
		}		
	}

	public static void broadcastNotificationAdded(SurgeryNotification notification) {
		for (Agent a : connections.values()) {
			a.newNotification(notification);
		}
	}

	public static void broadcastNotificationRemoved(SurgeryNotification notification) {
		for (Agent a : connections.values()) {
			a.deleteNotification(notification);
		}
	}	
	
	public static void broadcastNewMap(int id) {
		for (Agent a : connections.values()) {
			a.newMap(id);
		}
	}

	public static void broadcastRoomStateChanged() {
		for (Agent a : connections.values()) {
			a.roomStateChanged();
		}
	}

	public static void broadcastSurgeryChanges(List<Integer> changedIds) {
		if (changedIds.isEmpty()) return;
		for (Agent a : connections.values()) {
			a.surgeriesChanged(changedIds);
		}
	}

	public static void broadcastSurgeryRemoved(Surgery surgery) {
		for (Agent a : connections.values()) {
			a.surgeryRemoved(surgery);
		}
	}

	public static void broadcastMapState(SurgeryMap map, User user) {
		for (Agent a : connections.values()) {
			a.mapStateChanged(map, user);
		}
	}

	public static void broadcastRoomInfoChanged() {
		for (Agent a : connections.values()) {
			a.roomInfoChanged();
		}
	}
	
}