package com.sh.multitone.server.spectralink.manager;

import java.net.MalformedURLException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.Random;

import org.mozilla.javascript.Context;
import org.mozilla.javascript.ImporterTopLevel;
import org.mozilla.javascript.ScriptableObject;
import org.mozilla.javascript.tools.shell.Global;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.store.ListStore;
import com.google.gwt.thirdparty.guava.common.base.Objects;
import com.sh.multitone.server.SystemBootstrap;
import com.sh.multitone.server.daemons.AlarmsDaemon;
import com.sh.multitone.server.daemons.EventsDaemon;
import com.sh.multitone.server.daemons.EventsDaemon.EventItem;
import com.sh.multitone.server.daemons.HandsetEventsDaemon;
import com.sh.multitone.server.daemons.HandsetEventsDaemon.HandsetEvent;
import com.sh.multitone.server.daemons.InterfacesDaemon;
import com.sh.multitone.server.daemons.TapDaemon;
import com.sh.multitone.server.daemons.TransportsDaemon;
import com.sh.multitone.server.daemons.TransportsDaemon.Transport;
import com.sh.multitone.server.freeswitch.FreeSwitchController;
import com.sh.multitone.server.handset.Handset;
import com.sh.multitone.server.handset.Handset.LogSrc;
import com.sh.multitone.server.handset.HandsetTask;
import com.sh.multitone.server.handset.HandsetTaskManager;
import com.sh.multitone.server.handset.Member;
import com.sh.multitone.server.handset.Step;
import com.sh.multitone.server.handset.SupervisorInfo;
import com.sh.multitone.server.handset.HandsetTaskUserObject.HandsetTaskEventListener;
import com.sh.multitone.server.handset.HandsetTaskUserObject.HandsetTaskNotification;
import com.sh.multitone.server.spectralink.Spectralink;
import com.sh.multitone.server.spectralink.Spectralink.SpectralinkRequestHandler;
import com.sh.multitone.server.spectralink.SpectralinkRequest;
import com.sh.multitone.server.spectralink.SpectralinkRequest.FinishedReasons;
import com.sh.multitone.server.spectralink.SpectralinkRequest.RequestStates;
import com.sh.multitone.server.spectralink.manager.SpectralinkHandset.HandsetSensorConfigCall;
import com.sh.multitone.server.spectralink.textservice.TextService;
import com.sh.multitone.server.surgery.SurgicalCenterDaemon;
import com.sh.multitone.server.util.AlarmEmail;
import com.sh.multitone.server.util.Config;
import com.sh.multitone.server.util.DateUtils;
import com.sh.multitone.server.util.DbUtils;
import com.sh.multitone.server.util.ElapsedChecker;
import com.sh.multitone.server.util.GsonBaseModel;
import com.sh.multitone.server.util.Tools;
import com.sh.multitone.shared.Alarm.AlarmTypes;
import com.sh.multitone.shared.Bed;
import com.sh.multitone.shared.HandsetAlarmSetup;
import com.sh.multitone.shared.HandsetRecord;
import com.sh.multitone.shared.TransportSetup;
import com.sh.multitone.shared.HandsetRecord.HandsetModels;
import com.sh.multitone.shared.MetaException;
import com.sh.multitone.shared.StaffGroup.StaffGroupTypes;
import com.sh.multitone.shared.StaffMember;
import com.sh.multitone.shared.task.HandsetMessageAction;
import com.sh.multitone.shared.task.HandsetMessageAction.SmsAlertTypes;
import com.sh.multitone.shared.task.HandsetScreen;
import com.sh.multitone.shared.task.HandsetTaskAction;
import com.sh.multitone.shared.task.HandsetTaskAction.CallModes;
import com.sh.multitone.shared.task.HandsetTaskAction.MemberStatus;
import com.sh.multitone.shared.task.HandsetTaskAction.ScriptHooks;
import com.sh.multitone.shared.task.HandsetTaskSupervisor;
import com.sh.multitone.shared.task.HandsetTaskSupervisor.Checks;

public class SpectralinkTaskManager extends HandsetTaskManager implements Runnable, SpectralinkRequestHandler {

	private static final Logger LOG = LoggerFactory.getLogger(HandsetTaskManager.class.getName());
	
	private static Thread thread;
	private static Object wakeUp = new Object();
	private static SpectralinkTaskManager instance;	

	public static SpectralinkTaskManager getInstance() { return instance; }
	
	public static SpectralinkTaskManager createInstance() throws MalformedURLException {
		if (instance != null) return instance;
		
		instance = new SpectralinkTaskManager();

		instance.reloadHandsetAlarmSetup();

		thread = new Thread(instance);
		thread.setDaemon(true);
		thread.setName("HTM");
		thread.start();
	
		synchronized(wakeUp) {
			try {
				wakeUp.wait();
			} catch (Exception e) {
				LOG.error("Error while waiting Spectralink thread to start", e);
			}
		}
		return instance;
	}

	public static void shutdown() {
		if (instance == null) return;
		instance.terminate();
		try {
			thread.join();
			instance.executor.shutdownNow();
			LOG.info("HandsetTaskManager thread stopped");
		} catch (InterruptedException e) {
			LOG.error("Shutdown", e);
		}
		instance = null;
	}
	
	private String host = "192.168.0.30";
	private String user = "GW-DECT/admin";
	private String password = "ip6000";
	private int MAX_PROCESSES = 3;
	private int RESPONSE_TIMEOUT = 10000;
	private int RESEND_TIMEOUT = 3000;
	private int OUT_OF_RANGE_TIMEOUT = 30000;
	private int DELETE_DELAY = 15000;
	public int TEXT_CALL_TIMEOUT = 30000; // FIXME: public
	private int MEMBER_REQUEST_TIMEOUT = 30000;
	public int LOGIN_HANDSET_POLL = 60;
	public int LOGOUT_HANDSET_POLL = 300;
	private int EVENT_ID_BASE = Math.abs(new Random().nextInt());		

	private boolean running = true;
	private MessageControl messageControl = new MessageControl();
	Map<Integer, HandsetTask> tasks = new LinkedHashMap<Integer, HandsetTask>();
	private Map<Integer, TextService> calls = Collections.synchronizedMap(new LinkedHashMap<Integer, TextService>());


	private Map<String, SpectralinkHandset> handsets = new HashMap<String, SpectralinkHandset>();
	private Map<Integer, HandsetAlarmSetup> handsetAlarms = new HashMap<Integer, HandsetAlarmSetup>();
	
	private static final int HANDSETS_CHECK_INTERVAL = 1000;
	private static final int TEXT_CALLS_CHECK_INTERVAL = 1000;
	private static final int AGENT_CHECK_INTERVAL = 1000;
	private static final int QUEUE_CHECK_INTERVAL = 500;
	private ElapsedChecker handsetsCheckWatch = new ElapsedChecker(HANDSETS_CHECK_INTERVAL);
	private ElapsedChecker textCallsCheckWatch = new ElapsedChecker(TEXT_CALLS_CHECK_INTERVAL);
	private ElapsedChecker agentsCheckWatch = new ElapsedChecker(AGENT_CHECK_INTERVAL);
	private ElapsedChecker queuesCheckWatch = new ElapsedChecker(QUEUE_CHECK_INTERVAL);
	private ExecutorService executor = Executors.newSingleThreadExecutor();
	public void terminate() {running = false;}

	public MessageControl getMessageControl() { return messageControl; }
	public Map<String, SpectralinkHandset> getHandsetMap() { return handsets; }
	
	public List<BaseModel> toModelList() {
		synchronized(tasks) {
			List<BaseModel> list = new ArrayList<BaseModel>();
			for (HandsetTask e : tasks.values()) list.add(e.toModel());
			return list;
		}
	}
	
	public List<BaseModel> toModelList(int bedId, Integer surgeryId) {
		synchronized(tasks) {
			List<BaseModel> list = new ArrayList<BaseModel>();
			for (HandsetTask e : tasks.values()) {
				if (e.getUser() instanceof EventItem) {
					EventItem ei = (EventItem) e.getUser();
					if (ei.getBed().getIdBed().equals(bedId)) list.add(e.toModel());
				} else if (surgeryId != null && e.getUser() instanceof Transport) {
					Transport t = (Transport) e.getUser();
					if (Objects.equal(surgeryId, t.getTransportRequest().getSurgeryId())) list.add(e.toModel());					
				}
			}
			return list;
		}
	}

	public void reloadHandsets() {
		reloadHandsets(null);
	}
	
	public void reloadHandsets(String address) {
		synchronized(tasks) {
			if (address == null) handsets.clear();
			Connection con = null;
			Statement s = null;
			ResultSet r = null;
			String q = "";

			try {
				con = Tools.getCon();
				if (address == null) {
					q = String.format("SELECT * FROM view_handsets WHERE id_handset_model <> %d", HandsetModels.MOBILE.id);
				} else {
					q = String.format("SELECT * FROM view_handsets WHERE id_handset_model <> %d AND address='%s'", HandsetModels.MOBILE.id, address);
				}
				LOG.debug(q);
				s = con.createStatement();
				r = s.executeQuery(q);

				while (r.next()) {
					SpectralinkHandset spectralinkHandset = new SpectralinkHandset();
					spectralinkHandset.setHandsetId(r.getInt("id_handset"));
					spectralinkHandset.setHandset(r.getString("handset"));
					spectralinkHandset.setHandsetModelId(r.getInt("id_handset_model"));
					spectralinkHandset.setAddress(r.getString("address"));
					spectralinkHandset.setGroups(r.getString("staff_group_list"), r.getString("staff_group_ids"), r.getString("staff_group_types"));
					spectralinkHandset.setLoginId((Integer) r.getObject("id_staff_member"));
					spectralinkHandset.randomizeNextCheck();
					handsets.put(spectralinkHandset.getAddress(), spectralinkHandset);
				}				
				for (HandsetTask task : tasks.values()) {
					task.handsetsUpdated();
				}
			} catch (SQLException | MetaException e) {
				LOG.error("reloadHandsets", e);
			} finally {
				DbUtils.closeQuietly(con, s, r);
			}
		}
	}

	public Map<String,SpectralinkHandset> filterHandsets(StaffGroupTypes groupType, Integer staffGroupId) {
		Map<String,SpectralinkHandset> map = new HashMap<String,SpectralinkHandset>();
		for (SpectralinkHandset h : handsets.values()) {
			if (groupType != null && staffGroupId != null) {
				if (h.isStaffGroupType(groupType) && h.isMember(staffGroupId)) map.put(h.getAddress(), h);
			} else if (groupType != null) {
				if (h.isStaffGroupType(groupType)) map.put(h.getAddress(), h);
			} else if (staffGroupId != null) {
				if (h.isMember(staffGroupId)) map.put(h.getAddress(), h);
			}
		}
		return map;
	}

//	private void handsetLogin(String address, Integer loginId) {
//		try {
//			Handset h = handsets.get(address);
//			if (h == null) return;
//			if (loginId == null) {
//				h.handsetLog(LogSrc.LOGOUT, null);
//				h.setLoginId(null);
//			} else {
//				h.setLoginId(loginId);
//				h.handsetLog(LogSrc.LOGIN, null);
//			}						
//		} catch (Exception e) {
//			LOG.error("handsetLogin", e);
//		}
//	}

