package com.sh.multitone.server.daemons;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

import org.mozilla.javascript.Context;
import org.mozilla.javascript.ImporterTopLevel;
import org.mozilla.javascript.ScriptableObject;
import org.mozilla.javascript.tools.shell.Global;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.data.ModelData;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.sh.multitone.server.freeswitch.FreeSwitchController;
import com.sh.multitone.server.handset.HandsetTask;
import com.sh.multitone.server.handset.HandsetTaskManager;
import com.sh.multitone.server.handset.HandsetTaskUserObject;
import com.sh.multitone.server.handset.HandsetTaskUserObject.HandsetTaskEventListener;
import com.sh.multitone.server.handset.HandsetTaskUserObject.HandsetTaskNotification;
import com.sh.multitone.server.spectralink.Spectralink;
import com.sh.multitone.server.surgery.SurgicalCenterDaemon;
import com.sh.multitone.server.util.AlarmEmail;
import com.sh.multitone.server.util.Config;
import com.sh.multitone.server.util.DateUtils;
import com.sh.multitone.server.util.DbUtils;
import com.sh.multitone.server.util.Tools;
import com.sh.multitone.shared.Alarm.AlarmTypes;
import com.sh.multitone.shared.Bed;
import com.sh.multitone.shared.EventType.EventSources;
import com.sh.multitone.shared.MetaException;
import com.sh.multitone.shared.StaffGroup.StaffGroupTypes;
import com.sh.multitone.shared.TransportRequest;
import com.sh.multitone.shared.TransportSetup;
import com.sh.multitone.shared.task.HandsetTaskAction;
import com.sh.multitone.shared.task.HandsetTaskSupervisor.Checks;
import com.sh.multitone.shared.task.Task.TaskSteps;

public class TransportsDaemon implements HandsetTaskEventListener {
	private static final Logger LOG = LoggerFactory.getLogger(TransportsDaemon.class.getName());
	private static final SimpleDateFormat SDF = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss");  

	public class Transport extends HandsetTaskUserObject {
		public Transport(HandsetTaskEventListener listener) { 
			super(listener); 
		}
		public Transport(HandsetTaskEventListener listener, TransportRequest request, EventSources source, String data) {
			super(listener);			
			t0 = System.currentTimeMillis();
			t0EventSource = source;
			t0EventData = data;
			transportRequest = request;
			bed0 = InterfacesDaemon.getInstance().getBed(request.getBedId0());
			bed1 = InterfacesDaemon.getInstance().getBed(request.getBedId1());
			bed0Text = Tools.getDefaultLocation(bed0);
			bed1Text = Tools.getDefaultLocation(bed1);
		}

		private EventSources t0EventSource;
		private String t0EventData;
		private EventSources t1EventSource;
		private String t1EventData;
		private EventSources t2EventSource;
		private String t2EventData;
		private EventSources t3EventSource;
		private String t3EventData;
		private EventSources t4EventSource;
		private String t4EventData;
		private int transportId;
		private long t0;
		private Long t1;
		private Long t2;
		private Long t3;
		private Long t4;
		private HandsetTask spectralinkHandsetTask;
		private TransportRequest transportRequest;
		private Bed bed0;
		private Bed bed1;
		private String bed0Text;
		private String bed1Text;
		private String transportReason;
		private String transportType;
		private HandsetTaskAction setup;
//		private List<HandsetRecord> handsets;
		private String lastError;
		private String cancelReason;
		private AlarmEmail alarmEmail;
		private boolean restored;
		private boolean scheduled;
		
		public void setT0EventSource(EventSources e) { t0EventSource = e; }
		public EventSources getT0EventSource() { return t0EventSource; }
		public void setT0EventData(String s) {t0EventData = s;}
		public String getT0EventData() {return t0EventData;}
		public void setT1EventSource(EventSources e) { t1EventSource = e; }
		public EventSources getT1EventSource() { return t1EventSource; }
		public void setT1EventData(String s) {t1EventData = s;}
		public String getT1EventData() {return t1EventData;}
		public void setT2EventSource(EventSources e) { t2EventSource = e; }
		public EventSources getT2EventSource() { return t2EventSource; }
		public void setT2EventData(String s) {t2EventData = s;}
		public String getT2EventData() {return t2EventData;}
		public void setT3EventSource(EventSources e) { t3EventSource = e; }
		public EventSources getT3EventSource() { return t3EventSource; }
		public void setT3EventData(String s) {t3EventData = s;}
		public String getT3EventData() {return t3EventData;}
		public void setT4EventSource(EventSources e) { t4EventSource = e; }
		public EventSources getT4EventSource() { return t4EventSource; }
		public void setT4EventData(String s) {t4EventData = s;}
		public String getT4EventData() {return t4EventData;}
		public void setIdEvent(int id) {transportId = id;}
		public int getIdEvent() {return transportId;}
		public void setT0(long l) {t0 = l;}
		public Long getT0() {return t0;}
		public void setT1(long l) {t1 = l;}
		public Long getT1() {return t1;}
		public void setT2(long l) {t2 = l;}
		public Long getT2() {return t2;}	
		public void setT3(long l) {t3 = l;}
		public Long getT3() {return t3;}	
		public void setT4(long l) {t4 = l;}
		public Long getT4() {return t4;}	
		public void setHandsetTask(HandsetTask e) {spectralinkHandsetTask = e;}
		public HandsetTask getHandsetTask() {return spectralinkHandsetTask;}
		public TransportRequest getTransportRequest() {return transportRequest;}
		public void setTransportRequest(TransportRequest transportRequest) { this.transportRequest = transportRequest; }
		public Bed getBed0() { return bed0; }
		public Bed getBed1() { return bed1; }
		public String getBed0Text() { return bed0Text; }
		public String getBed1Text() { return bed1Text; }
		public String getTransportReason() { return transportReason; }
		public void setTransportReason(String transportReason) { this.transportReason = transportReason; }
		public String getTransportType() { return transportType; }
		public void setTransportType(String transportType) { this.transportType = transportType; }
		public void setSetup(HandsetTaskAction setup) { this.setup = setup; }
		public HandsetTaskAction getSetup() {return setup;}
		public String getCancelReason() { return cancelReason; }
		public void setCancelReason(String cancelReason) { this.cancelReason = cancelReason; }
//		public void setHandsets(List<HandsetRecord> handsets) { this.handsets = handsets; }
//		public List<HandsetRecord> getHandsets() { return handsets; }
		public void setLastError(String message) { lastError = message; }
		public String getLastError() { return lastError; }
		public void setRestored(boolean restored) { this.restored = restored; }
		public boolean isRestored() { return restored; }
		public void setScheduled(boolean scheduled) { this.scheduled = scheduled; }
		public boolean isScheduled() { return scheduled; }
		
