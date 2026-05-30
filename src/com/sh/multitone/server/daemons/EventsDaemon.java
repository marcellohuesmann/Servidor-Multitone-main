package com.sh.multitone.server.daemons;

import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.extjs.gxt.ui.client.data.BaseModel;
import com.google.gson.Gson;
import com.mycila.xmltool.XMLDoc;
import com.mycila.xmltool.XMLTag;
import com.sh.multitone.server.BackendServiceImpl;
import com.sh.multitone.server.SystemBootstrap;
import com.sh.multitone.server.actions.TaskController;
import com.sh.multitone.server.actions.TaskController.TaskControllerListener;
import com.sh.multitone.server.actions.TaskController.TaskStepChangeNotification;
import com.sh.multitone.server.freeswitch.EslPool.EslClient;
import com.sh.multitone.server.handset.HandsetTask;
import com.sh.multitone.server.handset.HandsetTaskManager;
import com.sh.multitone.server.interfaces.mv.SoulReceiverImpl;
import com.sh.multitone.server.spectralink.manager.SpectralinkHandsetTask;
import com.sh.multitone.server.surgery.SurgicalCenterDaemon;
import com.sh.multitone.server.util.AlarmEmail;
import com.sh.multitone.server.util.Config;
import com.sh.multitone.server.util.DbUtils;
import com.sh.multitone.server.util.Tools;
import com.sh.multitone.shared.Alarm.AlarmTypes;
import com.sh.multitone.shared.Attendance;
import com.sh.multitone.shared.Bed;
import com.sh.multitone.shared.Card;
import com.sh.multitone.shared.Card.ExitReasons;
import com.sh.multitone.shared.EventType;
import com.sh.multitone.shared.EventType.EventSources;
import com.sh.multitone.shared.EventType.ServiceEvents;
import com.sh.multitone.shared.MetaException;
import com.sh.multitone.shared.MvIntegration;
import com.sh.multitone.shared.MvIntegration.IntegrationCommandTypes;
import com.sh.multitone.shared.MvIntegration.IntegrationStep;
import com.sh.multitone.shared.MvIntegration.IntegrationTypes;
import com.sh.multitone.shared.MvIntegration.MvCleaningTypes;
import com.sh.multitone.shared.MvIntegration.MvStatusTypes;
import com.sh.multitone.shared.MvIntegration.Operation;
import com.sh.multitone.shared.Reader;
import com.sh.multitone.shared.Surgery;
import com.sh.multitone.shared.task.Task;
import com.sh.multitone.shared.task.Task.RaulandCancelModes;
import com.sh.multitone.shared.task.Task.TaskSteps;

public class EventsDaemon implements TaskControllerListener {
	private static final Logger LOG = LoggerFactory.getLogger(EventsDaemon.class.getName());
	private static final SimpleDateFormat SDF = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss");  
	
	public class EventItem {		
		private EventSources t0EventSource;
		private String t0EventData;
		private EventSources t1EventSource;
		private String t1EventData;
		private EventSources t2EventSource;
		private String t2EventData;
		private EventSources t3EventSource;
		private String t3EventData;
		private int idEvent;
		private EventType eventType;
		private Bed bed;
		private boolean tapActive;
		private long t0;
		private Long t1;
		private Long t2;
		private Long t3;
		private String cancelReason;
		private boolean started = false;
		private List<Attendance> attendances = new ArrayList<Attendance>();
		private Reader reader;
		private boolean restored;
		private Integer surgeryId;
		private String remarks;
		private transient Object userData;
		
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
		public void setIdEvent(Integer i) {idEvent = i;}
		public Integer getIdEvent() {return idEvent;}
		public void setEventType(EventType e) {eventType = e;}
		public EventType getEventType() {return eventType;}
		public void setBed(Bed b) {bed = b;}
		public Bed getBed() {return bed;}
		public void setTapActive(boolean b) {tapActive = b;}
		public Boolean getTapActive() {return tapActive;}
		public void setT0(long l) {t0 = l;}
		public Long getT0() {return t0;}
		public void setT1(long l) {t1 = l;}
		public Long getT1() {return t1;}
		public void setT2(long l) {t2 = l;}
		public Long getT2() {return t2;}
		public void setT3(long l) {t3 = l;}
		public Long getT3() {return t3;}	
		public void setCancelReason(String reason) { cancelReason = reason; }
		public String getCancelReason() { return cancelReason; }
		public List<Attendance> getAttendances() { return attendances; }
		public void setReader(Reader r) { reader = r; }		
		public Reader getReader() { return reader; }
		public void setSurgeryId(Integer surgeryId) { this.surgeryId = surgeryId; }
		public Integer getSurgeryId() { return surgeryId; }
		public boolean isStarted() { return started; }
		public void setStarted(boolean started) { this.started = started; }
		public boolean isRestored() { return restored; }
		public void setRestored(boolean restored) { this.restored = restored; }
		public Object getUserData() { return userData; }
		public void setUserData(Object userData) { this.userData = userData; }
		
		public BaseModel toModel() {
			long now = System.currentTimeMillis();
			BaseModel m = new BaseModel();			
			m.set("reftime", System.currentTimeMillis());
			m.set("t0", t0);
			m.set("t1", t1);
			m.set("t2", t2);
			m.set("t3", t3);
			
			m.set("t0_event_source", getT0EventSource().desc);
			m.set("t0_event_data", getT0EventData());
			m.set("t1_event_source", getT1EventSource() != null ? getT1EventSource().desc : null);
			m.set("t1_event_data", getT1EventData());
			m.set("t2_event_source", getT2EventSource() != null ? getT2EventSource().desc : null);
			m.set("t2_event_data", getT2EventData());
			m.set("t3_event_source", getT3EventSource() != null ? getT3EventSource().desc : null);
			m.set("t3_event_data", getT3EventData());
			m.set("id_event", getIdEvent());
			m.set("event_date", SDF.format(new Date(t0)));
			m.set("event_type", getEventType());
			m.set("bed", getBed());
			m.set("tap_active", getTapActive());
			m.set("elapsed_t0", Tools.formatElapsedTime(now - getT0()));
			// FIXME: this in reality is the elapsed time in milliseconds
			// used by the desktop client
			m.set("elapsed_t2_ms", now - getT0());
			if (getT1() == null) {
				m.set("elapsed_t1", Tools.formatElapsedTime(now - getT0()));
				m.set("elapsed_t2", "");
				m.set("elapsed_t3", "");
			} else {
				m.set("elapsed_t1", Tools.formatElapsedTime(getT1() - getT0()));
				if (getT2() == null) {
					m.set("elapsed_t2", Tools.formatElapsedTime(now - getT1()));
					m.set("elapsed_t3", "");
				} else {
					m.set("elapsed_t2", Tools.formatElapsedTime(getT2() - getT1()));
					if (getT3() == null) {
						m.set("elapsed_t3", Tools.formatElapsedTime(now - getT2()));
					} else {
						m.set("elapsed_t3", Tools.formatElapsedTime(getT3() - getT2()));
					}
				}
			}
			TaskController tc = tcMap.get(this);
			if (tc == null) {
				m.set("handset_tasks", null);
			} else {
				m.set("handset_tasks", tc.getHandsetTaskModels());
			}
			m.set("reader", getReader());
			m.set("attendances", getAttendances());
			if (getReader() != null) {
				for (Card c : getReader().getCards())
					c.setElapsedTime(Tools.formatElapsedTime(now - c.getTime()));		
			}
			m.set("location", Tools.getDefaultLocation(getBed()));
			m.set("id_surgery", surgeryId);
			
			MvIntegration mvi = bed.getMvIntegration();
			if (mvi == null) {
				m.set("id_mv", null);
				m.set("mv_status", null);
				m.set("operations", null);
			} else {
				m.set("id_mv", mvi.getMvId() == null ? mvi.getLastMvId() : mvi.getMvId());
				if (mvi.getStatus() == null) {
					m.set("mv_status", null);
				} else if (mvi.getStatus() == MvStatusTypes.L) {
					m.set("mv_status", String.format("%s (%s)", mvi.getStatus(), mvi.getCleaningStatus()));
				} else {
					m.set("mv_status", mvi.getStatus().name());
				}
				String operations = mvi.getOperations().toString();
				operations = operations.substring(1, operations.length()-1);
				m.set("operations", operations);
			}
			return m;
		}
		public void setRemarks(String remarks) {
			this.remarks = remarks;
			updateEvent(this);			
		}
		public String getRemarks() { return remarks; }

		@Override
		public String toString() {return getEventType() + "@" + getBed();}
	}

	private List<TaskStepChangeNotification> callBackList = new CopyOnWriteArrayList<TaskStepChangeNotification>();
	
	private class EventTimer implements Runnable {
		private boolean running = true;
		@Override
		public void run() {
			try {
				while(running) {
					synchronized(eventList) {
						
						try {
							processCancel();
							processTaskStepChange();						
							processTimeouts();						
							processTasks();
						} catch (Exception e) {
							LOG.error("EventTimer", e);
						}
						
					}
					Thread.sleep(100);
				}
			} catch (Exception e) {				
				LOG.error("EventTimer", e);
			}
		}

		private void processCancel() {
			for (DeferredCancel c : cancelList) {
				try { cancel(c.eventId, c.source, c.eventData, c.reason); } catch (MetaException e) { }
				cancelList.remove(c);
			}
		}

		private void processTasks() {
			long now = System.currentTimeMillis();
			// avoid java.util.ConcurrentModificationException with iterator:
			List<EventItem> eventsToProcess = new ArrayList<EventItem>();
			Iterator<EventItem> it = eventList.iterator();
			while (it.hasNext()) {
				EventItem e = it.next();
				if (e.started) continue;
				long elapsed = now - e.getT0(); 
				if (!e.t0EventSource.isRauland() || elapsed >= InterfacesDaemon.tapDelay) {
					LOG.info("{}: Processing tasks after {} ms", e, elapsed);								
					eventsToProcess.add(e);
				}
			}						
			for (EventItem e : eventsToProcess) {
				EventReporterDaemon.getInstance().addEventStarted(e.toModel());
				processTask(e);
				e.started = true;
			}
		}

		private void processTimeouts() {
			long now = System.currentTimeMillis();
			Iterator<EventItem> it = eventList.iterator();
			while (it.hasNext()) {
				EventItem e = it.next();
				long elapsed = now - e.getT0(); 
				if (e.started && e.eventType.getTimeout() != null && elapsed >= e.eventType.getTimeout() * 1000) {
					LOG.info("{}: Timeout after {} ms", e, elapsed);
					try { cancelEvent(e.getIdEvent(), EventSources.SYS, "TIMEOUT", "TIMEOUT"); } catch (MetaException ee) { }
					// avoid java.util.ConcurrentModificationException with iterator:
					break; 
				}
			}						
		}

		private void processTaskStepChange() {
			for (TaskStepChangeNotification cb : callBackList) {
				if (cb.newStep == TaskSteps.FINISH) {
					EventItem e = findByTaskController(cb.tc);
					if (e == null) {
						LOG.error("FINISH response for unknown task controller");
					} else if (e.getTapActive() == false || cb.tc.getTask().getRaulandMode() != RaulandCancelModes.WAIT_CANCEL) {
						LOG.info("{}: T3 has been set by [{}:{}]", e, cb.source, cb.data);
						EventType chainedEvent = getChainedEvent(e);
						finished(cb.source, cb.data, e, chainedEvent);
					} else if (e.getTapActive()) {
						LOG.info("{}: T3 has been set by [{}:{}] WAITING RAULAND CANCEL", e, cb.source, cb.data);
					}
				} else if (cb.newStep == TaskSteps.START) {
					EventItem e = findByTaskController(cb.tc);
					if (e == null) {
						LOG.error("START response for unknown task controller");
					} else if (e.getT2() == null) {
						LOG.info("{}: T2 has been set by [{}:{}]", e, cb.source, cb.data);				
						setT2(cb.source, cb.data, e.getEventType().getIdEventType(), e.getBed().getIdBed());
					}
				} else if (cb.newStep == TaskSteps.ACCEPT) {
					EventItem e = findByTaskController(cb.tc);
					if (e == null) {
						LOG.error("ACCEPT response for unknown task controller");
					} else if (e.getT1() == null) {
						LOG.info("{}: T1 has been set by [{}:{}]", e, cb.source, cb.data);				
						setT1(cb.source, cb.data, e.getEventType().getIdEventType(), e.getBed().getIdBed());
					}
				}
				
				// safe for this kind of list:
				callBackList.remove(cb); 
			}					
		}

