package com.sh.multitone.server.mobile;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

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

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sh.multitone.server.mobile.model.Notification;
import com.sh.multitone.server.util.HttpSessionConfigurator;

@ServerEndpoint(value = "/handset", configurator = HttpSessionConfigurator.class)
public class MobileHandsetSocket {
	private static final Logger LOG = LoggerFactory.getLogger(MobileHandsetSocket.class.getName());
	
	private static final Map<String, MobileAgent> connections = new ConcurrentHashMap<>();
	private static final List<MobileAgent> pendingConnections = new CopyOnWriteArrayList<>();
	private static final Map<MobileAgent,String> disconnectMap = new ConcurrentHashMap<>();
	
	private static final ScheduledExecutorService monitorThread;

	private static final long AGENT_LOGIN_TIMEOUT = 60000;
	private static final long KEEP_ALIVE_INTERVAL = 15000;
	
    static {
        monitorThread = Executors.newSingleThreadScheduledExecutor();
        monitorThread.scheduleAtFixedRate(MobileHandsetSocket::monitorConnections, 0, 1, TimeUnit.SECONDS);
    }
    	
    private MobileAgent agent;

	public MobileHandsetSocket() {
		LOG.debug("AgentSocket created");
	}

	@OnOpen
	public void start(Session session, EndpointConfig config) {  
        HttpSession httpSession = (HttpSession) config.getUserProperties().get(HttpSession.class.getName());
		agent = new MobileAgent(session, httpSession);
		pendingConnections.add(agent);
		LOG.info("[{}] connected", agent);
		LOG.trace("Pending connections: {}", pendingConnections.toString());
		agent.sendAuth();
	}

	@OnClose
	public void end() {
		if (agent == null) return;
		disconnectAgent(agent, null, null);
	}

	@OnMessage
	public void incoming(String message) {
		LOG.info("[{}] received: {}", agent, message);
		try {
			agent.updateLastPacket();
			JsonObject json = new JsonParser().parse(message).getAsJsonObject();
			if (agent.getExtension() == null) {
				if (json.has("authenticate")) {
					if (!agent.authenticate(message)) {
						disconnectAgent(agent, CloseCodes.VIOLATED_POLICY, "Invalid authentication");
					}
				} else {
					disconnectAgent(agent, CloseCodes.PROTOCOL_ERROR, "Unsupported payload");
				}
			} else {
				if (json.has("login")) {
					agent.login(message);
				} else if (json.has("logout")) {
					agent.logout();
				} else if (json.has("tasks")) {
					agent.resetAckTime();
				} else if (json.has("task")) {
					agent.taskRequest(message);
				} else if (json.has("pause")) {
					agent.pauseRequest(message);
				} else if (json.has("pauseUpdate")) {
					agent.resetAckTime();
				} else if (json.has("notification")) {
					agent.notificationResponse(message);
				} else if (json.has("serverLogin")) {
					agent.resetAckTime();
				} else if (json.has("serverLogout")) {
					agent.resetAckTime();
				} else if (json.has("keepAlive")) {
					agent.keepAliveResponse(message);
				} else {
					disconnectAgent(agent, CloseCodes.PROTOCOL_ERROR, "Unsupported payload");
				}
			}
		} catch (Exception e) {
			LOG.error("incoming", e);
			disconnectAgent(agent, CloseCodes.UNEXPECTED_CONDITION, "Unsupported payload");
		} 	
	}

	@OnError
	public void onError(Throwable t) throws Throwable {
		LOG.error("[{}] websocket error: {}", agent, t.toString());
 	}
	
	public static void sendToAgent(String agent, String msg) {
		sendToAgent(connections.get(agent), msg);
	}
	
	public static void sendToAgent(MobileAgent agent, String msg) {
		if (agent == null) {
			LOG.error("Invalid agent supplied: {}", agent);
			return;
		}
		
		try {
			synchronized(agent) {
				LOG.info("[{}] sending: {}", agent, msg);
				agent.getSession().getBasicRemote().sendText(msg);
			}
		} catch (Exception e) {
			LOG.error("[{}] error {} sending: {}", agent, e.getMessage(), msg);
			disconnectAgent(agent, CloseCodes.UNEXPECTED_CONDITION, "Error sending data");
		}		
	}	