		@Override
		public String toString() {return transportRequest.getPatientId() + ":" + bed0 + ">" + bed1;}
	}

	private List<HandsetTaskNotification> rrtCb = new CopyOnWriteArrayList<HandsetTaskNotification>();
	
	private final Comparator<ModelData> transportSort = new Comparator<ModelData>() {
		@Override
		public int compare(ModelData o1, ModelData o2) {
			int p1 = o1.get("priority");
			long t1 = o1.get("t0");
			int p2 = o2.get("priority");
			long t2 = o2.get("t0");
			
			if (p1 == p2) {
				return Long.compare(t1, t2);
			}
			return -Integer.compare(p1, p2);
		}
	};

	private class EventTimer implements Runnable {
		private boolean running = true;
		private long lastTransportCheck = System.currentTimeMillis();
		@Override
		public void run() {
			try {
				while(running) {
					synchronized(eventList) {	
						// Handset task callback
						for (HandsetTaskNotification cb : rrtCb) {
							Transport e = findByRrtEvent(cb.task);
							if (e == null) {
								LOG.error("[{}] Response [0x{}] for unknown event", cb.task.getIdEvent(), Integer.toHexString(cb.response));
							} else if (cb.response == Spectralink.R_ACCEPT) {
								LOG.info("[{}] [{}] Accepted", e, cb.task.getIdEvent());
								if (e.t2 == null) {
									e.setT2(System.currentTimeMillis());
									e.setT2EventSource(EventSources.SL);
									e.setT2EventData(cb.address);
									updateEvent(e);
								}
							} else if (cb.response == Spectralink.R_START) {
								LOG.info("[{}] [{}] Started", e, cb.task.getIdEvent());
								if (e.t3 == null) {
									e.setT3(System.currentTimeMillis());
									e.setT3EventSource(EventSources.SL);
									e.setT3EventData(cb.address);
									updateEvent(e);
								}
							} else if (cb.response == Spectralink.R_FINISH) {
								LOG.info("[{}] [{}] Finished", e, cb.task.getIdEvent());
								if (e.t4 == null) {
									e.setT4(System.currentTimeMillis());
									e.setT4EventSource(EventSources.SL);
									e.setT4EventData(cb.address);
									updateEvent(e);
									removeEvent(e);
								}
							}
							rrtCb.remove(cb); // safe for this kind of list
						}
						
						// HandsetTask transport queue
						if (System.currentTimeMillis() - lastTransportCheck >= 1000) {
							lastTransportCheck = System.currentTimeMillis();
							
							for (Transport t : eventList) {
								if (t.isScheduled() && t.getT1() == null) {
									if (System.currentTimeMillis() < t.getT0()) continue;
									t.setT1(System.currentTimeMillis());
									t.setT1EventSource(EventSources.SYS);
									updateEvent(t);
									LOG.info("[{}] Allocated", t);									
									try {
										t.setHandsetTask(HandsetTaskManager.getInstance().addEvent(t, t.getSetup(), TransportsDaemon.getInstance()));
										t.setLastError(null);
										runScript(TaskSteps.CREATE, t);
									} catch (Exception e) {
										t.setLastError(e.getMessage());
									}
									continue;
								}
								
								if (t.getHandsetTask() != null || t.getTransportRequest().isPending()) continue;
								
								try {
									t.setHandsetTask(HandsetTaskManager.getInstance().addEvent(t, t.getSetup(), TransportsDaemon.getInstance()));
									t.setLastError(null);
									runScript(TaskSteps.CREATE, t);
								} catch (Exception e) {
									t.setLastError(e.getMessage());
								}
							}
						}
						
						// Transport alarm / priority
						int priorityMs = Integer.parseInt(Config.get("transport.prioritySeconds")) * 1000;
						long now = System.currentTimeMillis();
						for (Transport t : eventList) {
							if (priorityMs > 0 && t.getTransportRequest().getPriority() != TransportSetup.MAX_PRIORITY + 1 && t.t1 != null && t.t2 == null && now-t.t1 >= priorityMs) {
								Connection con = null;
								PreparedStatement ps = null;
								try {
									con = Tools.getCon();
									ps = con.prepareStatement("UPDATE transports SET priority=? WHERE id_transport=?");
									ps.setInt(1, TransportSetup.MAX_PRIORITY+1);
									ps.setInt(2, t.transportId);
									LOG.debug(Tools.stripObject(ps));
									ps.executeUpdate();
									t.getTransportRequest().setPriority(TransportSetup.MAX_PRIORITY+1);
									if (t.getHandsetTask() != null) {
										HandsetTaskManager.getInstance().changeTaskPriority(t.getHandsetTask().getId(), TransportSetup.MAX_PRIORITY + 1);
									}
								} catch(Exception e) {
									LOG.error("TRANSPORT PRIORITY", e);
								} finally {
									DbUtils.closeQuietly(con, ps, null);
								}
							}
							
							int p = t.getTransportRequest().getPriority() - 1;	
							if (p < 0 || p > TransportSetup.MAX_PRIORITY+1) continue;							
							if (t.getBed0() == null) continue;
							int max = t.getBed0().getTransportMaxTime() * 60 * 1000;
							if (max <= 0 || now - t.t0 < max || t.alarmEmail != null) continue;
							Map<String, String> vars = new HashMap<String, String>();
							vars.put("$priority", (p+1) + "");
							vars.put("$src", t.getBed0().getRoom());							
							vars.put("$dst", t.getBed1().getRoom());
							vars.put("$requester", t.getTransportRequest().getRequesterName());
							vars.put("$type", t.getTransportType());
							vars.put("$reason", t.getTransportReason());
							vars.put("$date", SDF.format(new Date(t.t0)));
							vars.put("$elapsed", Tools.formatElapsedTime(now - t.t0));
							vars.put("$t1", t.t1 == null ? "N/A" : Tools.formatElapsedTime(t.t1 - t.t0));
							vars.put("$t2", t.t2 == null ? "N/A" : Tools.formatElapsedTime(t.t2 - t.t1));
							vars.put("$t3", t.t3 == null ? "N/A" : Tools.formatElapsedTime(t.t3 - t.t2));
							vars.put("$patient", t.getTransportRequest().getPatientName());
							vars.put("$patientid", t.getTransportRequest().getPatientId());
							vars.put("$agents", getAgentAlarmStatus(t.getIdEvent())); 
							t.alarmEmail =  new AlarmEmail(AlarmTypes.TRANSPORT_TIMEOUT, t.setup.getSupervisor().getNotification(Checks.TRANSPORT_DELAY).getEmail());
							
							AlarmsDaemon.getInstance().alarm(t.alarmEmail, true, vars);
						}
					}
					Thread.sleep(100);
				}
			} catch (Exception e) {				
				LOG.error("TransportTimer", e);
			}
		}