		public void terminate() {running = false;}
	}

	private enum RaulandCallTypes {
		GENERATE, CANCEL, REGENERATE 
	}
	private class RaulandCall implements Callable<Void> {
		private boolean valid;
		private String error;
		private EventType e;
		private String debugUser = Config.get("readers.debugUser");
		private Bed bed;
		private int callTimeout = 3000;
		private RaulandCallTypes callType;
		
		public RaulandCall(Bed bed, RaulandCallTypes callType) {
			Integer eventId = null;
			try { eventId = Integer.parseInt(Config.get("readers.eventTypeId")); } catch (Exception e) {}
			if (eventId == null) return;
			e = InterfacesDaemon.getInstance().getEventById(eventId);
			if (e == null) {
				error = String.format("Evento não cadastrado {%d}", eventId);
				return;
			} else if (e.getR5kDtmf() == null || e.getR5kDtmf().isEmpty()) {
				error = String.format("Evento {%s} não possui DTMF Rauland cadastrado", e.getEventType());
				return;
			}
			if (bed.getR5Ext() == null || bed.getR5ExtRoom() == null || bed.getR5ExtWing() == null) {
				LOG.warn("[{}] Invalid Rauland SIP String", bed);
				error = String.format("[{}] Localidade não possui endereço SIP Rauland válido", bed);
				return;
			}
			
			this.bed = bed;
			try {callTimeout = Integer.parseInt(Config.get("reader.callTimeout")) * 1000;} catch (Exception e) {}
			valid = true;
			this.callType = callType;
		}
		
		private boolean freeSwitchCall(Bed bed, boolean generate) {
			EslClient esl = null;
			try {				
				String sipAddress = String.format("%s*%s*%s", bed.getR5ExtWing(), bed.getR5ExtRoom(), bed.getR5Ext());
				esl = new EslClient();
				long time = System.currentTimeMillis();
				boolean call = false;
				String dtmf = generate ? e.getR5kDtmf() : "0";
				while (true) {
					esl.clearResults();
					String application = String.format("&javascript('rauland_event_call.js %s')", dtmf);
					if (debugUser == null) {
						String value = String.format("${originate(sofia/internal/sip:%s@${rauland_msc_ip} %s)}", 																							sipAddress, application);
						call = esl.execute("eval", value);
					} else {
						call = esl.execute("originate", debugUser + " " + application);
					}
					if (call || (callTimeout > 0 && System.currentTimeMillis() - time >= callTimeout)) break;
					Thread.sleep(500);
				}
				if (!call) {
					LOG.error("[{}:{}:{}] Failed to make Rauland call", bed, sipAddress, dtmf);
//					alarm(String.format("Falha ao chamar %s", sipAddress));
				}
				return call;
			} catch (Exception e) {
				LOG.error("freeswitchCall", e);
				return false;
			} finally {
				try { esl.shutdown(); esl = null; } catch (Exception e) {}
			}
		}
		
		@Override
		public Void call() throws Exception {
			EventsDaemon events = EventsDaemon.getInstance();
			try {				
				if (valid && error != null) {
//					alarm(error);
					return null;
				}
				
				if (callType == RaulandCallTypes.GENERATE) {
					if (events.isActiveInRoom(e.getIdEventType(), bed.getIdRoom())) {
						LOG.info("[{}] Skipping event generation. Event already active", bed);
						return null;	
					}
					// Efeito ELVIS:
					// fazer 3 chamadas de cancelamento para finalizar chamados do leito
					for (int i = 0; i < 2; i++) {
						freeSwitchCall(bed, false);
						Thread.sleep(500);
					}
					/*
					List<EventItem> list = getAllRaulandActiveInRoom(bed.getIdRoom());
					if (list.isEmpty()) {
						LOG.info("[{}] Skipping event cancel call", bed);
					} else {
						for (EventItem ei : list) {
							LOG.info("[{}] Event cancel call", ei);
							freeSwitchCall(ei.getBed(), false);
						}
					}
					*/
					LOG.info("[{}] Event generate call", bed);
					freeSwitchCall(bed, true);
				} else if (callType == RaulandCallTypes.CANCEL){
					// Efeito ELVIS:
					// fazer 3 chamadas de cancelamento para finalizar chamados do leito
					for (int i = 0; i < 2; i++) {
						freeSwitchCall(bed, false);
						Thread.sleep(500);
					}
					/*
					if (!events.isActiveInRoom(e.getIdEventType(), bed.getIdRoom())) {
						LOG.info("[{}:{}] Skipping event cancel. Event already inactive");
					} else {
						List<EventItem> list = getAllRaulandActiveInRoom(bed.getIdRoom());
						if (list.isEmpty()) {
							LOG.info("[{}] Skipping event cancel call", bed);
						} else {
							for (EventItem ei : list) {
								LOG.info("[{}] Event cancel call", ei);
								freeSwitchCall(ei.getBed(), false);
							}
						}
					}
					*/
				} else if (callType == RaulandCallTypes.REGENERATE) {
					// Efeito ELVIS:
					// fazer 3 chamadas de cancelamento para finalizar chamados do leito
					for (int i = 0; i < 2; i++) {
						freeSwitchCall(bed, false);
						Thread.sleep(500);
					}
					/*
					List<EventItem> list = getAllRaulandActiveInRoom(bed.getIdRoom());
					if (list.isEmpty()) {
						LOG.info("[{}] Skipping event cancel call", bed);
					} else {
						for (EventItem ei : list) {
							LOG.info("[{}] Event cancel call", ei);
							freeSwitchCall(ei.getBed(), false);
						}
					}
					*/
					LOG.info("[{}] Event generate call", bed);
					freeSwitchCall(bed, true);
				}
				return null;	
			} catch (Exception e) {
				LOG.error("call", e);
				return null;
			} 
		}		
	}
	
	private class DeferredCancel {
		final int eventId;
		final EventSources source;
		final String eventData;
		final String reason;
		DeferredCancel(int eventId, EventSources source, String eventData, String reason) {
			this.eventId = eventId;
			this.source = source;
			this.eventData = eventData;
			this.reason = reason;
		}
	}
	private List<DeferredCancel> cancelList = new CopyOnWriteArrayList<DeferredCancel>();
	
	private EventTimer timer;
	private Thread thread;
	private List<EventItem> eventList = new ArrayList<EventItem>();
	private Map<EventItem, TaskController> tcMap = new HashMap<EventItem, TaskController>();
	private ExecutorService executor = Executors.newCachedThreadPool(); 
	private static EventsDaemon instance;
	public static EventsDaemon getInstance() { return instance; }
	public static boolean createInstance() {
		if (instance != null) return false;
		instance = new EventsDaemon();
		return true;
	}

	public static void shutdown() {
		if (instance == null) return;
		try {
			instance.timer.terminate();
			instance.thread.join();
			instance.executor.shutdownNow();
			LOG.info("EventTimer thread stopped");
		} catch (InterruptedException e) {
			LOG.error("Shutdown", e);
		}
	}

	private EventsDaemon() {
		restorePending();
		timer = new EventTimer();
		thread = new Thread(timer);
		thread.setDaemon(true);
		thread.setName("EventTimer");
		thread.start();
	}		
	
	@SuppressWarnings("resource")
	private void restorePending() {
		Connection con = null;		
		PreparedStatement ps = null;
		ResultSet r = null;
		PreparedStatement ps2 = null;
		ResultSet r2 = null;
		try {
			con = Tools.getCon();
			ps = con.prepareStatement("SELECT * FROM events WHERE ISNULL(t3)");
			LOG.debug(Tools.stripObject(ps));
			r = ps.executeQuery();
			while (r.next()) {
				EventItem event = new EventItem();
				event.setIdEvent(r.getInt("id_event"));
				
				EventType eventType;
				int eventTypeId = r.getInt("id_event_type");
				if ( null == (eventType = InterfacesDaemon.getInstance().getEventById(eventTypeId)) ) {
					throw new MetaException(String.format("RESTORE: INVALID EVENT TYPE [%d]", eventTypeId));
				}				
				event.setEventType(eventType);
				
				Bed bed;
				int bedId = r.getInt("id_bed");
				if ( null == (bed = InterfacesDaemon.getInstance().getBed(bedId)) )  {
					throw new MetaException(String.format("RESTORE: INVALID BED [%d]", bedId));
				}
				event.setBed(bed);
				
				event.setT0(r.getLong("t0"));
				event.setT0EventSource(EventSources.fromId(r.getInt("t0_event_source")));
				event.setT0EventData(r.getString("t0_event_data"));
				if (event.getT0EventSource().isRauland()) {
					event.setTapActive(r.getBoolean("rauland_call"));
				}
				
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
				
				event.setSurgeryId((Integer) r.getObject("id_surgery"));
				
				Task task = getTask(event); 
				if (task != null) {
					TaskController tc = new TaskController(task, event, this);
					tcMap.put(event, tc);
				}
				
				event.setRestored(true);
				
				// adicionar novo evento
				LOG.info("RESTORE: Adding event [{}]", event);
				eventList.add(event);
				LOG.info("RESTORE: Event count [{}]", eventList.size());
				
				if (SystemBootstrap.settings.isRfid()) {
					ps2 = con.prepareStatement("SELECT " + 
							"a.*, " + 
							"b.id_bed, " + 
							"c.id_reader " + 
							"FROM attendances a " + 
							"INNER JOIN events b ON a.id_event=b.id_event " + 
							"INNER JOIN beds c ON b.id_bed=c.id_bed " + 
							"WHERE a.id_event=? AND a.exit_epoch IS NULL;");					
					ps2.setInt(1, event.getIdEvent());
					LOG.debug(Tools.stripObject(ps2));
					r2 = ps2.executeQuery();
					while (r2.next()) {
						Card card = new Card();
						card.setCard(r2.getLong("card"));
						card.setIdStaffMember(r2.getInt("id_staff_member"));
						card.setIdReader(r2.getInt("id_reader"));
						card.setTime(r2.getLong("enter_epoch"));
						card.setUserName(r2.getString("staff_member"));
						Integer badgeId = (Integer) r2.getObject("id_badge");						
						Reader reader = InterfacesDaemon.getInstance().getReader(card.getIdReader());
						InterfacesDaemon.getInstance().addAttendance(card.getIdStaffMember(), card, reader, badgeId);

						LOG.info("RESTORE: ADD ATT {}: {}+{}", event, card, reader);
						
						if (event.getReader() == null) {
							LOG.trace("RESTORE {}: Associating active reader {}", event, reader);
							event.setReader(reader);
						}
						
						Attendance a = new Attendance();
						a.setIdEvent(event.getIdEvent());
						a.setCard(card);
						a.setIdAttendance(r2.getInt("id_attendance"));
						LOG.info("RESTORE {}: Adding attendance: {}", event, a);
						event.getAttendances().add(a);
						LOG.info("RESTORE {}: Attendance count: {}", event, event.getAttendances().size());				
											
						reader.getCards().add(card);
						LOG.info("RESTORE: {}+{} Cards count: {}", card, reader, reader.getCards().size());
					}
					ps2.close();
					r2.close();
				}
			}
		} catch (Exception e) {
			LOG.error("restorePending", e);
		} finally {
			DbUtils.closeQuietly(con, ps, r);
			DbUtils.closeQuietly(null, ps2, r2);
		}
	}
	
	public List<BaseModel> toModelList() {
		synchronized(eventList) {
			return getModelList();
		}
	}
	
	public List<BaseModel> toModelListUnsafe() {
		return getModelList();
	}
	
	private List<BaseModel> getModelList() {
		List<BaseModel> list = new ArrayList<BaseModel>();
		for (EventItem e : eventList) {			
			list.add(e.toModel());
		}
		return list;
	}

	private EventItem findById(int id) {
		for (EventItem e : eventList) {
			if (e.getIdEvent().equals(id))
				return e;
		}
		return null;
	}

	private EventItem findByTaskController(TaskController tc) {
		for (EventItem e : eventList) {
			if (tcMap.get(e) == tc) return e;
		}
		return null;
	}

	private List<EventItem> findByBedSource(Bed bed, EventSources source) {
		List<EventItem> events = new ArrayList<EventItem>();
		for (EventItem e : eventList) {
			if (!Objects.equals(e.getT0EventSource(), source)) continue;
			
			if (e.getBed().getIdBed().equals(bed.getIdBed())) {
				events.add(e);
			}
		}
		return events;
	}
	
