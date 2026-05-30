package com.sh.multitone.server.mobile;

import java.security.MessageDigest;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

import javax.servlet.http.HttpSession;
import javax.websocket.Session;
import javax.xml.bind.DatatypeConverter;

import org.mozilla.javascript.Context;
import org.mozilla.javascript.ImporterTopLevel;
import org.mozilla.javascript.ScriptableObject;
import org.mozilla.javascript.tools.shell.Global;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.google.gson.Gson;
import com.sh.multitone.server.daemons.EventsDaemon;
import com.sh.multitone.server.daemons.HandsetEventsDaemon;
import com.sh.multitone.server.daemons.TransportsDaemon;
import com.sh.multitone.server.handset.Handset;
import com.sh.multitone.server.handset.HandsetTaskManager;
import com.sh.multitone.server.mobile.model.AuthErrorResult;
import com.sh.multitone.server.mobile.model.AuthRequest;
import com.sh.multitone.server.mobile.model.AuthSalt;
import com.sh.multitone.server.mobile.model.AuthSuccessResult;
import com.sh.multitone.server.mobile.model.KeepAliveRequest;
import com.sh.multitone.server.mobile.model.KeepAliveResponse;
import com.sh.multitone.server.mobile.model.LoginErrorResult;
import com.sh.multitone.server.mobile.model.LoginRequest;
import com.sh.multitone.server.mobile.model.LoginSuccessResult;
import com.sh.multitone.server.mobile.model.LogoutRequestResult;
import com.sh.multitone.server.mobile.model.Notification;
import com.sh.multitone.server.mobile.model.Notification.NotificationStatus;
import com.sh.multitone.server.mobile.model.NotificationResponse;
import com.sh.multitone.server.mobile.model.NotificationRequest;
import com.sh.multitone.server.mobile.model.PauseRequest;
import com.sh.multitone.server.mobile.model.PauseRequestResult;
import com.sh.multitone.server.mobile.model.PauseUpdate;
import com.sh.multitone.server.mobile.model.TaskRequest;
import com.sh.multitone.server.mobile.model.TaskRequestResult;
import com.sh.multitone.server.mobile.model.Tasks;
import com.sh.multitone.server.spectralink.Spectralink;
import com.sh.multitone.server.surgery.SurgicalCenterDaemon;
import com.sh.multitone.server.util.Config;
import com.sh.multitone.server.util.DbUtils;
import com.sh.multitone.server.util.Tools;
import com.sh.multitone.shared.StaffMember;

public class MobileAgent {
	private static final Gson gson = new Gson();
	private static final Logger LOG = LoggerFactory.getLogger(MobileAgent.class.getName());
	private static final MobileTaskManager MTM = MobileTaskManager.getInstance();
	private static final int ACK_TIMEOUT = 5000;
	
	private String extension;
	private final Session session;
	private final HttpSession httpSession;
	private final String ip;
	private final int port;
	private final long time;
	private long ackTime;
	private long lastPacket;
	
	public MobileAgent(Session session, HttpSession httpSession) {
		this.session = session; 
		this.httpSession = httpSession;
		this.ip = (String) httpSession.getAttribute("remote_ip");
		this.port = (int) httpSession.getAttribute("remote_port");
		this.time = System.currentTimeMillis();
	}
	
	public String getExtension() { return extension; }
	public Session getSession() { return session; }
	public HttpSession getHttpSession() {return httpSession;}
	public long getTime() { return time; }
	public void waitForAck() { ackTime = System.currentTimeMillis() + ACK_TIMEOUT; }
	public void resetAckTime() { ackTime = 0; }
	public boolean isAckExpired() {
		if (ackTime == 0) return false;
		return System.currentTimeMillis() - ackTime > ACK_TIMEOUT;
	}
	public boolean isWaitingForAck() { return ackTime != 0; }
	public void updateLastPacket() { lastPacket = System.currentTimeMillis(); }
	public long getLastPacket() { return lastPacket; }
	