		private String getAgentAlarmStatus(int idEvent) {
			Connection con = null;
			PreparedStatement ps = null;
			ResultSet r = null;
			try {
				con = Tools.getCon();
				ps = con.prepareStatement("SELECT \n" + 
						"    CONCAT(CONCAT(h.address,\n" + 
						"                    ' (',\n" + 
						"                    IFNULL(i.staff_member, h.handset),\n" + 
						"                    ')'),\n" + 
						"            ' ',\n" + 
						"            g.msf_state,\n" + 
						"            ' ',\n" + 
						"            CONVERT( (CASE\n" + 
						"                WHEN (a.id_msf_state = 1) THEN SEC_TO_TIME(FLOOR(((a.s0_t1 - b.t0) / 1000)))\n" + 
						"                WHEN (a.id_msf_state = 2) THEN SEC_TO_TIME(FLOOR(((a.s1_t1 - a.s0_t1) / 1000)))\n" + 
						"                WHEN (a.id_msf_state = 3) THEN SEC_TO_TIME(FLOOR(((a.s2_t1 - a.s1_t1) / 1000)))\n" + 
						"                ELSE ''\n" + 
						"            END) USING LATIN1)) AS agent\n" + 
						"FROM\n" + 
						"    msf_log a\n" + 
						"        JOIN\n" + 
						"    transports b ON a.id_transport = b.id_transport\n" + 
						"        JOIN\n" + 
						"    msf_states g ON a.id_msf_state = g.id_msf_state\n" + 
						"        JOIN\n" + 
						"    handsets h ON a.id_handset = h.id_handset\n" + 
						"        LEFT JOIN\n" + 
						"    staff_members i ON a.id_staff_member = i.id_staff_member\n" + 
						"WHERE\n" + 
						"    a.id_transport = ?\n" + 
						"ORDER BY agent;\n" + 
						"");
				ps.setInt(1, idEvent);
				r = ps.executeQuery();
				List<String> agents = new ArrayList<String>();
				while (r.next()) {
					agents.add(r.getString("agent"));
				}
				return agents.isEmpty() ? "Transporte solicitado mas não alocado" : agents.toString().replaceAll("\\[|\\]", "");
			} catch (Exception e) {
				LOG.error(Tools.stripObject(ps), e);
				return "Falha na leitura de agentes de transporte";
			} finally {
				DbUtils.closeQuietly(con, ps, r);
			}
		}

		public void terminate() {running = false;}
	}

	private EventTimer timer;
	private Thread thread;
	private List<Transport> eventList = new ArrayList<Transport>();
	
	private static TransportsDaemon instance;
	public static TransportsDaemon getInstance() { return instance; }
	public static boolean createInstance() {
		if (instance != null)
			return false;
		instance = new TransportsDaemon();
		return true;
	}

	public static void shutdown() {
		if (instance == null)
			return;
		try {
			instance.timer.terminate();
			instance.thread.join();
			LOG.info("TransportTimer thread stopped");
		} catch (InterruptedException e) {
			LOG.error("Shutdown", e);
		}
	}

	private TransportsDaemon() {
		restorePending();
		timer = new EventTimer();
		thread = new Thread(timer);
		thread.setDaemon(true);
		thread.setName("TransportTimer");
		thread.start();
	}	
	