	private EventItem findByBedCategory(Bed bed, Integer idCategory) {
		List<EventItem> events = new ArrayList<EventItem>();
		for (EventItem e : eventList) {
			if (idCategory != null && !Objects.equals(e.getEventType().getIdEventCategory(), idCategory)) continue;
			
			if (e.getBed().getIdBed().equals(bed.getIdBed())) {
				events.add(e);
			}
		}
		if (events.isEmpty()) return null;

		long time = 0;
		EventItem event = null;
		for (EventItem e : events) {
			if (e.getT0() > time) {
				time = e.getT0();
				event = e;
			}
		}

		return event;
	}

	private EventItem findByIdTypeIdBed(int idEventType, int idBed) {
		for (EventItem e : eventList) {
			if (e.getEventType().getIdEventType().equals(idEventType) && e.getBed().getIdBed().equals(idBed)) {
				return e;
			}
		}
		return null;
	}

	private List<EventItem> findByReader(Reader reader) {
		List<EventItem> list = new ArrayList<EventItem>();
		for (EventItem e : eventList) {
			if (reader.getIdReader().equals(e.getBed().getIdReader()))
				list.add(e);
		}
		return list;
	}
	
	private List<EventItem> findByCard(Card card) {
		List<EventItem> list = new ArrayList<EventItem>();
		for (EventItem e : eventList) {
			if (card.getIdReader().equals(e.getBed().getIdReader())) {
				for (Attendance a : e.getAttendances()) {
					if (a.getCard() == card) {
						list.add(e);
						break;
					}					
				}
			}
		}
		return list;
	}
	
	public void tapCancelAll(String source, Bed bed) {
		synchronized(eventList) {
			if (SystemBootstrap.settings.isRaulandTap()) {
				for (EventItem e : findByBedSource(bed, EventSources.RAULAND_TAP)) {
					tapCancel(EventSources.RAULAND_TAP, source, e.getEventType(), bed);
				}
			} else if (SystemBootstrap.settings.isRaulandMarquee()) {
				for (EventItem e : findByBedSource(bed, EventSources.RAULAND_MC)) {
					tapCancel(EventSources.RAULAND_MC, source, e.getEventType(), bed);
				}
			} else if (SystemBootstrap.settings.isRaulandSip()) {
				for (EventItem e : findByBedSource(bed, EventSources.RAULAND_SIP)) {
					tapCancel(EventSources.RAULAND_SIP, source, e.getEventType(), bed);
				}
			}
		}
	}
	
	public void tapCancel(EventSources eventSource, String source, EventType eventType, Bed bed) {
		synchronized (eventList) {
			EventItem e = findByIdTypeIdBed(eventType.getIdEventType(), bed.getIdBed());
			if (e == null) {
				LOG.warn("{}:{} TAP CANCEL received without pending event", bed, eventType);
			} else if (e.getTapActive()){
				LOG.info("{}: {} TAP CANCEL", bed, e);
				if (e.getT2() == null) {
					LOG.info("{}: T2 has been set", e);
					e.setT2EventSource(eventSource);
					e.setT2EventData(source);
					e.setT2(System.currentTimeMillis());
				}
				LOG.info("{}: Deactivating TAP active flag", e);
				e.setTapActive(false);
				updateEvent(e);
				EventType chainedEvent = getChainedEvent(e);
				TaskController tc = tcMap.get(e);
				Task task = tc != null ? tc.getTask() : null;
				if (!e.getAttendances().isEmpty()) {
					LOG.info("{}: Deactivating TAP active flag. Attendance count: {}", e, e.getAttendances().size());
				} else if (tc == null) {
					LOG.info("{}: TAP cancel event. NO TASK. Finishing event", e);
					finished(eventSource, source, e.getEventType().getIdEventType(), e.getBed().getIdBed(), chainedEvent);
				} else if (tc.checkDone()) {
					LOG.info("{}: TAP cancel event. TASK [{}] DONE. Finishing event", e, task);
					finished(eventSource, source, e.getEventType().getIdEventType(), e.getBed().getIdBed(), chainedEvent);
				} else if (tc.getTask().getRaulandMode() == RaulandCancelModes.FINISH_TASK) { 
					LOG.info("{}: TAP cancel event. FINISHING TASK [{}]. Finishing event", e, task);
					finished(eventSource, source, e.getEventType().getIdEventType(), e.getBed().getIdBed(), chainedEvent);
				} else {
					LOG.info("{}: TAP cancel event. WAITING FOR TASK [{}]", e, task);
				}					
			} else {
				LOG.warn("{}: TAP CANCEL ignored", bed);
			}
		}
	}
	public void eventIntegrationUpdate(MvIntegration integration, Bed bed, boolean hasId) {
		synchronized(eventList) {
			MvIntegration current = bed.getMvIntegration();

			LOG.trace("[{}]: [{}] ==> [{}]", bed, current, integration);
			
			if (hasId) {				
				if (Objects.equals(integration.getMvId(), current.getMvId())) {
					if (current.getMvId() == null) return;
					
					if (current.getStatus() != integration.getStatus() || current.getCleaningStatus() != integration.getCleaningStatus()) {
						current.setStatus(integration.getStatus());
						current.setCleaningStatus(integration.getCleaningStatus());
					}
				} else {
					if (current.getMvId() != null) {
						if (integration.getMvId() == null || integration.getMvId().isEmpty()) {
							return;
						}
					}
					current.copy(integration);
					finishService(bed);
				}
			} else if (current.getStatus() != integration.getStatus() || current.getCleaningStatus() != integration.getCleaningStatus()) {
//				current.setStatus(integration.getStatus());
//				current.setCleaningStatus(integration.getCleaningStatus());
				if (current.getMvId() != null) finishService(bed);
				current.copy(integration);				
			} else {
				return;
			}
			
			if (!LOG.isTraceEnabled()) LOG.debug("[{}]: [{}] ==> [{}]", bed, current, integration);

			if (current.getStatus() != MvStatusTypes.V && current.getServiceId() == null) {
				createService(bed);
			}
			updateService(bed);
			
			if (current.getCleaningStatus() == MvCleaningTypes.PH) {
				EventItem event = getActiveServiceEvent(bed.getIdBed());
				EventType type = event == null ? null : event.getEventType();
				if (type != null) {
					String error = String.format("Operação [%s] não permitida: estado [%s]", MvCleaningTypes.PH, type);
					LOG.error(error);
//						alarmMv(MvCleaningTypes.PH.status, bed, error);
					return;
				}
				if ("true".equals(Config.get("mv.autoEmpty"))) {
					LOG.warn("[{}] Forcing empty (mv.autoEmpty)", bed);
					IntegrationTypes it = IntegrationTypes.valueOf(Config.get("mv.type")); 
					SoulReceiverImpl.batchUpdate(it, integration.getBuilding(), bed.getIdMv(), null);
					finishService(bed);
				} else {
					InterfacesDaemon ic = InterfacesDaemon.getInstance();			
					type = ic.getEventByServiceEvent(ServiceEvents.PARA_HIGIENIZACAO);
					eventReceived(EventSources.MV, "ATUALIZAÇÃO", type, bed);
				}
			}
//			} else if (current.getStatus() == MvStatusTypes.V) {
//				finishService(bed);
//			}
		}
	}

