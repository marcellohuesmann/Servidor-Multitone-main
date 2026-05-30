package com.sh.multitone.server.surgery;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.data.ModelData;
import com.sh.multitone.server.centrak.CentrakDaemon;
import com.sh.multitone.server.daemons.EventsDaemon;
import com.sh.multitone.server.daemons.InterfacesDaemon;
import com.sh.multitone.server.daemons.TransportsDaemon;
import com.sh.multitone.server.handset.HandsetTaskManager;
import com.sh.multitone.server.surgery.SurgeryAgentSocket.Agent;
import com.sh.multitone.server.util.Config;
import com.sh.multitone.server.util.DateUtils;
import com.sh.multitone.server.util.DbUtils;
import com.sh.multitone.server.util.ElapsedChecker;
import com.sh.multitone.server.util.Tools;
import com.sh.multitone.shared.Bed;
import com.sh.multitone.shared.CentrakMonitor;
import com.sh.multitone.shared.EventData;
import com.sh.multitone.shared.EventType.EventSources;
import com.sh.multitone.shared.KeyValueModel;
import com.sh.multitone.shared.MetaException;
import com.sh.multitone.shared.Surgery;
import com.sh.multitone.shared.Surgery.SurgeryStates;
import com.sh.multitone.shared.SurgeryConfig;
import com.sh.multitone.shared.SurgeryMap;
import com.sh.multitone.shared.SurgeryMap.SurgeryMapStates;
import com.sh.multitone.shared.SurgeryMap.SurgeryRoomStates;
import com.sh.multitone.shared.SurgeryMilestone.SurgeryMilestoneStates;
import com.sh.multitone.shared.SurgeryNotification;
import com.sh.multitone.shared.SurgeryNotification.NotificationTypes;
import com.sh.multitone.shared.SurgeryRoomInfo;
import com.sh.multitone.shared.SurgeryStep;
import com.sh.multitone.shared.SurgeryStep.SurgerySteps;
import com.sh.multitone.shared.User;

public class SurgicalCenterDaemon {
	private static final Logger LOG = LoggerFactory.getLogger(SurgicalCenterDaemon.class.getName());

	private class EventTimer implements Runnable {
		private boolean running = true;
		@Override
		public void run() {
			try {
				setupSurgeryCenter();
				while(running) {
					try {
						processSurgicalCenter();
					} catch (Exception e) {
						LOG.error("SurgicalCenter", e);
					}
					Thread.sleep(100);
				}
				cleanUpSurgeryCenter();
			} catch (Exception e) {				
				LOG.error("EventTimer", e);
			}
		}
		public void terminate() {running = false;}
	}

	private EventTimer timer;
	private Thread thread;

	private static SurgicalCenterDaemon instance;
	public static SurgicalCenterDaemon getInstance() { return instance; }
	public static boolean createInstance() {
		if (instance != null) return false;
		instance = new SurgicalCenterDaemon();
		return true;
	}

	public static void shutdown() {
		if (instance == null) return;
		try {
			instance.timer.terminate();
			instance.executor.shutdownNow();
			instance.thread.join();
			LOG.info("SurgicalCenter thread stopped");
		} catch (InterruptedException e) {
			LOG.error("Shutdown", e);
		}
	}

	public static class AgentRequest {
		public enum RequestTypes { CONNECT, DISCONNECT }
		final Agent agent;
		final RequestTypes requestType;
		AgentRequest(Agent agent, RequestTypes requestType) { this.agent = agent; this.requestType = requestType; }
	}
	
	private class EventBuffer extends EventData {
		private static final long serialVersionUID = 1L;
		private int bedId;
		private SurgerySteps step;
		public EventBuffer(EventData eventData) {
			data = eventData.getData();
			type = eventData.getType();
			date = eventData.getDate();			
		}
		public int getBedId() { return bedId; }
		public void setBedId(int bedId) { this.bedId = bedId; }
		public SurgerySteps getStep() { return step; }
		public void setStep(SurgerySteps step) { this.step = step; }
		@Override
		public String toString() {
			return bedId + ":" + type.name() + ":" + data + ":" + step.name() + ":" + date;
		}
	}
	
	private SurgeryMap current;
	private List<SurgeryRoom> rooms = new ArrayList<SurgeryRoom>();
	
	private static final long ONEMIN = 60000;
	private static final long SURGERIES_CHECK_GRANULARITY = 1000;
	private static final long MAP_CHECK_GRANULARITY = 1 * ONEMIN;
	private static final long MAP_SYNCH_GRANULARITY = 1 * ONEMIN;
	private static final long AGENT_SESSION_GRANULARITY = 5 * ONEMIN;
	
	private ElapsedChecker agentSessionWatch = new ElapsedChecker(AGENT_SESSION_GRANULARITY);
	private ElapsedChecker mapSynchWatch = new ElapsedChecker(MAP_SYNCH_GRANULARITY);
	private ElapsedChecker mapCheckWatch = new ElapsedChecker(MAP_CHECK_GRANULARITY);
	private ElapsedChecker roomsCheckWatch = new ElapsedChecker(SURGERIES_CHECK_GRANULARITY);
	private ExecutorService executor = Executors.newCachedThreadPool();
	private List<EventBuffer> eventBuffer = new ArrayList<EventBuffer>();
	private SurgeryConfig config = new SurgeryConfig();
	private List<SurgeryNotification> notifications = new ArrayList<SurgeryNotification>();
	private List<AgentRequest> agentRequests = new CopyOnWriteArrayList<AgentRequest>();
	private User maintenanceUser;
	
	private SurgicalCenterDaemon() {
		timer = new EventTimer();
		thread = new Thread(timer);
		thread.setDaemon(true);
		thread.setName("SurgicalCenter");
		thread.start();
	}
	
	public void updateSettings() {
		synchronized(rooms) {
			try { config = getSurgeryConfig(); } catch (Exception e) { }
		}
	}

	public SurgeryConfig getConfig() { return config; }

	private void loadRooms() {
		for (Bed b : InterfacesDaemon.getInstance().getBeds()) {
			if (b.getSurgicalCenterId() != 0) {
				SurgeryRoom room = new SurgeryRoom();
				room.setId(b.getIdBed());
				room.setName(b.getRoom());
				rooms.add(room);
			}
		}
		rooms.sort(new Comparator<SurgeryRoom>() {
			@Override
			public int compare(SurgeryRoom o1, SurgeryRoom o2) {
				return o1.getName().compareTo(o2.getName());
			}
		});
		for (SurgeryRoom room : rooms) {
			LOG.info("[{}] ROOM SETUP", room);
		}		
	}
	private void setupSurgeryCenter() {
		synchronized(rooms) {
			updateSettings();
			loadRooms();
		}
	}
	
	private void processSurgicalCenter() {
		synchronized(rooms) {
			// let them think they're safe...
			try {
				if (current != null && current.getState() == SurgeryMapStates.EDITING) {
					boolean stillLoggedIn = false;
					for (Agent a : SurgeryAgentSocket.getAgents()) {
						try {
							if (current.getEditUserId() == a.getUser().getIdUser()) {
								stillLoggedIn = true;
								break;
							}
						} catch (Exception e) {
						}
					}
					if (stillLoggedIn) {
						refreshAgentSessions();
						LOG.trace("[{}] MAP MAINTENANCE", MapUtils.getMapDate(current));
					} else {
						LOG.warn("[{}] MAINTENANCE USER LOGGOUT DETECTION FAILED. REACTIVATING MAP", MapUtils.getMapDate(current));
						try { requestMapUpdate(maintenanceUser, null); } catch (Exception e) { }
					}
					return;
				}
				processAgentQueue();
				refreshAgentSessions();
				checkSynchronization();
				checkSurgeryMaps();
				checkSurgeryRooms();
			} catch (Exception e) {
				LOG.error("processSurgicalCenter", e);
			}
		}
	}

	public void agentSocketOperation(Agent agent, AgentRequest.RequestTypes requestType) {
		// !!! CAN'T HOLD the 'rooms' LOCK HERE !!!
		// SurgeryAgentSocket must request operations though this mechanism:
		agentRequests.add(new AgentRequest(agent, requestType));
	}