	private void restorePending() {
		Connection con = null;		
		PreparedStatement ps = null;
		ResultSet r = null;
		PreparedStatement ps2 = null;
		ResultSet r2 = null;
		try {
			con = Tools.getCon();
			ps = con.prepareStatement("SELECT * FROM transports WHERE t4 IS NULL");
			LOG.debug(Tools.stripObject(ps));
			r = ps.executeQuery();
			while (r.next()) {
				if (r.getLong("t1") != 0 && r.getInt("id_staff_group") == 0) {
					LOG.warn("RESTORE: SKIPPING ZOMBIE TRANSPORT ID [{}]", r.getInt("id_transport"));
					continue;
				}
				Transport event = new Transport(this);
				event.setIdEvent(r.getInt("id_transport"));
				event.setT0(r.getLong("t0"));
				event.setT0EventData(r.getString("t0_event_data"));
				event.setT0EventSource(EventSources.fromId(r.getInt("t0_event_source")));
				event.bed0 = InterfacesDaemon.getInstance().getBed(r.getInt("id_bed0"));
				event.bed1 = InterfacesDaemon.getInstance().getBed(r.getInt("id_bed1"));
				event.bed0Text = Tools.getDefaultLocation(event.bed0);
				event.bed1Text = Tools.getDefaultLocation(event.bed1);
				event.transportRequest = new TransportRequest();
				event.transportRequest.setBedId0(r.getInt("id_bed0"));
				event.transportRequest.setBedId1(r.getInt("id_bed1"));
				event.transportRequest.setPrecaution(r.getString("precaution"));
				if (r.getInt("min_members") != 0) {
					event.transportRequest.setNumTransporters(r.getInt("min_members"));
				}
				event.transportRequest.setPatientBirthDate(r.getString("patient_birthdate"));
				event.transportRequest.setPatientId(r.getString("id_patient"));
				event.transportRequest.setPatientName(r.getString("patient_name"));
				event.transportRequest.setPatientSocialName(r.getString("patient_social_name"));
				event.transportRequest.setPriority(r.getInt("priority"));
				event.transportRequest.setRemark(r.getString("remark"));
				event.transportRequest.setRequesterName(r.getString("requester_name"));
				if (r.getInt("id_staff_group") != 0) {
					event.transportRequest.setStaffGroupId(r.getInt("id_staff_group"));
				}
				event.transportRequest.setTransportReasonId(r.getInt("id_transport_reason"));
				event.transportRequest.setTransportTypeId(r.getInt("id_transport_type"));
				
				Integer surgeryId = (Integer) r.getObject("id_surgery");
				event.transportRequest.setSurgeryId(surgeryId);
				
				ps2 = con.prepareStatement("SELECT transport_type FROM transport_types WHERE id_transport_type=?");
				ps2.setInt(1, event.transportRequest.getTransportTypeId());
				LOG.debug(Tools.stripObject(ps2));
				r2 = ps2.executeQuery();
				r2.next();
				event.setTransportType(r2.getString("transport_type"));
				r2.close();
				ps2.close();
				
				ps2 = con.prepareStatement("SELECT transport_reason FROM transport_reasons WHERE id_transport_reason=?");
				ps2.setInt(1, event.transportRequest.getTransportReasonId());
				LOG.debug(Tools.stripObject(ps2));
				r2 = ps2.executeQuery();
				r2.next();
				event.setTransportReason(r2.getString("transport_reason"));
				r2.close();
				ps2.close();
				
				Long t;
				t = (Long) r.getObject("t1");
				if (t != null) {
					event.setT1(t);
					event.setT1EventSource(EventSources.fromId(r.getInt("t1_event_source")));
					event.setT1EventData(r.getString("t1_event_data"));
				}
				t = (Long) r.getObject("t2");
				if (t != null) {
					event.setT2(t);
					event.setT2EventSource(EventSources.fromId(r.getInt("t2_event_source")));
					event.setT2EventData(r.getString("t2_event_data"));
				}
				t = (Long) r.getObject("t3");
				if (t != null) {
					event.setT3(t);
					event.setT3EventSource(EventSources.fromId(r.getInt("t3_event_source")));
					event.setT3EventData(r.getString("t3_event_data"));
				}
				
				Gson gson = new Gson();
				event.setSetup(gson.fromJson(Config.get("transport.setup"), HandsetTaskAction.class));
				if (event.transportRequest.getStaffGroupId() != null) {
					event.getSetup().setGroupId(event.transportRequest.getStaffGroupId());
				}
				if (event.transportRequest.getNumTransporters() != null) {
					event.getSetup().setMinMembers(event.transportRequest.getNumTransporters());
				}
				event.setRestored(true);
				if (!event.getTransportRequest().isPending()) {
					event.setHandsetTask(HandsetTaskManager.getInstance().addEvent(event, event.getSetup(), this));
				}
				
				// adicionar novo evento
				LOG.info("RESTORE: Adding event [{}]", event);
				eventList.add(event);
				LOG.info("RESTORE: Event count [{}]", eventList.size());				
			}
		} catch (Exception e) {
			LOG.error("restorePending", e);
		} finally {
			DbUtils.closeQuietly(con, ps, r);
			DbUtils.closeQuietly(null, ps2, r2);
		}
	}
	