	public void reloadHandsetAlarmSetup() {
		synchronized(tasks) {
			reloadHandsets();

			handsetAlarms.clear();

			Connection con = null;
			Statement s = null;
			ResultSet r = null;
			String q = "";

			try {
				con = Tools.getCon();
				q = "SELECT * FROM handset_alarm_setup";
				LOG.debug(q);
				s = con.createStatement();
				r = s.executeQuery(q);

				while (r.next()) {
					HandsetAlarmSetup has = GsonBaseModel.gson.fromJson(r.getString("setup"), HandsetAlarmSetup.class);					
					handsetAlarms.put(has.getId(), has);
				}
			} catch (SQLException | MetaException e) {
				LOG.error("reloadHandsetAlarmSetup", e);
			} finally {
				DbUtils.closeQuietly(con, s, r);
			}			
		}
	}

	public int getNextMsfId() {
		int id = 0;
		while (id == 0) id = EVENT_ID_BASE++ & 0xffff;
		return id;
	}

	public HandsetTask addEvent(Object userObject, HandsetTaskAction setup, HandsetTaskEventListener listener) {
		synchronized(tasks) {
			HandsetTask e = new SpectralinkHandsetTask(userObject, setup, listener);
			if (userObject instanceof Transport) {
				Transport t = (Transport) userObject;
				if (!t.getTransportRequest().getAgentList().isEmpty()) reloadHandsets();
			}
			tasks.put(e.getId(), e);
			return e;
		}
	}
	
	public void changeTaskPriority(int id, int priority) {
		synchronized(tasks) {
			HandsetTask e = tasks.get(id);
			if (e == null) return;
			LOG.info("[{}] changing priority: {} >> {}", e, e.getSetup().getPriority(), priority);
			e.getSetup().setPriority(priority);
		}
	}

	public void modifyTransport(int id, Transport transport, HandsetTaskAction hta) throws MetaException {
		synchronized(tasks) {
			HandsetTask e = tasks.get(id);
			if (e == null) throw new MetaException("Solicitação de transporte não encontrada");
			if (!(e.getUser() instanceof Transport)) throw new MetaException("Operação não suportada");
			if (!transport.getTransportRequest().getAgentList().isEmpty()) reloadHandsets();
			e.reconfigure(transport, hta);
		}
	}

	public void resetTransport(int id) throws MetaException {
		synchronized(tasks) {
			HandsetTask e = tasks.get(id);
			if (e == null) throw new MetaException("Solicitação de transporte não encontrada");
			if (!(e.getUser() instanceof Transport)) throw new MetaException("Operação não suportada");
			for (Member m : e.getMembers().values()) {
				m.resetSteps();
			}
		}
	}	

	public void removeEvent(int id) {
		synchronized(tasks) {
			if (id == 0) {
				for (HandsetTask e : tasks.values()) e.setMarkedForDeletion(true);
			} else {
				HandsetTask e = tasks.get(id);
				if (e != null) {
					e.setMarkedForDeletion(true);
				} else {
					LOG.error("Remove event: {} not found ", id);
				}
			}
		}
	}

	private boolean canSendQuery(String address, SpectralinkRequest request) {
		if (address != null && isInTextCall(address)) {
			return false;
		} else if (request == null) {
			return true;
		} else if (request.getStatus() == RequestStates.FINISHED) {
			Integer userNotInRange = 3;
			int toElapse = 0;
			if (request.isClear()) {
				toElapse = RESPONSE_TIMEOUT;
			} else if (userNotInRange.equals(request.getReleaseReason())) {
				toElapse = OUT_OF_RANGE_TIMEOUT;
			} else {
				toElapse = RESEND_TIMEOUT;
			}
			if (System.currentTimeMillis() - request.getTimeFinished() >= toElapse) {
				return true;
			}
		} 
		return false;
	}

	private boolean canSendMsg(String address, SpectralinkRequest request) {
		if (address != null && isInTextCall(address)) {
			return false;
		} else if (request == null) {
			return true;
		} else if (request.getStatus() == RequestStates.FINISHED) {
			Integer userNotInRange = 3;
			int toElapse = 0;
			if (request.isClear()) {
				toElapse = 0;
			} else if (userNotInRange.equals(request.getReleaseReason())) {
				toElapse = OUT_OF_RANGE_TIMEOUT;
			} else {
				toElapse = RESEND_TIMEOUT;
			}
			if (System.currentTimeMillis() - request.getTimeFinished() >= toElapse) {
				return true;
			}
		} 
		return false;
	}

	private void configure() {
		String[] props = {"host", 
				"user", 
				"password", 
				"max_processes", 
				"response_timeout", 
				"resend_timeout", 
				"out_of_range_timeout", 
				"delete_delay", 
				"text_call_timeout", 
				"member_request_timeout",
				"login_handset_poll",
				"logout_handset_poll"
				};
		for (String s : props) {
			String value = Config.get("sl." + s);
			if (value == null) continue;
			switch (s) {
			case "host":
				host = value;
				break;
			case "user":
				user = value;
				break;
			case "password":
				password = value;
				break;
			case "max_processes":
				MAX_PROCESSES = Integer.parseInt(value);
				break;
			case "response_timeout":
				RESPONSE_TIMEOUT = Integer.parseInt(value);
				break;
			case "resend_timeout":
				RESEND_TIMEOUT = Integer.parseInt(value);
				break;
			case "out_of_range_timeout":
				OUT_OF_RANGE_TIMEOUT = Integer.parseInt(value);
				break;
			case "delete_delay":
				DELETE_DELAY = Integer.parseInt(value);
				break;
			case "text_call_timeout":
				TEXT_CALL_TIMEOUT = Integer.parseInt(value);
				break;
			case "member_request_timeout":
				MEMBER_REQUEST_TIMEOUT = Integer.parseInt(value);
				break;
			case "login_handset_poll":
				LOGIN_HANDSET_POLL = Integer.parseInt(value);
				break;
			case "logout_handset_poll":
				LOGOUT_HANDSET_POLL = Integer.parseInt(value);
				break;
			}
		}	
	}

	public BaseModel getSettings() {
		BaseModel m = new BaseModel();
		m.set("host", host);
		m.set("user", user);
		m.set("password", password);
		m.set("max_processes", MAX_PROCESSES);
		m.set("response_timeout", RESPONSE_TIMEOUT);
		m.set("resend_timeout", RESEND_TIMEOUT);
		m.set("out_of_range_timeout", OUT_OF_RANGE_TIMEOUT);
		m.set("delete_delay", DELETE_DELAY);
		m.set("text_call_timeout", TEXT_CALL_TIMEOUT);
		m.set("member_request_timeout", MEMBER_REQUEST_TIMEOUT);
		m.set("login_handset_poll", LOGIN_HANDSET_POLL);
		m.set("logout_handset_poll", LOGOUT_HANDSET_POLL);
		m.set("attach_task_delete_hours", Integer.parseInt(Config.get("sl.attach_task_delete_hours")));
		m.set("delete_validity_minutes", Integer.parseInt(Config.get("sl.delete_validity_minutes")));
		return m;
	}

	private void processEvent(HandsetTask e, Member m, Step s, int action) {
		long now = System.currentTimeMillis();
		int actionMask = 1 << (0x0f & action); 
		if ( (actionMask & s.getScreen().getResponses()) == actionMask ) {
			if (s.getT1() != 0) {
				LOG.warn("[{}:{}:{}] Not overriding T1", e.getId(), m.getHandset().getAddress(), m.getStep());
			} else if (s.getResponse() == Spectralink.R_NONE) {
				s.setResponse(action);
				s.setT1(now);
				
				switch (action) {
				case Spectralink.R_ACCEPT:
				case Spectralink.R_REJECT:
				case Spectralink.R_START:
				case Spectralink.R_FINISH:
					processResponseScript(e, m);
					break;
				}
				
				HandsetScreen next = s.getScreen().getScreen(actionMask);
				if (next.getResponses() == 0) {
					if (next.isEnabled()) {
						messageControl.addMessage(m.getHandset().getAddress(), next, (SpectralinkHandsetTask) e, 10 * 60);
					} else {
						Spectralink.getInstance().sendDelete(Spectralink.PRIORITY_HIGH, 0, e.getId(), m.getHandset().getAddress());
					}
				} else { 
					m.setStep(next);
					m.getCurrent().setStart(now);
					if (next.hasResponse(Spectralink.SL_START) && e.getSetup().getStartDelaySecs() != 0) {
						Spectralink.getInstance().sendDelete(Spectralink.PRIORITY_HIGH, 0, e.getId(), m.getHandset().getAddress());
					} else if (next.hasResponse(Spectralink.SL_FINISH) && e.getSetup().getFinishDelaySecs() != 0) {
						Spectralink.getInstance().sendDelete(Spectralink.PRIORITY_HIGH, 0, e.getId(), m.getHandset().getAddress());
					}
				}
				
				e.getListener().response(new HandsetTaskNotification(e, m.getHandset().getAddress(), 0, action));
				
				switch (action) {
				case Spectralink.R_ACCEPT:
					if (e.confirmed() == e.getSetup().getMinMembers()) {								
						for (Member member : e.getMembers().values()) {
							if (member == m) continue;
							Step step = member.getStep(Spectralink.SL_ACCEPT);
							if (step.getResponse() != Spectralink.R_NONE) continue;
							step.setResponse(Spectralink.R_DELETE);
							step.setT1(now);
							member.setStep(e.getSetup().getInitialScreen());
							if (e.getSetup().getDiscardedScreen().isEnabled()) {
								messageControl.addMessage(member.getHandset().getAddress(), e.getSetup().getDiscardedScreen(), (SpectralinkHandsetTask) e, 10 * 60);
							} else {
								Spectralink.getInstance().sendDelete(Spectralink.PRIORITY_LOW, 0, e.getId(), member.getHandset().getAddress());
							}
							LOG.info("[{}:{}:{}] Member DISCARDED", e.getId(), member.getHandset().getAddress(), 0);
						}
					} else {
						if (e.getUser() instanceof Transport && e.getSetup().getMinMembers() > 1 && "true".equals(Config.get("transport.multiAgentPriorityOn1stAccept")) && e.getPriority() != TransportSetup.MAX_PRIORITY + 1) {
							changeTransportPriority((Transport) e.getUser());
						}
					}
					break; 
				case Spectralink.R_REJECT:
					m.incReject();
					break;
				case Spectralink.R_FINISH:
					if (e.getFinishTimer() == 0) {
						LOG.info("[{}:{}:{}] MEMBER triggered finish timer", e.getId(), m.getHandset().getAddress(), m.getStep());
						e.setFinishTimer(System.currentTimeMillis());
					}
					LOG.info("[{}:{}:{}] TASK COMPLETED", e.getId(), m.getHandset().getAddress(), m.getStep());
					m.updateLastTask();
					break;
				}
			} else {
				LOG.warn("[{}:{}:{}] Bad state for action: {}", e.getId(), m.getHandset().getAddress(), m.getStep(), action);
				Spectralink.getInstance().sendDelete(Spectralink.PRIORITY_LOW, 0, e.getId(), m.getHandset().getAddress());
			}
		} else if (action == Spectralink.R_NONE) {
			LOG.warn("[{}:{}:{}] No response yet", e.getId(), m.getHandset().getAddress(), m.getStep());
		} else if (action == Spectralink.R_DELETE){
			if (s.getResponse() == Spectralink.R_NONE && s.hasInteraction()) {
				LOG.warn("[{}:{}:{}] MESSAGE ABSENT", e.getId(), m.getHandset().getAddress(), m.getStep());
				s.setT0(0);
			} else {
				LOG.warn("[{}:{}:{}] DELETED", e.getId(), m.getHandset().getAddress(), m.getStep());
			}
		} 
	}