	public void sendAuth() {
		MobileHandsetSocket.sendToAgent(this, gson.toJson(new AuthSalt(httpSession.getId())));
	}
	
	public boolean authenticate(String json) {
		AuthRequest lr = gson.fromJson(json, AuthRequest.class);
		MobileHandset handset = MTM.getHandsetMap().get(lr.getExtension()); 
		if (handset == null) {
			MobileHandsetSocket.sendToAgent(this, gson.toJson(new AuthErrorResult("Ramal inexistente")));
			return false;				
		}
		
		try {
			String toHash = httpSession.getId() + Config.get("mobile.password");
			MessageDigest md = MessageDigest.getInstance("MD5");
		    md.update(toHash.getBytes());
		    byte[] digest = md.digest();
		    String hash = DatatypeConverter.printHexBinary(digest).toUpperCase();
		    
		    LOG.trace("login: toHash={} hash={} rcvd={}", toHash, hash,lr.getPassword().toUpperCase());
		    if (!hash.equals(lr.getPassword().toUpperCase())) {
				MobileHandsetSocket.sendToAgent(this, gson.toJson(new AuthErrorResult("Senha incorreta")));
				return false;
		    }
		    extension = lr.getExtension();
	    	MobileHandsetSocket.handsetConnected(this);
	    	AuthSuccessResult authSuccessResult = new AuthSuccessResult(handset);
	    	agentScript(handset, "mobile.script.login", "MOBILE_LOGIN", authSuccessResult);
	    	MobileHandsetSocket.sendToAgent(this, gson.toJson(authSuccessResult));
	    	handset.updateStats(lr.getStats().isCharging(), lr.getStats().getBattery(), lr.getStats().getSignal());
	    	return true;
		} catch (Exception e) {
			LOG.error("[{}] authenticate", this, e);
			MobileHandsetSocket.sendToAgent(this, gson.toJson(new AuthErrorResult(e.getMessage())));
			return false;							
		}
	}

	public boolean login(String json) {
		LoginRequest lr = gson.fromJson(json, LoginRequest.class);
		MobileHandset handset = MTM.getHandsetMap().get(extension); 
		if (handset == null) {
			MobileHandsetSocket.sendToAgent(this, gson.toJson(new LoginErrorResult("Ramal inexistente")));
			return false;				
		}
		
		Connection con = null;
		PreparedStatement ps = null;
		ResultSet r = null;
		try {
			con = Tools.getCon();
			ps = con.prepareStatement("SELECT id_staff_member, password FROM staff_members WHERE registration=?");
			ps.setString(1, lr.getUser());
			LOG.debug(Tools.stripObject(ps));
			r = ps.executeQuery();
			if (!r.next()) {
				MobileHandsetSocket.sendToAgent(this, gson.toJson(new LoginErrorResult("Usuário inexistente")));
				return false;
			}
			
			String toHash = httpSession.getId() + r.getString("password");
			MessageDigest md = MessageDigest.getInstance("MD5");
		    md.update(toHash.getBytes());
		    byte[] digest = md.digest();
		    String hash = DatatypeConverter.printHexBinary(digest).toUpperCase();
		    
		    LOG.trace("login: toHash={} hash={} rcvd={}", toHash, hash,lr.getPassword().toUpperCase());
		    if (!hash.equals(lr.getPassword().toUpperCase())) {
				MobileHandsetSocket.sendToAgent(this, gson.toJson(new LoginErrorResult("Senha incorreta")));
				return false;
		    }
		    
		    StaffMember staffMember = new StaffMember();
		    staffMember.setIdStaff(r.getInt("id_staff_member"));
		    if (MTM.loginHandset(extension, staffMember)) {
		    	LoginSuccessResult loginResult = new LoginSuccessResult(handset, false);
		    	agentScript(handset, "mobile.script.login", "MOBILE_LOGIN", loginResult);
		    	MobileHandsetSocket.sendToAgent(this, gson.toJson(loginResult));
		    	return true;
		    } else {
				MobileHandsetSocket.sendToAgent(this, gson.toJson(new LoginErrorResult("Falha ao realizar login")));
				return false;		    	
		    }		    			   			
		} catch (Exception e) {
			LOG.error("[{}] login", this, e);
			MobileHandsetSocket.sendToAgent(this, gson.toJson(new LoginErrorResult(e.getMessage())));
			return false;				
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}			
	}
	