	public List<BaseModel> toModelList(String requester) {
		synchronized(eventList) {
			List<BaseModel> list = new ArrayList<BaseModel>();
			long now = System.currentTimeMillis();
			for (Transport e : eventList) {
				if (requester != null && !e.getT0EventData().equals(requester)) continue;
				
				BaseModel m = new BaseModel();
				m.set("patient_id", e.getTransportRequest().getPatientId());
				m.set("patient_name", e.getTransportRequest().getPatientName());
				m.set("patient_social_name", e.getTransportRequest().getPatientSocialName());
				m.set("patient_birthdate", e.getTransportRequest().getPatientBirthDate());
				m.set("requester_name", e.getTransportRequest().getRequesterName());
				m.set("reason", e.getTransportReason());
				m.set("type", e.getTransportType());
				m.set("reason_id", e.getTransportRequest().getTransportReasonId());
				m.set("type_id", e.getTransportRequest().getTransportTypeId());
				m.set("priority", e.getTransportRequest().getPriority());
				m.set("num_agents", e.getTransportRequest().getNumTransporters());
				m.set("precaution", e.getTransportRequest().getPrecaution());
				m.set("remark", e.getTransportRequest().getRemark());
				m.set("bed0_id", e.getTransportRequest().getBedId0());
				m.set("bed1_id", e.getTransportRequest().getBedId1());
				m.set("bed0", e.getBed0Text());				
				m.set("bed1", e.getBed1Text());
				m.set("t0", e.getT0());
				m.set("t0_event_source", e.getT0EventSource().desc);
				m.set("t0_event_data", e.getT0EventData());
				m.set("t1_event_source", e.getT1EventSource() != null ? e.getT1EventSource().desc : null);
				m.set("t1_event_data", e.getT1EventData());
				m.set("t2_event_source", e.getT2EventSource() != null ? e.getT2EventSource().desc : null);
				m.set("t2_event_data", e.getT2EventData());
				m.set("t3_event_source", e.getT3EventSource() != null ? e.getT3EventSource().desc : null);
				m.set("t3_event_data", e.getT3EventData());
				m.set("t4_event_source", e.getT4EventSource() != null ? e.getT4EventSource().desc : null);
				m.set("t4_event_data", e.getT4EventData());
				m.set("id_event", e.getIdEvent());
				m.set("event_date", SDF.format(new Date(e.t0)));
				m.set("elapsed_t0", Tools.formatElapsedTime(Math.abs(now - e.getT0())));
				m.set("id_surgery", e.getTransportRequest().getSurgeryId());
				if (e.getT1() == null) {
					m.set("elapsed_t1", Tools.formatElapsedTime(Math.abs(now - e.getT0())));
					m.set("elapsed_t2", "");
					m.set("elapsed_t3", "");
					m.set("elapsed_t4", "");
				} else {
					m.set("elapsed_t1", Tools.formatElapsedTime(Math.abs(e.getT1() - e.getT0())));
					if (e.getT2() == null) {
						m.set("elapsed_t2", Tools.formatElapsedTime(now - e.getT1()));
						m.set("elapsed_t3", "");
						m.set("elapsed_t4", "");
					} else {
						m.set("elapsed_t2", Tools.formatElapsedTime(e.getT2() - e.getT1()));
						if (e.getT3() == null) {
							m.set("elapsed_t3", Tools.formatElapsedTime(now - e.getT2()));
							m.set("elapsed_t4", "");
						} else {
							m.set("elapsed_t3", Tools.formatElapsedTime(e.getT3() - e.getT2()));
							m.set("elapsed_t4", Tools.formatElapsedTime(now - e.getT3()));
						}
					}
				}
				
				if (e.getHandsetTask() == null) {
					m.set("rrt_event", null);
				} else {
					m.set("rrt_event", e.getHandsetTask().toModel());
				}
				m.set("last_error", e.getLastError());
				m.set("cancel_reason", e.getCancelReason());
				m.set("mode", e.getSetup() == null ? null : e.getSetup().getCallMode().ordinal());
				list.add(m);
			}
			Collections.sort(list, transportSort);
			return list;
		}
	}

	private Transport findByPatientId(String id, Integer transportId) {
		for (Transport e : eventList) {
			if (e.getTransportRequest().getPatientId().equals(id)) {
				if (!Objects.equals(Integer.valueOf(e.getIdEvent()), transportId)) return e;
			}
		}
		return null;
	}

	private Transport findById(int id) {
		for (Transport e : eventList) {
			if (e.getIdEvent()== id) return e;
		}
		return null;
	}

	private Transport findByRrtEvent(HandsetTask rrt) {
		for (Transport e : eventList) {
			if (e.getHandsetTask() != null && e.getHandsetTask().equals(rrt))
				return e;
		}
		return null;
	}