	private void processResponseScript(HandsetTask task, Member m) {
		String code = task.getSetup().getScripts().get(ScriptHooks.RESPONSE_RECEIVED.name());
		if (code != null) {
			// ScriptHooks.RESPONSE_RECEIVED
			Context cx = Context.enter();
			try {
				cx.setLanguageVersion(Context.VERSION_1_2);
				ScriptableObject scope = new ImporterTopLevel(cx);
				scope.defineFunctionProperties( new String[] {"defineClass"}, Global.class, ScriptableObject.DONTENUM);
				ScriptableObject.putConstProperty(scope, "SC", SurgicalCenterDaemon.getInstance());
				ScriptableObject.putConstProperty(scope, "IFACES", InterfacesDaemon.getInstance());				
				ScriptableObject.putConstProperty(scope, "TASK", task);
				ScriptableObject.putConstProperty(scope, "HANDSET", m.getHandset());
				ScriptableObject.putConstProperty(scope, "MEMBER", m);
				ScriptableObject.putConstProperty(scope, "HTM", HandsetTaskManager.getInstance());	
				ScriptableObject.putConstProperty(scope, "SL", Spectralink.getInstance());
				ScriptableObject.putConstProperty(scope, "TAP", TapDaemon.getInstance());
				ScriptableObject.putConstProperty(scope, "FS", FreeSwitchController.getInstance());
				ScriptableObject.putConstProperty(scope, "EVENTS", EventsDaemon.getInstance());
				ScriptableObject.putConstProperty(scope, "TRANSPORTS", TransportsDaemon.getInstance());
				ScriptableObject.putConstProperty(scope, "MD", HandsetEventsDaemon.getInstance());
				ScriptableObject.putConstProperty(scope, "LOG", LOG);
				LOG.trace("SCRIPT [{}:{}]: {}", ScriptHooks.RESPONSE_RECEIVED, m.getHandset().getAddress(), code);
				cx.evaluateString(scope, Config.get("script.global"), "GLOBALS", 1, null);
				Object result = cx.evaluateString(scope, code, ScriptHooks.RESPONSE_RECEIVED.name(), 1, null);
				LOG.info("RESULT [{}:{}]: {}", ScriptHooks.RESPONSE_RECEIVED, m.getHandset().getAddress(), result);
			} catch (Exception e) {
				LOG.error(ScriptHooks.RESPONSE_RECEIVED.name(), e);
			} finally {
				Context.exit();
			}					
		}		
	}

	@Override
	public boolean canProcessQueue(String address) {
		synchronized(tasks) {
			return isInTextCall(address) ? false : true;
		}
	}

	@Override
	public void requestCompleted(SpectralinkRequest request) {
		synchronized(tasks) {
			LOG.debug("RESPONSE: {}", request);

			handsetsCheck(request);

			messageControl.responseReceived(request);
			
			for (HandsetTask e : tasks.values()) {
				for (Member m : e.getMembers().values()) {
					Step s = m.getStep(request);
					if (s == null) continue;

					if (request.isClear()) {
						// for each response received, add the address to the deleteList
						if (!e.getDeleteList().contains(m.getHandset().getAddress())) {
							e.getDeleteList().add(m.getHandset().getAddress());
						}
						
						if (s.getT0() != 0) {
							LOG.debug("[{}:{}:{}] Not overriding T0", e.getId(), m.getHandset().getAddress(), m.getStep());
						} else if ( (Integer) request.getParams()[0] == Spectralink.MSG_SMS) {
							LOG.debug("[{}:{}:{}] T0 SET", e.getId(), m.getHandset().getAddress(), m.getStep());
							long time = System.currentTimeMillis();
							s.setT0(time);
						} else {
							LOG.debug("[{}:{}:{}] QUERY delivered (not overriding T0)", e.getId(), m.getHandset().getAddress(), m.getStep());
						}

						HashMap<String, Object> event = request.getResponse();
						if (!event.isEmpty()) {
							Integer action = (Integer) event.get("action");
							processEvent(e, m, s, action);
						}
					} else {
						LOG.error("[{}:{}:{}] Message failed: {}", e.getId(), m.getHandset().getAddress(), m.getStep(), request);
						Integer oper = (Integer) request.getParams()[0];
						if (request.getFinishedReason() == FinishedReasons.SUCCEEDED && (oper == Spectralink.MSG_QUERY || oper == Spectralink.MSG_SMS)) {
							LOG.warn("[{}:{}:{}] T0 RESET message NOT received", e.getId(), m.getHandset().getAddress(), m.getStep());
							if ("USER_NOT_IN_RANGE".equals(request.getError()) || "UNKNOWN_USER".equals(request.getError())) {
								m.incNotInRange();
							}
							s.setT0(0);
						} else if (request.getFinishedReason() == FinishedReasons.TIMEDOUT && oper == Spectralink.MSG_SMS) {
							LOG.warn("[{}:{}:{}] T0 RESET message NOT received", e.getId(), m.getHandset().getAddress(), m.getStep());
							s.setT0(0);
						}
					}
					return;
				}
			}
		}					
	}

	@Override
	public void unsolicitedEvent(String type, HashMap<String, Object> event) {
		synchronized(tasks) {
			LOG.info("UNSOLICITED: {}", event);
			if (type.equals("endpoint_sms_advanced")) {
				String member = (String) event.get("from");
				Integer action = (Integer) event.get("action");
				Integer id = (Integer) event.get("messageid");

				if (member == null || action == null || id == null) {
					LOG.error("Spectralink event {} missing mandatory members", type);
					return;
				} else if (!isKnown(member)) {
					LOG.warn("Spectralink event {} from unhandled member {}", type, member);
					return;
				}

				handsetsCheck(member, event);

				if (id == 0) return;

				HandsetTask e = tasks.get(id);
				if (e == null) {
					LOG.warn("Invalid event: {}", id);
					if (action != Spectralink.R_DELETE) {
						Spectralink.getInstance().sendMsg(Spectralink.PRIORITY_LOW, 0, 
								Spectralink.SL_DELETE, 
								id, 
								member, 
								Spectralink.MSF_GREEN_INACTIVE_ALARM, 
								0x90,  // FIXME: hardcoded priority 9
								Spectralink.ALERT_TONE1, 
								false, 
								0, 
								"TAREFA JÁ FINALIZADA",
								"");
					}
					return;
				}

				Member m = e.getMembers().get(member);
				if (m == null) {
					// DELETE received with a valid task
					// send it down to the Handset
					// it MAY be a handset ack for MAN DOWN
					// FIXME: DIRTY AND UGLY
					SpectralinkHandset h = handsets.get(member);
					if (h != null && action == Spectralink.R_DELETE) {
						h.handsetResponse();
					}
					LOG.warn("[{}] Invalid member: {}", e.getId(), member);
					return;
				} else {
					Step s = m.getCurrent();
					processEvent(e, m, s, action);					
				} 
			} else if (type.equals("endpoint_hardware_extension")) {
				String member = (String) event.get("from");
				SpectralinkHandset h = handsets.get(member);
				if (h == null) return;
				int element = (int) event.get("element");
				int reason = (int) event.get("reason");
				byte[] data = (byte[]) event.get("data");
				if (reason == Spectralink.HE_ALARM) {
					Spectralink.getInstance().alarmAck(member, element);
					h.sensorAlarm(element, data);
				} else if (reason == Spectralink.HE_RESTORE) {
					h.sensorRestore(element, data);
				} else if (reason == Spectralink.HE_READ_SENSORS) {
					switch (data[0]) {
					case Spectralink.HE_SENSOR_ALARM:
						h.sensorAlarm(element, null);
						break;
					case Spectralink.HE_SENSOR_NORMAL:
						h.sensorRestore(element, null);
						break;
					case Spectralink.HE_SENSOR_DISABLED:
						h.sensorDisabled();
						break;
					default:
						break;
					}
				}
			} else if (type.equals("endpoint_status")) {
				try {
					Integer status = (Integer) event.get("status");
					if (status == null || status != 11 /*charging state*/) return;
					String member = (String) event.get("from");
					SpectralinkHandset h = handsets.get(member);
					if (h == null) return;
					byte[] data = (byte[]) event.get("data");
					h.endpointCharging(data[0] == 0x1);					
				} catch (Exception e) {
					LOG.error("endpoint_status", e);
				}
			} else if (type.equals("endpoint_attached")) {
				String member = (String) event.get("from");
				SpectralinkHandset h = handsets.get(member);
				if (h != null) h.endpointAttached(true);
			} else if (type.equals("endpoint_detached")) {
				String member = (String) event.get("from");
				SpectralinkHandset h = handsets.get(member);
				if (h != null) h.endpointAttached(false);
			} else if (type.equals("endpoint_call_setup")) {
				try {
					int call = (Integer) event.get("call");
					String from = (String) event.get("from");
					if (!isKnown(from)) {
						LOG.warn("[{}:{}] IGNORING TEXT CALL", call, from);
						return;
					}
					final TextService tc = new TextService(call, from, (String) event.get("to"));
					if (tc.getRequest() != null && tc.getRequest().isClear()) {
						Iterator<Entry<Integer, TextService>> it = calls.entrySet().iterator();
						while (it.hasNext()) {
							Entry<Integer, TextService> e = it.next();
							if (e.getKey() == call) continue;
							if (e.getValue().getFrom().equals(from)) {
								LOG.warn("REMOVING OLD TEXT CALL: [{}:{}]", e.getKey(), from); 
								it.remove();
							}
						}
						calls.put(call, tc);
						tc.run();
						LOG.debug("CALLS: {}", calls);						
					} else {
						LOG.info("TEXT CALL FAILED: {}", tc.getRequest());
					}
				} catch (Exception e) {
					LOG.error("endpoint_call_setup", e);
				}
			} else if (type.equals("endpoint_call_release")) {
				int call = (Integer) event.get("call");
				final TextService tc = calls.remove(call);
				LOG.debug("CALLS: {}", calls);
				if (tc != null) {
					LOG.info("TEXT CALL RELEASED: {}", tc.getRequest());
				} else {
					LOG.warn("INVALID TEXT CALL: {}", call);
				}
			} else if (type.equals("endpoint_call_menu")) {
				int call = (Integer) event.get("call");
				final TextService tc = calls.get(call);
				if (tc != null) {
					tc.processMenu( (Integer) event.get("item"));
					if (!tc.getRequest().isClear()) {
						LOG.error("TEXT CALL FAILED: {}", tc.getRequest());
						calls.remove(call);
						LOG.debug("CALLS: {}", calls);
					}
				} else {
					LOG.warn("INVALID TEXT CALL: {}", call);
				}
			} else if (type.equals("endpoint_call_key")) {
				int call = (Integer) event.get("call");
				final TextService tc = calls.get(call);
				if (tc != null) {
					tc.processKey((String) event.get("key"));
					if (!tc.getRequest().isClear()) {
						LOG.error("TEXT CALL FAILED: {}", tc.getRequest());
						calls.remove(call);
						LOG.debug("CALLS: {}", calls);
					}
				} else {
					LOG.warn("INVALID TEXT CALL: {}", call);
				}
			} else if (type.equals("endpoint_call_prompt")) {
				int call = (Integer) event.get("call");
				final TextService tc = calls.get(call);
				if (tc != null) {
					tc.processPrompt((String) event.get("text"));
					if (!tc.getRequest().isClear()) {
						LOG.error("TEXT CALL FAILED: {}", tc.getRequest());
						calls.remove(call);
						LOG.debug("CALLS: {}", calls);
					}
				} else {
					LOG.warn("INVALID TEXT CALL: {}", call);
				}
			}
		}
	}