	public boolean updateTasks() {
		try {
			MobileHandsetSocket.sendToAgent(this, gson.toJson(new Tasks(extension)));
			waitForAck();
			return true;
		} catch (Exception e) {
			LOG.error("[{}] updateTasks", this, e);
			return false;							
		}
	}

	public boolean taskRequest(String message) {
		TaskRequest request = null;
		try {
			request = gson.fromJson(message, TaskRequest.class);
			if (request.getResponse() == Spectralink.SL_NONE && request.getObstacle() == 0) {
				MTM.cancelAccept(MTM.tasks.get(request.getTaskId()), extension);
			} else {
				MTM.handsetResponse(extension, request);	
			}			
			MobileHandsetSocket.sendToAgent(this, gson.toJson(new TaskRequestResult(extension, request.getTaskId(), null)));
			return true;
		} catch (Exception e) {
			LOG.error("[{}] taskRequest", this, e);
			if (request != null) {
				MobileHandsetSocket.sendToAgent(this, gson.toJson(new TaskRequestResult(extension, request.getTaskId(), e.getMessage())));
			}
			return false;
		}
	}

	public boolean pauseRequest(String message) {
		PauseRequest request = null;
		try {
			request = gson.fromJson(message, PauseRequest.class);
			Object result = agentScript(MTM.getHandsetMap().get(extension), "mobile.script.pause", "PAUSE_REQUEST", request.getMinutes());
			if (result == null) {
				MTM.setPause(extension, request.getMinutes());
				StaffMember member = MTM.getHandsetMap().get(extension).getStaffMember();
				MobileHandsetSocket.sendToAgent(this, gson.toJson(new PauseRequestResult(null, member.getPauseLimit(), null)));
			} else {
				MobileHandsetSocket.sendToAgent(this, gson.toJson(new PauseRequestResult(result.toString(), null, null)));
			}
			return true;			
		} catch (Exception e) {
			LOG.error("[{}] pauseRequest", this, e);
			if (request != null) {
				MobileHandsetSocket.sendToAgent(this, gson.toJson(new PauseRequestResult(e.getMessage(), null, null)));
			}
			return false;			
		}
	}

	public boolean logout() {
		try {
			boolean loggedOut = MTM.logoutHandset(extension);
			MobileHandsetSocket.sendToAgent(this, gson.toJson(new LogoutRequestResult(loggedOut ? null : "Falha ao realizar logout do agente", false)));
			return true;			
		} catch (Exception e) {
			LOG.error("[{}] logoutRequest", this, e);
			MobileHandsetSocket.sendToAgent(this, gson.toJson(new LogoutRequestResult(e.getMessage(), false)));
			return false;			
		}		
	}

	public boolean sendNotification(Notification notification) {
		try {
			MobileHandsetSocket.sendToAgent(this, gson.toJson(new NotificationRequest(notification)));
			waitForAck();
			notification.setStatus(NotificationStatus.WAITING);
			return true;			
		} catch (Exception e) {
			LOG.error("[{}] sendNotification", this, e);
			return false;			
		}		
	}

	@Override
	public String toString() {return String.format("%s:%s:%d", extension == null ? "PENDING" : extension, ip, port);}

	public boolean notificationResponse(String message) {
		try {
			NotificationResponse notificationResponse = gson.fromJson(message, NotificationResponse.class);
			MTM.getMessageControl().responseReceived(notificationResponse.getId());
			resetAckTime();
			return true;
		} catch (Exception e) {
			LOG.error("[{}] notificationAck", this, e);
			return false;
		}		
	}