	private int createTempGroup(Transport transport) throws MetaException {
		Connection con = Tools.getCon();
		PreparedStatement ps = null;
		ResultSet r = null;
		try {
			String groupName = "TRANSPORTE[" + transport.getIdEvent() + "]";
			ps = con.prepareStatement("DELETE FROM staff_groups WHERE staff_group=?");
			ps.setString(1, groupName);
			LOG.debug(Tools.stripObject(ps));		
			ps.executeUpdate();
			ps.close();			
			
			ps = con.prepareStatement("INSERT INTO staff_groups (staff_group, id_staff_group_type) VALUES (?,?)", Statement.RETURN_GENERATED_KEYS);
			ps.setString(1, groupName);
			ps.setInt(2, StaffGroupTypes.TRANSPORT.ordinal());
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
			r = ps.getGeneratedKeys();
			r.next();
			int staffGroupId = r.getInt(1);
			ps.close();
			r.close();
			
			ps = con.prepareStatement("INSERT INTO staff_member_groups (id_staff_group, id_staff_member) VALUES (?,?)");
			for (int staffMemberId : transport.getTransportRequest().getAgentList()) {
				ps.setInt(1, staffGroupId);
				ps.setInt(2, staffMemberId);
				LOG.debug(Tools.stripObject(ps));
				ps.addBatch();
			}
			ps.executeBatch();			
			return staffGroupId;			
		} catch (Exception e) {
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
		
	}

	private void processRrtAction(HandsetTaskAction setup, Transport event) throws MetaException {
		TransportRequest request = event.getTransportRequest();
		try {
			
			if (request.getStaffGroupId() != null) {
				setup.setGroupId(request.getStaffGroupId());
				setup.setMinMembers(request.getNumTransporters());
			} else if (request.getAgentList().isEmpty()){
				throw new MetaException("Grupo de transporte não definido");			
			} else {
				setup.setGroupId(createTempGroup(event));
				setup.setMinMembers(request.getAgentList().size());
			}
			setup.setName("TRANSPORTE"); // FIXME: Parametrizar
			setup.setPriority(event.getTransportRequest().getPriority());
//			try {
//				 setup.getSupervisor().setMaxFinish(InterfacesDaemon.getInstance().getBed(request.getBedId0()).getTransportMaxTime() * 60);
//			} catch (Exception e) {
//				LOG.error("setMaxFinishSecs", e);
//			}			
			event.setSetup(setup);		
		} catch (Exception e) {
			LOG.error("processRrtAction", e);
			throw new MetaException(e.getMessage());
		} 
	}

	private void removeEvent(Transport t) {
		LOG.info("{}: Finished", t);
		closeEvent(t);
		eventList.remove(t);
		runScript(TaskSteps.FINISH, t);
		try { HandsetTaskManager.getInstance().removeEvent(t.getHandsetTask().getIdEvent()); } catch (Exception ee) {}
		LOG.info("Event count: {}", eventList.size());
	}

	public int requestTransport(Integer transportId, HandsetTaskAction setup, TransportRequest request, EventSources source, String data) throws MetaException {
		synchronized(eventList) {
			Transport event = findByPatientId(request.getPatientId(), transportId);
			if (event != null) {
				LOG.warn("[{}] Duplicated patient ID", request.getPatientId());
				throw new MetaException("Já existe uma solicitação de transporte para este número de atendimento");
			} else if (transportId == null) {				
				event = createEvent(request, source, data);
				LOG.info("[{}]: Created", event);
				eventList.add(event);
				LOG.info("Event count: {}", eventList.size());
			} else {
				event = findById(transportId);
				if (event == null) {
					throw new MetaException("Transporte já finalizado");
				}
				event.setTransportRequest(request);
				LOG.info("[{}]: Updated", event);
			}
			if (request.isPending()) {
				try {
					int autoAllocateGroupId = Integer.parseInt(Config.get("transport.autoAllocateGroupId"));
					boolean autoAllocateEnabled = Boolean.parseBoolean(Config.get("transport.autoAllocateEnabled"));
					if (autoAllocateGroupId != 0 && autoAllocateEnabled) {
						request.setStaffGroupId(autoAllocateGroupId);
						if (request.getNumTransporters() == null) {
							request.setNumTransporters(1);
						}
					}
				} catch (Exception e) {
					LOG.error("requestTransport", e);
				}
			} 
			if (!request.isPending()) {			
				processRrtAction(setup, event);
				if (!event.isScheduled()) {
					event.setT1(System.currentTimeMillis());
					event.setT1EventSource(source);
					event.setT1EventData(data);
					updateEvent(event);
					LOG.info("[{}] Allocated", event);
				}
			}
			return event == null ? null : event.getIdEvent();
		}		
	}

	public void resetTransport(int id) throws MetaException {
		Transport event = findById(id);
		if (event == null) throw new MetaException("Transporte já finalizado");
		if (event.getHandsetTask() == null) throw new MetaException("Transporte já finalizado");
		updateEvent(event);
		LOG.info("[{}] Reseted", event);
		HandsetTaskManager.getInstance().resetTransport(event.getHandsetTask().getIdEvent());		
	}

	public void modifyTransport(int id, TransportRequest request, HandsetTaskAction hta) throws MetaException {
		Transport event = null;
		Connection con = Tools.getConnection();
		PreparedStatement ps = null;
		ResultSet r = null;
		
		synchronized(eventList) {
			event = findById(id);
			if (event == null) throw new MetaException("Transporte já finalizado");
			if (event.getHandsetTask() == null) throw new MetaException("Transporte já finalizado");
			
			try {
				event.transportRequest = request;
				event.bed0 = InterfacesDaemon.getInstance().getBed(request.getBedId0());
				event.bed1 = InterfacesDaemon.getInstance().getBed(request.getBedId1());
				event.bed0Text = Tools.getDefaultLocation(event.bed0);
				event.bed1Text = Tools.getDefaultLocation(event.bed1);
				
				ps = con.prepareStatement("UPDATE transports SET "
						+ "id_transport_type=?, id_transport_reason=?, "
						+ "id_patient=?, patient_name=?, patient_social_name=?, requester_name=?, "
						+ "patient_birthdate=?, priority=?, precaution=?,"
						+ "id_bed0=?, id_bed1=?, remark=? WHERE id_transport=?");
				int i = 1;
				ps.setInt(i++, event.getTransportRequest().getTransportTypeId());
				ps.setInt(i++, event.getTransportRequest().getTransportReasonId());
				ps.setString(i++, event.getTransportRequest().getPatientId());
				ps.setString(i++, event.getTransportRequest().getPatientName());
				ps.setString(i++, event.getTransportRequest().getPatientSocialName());
				ps.setString(i++, event.getTransportRequest().getRequesterName());
				SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
				java.sql.Date d = null;
				try { d = new java.sql.Date(sdf.parse(event.getTransportRequest().getPatientBirthDate()).getTime()); } catch (Exception e) { }
				ps.setDate(i++, d, sdf.getCalendar());
				ps.setInt(i++, event.getTransportRequest().getPriority());
				ps.setString(i++, event.getTransportRequest().getPrecaution());
				ps.setInt(i++, event.getTransportRequest().getBedId0());
				ps.setInt(i++, event.getTransportRequest().getBedId1());
				ps.setString(i++, event.getTransportRequest().getRemark());
				ps.setInt(i++, event.getIdEvent());
				LOG.debug(Tools.stripObject(ps));
				ps.executeUpdate();
				ps.close();
				
				ps = con.prepareStatement("SELECT transport_type FROM transport_types WHERE id_transport_type=?");
				ps.setInt(1, request.getTransportTypeId());
				LOG.debug(Tools.stripObject(ps));
				r = ps.executeQuery();
				if (!r.next()) {
					LOG.error("{}: Transport type [{}] not found", event, request.getTransportTypeId());
					throw new MetaException("Tipo de transporte não encontrado");
				}
				String transportType = r.getString("transport_type");
				event.setTransportType(transportType);
				r.close();
				ps.close();
				
				ps = con.prepareStatement("SELECT transport_reason FROM transport_reasons WHERE id_transport_reason=?");
				ps.setInt(1, request.getTransportReasonId());
				LOG.debug(Tools.stripObject(ps));
				r = ps.executeQuery();
				if (!r.next()) {
					LOG.error("{}: Transport reason [{}] not found", event, request.getTransportReasonId());
					throw new MetaException("Motivo de transporte não encontrado");
				}
				String transportReason = r.getString("transport_reason");
				event.setTransportReason(transportReason);
				ps.close();
				r.close();
				
				processRrtAction(hta, event);											
			} catch (Exception e) {
				LOG.error("", e);
				throw new MetaException(e.getMessage());
			} finally {
				DbUtils.closeQuietly(con, ps, r);	
			}								
		}
		if (event != null) {
			HandsetTaskManager.getInstance().modifyTransport(event.getHandsetTask().getIdEvent(), event, hta);
			event.t2 = null;
			event.setT2EventData(null);
			event.setT2EventSource(null);			
			event.t3 = null;
			event.setT3EventData(null);
			event.setT3EventSource(null);			
			event.t4 = null;
			event.setT4EventData(null);
			event.setT4EventSource(null);			
			updateEvent(event);
		}
	}	

	private Transport createEvent(TransportRequest request, EventSources source, String data) throws MetaException {
		Transport event = new Transport(this, request, source, data);
		
		if (request.getT0IsoDate() != null) {
			long t0 = DateUtils.getEpochFromIsoString(request.getT0IsoDate());
			if (System.currentTimeMillis() > t0) throw new MetaException("O agendamento é anterior à hora atual do sistema");
			event.setT0(t0);
			event.setScheduled(true);
		}
		
		Connection con = Tools.getConnection();
		PreparedStatement ps = null;
		ResultSet r = null;

		try {			
			ps = con.prepareStatement("INSERT INTO transports "
					+ "(id_surgery, id_transport_type, id_transport_reason, id_patient, patient_name, patient_social_name,"
					+ "requester_name, patient_birthdate, priority, precaution,"
					+ "id_bed0, id_bed1, remark, t0_event_source, t0_event_data, t0) "
					+ "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)", Statement.RETURN_GENERATED_KEYS);
			int i = 1;
			ps.setObject(i++, event.getTransportRequest().getSurgeryId());
			ps.setInt(i++, event.getTransportRequest().getTransportTypeId());
			ps.setInt(i++, event.getTransportRequest().getTransportReasonId());
			ps.setString(i++, event.getTransportRequest().getPatientId());
			ps.setString(i++, event.getTransportRequest().getPatientName());
			ps.setString(i++, event.getTransportRequest().getPatientSocialName());
			ps.setString(i++, event.getTransportRequest().getRequesterName());
			SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
			java.sql.Date d = null;
			try {
				d = new java.sql.Date(sdf.parse(event.getTransportRequest().getPatientBirthDate()).getTime());
			} catch (Exception e) {
			}
			ps.setDate(i++, d, sdf.getCalendar());
			ps.setInt(i++, event.getTransportRequest().getPriority());
			ps.setString(i++, event.getTransportRequest().getPrecaution());
			ps.setInt(i++, event.getTransportRequest().getBedId0());
			ps.setInt(i++, event.getTransportRequest().getBedId1());
			ps.setString(i++, event.getTransportRequest().getRemark());
			ps.setInt(i++, event.getT0EventSource().id);
			ps.setString(i++, event.getT0EventData());
			ps.setLong(i++, event.getT0());
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
			r = ps.getGeneratedKeys();
			r.next();
			event.setIdEvent(r.getInt(1));						
			ps.close();
			r.close();
			
			if ("false".equals(Config.get("transport.requireHisId"))) {
				event.getTransportRequest().setPatientId(event.getIdEvent()+"");
				updateEvent(event);
			}
			
			ps = con.prepareStatement("SELECT transport_type FROM transport_types WHERE id_transport_type=?");
			ps.setInt(1, request.getTransportTypeId());
			LOG.debug(Tools.stripObject(ps));
			r = ps.executeQuery();
			if (!r.next()) {
				LOG.error("{}: Transport type [{}] not found", event, request.getTransportTypeId());
				throw new MetaException("Tipo de transporte não encontrado");
			}
			String transportType = r.getString("transport_type");
			event.setTransportType(transportType);
			r.close();
			ps.close();
			
			ps = con.prepareStatement("SELECT transport_reason FROM transport_reasons WHERE id_transport_reason=?");
			ps.setInt(1, request.getTransportReasonId());
			LOG.debug(Tools.stripObject(ps));
			r = ps.executeQuery();
			if (!r.next()) {
				LOG.error("{}: Transport reason [{}] not found", event, request.getTransportReasonId());
				throw new MetaException("Motivo de transporte não encontrado");
			}
			String transportReason = r.getString("transport_reason");
			event.setTransportReason(transportReason);

			return event;
		} catch (Exception e) {
			LOG.error("", e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, ps, r);	
		}						
	}

	private void updateEvent(Transport event) {
		Connection con = Tools.getConnection();
		PreparedStatement ps = null;
		ResultSet r = null;	

		try {
			String q = "UPDATE transports SET "
					+ "id_patient=?, "
					+ "t1=?, t1_event_source=?, t1_event_data=?, "
					+ "t2=?, t2_event_source=?, t2_event_data=?,"
					+ "t3=?, t3_event_source=?, t3_event_data=?, "
					+ "t4=?, t4_event_source=?, t4_event_data=?, "
					+ "id_staff_group=?, min_members=?,"
					+ "cancel_reason=? "
					+ "WHERE id_transport=?";					
			ps = con.prepareStatement(q);
			int i = 1;
			ps.setString(i++, event.getTransportRequest().getPatientId());
			ps.setObject(i++, (Long) event.getT1());
			ps.setObject(i++, event.getT1EventSource() == null ? null : event.getT1EventSource().id);
			ps.setString(i++, event.getT1EventData());
			ps.setObject(i++, (Long) event.getT2());
			ps.setObject(i++, event.getT2EventSource() == null ? null : event.getT2EventSource().id);
			ps.setString(i++, event.getT2EventData());
			ps.setObject(i++, (Long) event.getT3());
			ps.setObject(i++, event.getT3EventSource() == null ? null : event.getT3EventSource().id);
			ps.setString(i++, event.getT3EventData());
			ps.setObject(i++, (Long) event.getT4());
			ps.setObject(i++, event.getT4EventSource() == null ? null : event.getT4EventSource().id);
			ps.setString(i++, event.getT4EventData());
			ps.setObject(i++, event.getSetup() == null ? null : (event.getSetup().getGroupId() == 0 ? null : event.getSetup().getGroupId()));
			ps.setObject(i++, event.getSetup() == null ? null : event.getSetup().getMinMembers());
			ps.setString(i++, event.getCancelReason());
			ps.setInt(i++, event.getIdEvent());
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
		} catch (Exception e) {
			LOG.error("", e);
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}						
	}

	private void closeEvent(Transport event) {
		Connection con = Tools.getConnection();
		PreparedStatement ps = null;
		ResultSet r = null;	

		try {
			String q = "UPDATE transports SET "
					+ "allocation_time=(((t1-t0)/1000) DIV 1),"
					+ "accept_time=(((t2-t1)/1000) DIV 1),"
					+ "response_time=(((t3-t2)/1000) DIV 1),"
					+ "activity_time=(((t4-t3)/1000) DIV 1),"
					+ "total_time=(((t4-t0)/1000) DIV 1) "
					+ "WHERE id_transport=?";					
			ps = con.prepareStatement(q);
			ps.setInt(1, event.getIdEvent());
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
			ps.close();
			
			ps = con.prepareStatement("DELETE FROM staff_groups WHERE staff_group=?");
			ps.setString(1, String.format("TRANSPORTE[%d]", event.getIdEvent()));
			LOG.debug(Tools.stripObject(ps));
			if (ps.executeUpdate() > 0) {
				HandsetTaskManager.getInstance().reloadHandsets();
			}
		} catch (Exception e) {
			LOG.error("", e);
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}						
	}
	
	public boolean handsetCancelTransport(Integer id, String address, String reason) throws MetaException {
		synchronized(eventList) {
			Transport event = findById(id);
			if (event == null) {
				return false;
			}

			event.setT4(System.currentTimeMillis());
			event.setT4EventSource(EventSources.SL);
			event.setT4EventData(address);
			event.setCancelReason(reason);
			updateEvent(event);
			removeEvent(event);
			return true;
		}
	}	
	
	public void cancelTransport(Integer id, String login, String reason) throws MetaException {
		synchronized(eventList) {
			Transport event = findById(id);
			if (event == null) {
				throw new MetaException("Transporte já finalizado");
			}

			event.setT4(System.currentTimeMillis());
			event.setT4EventSource(login == null ? EventSources.SYS : EventSources.WEB);
			event.setT4EventData(login);
			event.setCancelReason(reason);
			updateEvent(event);
			removeEvent(event);			
		}
	}	
	
	public void finishTransport(Integer id, String login) throws MetaException {
		synchronized(eventList) {
			Transport event = findById(id);
			if (event == null) {
				throw new MetaException("Transporte já finalizado");
			}
			event.setT4(System.currentTimeMillis());
			event.setT4EventSource(EventSources.WEB);
			event.setT4EventData(login);
			updateEvent(event);
			removeEvent(event);
		}
	}

	private void runScript(TaskSteps step, Transport t) {
		Gson gson = new Gson();
		Map<TaskSteps, String> scripts = gson.fromJson(Config.get("transport.scripts"), new TypeToken<Map<TaskSteps, String>>(){}.getType());
		String code = scripts.get(step);
		if (code == null) return;
		String name = String.format("[TRANSPORT:%s:%s]", t.getTransportRequest().getPatientId(), step);
		
		Context cx = Context.enter();
		try {
			// Set version to JavaScript1.2 so that we get object-literal style
			// printing instead of "[object Object]"
			cx.setLanguageVersion(Context.VERSION_1_2);

			// Initialize the standard objects (Object, Function, etc.)
			// This must be done before scripts can be executed.
			ScriptableObject scope = new ImporterTopLevel(cx); //cx.initStandardObjects();
			scope.defineFunctionProperties( new String[] {"defineClass"}, Global.class, ScriptableObject.DONTENUM);
			ScriptableObject.putConstProperty(scope, "SC", SurgicalCenterDaemon.getInstance());
			ScriptableObject.putConstProperty(scope, "IFACES", InterfacesDaemon.getInstance());
			ScriptableObject.putConstProperty(scope, "EVENTS", EventsDaemon.getInstance());
			ScriptableObject.putConstProperty(scope, "TRANSPORTS", this);
			ScriptableObject.putConstProperty(scope, "TRANSPORT", t);
			ScriptableObject.putConstProperty(scope, "LOG", LOG);
			ScriptableObject.putConstProperty(scope, "HTM", HandsetTaskManager.getInstance());
			ScriptableObject.putConstProperty(scope, "SL", Spectralink.getInstance());
			ScriptableObject.putConstProperty(scope, "TAP", TapDaemon.getInstance());
			ScriptableObject.putConstProperty(scope, "FS", FreeSwitchController.getInstance());
			
			LOG.trace("[{}]: {}", name, code);
			Object result = null;
			try {
				cx.evaluateString(scope, Config.get("script.global"), "GLOBALS", 1, null);
				result = cx.evaluateString(scope, code, name, 1, null);
				LOG.info("[{}] returned: {}", name, result);
			} catch (Exception e) {
				LOG.error("[" + result + "]", e);
			}
		} catch (Exception e) {
			LOG.error(name, e);
		} finally {
			Context.exit();
		}		
	}
	
	public boolean isActive(Integer transportId) {
		try {
			if (transportId == null) return false;
			return findById(transportId) != null;
		} catch (Exception e) {
			LOG.error("isActive", e);
			return false;
		}
	}

	@Override
	public void response(HandsetTaskNotification notification) {
		LOG.debug("[{}]] Handset response: [{}:0x{}]", notification.task.getUser(), 
				notification.address, Integer.toHexString(notification.response));
		rrtCb.add(notification);
	}
}