	public void releaseTextCall(TextService ts) {
		LOG.info("TEXT CALL RELEASED FROM HANDSET: {}", ts.getFrom());
		Spectralink.getInstance().callRelease(ts.getCallId());
		calls.remove(ts.getCallId());
		LOG.debug("CALLS: {}", calls);		
	}

	public boolean isKnown(String address) { return handsets.get(address) != null; }

	private void handsetsCheck(String member, HashMap<String, Object> event) {
		SpectralinkHandset h = handsets.get(member);
		if (h == null)
			return;
		try {
			Object[] rfpArray = (Object[]) event.get("rfp_map");
			Object[] estatus = (Object[]) event.get("enhanced_status");
			h.update(rfpArray, (Integer) estatus[0], (Integer) estatus[1]);
		} catch (Exception e) {
			LOG.error("handsetsCheck", e);
		}
	}

	private void handsetsCheck(SpectralinkRequest request) {
		try {
			String member = (String) request.getMatchValue("from");
			if (member == null) return;
			SpectralinkHandset h = handsets.get(member);
			if (h == null) return;

			if (request.isClear()) {
				String type = (String) request.getResponse().get("type");
				if ("endpoint_sms_advanced".equals(type)) {
					Object[] rfpArray = (Object[]) request.getResponse().get("rfp_map");
					Object[] estatus = (Object[]) request.getResponse().get("enhanced_status");
					h.update(rfpArray, (Integer) estatus[0], (Integer) estatus[1]);
				}				
			} else {
				h.endpointRelease(request.getReleaseReason());
			}
		} catch (Exception e) {
			LOG.error("handsetsCheck", e);
		}
	}

	private void processDelete(HandsetTask e) {
		try {
			Spectralink spectralink = Spectralink.getInstance();

			HandsetScreen screen = e.getSetup().getFinishedScreen();
			for (Member m : e.getMembers().values()) {				
				Step s = m.getStep(Spectralink.SL_ACCEPT);
				if (e.checkDone()) {
					Step f = m.getStep(Spectralink.SL_FINISH);
					if (s != null && f != null && f.getResponse() != Spectralink.R_FINISH && s.getResponse() == Spectralink.R_ACCEPT) {
						m.updateLastTask();
					}
				}
				if (s != null && s.getT0() != 0 && (s.getResponse() == Spectralink.R_ACCEPT || s.getResponse() == Spectralink.R_NONE)) {
					TextService ts = getTextCall(m.getHandset().getAddress());
					int delay = 0;
					if (ts != null) {
						delay = 5000;
						ts.scheduleTimeout(3000);
					}
					if (screen.isEnabled()) {
						spectralink.sendMsg(Spectralink.PRIORITY_NORMAL, delay, 
								screen.getResponses(), 
								e.getId(), 
								m.getHandset().getAddress(), 
								screen.getIcon(), 
								screen.getColor() | (e.getPriority() << 4), 
								screen.getAlertTone(), 
								screen.isVibrate(), 
								screen.getAlertVolume(), 
								screen.getText(),
								"");
					} else {
						messageControl.addDelete(Spectralink.PRIORITY_NORMAL, m.getHandset().getAddress(), e.getId(), -1, delay);
					}

				}
			}
			if (e.getSetup().getSupervisor().getSupervisorGroupId() != 0) {
				for (HandsetRecord h : getGroupMembers(e.getSetup().getSupervisor().getSupervisorGroupId(), null)) {
					if (isInTextCall(h.getAddress())) continue;										
					spectralink.sendMsg(Spectralink.PRIORITY_NORMAL, 0, 
							screen.getResponses(), 
							e.getId(), 
							h.getAddress(), 
							screen.getIcon(), 
							screen.getColor() | (e.getPriority() << 4), 
							screen.getAlertTone(), 
							screen.isVibrate(), 
							screen.getAlertVolume(), 
							screen.getText(),
							"");
				}
			}

			for (String address : e.getDeleteList()) {
				if (isInTextCall(address)) continue;
				messageControl.addDelete(Spectralink.PRIORITY_LOW, address, e.getId(), -1, DELETE_DELAY);
			}
			LOG.info("[{}] EVENT DELETED", e.getId());
		} catch (Exception ex) {
			LOG.error("[{}] DELETE EVENT", e.getId(), ex.getMessage());
		}
	}

	private void processStep(HandsetTask e, Member m) {
		Spectralink spectralink = Spectralink.getInstance();
		Step s = m.getCurrent();
		if ( s == null) return;
		
		long now = System.currentTimeMillis();

		if (s.getT0() != 0 && s.getT1() == 0 && System.currentTimeMillis() - s.getT0() >= RESPONSE_TIMEOUT && canSendQuery(m.getHandset().getAddress(), s.getRequest())) {
			s.setRequest(spectralink.sendQuery(Spectralink.PRIORITY_HIGH, 0, e.getId(), m.getHandset().getAddress()));
			LOG.info("[{}:{}:{}] QUERY queued: {}", e.getId(), m.getHandset().getAddress(), m.getStep(), s.getRequest());
		} else if (s.getT0() == 0 && canSendMsg(m.getHandset().getAddress(), s.getRequest())) {
			boolean sendStep = true;
			if (s.hasResponse(Spectralink.SL_START) && !s.hasElapsed(e.getSetup().getStartDelaySecs())) {
				sendStep = false;
			} else if (s.hasResponse(Spectralink.SL_FINISH) && !s.hasElapsed(e.getSetup().getFinishDelaySecs())) {
				sendStep = false;
			} else if (e.getUser() instanceof Transport && 
					e.getSetup().getCallMode() == CallModes.ALL &&
					m.getStep() == 0 &&
					!canSendGroup(StaffGroupTypes.TRANSPORT, e.getSetup().getGroupId(), m.getHandset().getAddress(), e)) {
				sendStep = false;
			}
			if (sendStep) {
				s.setRequest(spectralink.sendMsg(Spectralink.PRIORITY_HIGH, 0, 
						s.getScreen().getResponses(), 
						e.getId(), 
						m.getHandset().getAddress(), 
						s.getScreen().getIcon(),
						s.getScreen().getColor() | (e.getPriority() << 4), 
						s.getScreen().getAlertTone(), 
						s.getScreen().isVibrate(), 
						s.getScreen().getAlertVolume(), 
						s.getScreen().getText(), 
						""));										
				LOG.info("[{}:{}:{}] STEP queued: {}", e.getId(), m.getHandset().getAddress(), m.getStep(), s.getRequest());									
			}
		} else if (s.getResponse() == Spectralink.R_REJECT) {
			if (e.confirmed() < e.getSetup().getMinMembers() && e.getSetup().getResetRejectedSecs() != 0 && System.currentTimeMillis() - s.getT1() >= e.getSetup().getResetRejectedSecs() * 1000) {
				s.reset( e.getSetup().getCallMode() == CallModes.CYCLIC ?  Spectralink.R_DELETE : Spectralink.R_NONE);
				LOG.info("[{}:{}:{}] REJECTED RESET", e.getId(), m.getHandset().getAddress(), m.getStep());
			}														
		} 

		HandsetTaskSupervisor sup = e.getSetup().getSupervisor(); 
		if (sup.getMaxStart() != 0 && s.hasResponse(Spectralink.SL_START) && s.getT1() == 0) {
			// REGRA DE DESLOCAMENTO
			long ref;
			Step stepRef = m.getStep(Spectralink.SL_ACCEPT);
			if (stepRef != null) {
				ref = stepRef.getT1();
			} else {
				ref = e.getT0();
			}
			if ((now - ref) > sup.getMaxStart() * 1000) { 
				notifySupervisor(m.getStartTimeout(), AlarmTypes.START_TIMEOUT, e, m);
			}					
		} else if (sup.getMaxFinish() != 0 && s.hasResponse(Spectralink.SL_FINISH) && s.getT1() == 0 && !e.checkDone()) {
			// REGRA DE FINALIZAÇÃO
			long ref;
			Step stepRef;
			if (null != (stepRef = m.getStep(Spectralink.SL_START))) {
				ref = stepRef.getT1();
			} else if (null != (stepRef = m.getStep(Spectralink.SL_ACCEPT))) {
				ref = stepRef.getT1();
			} else {
				ref = e.getT0();
			}
			if ((now - ref) > sup.getMaxFinish() * 1000) { 
				notifySupervisor(m.getFinishTimeout(), AlarmTypes.FINISH_TIMEOUT, e, m);
			}								
		} else if (sup.getMinFinish() != 0 && s.hasResponse(Spectralink.SL_FINISH) && s.getT1() != 0 && (now - s.getT1()) < sup.getMinFinish() * 1000) {
			// REGRA DE FINALIZAÇÃO INCORRETA
			notifySupervisor(m.getFinishEarly(), AlarmTypes.FINISH_EARLY, e, m);
		}		
	}

	private static final Comparator<HandsetTask> TASK_SORT = new Comparator<HandsetTask>() {
		@Override
		public int compare(HandsetTask o1, HandsetTask o2) {			
			if (o1.getSetup().getPriority() == o2.getSetup().getPriority()) {
				return Long.compare(o1.getT0(), o2.getT0());
			}
			return -Integer.compare(o1.getSetup().getPriority(), o2.getSetup().getPriority());
		}
	};

	private List<HandsetTask> getSortedTasks(int staffGroupId) {
		List<HandsetTask> list = new ArrayList<HandsetTask>();
		for (HandsetTask HandsetTask : tasks.values()) {
			if ( !HandsetTask.isMarkedForDeletion() 
					&& HandsetTask.getSetup().getCallMode() == CallModes.CYCLIC
					&& staffGroupId == HandsetTask.getSetup().getGroupId()) list.add(HandsetTask);			
		}
		Collections.sort(list, TASK_SORT);
//		if (!list.isEmpty()) LOG.info(list.toString());
		return list;
	}

	private void refreshAgentMembers() {
		if (!agentsCheckWatch.isTimeout()) return;

		try {
			for (HandsetTask t : tasks.values()) {
				if (t.refreshMembers() == 0) {
					if (t.checkDone()) continue;
					notifySupervisor(t.getNoAgent(), AlarmTypes.NO_AGENT, t, null);
				}
			}
		} catch (Exception e) {
			LOG.error("refreshAgentMembers", e);
		} finally {
			agentsCheckWatch.restart();
		}
	}

	private void processAgentQueues() {
		if (!queuesCheckWatch.isTimeout()) return;
		
		Connection con = null;
		Statement s = null;
		ResultSet r = null;
		try {
			con = Tools.getCon();
			s = con.createStatement();
			r = s.executeQuery("SELECT id_staff_group FROM staff_groups");
			while (r.next()) {
				processAgentQueue(r.getInt("id_staff_group"));
			}
		} catch (Exception e) {
			LOG.error("processAgentQueues", e);
		} finally {
			DbUtils.closeQuietly(con, s, r);
			queuesCheckWatch.restart();
		}
		
	}