	public static void disconnectAgent(MobileAgent agent, CloseCodes code, String reason) {		
		if (agent.getExtension() != null) connections.remove(agent.getExtension());
		pendingConnections.remove(agent);
		try {agent.getSession().close(new CloseReason(code, reason));} catch (Exception e1) {}
		int time = (int) (System.currentTimeMillis() - agent.getTime());
		LOG.info("[{}] disconnected code=[{}] reason=[{}] [{}ms]", agent, code, reason, time); 
		LOG.trace("Connections map: {}", connections.toString());
		LOG.trace("Pending connections: {}", pendingConnections.toString());
		if (agent.getExtension() != null) {			
			MobileTaskManager.getInstance().handsetConnected(agent.getExtension(), false);
		}
	}

	public static Collection<MobileAgent> getAgents() { return connections.values(); }	
	
	public static void handsetConnected(MobileAgent agent) {
		LOG.info("[{}] Pending connection now active", agent);
		pendingConnections.remove(agent);
		MobileAgent oldAgent = connections.get(agent.getExtension());
		if (oldAgent != null) {
			disconnectAgent(oldAgent, CloseCodes.CLOSED_ABNORMALLY, "Agente conectado em outro dispositivo com mesmo ramal");
		}
		connections.put(agent.getExtension(), agent);
		MobileTaskManager.getInstance().handsetConnected(agent.getExtension(), true);
		LOG.trace("Connections map: {}", connections.toString());
	}
	
	private static void monitorConnections() {
		for (MobileAgent agent : pendingConnections) {
			if (agent.getExtension() != null) continue;
			if (System.currentTimeMillis() - agent.getTime() > AGENT_LOGIN_TIMEOUT) {
				disconnectAgent(agent, CloseCodes.PROTOCOL_ERROR, "Tempo excedido aguardando login");
			}
		}
		for (MobileAgent agent: connections.values()) {
			if (agent.isAckExpired()) {
				disconnectAgent(agent, CloseCodes.PROTOCOL_ERROR, "Tempo excedido aguardando resposta");
			} else if (!agent.isWaitingForAck() && System.currentTimeMillis() - agent.getLastPacket() > KEEP_ALIVE_INTERVAL) {
				agent.sendKeepAlive();			
			}
		}
		for (MobileAgent agent: disconnectMap.keySet()) {
			disconnectAgent(agent, CloseCodes.CLOSED_ABNORMALLY, disconnectMap.get(agent));
			disconnectMap.remove(agent);
		}
	}
	
	public static void stopMonitoringThread() {
        monitorThread.shutdownNow();
    }
	
	public static boolean updateTasks(String address) {
		MobileAgent agent = connections.get(address);
		if (agent == null) return false;
		try {
			agent.updateTasks();
			return true;
		} catch (Exception e) {
			LOG.error("[{}] updateTasks", agent, e);
			return false;
		}
	}
	
	public static boolean sendNotification(String address, Notification notification) {
		MobileAgent agent = connections.get(address);
		if (agent == null) return false;
		try {
			return agent.sendNotification(notification);
		} catch (Exception e) {
			LOG.error("[{}] sendNotifcation", agent ,e);
			return false;
		}
	}

	public static boolean isReady(String address) {
		MobileAgent agent = connections.get(address);
		if (agent == null) return false;
		if (agent.isWaitingForAck()) return false;
		return true;
	}

	public static void disconnect(String address, String reason) {
		MobileAgent agent = connections.get(address);
		if (agent == null) return;
		disconnectMap.put(agent, reason);
	}
	
	
	public static void updatePause(String address) {
		MobileAgent agent = connections.get(address);
		if (agent == null) return;
		agent.updatePause();
	}
	
	public static void serverLogout(String address, String message) {
		MobileAgent agent = connections.get(address);
		if (agent == null) return;
		agent.serverLogout(message);
	}
	
	public static void serverLogin(String address) {
		MobileAgent agent = connections.get(address);
		if (agent == null) return;
		agent.serverLogin();
	}
	
}