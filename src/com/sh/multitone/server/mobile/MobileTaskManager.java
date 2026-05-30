package com.sh.multitone.server.mobile;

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
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.mozilla.javascript.Context;
import org.mozilla.javascript.ImporterTopLevel;
import org.mozilla.javascript.ScriptableObject;
import org.mozilla.javascript.tools.shell.Global;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.store.ListStore;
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
import com.sh.multitone.server.handset.HandsetTaskUserObject.HandsetTaskEventListener;
import com.sh.multitone.server.handset.HandsetTaskUserObject.HandsetTaskNotification;
import com.sh.multitone.server.handset.Member;
import com.sh.multitone.server.handset.Step;
import com.sh.multitone.server.handset.SupervisorInfo;
import com.sh.multitone.server.mobile.model.KeepAliveResponse;
import com.sh.multitone.server.mobile.model.Task;
import com.sh.multitone.server.mobile.model.TaskRequest;
import com.sh.multitone.server.spectralink.Spectralink;
import com.sh.multitone.server.surgery.SurgicalCenterDaemon;
import com.sh.multitone.server.util.AlarmEmail;
import com.sh.multitone.server.util.Config;
import com.sh.multitone.server.util.DateUtils;
import com.sh.multitone.server.util.DbUtils;
import com.sh.multitone.server.util.ElapsedChecker;
import com.sh.multitone.server.util.Tools;
import com.sh.multitone.shared.Alarm.AlarmTypes;
import com.sh.multitone.shared.Bed;
import com.sh.multitone.shared.HandsetRecord;
import com.sh.multitone.shared.HandsetRecord.HandsetModels;
import com.sh.multitone.shared.MetaException;
import com.sh.multitone.shared.MsfStateReason.MsfStateReasonTypes;
import com.sh.multitone.shared.StaffGroup.StaffGroupTypes;
import com.sh.multitone.shared.StaffMember;
import com.sh.multitone.shared.TransportSetup;
import com.sh.multitone.shared.task.HandsetMessageAction;
import com.sh.multitone.shared.task.HandsetScreen;
import com.sh.multitone.shared.task.HandsetTaskAction;
import com.sh.multitone.shared.task.HandsetTaskAction.CallModes;
import com.sh.multitone.shared.task.HandsetTaskAction.MemberStatus;
import com.sh.multitone.shared.task.HandsetTaskAction.ScriptHooks;
import com.sh.multitone.shared.task.HandsetTaskSupervisor;
import com.sh.multitone.shared.task.HandsetTaskSupervisor.Checks;
import com.sh.multitone.shared.task.Task.TaskSteps;

public class MobileTaskManager extends HandsetTaskManager implements Runnable {
	private static final Logger LOG = LoggerFactory.getLogger(MobileTaskManager.class.getName());
	
	private static final int AGENT_CHECK_INTERVAL = 1000;
	private static final int QUEUE_CHECK_INTERVAL = 500;
	private static final int MEMBER_REQUEST_TIMEOUT = 30000;
	private static final int HANDSETS_CHECK_INTERVAL = 1000;
	private static final int PROCESS_NOTIFICATIONS_INTERVAL = 1000;
	
	private static Thread thread;
	private static MobileTaskManager instance;	

	private ExecutorService executor = Executors.newSingleThreadExecutor();
	private boolean running = true;
	private int EVENT_ID_BASE = Math.abs(new Random().nextInt());
	private ElapsedChecker agentsCheckWatch = new ElapsedChecker(AGENT_CHECK_INTERVAL);
	private ElapsedChecker queuesCheckWatch = new ElapsedChecker(QUEUE_CHECK_INTERVAL);
	private ElapsedChecker handsetsCheckWatch = new ElapsedChecker(HANDSETS_CHECK_INTERVAL);
	private ElapsedChecker notificationsCheckWatch = new ElapsedChecker(PROCESS_NOTIFICATIONS_INTERVAL);
	private MessageControl mc = new MessageControl();
	