	private void processAgentQueue(int staffGroupId) {
		long now = System.currentTimeMillis();
		Spectralink spectralink = Spectralink.getInstance();
		List<HandsetTask> sortedTasks = getSortedTasks(staffGroupId);
		
		for (HandsetTask e : sortedTasks) {			
			for (Member m : e.getMembers().values()) {
				Step s0 = m.getStep(Spectralink.SL_ACCEPT);
				if (s0 != null && s0.getResponse() == Spectralink.R_NONE) {
					try {
						if (now - m.getHandset().getLastAttempt() > MEMBER_REQUEST_TIMEOUT) {
							s0.reset(Spectralink.R_DELETE);
							m.incTimeout();							
							SpectralinkRequest r = spectralink.sendDelete(Spectralink.PRIORITY_NORMAL, 0, e.getId(), m.getHandset().getAddress());
							LOG.info("[{}:{}:{}] DELETE queued: {}", e.getId(), m.getHandset().getAddress(), m.getStep(), r);						
						}
					} catch (Exception ex) {
						LOG.error("Check timeout", ex);
					}
				}
			}
		}

		for (HandsetTask HandsetTask : sortedTasks) {
			int discarded = 0;
			int pending = 0;
			boolean timeout = false;

			for (Member m : HandsetTask.getMembers().values()) {
				Step s0 = m.getStep(Spectralink.SL_ACCEPT);
				if (s0 == null) continue;
				switch (s0.getResponse()) {
				case Spectralink.R_DELETE:
					discarded++;
					break;
				case Spectralink.R_NONE:
					pending++;	
					break;
				}
			}

			boolean notstarted = discarded == HandsetTask.getMembers().size();
			int min = HandsetTask.getSetup().getMinMembers(); 
			int required = min - HandsetTask.confirmed() - pending;

			// se não iniciado OU tempo expirado para aceite OU mínimo não atingido:
			if (notstarted || timeout || required > 0) {
				// selecionar próximo agente
				Member m = HandsetTask.getIdlest();
				if (m != null) {
					LOG.info("[{}:{}] ALLOCATED", HandsetTask.getId(), m.getHandset().getAddress());
					try {
						// definir a última tentativa
						m.getHandset().setLastAttempt(now);
						// definir o agente como pending:
						m.getStep(Spectralink.SL_ACCEPT).reset(Spectralink.R_NONE);
					} catch (Exception ex) {
						LOG.error("reset", ex);
					}
				}
			}				

			// processar os membros do grupo
			for (Member m : HandsetTask.getMembers().values()) {
				switch (m.getCurrent().getResponse()) {
				case Spectralink.R_REJECT:
				case Spectralink.R_NONE:
					processStep(HandsetTask, m);
					break;
				default:
					break;
				}
			}
		}		
	}				

	private void processHandsetCheck() {
		if (!handsetsCheckWatch.isTimeout()) return;
		
		try {
			long now = System.currentTimeMillis();
			for (SpectralinkHandset h : handsets.values()) {
//				if (h.getAddress().equals("1003") || h.getAddress().equals("1004")) {
//					System.out.println(h.getAddress());
//				}
				StaffMember member = h.getStaffMember();
				if (member != null && member.getPauseLimit() != null && now >= member.getPauseLimit()) {
					member.setPauseLimit(null);
					h.updateDb();
					h.handsetLog(LogSrc.PAUSE_FINISH, null, null);
					messageControl.addMessage(h.getAddress(), "Tempo de pausa excedido", SmsAlertTypes.PATTERN_7.id, null, 10 * 60);
				}
				if (isInTextCall(h.getAddress())) {
					continue;
				} else if (member == null && LOGOUT_HANDSET_POLL > 0 && (now - h.getLastCheckTime()) < (LOGOUT_HANDSET_POLL * 1000) ) {
					continue;
				} else if (member != null && LOGIN_HANDSET_POLL > 0 && (now - h.getLastCheckTime()) < (LOGIN_HANDSET_POLL * 1000) ) {
					continue;
				} else {
					h.checkResend();
					if (Spectralink.getInstance().isEndpointInQueue(h.getAddress())) {
						LOG.trace("[{}] Handset check: ALREADY IN QUEUE", h.getAddress());
						continue;
					}
					int checkId = 0;
					Spectralink.getInstance().sendQuery(Spectralink.PRIORITY_LOW, 0, checkId, h.getAddress());
					if (h.getHandsetModelId() == HandsetModels.MANDOWN.id) {
						Spectralink.getInstance().sensorQuery(Spectralink.HE_NOT_MOVING, h.getAddress());
					}
					LOG.trace("[{}] Handset check: QUEUED", h.getAddress());
					h.setLastCheckTime(now);
				}						
			}
		} catch (Exception e) {
			LOG.error("processHandsetCheck", e.getMessage());
		} finally {
			handsetsCheckWatch.restart();
		}
	}
	
	private void processTextCallCheck() {
		if (!textCallsCheckWatch.isTimeout()) return;
		
		try {			
			Iterator<Entry<Integer, TextService>> it = calls.entrySet().iterator();
			while (it.hasNext()) {
				Entry<Integer, TextService> entry = it.next();
				if (entry.getValue().hasTimedOut(TEXT_CALL_TIMEOUT)) {
					LOG.warn("TEXT CALL TIMED OUT: {}", entry.getKey());
					Spectralink.getInstance().callRelease(entry.getValue().getCallId());
					it.remove();
					LOG.debug("CALLS: {}", calls);
				}
			}
		} catch (Exception e) {
			LOG.error("processTextCallCheck", e);
		} finally {
			textCallsCheckWatch.restart();
		}
	}
	
	@Override
	public void run() {
		LOG.info("HandsetTaskManager thread entered");
		try {
			configure();
			Spectralink.createInstance(host, user, password, MAX_PROCESSES, this);
			synchronized(wakeUp) {
				wakeUp.notify(); 
			}
			
			while (running) {			
				synchronized(tasks) {
					// add new members as needed
					refreshAgentMembers();
					
					// pre-process pending tasks marked as CYCLIC
					processAgentQueues();

					Iterator<HandsetTask> it = tasks.values().iterator();
					while (it.hasNext()) {
						HandsetTask e = it.next();

						if (e.isMarkedForDeletion()) {
							processDelete(e);
							it.remove();
						} else {
							if ( e.getSetup().getCallMode() != CallModes.CYCLIC) {							
								for (Member m : e.getMembers().values()) {
									processStep(e, m);
								}
							}
							
							// 1) REJEIÇÃO TOTAL
							if (e.getSetup().getCallMode() == CallModes.CYCLIC) {
								if (e.getTotalCyclicMembers() == -1) {
									e.setTotalCyclicMembers(getGroupMembers(e.getSetup().getGroupId(), null).size());
								}
								if (e.getTotalCyclicMembers() > 0 && e.rejected() == e.getTotalCyclicMembers()) {
									notifySupervisor(e.getTotalRejection(), AlarmTypes.TOTAL_REJECTION, e, null);
								}
							} else if (e.getMembers().size() > 0 && e.rejected() == e.getMembers().size()) {
								notifySupervisor(e.getTotalRejection(), AlarmTypes.TOTAL_REJECTION, e, null);
							}
							HandsetTaskSupervisor sup = e.getSetup().getSupervisor();
							long now = System.currentTimeMillis();
							// 2) REGRA DE ACEITE
							if (sup.getMaxAccept() != 0 && e.confirmed() < e.getSetup().getMinMembers() && (now - e.getT0()) >= sup.getMaxAccept() * 1000) {
								notifySupervisor(e.getAcceptTimeout(), AlarmTypes.ACCEPT_TIMEOUT, e, null);
							}
						}						
					}	
				}
				
				processHandsetCheck();
				
				processTextCallCheck();

				Thread.sleep(100);
			}			
			Spectralink.shutdown();

		} catch (Exception exception) {
			LOG.error("HandsetTaskManager", exception);
		}
		LOG.info("HandsetTaskManager thread exited");
	}


	private void notifySupervisor(SupervisorInfo info, AlarmTypes type, HandsetTask e, Member m) {
		if (info.isNotified()) return;

		try {		
			HandsetTaskSupervisor sup = e.getSetup().getSupervisor();
			String superGroupName = getGroupName(sup.getSupervisorGroupId());
			String groupName = getGroupName(e.getSetup().getGroupId());
			AlarmEmail ae;
			switch (type) {
			case TOTAL_REJECTION:
				ae = new AlarmEmail(type, sup.getNotification(Checks.TOTAL_REJECTION).getEmail());
				break;
			case ACCEPT_TIMEOUT:
				ae = new AlarmEmail(type, sup.getNotification(Checks.ACCEPT_DELAY).getEmail());
				break;
			case START_TIMEOUT:
				ae = new AlarmEmail(type, sup.getNotification(Checks.START_DELAY).getEmail());
				break;
			case FINISH_TIMEOUT:
				ae = new AlarmEmail(type, sup.getNotification(Checks.FINISH_DELAY).getEmail());
				break;
			case FINISH_EARLY:
				ae = new AlarmEmail(type, sup.getNotification(Checks.FINISH_TOO_EARLY).getEmail());
				break;
			case NO_AGENT:
				ae = new AlarmEmail(type, sup.getNotification(Checks.NO_AGENT).getEmail());
				break;
			default:
				return;
			}
	
			Map<String,String> vars = new HashMap<String,String>();		
			if (e.getUser() instanceof EventItem) {
				EventItem re = (EventItem) e.getUser();
				vars.put("$event", re.getEventType().getEventType());
				vars.put("$wing", re.getBed().getWing());
				vars.put("$room", re.getBed().getRoom());
				vars.put("$bed", re.getBed().getBed());
				vars.put("$group", groupName);
			} else if (e.getUser() instanceof Transport) {
				Transport t = (Transport) e.getUser();
				vars.put("$event", "TRANSPORTE [" + t.getTransportRequest().getPatientId() + "]");
				Bed bed;
				switch (type) {
				case TOTAL_REJECTION:
				case ACCEPT_TIMEOUT:
				case START_TIMEOUT:
					bed = t.getBed0();
					break;
				case FINISH_TIMEOUT:
				case FINISH_EARLY:
				case NO_AGENT:
				default:
					bed = t.getBed1();
				}			
				vars.put("$wing", bed.getWing());
				vars.put("$room", bed.getRoom());
				vars.put("$bed", bed.getBed());
				vars.put("$group", groupName);
			} else if (e.getUser() instanceof HandsetEvent) {
				// TODO
			}
	
			if (m != null) {
				vars.put("$address", m.getHandset().getAddress());
				vars.put("$agent", m.getHandset().getStaffMember().getStaff());
			}
	
			AlarmsDaemon.getInstance().alarm(ae, true, vars);
			
			if (sup.getSupervisorGroupId() == 0) return;
	
			HandsetScreen screen;
	
			switch (type) {
			case TOTAL_REJECTION:
				screen = sup.getNotification(Checks.TOTAL_REJECTION).getScreen();
				break;
			case ACCEPT_TIMEOUT:
				screen = sup.getNotification(Checks.ACCEPT_DELAY).getScreen();
				break;
			case START_TIMEOUT:
				screen = sup.getNotification(Checks.START_DELAY).getScreen();
				break;
			case FINISH_TIMEOUT:
				screen = sup.getNotification(Checks.FINISH_DELAY).getScreen();
				break;
			case FINISH_EARLY:
				screen = sup.getNotification(Checks.FINISH_TOO_EARLY).getScreen();
				break;
			case NO_AGENT:
				screen = sup.getNotification(Checks.NO_AGENT).getScreen();
				break;
			default:
				return;
			}
			if (!screen.isEnabled()) {
				LOG.info("[{}] SUPERVISION TYPE DISABLED: [{}]", e.getId(), type);
				return;
			}
			
			if (screen.getText() != null) {
				if (m != null) {			
					screen.setText(screen.getText().replace("$h", m.getHandset().getAddress()));
					screen.setText(screen.getText().replace("$a", m.getHandset().getStaffMember().getStaff()));
				} 
			}
	
			info.addMembers(getGroupMembers(sup.getSupervisorGroupId(), null));
			if (info.getMembers().isEmpty()) {
				LOG.warn("[{}] NO SUPERVISOR LOGGED IN: [{}:{}]", e.getId(), type, superGroupName);
			} else {
				for (Handset handset : info.getMembers()) {
					messageControl.addMessage(handset.getAddress(), screen, (SpectralinkHandsetTask) e, 0);
					LOG.info("[{}] SUPERVISOR MSG QUEUED: [{}:{}:{}]", e.getId(), type, superGroupName, handset.getAddress());
				}
			}
		} catch (Exception ex) {
			LOG.error("notifiySupervisor", ex);
		} finally {
			info.setNotified(true);
		}
	}

