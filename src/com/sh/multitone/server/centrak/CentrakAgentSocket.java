package com.sh.multitone.server.centrak;

import java.util.Collection;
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
import com.sh.multitone.server.centrak.CentrakDaemon.TagTracking;
import com.sh.multitone.server.util.Config;
import com.sh.multitone.server.util.HttpSessionConfigurator;
import com.sh.multitone.shared.User;

@ServerEndpoint(value = "/websocket/centrak", configurator = HttpSessionConfigurator.class)
public class CentrakAgentSocket {
	private static final Logger LOG = LoggerFactory.getLogger(CentrakAgentSocket.class.getName());
	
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
		private int monitorBind = 0;
		private int tagBind = 0;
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
		public int getMonitorBind() { return monitorBind; }
		public int getTagBind() { return tagBind; }

		public void tagLocation(int tag, String tagName, int monitor, String monitorName) {
			if (monitorName == null) monitorName = "?|?";
			
			JsonObject json = new JsonObject();
			json.addProperty("context", "tag-location");
			json.addProperty("tag", tag);
			json.addProperty("tagName", tagName);
			json.addProperty("monitor", monitor);
			json.addProperty("monitorName", monitorName.split("\\|")[0]);
			json.addProperty("location", monitorName.split("\\|")[1]);
			sendToAgent(this, json.toString());
		}
		
		public void config() { 
			sendToAgent(this, createResponse("monitor-config", Config.get("centrak.monitorNames"), null));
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
	
	public CentrakAgentSocket() {
		LOG.debug("AgentSocket created");
	}

	@OnOpen
	public void start(Session session, EndpointConfig config) {  
        HttpSession httpSession = (HttpSession) config.getUserProperties().get(HttpSession.class.getName());
        String name = null;
        String origin = httpSession.getAttribute("remote_ip") + ":" + httpSession.getAttribute("remote_port");
        name=origin; // FIXME: temporary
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
/*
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
*/
			connections.put(name, agent);
			agent.config();
			CentrakDaemon.config();
			LOG.info("[{}:{}] connected", user, name);
			LOG.trace("Connections map: {}", connections.toString());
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
				case "bind-monitor":
					agent.monitorBind = json.get("monitor").getAsInt();
					break;
				case "bind-tag":
					int tag = json.get("tag").getAsInt();
					agent.tagBind = tag;
					TagTracking tt = CentrakDaemon.getTracking(tag);
					if (tt != null) {
						int monitor = tt.tag.monitor;
						String tagName = CentrakDaemon.getTagData(tag);
						String monitorName = CentrakDaemon.getMonitorData(monitor);
						agent.tagLocation(agent.tagBind, tagName, monitor, monitorName);
					}
					break;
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
	}

	public static Collection<Agent> getAgents() { return connections.values(); }
	
	public static void checkAgents() {
		for (Agent a : connections.values()) {
			a.sessionRefresh();
		}		
	}

	public static void broadcastTagRead(int tag, String tagName, int monitor, String monitorName) {
		for (Agent a : connections.values()) {
			if (a.getMonitorBind() == monitor) a.tagLocation(tag, tagName, monitor, monitorName);
		}
	}
	
	public static void broadcastTagLocationChanged(int tag, String tagName, int monitor, String monitorName) {
		for (Agent a : connections.values()) {
			if (a.getTagBind() == tag) a.tagLocation(tag, tagName, monitor, monitorName);
		}
	}	
}