	private void processAgentQueue() {		
		try {
			for (AgentRequest ar : agentRequests) {
				switch (ar.requestType) {
				case CONNECT:
					ar.agent.newMap(getCurrentMapId());
					break;
				case DISCONNECT:
					if (current != null && current.getState() == SurgeryMapStates.EDITING) {
						if (current.getEditUserId() == ar.agent.getUser().getIdUser()) {
							LOG.warn("Agent [{}] disconnected while maintaining map!", ar.agent);
							try { requestMapUpdate(ar.agent.getUser(), null); } catch (Exception e) {}  
						}
					}
					break;
				default:
					break;
				}
			}
			agentRequests.clear();		
		} catch (Exception e) {
			LOG.error("processAgentQueue", e);
		}
	}
	
	private void cleanUpSurgeryCenter() {		
	}
	
	private void refreshAgentSessions() {
		if (!agentSessionWatch.isTimeout()) return;
		SurgeryAgentSocket.checkAgents();
		agentSessionWatch.restart();
	}
	private void checkSynchronization() {
		if (!mapSynchWatch.isTimeout()) return;
		mapSynchWatch.pause();
		if (current != null && current.getState() == SurgeryMapStates.RUNNING && System.currentTimeMillis() < current.getMapDate()+24*60*60*1000) {
			if ("TASY".equals(Config.get("surgery.mode"))) {
				executor.submit(new MapSynchronizationTask(current));
			} else {
				executor.submit(new MapSynchronizationTask(current));
			}
		} else {		
			mapSynchWatch.restart();
		}
	}
	
	public void synchronizationDone() {
		LOG.debug("Restarting synch timer");
		mapSynchWatch.restart();		
	}

	private void checkSurgeryMaps() {
		if (!mapCheckWatch.isTimeout()) return;
				
		
		if (current == null) {
			Calendar cal = Calendar.getInstance();
			SurgeryMap map  = MapUtils.getSurgeryMap(cal, SurgeryMapStates.READY, SurgeryMapStates.RUNNING);
			if (map != null) {
				current = map;
				LOG.info("[{}] NEW CURRENT MAP", MapUtils.getMapDate(current));
				activateMap(current);
				SurgeryAgentSocket.broadcastNewMap(current.getId());
				
				for (SurgeryRoom room : rooms) {
					room.setSurgeryMap(current);
				}				
			}
		} else {
			Calendar cal = Calendar.getInstance();
			cal.setTimeInMillis(current.getMapDate());
			cal.add(Calendar.DATE, 1);
			
			if (System.currentTimeMillis() >= cal.getTimeInMillis()) {	
				if (current.getState() == SurgeryMapStates.RUNNING) {
					int executed = 0;
					for (Surgery surgery : current.getSurgeries()) {
						if (surgery.getState() != SurgeryStates.CONFIGURED) {
							executed++;
						}
					}
					if (executed == current.getSurgeries().size()) {
						LOG.info("[{}] MAP DONE", MapUtils.getMapDate(current));
						MapUtils.updateMapState(current, SurgeryMapStates.EXECUTED);
						SurgeryAgentSocket.broadcastMapState(current, null);
					}
				}
				
				SurgeryMap map = MapUtils.getSurgeryMap(cal, SurgeryMapStates.READY);
				if (map != null) {
					LOG.info("NEW NEXT MAP: {}", MapUtils.getMapDate(map));
					
					for (Surgery surgery : current.getSurgeries()) {
						if (surgery.getState() == SurgeryStates.CONFIGURED && surgery.getDelayState() != SurgeryMilestoneStates.IDLE) {
							Surgery toReplace = null;
							if ( null != ( toReplace = MapUtils.getSurgeryFromMvId(surgery.getMvId(), map.getSurgeries())) ) {
								LOG.info("[{}] HANDING OVER INCOMPLETE SURGERY TO NEW MAP", surgery);
								map.getSurgeries().remove(toReplace);
								surgery.setId(toReplace.getId());
								map.getSurgeries().add(surgery);
								MapUtils.updateSurgery(surgery);
							} else {
								LOG.info("[{}] ADDING INCOMPLETE SURGERY INTO NEW MAP", surgery);
								try { 
									surgery.setOriginalMapId(current.getId());
									surgery = MapUtils.createSurgery(map, surgery);
									map.getSurgeries().add(surgery);
									MapUtils.updateSurgery(surgery);
									MapUtils.updateSurgeryEx(surgery);
								} catch (Exception e) { 									
								}
							}
						} else {
//							switch (surgery.getState()) {
//							case CONFIGURED:
//							case PENDING:
//								// FIXME: CONCURRENT MODIFICATION EXCEPTION!
//								try { removeSurgery(surgery, true, String.format("CIRURGIA NO ESTADO [%s] REMOVIDA NA TROCA DE MAPA", surgery.getState())); } catch (Exception e) { }
//								break;
//							default:
//								break;						
//							}
						}
					}
					
					if (current.getState() != SurgeryMapStates.EXECUTED) {
						LOG.info("[{}] MAP DONE", MapUtils.getMapDate(current));
						MapUtils.updateMapState(current, SurgeryMapStates.EXECUTED);
					}
					
					current = map;
					activateMap(current);
					SurgeryAgentSocket.broadcastNewMap(current.getId());
					
					for (SurgeryRoom room : rooms) {
						room.setSurgeryMap(current);
					}
				}
			}			
		}
						
		mapCheckWatch.restart();		
	}
		
	private void activateMap(SurgeryMap map) {
		if (map.getState() == SurgeryMapStates.RUNNING) {
			LOG.warn("[{}] MAP ALREADY ACTIVE", MapUtils.getMapDate(map));
			return;
		}
		MapUtils.updateMapState(map, SurgeryMapStates.RUNNING);
	}
	
	private void checkSurgeryRooms() {
		if (!roomsCheckWatch.isTimeout()) return;
		
		List<Integer> changedIds = new ArrayList<Integer>();
		for (SurgeryRoom room : rooms) {
			changedIds.addAll(room.processSurgeries());
		}
				
		if (!changedIds.isEmpty()) {
			SurgeryAgentSocket.broadcastSurgeryChanges(changedIds);
		}

		roomsCheckWatch.restart();
	}	
	
	public void notifySurgeryAgents(SurgeryNotification notification) {
		synchronized(rooms) {
			if (!storeNotification(notification)) return;
			SurgeryAgentSocket.broadcastNotificationAdded(notification);
		}
	}
	