	public void sendKeepAlive() {
		try {
			MobileHandsetSocket.sendToAgent(this, gson.toJson(new KeepAliveRequest()));
			waitForAck();
		} catch (Exception e) {
			LOG.error("[{}] sendKeepAlive", this, e);
		}
		
	}

	public void keepAliveResponse(String message) {
		try {
			KeepAliveResponse keepAliveResponse = gson.fromJson(message, KeepAliveResponse.class);
			MTM.handsetStats(extension, keepAliveResponse);
			resetAckTime();
		} catch (Exception e) {
			LOG.error("[{}] keepAliveResponse", this, e);
		}		
	}

	public void updatePause() {
		try {
			MobileHandset handset = MTM.handsets.get(extension);
			if (handset == null) return;
			StaffMember member = handset.getStaffMember();
			if (member == null) return;
			PauseUpdate pauseUpdate = new PauseUpdate();
			agentScript(handset, "mobile.script.login", "MOBILE_LOGIN", pauseUpdate);
			MobileHandsetSocket.sendToAgent(this, gson.toJson(pauseUpdate));
			waitForAck();
		} catch (Exception e) {
			LOG.error("[{}] updatePause", this, e);
		}
	}

	public void serverLogout(String message) {
		try {
			MobileHandsetSocket.sendToAgent(this, gson.toJson(new LogoutRequestResult(message, true)));
			waitForAck();
		} catch (Exception e) {
			LOG.error("[{}] serverLogout", this, e);
		}		
	}

	public void serverLogin() {
		MobileHandset handset = MTM.handsets.get(extension);
		if (handset == null) return;
		LoginSuccessResult loginResult = new LoginSuccessResult(handset, true);
    	agentScript(handset, "mobile.script.login", "MOBILE_LOGIN", loginResult);
    	MobileHandsetSocket.sendToAgent(this, gson.toJson(loginResult));
    	waitForAck();
	}
	
	private Object agentScript(Handset handset, String scriptConf, String constProp, Object constObj) {
		String script = Config.get(scriptConf);
		if (script == null || script.trim().isEmpty()) return null;
		Context cx = Context.enter();
		try {
			cx.setLanguageVersion(Context.VERSION_1_2);
			ScriptableObject scope = new ImporterTopLevel(cx);
			scope.defineFunctionProperties( new String[] {"defineClass"}, Global.class, ScriptableObject.DONTENUM);
			ScriptableObject.putConstProperty(scope, "SC", SurgicalCenterDaemon.getInstance());
			ScriptableObject.putConstProperty(scope, "HANDSET", handset);
			ScriptableObject.putConstProperty(scope, "HTM", HandsetTaskManager.getInstance());	
			ScriptableObject.putConstProperty(scope, "SL", Spectralink.getInstance());
			ScriptableObject.putConstProperty(scope, "EVENTS", EventsDaemon.getInstance());
			ScriptableObject.putConstProperty(scope, "TRANSPORTS", TransportsDaemon.getInstance());
			ScriptableObject.putConstProperty(scope, "MD", HandsetEventsDaemon.getInstance());
			ScriptableObject.putConstProperty(scope, "LOG", LOG);
			if (constProp != null) {
				ScriptableObject.putConstProperty(scope, constProp, constObj);
			}
			LOG.trace("SCRIPT [{}:{}]: {}", scriptConf, handset.getAddress(), script);
			cx.evaluateString(scope, Config.get("script.global"), "GLOBALS", 1, null);
			Object result = cx.evaluateString(scope, script, scriptConf, 1, null);
			LOG.trace("SCRIPT [{}:{}]: {}", scriptConf, handset.getAddress(), script);
			return result;
		} catch (Exception e) {
			LOG.error(scriptConf, e);
		} finally {
			Context.exit();
		}					
		return true;		
	}


}