	Map<Integer, HandsetTask> tasks = new LinkedHashMap<Integer, HandsetTask>();
	Map<String, MobileHandset> handsets = new HashMap<String, MobileHandset>();
	
	public static MobileTaskManager getInstance() { return instance; }
	
	public static MobileTaskManager createInstance() {
		if (instance != null) return instance;
		
		instance = new MobileTaskManager();

		thread = new Thread(instance);
		thread.setDaemon(true);
		thread.setName("MTM");
		thread.start();
	
		return instance;
	}

	public static void shutdown() {
		if (instance == null) return;
		instance.terminate();
		try {
			thread.join();
			instance.executor.shutdownNow();
			instance.mc.clear();
			LOG.info("MobileTaskManager thread stopped");
		} catch (InterruptedException e) {
			LOG.error("Shutdown", e);
		}
		instance = null;
	}

	public void terminate() {running = false;}
	
	private MobileTaskManager() {
		reloadHandsets();
	}
	
	public void reloadHandsets() { reloadHandsets(null); }
	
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
					q = String.format("SELECT * FROM view_handsets WHERE id_handset_model=%d", HandsetModels.MOBILE.id);
				} else {
					q = String.format("SELECT * FROM view_handsets WHERE id_handset_model=%d AND address='%s'", HandsetModels.MOBILE.id, address);
				}
				LOG.debug(q);
				s = con.createStatement();
				r = s.executeQuery(q);

				while (r.next()) {
					MobileHandset handset = new MobileHandset();
					handset.setHandsetId(r.getInt("id_handset"));
					handset.setHandset(r.getString("handset"));
					handset.setHandsetModelId(r.getInt("id_handset_model"));
					handset.setAddress(r.getString("address"));
					handset.setGroups(r.getString("staff_group_list"), r.getString("staff_group_ids"), r.getString("staff_group_types"));
					handset.setLoginId((Integer) r.getObject("id_staff_member"));
					handset.setConnected(MobileHandsetSocket.isReady(handset.getAddress()));
					handsets.put(handset.getAddress(), handset);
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
	
	public boolean loginHandset(String address, StaffMember member, Integer... groupIds) {
		Connection con = null;
		PreparedStatement ps = null;
		ResultSet r = null;

		try {
			con = Tools.getCon();
			synchronized(tasks) {
				con.setAutoCommit(false);
						    	
				// logs out this agent from other handsets
				ps = con.prepareStatement("SELECT address FROM handsets WHERE id_staff_member=? AND address<>?");
				int i = 1;
				ps.setInt(i++, member.getIdStaff());
				ps.setString(i++, address);
				LOG.debug(Tools.stripObject(ps));
				r = ps.executeQuery();
				String logoutAddress = null;
				if (r.next()) {
					logoutAddress = r.getString("address");
					logoutHandset(logoutAddress, con);
					if (logoutAddress != address) {
						MobileHandsetSocket.serverLogout(logoutAddress, "Agente logado em outro ramal");
					}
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

				MobileHandset h = handsets.get(address);
				if (h != null) {
					h.setLoginId(member.getIdStaff());
					h.handsetLog(LogSrc.LOGIN, null, con);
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
			MobileHandset h = handsets.get(address);
			if (h != null) {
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

	public Map<String, MobileHandset> getHandsetMap() { return handsets; }
	
	public List<Task> getTaskCurrentStep(String extension) {
		List<Task> taskList = new ArrayList<>();
		
		for (HandsetTask task : tasks.values()) {
			Member member = task.getMembers().get(extension);
			if (member == null) continue;
			Task t = new Task();			
			t.setId(task.getId());
			t.setName(task.getSetup().getName());
			t.setPriority(task.getPriority());
			if (task.getUser() instanceof EventItem) {
				EventItem e = (EventItem) task.getUser();
				t.setEvent(e);
			} else if (task.getUser() instanceof Transport) {
				Transport transport = (Transport) task.getUser();
				t.setTransport(transport);
			}
			
			Step current = member.getCurrent();			
			if (current == null || current.getScreen() == null) continue;
			HandsetScreen screen = current.getScreen();			
			
			switch (member.getStatus()) {			
			case UNKNOWN:
				if (task.confirmed() >= task.getSetup().getMinMembers()) continue;
				if (screen.hasResponse(Spectralink.SL_ACCEPT)) {
					t.setStep(TaskSteps.ACCEPT);					
					t.setStepTime(task.getT0());
					t.setIcon("icon" + screen.getIcon() + ".png");
					t.setSound("sound" + screen.getAlertTone() + ".mp3");
					t.setRejections(getStepReason(task, MsfStateReasonTypes.REJECTION));
					t.setResponseModes(task.getSetup().getResponseModes());
					taskList.add(t);
				} else if (screen.hasResponse(Spectralink.SL_START)) {
					t.setStep(TaskSteps.START);
					t.setStepTime(task.getT0());
					t.setIcon("icon" + screen.getIcon() + ".png");
					t.setSound("sound" + screen.getAlertTone() + ".mp3");
					t.setObstacles(getStepReason(task, MsfStateReasonTypes.OBSTACLE));
					t.setResponseModes(task.getSetup().getResponseModes());
					taskList.add(t);
				} if (screen.hasResponse(Spectralink.SL_FINISH)) {
					t.setStep(TaskSteps.FINISH);
					t.setStepTime(task.getT0());
					t.setIcon("icon" + screen.getIcon() + ".png");
					t.setSound("sound" + screen.getAlertTone() + ".mp3");
					t.setResponseModes(task.getSetup().getResponseModes());
					taskList.add(t);
				}
				break;
			case CONFIRMED:
				if (screen.hasResponse(Spectralink.SL_START)) {
					t.setStep(TaskSteps.START);
					t.setStepTime(member.getStep(Spectralink.SL_ACCEPT).getT1());
					t.setIcon("icon" + screen.getIcon() + ".png");
					t.setSound("sound" + screen.getAlertTone() + ".mp3");
					t.setNotificationTime(t.getStepTime() + task.getSetup().getStartDelaySecs() * 1000);
					t.setObstacles(getStepReason(task, MsfStateReasonTypes.OBSTACLE));
					t.setAllowCancelAccept(task.getSetup().isCancelAccept());
					t.setResponseModes(task.getSetup().getResponseModes());
					taskList.add(t);
				} else if (screen.hasResponse(Spectralink.SL_FINISH)) {
					t.setStep(TaskSteps.FINISH);
					t.setStepTime(member.getStep(Spectralink.SL_START).getT1());
					t.setIcon("icon" + screen.getIcon() + ".png");
					t.setSound("sound" + screen.getAlertTone() + ".mp3");
					t.setNotificationTime(t.getStepTime() + task.getSetup().getStartDelaySecs() * 1000);
					t.setResponseModes(task.getSetup().getResponseModes());
					taskList.add(t);					
				}
				break;
			case STARTED:
				if (screen.hasResponse(Spectralink.SL_FINISH)) {
					t.setStep(TaskSteps.FINISH);
					if (task.getSetup().getInteractionScreen(Spectralink.SL_START) != null) {						
						t.setStepTime(member.getStep(Spectralink.SL_START).getT1());	
					} else if (task.getSetup().getInteractionScreen(Spectralink.SL_ACCEPT) != null) {
						t.setStepTime(member.getStep(Spectralink.SL_ACCEPT).getT1());
					}					
					t.setIcon("icon" + screen.getIcon() + ".png");
					t.setSound("sound" + screen.getAlertTone() + ".mp3");
					t.setNotificationTime(t.getStepTime() + task.getSetup().getStartDelaySecs() * 1000);
					t.setResponseModes(task.getSetup().getResponseModes());
					taskList.add(t);					
				}
				break;
			case DISCARDED:
			case FINISHED:
			case REJECTED:
			default:
				break;
			}
		}
		return taskList;
	}
		
	private Map<Integer, String> getStepReason(HandsetTask task, MsfStateReasonTypes type) {
		Map<Integer, String> ret = new HashMap<>();
		if (task.getSetup().getRejections() == null || task.getSetup().getRejections().isEmpty()) return ret;
		Connection con = null;
		PreparedStatement ps = null;
		ResultSet r = null;
		try {
			con = Tools.getCon();
			String inClause = type == MsfStateReasonTypes.REJECTION ? task.getSetup().getRejections().toString() : task.getSetup().getObstacles().toString();
			ps = con.prepareStatement(String.format("SELECT * FROM msf_state_reasons WHERE id_msf_state_reason_type=? AND id_msf_state_reason IN (%s)",
					inClause.replaceAll("\\[|\\]", "")));
			ps.setInt(1, type.ordinal());
			LOG.debug(Tools.stripObject(ps));
			r = ps.executeQuery();
			while (r.next()) {
				ret.put(r.getInt("id_msf_state_reason"), r.getString("msf_state_reason"));
			}
			return ret;
		} catch (Exception e) {
			LOG.error("getRejections", e);
			return null;
		} finally {
			DbUtils.closeQuietly(con, ps, r);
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

	public int getNextTaskId() {
		int id = 0;
		while (id == 0) id = EVENT_ID_BASE++ & 0xffff;
		return id;
	}

	public HandsetTask addEvent(Object userObject, HandsetTaskAction setup, HandsetTaskEventListener listener) {
		synchronized(tasks) {
			HandsetTask e = new MobileHandsetTask(userObject, setup, listener);
			if (userObject instanceof Transport) {
				Transport t = (Transport) userObject;
				if (!t.getTransportRequest().getAgentList().isEmpty()) reloadHandsets();
			}
			tasks.put(e.getId(), e);
			return e;
		}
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
		return list;
	}
	
	private void processAgentQueue(int staffGroupId) {
		long now = System.currentTimeMillis();
		List<HandsetTask> sortedTasks = getSortedTasks(staffGroupId);
		
		for (HandsetTask e : sortedTasks) {			
			for (Member m : e.getMembers().values()) {
				Step s0 = m.getStep(Spectralink.SL_ACCEPT);
				if (s0 != null && s0.getResponse() == Spectralink.R_NONE) {
					try {
						if (now - m.getHandset().getLastAttempt() > MEMBER_REQUEST_TIMEOUT) {
							s0.reset(Spectralink.R_DELETE);
							m.incTimeout();							
							MobileHandsetSocket.updateTasks(m.getHandset().getAddress());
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
	
	private boolean checkSelection(Handset handset, String selectionScript) {
		if (selectionScript == null) return true;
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
			LOG.trace("SCRIPT [{}:{}]: {}", ScriptHooks.SELECT_AGENT, handset.getAddress(), selectionScript);
			cx.evaluateString(scope, Config.get("script.global"), "GLOBALS", 1, null);
			Object result = cx.evaluateString(scope, selectionScript, ScriptHooks.SELECT_AGENT.name(), 1, null);
			LOG.trace("RESULT [{}:{}]: {}", ScriptHooks.SELECT_AGENT, handset.getAddress(), result);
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
					"WHERE a.id_handset_model=? AND c.id_staff_group=?");			
			ps.setInt(1, HandsetModels.MOBILE.id);
			ps.setInt(2, groupId);
			r = ps.executeQuery();
			while (r.next()) {
				String address = r.getString("address");
				Handset handset = handsets.get(address);
				if (handset == null) continue;
				if (checkSelection(handset, selectionScript)) {
					list.add(handset);
				}
			}
		} catch (Exception e) {
			LOG.error("", e);
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
		return list;
	}
	
	private void processStep(HandsetTask e, Member m) {
		Step s = m.getCurrent();
		if ( s == null) return;
		
		long now = System.currentTimeMillis();

		if (s.getT0() == 0 && MobileHandsetSocket.isReady(m.getHandset().getAddress())) {
			boolean sendStep = true;
			if (e.getUser() instanceof Transport && 
					e.getSetup().getCallMode() == CallModes.ALL &&
					m.getStep() == 0 &&
					!canSendGroup(StaffGroupTypes.TRANSPORT, e.getSetup().getGroupId(), m.getHandset().getAddress(), e)) {
				sendStep = false;
			}
			if (sendStep) {
				if (MobileHandsetSocket.updateTasks(m.getHandset().getAddress())) {
					s.setT0(System.currentTimeMillis());
					LOG.info("[{}:{}:{}] STEP queued: {}", e.getId(), m.getHandset().getAddress(), m.getStep(), s.getRequest());									
				}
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
	
	public Map<String,MobileHandset> filterHandsets(StaffGroupTypes groupType, Integer staffGroupId) {
		Map<String,MobileHandset> map = new HashMap<>();
		for (MobileHandset h : handsets.values()) {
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
	
	public boolean canSendGroup(StaffGroupTypes groupType, Integer staffGroupId, String address, HandsetTask task) {
		MobileHandset h = filterHandsets(groupType, staffGroupId).get(address);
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

		return true;
	}

	private void processDelete(HandsetTask e) {
		try {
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
					if (screen.isEnabled()) {
						mc.addMessage(m.getHandset().getAddress(), e, screen.getText());
					} 
				}
			}
			if (e.getSetup().getSupervisor().getSupervisorGroupId() != 0) {
				for (HandsetRecord h : getGroupMembers(e.getSetup().getSupervisor().getSupervisorGroupId(), null)) {
					mc.addMessage(h.getAddress(), e, screen.getText());
				}
			}
			LOG.info("[{}] EVENT DELETED", e.getId());
		} catch (Exception ex) {
			LOG.error("[{}] DELETE EVENT", e.getId(), ex.getMessage());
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
					mc.addMessage(handset.getAddress(), e, screen.getText());
					LOG.info("[{}] SUPERVISOR MSG QUEUED: [{}:{}:{}]", e.getId(), type, superGroupName, handset.getAddress());
				}
			}
		} catch (Exception ex) {
			LOG.error("notifiySupervisor", ex);
		} finally {
			info.setNotified(true);
		}
	}
	
	private void processHandsetCheck() {
		if (!handsetsCheckWatch.isTimeout()) return;
		
		try {
			long now = System.currentTimeMillis();
			for (MobileHandset h : handsets.values()) {
				StaffMember member = h.getStaffMember();
				if (member != null && member.getPauseLimit() != null && now >= member.getPauseLimit()) {
					member.setPauseLimit(null);
					h.updateStaffMember();
					h.handsetLog(LogSrc.PAUSE_FINISH, null, null);
					mc.addMessage(h.getAddress(), "Pausa", "Tempo de pausa excedido", 10 * 60);					
					MobileHandsetSocket.updatePause(h.getAddress());
				}
			}
		} catch (Exception e) {
			LOG.error("processHandsetCheck", e.getMessage());
		} finally {
			handsetsCheckWatch.restart();
		}
	}
	
	@Override
	public void run() {
		LOG.info("MobileTaskManager thread entered");
		try {
			while (running) {			
				synchronized(tasks) {

					// process notifications
					if (notificationsCheckWatch.isTimeout()) {
						mc.processMessages();
						notificationsCheckWatch.restart();
					}
					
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
							for (Member m : e.getMembers().values()) {
								MobileHandsetSocket.updateTasks(m.getHandset().getAddress());								
							}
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
				
				Thread.sleep(100);
			}		
		} catch (Exception e) {
			LOG.error("MobileTaskManager", e);
		} finally {
			LOG.warn("MobileTaskManager thread exited");
		}
	}
	
	public void handsetResponse(String address, TaskRequest taskRequest) throws MetaException {
		synchronized(tasks) {
			int response = taskRequest.getResponse();
			int taskId = taskRequest.getTaskId();
			Integer reason;
			
			long now = System.currentTimeMillis();
			int actionMask = 1 << (0x0f & response); 
			HandsetTask e = tasks.get(taskId);
			if (e == null) {
				LOG.warn("Invalid event: {}", taskId);
				throw new MetaException("Tarefa inexistente");
			}
			Member m = e.getMembers().get(address);
			if (m == null) {
				LOG.warn("[{}] Invalid member: {}", e.getId(), address);
				throw new MetaException("Agente não participa da tarefa");
			}
			Step s = m.getCurrent();
			if (s.getT1() != 0) {
				LOG.warn("[{}:{}:{}] Not overriding T1", e.getId(), m.getHandset().getAddress(), m.getStep());
				throw new MetaException("Resposta já registrada nesta etapa");
			} else if (!s.getScreen().hasResponse(actionMask)) {
				LOG.warn("[{}:{}:{}] Not expecting response: {}", e.getId(), m.getHandset().getAddress(), m.getStep(), response);
				throw new MetaException("Resposta inesperada neste estado");									
			} else if (response == Spectralink.R_ACCEPT && e.confirmed() == e.getSetup().getMinMembers()) {
				LOG.warn("[{}:{}:{}] Not expecting response: {}", e.getId(), m.getHandset().getAddress(), m.getStep(), response);
				throw new MetaException("Resposta inesperada neste estado");									
			}
			
			switch (response) {
			case Spectralink.R_REJECT:
				reason = taskRequest.getRejection() == 0 ? null : taskRequest.getRejection();
				break;
			case Spectralink.R_START:
				reason = taskRequest.getObstacle() == 0 ? null : taskRequest.getObstacle();
				break;
			default:
				reason = null;
			}

			s.setResponse(response, reason);
			s.setT1(now);
			processResponseScript(e, m);
			
			HandsetScreen next = s.getScreen().getScreen(actionMask);
			if (next.getResponses() == 0) {
				if (next.isEnabled()) {
					mc.addMessage(m.getHandset().getAddress(), e, next.getText());
				}				
				switch (response) {
				case Spectralink.R_ACCEPT:
				case Spectralink.R_START:
					e.getListener().response(new HandsetTaskNotification(e, m.getHandset().getAddress(), 0, Spectralink.R_FINISH));					
					if (e.getFinishTimer() == 0) {
						LOG.info("[{}:{}:{}] MEMBER triggered finish timer", e.getId(), m.getHandset().getAddress(), m.getStep());
						e.setFinishTimer(System.currentTimeMillis());
					}
					LOG.info("[{}:{}:{}] TASK COMPLETED", e.getId(), m.getHandset().getAddress(), m.getStep());
					m.updateLastTask();
				default:
					break;
				}				
			} else { 
				m.setStep(next);
				m.getCurrent().setStart(now);
			}
			
			e.getListener().response(new HandsetTaskNotification(e, m.getHandset().getAddress(), 0, response));
			
			switch (response) {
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
							mc.addMessage(member.getHandset().getAddress(), e, e.getSetup().getDiscardedScreen().getText());
						} 
						MobileHandsetSocket.updateTasks(member.getHandset().getAddress());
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
			case Spectralink.R_START:
				if (reason != null) {
					taskRequest.finish();
					handsetResponse(address, taskRequest); 
				}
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
		}
	}

	public void handsetConnected(String address, boolean connected) {
		MobileHandset handset = handsets.get(address);
		if (handset == null) return;
		handset.setConnected(connected);
		synchronized(tasks) {
			for (HandsetTask t : tasks.values()) {
				Member m = t.getMembers().get(address);
				if (m == null) continue;
				Step s = m.getCurrent();
				if (s == null) continue;
				if (s.getT1() == 0) s.setT0(0);
			}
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
			if (e.getTransportRequest().getPrecaution() != null) remark = e.getTransportRequest().getPrecaution() + " " + remark;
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
			mc.addMessage(h.getAddress(), hma.getName(), format, hma.getMessageValidity());
		}		
	}

	@Override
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

	@Override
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

	@Override
	public List<BaseModel> toModelList(int bedId, Integer surgeryId) {
		synchronized(tasks) {
			List<BaseModel> list = new ArrayList<BaseModel>();
			for (HandsetTask e : tasks.values()) list.add(e.toModel());
			return list;
		}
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
	
	@Override
	public List<ModelData> getAgents(StaffGroupTypes groupType, Integer staffGroupId, boolean filterPending) {
		synchronized(tasks) {
			List<ModelData> agents = new ArrayList<ModelData>();
			ListStore<ModelData> store = new ListStore<ModelData>();
			for (MobileHandset h : filterHandsets(groupType, staffGroupId).values()) {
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

	@Override
	public void modifyTransport(int id, Transport transport, HandsetTaskAction hta) throws MetaException {
		synchronized(tasks) {
			HandsetTask e = tasks.get(id);
			if (e == null) throw new MetaException("Solicitação de transporte não encontrada");
			if (!(e.getUser() instanceof Transport)) throw new MetaException("Operação não suportada");
			if (!transport.getTransportRequest().getAgentList().isEmpty()) reloadHandsets();
			e.reconfigure(transport, hta);
		}		
	}

	@Override
	public boolean isKnown(String address) {
		return handsets.get(address) != null;
	}		
	
	@Override
	public String cancelAccept(HandsetTask e, String address) throws MetaException {
		synchronized(tasks) { 
			if (!tasks.values().contains(e) || e.checkDone()) {
				throw new MetaException("Evento já finalizado");
			}
			Member m = e.getMembers().get(address);
			if (m == null) throw new MetaException("Ramal não participa desta tarefa");	
			Step acceptStep = m.getStep(Spectralink.SL_ACCEPT);
			if (acceptStep == null) throw new MetaException("Evento não possui aceite");
			if (acceptStep.getResponse() != Spectralink.R_ACCEPT) throw new MetaException("Ramal não está em estado válido para cancelamento de aceite");
			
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

	@Override
	public String setPause(String address, int minutes) throws MetaException {
		synchronized(tasks) {
			MobileHandset h = handsets.get(address);
			if (h == null) throw new MetaException("Ramal não encontrado");
			if (h.getStaffMember() == null) throw new MetaException("Ramal sem agente");
			if (minutes == 0) {
				if (h.getStaffMember().getPauseLimit() == null) throw new MetaException("Agente não está em pausa");
				h.getStaffMember().setPauseLimit(null);
				h.updateStaffMember();
				h.handsetLog(LogSrc.PAUSE_FINISH, null, null);
				return "Pausa desativada com sucesso";
			} else {				
				if (h.getStaffMember().getPauseLimit() != null) throw new MetaException("Agente já está em pausa");
				long pause = System.currentTimeMillis() + minutes * 60000;
				h.getStaffMember().setPauseLimit(pause);
				h.updateStaffMember();
				h.handsetLog(LogSrc.PAUSE_START, null, null);
				SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss");
				return "Ramal estará em pausa até: " + sdf.format(new Date(h.getStaffMember().getPauseLimit()));
			}
		}
	}
	
	public MessageControl getMessageControl() { return mc; }

	public void handsetStats(String extension, KeepAliveResponse keepAliveResponse) {
		MobileHandset handset = handsets.get(extension);
		if (handset == null) return;
		handset.updateStats(keepAliveResponse.isCharging(), keepAliveResponse.getBattery(), keepAliveResponse.getSignal());		
	}	
}