	private boolean storeNotification(SurgeryNotification notification) {
		Connection con = null;
		PreparedStatement ps = null;
		ResultSet r = null;
		try {
			con = Tools.getCon();
			ps = con.prepareStatement("INSERT INTO surgery_notifications "
					+ "(id_surgery, id_surgery_notification_type, date_created) VALUES (?,?,?)", Statement.RETURN_GENERATED_KEYS);
			int i = 1;
			if (notification.getSurgery() == null) {
				ps.setObject(i++, null);
			} else {
				ps.setInt(i++, notification.getSurgery().getId());
			}
			
			ps.setInt(i++, notification.getType().id);
			ps.setLong(i++, DateUtils.getFromIsoString(notification.getDateCreated(), false).getTimeInMillis());
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
			r = ps.getGeneratedKeys();
			r.next();
			notification.setId(r.getInt(1));
			return true;
		} catch (Exception e) {
			LOG.error("storeNotification", e);
			return false;			
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}
	
	public SurgeryNotification getSurgeryNotification(int id) {
		synchronized(rooms) {
			SurgeryNotification notification = null;
			for (SurgeryNotification n : notifications) {
				if (n.getId() == id) return n;
			}
			for (SurgeryRoom room : rooms) {
				 if (null != (notification = room.getSurgeryNotification(id))) {
					 return notification;
				 }
			}
			return null;
		}
	}
	
	private void removeNotifications(NotificationTypes type) {
		Iterator<SurgeryNotification> it = notifications.iterator();
		while (it.hasNext()) {
			SurgeryNotification n = it.next();
			if (type == null || n.getType() == type) { 
				it.remove();
				SurgeryAgentSocket.broadcastNotificationRemoved(n);					
			}
		}
	}
	
	public void removeSurgeryNotification(int id) {
		synchronized(rooms) {
			Iterator<SurgeryNotification> it = notifications.iterator();
			while (it.hasNext()) {
				SurgeryNotification notification = it.next();
				if (notification.getId() == id) {
					SurgeryAgentSocket.broadcastNotificationRemoved(notification);
					it.remove();
					return;
				}
			}
			for (SurgeryRoom room : rooms) {
				if (room.removeNotification(id)) {
					return;
				}
			}
		}
	}
	
	public List<SurgeryNotification> getSurgeryNotifications() {
		synchronized(rooms) {
			List<SurgeryNotification> notifications = new ArrayList<SurgeryNotification>();
			notifications.addAll(this.notifications);
			for (SurgeryRoom room : rooms) {
				notifications.addAll(room.getNotifications());
			}
			return notifications;
		}
	}
	
	private SurgeryRoom getRoomById(int bedId) {
		for (SurgeryRoom room : rooms) {
			if (room.getId() == bedId) return room;
		}
		return null;
	}

	public Surgery updateSurgeryStep(Surgery surgery, SurgerySteps step, EventData eventData) throws MetaException {
		synchronized(rooms) {
			SurgeryRoom room = getRoomById(surgery.getBedId());
			if (room == null) throw new MetaException("Sala de cirurgia não encontrada");
			room.updateSurgeryStep(surgery, step, eventData);
			return getSurgeryById(surgery.getId());
		}
	}	

	public Surgery getSurgeryByBedId(int id) {
		synchronized(rooms) {
			for (SurgeryRoom r : rooms) {
				if (r.getId() != id) continue;
				return r.getCurrent();
			}
			return null;
		}
	}
	
	public Surgery getSurgeryById(int id) {
		synchronized(rooms) {
			return getSurgeryById(current, id);
		}
	}
	
	public Surgery getSurgeryByMvId(int mvId) {
		synchronized(rooms) {
			if (current == null) return null;
			return current.getSurgeryFromMvId(mvId);
		}
	}

	public Surgery getSurgeryByMvAttId(int attId) {
		synchronized(rooms) {
			if (current == null) return null;
			try {
				return MapUtils.getMvIdFromAttId(current, attId);
			} catch (MetaException e) {
				return null;
			}
		}
	}

	private Surgery getSurgeryById(SurgeryMap map, int id) {
		if (map == null) return null;
		return map.getSurgeryFromId(id);
	}
	
	public int getCurrentMapId() {
		synchronized(rooms) {
			if (current == null) return 0;
			return current.getId();
		}
	}
	
	public SurgeryConfig getSurgeryConfig() throws MetaException {
		synchronized(rooms) {
			Connection con = null;
			PreparedStatement ps = null;
			ResultSet r = null;
			SurgeryConfig sc = new SurgeryConfig();
			try {
				sc.setMode(Config.get("surgery.mode"));
				sc.setSurgicalSuitId(Integer.parseInt(Config.get("surgery.surgicalSuitId")));
				sc.setMinDurationMinutes(Integer.parseInt(Config.get("surgery.minimumDurationMinutes")));
				sc.setMinGapMinutes(Integer.parseInt(Config.get("surgery.minimumGapMinutes")));
				sc.setNextSurgeryStartMinutes(Integer.parseInt(Config.get("surgery.nextSurgeryStartMinutes")));
				sc.setStage2PreSurgeryMinutes(Integer.parseInt(Config.get("surgery.stage2PreSurgeryMinutes")));
				sc.setMaintenanceSeconds(Integer.parseInt(Config.get("surgery.maintenanceSeconds")));
				sc.setMaintenanceLimitSeconds(Integer.parseInt(Config.get("surgery.maintenanceLimitSeconds")));
				sc.setArLocationRegExp(Config.get("surgery.arLocationRegExp"));
				sc.setPreLocationRegExp(Config.get("surgery.preLocationRegExp"));
				sc.setPendingColor(Config.get("surgery.color.pendingColor"));
				sc.setSavedColor(Config.get("surgery.color.savedColor"));
				sc.setOverlappedColor(Config.get("surgery.color.overlappedColor"));
				sc.setOnTimeColor(Config.get("surgery.color.onTime"));
				sc.setDelayColor(Config.get("surgery.color.delay"));
				sc.setCriticalDelayColor(Config.get("surgery.color.criticalDelay"));
				sc.setEarlyFinishedColor(Config.get("surgery.color.earlyFinished"));
				sc.setFinishedColor(Config.get("surgery.color.finished"));
				sc.setMaxSurgeryRemoveCount(Integer.parseInt(Config.get("surgery.maxSurgeryRemoveCount")));
				sc.setSpMaxDelay(Integer.parseInt(Config.get("surgery.spMaxDelay")));
				sc.setSpTargetPercent(Integer.parseInt(Config.get("surgery.spTargetPercent")));
				sc.setAllowCollapsedSurgeries("true".equals(Config.get("surgery.allowCollapsedSurgeries")));
				sc.setCpRetainTime(Integer.parseInt(Config.get("surgery.cpRetainTime")));
				
				for (NotificationTypes nt : NotificationTypes.values()) {
					sc.setNotificationColor(nt, Config.get("surgery.notification." + nt.name().toLowerCase()));
				}
				for (SurgeryRoomStates rs : SurgeryRoomStates.values()) {
					sc.setRoomStateColor(rs, Config.get("surgery.room." + rs.name().toLowerCase()));
				}
				for (SurgerySteps s : SurgerySteps.values()) {
					sc.setMilestone(s, Config.get("surgery.milestone." + s.name().toLowerCase()));
				}
				con = Tools.getCon();
				ps = con.prepareStatement("SELECT id_bed, room FROM view_beds WHERE id_surgical_center=? ORDER BY room");
				ps.setInt(1, sc.getSurgicalSuitId());
				LOG.debug(Tools.stripObject(ps));
				r = ps.executeQuery();
				while (r.next()) {
					sc.getRooms().add(new KeyValueModel(r.getInt("id_bed"), r.getString("room")));				
				}
				ps.close();
				r.close();
				
				ps = con.prepareStatement("SELECT * FROM surgery_tags");
				r = ps.executeQuery();			
				while (r.next()) {
					KeyValueModel kvm = new KeyValueModel(r.getInt("id_surgery_tag"), r.getString("surgery_tag"));
					kvm.set("description", r.getString("description"));
					sc.getTags().add(kvm);
				}
				return sc;
			} catch (Exception e) { 
				LOG.error("getSurgeryData", e);
				throw new MetaException(e.getMessage());
			} finally {
				DbUtils.closeQuietly(con, ps, r);
			}			
		}
	}
	
	public SurgeryMap getCurrentMap(int id) throws MetaException {
		synchronized(rooms) {
			if (current != null && current.getId() == id) {
				return current;
			} else {
				return null;
			}
		}
	}

	public void updateSurgeryStep(int bedId, EventSources source, String data, SurgerySteps step) throws MetaException {
		synchronized(rooms) {
			LOG.info("[{}:{}:{}:{}] UPDATING SURGERY STEP", bedId, source, data, step);
			SurgeryRoom room = getRoomById(bedId);
			if (current == null) throw new MetaException("Não há mapa de cirurgias ativo");
			if (room == null) throw new MetaException("Não foi possível localizar a sala solicitada");
			if (source == null) throw new MetaException("A origem do evento não foi definida");
			if (step == null) throw new MetaException("A etapa informada não é válida");
			EventData eventData = new EventData(source, data, DateUtils.getIsoDateTime(System.currentTimeMillis()));
			if (current.getState() == SurgeryMapStates.EDITING) {
				EventBuffer buffer = new EventBuffer(eventData);
				buffer.setBedId(bedId);
				buffer.setStep(step);
				eventBuffer.add(buffer);
				LOG.info("[{}:{}:{}:{}] SURGERY STEP BUFFERED", bedId, source, data, step);
			} else {				
				room.updateSurgeryStep(room.getCurrent(), step, eventData);
			}
		}
	}
	
	public Map<Integer, SurgeryRoomStates> getRoomStates() {
		synchronized(rooms) {
			Map<Integer, SurgeryRoomStates> roomStates = new HashMap<Integer, SurgeryRoomStates>();
			for (SurgeryRoom room : rooms) {
				roomStates.put(room.getId(), room.getState());				
			}
			return roomStates;
		}
	}
	
	public Map<Integer, SurgeryRoomInfo> getRoomInfo() {
		synchronized(rooms) {
			if (current == null) return null;
			Map<Integer, SurgeryRoomInfo> roomInfo = new HashMap<Integer, SurgeryRoomInfo>();
			roomInfo.putAll(current.getRoomInfo());
			return roomInfo;
		}
	}	
	
	public void createMvReport(Surgery surgery) {
		if ("TASY".equals(Config.get("surgery.mode"))) {
			LOG.warn("[{}] SKIPPING REPORT (TASY NIY)", surgery);
			return;
		} else if ("MV".equals(Config.get("surgery.mode")) && Config.get("surgery.mv.ws") != null && !Config.get("surgery.mv.ws").isEmpty()) {
			executor.submit(new MvUpdateTask(surgery));
			return;
		} else if ("true".equals(Config.get("mv.dbreadonly")) || !"true".equals(Config.get("mv.dbenabled")) ) {
			LOG.warn("[{}] SKIPPING MV REPORT (CONFIG)", surgery);
			return;
		}				
		
		Connection con = null;
		PreparedStatement ps = null;
		ResultSet r = null;
		try {
			con = Tools.getMvCon();
			ps = con.prepareStatement("SELECT COUNT(*) AS total FROM log_aviso_cirurgia WHERE cd_aviso_cirurgia=?");
			ps.setInt(1, surgery.getMvId());
			r = ps.executeQuery();
			r.next();
			boolean update = false;
			if (r.getInt("total") == 0) {
				ps.close();
				ps = con.prepareStatement("INSERT INTO log_aviso_cirurgia "
						+ "(DT_REALIZACAO, DT_SAIDA_SAL_CIR,"
						+ "DT_INICIO_ANESTESIA, DT_FIM_ANESTESIA,"
						+ "DT_INICIO_CIRURGIA, DT_FIM_CIRURGIA,"
						+ "DT_INICIO_LIMPEZA, DT_FIM_LIMPEZA,"
						+ "DT_GRAVACAO, CD_AVISO_CIRURGIA) VALUES ("
						+ "TO_DATE(?, 'YYYY-MM-DD\"T\"HH24:MI:SS'),TO_DATE(?, 'YYYY-MM-DD\"T\"HH24:MI:SS'),"
						+ "TO_DATE(?, 'YYYY-MM-DD\"T\"HH24:MI:SS'),TO_DATE(?, 'YYYY-MM-DD\"T\"HH24:MI:SS'),"
						+ "TO_DATE(?, 'YYYY-MM-DD\"T\"HH24:MI:SS'),TO_DATE(?, 'YYYY-MM-DD\"T\"HH24:MI:SS'),"
						+ "TO_DATE(?, 'YYYY-MM-DD\"T\"HH24:MI:SS'),TO_DATE(?, 'YYYY-MM-DD\"T\"HH24:MI:SS'),"
						+ "TO_DATE(?, 'YYYY-MM-DD\"T\"HH24:MI:SS'), ?)");
			} else {
				ps.close();
				ps = con.prepareStatement("UPDATE log_aviso_cirurgia SET "
						+ "DT_REALIZACAO=TO_DATE(?, 'YYYY-MM-DD\"T\"HH24:MI:SS'), DT_SAIDA_SAL_CIR=TO_DATE(?, 'YYYY-MM-DD\"T\"HH24:MI:SS'),"
						+ "DT_INICIO_ANESTESIA=TO_DATE(?, 'YYYY-MM-DD\"T\"HH24:MI:SS'), DT_FIM_ANESTESIA=TO_DATE(?, 'YYYY-MM-DD\"T\"HH24:MI:SS'),"
						+ "DT_INICIO_CIRURGIA=TO_DATE(?, 'YYYY-MM-DD\"T\"HH24:MI:SS'), DT_FIM_CIRURGIA=TO_DATE(?, 'YYYY-MM-DD\"T\"HH24:MI:SS'),"
						+ "DT_INICIO_LIMPEZA=TO_DATE(?, 'YYYY-MM-DD\"T\"HH24:MI:SS'), DT_FIM_LIMPEZA=TO_DATE(?, 'YYYY-MM-DD\"T\"HH24:MI:SS'),"
						+ "DT_GRAVACAO=TO_DATE(?, 'YYYY-MM-DD\"T\"HH24:MI:SS') "
						+ "WHERE CD_AVISO_CIRURGIA=?");
				update = true;
			}
			int i = 1;
//			ps.setString(i++, DateUtils.getIsoDateTime(SurgeryRoom.getLastStage2Finish(surgery, true)));
			ps.setString(i++, surgery.getStep(SurgerySteps.PATIENT_ARRIVAL).getFinish().getDate());
			ps.setString(i++, surgery.getStep(SurgerySteps.PATIENT_EXIT).getFinish().getDate());
			ps.setString(i++, surgery.getStep(SurgerySteps.ANESTHESIA_START).getFinish().getDate());
			ps.setString(i++, surgery.getStep(SurgerySteps.ANESTHESIA_END).getFinish().getDate());
			ps.setString(i++, surgery.getStep(SurgerySteps.SURGERY_START).getFinish().getDate());
			ps.setString(i++, surgery.getStep(SurgerySteps.SURGERY_END).getFinish().getDate());
			ps.setString(i++, surgery.getStep(SurgerySteps.ROOM_PREPARE).getFinish().getDate());
			ps.setString(i++, surgery.getStep(SurgerySteps.READY).getFinish().getDate());
			ps.setString(i++, DateUtils.getIsoDateTime(System.currentTimeMillis()));
			ps.setInt(i++,  surgery.getMvId());
			ps.executeUpdate();
			LOG.info("[{}] MV: {}", surgery.getMvId(), update ? "UPDATED" : "INSERTED");			
		} catch (Exception e) {
			LOG.error("createMvReport", e);			
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}

	public void createMvTransferReport(Surgery surgery) {
		if ("TASY".equals(Config.get("surgery.mode"))) {
			LOG.warn("[{}] SKIPPING TRANSFER REPORT (TASY NIY)", surgery);
			return;
		} else if ("true".equals(Config.get("mv.dbreadonly"))  || !"true".equals(Config.get("mv.dbenabled"))) {
			LOG.warn("[{}] SKIPPING MV TRANSFER REPORT (CONFIG)", surgery);
			return;
		}				
		
		Connection con = null;
		PreparedStatement ps = null;
		ResultSet r = null;
		try {
			con = Tools.getMvCon();
			ps = con.prepareStatement("SELECT COUNT(*) AS total FROM log_transferencia WHERE CD_AVISO_CIRURGIA=?");
			ps.setInt(1, surgery.getMvId());
			r = ps.executeQuery();
			r.next();
			boolean update = false;
			if (r.getInt("total") == 0) {
				ps.close();
				ps = con.prepareStatement("INSERT INTO log_transferencia "
						+ "(DT_ENTRADA_CC, DT_ENTRADA_SALA, DT_ENTRADA_RPA, DT_SAIDA_CC, CD_AVISO_CIRURGIA) "
						+ "VALUES ("
						+ "TO_DATE(?, 'YYYY-MM-DD\"T\"HH24:MI:SS'),"
						+ "TO_DATE(?, 'YYYY-MM-DD\"T\"HH24:MI:SS'),"
						+ "TO_DATE(?, 'YYYY-MM-DD\"T\"HH24:MI:SS'),"
						+ "TO_DATE(?, 'YYYY-MM-DD\"T\"HH24:MI:SS'),"
						+ "?)");
			} else {
				ps.close();
				ps = con.prepareStatement("UPDATE log_transferencia SET "
						+ "DT_ENTRADA_CC=TO_DATE(?, 'YYYY-MM-DD\"T\"HH24:MI:SS'), "
						+ "DT_ENTRADA_SALA=TO_DATE(?, 'YYYY-MM-DD\"T\"HH24:MI:SS'),"
						+ "DT_ENTRADA_RPA=TO_DATE(?, 'YYYY-MM-DD\"T\"HH24:MI:SS'), "
						+ "DT_SAIDA_CC=TO_DATE(?, 'YYYY-MM-DD\"T\"HH24:MI:SS') "
						+ "WHERE CD_AVISO_CIRURGIA=?");
				update = true;
			}
			int i = 1;
			ps.setString(i++, surgery.getTagCheckin());
			ps.setString(i++, surgery.getTagRoom());
			ps.setString(i++, surgery.getTagAr());
			ps.setString(i++, surgery.getTagCheckout());
			ps.setInt(i++,  surgery.getMvId());
			ps.executeUpdate();
			LOG.info("[{}] MV TRANSFER: {}", surgery.getMvId(), update ? "UPDATED" : "INSERTED");			
		} catch (Exception e) {
			LOG.error("createMvTransferReport", e);			
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}
	
	public void surgeryFinished(Surgery surgery) {
		synchronized(rooms) {
			MapUtils.updateSurgeryState(surgery);
			createMvReport(surgery);			
		}
	}
	
	public void removeSurgery(Surgery surgery, boolean cancel, String remarks) throws MetaException {
		synchronized(rooms) {
			switch (surgery.getState()) {
			case CONFIGURED:
			case PENDING:
			case EXECUTED:
				break;
			case CANCELED:
			case TRANSFERRED:
			default:
				throw new MetaException("Não é possível remover a cirurgia no estado " + surgery.getState().desc);
			}
			
			Surgery controlled = getSurgeryById(surgery.getId());
			if (controlled == null) {
				throw new MetaException("Cirurgia não encontrada");
			}
			if (current != null) {
				current.getSurgeries().remove(controlled);	
			} 		
			
			controlled.setState(cancel ? SurgeryStates.CANCELED : SurgeryStates.TRANSFERRED);
			SurgeryRoom room = getRoomById(controlled.getBedId());
			if (room != null) {
				room.surgeryRemoved(controlled);			
			}
			surgeryFinished(controlled);
			MapUtils.updateSurgeonCount(current);
			SurgeryAgentSocket.broadcastSurgeryRemoved(controlled);
			LOG.info("[{}] SURGERY REMOVED", controlled.getMvId());
		}
	}
	
	public void resetRemoveCount(SurgeryMap map, List<Surgery> removedList) {
		synchronized(rooms) {
			if (map != current) {
				LOG.error("COULD NOT RESET REMOVE COUNT. MAP HAS CHANGED");
				return;
			} else if (current.getState() != SurgeryMapStates.RUNNING) {
				LOG.warn("[{}]: COULD NOT RESET REMOVE COUNT. INVALID STATE: [{}]", MapUtils.getMapDate(current), map.getState());
				return;
			}
			for (Surgery surgery : map.getSurgeries()) {
				if (surgery.getRemoveCounter() == 0) continue;
				if (MapUtils.getSurgeryFromMvId(surgery.getMvId(), removedList) == null) {
					LOG.debug("RESETTING REMOVE COUNT: {} ({})", surgery.getMvId(), surgery.getRemoveCounter());
					surgery.setRemoveCounter(0);
				}
			}
		}
	}	
	
	public int checkSurgeriesRemovedTasy(SurgeryMap map, List<Surgery> remote) throws MetaException {
		if (!"TASY".equals(Config.get("surgery.mode"))) return 0;
		
		synchronized(rooms) {
			
			if (map != current) {
				LOG.error("COULD NOT UPDATE SURGERIES. MAP HAS CHANGED");
				return 0;
			} else if (current.getState() != SurgeryMapStates.RUNNING) {
				LOG.warn("[{}]: COULD NOT UPDATE SURGERIES. INVALID STATE: [{}]", MapUtils.getMapDate(current), map.getState());
				return 0;
			}
			
			List<Surgery> toRemove = new ArrayList<Surgery>();
			for (Surgery sr : remote) {
				Surgery s = map.getSurgeryFromMvId(sr.getMvId());
				if (s == null) continue;
				
				if (s.getState() != sr.getState() && sr.getState() == SurgeryStates.EXECUTED && s.getBedId() == 0) {
					String remarks = s.getRemarks();
					if (remarks == null) {
						remarks = "Cirurgia não gerida concluída no TASY";
					} else {
						remarks += ". Cirurgia não gerida concluída no TASY";
					}
					s.setRemarks(remarks);
					MapUtils.updateSurgeryState(s);
					toRemove.add(s);
				}
			}
						
			for (Surgery s : toRemove) {
				removeSurgery(map, s);
			}
						
			return toRemove.size();
		}
	}
	
	public int checkSurgeriesUpdate(SurgeryMap map, List<Surgery> remote) {
		synchronized(rooms) {
			
			if (map != current) {
				LOG.error("COULD NOT UPDATE SURGERIES. MAP HAS CHANGED");
				return 0;
			} else if (current.getState() != SurgeryMapStates.RUNNING) {
				LOG.warn("[{}]: COULD NOT UPDATE SURGERIES. INVALID STATE: [{}]", MapUtils.getMapDate(current), map.getState());
				return 0;
			}
			
			boolean broadcastNewMap = false;
			boolean reloadSurgeries = false;
			List<Integer> changedIds = new ArrayList<Integer>();
			for (Surgery sr : remote) {
				Surgery s = map.getSurgeryFromMvId(sr.getMvId());
				if (s == null) continue;
				
				List<String> changes = MapUtils.compareAndUpdateSurgery(s, sr);							
				if (changes.isEmpty()) continue;
				if (!reloadSurgeries) reloadSurgeries = changes.contains("Sala") || changes.contains("Estado") || changes.contains("Horário"); 
				if (!broadcastNewMap) broadcastNewMap = changes.contains("Cirurgião");
				changedIds.add(s.getId());
				MapUtils.updateSurgeryState(s);
				addNotification(NotificationTypes.SURGERY_CHANGED, s, changes.toString().replaceAll("\\[|\\]", ""));
			}
			if (reloadSurgeries) {
				processUpdatedMap(map, null);
			}
			if (broadcastNewMap || reloadSurgeries) {
				MapUtils.updateSurgeonCount(current);
				if (current.getState() != SurgeryMapStates.EDITING) SurgeryAgentSocket.broadcastNewMap(current.getId());
			} else {
				SurgeryAgentSocket.broadcastSurgeryChanges(changedIds);
			}
						
			return changedIds.size();
		}
	}
	
	public void removeSurgeries(SurgeryMap map, List<Surgery> surgeries) throws MetaException {
		synchronized(rooms) {
			if (map != current) {
				LOG.error("COULD NOT REMOVE SURGERIES. MAP HAS CHANGED");
				return;
			} else if (current.getState() != SurgeryMapStates.RUNNING) {
				LOG.warn("[{}]: COULD NOT REMOVE SURGERIES. INVALID STATE: [{}]", MapUtils.getMapDate(current), map.getState());
				return;
			}
			for (Surgery surgery : surgeries) {
				try {
					if (surgery.isLocked()) {
						LOG.warn("[{}] SYNCHRONIZATION: CAN'T REMOVE ONGONING SURGERY", surgery);
					} else {
						removeSurgery(surgery, true, "CIRURGIA REMOVIDA DURANTE SINCRONIZAÇÃO AUTOMÁTICA");
					}
				} catch (Exception e) {
					LOG.error("[{}] FAILED TO REMOVE SURGERY: {}", surgery, e.getMessage());
				}
			}
		}
	}
	
	public boolean removeSurgery(SurgeryMap map, Surgery surgery) throws MetaException {
		synchronized(rooms) {
			if (map != current) {
				LOG.error("COULD NOT REMOVE SURGERY. MAP HAS CHANGED");
				return false;
			} else if (current.getState() != SurgeryMapStates.RUNNING) {
				LOG.warn("[{}]: COULD NOT REMOVE SURGERY. INVALID STATE: [{}]", MapUtils.getMapDate(current), map.getState());
				return false;
			}
			try {
				if (surgery.isLocked()) {
					LOG.warn("[{}] SYNCHRONIZATION: CAN'T REMOVE ONGONING SURGERY", surgery);
				} else if (surgery.getState() == SurgeryStates.EXECUTED) {
					LOG.warn("[{}] SYNCHRONIZATION: CAN'T REMOVE FINISHED SURGERY", surgery);
				} else {
					if ("TASY".equals(Config.get("surgery.mode"))) {
						removeSurgery(surgery, true, "CIRURGIA CANCELADA (SINCRONIZAÇÃO AUTOMÁTICA)");						
					} else {
						String newDate = MapUtils.getSurgeryNewDate(surgery);
						if (newDate == null) {
							removeSurgery(surgery, true, "CIRURGIA CANCELADA (SINCRONIZAÇÃO AUTOMÁTICA)");
						} else {
							removeSurgery(surgery, false, "CIRURGIA TRANSFERIDA PARA " + newDate + " (SINCRONIZAÇÃO AUTOMÁTICA)");
						}
					}
					return true;
				}
			} catch (Exception e) {
				LOG.error("[{}] FAILED TO REMOVE SURGERY: {}", surgery, e.getMessage());
			}
			return false;
		}
	}	
		
	private SurgeryNotification addNotification(NotificationTypes type, Surgery surgery, String reason) {
		SurgeryNotification notification = new SurgeryNotification();
		notification.setCreateReason(reason);
		notification.setDateCreated(DateUtils.getIsoDateTime(System.currentTimeMillis()));
		notification.setSurgery(surgery);
		notification.setType(type);
		notification.setStep(null);
		if (storeNotification(notification)) {
			notifications.add(notification);
			SurgicalCenterDaemon.getInstance().notifySurgeryAgents(notification);
		}
		return notification;
	}
	
	public void addSurgeries(SurgeryMap map, List<Surgery> surgeries) throws InterruptedException {
		synchronized(rooms) {
			if (map != current) {
				LOG.error("COULD NOT ADD SURGERIES. MAP HAS CHANGED");
				return;
			}
//			} else if (current.getState() != SurgeryMapStates.RUNNING) {
//				LOG.warn("[{}]: COULD NOT ADD SURGERIES. INVALID STATE: [{}]", MapUtils.getMapDate(current), map.getState());
//				return;
//			}
			
			for (Surgery s : surgeries) LOG.debug("ADDING: " + s.getMvId());
			current.getSurgeries().addAll(surgeries);
			MapUtils.updateSurgeonCount(current);
			if (current.getState() != SurgeryMapStates.EDITING) SurgeryAgentSocket.broadcastNewMap(current.getId());
			for (Surgery s : surgeries) {
				if (null == MapUtils.getSurgeryFromMvId(s.getMvId(), current.getSurgeries())) {
					LOG.debug("NOT ADDED: " + s.getMvId());
				}
			}
		}
		Thread.sleep(3000);
		for (Surgery surgery : surgeries) {
			addNotification(NotificationTypes.NEW_SURGERY, surgery, "Mapa de cirurgias sincronizado");			
		}
	}
	
	public void requestMapEdit(User user) throws MetaException {
		synchronized(rooms) {
			if (current == null) throw new MetaException("Não há mapa de cirurgias ativo");
			if (current.getState() == SurgeryMapStates.EDITING) {
				throw new MetaException("Mapa de cirurgias já está em modo de alteração pelo usuário [" + maintenanceUser.getLogin() + "]");
			}
			current.setState(SurgeryMapStates.EDITING);
			addNotification(NotificationTypes.MAP_MAINTENANCE_ENTER, null, "Usuário: " + user.getLogin());
			maintenanceUser = user;
			current.setEditUserId(user.getIdUser());
			SurgeryAgentSocket.broadcastMapState(current, user);
		}
	}
	
	private void processUpdatedMap(SurgeryMap map, User user) {
		EventSources source = user == null ? EventSources.SYS : EventSources.WEB;
		String data = user == null ? "MAP_SYNC" : user.getLogin();
		for (Surgery changed : map.getSurgeries()) {
			Surgery surgery = getSurgeryById(current, changed.getId());
			if (changed.getBedId() != surgery.getBedId()) {
				if (surgery.getBedId() != 0) {
					SurgeryRoom room = getRoomById(surgery.getBedId());
					room.removeSurgery(surgery);
				}
				if (changed.getBedId() != 0) {
					SurgeryRoom room = getRoomById(changed.getBedId());
					room.addSurgery(surgery);
				}
			}
			if (surgery.getState() == SurgeryStates.EXECUTED) {
				boolean update = false;
				if (surgery.getCurrentInterval().getStartDate().compareTo(changed.getCurrentInterval().getStartDate()) != 0) {
					surgery.getCurrentInterval().setStartDate(changed.getCurrentInterval().getStartDate());
					EventData eventData;
					if (user == null) {
						eventData = new EventData(source, data, changed.getCurrentInterval().getStartDate());
					} else {
						eventData = new EventData(source, data, changed.getCurrentInterval().getStartDate());
					}
					for (SurgerySteps s : SurgerySteps.values()) {
						SurgeryStep step = surgery.getStep(s);
						if (step.getFinish().getDate().compareTo(eventData.getDate()) < 0) {
							step.setFinish(eventData);
							update = true;
						}
					}
				}			
				if (surgery.getCurrentInterval().getEndDate().compareTo(changed.getCurrentInterval().getEndDate()) != 0) {
					surgery.getCurrentInterval().setEndDate(changed.getCurrentInterval().getEndDate());
					EventData eventData = new EventData(source, data, changed.getCurrentInterval().getEndDate());
					for (SurgerySteps s : SurgerySteps.values()) {
						SurgeryStep step = surgery.getStep(s);
						if (step.getFinish().getDate().compareTo(eventData.getDate()) > 0) {
							step.setFinish(eventData);
							update = true;
						}
					}
				}
				surgery.setRemarks(changed.getRemarks());
				if (update) {
					try { MapUtils.updateSurgerySteps(surgery); } catch (Exception e) { }
				}
			} else if (surgery.isLocked()) {
				surgery.setRemarks(changed.getRemarks());
				surgery.setSurgeryId(changed.getSurgeryId());
				surgery.setSurgery(changed.getSurgery());
				surgery.getTags().clear();
				surgery.getTags().addAll(changed.getTags());
				surgery.setSurgeonPanelReady(changed.isSurgeonPanelReady());
				if (surgery.isPriorityCleaning() != changed.isPriorityCleaning()) {
					surgery.setPriorityCleaning(changed.isPriorityCleaning());
					EventsDaemon.getInstance().changeTaskPriority(surgery.getId(), Integer.parseInt(Config.get("surgery.cleaningEventId")), surgery.isPriorityCleaning());
					EventsDaemon.getInstance().changeTaskPriority(surgery.getId(), Integer.parseInt(Config.get("surgery.pharmacyEventId")), surgery.isPriorityCleaning());
				}				
			} else {
				surgery.setRemarks(changed.getRemarks());
				surgery.setSurgeryId(changed.getSurgeryId());
				surgery.setSurgery(changed.getSurgery());
				surgery.getTags().clear();
				surgery.getTags().addAll(changed.getTags());
				surgery.setSurgeonPanelReady(changed.isSurgeonPanelReady());
				surgery.setPriorityCleaning(changed.isPriorityCleaning());
				surgery.setState(changed.getState());
				surgery.setBedId(changed.getBedId());
				surgery.getSetupInterval().setStartDate(changed.getSetupInterval().getStartDate());
				surgery.getSetupInterval().setEndDate(changed.getSetupInterval().getEndDate());
				surgery.getCurrentInterval().setStartDate(changed.getSetupInterval().getStartDate());
				surgery.getCurrentInterval().setEndDate(changed.getSetupInterval().getEndDate());				
			}			
		}
		for (SurgeryRoom room : rooms) {
			room.reloadSurgeries();
		}		
	}
	
	public void requestMapUpdate(User user, SurgeryMap map) throws MetaException {
		synchronized(rooms) {
			if (current == null) throw new MetaException("Não há mapa de cirurgias ativo");
			if (current.getState() != SurgeryMapStates.EDITING) {
				throw new MetaException("Mapa de cirurgias não está em modo de alteração");
			}
			MapUtils.validateDates(map);
			
			if (map != null && current.getId() != map.getId()) throw new MetaException("O mapa de cirurgias solicitado não foi encontrado parar ativação");
			
			if (map != null) {
				processUpdatedMap(map, user);
				current.setCoordinator(map.getCoordinator());
				MapUtils.saveSurgeryMap(current, user);
			}			
			current.setState(SurgeryMapStates.RUNNING);
			SurgeryAgentSocket.broadcastMapState(current, user);
			if (map != null) {
				for (Agent a : SurgeryAgentSocket.getAgents()) {
					if (current.getEditUserId() != a.getUser().getIdUser()) {
						a.newMap(current.getId());
					}
				}
			}
			maintenanceUser = null;
			current.setEditUserId(0);
			removeNotifications(NotificationTypes.MAP_MAINTENANCE_ENTER);
			addNotification(NotificationTypes.MAP_MAINTENANCE_EXIT, null, "Usuário: " + user.getLogin());
			
			LOG.info("UPDATING [{}] BUFFERED EVENTS", eventBuffer.size());
			for (EventBuffer buffer : eventBuffer) {
				SurgeryRoom room = getRoomById(buffer.getBedId());
				if (room == null) {
					LOG.warn("[{}] ROOM IS NO LONGER VALID FOR THIS EVENT", buffer);
					continue;
				}
				LOG.debug("[{}] UPDATING BUFFERED SURGERY STEP: {}", room.getName(), buffer);
				try {
					EventData ed = new EventData(buffer.getType(), buffer.getData(), buffer.getDate());
					room.updateSurgeryStep(room.getCurrent(), buffer.getStep(), ed);
				} catch (Exception e) {
					LOG.warn("[{}] FAILED TO UPDATE BUFFER [{}]: {}", room.getName(), buffer, e.getMessage());
				}			
			}
			eventBuffer.clear();			
		}
	}
	public void updateSurgeryRoomInfo(int mapId) {
		synchronized(rooms) {
			if (current != null && current.getId() == mapId) {
				MapUtils.updateSurgeryRoomInfo(current);
				SurgeryAgentSocket.broadcastRoomInfoChanged();
			}
		}
	}
	public List<ModelData> getRoomMonitorData() {
		List<ModelData> data = new ArrayList<ModelData>();
		synchronized(rooms) {
			for (SurgeryRoom r : rooms) {
				BaseModel model = new BaseModel();
				model.set("s", r.getCurrent());
				model.set("id_room", r.getId());
				model.set("room", r.getName());
				model.set("room_state", r.getState());
				model.set("transport", r.getCurrent() == null ? false : TransportsDaemon.getInstance().isActive(r.getCurrent().getTransportId()));
				model.set("surgeon_panel_ready", r.getCurrent() == null ? "&nbsp;" : r.getCurrent().isSurgeonPanelReady());
				model.set("time0", r.getCurrent() == null ? "&nbsp;" : DateUtils.getTimeShort(r.getCurrent().getSetupInterval().getStartDate()));
				model.set("time1", r.getCurrent() == null ? "&nbsp;" : DateUtils.getTimeShort(r.getCurrent().getSetupInterval().getEndDate()));
				model.set("surgery", r.getCurrent() == null ? "&nbsp;" : r.getCurrent().getSurgery());
				model.set("surgeon", r.getCurrent() == null ? "&nbsp;" : r.getCurrent().getSurgeon());
				SurgeryStep ss = r.getCurrent() == null ? null : r.getCurrent().getLastFinishedStep();				
				model.set("surgery_state", ss == null ? "&nbsp;" : ss.getStep().initials);
				model.set("surgery_state_time", ss == null ? "&nbsp" : Tools.formatElapsedTime(System.currentTimeMillis() - DateUtils.getFromIsoString(ss.getFinish().getDate()).getTimeInMillis()));
				model.set("staff", current == null ? null : current.getRoomInfo().get(r.getId()));
				data.add(model);
			}
		}
		// HandsetTaskManager#toModelList locks its tasks object.
		// This causes a deadlock if called while rooms is also locked
		for (ModelData r : data) {
			// FIXME: Surgery is not synchronized
			Surgery surgery = r.get("s");
			Integer surgeryId = surgery == null ? null : surgery.getId();
			int bedId = r.get("id_room");
			r.set("tasks", HandsetTaskManager.getInstance().toModelList(bedId, surgeryId));
			r.remove("s");
		}
		return data;
	}
	
	public List<ModelData> getSurgeonsMonitorData() {
		List<ModelData> data = new ArrayList<ModelData>();
		synchronized(rooms) {
			for (SurgeryRoom r : rooms) {
				Surgery s = r.getCurrentOrNextForSurgeonsPanel();
				if (s == null) continue;
				BaseModel model = new BaseModel();
				model.set("id_room", r.getId());
				model.set("room", r.getName());
				model.set("patient", s.getStep(SurgerySteps.PATIENT_ARRIVAL).getFinish().isSet());
				model.set("ar", (CentrakDaemon.getInstance() == null ? false : CentrakDaemon.matchSurgeryLocation(s, config.getArLocationRegExp())));
				model.set("pre", (CentrakDaemon.getInstance() == null ? false : CentrakDaemon.matchSurgeryLocation(s, config.getPreLocationRegExp())));
				model.set("transport", TransportsDaemon.getInstance().isActive(s.getTransportId()));
				model.set("time0", DateUtils.getTimeShort(s.getScheduleInterval().getStartDate()));
				model.set("time1", DateUtils.getTimeShort(s.getScheduleInterval().getEndDate()));
				model.set("surgery", s.getSurgery());
				model.set("surgeon", s.getSurgeon());
				model.set("anesthetist", MapUtils.getAnesthetist(s.getReport()));
				data.add(model);
			}
		}
		return data;
	}

	public void updatePatientDelay(int surgeryId, Integer patientDelayId) throws MetaException {
		synchronized(rooms) {
			MapUtils.updatePatientDelay(surgeryId, patientDelayId);
			Surgery surgery = getSurgeryById(surgeryId);
			if (surgery == null) return;
			surgery.setPatientDelayId(patientDelayId);
			SurgeryAgentSocket.broadcastSurgeryChanges(Arrays.asList(surgeryId));
		}
	}
	
	public Surgery refreshSurgeryData(int surgeryId) throws MetaException {
		Surgery surgery = null;
		synchronized(rooms) {
			surgery = getSurgeryById(surgeryId);
			if (surgery == null) throw new MetaException("Cirurgia não encontrada");
			
			if ("TASY".equals(Config.get("surgery.mode"))) return surgery; // TODO
		}
		Surgery updated = MapUtils.getRemoteSurgery(surgery.getMvId());
		synchronized(rooms) {
			surgery = getSurgeryById(surgeryId);
			if (surgery == null) throw new MetaException("Cirurgia não encontrada");
			surgery.setSurgeon(updated.getSurgeon());
			surgery.setSurgeonId(updated.getSurgeonId());
			surgery.setSurgery(updated.getSurgery());
			surgery.setSurgeryId(updated.getSurgeryId());
			surgery.setScheduleInterval(updated.getScheduleInterval());
			surgery.setReport(updated.getReport());
			MapUtils.updateSurgery(surgery);
			MapUtils.updateSurgeonCount(current);
			SurgeryAgentSocket.broadcastSurgeryChanges(Arrays.asList(surgeryId));
			return surgery;
		}		
	}
	
	public void saveSurgery(Surgery s) throws MetaException {
		synchronized(rooms) {
			Surgery surgery = getSurgeryById(s.getId());
			if (surgery == null) throw new MetaException("Cirurgia não encontrada");
			surgery.setSurgery(s.getSurgery());
			surgery.setSurgeryId(s.getSurgeryId());
			surgery.getTags().clear();
			surgery.getTags().addAll(s.getTags());
			surgery.setRemarks(s.getRemarks());
			surgery.setSurgeonPanelReady(s.isSurgeonPanelReady());
			if (surgery.isPriorityCleaning() != s.isPriorityCleaning()) {
				EventsDaemon.getInstance().changeTaskPriority(surgery.getId(), Integer.parseInt(Config.get("surgery.cleaningEventId")), s.isPriorityCleaning());
				EventsDaemon.getInstance().changeTaskPriority(surgery.getId(), Integer.parseInt(Config.get("surgery.pharmacyEventId")), s.isPriorityCleaning());
			}
			surgery.setPriorityCleaning(s.isPriorityCleaning());
			MapUtils.updateSurgeryEx(surgery);
			SurgeryAgentSocket.broadcastSurgeryChanges(Arrays.asList(surgery.getId()));
		}
	}
	
	public void restoreSurgery(int surgeryId) throws MetaException {
		synchronized(rooms) {
			Surgery surgery = MapUtils.restoreSurgery(current.getId(), surgeryId);
			try {
				addSurgeries(current, Arrays.asList(surgery));
			} catch (Exception e) {
				throw new MetaException(e.getMessage());
			}			
		}
	}
	
	public int udpateSurgeryTag(Surgery s, int tag, int monitorId, boolean force) throws MetaException {
		synchronized(rooms) {			
			Surgery surgery = getSurgeryById(s.getId());
			if (surgery == null) throw new MetaException("Cirurgia não encontrada");
			int tagId = CentrakDaemon.associateTag(surgery, null, null, tag, monitorId, force);			
			surgery.setTag(tag);
			surgery.setTagId(tagId);
			surgery.setTagCheckin(DateUtils.getIsoDateTime(System.currentTimeMillis()));
			try {
				executor.submit(new MvUpdateTask(surgery, surgery.getTransportId()));
			} catch (Exception e) {
				LOG.warn(e.getMessage());
			}
			createMvTransferReport(surgery);
			MapUtils.updateSurgeryEx(surgery);
			SurgeryAgentSocket.broadcastSurgeryChanges(Arrays.asList(surgery.getId()));
			return tagId;
		}
	}
	
	public void removeSurgeryTag(Surgery s, int tag) throws MetaException {
		synchronized(rooms) {
			Surgery surgery = getSurgeryById(s.getId());
			if (surgery == null) throw new MetaException("Cirurgia não encontrada");
			surgery.setTag(0);
			surgery.setTagId(0);
			surgery.setTagCheckout(DateUtils.getIsoDateTime(System.currentTimeMillis()));
			createMvTransferReport(surgery);
			MapUtils.updateSurgeryEx(surgery);
			CentrakDaemon.checkoutTag(tag);			
			SurgeryAgentSocket.broadcastSurgeryChanges(Arrays.asList(surgery.getId()));
		}
	}

	public void tagCheckedOut(int surgeryId, String code) {
		synchronized(rooms) {
			Surgery surgery = getSurgeryById(surgeryId);
			if (surgery == null) return;
			surgery.setTag(0);
			surgery.setTagId(0);
			SurgeryAgentSocket.broadcastSurgeryChanges(Arrays.asList(surgery.getId()));
			surgery.setTagCheckout(DateUtils.getIsoDateTime(System.currentTimeMillis()));
			try { MapUtils.updateSurgeryEx(surgery); } catch (MetaException e) { }
			try {
				executor.submit(new MvUpdateTask(surgery, code));
			} catch (Exception e) {
				LOG.warn(e.getMessage());
			}
		}
	}
	
	public Surgery addTestSurgery(SurgeryMap map, Surgery s) throws MetaException {
		synchronized(rooms) {			
			Surgery surgery = MapUtils.createTestSurgery(map, s);
			if (current != null && current.getId() == map.getId()) {
				try {
					addSurgeries(current, Arrays.asList(surgery));
				} catch (InterruptedException e) {
					LOG.error("addTestSurgery", e);
				}
			}
			return surgery;
		}
	}
	
	public void tagLocationChanged(int surgeryId, CentrakMonitor oldMonitor, CentrakMonitor newMonitor) throws MetaException {
		synchronized(rooms) {
			Surgery surgery = getSurgeryById(surgeryId);
			if (surgery == null) return;
			boolean update = false;
//			if (oldMonitor.getBed().getIdBed().equals(surgery.getBedId()) && !surgery.getStep(SurgerySteps.SURGERY_START).getFinish().isSet()) { 
//				// exit room without SURGERY_START set: remove data
//				surgery.setTagRoom(null);
//				update = true;
//			} else if (newMonitor.getBed().getIdBed().equals(surgery.getBedId()) && surgery.getTagRoom() == null) {
//				// enter room
//				surgery.setTagRoom(DateUtils.getIsoDateTime(System.currentTimeMillis()));
//				update = true;
//			} else if (newMonitor.getData().matches(config.getArLocationRegExp()) && surgery.getStep(SurgerySteps.SURGERY_END).getFinish().isSet()) {
//				// enter AR with SURGERY_END set
//				surgery.setTagAr(DateUtils.getIsoDateTime(System.currentTimeMillis()));
//				update = true;
//			}

			if (newMonitor.getBed().getIdBed().equals(surgery.getBedId())) {
				// enter room
				surgery.setTagRoom(DateUtils.getIsoDateTime(System.currentTimeMillis()));
				update = true;
			} else if (newMonitor.getData().matches(config.getArLocationRegExp()) && (surgery.getTagRoom() != null || surgery.getStep(SurgerySteps.PATIENT_EXIT).getFinish().isSet())) {
				// enter AR after OR
				surgery.setTagAr(DateUtils.getIsoDateTime(System.currentTimeMillis()));
				try {
					int hisId = Integer.parseInt(newMonitor.getBed().getIdMv());
					executor.submit(new MvUpdateTask(surgery, 0, hisId));
				} catch (Exception e) {
					LOG.warn(e.getMessage());
				}
				update = true;
			} else if (oldMonitor != null && oldMonitor.getData().matches(config.getArLocationRegExp()) && (surgery.getTagRoom() != null || surgery.getStep(SurgerySteps.PATIENT_EXIT).getFinish().isSet())) {
//				try {
//					int hisId = Integer.parseInt(oldMonitor.getBed().getIdMv());
//					executor.submit(new MvUpdateTask(surgery, System.currentTimeMillis(), hisId));
//				} catch (Exception e) {
//					LOG.warn(e.getMessage());
//				}
			}
			
			if (update) {
				MapUtils.updateSurgeryEx(surgery);
				createMvTransferReport(surgery);
			}
		}
	}
	public int updateSurgeryLocation(int tag, int monitor) throws MetaException {
		synchronized(rooms) {
			if (current == null) throw new MetaException("E: Não há mapa de cirurgias ativo");
			Surgery s = current.getSurgeryFromTag(tag);
			if (s == null) throw new MetaException("E: Não há cirurgia associada à tag");
			return CentrakDaemon.updateTagLocation(tag, monitor);
		}
	}
	
	public List<ModelData> getCompanionMonitorData() {
		try {
			List<ModelData> data = new ArrayList<ModelData>();
			
			synchronized(rooms) {
				for (SurgeryRoom r : rooms) {
					for (Surgery s : r.getCurrentOrNextForCompanionPanel()) {
						BaseModel model = new BaseModel();
						model.set("id_room", r.getId());
						model.set("room", r.getName());
						model.set("his_id", s.getReport().get("id_his"));
						model.set("his_room", s.getReport().get("room"));
						String[] words = s.getPatient().split("\\s+");
						String initials = "";
						for (String w : words) {
							if (w.isEmpty()) continue;
							initials += w.substring(0,1);
						}
						String bd = s.getReport().get("birthdate");
						model.set("patient", initials.toUpperCase() + (bd == null ? "" : " - " + bd));
						model.set("time0", DateUtils.getTimeShort(s.getScheduleInterval().getStartDate()));
						model.set("time1", DateUtils.getTimeShort(s.getScheduleInterval().getEndDate()));
						model.set("surgery", s.getSurgery());
						model.set("surgeon", s.getSurgeon());
						model.set("nurse", "");
						model.set("extension", "");
						if (current != null) {
							SurgeryRoomInfo info = current.getRoomInfo().get(r.getId());
							if (info != null && info.getNrAgent() != null) {							
								model.set("nurse", info.getNrAgent().getValue());
								model.set("extension", info.getNrAgent().get("extension"));
							} else if (info != null && info.getNr() != null) {
								model.set("nurse", info.getNr().getValue());
							}
						}								
						model.set("pcc", DateUtils.getTimeShort(s.getTagCheckin()));
						model.set("ic", DateUtils.getTimeShort(s.getStep(SurgerySteps.SURGERY_START).getFinish().getDate()));
						model.set("fc", DateUtils.getTimeShort(s.getStep(SurgerySteps.SURGERY_END).getFinish().getDate()));
						model.set("pra", DateUtils.getTimeShort(s.getTagAr()));
						model.set("scc", "??:??");
						if (s.getStep(SurgerySteps.SURGERY_END).getFinish().isSet()) {
							model.set("scc", DateUtils.getTimeShort(s.getTagCheckout()));
						}
						data.add(model);
					}
				}
			}
			return data;
		} catch (Exception e) {
			LOG.error("getCompanionMonitorData", e);
			return new ArrayList<ModelData>();
		}
	}
}