	private String getGroupName(int supervisorGroupId) {
		Connection con = null;
		PreparedStatement ps = null;
		ResultSet r = null;
		try {
			con = Tools.getCon();
			ps = con.prepareStatement("SELECT staff_group from staff_groups WHERE id_staff_group=?");
			ps.setInt(1, supervisorGroupId);
			LOG.debug(Tools.stripObject(ps));
			r = ps.executeQuery();
			if (r.next()) return r.getString("staff_group");			
		} catch (Exception e) {
			LOG.error("getGroupName", e);
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
		return "GRUPO INEXISTENTE";
	}

	public boolean isInTextCall(String address) {
		return getTextCall(address) != null;
	}

	public TextService getTextCall(String address) {
		for (TextService ts : calls.values()) {
			if (ts.getFrom().equals(address)) {
				return ts;
			}
		}
		return null;
	}

	public boolean canSendGroup(StaffGroupTypes groupType, Integer staffGroupId, String address, HandsetTask task) {
		SpectralinkHandset h = filterHandsets(groupType, staffGroupId).get(address);
		if (h != null && h.getStaffMember() != null && h.getStaffMember().getPauseLimit() != null) return false;
		if (task != null && task.getSetup().getCallMode() == CallModes.CYCLIC && h != null && h.getLoginId() == null) return false;  

		MemberStatus status = null;
		Member m = null;
		for (HandsetTask t : tasks.values()) {
			
			if (t == task) continue;
			
			// must match the member
			if (null == (m = t.getMembers().get(address))) continue;
			status = m.getStatus();
//			if (status == MemberStatus.FINISHED) return true;
			
			if ( t.getSetup().getCallMode() == CallModes.CYCLIC) {
				boolean discarded = status == MemberStatus.DISCARDED;
				boolean rejected = status == MemberStatus.REJECTED;
				boolean idle = status == MemberStatus.UNKNOWN && m.getCurrent().getT0() == 0 && m.getCurrent().getRequest() == null;
				boolean finished = status == MemberStatus.FINISHED;
				if (!(discarded || rejected || finished) || idle) {
					LOG.trace("[{}] canSendGroup: FALSE discarded: {} rejected: {} finished: {} idle: {}", address, discarded, rejected, finished, idle);
					return false;
				}
				LOG.trace("[{}] canSendGroup: TRUE discarded: {} rejected: {} finished: {} idle: {}", address, discarded, rejected, finished, idle);			
			} else {
				boolean discarded = status == MemberStatus.DISCARDED;
				boolean rejected = status == MemberStatus.REJECTED && t.getSetup().getResetRejectedSecs() != 0 && t.confirmed() >= t.getSetup().getMinMembers();
				boolean idle = status == MemberStatus.UNKNOWN && m.getCurrent().getT0() == 0 && m.getCurrent().getRequest() == null;
				boolean finished = status == MemberStatus.FINISHED;
				if (!(discarded || rejected || finished) || idle) {
					LOG.trace("[{}] canSendGroup: FALSE discarded: {} rejected: {} finished: {} idle: {}", address, discarded, rejected, finished, idle);
					return false;
				}
				LOG.trace("[{}] canSendGroup: TRUE discarded: {} rejected: {} finished: {} idle: {}", address, discarded, rejected, finished, idle);			
			}
		}

		return !isInTextCall(address);
	}


	private static final List<MemberStatus> STATUS_ORDER = Arrays.asList(
			MemberStatus.STARTED,
			MemberStatus.CONFIRMED,
			MemberStatus.UNKNOWN,
			MemberStatus.REJECTED,
			MemberStatus.DISCARDED,
			MemberStatus.FINISHED);

	private static final Comparator<Member> STATUS_SORT = new Comparator<Member>() {
		@Override
		public int compare(Member o1, Member o2) {
			MemberStatus s1 = o1.getStatus();
			MemberStatus s2 = o2.getStatus();
			if (MemberStatus.REJECTED == s1 && s1 == s2) {
				boolean e1Ready = o1.getTask().confirmed() >= o1.getTask().getSetup().getMinMembers();
				boolean e2Ready = o2.getTask().confirmed() >= o2.getTask().getSetup().getMinMembers();
				if (e1Ready && !e2Ready) {
					return 1;
				} else if (e2Ready && !e1Ready) {
					return -1;
				} else {
					return 0;
				}
			}
			return Integer.compare(STATUS_ORDER.indexOf(s1), STATUS_ORDER.indexOf(s2));			
		}
	};

	public List<ModelData> getAgents(StaffGroupTypes groupType, Integer staffGroupId, boolean filterPending) {		
		synchronized(tasks) {
			List<ModelData> agents = new ArrayList<ModelData>();
			ListStore<ModelData> store = new ListStore<ModelData>();
			for (SpectralinkHandset h : filterHandsets(groupType, staffGroupId).values()) {
				BaseModel a = new BaseModel();
				a.set("id_login", h.getLoginId());
				a.set("name", h.getHandset());
				a.set("address", h.getAddress());
				a.set("signal", h.getSignalErrors() == 0);				
				a.set("id_patient", null);
				a.set("location", null);
				a.set("login_data", h.getStaffMember() == null ? null : h.getStaffMember().getLoginData());
				a.set("data_label", h.getStaffMember() == null ? null : h.getStaffMember().getDataLabel());
				a.set("login_time", h.getStaffMember() == null || h.getStaffMember().getLoginTime() == null ? null : System.currentTimeMillis() - h.getStaffMember().getLoginTime());
				a.set("logins", h.getStaffMember() == null ? null : h.getStaffMember().getLogins());
				a.set("first_login", h.getStaffMember() == null ? null : h.getStaffMember().getFirstLogin());
				a.set("status", null);
				a.set("available", canSendGroup(groupType, staffGroupId, h.getAddress(), null));
				a.set("elapsed", null);
				// FIXME: Handset has nothing to do with "groups" anymore
				// this is a hack (your're using ModelData as a HashMap to store anything you feel fits)
				a.set("group_names", h.getGroupNames(groupType));
				a.set("group_ids", h.getGroupIds(groupType));
				a.set("pause_remaining", h.getStaffMember() != null && h.getStaffMember().getPauseLimit() == null ? null : h.getStaffMember().getPauseLimit() - System.currentTimeMillis());
				a.set("timeouts", h.getStaffMember() != null ? h.getStaffMember().getTimeouts() : null);
				a.set("rejections", h.getStaffMember() != null ? h.getStaffMember().getRejections() : null);
				a.set("calls", h.getStaffMember() != null ? h.getStaffMember().getCalls() : null);
				a.set("status", null);
				List<Member> statusList = new ArrayList<Member>();
				for (HandsetTask e : tasks.values()) {
					Member m = e.getMembers().get(h.getAddress());
					if (m == null) continue;
					if (filterPending && !canSendGroup(groupType, staffGroupId, h.getAddress(), e)) continue;
					statusList.add(m);
				}
				if (!statusList.isEmpty()) {
					statusList.sort(STATUS_SORT);
					for (Member m : statusList) {
						LOG.debug("[{}:{}]: {}", m.getTask().getId(), m.getHandset().getAddress(), m.getStatus());
					}
					Member m = statusList.get(0);
					MemberStatus status = m.getStatus(); 
					switch (status) {
					case CONFIRMED:
					case STARTED:
					case UNKNOWN:
						a.set("status", status.toString());
						a.set("elapsed", m.getElapsedMilliseconds());
						if (m.getTask().getUser() instanceof Transport) {
							a.set("id_patient", ((Transport) m.getTask().getUser()).getTransportRequest().getPatientId());
						} else if (m.getTask().getUser() instanceof EventItem) {
							a.set("location", Tools.getDefaultLocation(((EventItem) m.getTask().getUser()).getBed()));
						}
						break;
					case REJECTED:
						if (m.getTask().confirmed() < m.getTask().getSetup().getMinMembers()) {
							a.set("status", status.toString());
							if (m.getTask().getUser() instanceof Transport) {
								a.set("id_patient", ((Transport) m.getTask().getUser()).getTransportRequest().getPatientId());
							} else if (m.getTask().getUser() instanceof EventItem) {
								a.set("location", Tools.getDefaultLocation(((EventItem) m.getTask().getUser()).getBed()));
							}
							try {
								long t = m.getStep(Spectralink.SL_REJECT).getT1();
								if (t > 0) {
									a.set("elapsed",  System.currentTimeMillis() - t);
								}
							} catch (Exception ex) { }
						}
						break;
					case DISCARDED:
					case FINISHED:
						a.set("elapsed", h.getStaffMember() == null || h.getStaffMember().getLastTask() == null ? null : System.currentTimeMillis() - h.getStaffMember().getLastTask());
						break;
					}
				} else {
					a.set("elapsed", h.getStaffMember() == null || h.getStaffMember().getLastTask() == null ? null : System.currentTimeMillis() - h.getStaffMember().getLastTask());				
				}
				agents.add(a);
				store.add(a);
			}
			return agents;
		}
	}

	public String handsetFinish(String address) {
		synchronized(tasks) { 
			try {
				String rc = "";
				for (HandsetTask e : tasks.values()) {
					Member m = e.getMembers().get(address);
					if (m == null) continue;
					if (e.checkDone()) {
						rc = "Tarefa já finalizada";
						continue;
					} else if (m.getStep() < 1) {
						rc = "Tarefa não está em um estado válido para ser finalizada";
						continue;
					}
					m.forceFinish();
					e.getListener().response(new HandsetTaskNotification(e, address, 2, Spectralink.R_FINISH));
					processResponseScript(e, m);
					return "Tarefa finalizada com sucesso";
				}
				return rc.isEmpty() ? "Ramal não está em associado a nenhuma tarefa" : rc;
			} catch (Exception e) {
				return e.getMessage();
			}
		}
	}

	public String handsetStart(String address) {
		synchronized(tasks) {
			try {
				String rc = "";
				for (HandsetTask e : tasks.values()) {
					Member m = e.getMembers().get(address);
					if (m == null) continue;
					if (m.getStatus() == MemberStatus.STARTED) {
						rc = "Tarefa já iniciada";
						continue;
					} else if (m.getStatus() != MemberStatus.CONFIRMED) {
						rc = "Tarefa não está em um estado válido para ser iniciada";
						continue;
					}
					m.forceStart();
					e.getListener().response(new HandsetTaskNotification(e, address, 1, Spectralink.R_START));
					processResponseScript(e, m);
					
					
					Step finish = m.getStep(Spectralink.SL_FINISH);
					if (finish != null) {
						finish.setStart(System.currentTimeMillis());
						m.setCurrent(finish);
					}					 	
					return "Tarefa iniciada com sucesso";
				}
				return rc.isEmpty() ? "Ramal não está associado a nenhuma tarefa" : rc;
			} catch (Exception e) {
				return e.getMessage();
			}
		}
	}

	public void sessionError() {
		synchronized(tasks) {			
			LOG.warn("CLEARING TEXT CALLS: SPECTRALINK SESSION ERROR");
			calls.clear();
			LOG.warn("CLEARING MESSAGE CONTROL: SPECTRALINK SESSION ERROR");
			messageControl.clear();
		}
	}

	public List<HandsetTask> getCancelableEvents(String address) {
		List<HandsetTask> result = new ArrayList<HandsetTask>();
		synchronized(tasks) {
			for (HandsetTask e : tasks.values()) {
				Member m = e.getMembers().get(address);
				if (m == null) continue;
				if (m.getResponse(Spectralink.SL_ACCEPT) != Spectralink.R_ACCEPT) continue;
				result.add(e);
			}
			return result;
		}		
	}

	private void cancelAcceptedEvents(String address) {
		synchronized(tasks) {
			for (HandsetTask e : getCancelableEvents(address)) {
				Member m = e.getMembers().get(address);
				m.resetSteps();
			}
		}		
	}

	public String getPauseLimit(String address) throws MetaException{
		synchronized(tasks) {
			SpectralinkHandset h = handsets.get(address);
			if (h == null) throw new MetaException("Ramal não encontrado");
			if (h.getStaffMember() == null) throw new MetaException("Ramal sem agente");
			if (h.getStaffMember().getPauseLimit() == null) return null;
			SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss");
			return sdf.format(new Date(h.getStaffMember().getPauseLimit()));
		}
	}

	public String setPause(String address, int minutes) {
		synchronized(tasks) {
			SpectralinkHandset h = handsets.get(address);
			if (h == null) return "Ramal não encontrado";
			if (h.getStaffMember() == null) return "Ramal sem agente";
			if (minutes == 0) {
				if (h.getStaffMember().getPauseLimit() == null) return "Agente não está em pausa";
				h.getStaffMember().setPauseLimit(null);
				h.updateDb();
				h.handsetLog(LogSrc.PAUSE_FINISH, null, null);
				return "Pausa desativada com sucesso";
			} else {				
				if (h.getStaffMember().getPauseLimit() != null) return "Agente já está em pausa";
				long pause = System.currentTimeMillis() + minutes * 60000;
				h.getStaffMember().setPauseLimit(pause);
				h.updateDb();
				h.handsetLog(LogSrc.PAUSE_START, null, null);
				SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss");
				return "Ramal estará em pausa até: " + sdf.format(new Date(h.getStaffMember().getPauseLimit()));
			}
		}
	}

	public HandsetTask getCurrentEvent(String address) {
		synchronized(tasks) {
			for (HandsetTask e : tasks.values()) {
				Member m = e.getMembers().get(address);
				if (m == null) continue;
				switch (m.getStatus()) {
				case CONFIRMED:
				case STARTED:
					return e;
				default:
				}
			}
			return null;
		}				
	}

	public String cancelAccept(HandsetTask e, String address) {
		synchronized(tasks) { 
			if (!tasks.values().contains(e) || e.checkDone()) {
				return "Evento já finalizado";
			}
			Member m = e.getMembers().get(address);
			if (m == null) return "Ramal não participa desta tarefa";	
			Step acceptStep = m.getStep(Spectralink.SL_ACCEPT);
			if (acceptStep == null) return "Evento não possui aceite";
			if (acceptStep.getResponse() != Spectralink.R_ACCEPT) return "Ramal não está em estado válido para cancelamento de aceite";
			
			if (e.getSetup().getCallMode() == CallModes.CYCLIC) {
				m.resetSteps();
			} else {
				m.resetSteps();
				for (Member om : e.getMembers().values()) {
					if (om == m) continue;
					if (om.getStatus() == MemberStatus.DISCARDED) {
						om.getStep(Spectralink.SL_ACCEPT).reset(Spectralink.R_NONE);
					}
				}
				// FIXME: these resets should be parameters
				if (e.getSetup().getResetRejectedSecs() == 0) {
					if (e.getUser() instanceof EventItem || e.getUser() instanceof HandsetEvent) {
						e.getSetup().setResetRejectedSecs(15);
					} else if (e.getUser() instanceof Transport){
						e.getSetup().setResetRejectedSecs(45);
					}
				}
			}

			return "Cancelamento de aceite realizado com sucesso";
		}
	}

	public StaffMember getCurrentLogin(String address) {
		Connection con = null;
		PreparedStatement ps = null;
		ResultSet r = null;

		try {
			con = Tools.getCon();			
			ps = con.prepareStatement("SELECT b.* "
					+ "FROM handsets a "
					+ "INNER JOIN staff_members b ON a.id_staff_member=b.id_staff_member "
					+ "INNER JOIN staff_member_groups c ON b.id_staff_member=b.id_staff_member "
					+ "INNER JOIN staff_groups d ON c.id_staff_group=d.id_staff_group "
					+ "WHERE a.address=?");
			ps.setString(1, address);
			LOG.debug(Tools.stripObject(ps));
			r = ps.executeQuery();
			if (!r.next()) return null;
			StaffMember member = new StaffMember();
			member.setIdStaff(r.getInt("id_staff_member"));
			member.setRegistration(r.getString("registration"));
			member.setStaff(r.getString("staff_member"));
			member.setLastTask((Long) r.getObject("last_task"));
			member.setLoginData(r.getString("login_data"));
			member.setTimeouts(r.getInt("timeouts"));
			member.setRejections(r.getInt("rejections"));
			member.setCalls(r.getInt("calls"));
			member.setLoginTime((Long) r.getObject("login_time"));
			member.setPauseLimit((Long) r.getObject("pause_limit"));
			return member;
		} catch (Exception e) {
			LOG.error(Tools.stripObject(ps), e);
			return null;
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}						
	}

	public boolean loginHandset(String address, StaffMember member, Integer... groupIds) {
		Connection con = null;
		PreparedStatement ps = null;
		ResultSet r = null;

		try {
			con = Tools.getCon();
			// check if it's already logged in
			List<Integer> groupIdList = new ArrayList<Integer>();
			int count = 0;
			if (groupIds != null && groupIds.length > 0) {
				groupIdList.addAll(Arrays.asList(groupIds));
				ps = con.prepareStatement("SELECT id_staff_group FROM staff_member_groups WHERE id_staff_member=?");
				ps.setInt(1, member.getIdStaff());
				LOG.debug(Tools.stripObject(ps));
				r = ps.executeQuery();
				while (r.next()) {
					int groupId = r.getInt("id_staff_group");
					if (groupIdList.contains(groupId)) count++;
				}
				r.close();
				ps.close();
			}
			if (count == groupIdList.size()) {
				LOG.info("Login: StaffMember[{}] already joined all groups {}", member.getStaff(), groupIdList);

				ps = con.prepareStatement("SELECT COUNT(*) AS total FROM staff_members WHERE id_staff_member=? AND login_data=?");
				ps.setInt(1, member.getIdStaff());
				ps.setString(2, member.getLoginData());
				LOG.debug(Tools.stripObject(ps));
				r = ps.executeQuery();
				if (r.next() && r.getInt("total") == 1) {
					LOG.info("Login: StaffMember[{}] has the same login data requested [{}]", member.getStaff(), member.getLoginData());
					ps.close();
					r.close();					

					ps = con.prepareStatement("SELECT COUNT(*) AS total FROM handsets WHERE id_staff_member=? AND address=?");
					ps.setInt(1, member.getIdStaff());
					ps.setString(2, address);
					LOG.debug(Tools.stripObject(ps));
					r = ps.executeQuery();
					if (r.next() && r.getInt("total") == 1) {
						LOG.info("Login: Handset[{}] already assigned to StaffMember[{}]", address, member.getStaff());
						return true;
					}
					r.close();
					ps.close();					
				}				
			}
			synchronized(tasks) {
				con.setAutoCommit(false);
				
				if (groupIds != null && groupIds.length > 0) {
					// remove this agent from all groups
					ps = con.prepareStatement("DELETE FROM staff_member_groups WHERE id_staff_member=?");
			    	ps.setInt(1, member.getIdStaff());
			    	LOG.debug(Tools.stripObject(ps));
			    	ps.executeUpdate();
			    	ps.close();

			    	// move this agent to the specified groups
			    	for (Integer groupId : groupIds) {
						if (groupId != null) {				    	
					    	ps = con.prepareStatement("INSERT INTO staff_member_groups (id_staff_member, id_staff_group) VALUES (?,?)");
							ps.setInt(1, member.getIdStaff());
							ps.setInt(2, groupId);
							LOG.debug(Tools.stripObject(ps));
					    	ps.executeUpdate();
					    	ps.close();
						}
			    	}
				}
		    	
				// logs out this agent from other handsets
				ps = con.prepareStatement("SELECT address FROM handsets WHERE id_staff_member=?");
				int i = 1;
				ps.setInt(i++, member.getIdStaff());
				LOG.debug(Tools.stripObject(ps));
				r = ps.executeQuery();
				String logoutAddress = null;
				if (r.next()) {
					logoutAddress = r.getString("address");
					logoutHandset(logoutAddress, con);
				}
				r.close();
				ps.close();

				// logs out any other agent in this handset
				ps = con.prepareStatement("SELECT id_staff_member FROM handsets "
						+ "WHERE id_staff_member IS NOT NULL AND address=?");
				i = 1;
				ps.setString(i++, address);
				LOG.debug(Tools.stripObject(ps));
				r = ps.executeQuery();
				if (r.next()) {					
					logoutHandset(address, con);
				}
				r.close();
				ps.close();
				
				// log in
				ps = con.prepareStatement("UPDATE handsets SET id_staff_member=? WHERE address=?");
				i = 1;
				ps.setInt(i++, member.getIdStaff());
				ps.setString(i++, address);
				LOG.debug(Tools.stripObject(ps));
				ps.executeUpdate();				
				ps.close();			
								
				// update login data and data label
				ps = con.prepareStatement("UPDATE staff_members SET "
						+ "login_data=?,data_label=? "
						+ "WHERE id_staff_member=?");
				i = 1;
				ps.setString(i++, member.getLoginData());
				ps.setString(i++, member.getDataLabel());
				ps.setInt(i++, member.getIdStaff());
				LOG.debug(Tools.stripObject(ps));
				ps.executeUpdate();
				
				// update metrics for the first login 
				ps = con.prepareStatement("UPDATE staff_members SET "
						+ "login_time=?,timeouts=0,rejections=0,calls=0,last_task=? "
						+ "WHERE id_staff_member=? AND "
						+ "(SELECT COUNT(*) FROM handset_log WHERE check_time BETWEEN ? AND ? AND id_staff_member=? AND id_handset_log_src=5) = 0");
				i = 1;
				ps.setLong(i++, System.currentTimeMillis());
				ps.setLong(i++, System.currentTimeMillis());
				ps.setInt(i++, member.getIdStaff());				
				ps.setLong(i++, DateUtils.getMidnightEpoch(new Date()));
				ps.setLong(i++, DateUtils.getNextMidnightEpoch());
				ps.setInt(i++, member.getIdStaff());
				LOG.debug(Tools.stripObject(ps));
				ps.executeUpdate();

				SpectralinkHandset h = handsets.get(address);
				if (h != null) {
					h.setLoginId(member.getIdStaff());
					h.handsetLog(LogSrc.LOGIN, null, con);
					HandsetSensorConfigCall call = h.new HandsetSensorConfigCall(true);
					if (call.success) executor.submit(call);
				}

				con.commit();
				
				if (logoutAddress != null) reloadHandsets(logoutAddress);
				reloadHandsets(address);
				
				if (SystemBootstrap.settings.isSurgicalCenter()) {
					SurgicalCenterDaemon scd = SurgicalCenterDaemon.getInstance();
					if (scd != null) scd.updateSurgeryRoomInfo(scd.getCurrentMapId());
				}
				
				return true;
			}
		} catch (Exception e) {			
			try { if (con != null) con.rollback(); } catch (Exception se) { }
			LOG.error(Tools.stripObject(ps), e);
			return false;
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}

	public boolean logoutHandset(String address) {
		return logoutHandset(address, null);
	}
	
	public boolean logoutHandset(String address, Connection transaction) {
		Connection con = transaction;
		PreparedStatement ps = null;
		ResultSet r = null;

		try {
			if (transaction == null) con = Tools.getCon();
			
			ps = con.prepareStatement("SELECT COUNT(*) AS total FROM handsets WHERE address=? AND id_staff_member IS NOT NULL");
			ps.setString(1, address);
			LOG.debug(Tools.stripObject(ps));
			r = ps.executeQuery();
			if (r.next() && r.getInt("total") == 0) {
				LOG.info("Logout: Handset {} already unassigned", address);
				return true;
			}
			ps.close();
			r.close();
		
			
			ps = con.prepareStatement("UPDATE staff_members a INNER JOIN handsets b ON a.id_staff_member=b.id_staff_member SET login_time=? WHERE address=?");			
			ps.setLong(1, System.currentTimeMillis());
			ps.setString(2, address);
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
			ps.close();

			ps = con.prepareStatement("UPDATE handsets SET id_staff_member=NULL WHERE address=?");			
			ps.setString(1, address);
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();			
								
			cancelAcceptedEvents(address);			
			SpectralinkHandset h = handsets.get(address);
			if (h != null) {
				HandsetSensorConfigCall call = h.new HandsetSensorConfigCall(false);
				if (call.success) executor.submit(call);				
				h.handsetLog(LogSrc.LOGOUT, null, transaction);
				h.setLoginId(null);
			}

			if (transaction == null) reloadHandsets(address);
			
			if (SystemBootstrap.settings.isSurgicalCenter()) {
				SurgicalCenterDaemon scd = SurgicalCenterDaemon.getInstance();
				if (scd != null) scd.updateSurgeryRoomInfo(scd.getCurrentMapId());
			}
			
			return true;
		} catch (Exception e) {
			LOG.error(Tools.stripObject(ps), e);
			return false;
		} finally {
			if (transaction == null) {
				DbUtils.closeQuietly(con, ps, r);
			} else {
				DbUtils.closeQuietly(null, ps, r);
			}
		}						
	}
	
	public StaffMember getStaffMember(String registration) {
		Connection con = null;
		PreparedStatement ps = null;
		ResultSet r = null;

		try {
			con = Tools.getCon();

			ps = con.prepareStatement("SELECT * FROM staff_members WHERE registration=?");
			ps.setString(1, registration);
			LOG.debug(Tools.stripObject(ps));
			r = ps.executeQuery();
			if (!r.next()) return null;
			StaffMember member = new StaffMember();
			member.setIdStaff(r.getInt("id_staff_member"));
			member.setRegistration(r.getString("registration"));
			member.setStaff(r.getString("staff_member"));
			member.setCard((Long) r.getObject("card"));
			member.setPager(r.getString("pager"));
			member.setLoginData(r.getString("login_data"));
			member.setLastTask((Long) r.getObject("last_task"));
			member.setTimeouts(r.getInt("timeouts"));
			member.setRejections(r.getInt("rejections"));
			member.setCalls(r.getInt("calls"));
			member.setLoginTime((Long) r.getObject("login_time"));
			member.setPauseLimit((Long) r.getObject("pause_limit"));
			member.setHandsetAlarmSetupId((Integer) r.getObject("id_handset_alarm_setup"));
			return member;
		} catch (Exception e) {
			LOG.error(Tools.stripObject(ps), e);
			return null;
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}						
	}

	public List<Handset> getGroupMembers(int groupId, String selectionScript) {
		List<Handset> list = new ArrayList<>();
		
		Connection con = null;
		PreparedStatement ps = null;
		ResultSet r = null;
		try {
			con = Tools.getCon();
			ps = con.prepareStatement("SELECT address FROM handsets a " + 
					"INNER JOIN staff_members b ON a.id_staff_member=b.id_staff_member " + 
					"INNER JOIN staff_member_groups c ON a.id_staff_member=c.id_staff_member " + 
					"WHERE a.id_handset_model<> ? AND c.id_staff_group=?");
			ps.setInt(1, HandsetModels.MOBILE.id);
			ps.setInt(2, groupId);
			r = ps.executeQuery();
			while (r.next()) {
				String address = r.getString("address");
				SpectralinkHandset spectralinkHandset = handsets.get(address);
				if (spectralinkHandset == null) continue;
				if (checkSelection(spectralinkHandset, selectionScript)) {
					list.add(spectralinkHandset);
				}
			}
		} catch (Exception e) {
			LOG.error("", e);
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
		return list;
	}
	
	private boolean checkSelection(SpectralinkHandset spectralinkHandset, String selectionScript) {
		if (selectionScript == null) return true;
		Context cx = Context.enter();
		try {
			cx.setLanguageVersion(Context.VERSION_1_2);
			ScriptableObject scope = new ImporterTopLevel(cx);
			scope.defineFunctionProperties( new String[] {"defineClass"}, Global.class, ScriptableObject.DONTENUM);
			ScriptableObject.putConstProperty(scope, "SC", SurgicalCenterDaemon.getInstance());
			ScriptableObject.putConstProperty(scope, "HANDSET", spectralinkHandset);
			ScriptableObject.putConstProperty(scope, "HTM", HandsetTaskManager.getInstance());	
			ScriptableObject.putConstProperty(scope, "SL", Spectralink.getInstance());
			ScriptableObject.putConstProperty(scope, "EVENTS", EventsDaemon.getInstance());
			ScriptableObject.putConstProperty(scope, "TRANSPORTS", TransportsDaemon.getInstance());
			ScriptableObject.putConstProperty(scope, "MD", HandsetEventsDaemon.getInstance());
			ScriptableObject.putConstProperty(scope, "LOG", LOG);
			LOG.trace("SCRIPT [{}:{}]: {}", ScriptHooks.SELECT_AGENT, spectralinkHandset.getAddress(), selectionScript);
			cx.evaluateString(scope, Config.get("script.global"), "GLOBALS", 1, null);
			Object result = cx.evaluateString(scope, selectionScript, ScriptHooks.SELECT_AGENT.name(), 1, null);
			LOG.trace("RESULT [{}:{}]: {}", ScriptHooks.SELECT_AGENT, spectralinkHandset.getAddress(), result);
			if (result instanceof Boolean) {
				return Boolean.TRUE.equals(result);
			}
		} catch (Exception e) {
			LOG.error(ScriptHooks.SELECT_AGENT.name(), e);
		} finally {
			Context.exit();
		}					
		return true;		
	}
	
	public void addMessage(HandsetMessageAction hma, Object user) {
		String text = hma.isSms() ? "" : hma.getScreen().getText();
		if (text == null) text = "";
		String format = hma.getFormat();
		if (format == null) format = "";
		if (user instanceof EventItem) {
			EventItem e = (EventItem) user;			
			format = Tools.getLocationEvent(e.getBed(), e.getEventType(), format);
			format = format.replace("$t", text);
			text = e.getBed().getMvIntegration().getPatientName();
			format = format.replace("$n", text == null ? "" : text);
			text = e.getBed().getMvIntegration().getMvId();
			format = format.replace("$i", text == null ? "" : text);
			Date d = e.getBed().getMvIntegration().getPatientBirthDate();
			if (d == null) {
				format = format.replace("$d", "");
			} else {
				SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
				format = format.replace("$d", sdf.format(d));
			}
		} else if (user instanceof Transport) {
			Transport e = (Transport) user;
			format = Tools.getTransportLocation(0, e.getBed0(), format);
			format = Tools.getTransportLocation(1, e.getBed1(), format);
			format = format.replace("$i", e.getTransportRequest().getPatientId() + "");
			format = format.replace("$r", e.getTransportReason());
			format = format.replace("$y", e.getTransportType());
			format = format.replace("$n", e.getTransportRequest().getPatientName());
			format = format.replace("$p", e.getTransportRequest().getPriority() + "");
			if (e.getTransportRequest().getPatientBirthDate() == null || e.getTransportRequest().getPatientBirthDate().isEmpty()) {
				format = format.replace("$d", "00/00/0000");
			} else {
				format = format.replace("$d", e.getTransportRequest().getPatientBirthDate());
			}
			String remark = e.getTransportRequest().getRemark();
			if (remark == null) remark = "";
			if (e.getTransportRequest().getPrecaution() == null) remark = e.getTransportRequest().getPrecaution() + " " + remark;
			if (!remark.isEmpty()) remark = "(" + remark.trim() + ")";
			format = format.replace("$o", remark);
			format = format.replace("$t", text);
		} else if (user instanceof HandsetEvent) {
			// TODO
		}
		
		if (!hma.isSms()) {
			hma.getScreen().setText(format);
		}
		List<Handset> spectralinkHandsets = getGroupMembers(hma.getGroupId(), hma.getScript());
		if (spectralinkHandsets.isEmpty()) {
			LOG.error("NO AGENTS SELECTED FOR SIMPLE MESSAGE");
			return;
		}
		for (Handset h : spectralinkHandsets) {
			if (hma.isSms()) {
				messageControl.addMessage(h.getAddress(), format, hma.getAlertType().id, null, hma.getMessageValidity());
			} else {
				messageControl.addMessage(h.getAddress(), hma.getScreen(), null, hma.getMessageValidity());
			}
		}
	}
	
	private void changeTransportPriority(Transport t) {
		Connection con = null;
		PreparedStatement ps = null;
		try {
			con = Tools.getCon();
			ps = con.prepareStatement("UPDATE transports SET priority=? WHERE id_transport=?");
			ps.setInt(1, TransportSetup.MAX_PRIORITY+1);
			ps.setInt(2, t.getIdEvent());
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
			t.getTransportRequest().setPriority(TransportSetup.MAX_PRIORITY+1);
			if (t.getHandsetTask() != null) {
				changeTaskPriority(t.getHandsetTask().getId(), TransportSetup.MAX_PRIORITY + 1);
			}
		} catch(Exception e) {
			LOG.error("changeTransportPriority", e);
		} finally {
			DbUtils.closeQuietly(con, ps, null);
		}
	}
}