	public void eventIntegration(MvIntegration integration, Bed bed) throws MetaException {
		synchronized(eventList) {
			EventItem event = getActiveServiceEvent(bed.getIdBed());
			EventType type = null;
			EventType currentType = event == null ? null : event.getEventType();
			MvIntegration current = bed.getMvIntegration();			
			InterfacesDaemon ic = InterfacesDaemon.getInstance();
			Operation o = integration.getOperation();
			String error = null;
			boolean enableEventChain = "true".equals(Config.get("events.enableEventChain"));
			LOG.debug("[{}] eventIntegration: [{}] >>> [{}]", bed, current, integration);
			updateIntegration(bed, integration);
			updateService(bed);
			switch (o) {
			case I:
				finishService(bed);	
				current.purge();
				current.copy(integration);
				current.addOperation(new IntegrationStep(Operation.I, EventSources.MV));
				createService(bed);
				updateService(bed);
				if (null == (type = ic.getEventByServiceEvent(ServiceEvents.INTERNACAO))) {
					error = String.format("Operação [%s]: evento [%s] não cadastrado", o, ServiceEvents.INTERNACAO);
				} else if (currentType != null && "true".equals(Config.get("events.enableEventChain"))) {
					error = String.format("Operação ignorada [%s]: evento Multitone [%s] ativo", o, currentType);
				} 
				break;
			case AM:
				if (!current.previouslyExecuted(integration.getMvId(), Operation.I, EventSources.MV)) {
					error = String.format("Operação [%s] não permitida: operação [%s] não executada anteriormente", o, Operation.I);
				} else {
					if (current.getOperation() != Operation.I) {
						current.addOperation(new IntegrationStep(o, EventSources.MV));
						updateService(bed);
						error = String.format("Operação [%s] ignorada: estado [%s]", o, current.getOperation());
					} else if (currentType != null && !currentType.isServiceEvent(ServiceEvents.INTERNACAO) && enableEventChain) {
						current.addOperation(new IntegrationStep(o, EventSources.MV));
						updateService(bed);
						error = String.format("Operação ignorada [%s]: evento Multitone [%s] ativo", o, currentType);
					} else if (null == (type = ic.getEventByServiceEvent(ServiceEvents.ALTA_MEDICA))) {
						current.addOperation(new IntegrationStep(o, EventSources.MV));
						updateService(bed);
						error = String.format("Operação [%s]: evento [%s] não cadastrado", o, ServiceEvents.ALTA_MEDICA);
					} else {
						current.addOperation(new IntegrationStep(o, EventSources.MV));
						updateService(bed);
					}
				}  
				break;
			case CM:
				if (current.getOperation() != Operation.AM) {
					current.removeOperation(Operation.AM);
					updateService(bed);
					error = String.format("Operação [%s] não permitida: estado [%s]", o, current.getOperation());
				} else {
					current.removeOperation(Operation.AM);
					updateService(bed);
					if (null == (type = ic.getEventByServiceEvent(ServiceEvents.CANCELAMENTO_ALTA_MEDICA))) {
						error = String.format("Operação [%s]: evento [%s] não cadastrado", o, ServiceEvents.CANCELAMENTO_ALTA_MEDICA);
					}					
				}
				break;
			case AH:
				if (!current.previouslyExecuted(integration.getMvId(), Operation.AM, EventSources.MV)) {
					error = String.format("Operação [%s] não permitida: operação [%s] não executada anteriormente", o, Operation.AM);					
				} else {
					if (integration.getStatus() == MvStatusTypes.V && current.previouslyExecuted(integration.getMvId(), Operation.V, null)) {
						LOG.warn("[{}] LATE DISCHARGE", bed);
						finishService(bed);
						if (null == (type = ic.getEventByServiceEvent(ServiceEvents.VAGO)) && enableEventChain) {
							error = String.format("Operação [%s]: evento [%s] não cadastrado", o, ServiceEvents.VAGO);
						}
					} else if (integration.getStatus() == MvStatusTypes.L && current.previouslyExecuted(integration.getMvId(), Operation.V, null)) {
						LOG.warn("[{}] LATE DISCHARGE Forcing empty (already empty)", bed);
						IntegrationTypes it = IntegrationTypes.valueOf(Config.get("mv.type")); 
						SoulReceiverImpl.batchUpdate(it, integration.getBuilding(), bed.getIdMv(), null);
						finishService(bed);
						if (null == (type = ic.getEventByServiceEvent(ServiceEvents.VAGO)) && enableEventChain) {
							error = String.format("Operação [%s]: evento [%s] não cadastrado", o, ServiceEvents.VAGO);
						}
					} else if (integration.getStatus() == MvStatusTypes.L && "true".equals(Config.get("mv.autoEmpty"))) {
						LOG.warn("[{}] Forcing empty (mv.autoEmpty)", bed);
						IntegrationTypes it = IntegrationTypes.valueOf(Config.get("mv.type")); 
						SoulReceiverImpl.batchUpdate(it, integration.getBuilding(), bed.getIdMv(), null);
						current.addOperation(new IntegrationStep(o, EventSources.MV));
						current.setStatus(MvStatusTypes.V);
						current.setCleaningStatus(null);
						updateService(bed);						
						if (null == (type = ic.getEventByServiceEvent(ServiceEvents.ALTA_HOSPITALAR))) {
							error = String.format("Operação [%s]: evento [%s] não cadastrado", o, ServiceEvents.ALTA_HOSPITALAR);
						} else if (current.getOperation() != Operation.AM) {
							error = String.format("Operação [%s] ignorada: estado [%s]", o, current.getOperation());
						} else if (currentType != null && enableEventChain && 
								!currentType.isServiceEvent(ServiceEvents.ALTA_ADMINISTRATIVA) && !currentType.isServiceEvent(ServiceEvents.AGUARDANDO_ALTA_ADMINISTRATIVA)) {
							error = String.format("Operação ignorada [%s]: evento Multitone [%s] ativo", o, currentType);
						} 
					} else if (integration.getStatus() == MvStatusTypes.L && current.previouslyExecuted(integration.getMvId(), Operation.L, null)) {
						LOG.warn("[{}] LATE DISCHARGE. Synching cleaning state", bed);
						IntegrationTypes it = IntegrationTypes.valueOf(Config.get("mv.type")); 
						SoulReceiverImpl.batchUpdate(it, integration.getBuilding(), bed.getIdMv(), MvCleaningTypes.EH);
						current.addOperation(new IntegrationStep(o, EventSources.MV));
						current.setStatus(integration.getStatus());
						current.setCleaningStatus(MvCleaningTypes.EH);
						updateService(bed);
					} else if (integration.getStatus() == MvStatusTypes.L && current.previouslyExecuted(integration.getMvId(), Operation.PL, null)) {
						LOG.warn("[{}] LATE DISCHARGE. Synching cleaning state", bed);
						IntegrationTypes it = IntegrationTypes.valueOf(Config.get("mv.type")); 
						SoulReceiverImpl.batchUpdate(it, integration.getBuilding(), bed.getIdMv(), MvCleaningTypes.PL);
						current.addOperation(new IntegrationStep(o, EventSources.MV));
						current.setStatus(integration.getStatus());
						current.setCleaningStatus(MvCleaningTypes.PL);
						updateService(bed);
					} else if (null == (type = ic.getEventByServiceEvent(ServiceEvents.ALTA_HOSPITALAR))) {
						current.addOperation(new IntegrationStep(o, EventSources.MV));
						current.setStatus(integration.getStatus());
						if (current.getStatus() == MvStatusTypes.L) {
							current.setCleaningStatus(MvCleaningTypes.PH);
						} else {
							current.setCleaningStatus(null);
						}
						updateService(bed);						
						error = String.format("Operação [%s]: evento [%s] não cadastrado", o, ServiceEvents.ALTA_HOSPITALAR);
					} else if (current.getOperation() != Operation.AM) {
						error = String.format("Operação [%s] ignorada: estado [%s]", o, current.getOperation());
						current.addOperation(new IntegrationStep(o, EventSources.MV));
						current.setStatus(integration.getStatus());
						if (current.getStatus() == MvStatusTypes.L) {
							current.setCleaningStatus(MvCleaningTypes.PH);
						} else {
							current.setCleaningStatus(null);
						}
						updateService(bed);
					} else if (currentType != null && enableEventChain &&
							!currentType.isServiceEvent(ServiceEvents.ALTA_ADMINISTRATIVA) && !currentType.isServiceEvent(ServiceEvents.AGUARDANDO_ALTA_ADMINISTRATIVA)) {
						error = String.format("Operação ignorada [%s]: evento Multitone [%s] ativo", o, currentType);
						current.setStatus(integration.getStatus());
						if (current.getStatus() == MvStatusTypes.L) {
							current.setCleaningStatus(MvCleaningTypes.PH);
						} else {
							current.setCleaningStatus(null);
						}
						current.addOperation(new IntegrationStep(o, EventSources.MV));
						updateService(bed);
					} else {
						current.setStatus(integration.getStatus());
						if (current.getStatus() == MvStatusTypes.L) {
							current.setCleaningStatus(MvCleaningTypes.PH);
						} else {
							current.setCleaningStatus(null);
						}
						current.addOperation(new IntegrationStep(o, EventSources.MV));
						updateService(bed);
					}					
				}
				break;
			case CH:
				if (current.getOperation() != Operation.AH) {
					current.removeOperation(Operation.AH);
					updateService(bed);
					error = String.format("Operação [%s] não permitida: estado [%s]", o, current.getOperation());
				} else {
					current.removeOperation(Operation.AH);
					updateService(bed);
					if (null == (type = ic.getEventByServiceEvent(ServiceEvents.CANCELAMENTO_ALTA_HOSPITALAR))) {
						error = String.format("Operação [%s]: evento [%s] não cadastrado", o, ServiceEvents.CANCELAMENTO_ALTA_HOSPITALAR);	
					}
				}
				break;
			case TX:
				Bed lastBed = ic.getBedByMvId(integration.getLastBed());
				Bed admissionBed = null;
				Bed cleaningBed = null;
				List<String> errors = new ArrayList<String>();
				
				if (lastBed == null) {
					admissionBed = bed;
				} else if (bed.equals(lastBed)) {
					cleaningBed = lastBed;
				} else {
					admissionBed = bed;
					cleaningBed = lastBed;					
				}
				
				if (admissionBed != null) {
					finishService(admissionBed);			
					admissionBed.getMvIntegration().purge();
					admissionBed.getMvIntegration().copy(integration);
					admissionBed.getMvIntegration().setStatus(MvStatusTypes.O);
					admissionBed.getMvIntegration().addOperation(new IntegrationStep(Operation.I, EventSources.MV));
					createService(admissionBed);
					updateService(admissionBed);
										
					EventType admission = null;
					if (null != (admission = ic.getEventByServiceEvent(ServiceEvents.INTERNACAO))) {
						eventReceived(EventSources.MV, "MV", admission, admissionBed);
					} else {
						String admissionError = String.format("Evento [%s] não cadastrado", ServiceEvents.INTERNACAO);
						LOG.debug("[{}] result: [{}] ({})", admissionBed, current, admissionError);
						errors.add(admissionError);
					}
				}
				
				if (cleaningBed != null) {
					cleaningBed.getMvIntegration().clear();
					cleaningBed.getMvIntegration().addOperation(new IntegrationStep(Operation.TX, EventSources.MV));
					cleaningBed.getMvIntegration().setStatus(MvStatusTypes.L);
					cleaningBed.getMvIntegration().setCleaningStatus(MvCleaningTypes.PH);
					updateService(cleaningBed);

					boolean autoEmpty = "true".equals(Config.get("mv.autoEmpty"));
					current = cleaningBed.getMvIntegration();
					if (currentType != null && enableEventChain) {
						errors.add(String.format("Evento Multitone [%s] ativo", currentType));
					} else if (current.previouslyExecuted(integration.getMvId(), Operation.V, null)) {
						LOG.warn("[{}] LATE TRANSFER Forcing empty (already empty)", bed);
						IntegrationTypes it = IntegrationTypes.valueOf(Config.get("mv.type")); 
						SoulReceiverImpl.batchUpdate(it, integration.getBuilding(), cleaningBed.getIdMv(), null);
						cleaningBed.getMvIntegration().setStatus(MvStatusTypes.V);
						cleaningBed.getMvIntegration().setCleaningStatus(null);
						updateService(cleaningBed);
						finishService(cleaningBed);
						
						EventType empty = null;
						if (null != (empty = ic.getEventByServiceEvent(ServiceEvents.VAGO))) {
							eventReceived(EventSources.MV, "MV", empty, cleaningBed);			
						} else {
							String cleaningError = String.format("Evento [%s] não cadastrado", ServiceEvents.VAGO);
							LOG.debug("[{}] result: [{}] ({})", cleaningBed, current, cleaningError);
							errors.add(cleaningError);
						}					
//					} else if (("true".equals(Config.get("mv.autoEmpty")))) {
//						IntegrationTypes it = IntegrationTypes.valueOf(Config.get("mv.type"));
//						SoulReceiverImpl.batchUpdate(it, integration.getBuilding(), cleaningBed.getIdMv(), null);
//						cleaningBed.getMvIntegration().setStatus(MvStatusTypes.V);
//						cleaningBed.getMvIntegration().setCleaningStatus(null);
//						updateService(cleaningBed);
					} else if (current.previouslyExecuted(integration.getMvId(), Operation.L, null)) {
						IntegrationTypes it = IntegrationTypes.valueOf(Config.get("mv.type")); 
						if (autoEmpty) {
							LOG.warn("[{}] LATE TRANSFER (> L : auto empty)", cleaningBed);
							SoulReceiverImpl.batchUpdate(it, integration.getBuilding(), cleaningBed.getIdMv(), null);
							current.setStatus(MvStatusTypes.V);
							current.setCleaningStatus(null);
							updateService(bed);
						} else {
							LOG.warn("[{}] LATE TRANSFER. Synching cleaning state (L)", cleaningBed);
							SoulReceiverImpl.batchUpdate(it, integration.getBuilding(), cleaningBed.getIdMv(), MvCleaningTypes.EH);
							current.setCleaningStatus(MvCleaningTypes.EH);
							updateService(bed);
						}
					} else if (current.previouslyExecuted(integration.getMvId(), Operation.PL, null)) {
						IntegrationTypes it = IntegrationTypes.valueOf(Config.get("mv.type")); 
						if (autoEmpty) {
							LOG.warn("[{}] LATE TRANSFER (> PL : auto empty)", cleaningBed);
							SoulReceiverImpl.batchUpdate(it, integration.getBuilding(), cleaningBed.getIdMv(), null);
							current.setStatus(MvStatusTypes.V);
							current.setCleaningStatus(null);
							updateService(bed);
						} else {
							LOG.warn("[{}] LATE TRANSFER. Synching cleaning state (PL)", cleaningBed);
							SoulReceiverImpl.batchUpdate(it, integration.getBuilding(), cleaningBed.getIdMv(), MvCleaningTypes.PL);
							current.setCleaningStatus(MvCleaningTypes.PL);
							updateService(bed);
						}
					} else {
						if (autoEmpty) {
							LOG.warn("[{}] TRANSFER: Forcing empty (auto empty)", bed);
							IntegrationTypes it = IntegrationTypes.valueOf(Config.get("mv.type")); 
							SoulReceiverImpl.batchUpdate(it, integration.getBuilding(), cleaningBed.getIdMv(), null);
							cleaningBed.getMvIntegration().setStatus(MvStatusTypes.V);
							cleaningBed.getMvIntegration().setCleaningStatus(null);
							updateService(cleaningBed);							
						} 
						
						EventType transfer = null;
						if (null != (transfer = ic.getEventByServiceEvent(ServiceEvents.TRANSFERENCIA))) {
							eventReceived(EventSources.MV, "MV", transfer, cleaningBed);
						} else {
							String transferError = String.format("Evento [%s] não cadastrado", ServiceEvents.INTERNACAO);
							LOG.debug("[{}] result: [{}] ({})", cleaningBed, current, transferError);
							errors.add(transferError);
						}						
					}
				}				
				error = errors.isEmpty() ? null : errors.toString();				
				break;
			default:
				error = String.format("Operação [%s] não implementada", o);
				break;
			}				
			
			LOG.debug("[{}] result: [{}] ({})", bed, current, error);
			
			if (error != null) {
				alarmMv(o.oper, bed, error);
				throw new MetaException(error);
			}
			
			if (type != null) eventReceived(EventSources.MV, "MV", type, bed);						
			updateService(bed);
		}
	}
	
	public void updateService(Bed bed) {
		MvIntegration integration = bed.getMvIntegration();
		LOG.trace("UPDATE: [{}] {}", bed, integration);
		if (integration.getServiceId() == null) return;
		Connection con = Tools.getConnection();
		PreparedStatement ps = null;
		Gson gson = new Gson();
		try {
			ps = con.prepareStatement("UPDATE services SET patient_name=?, birth_date=?, "
					+ "id_mv=?, state=?, c_state=?, operations=?,"
					+ "last_id_mv=?, last_state=?, last_c_state=?, last_operations=? WHERE id_service=?");
			int i = 1;
			ps.setString(i++, integration.getPatientName());
			Date d = integration.getPatientBirthDate();
			ps.setDate(i++, d == null ? null : new java.sql.Date(d.getTime()));
			ps.setString(i++, integration.getMvId());
			ps.setString(i++, integration.getStatus() == null ? null : integration.getStatus().name());
			ps.setString(i++, integration.getCleaningStatus() == null ? null : integration.getCleaningStatus().name());
			ps.setString(i++, gson.toJson(integration.getOperations()));
			ps.setString(i++, integration.getLastMvId());
			ps.setString(i++, integration.getLastStatus() == null ? null : integration.getStatus().name());
			ps.setString(i++, integration.getLastCleaningStatus() == null ? null : integration.getLastCleaningStatus().name());
			ps.setString(i++, gson.toJson(integration.getLastOperations()));
			
			ps.setInt(i++, integration.getServiceId());
			LOG.trace(Tools.stripObject(ps));
			ps.executeUpdate();
		} catch (Exception e) {
			LOG.error(Tools.stripObject(ps), e);
		} finally {
			DbUtils.closeQuietly(con, ps, null);
		}		
	}
	
	private void updateIntegration(Bed bed, MvIntegration integration) {
		MvIntegration current = bed.getMvIntegration();
		if (Objects.equals(current.getMvId(), integration.getMvId())) return;
		if (Objects.equals(current.getLastMvId(), integration.getMvId())) return;
		finishService(bed);
		current.copy(integration);
	}
	
	public EventItem eventReceived(EventSources eventSource, String source, EventType eventType, Bed bed, String remarks) {
		synchronized(eventList) {
			// FIXME: no more category check! impact?
			EventItem oldEvent = null;
//			if (eventSource != EventSources.RAULAND_MC) { // TODO: why??
			oldEvent = findByIdTypeIdBed(eventType.getIdEventType(), bed.getIdBed());
			if (oldEvent != null) {
				if (oldEvent.getTapActive()) {
					LOG.warn("{}: {} New event received while waiting TAP CANCEL", oldEvent, eventType);
				}
				TaskController tc = tcMap.get(oldEvent);
				Task task = tc == null ? null : tc.getTask();
				if (task == null || !task.isAllowDuplicates()) {
					LOG.info("{}: {} Ignoring duplicate event", oldEvent, eventType);				
					return null;
				}
//				}
			} else if ("true".equals(Config.get("events.replaceSameCategory"))) {
				oldEvent = findByBedCategory(bed, eventType.getIdEventCategory());
			}
			
			LOG.info("{}@{}: New event ({}/{})", eventType, bed, eventSource, source);
				
			// criar novo evento
			EventItem event = new EventItem();
			event.setT0EventSource(eventSource);
			event.setT0EventData(source);
			event.setEventType(eventType);
			event.setBed(bed);
			event.setTapActive(eventSource.isRauland());
			event.setRemarks(remarks);
			
			if (!validateTask(event)) {
				LOG.info("{}@{}: Ignoring invalid event ({}/{})", eventType, bed, eventSource, source);
				return null;
			}
			
			createEvent(event);
			
			if (eventSource != EventSources.MV && "true".equals(Config.get("events.enableEventChain"))) {
				if (event.getEventType().isServiceEvent(ServiceEvents.INTERNACAO)) {
					bed.getMvIntegration().addOperation(new IntegrationStep(Operation.I, eventSource));
					updateService(bed);
				} else if (event.getEventType().isServiceEvent(ServiceEvents.ALTA_MEDICA)) {
					bed.getMvIntegration().addOperation(new IntegrationStep(Operation.AM, eventSource));
					updateService(bed);
				} else if (event.getEventType().isServiceEvent(ServiceEvents.ALTA_HOSPITALAR)) {
					bed.getMvIntegration().addOperation(new IntegrationStep(Operation.AH, eventSource));
					updateService(bed);
				}
			}
			
			TaskController tc = tcMap.get(oldEvent);
			if (oldEvent != null && (!event.getEventType().isServiceEvent() || (event.getEventType().isServiceEvent() && "false".equals(Config.get("events.enableEventChain"))))) {
				if (tc == null) {
					upgradeEvent(oldEvent, event, false);
				} else if (!tc.getTask().isAllowDuplicates()) {
					upgradeEvent(oldEvent, event, false);
				} else if (oldEvent.getTapActive()){
					LOG.info("{}: Deactivating TAP active flag. RRT ACTIVE", oldEvent);
					oldEvent.setTapActive(false);
					updateEvent(oldEvent);
				}
			} else if (event.getEventType().isServiceEvent() && "true".equals(Config.get("events.enableEventChain"))) {
				if (oldEvent != null) {
					boolean cancel = event.getEventType().isServiceEvent(ServiceEvents.LIMPEZA) || 
							oldEvent.getEventType().isServiceEvent(ServiceEvents.POS_LIMPEZA);
					upgradeEvent(oldEvent, event, cancel);
				}
				
				if (event.getEventType().isServiceEvent(ServiceEvents.MANUTENCAO)) {
					oldEvent = getNonMaintenanceServiceEvent(bed.getIdBed());
					if (oldEvent != null) {
						try { cancelEvent(oldEvent.getIdEvent(), EventSources.SYS, ServiceEvents.MANUTENCAO.desc, ServiceEvents.MANUTENCAO.desc);} catch (Exception e) {}
					}
				}
				changeIntegrationStatus(event, true);
			}

			// adicionar novo evento
			LOG.info("{}: Adding event", event);
			eventList.add(event);
			LOG.info("Event count: {}", eventList.size());

			return event;
		}
	}
	
	public EventItem eventReceived(EventSources eventSource, String source, EventType eventType, Bed bed) {
		return eventReceived(eventSource, source, eventType, bed, null);
	}

	public void changeIntegrationStatus(EventItem event, boolean start) {
		if (!SystemBootstrap.settings.isMv() || !event.getEventType().isServiceEvent()) return;
		IntegrationTypes it = IntegrationTypes.valueOf(Config.get("mv.type"));
		MvIntegration integration = event.getBed().getMvIntegration();
		EventType type = event.getEventType();		
		if (type.isServiceEvent(ServiceEvents.LIMPEZA)) {
			if (it == IntegrationTypes.UNIDAC) {
				if (start) {
					if (changeMvStatus(event, IntegrationCommandTypes.L0)) {
						integration.setStatus(MvStatusTypes.L);
						integration.setCleaningStatus(MvCleaningTypes.EH);
					}
				} else {
					if (changeMvStatus(event, IntegrationCommandTypes.L1)) {
						integration.setStatus(MvStatusTypes.L);
						integration.setCleaningStatus(MvCleaningTypes.PL);
					}
				}
			} else {
				if (start) {
					if (changeMvStatus(event, IntegrationCommandTypes.EH)) {
						integration.setStatus(MvStatusTypes.L);
						integration.setCleaningStatus(MvCleaningTypes.EH);
					}
				} else {
					if (changeMvStatus(event, IntegrationCommandTypes.PL)) {
						integration.setStatus(MvStatusTypes.L);
						integration.setCleaningStatus(MvCleaningTypes.PL);
					}
				}
			}
		} else if (type.isServiceEvent(ServiceEvents.POS_LIMPEZA)) {
			if (it == IntegrationTypes.UNIDAC) {
				if (start) {
					if (changeMvStatus(event, IntegrationCommandTypes.P0)) {
						integration.setStatus(MvStatusTypes.L);
						integration.setCleaningStatus(MvCleaningTypes.PL);
					}
				} else {
					if (changeMvStatus(event, IntegrationCommandTypes.P1)) {
						integration.setStatus(MvStatusTypes.V);
						integration.setCleaningStatus(null);
					}
				}				
			} else {
				if (start == false) {
					if (changeMvStatus(event, IntegrationCommandTypes.V)) {
						integration.setStatus(MvStatusTypes.V);
						integration.setCleaningStatus(null);
					}
				}
			}
		} else if (type.isServiceEvent(ServiceEvents.MANUTENCAO)) {
			if (start) {
				if (changeMvStatus(event, it == IntegrationTypes.UNIDAC ? IntegrationCommandTypes.R : IntegrationCommandTypes.M)) {
					integration.setStatus(MvStatusTypes.M);
					integration.setCleaningStatus(null);
				}
			}
		}
	}
	
	private Task getTask(EventItem event) {
		Connection con = null;
		PreparedStatement ps = null;
		ResultSet r = null;
		try {
			con = Tools.getCon();
			ps = con.prepareStatement("SELECT b.* "
					+ "FROM bed_event_tasks a "
					+ "INNER JOIN tasks b ON a.id_task=b.id_task "
					+ "WHERE a.id_bed=? AND a.id_event_type=?");
			ps.setInt(1, event.getBed().getIdBed());
			ps.setInt(2, event.getEventType().getIdEventType());
			LOG.info(Tools.stripObject(ps));
			r = ps.executeQuery();
			if (!r.next()) {
				LOG.info("{}: No task configured", event);
				return null;
			}
			return BackendServiceImpl.getTask(r);
		} catch (Exception e) {
			LOG.error("getTask", e);
			return null;
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}
	
	private boolean validateTask(EventItem event) {
		Task task = getTask(event);
		if (task == null) return true;
		LOG.debug("{}: Processing task [{}]", event, task);
		TaskController tc = new TaskController(task, event, this);
		if (tc.validateTask()) {
			tcMap.put(event, tc);
			return true;
		}
		return false;
	}

	private void processTask(EventItem event) {
		TaskController tc = tcMap.get(event);
		if (tc == null) return;
		tc.processTask(TaskSteps.CREATE);
		event.setStarted(true);
	}

	public TaskController getTaskController(EventItem event) {
		synchronized(eventList) {
			return tcMap.get(event);
		}
	}
	
	private void upgradeEvent(EventItem e, EventItem event, boolean isCancel) {
		LOG.info("{}: Finishing previously open event", e);

		if (e.getEventType().isServiceEvent(ServiceEvents.LIMPEZA) && "true".equals(Config.get("events.enableEventChain"))) {
			EventType eventType = event.getEventType();
			if (!eventType.isServiceEvent(ServiceEvents.POS_LIMPEZA)
					&& !eventType.isServiceEvent(ServiceEvents.VAGO)
					&& !eventType.isServiceEvent(ServiceEvents.LIMPO)) {
				LOG.warn("{}@{}: THIS EVENT CAN'T BE REPLACED BY {})", e.getEventType(), e.getBed(), event.getEventType());
				return;
			}			
		}
		
		// finalizar este evento
		if (e.getT1() == null) {
			LOG.info("{}: Setting T1, T2, T3", e);
			e.setT1EventSource(EventSources.SYS);
			e.setT1(System.currentTimeMillis());
			e.setT2EventSource(EventSources.SYS);
			e.setT2(e.getT1());
			e.setT3EventSource(EventSources.SYS);
			e.setT3(e.getT2());
		} else if (e.getT2() == null) {
			LOG.info("{}: Setting T2, T3", e);
			e.setT2EventSource(EventSources.SYS);
			e.setT2(System.currentTimeMillis());
			e.setT3EventSource(EventSources.SYS);
			e.setT3(System.currentTimeMillis());
		} else if (e.getT3() == null) {
			LOG.info("{}: Setting T3", e);
			e.setT3EventSource(EventSources.SYS);
			e.setT3(System.currentTimeMillis());
		}
		updateEvent(e);
		
		// finalizar as presenças
		for (Attendance a : e.getAttendances()) {
			LOG.info("{}: Forcing {} exit due to overlapping event", e, a);
			updateAttendance(a, ExitReasons.NEW_EVENT);
		}
		
		updateEvent(e);
		
		// atualizar presenças com novo evento
		if (e.getBed() == event.getBed()) {
			event.setReader(e.getReader());
			for (Attendance a : e.getAttendances()) {
				LOG.info("{}: Forcing {} entry and binding to new event", event, a);
				a.getCard().setTime(System.currentTimeMillis());
				a.setIdEvent(event.getIdEvent());
				createAttendance(a);			
				LOG.info("{}: Adding attendance: {}", event, a);
				event.getAttendances().add(a);
				LOG.info("{}: Attendance count: {}", event, event.getAttendances().size());							
			}				
		}
				
		// remover evento anterior
		removeEvent(e, isCancel);
	}

	public void finishService(Bed bed) {
		Connection con = null;
		CallableStatement cs = null;
		try {
			if (bed.getMvIntegration().getServiceId() != null) {
				con = Tools.getCon();
				cs = con.prepareCall("{CALL finishService(?)}");
				cs.setInt(1, bed.getMvIntegration().getServiceId());
				LOG.debug(Tools.stripObject(cs));
				cs.executeUpdate();
			}
			LOG.info("[{}] Finished service [{}] workflow", bed, bed.getMvIntegration().getServiceId());
			bed.getMvIntegration().clear();
			LOG.debug("[{}] {}", bed, bed.getMvIntegration());
		} catch (Exception ex) {
			LOG.error(Tools.stripObject(cs), ex);
		} finally {
			DbUtils.closeQuietly(con, cs, null);
		}			
	}
	
	private void removeEvent(EventItem e, boolean isCancel) {
		LOG.info("{}: Finished", e);
		if (isCancel == false && "true".equals(Config.get("events.enableEventChain"))) {
			changeIntegrationStatus(e, false);
		}
		closeEvent(e);
				
		if (e.getEventType().isServiceEvent(ServiceEvents.ALTA_MEDICA)) {
			updateMvCleaningLog(e, true);
		} else if (e.getEventType().isServiceEvent(ServiceEvents.AGUARDANDO_ALTA_ADMINISTRATIVA)) {
			updateMvCleaningLog(e, true);				
		} else if (e.getEventType().isServiceEvent(ServiceEvents.ALTA_ADMINISTRATIVA)) {
			updateMvCleaningLog(e, true);				
		} else if (e.getEventType().isServiceEvent(ServiceEvents.ALTA_HOSPITALAR)) {
			updateMvCleaningLog(e, true);
		} else if (e.getEventType().isServiceEvent(ServiceEvents.PARA_HIGIENIZACAO)) {
			updateMvCleaningLog(e, true);			
		} else if (e.getEventType().isServiceEvent(ServiceEvents.LIMPEZA)) {
			updateMvCleaningLog(e, true);
		} else if (e.getEventType().isServiceEvent(ServiceEvents.POS_LIMPEZA)) {
			if (!isCancel) {
				// FIXME: EM TODA A FINALIZAÇÃO DE POS_LIMPEZA TORNA VAGO?
				e.getBed().getMvIntegration().addOperation(new IntegrationStep(Operation.V, EventSources.SYS));
				updateService(e.getBed());
			}
			updateMvCleaningLog(e, true);				
		} else if (e.getEventType().isServiceEvent(ServiceEvents.LIMPEZA)) {
			updateMvCleaningLog(e, true);
		} else if (e.getEventType().isServiceEvent(ServiceEvents.POS_LIMPEZA)) {
			updateMvCleaningLog(e, true);
		}
		
		EventReporterDaemon.getInstance().addEventFinished(e.getIdEvent());
		eventList.remove(e);
		LOG.info("Event count: {}", eventList.size());

		TaskController tc = tcMap.get(e);
		if (tc != null) {
			tc.processTask(TaskSteps.FINISH);
			tc.finishTask();
		}
		
		tcMap.remove(e);

	}

	public void createService(Bed bed) {
		Connection con = Tools.getConnection();
		ResultSet r = null;
		CallableStatement cs = null;
		
		try {
			MvIntegration integration = bed.getMvIntegration();
			cs = con.prepareCall("{CALL createService(?,?,?,?)}");
			cs.setString(1, integration.getMvId());
			cs.setString(2, integration.getPatientName());
			Date d = integration.getPatientBirthDate();
			cs.setDate(3, d == null ? null : new java.sql.Date(d.getTime()));
			cs.setInt(4, bed.getIdBed());
			LOG.debug(Tools.stripObject(cs));
			r = cs.executeQuery();
			r.next();
			integration.setServiceId(r.getInt("id_service"));
			r.close();
			r = null;
			LOG.info("[{}] Created service [{}] workflow", bed, integration.getServiceId());
		} catch (Exception e) {
			LOG.error("", e);
		} finally {
			DbUtils.closeQuietly(con, cs, r);
		}						
	}
	
	private void createEvent(EventItem event) {
		Connection con = Tools.getConnection();
		PreparedStatement ps = null;
		ResultSet r = null;
		
		event.setT0(System.currentTimeMillis());
		if (event.getEventType().getIdEventType() == EventType.EVENT_AP) {
			event.setT1(event.getT0());
			event.setT2(event.getT0());
		}
		
		try {
			if (SystemBootstrap.settings.isSurgicalCenter()) {
				Surgery surgery = SurgicalCenterDaemon.getInstance().getSurgeryByBedId(event.getBed().getIdBed());
				if (surgery != null) event.setSurgeryId(surgery.getId());
			}
			MvIntegration integration = event.getBed().getMvIntegration();
			if (event.getEventType().isServiceEvent() && integration.getServiceId() == null) {
				createService(event.getBed());
			}
			ps = con.prepareStatement("INSERT INTO events (id_event_type, t0_event_source, t0_event_data, id_bed, t0, t1, id_service, rauland_call, id_surgery, remarks) VALUES (?,?,?,?,?,?,?,?,?,?)", Statement.RETURN_GENERATED_KEYS);
			int i = 1;
			ps.setInt(i++, event.getEventType().getIdEventType());
			ps.setInt(i++, event.getT0EventSource().id);
			ps.setString(i++, event.getT0EventData());
			ps.setInt(i++, event.getBed().getIdBed());
			ps.setLong(i++, event.getT0());
			ps.setObject(i++, event.getT2());
			ps.setObject(i++, integration.getServiceId());
			ps.setObject(i++, event.getT0EventSource().isRauland() ? event.getTapActive() : null);
			ps.setObject(i++, event.getSurgeryId());
			ps.setString(i++, event.getRemarks());
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
			r = ps.getGeneratedKeys();
			r.next();
			event.setIdEvent(r.getInt(1));
			
			if (event.getEventType().isServiceEvent(ServiceEvents.ALTA_MEDICA)) {
				updateMvCleaningLog(event, false);
			} else if (event.getEventType().isServiceEvent(ServiceEvents.AGUARDANDO_ALTA_ADMINISTRATIVA)) {
				updateMvCleaningLog(event, false);				
			} else if (event.getEventType().isServiceEvent(ServiceEvents.ALTA_ADMINISTRATIVA)) {
				updateMvCleaningLog(event, false);				
			} else if (event.getEventType().isServiceEvent(ServiceEvents.ALTA_HOSPITALAR)) {
				updateMvCleaningLog(event, false);
			} else if (event.getEventType().isServiceEvent(ServiceEvents.PARA_HIGIENIZACAO)) {
				updateMvCleaningLog(event, false);			
			} else if (event.getEventType().isServiceEvent(ServiceEvents.LIMPEZA)) {
				updateMvCleaningLog(event, false);
			} else if (event.getEventType().isServiceEvent(ServiceEvents.POS_LIMPEZA)) {
				updateMvCleaningLog(event, false);
			} else if (event.getEventType().isServiceEvent(ServiceEvents.LIMPO)) {
				updateMvCleaningLog(event, false);
			} else if (event.getEventType().isServiceEvent(ServiceEvents.VAGO)) {
				updateMvCleaningLog(event, false);
				if ("true".equals(Config.get("events.enableEventChain"))) {
					finishService(event.getBed());
					event.getBed().getMvIntegration().purge();
				}
			}
			
		} catch (Exception e) {
			LOG.error("", e);
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}						
	}

	private void updateEvent(EventItem event) {
		Connection con = Tools.getConnection();
		PreparedStatement ps = null;
		ResultSet r = null;	

		try {
			String q = "UPDATE events SET "
					+ "t1=?, t1_event_source=?, t1_event_data=?,"
					+ "t2=?, t2_event_source=?, t2_event_data=?,"
					+ "t3=?, t3_event_source=?, t3_event_data=?,"
					+ "rauland_call=?,"
					+ "remarks=? "
					+ "WHERE id_event=?";					
			ps = con.prepareStatement(q);
			int i = 1;
			ps.setObject(i++, event.getT1() == null ? null : event.getT1());
			ps.setObject(i++, event.getT1EventSource() == null ? null : event.getT1EventSource().id);
			ps.setString(i++, event.getT1EventData());
			ps.setObject(i++, event.getT2() == null ? null : event.getT2());
			ps.setObject(i++, event.getT2EventSource() == null ? null : event.getT2EventSource().id);
			ps.setString(i++, event.getT2EventData());
			ps.setObject(i++, event.getT3() == null ? null : event.getT3());
			ps.setObject(i++, event.getT3EventSource() == null ? null : event.getT3EventSource().id);
			ps.setString(i++, event.getT3EventData());
			ps.setObject(i++, event.getT0EventSource().isRauland() ? event.getTapActive() : null);
			ps.setString(i++, event.getRemarks());
			ps.setInt(i++, event.getIdEvent());
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
		} catch (Exception e) {
			LOG.error("", e);
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}						
	}

	private void closeEvent(EventItem event) {
		Connection con = Tools.getConnection();
		PreparedStatement ps = null;
		ResultSet r = null;	

		try {
			String q = "UPDATE events SET "
					+ "accept_time=(((t1-t0)/1000) DIV 1),"
					+ "response_time=(((t2-t1)/1000) DIV 1),"
					+ "activity_time=(((t3-t2)/1000) DIV 1),"
					+ "total_time=(((t3-t0)/1000) DIV 1) "
					+ "WHERE id_event=?";					
			ps = con.prepareStatement(q);
			ps.setInt(1, event.getIdEvent());
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
		} catch (Exception e) {
			LOG.error("", e);
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}						
	}

	@SuppressWarnings("unused")
	private List<EventItem> getAllRaulandActiveInRoom(int roomId) {
		List<EventItem> list = new ArrayList<EventsDaemon.EventItem>();
		synchronized(eventList) {
			for (EventItem e : eventList) {
				if (e.getBed().getIdRoom().equals(roomId) && e.getT0EventSource().isRauland()) {
					list.add(e);
				}
			}
			return list;
		}
	}

	private boolean isActiveInRoom(int idEventType, int roomId) {
		synchronized(eventList) {
			for (EventItem e : eventList) {
				if (e.getEventType().getIdEventType().equals(idEventType) && e.getBed().getIdRoom().equals(roomId)) {
					return true;
				}
			}
			return false;
		}
	}

	public boolean isActive(int idEventType, int idBed) {
		synchronized(eventList) {
			return findByIdTypeIdBed(idEventType, idBed) != null;
		}
	}

	public List<EventItem> getEvents(int idBed) {
		List<EventItem> list = new ArrayList<EventItem>();
		synchronized(eventList) {
			for (EventItem e : eventList) {
				if (idBed == e.getBed().getIdBed()) {
					list.add(e);
				}
			}
		}
		return list;
	}
	
	public EventItem getEvent(int idEventType, int idBed) {
		synchronized(eventList) {
			return findByIdTypeIdBed(idEventType, idBed);
		}
	}

	public boolean checkT1(int eventId, int bedId) throws MetaException {
		synchronized (eventList) {
			EventItem e = findByIdTypeIdBed(eventId, bedId);
			if (e == null) {
				throw new MetaException("Invalid event");
			}
			return e.getT1() != null;
		}
	}	
	
	public boolean checkT2(Integer idEventType, int idBed) throws MetaException {
		synchronized (eventList) {
			EventItem e = findByIdTypeIdBed(idEventType, idBed);
			if (e == null) {
				throw new MetaException("Invalid event");
			}
			return e.getT2() != null;
		}
	}

	public boolean setT2(EventSources eventSource, String source, Integer idEventType, int idBed) {
		synchronized(eventList) {
			EventItem e = findByIdTypeIdBed(idEventType, idBed);
			if (e == null) {
				LOG.error("[{}:{}] T2 for unknown event", idEventType, idBed);
			}
			if (e.getT2() != null) return false;
			LOG.info("{}: T2 has been set by [{}:{}]", e, eventSource, source);

//			if (e.getEventType().isServiceEvent(ServiceEvents.LIMPEZA)) {
//				updateMvCleaningLog(e.getBed(), "DT_INI_HIGIENIZA");
//			} else if (e.getEventType().isServiceEvent(ServiceEvents.POS_LIMPEZA)) {
//				updateMvCleaningLog(e.getBed(), "DT_INI_POS_HIGIENIZA");
//			}
			
			long now = System.currentTimeMillis();

			if (e.getT1() == null) {
				e.setT1EventSource(eventSource);
				e.setT1EventData(source);
				e.setT1(now);
			}

			e.setT2EventSource(eventSource);
			e.setT2EventData(source);
			e.setT2(now);
			updateEvent(e);
			
			TaskController tc = tcMap.get(e);
			if (tc != null) {
				tc.processTask(TaskSteps.START);
			}
			
			return true;
		}		
	}

	public boolean setT1(EventSources eventSource, String source, Integer idEventType, int idBed) {
		synchronized(eventList) {
			EventItem e = findByIdTypeIdBed(idEventType, idBed);
			if (e == null) {
				LOG.error("[{}:{}] T1 for unknown event", idEventType, idBed);
			}
			if (e.getT1() != null) return false;
			LOG.info("{}: T1 has been set by [{}:{}]", e, eventSource, source);

			long now = System.currentTimeMillis();

			e.setT1EventSource(eventSource);
			e.setT1EventData(source);
			e.setT1(now);
			updateEvent(e);
			
			TaskController tc = tcMap.get(e);
			if (tc != null) {
				tc.processTask(TaskSteps.ACCEPT);
			}

			return true;
		}		
	}

	public boolean finished(EventSources eventSource, String source, EventItem e, EventType chainedEvent) {
		synchronized(eventList) {
			LOG.info("{}: FINISHING EVENT", e);
				
			long now = System.currentTimeMillis();
			if (e.getT1() == null) {
				e.setT1EventSource(eventSource);
				e.setT1EventData(source);
				e.setT1(now);
			}

			if (e.getT2() == null) {
				e.setT2EventSource(eventSource);
				e.setT2EventData(source);
				e.setT2(now);
			}
			e.setT3(now);
			e.setT3EventSource(eventSource);
			e.setT3EventData(source);
			updateEvent(e);
			removeEvent(e, false);									
			
			if (chainedEvent != null) {
				eventReceived(eventSource, source, chainedEvent, e.getBed());					
			}
			
			//FIXME: W00t???
//			if (e.getTaskController() != null) {
//				e.getTaskController().processTask(TaskSteps.FINISH);
//			}

			return true;
		}
	}
	
	public boolean finished(EventSources eventSource, String source, int idEventType, int idBed, EventType chainedEvent) {
		synchronized(eventList) {
			EventItem e = findByIdTypeIdBed(idEventType, idBed);
			if (e == null) {
				LOG.error("[{}:{}] Finished response for unknown event", idEventType, idBed);
				return false;
			}
			return finished(eventSource, source, e, chainedEvent);
		}
	}

	public boolean changeMvStatus(EventItem event, IntegrationCommandTypes status) {
		try {			
			Map<String, String> map = new LinkedHashMap<String, String>();
			String[] tags = {"unidade", "unidadeDePara", "descUnidade", "leito", "leitoDePara", "descLeito", "descLeitoResumido", "statusLeito", "statusLeitoDePara", "ramal"};
			for (String t : tags) {
				switch (t) {
				case "unidade":
					break;
				case "leito":
					map.put(t, event.getBed().getIdMv() + "");
					break;
				case "statusLeito":					
					map.put(t, status.code);
					break;
				case "statusLeitoDePara":
					map.put(t, status.status);
					break;
				case "ramal":
					map.put(t, event.getBed().getExtension() == null ? "0000" : event.getBed().getExtension());
					break;
				default:
					map.put(t, "");
				}				
			}
			
			String response = SoulReceiverImpl.sendIntegrationData(map);
			
			XMLTag doc = XMLDoc.from(response);
			if (doc.hasTag("//Mensagem/sucesso")) {
				return true;
			} else if (doc.hasTag("//Mensagem/motivoErro/descricao")){
				alarmMv(event.getEventType().getEventType(), event.getBed(), doc.getText("//Mensagem/motivoErro/descricao"));
				return false;
			} else {
				alarmMv(event.getEventType().getEventType(), event.getBed(), "XML inválido");
				return false;
			}
		} catch (Exception e) {
			LOG.error("changeMvStatus", e);
			alarmMv(event.getEventType().getEventType(), event.getBed(), e.getMessage());
			return false;
		}		
	}
	
	public void alarmMv(String event, Bed bed, String error) {
		AlarmEmail alarm = new AlarmEmail(AlarmTypes.MV_ERROR);		
		Map<String,String> vars = new HashMap<String,String>();
		vars.put("$event", event);
		vars.put("$wing", bed == null ? "" : bed.getWing());
		vars.put("$room", bed == null ? "" : bed.getRoom());
		vars.put("$bed", bed == null ? "" : bed.getBed());
		vars.put("$error", error);
		AlarmsDaemon.getInstance().alarm(alarm, true, vars);
	}

	public EventItem getActiveServiceEvent(int idBed) {
		synchronized(eventList) {
			for (EventItem e : eventList) {
				if (e.getBed().getIdBed() == idBed && e.getEventType().isServiceEvent()) {
					return e;
				}
			}
			return null;
		}
	}	
	
	public EventItem getActiveServiceEvent(int idBed, int idCategory) {
		synchronized(eventList) {
			for (EventItem e : eventList) {
				if (e.getBed().getIdBed() == idBed && e.getEventType().isServiceEvent() && idCategory == e.getEventType().getIdEventCategory()) {
					return e;
				}
			}
			return null;
		}
	}	
	
	private EventItem getNonMaintenanceServiceEvent(Integer idBed) {
		synchronized(eventList) {
			for (EventItem e : eventList) {
				if (e.getBed().getIdBed() == idBed && e.getEventType().isServiceEvent() && !e.getEventType().isServiceEvent(ServiceEvents.MANUTENCAO)) {
					return e;
				}
			}
			return null;
		}
	}


	public EventType getChainedEvent(EventItem e) {		
		if ("false".equals(Config.get("events.enableEventChain"))) return null;
		
		if (e.getEventType().isServiceEvent(ServiceEvents.INTERNACAO)) {
//			return InterfacesController.getInstance().getEventByServiceEvent(ServiceEvents.ALTA_MEDICA);
		} else if (e.getEventType().isServiceEvent(ServiceEvents.ALTA_MEDICA)) {
			return InterfacesDaemon.getInstance().getEventByServiceEvent(ServiceEvents.AGUARDANDO_ALTA_ADMINISTRATIVA);
		} else if (e.getEventType().isServiceEvent(ServiceEvents.AGUARDANDO_ALTA_ADMINISTRATIVA)) {
			return InterfacesDaemon.getInstance().getEventByServiceEvent(ServiceEvents.ALTA_ADMINISTRATIVA);
		} else if (e.getEventType().isServiceEvent(ServiceEvents.ALTA_ADMINISTRATIVA)) {
			return InterfacesDaemon.getInstance().getEventByServiceEvent(ServiceEvents.ALTA_HOSPITALAR);
		} else if (e.getEventType().isServiceEvent(ServiceEvents.ALTA_HOSPITALAR)) {
			return InterfacesDaemon.getInstance().getEventByServiceEvent(ServiceEvents.PARA_HIGIENIZACAO);
		} else if (e.getEventType().isServiceEvent(ServiceEvents.PARA_HIGIENIZACAO)) {
			return InterfacesDaemon.getInstance().getEventByServiceEvent(ServiceEvents.AGUARDANDO_LIMPEZA);
		} else if (e.getEventType().isServiceEvent(ServiceEvents.TRANSFERENCIA)) {
			return InterfacesDaemon.getInstance().getEventByServiceEvent(ServiceEvents.PARA_HIGIENIZACAO);
		} else if (e.getEventType().isServiceEvent(ServiceEvents.AGUARDANDO_LIMPEZA)) {
			return InterfacesDaemon.getInstance().getEventByServiceEvent(ServiceEvents.LIMPEZA);
		} else if (e.getEventType().isServiceEvent(ServiceEvents.LIMPEZA)) {
			return InterfacesDaemon.getInstance().getEventByServiceEvent(ServiceEvents.AGUARDANDO_POS_LIMPEZA);
		} else if (e.getEventType().isServiceEvent(ServiceEvents.AGUARDANDO_POS_LIMPEZA)) {
			return InterfacesDaemon.getInstance().getEventByServiceEvent(ServiceEvents.POS_LIMPEZA);
		} else if (e.getEventType().isServiceEvent(ServiceEvents.AGUARDANDO_RETORNO_POS_LIMPEZA)) {
			return InterfacesDaemon.getInstance().getEventByServiceEvent(ServiceEvents.POS_LIMPEZA);
		} else if (e.getEventType().isServiceEvent(ServiceEvents.POS_LIMPEZA)) {
			MvIntegration i = e.getBed().getMvIntegration();
			LOG.trace("FINISHED POS_LIMPEZA: {}", i.getOperations());
			if (i.previouslyExecuted(i.getMvId(), Operation.AH, EventSources.MV) 
					|| i.previouslyExecuted(i.getMvId(), Operation.TX, EventSources.MV)
					|| i.previouslyExecuted(i.getLastMvId(), Operation.AH, EventSources.MV)
					|| i.previouslyExecuted(i.getLastMvId(), Operation.TX, EventSources.MV)) {
				return InterfacesDaemon.getInstance().getEventByServiceEvent(ServiceEvents.VAGO);
			} else {
				return InterfacesDaemon.getInstance().getEventByServiceEvent(ServiceEvents.LIMPO);
			}
		}
//		} else if (e.getEventType().isServiceEvent(ServiceEvents.AGUARDANDO_MANUTENCAO)) {
//			return InterfacesController.getInstance().getEventByServiceEvent(ServiceEvents.MANUTENCAO);
//		} else if (e.getEventType().isServiceEvent(ServiceEvents.MANUTENCAO)) {
//			return InterfacesController.getInstance().getEventByServiceEvent(ServiceEvents.AGUARDANDO_LIMPEZA);
//		}		
		
		return null;	
	}	
	
	private void cancel(int eventId, EventSources source, String eventData, String reason) throws MetaException {
		EventItem event = findById(eventId);
		if (event == null) {
			throw new MetaException("Evento já finalizado");
		}
		event.setT3(System.currentTimeMillis());
		event.setT3EventData(eventData);
		event.setT3EventSource(source);
		event.setCancelReason(reason);

		Connection con = Tools.getConnection();
		PreparedStatement ps = null;
		ResultSet r = null;	

		try {
			ps = con.prepareStatement("UPDATE events SET cancel_reason=?, t3=?, t3_event_source=?, t3_event_data=? WHERE id_event=?");
			int i = 1;
			ps.setString(i++, reason);
			ps.setLong(i++, System.currentTimeMillis());
			ps.setInt(i++, source.id);
			ps.setString(i++, eventData);
			ps.setInt(i++, eventId);
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
			
			if ("TIMEOUT".equals(reason)) {
				EventType chainedEvent = null;
				if ("true".equals(Config.get("events.waitCleaningPreCleaningOnTimeout")) && event.getEventType().getIdServiceEvent() != null && ServiceEvents.AGUARDANDO_LIMPEZA.id == event.getEventType().getIdServiceEvent()) {
					chainedEvent = InterfacesDaemon.getInstance().getEventByServiceEvent(ServiceEvents.PARA_HIGIENIZACAO);
				} else {
					chainedEvent = getChainedEvent(event);
				}
				if (chainedEvent != null) {
					finished(EventSources.SYS, "TIMEOUT", event.getEventType().getIdEventType(), event.getBed().getIdBed(), chainedEvent);
					return;
				}
			}
			
			removeEvent(event, true);
		} catch (Exception e) {
			LOG.error("cancel", e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}		
	}
	
	public void cancelEvent(int eventId, EventSources source, String eventData, String reason) throws MetaException {
		if (source == EventSources.SL) {
			cancelList.add(new DeferredCancel(eventId, source, eventData, reason));
		} else {
			synchronized(eventList) {
				cancel(eventId, source, eventData, reason);
			}
		}		
	}
	
	public void cardEnter(Card card, Reader reader) {
		List<EventItem> events = findByReader(reader);
		EventItem event = null;
		if (events.isEmpty()) {
			LOG.info("{}+{}: No previous event found. Creating AE", card, reader);
			if (null == (event = createApEvent(card, reader))) {
				LOG.error("{}+{}: No bed for reader", card, reader);				
			}
		} else {
			
			for (EventItem e: events) {
				LOG.info("{}: Handled by {}+{}", e, card, reader);
				
				if (e.getReader() == null) {
					LOG.trace("{}: Associating active reader {}", e, reader);
					e.setReader(reader);
				}
				
				Attendance a = new Attendance();
				a.setIdEvent(e.getIdEvent());
				a.setCard(card);
				createAttendance(a);				
				LOG.info("{}: Adding attendance: {}", e, a);
				e.getAttendances().add(a);
				LOG.info("{}: Attendance count: {}", e, e.getAttendances().size());				
				
				if (e.getT2() == null) {
					LOG.info("{}: T2 has been set by {}", e, card);
					if (e.getT1() == null) {
						e.setT1(System.currentTimeMillis());
						e.setT1EventSource(EventSources.RFID);
						e.setT1EventData(card.getUserName());
					}
					e.setT2(System.currentTimeMillis());
					e.setT2EventSource(EventSources.RFID);
					e.setT2EventData(card.getUserName());
					if (e.getBed().getIdReader() == null) {
						LOG.error("SHOULD NEVER HAPPEN");
						e.setT3(e.getT2());
						e.setT3EventSource(EventSources.RFID);
					}
					updateEvent(e);
				} else {
					LOG.info("{}: T1 already set", e);
				}
				
				event = e;
				// para múltiplos eventos no mesmo leitor, associar a nova entrada somente ao primeiro, caso evento não seja AE
				if (e.getEventType().getIdEventType() != EventType.EVENT_AP) break;
			}
		}
		
		reader.getCards().add(card);
		LOG.info("{}+{} Cards count: {}", card, reader, reader.getCards().size());
		
		if (SystemBootstrap.settings.isFreeswitch() && "true".equals(Config.get("readers.generateRaulandEvent"))) {
			if (event != null && event.attendances.size() == 1) {
				RaulandCall rc = new RaulandCall(event.getBed(), RaulandCallTypes.GENERATE);
				if (rc.valid) {
					executor.submit(rc);
				}
			} else {
				Integer eventId = null;
				try { eventId = Integer.parseInt(Config.get("readers.eventTypeId")); } catch (Exception e) {}
				if (eventId == null) return;
				EventType eventType = InterfacesDaemon.getInstance().getEventById(eventId);
				if (eventType == null) return;
				for (EventItem e: events) {
					if (e.getEventType().getIdEventType().equals(eventType.getIdEventType())) continue;
					if (e.tapActive && event.attendances.size() == 1 /* EFEITO ELVIS - IGNORAR EVENTO PRISMA, TESTAR POR NUMERO DE ATENDIMENTOS E ASSUMIR Q ESTÁ ACESO*/) {
						RaulandCall rc = new RaulandCall(e.getBed(), RaulandCallTypes.REGENERATE);
						if (rc.valid) {
							executor.submit(rc);
						}
						break;
					}
				}
			}
		}
	}
	
	public void cardExit(Card card, Reader reader, ExitReasons exitReason) {
		List<EventItem> events = findByCard(card);
		if (events.isEmpty()) {
			LOG.warn("{}-{}: No previous event found", card, reader);			
		} else {
			for (EventItem e : events) {
				LOG.info("{}: Handled by {}-{}", e, card, reader);
				
				// verificar todos os cartões ativos neste leitor e associados a este evento
				Attendance current = null;
				int attendances = 0;
				for (Attendance a : e.getAttendances()) {
					if (a.getCard() == card) {
						current = a;
						continue;
					}
					if (a.getIdEvent().equals(e.getIdEvent()))
						attendances++;
				}
				
				// registrar a saída
				updateAttendance(current, exitReason);
				// remover atendimento
				LOG.info("{}: Removing attendance: {}", e, current);
				e.getAttendances().remove(current);
				LOG.info("{}: Attendance count: {}", e, e.getAttendances().size());

				// é a última saída E evento TAP foi cancelado?
				LOG.info("{}: Attendances: {} TapActive: {}", e, attendances, e.getTapActive());
				if (attendances == 0) {
					if (SystemBootstrap.settings.isFreeswitch() && "true".equals(Config.get("readers.cancelRaulandEvent"))) {
						RaulandCall rc = new RaulandCall(e.getBed(), RaulandCallTypes.CANCEL);
						if (rc.valid) {
							executor.submit(rc);
						}
					}
					
					if (!e.getTapActive()) {				
						// definir T2
	//					e.setT2(System.currentTimeMillis());
	//					e.setT2EventSource(EventSources.RFID);
	//					e.setT2EventData(card.getUserName());
						finished(EventSources.RFID, card.getUserName(), e.getEventType().getIdEventType(), e.getBed().getIdBed(), getChainedEvent(e));
	//					updateEvent(e);
	//					LOG.info("{}: Finished", e);
	//					eventList.remove(e);
	//					LOG.info("Event count: {}", eventList.size());
					}
				}
			}
		}
				
		// desassociar o cartão do leitor
		reader.getCards().remove(card);
		LOG.info("{}-{} Cards count: {}", card, reader, reader.getCards().size());
	}	
	
	private void createAttendance(Attendance a) {
		Connection con = Tools.getConnection();
		PreparedStatement ps = null;
		ResultSet r = null;

		try {
			String q = "INSERT INTO attendances (id_event, id_staff_member, id_badge, card, staff_member, enter_epoch) VALUES (?,?,?,?,?,?)";					
			ps = con.prepareStatement(q, Statement.RETURN_GENERATED_KEYS);
			Card c = a.getCard();
			int i = 1;
			ps.setObject(i++, a.getIdEvent());			
			ps.setInt(i++, c.getIdStaffMember());
			ps.setObject(i++, c.getBadge() == null ? null : c.getBadge().getIdBadge());
			ps.setLong(i++, c.getCard());
			ps.setString(i++, c.getUserName());
			ps.setLong(i++, c.getTime());
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
			r = ps.getGeneratedKeys();
			r.next();
			a.setIdAttendance(r.getInt(1));
		} catch (Exception e) {
			LOG.error("", e);
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}				
	}

	private void updateAttendance(Attendance a, ExitReasons exitReason) {
		Connection con = Tools.getConnection();
		PreparedStatement ps = null;

		try {
			String q = "UPDATE attendances SET exit_epoch=?, id_exit_reason=? WHERE id_attendance=?";					
			ps = con.prepareStatement(q);
			ps.setLong(1, System.currentTimeMillis());
			ps.setInt(2, exitReason.ordinal());
			ps.setLong(3, a.getIdAttendance());
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
		} catch (Exception e) {
			LOG.error("", e);
		} finally {
			DbUtils.closeQuietly(con, ps, null);
		}				
	}
	
	private EventItem createApEvent(Card card, Reader reader) {
		for (Bed b : InterfacesDaemon.getInstance().getBeds()) {
			if (card.getIdReader().equals(b.getIdReader())) {
				// criar AP
				EventItem event = new EventItem();
				event.setEventType(InterfacesDaemon.getInstance().getEventById(EventType.EVENT_AP));
				event.setReader(reader);
				event.setBed(b);
				event.setT0EventSource(EventSources.RFID);
				event.setT0EventData(card.getUserName());
				event.setT1EventSource(EventSources.RFID);
				event.setT1EventData(card.getUserName());
				event.setT2EventSource(EventSources.RFID);
				event.setT2EventData(card.getUserName());

				createEvent(event);
				// criar attendance
				Attendance a = new Attendance();
				a.setIdEvent(event.getIdEvent());
				a.setCard(card);
				createAttendance(a);
				LOG.info("{}: Adding attendance: {}", event, a);
				event.getAttendances().add(a);
				LOG.info("{}: Attendance count: {}", event, event.getAttendances().size());
				
				LOG.info("{}: Adding event", event);
				eventList.add(event);
				LOG.info("Event count: {}", eventList.size());
				
				return event;			
			}
		}
		
		return null;
	}
	
	@Override
	public void stepChange(TaskStepChangeNotification notification) {
		EventItem e = findByTaskController(notification.tc);
		if (e == null) {
			LOG.error("[{}]] Task step change for unknown event [{}:{}]", 
					notification.newStep, notification.source, notification.data);
		} else {
			LOG.debug("[{}]] Task step change: [{}:{}:{}]", e, notification.source, notification.data, notification.newStep);
			callBackList.add(notification);
		}
	}
	
	private void updateMvCleaningLog(EventItem event, boolean isFinish) {
		if ("false".equals(Config.get("events.enableEventChain"))) {
			LOG.warn("{} {} enableEventChain disabled", event, isFinish ? "FINISH" : "START");
			return;
		}
		
		String fieldName = null;
		if (event.getEventType().isServiceEvent(EventType.ServiceEvents.ALTA_MEDICA)) {
			fieldName = "DT_ALTA_HOSPITALAR";
		} else if (event.getEventType().isServiceEvent(EventType.ServiceEvents.AGUARDANDO_ALTA_ADMINISTRATIVA)) {
			fieldName = "DT_ALTA_HOSPITALAR";
		} else if (event.getEventType().isServiceEvent(EventType.ServiceEvents.ALTA_ADMINISTRATIVA)) {
			fieldName = "DT_ALTA_HOSPITALAR";
		} else if (event.getEventType().isServiceEvent(ServiceEvents.ALTA_HOSPITALAR)) {
			fieldName = "DT_ALTA_HOSPITALAR";
		} else if (event.getEventType().isServiceEvent(ServiceEvents.PARA_HIGIENIZACAO)) {
			fieldName = "DT_SOLICITACAO_LIMPEZA";
		} else if (event.getEventType().isServiceEvent(ServiceEvents.LIMPEZA)) {
			if (isFinish) {
				fieldName = event.getCancelReason() == null ? "DT_FIM_HIGIENIZA" : "DT_INI_HIGIENIZA";
			} else {
				fieldName = "DT_INI_HIGIENIZA";
			}
		} else if (event.getEventType().isServiceEvent(ServiceEvents.POS_LIMPEZA)) {
			if (isFinish) {
				fieldName = event.getCancelReason() == null ? "DT_REALIZADO" : "DT_INI_POS_HIGIENIZA";
			} else {
				fieldName = "DT_INI_POS_HIGIENIZA";
			}
		} else if (event.getEventType().isServiceEvent(ServiceEvents.VAGO)) {
			fieldName = "VAGO/LIMPO";
		} else if (event.getEventType().isServiceEvent(ServiceEvents.LIMPO)) {
			fieldName = "VAGO/LIMPO";
		}
		Bed bed = event.getBed();
		MvIntegration mvi = bed.getMvIntegration();
		if (mvi == null) {
			LOG.error("updateMvCleaningLog[{}]: MV INTEGRATION IS NULL [{}]", fieldName, bed);
			return;
		} else if (bed.getIdMv() == null) {
			LOG.error("updateMvCleaningLog[{}]: CD_LEITO IS NULL [{}]", fieldName, bed);
			return;
		} else if (mvi.getMvId() == null && mvi.getLastMvId() == null) {
			LOG.error("updateMvCleaningLog[{}]: CD_ATENDIMENTO IS NULL [{}]", fieldName, bed);
			return;
		} else {
			LOG.info("updateMvCleaningLog[{}]: [{}] {}", fieldName, bed, bed.getMvIntegration());
		}		
		
		Connection con = null;
		CallableStatement cs = null;

		try {			
			con = Tools.getCon();			
			cs = con.prepareCall("{CALL logLimpezaMV(?,?,?,?,?,?,?)}");
			int i = 1;
			cs.setInt(i++, Integer.parseInt(mvi.getMvId() == null ? mvi.getLastMvId() : mvi.getMvId()));
			cs.setInt(i++, Integer.parseInt(bed.getIdMv()));
			cs.setString(i++, Tools.getLocation(bed, "$rb"));
			cs.setString(i++, fieldName);
			cs.setString(i++, isFinish ? event.getCancelReason() : null);
			cs.setLong(i++, event.getT0());
			cs.setObject(i++, event.getT3());
			LOG.debug(Tools.stripObject(cs));
			cs.executeQuery();
		} catch (Exception e) {
			LOG.error("updateMvCleaningLog", e);
		} finally {
			DbUtils.closeQuietly(con, cs, null);
		}
	}
	
	public void changeTaskPriority(int surgeryId, int eventTypeId, boolean maxPriority) {
		synchronized(eventList) {
			for (EventItem e : eventList) {
				if (e.getSurgeryId() == null) continue;
				if (surgeryId != e.getSurgeryId()) continue;
				if (!e.getEventType().getIdEventType().equals(eventTypeId)) continue;
				TaskController tc = tcMap.get(e);
				if (tc == null) continue;
				int priority = maxPriority ? EventType.MAX_PRIORITY : e.getEventType().getPriority();
				for (HandsetTask ht : tc.getHandsetTasks()) {
					HandsetTaskManager.getInstance().changeTaskPriority(ht.getId(), priority);
				}
			}
		}
	}

	public EventItem getEventById(int eventId) {
		synchronized(eventList) {
			return findById(eventId);
		}
	}

}
