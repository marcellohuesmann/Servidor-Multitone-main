package com.sh.multitone.server.daemons;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.extjs.gxt.ui.client.data.BaseModel;
import com.sh.multitone.server.handset.Handset;
import com.sh.multitone.server.handset.HandsetTask;
import com.sh.multitone.server.handset.HandsetTaskUserObject.HandsetTaskEventListener;
import com.sh.multitone.server.handset.HandsetTaskUserObject.HandsetTaskNotification;
import com.sh.multitone.server.spectralink.Spectralink;
import com.sh.multitone.server.spectralink.manager.SpectralinkHandset;
import com.sh.multitone.server.spectralink.manager.SpectralinkHandsetTask;
import com.sh.multitone.server.spectralink.manager.SpectralinkTaskManager;
import com.sh.multitone.server.spectralink.manager.MessageControl;
import com.sh.multitone.server.spectralink.manager.Rfp;
import com.sh.multitone.server.util.DbUtils;
import com.sh.multitone.server.util.Tools;
import com.sh.multitone.shared.EventType.EventSources;
import com.sh.multitone.shared.HandsetAlarmSetup;
import com.sh.multitone.shared.task.HandsetMessageAction;

public class HandsetEventsDaemon implements HandsetTaskEventListener {
	private static final Logger LOG = LoggerFactory.getLogger(HandsetEventsDaemon.class.getName());
	private static final SimpleDateFormat SDF = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss");  
	
	public class HandsetEvent {		
		private int handsetEventId;
		private SpectralinkHandset spectralinkHandset;

		private EventSources t0EventSource;
		private String t0EventData;
		private EventSources t1EventSource;
		private String t1EventData;
		private EventSources t2EventSource;
		private String t2EventData;
		private EventSources t3EventSource;
		private String t3EventData;
		private long t0;
		private Long t1;
		private Long t2;
		private Long t3;
		
		private Long ackTime;
		private Long restoreTime;
		
		private Rfp[] rfpArray = new Rfp[Spectralink.RFP_MAX];
		private String cancelReason;

		private HandsetAlarmSetup has;
		private HandsetTask ht;
		
		private boolean restored;
		
		public HandsetEvent() {
			for (int i = 0; i < Spectralink.RFP_MAX; i++) {
				rfpArray[i] = new Rfp();
			}
		}
		
		public SpectralinkHandset getHandset() { return spectralinkHandset; }
		public void setHandset(SpectralinkHandset spectralinkHandset) { this.spectralinkHandset = spectralinkHandset; }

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
		
		public void setHandsetEventId(int i) {handsetEventId = i;}
		public int getHandsetEventId() {return handsetEventId;}
				
		public void setT0(long l) {t0 = l;}
		public Long getT0() {return t0;}
		public void setT1(long l) {t1 = l;}
		public Long getT1() {return t1;}
		public void setT2(long l) {t2 = l;}
		public Long getT2() {return t2;}
		public void setT3(long l) {t3 = l;}
		public Long getT3() {return t3;}
		
		public Long getAckTime() { return ackTime; }
		public void setAckTime(Long ackTime) { this.ackTime = ackTime; }
		
		public Long getRestoreTime() { return restoreTime; }
		public void setRestoreTime(Long restoreTime) { this.restoreTime = restoreTime; }
		
		public void setCancelReason(String reason) { cancelReason = reason; }
		public String getCancelReason() { return cancelReason; }
		
		public HandsetAlarmSetup getHandsetAlarmSetup() { return has; }
		public void setHandsetAlarmSetup(HandsetAlarmSetup has) { this.has = has; } 
		
		public boolean isRestored() { return restored; }
		public void setRestored(boolean restored) { this.restored = restored; }
		
		
		public void setRfp(int index, Integer rpn, Integer rssi) {
			rfpArray[index].rpn = rpn;
			rfpArray[index].rssi = rssi;
		}		
		public Rfp getRfp(int index) { return rfpArray[index]; }
		
		public HandsetTask getHandsetTask() { return ht; }
		public void setHandsetTask(HandsetTask ht) { this.ht = ht; }

		public BaseModel toModel() {
			long now = System.currentTimeMillis();
			BaseModel m = new BaseModel();
			m.set("id_handset_event", handsetEventId);
			m.set("t0_event_source", getT0EventSource().desc);
			m.set("t0_event_data", getT0EventData());
			m.set("t1_event_source", getT1EventSource() != null ? getT1EventSource().desc : null);
			m.set("t1_event_data", getT1EventData());
			m.set("t2_event_source", getT2EventSource() != null ? getT2EventSource().desc : null);
			m.set("t2_event_data", getT2EventData());
			m.set("t3_event_source", getT3EventSource() != null ? getT3EventSource().desc : null);
			m.set("t3_event_data", getT3EventData());
			m.set("id_handset_event", getHandsetEventId());
			m.set("handset_event_date", SDF.format(new Date(t0)));
			for (int i = 0; i < Spectralink.RFP_MAX; i++) {
				Rfp rfp = getRfp(i);
				m.set("rpn" + i, rfp.rpn);
				m.set("rssi" + i, rfp.rssi);
			}			
			m.set("elapsed_t0", Tools.formatElapsedTime(now - getT0()));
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
			m.set("rrt_event", getHandsetTask().toModel());
			return m;
		}

		@Override
		public String toString() {return spectralinkHandset.getAddress() + "@" + rfpArray[0].rpn;}
	}

	public enum HandsetAlarmActions { ADD, ACK, RESTORE }
	public static class HandsetAlarmEvent {
		public SpectralinkHandset spectralinkHandset;
		public HandsetAlarmSetup has;
		public HandsetAlarmActions action;
	}
	
	private List<HandsetAlarmEvent> actionList = new CopyOnWriteArrayList<HandsetAlarmEvent>();
	private List<HandsetTaskNotification> callBackList = new CopyOnWriteArrayList<HandsetTaskNotification>();
	
	private class HandsetEventTimer implements Runnable {
		private boolean running = true;
		@Override
		public void run() {
			try {
				while(running) {
					synchronized(eventList) {
						
						try {
							processActions();
							processTaskStepChange();
						} catch (Exception e) {
							LOG.error("HandsetEventTimer", e);
						}
						
					}
					Thread.sleep(100);
				}
			} catch (Exception e) {				
				LOG.error("HandsetEventTimer", e);
			}
		}

		private void processActions() {
			for (HandsetAlarmEvent hae : actionList) {
				switch (hae.action) {
				case ACK:
				{
					HandsetEvent e = findByHandsetId(hae.spectralinkHandset.getHandsetId());
					if (e != null) {
						SpectralinkTaskManager STM = SpectralinkTaskManager.getInstance();
						MessageControl MC = STM.getMessageControl();
						HandsetMessageAction msg = e.getHandsetAlarmSetup().getMdAck();	
						String text = Tools.getFormattedHandsetAlarmText(msg.getFormat(), e, "");
						List<Handset> spectralinkHandsets = STM.getGroupMembers(msg.getGroupId(), msg.getScript());
						for (Handset h : spectralinkHandsets) {
							MC.addMessage(h.getAddress(), text, msg.getAlertType().id, (SpectralinkHandsetTask) e.getHandsetTask(), 0);
						}

						e.setAckTime(System.currentTimeMillis());
						updateEvent(e);
					}
				}
					break;
				case ADD:
					eventReceived(hae.spectralinkHandset, hae.has);
					break;
				case RESTORE:
				{
					HandsetEvent e = findByHandsetId(hae.spectralinkHandset.getHandsetId());
					if (e != null) {
						SpectralinkTaskManager STM = SpectralinkTaskManager.getInstance();
						MessageControl MC = STM.getMessageControl();
						HandsetMessageAction msg = e.getHandsetAlarmSetup().getMdRestore();	
						String text = Tools.getFormattedHandsetAlarmText(msg.getFormat(), e, "");
						List<Handset> spectralinkHandsets = STM.getGroupMembers(msg.getGroupId(), msg.getScript());
						for (Handset h : spectralinkHandsets) {
							MC.addMessage(h.getAddress(), text, msg.getAlertType().id, (SpectralinkHandsetTask) e.getHandsetTask(), 0);
						}
						
						e.setRestoreTime(System.currentTimeMillis());
						updateEvent(e);
					}
				}
					break;
				default:
					break;
				
				}
				actionList.remove(hae); // safe for this kind of list
			}
		}
		
		private void processTaskStepChange() {
			for (HandsetTaskNotification cb : callBackList) {
				HandsetEvent e = findByHandsetTask(cb.task);
				if (e == null) {
					LOG.error("[{}] Response [0x{}] for unknown event", cb.task.getIdEvent(), Integer.toHexString(cb.response));
				} else if (cb.response == Spectralink.R_ACCEPT) {
					LOG.info("[{}] [{}] Accepted", e, cb.task.getIdEvent());
					if (e.t1 == null) {
						e.setT1(System.currentTimeMillis());
						e.setT1EventSource(EventSources.SL);
						e.setT1EventData(cb.address);
						updateEvent(e);
					}
				} else if (cb.response == Spectralink.R_START) {
					LOG.info("[{}] [{}] Started", e, cb.task.getIdEvent());
					if (e.t2 == null) {
						e.setT2(System.currentTimeMillis());
						e.setT2EventSource(EventSources.SL);
						e.setT2EventData(cb.address);
						updateEvent(e);
					}
				} else if (cb.response == Spectralink.R_FINISH) {
					LOG.info("[{}] [{}] Finished", e, cb.task.getIdEvent());
					if (e.t3 == null) {
						e.setT3(System.currentTimeMillis());
						e.setT3EventSource(EventSources.SL);
						e.setT3EventData(cb.address);
						updateEvent(e);
						removeEvent(e);
					}
				}
				callBackList.remove(cb); // safe for this kind of list
			}
			
		}

		public void terminate() {running = false;}
	}

	private HandsetEventTimer timer;
	private Thread thread;
	private List<HandsetEvent> eventList = new ArrayList<HandsetEvent>();
	private static HandsetEventsDaemon instance;
	public static HandsetEventsDaemon getInstance() { return instance; }

	public static boolean createInstance() {
		if (instance != null) return false;
		instance = new HandsetEventsDaemon();
		return true;
	}

	public static void shutdown() {
		if (instance == null) return;
		try {
			instance.timer.terminate();
			instance.thread.join();
			LOG.info("HandsetEventTimer thread stopped");
		} catch (InterruptedException e) {
			LOG.error("Shutdown", e);
		}
	}

	private HandsetEventsDaemon() {
		restorePending();
		timer = new HandsetEventTimer();
		thread = new Thread(timer);
		thread.setDaemon(true);
		thread.setName("HandsetEventTimer");
		thread.start();
	}		
	
//	@SuppressWarnings("resource")
	private void restorePending() {
//		Connection con = null;		
//		PreparedStatement ps = null;
//		ResultSet r = null;
//		PreparedStatement ps2 = null;
//		ResultSet r2 = null;
//		try {
//			con = Tools.getCon();
//			ps = con.prepareStatement("SELECT * FROM events WHERE ISNULL(t3)");
//			LOG.debug(Tools.stripObject(ps));
//			r = ps.executeQuery();
//			while (r.next()) {
//				HandsetEvent event = new HandsetEvent();
//				event.setIdEvent(r.getInt("id_event"));
//				
//				EventType eventType;
//				int eventTypeId = r.getInt("id_event_type");
//				if ( null == (eventType = InterfacesDaemon.getInstance().getEventById(eventTypeId)) ) {
//					throw new MetaException(String.format("RESTORE: INVALID EVENT TYPE [%d]", eventTypeId));
//				}				
//				event.setEventType(eventType);
//				
//				Bed bed;
//				int bedId = r.getInt("id_bed");
//				if ( null == (bed = InterfacesDaemon.getInstance().getBed(bedId)) )  {
//					throw new MetaException(String.format("RESTORE: INVALID BED [%d]", bedId));
//				}
//				event.setBed(bed);
//				
//				event.setT0(r.getLong("t0"));
//				event.setT0EventSource(EventSources.fromId(r.getInt("t0_event_source")));
//				event.setT0EventData(r.getString("t0_event_data"));
//				if (event.getT0EventSource().isRauland()) {
//					event.setAlarmActive(r.getBoolean("rauland_call"));
//				}
//				
//				Long t;
//				t = (Long) r.getObject("t1");
//				if (t != null) {
//					event.setT1(t);
//					event.setT1EventSource(EventSources.fromId(r.getInt("t1_event_source")));
//					event.setT1EventData(r.getString("t1_event_data"));
//				}
//				t = (Long) r.getObject("t2");
//				if (t != null) {
//					event.setT2(t);
//					event.setT2EventSource(EventSources.fromId(r.getInt("t2_event_source")));
//					event.setT2EventData(r.getString("t2_event_data"));
//				}
//				t = (Long) r.getObject("t3");
//				if (t != null) {
//					event.setT3(t);
//					event.setT3EventSource(EventSources.fromId(r.getInt("t3_event_source")));
//					event.setT3EventData(r.getString("t3_event_data"));
//				}
//				event.setRestored(true);
//				
//				// adicionar novo evento
//				LOG.info("RESTORE: Adding event [{}]", event);
//				eventList.add(event);
//				LOG.info("RESTORE: Event count [{}]", eventList.size());
//				
//				if (SystemBootstrap.settings.isRfid()) {
//					ps2 = con.prepareStatement("SELECT " + 
//							"a.*, " + 
//							"b.id_bed, " + 
//							"c.id_reader " + 
//							"FROM attendances a " + 
//							"INNER JOIN events b ON a.id_event=b.id_event " + 
//							"INNER JOIN beds c ON b.id_bed=c.id_bed " + 
//							"WHERE a.id_event=? AND a.exit_epoch IS NULL;");					
//					ps2.setInt(1, event.getIdEvent());
//					LOG.debug(Tools.stripObject(ps2));
//					r2 = ps2.executeQuery();
//					while (r2.next()) {
//						Card card = new Card();
//						card.setCard(r2.getLong("card"));
//						card.setIdStaffMember(r2.getInt("id_staff_member"));
//						card.setIdReader(r2.getInt("id_reader"));
//						card.setTime(r2.getLong("enter_epoch"));
//						card.setUserName(r2.getString("staff_member"));
//						Integer badgeId = (Integer) r2.getObject("id_badge");						
//						Reader reader = InterfacesDaemon.getInstance().getReader(card.getIdReader());
//						InterfacesDaemon.getInstance().addAttendance(card.getIdStaffMember(), card, reader, badgeId);
//
//						LOG.info("RESTORE: ADD ATT {}: {}+{}", event, card, reader);
//						
//						if (event.getReader() == null) {
//							LOG.trace("RESTORE {}: Associating active reader {}", event, reader);
//							event.setReader(reader);
//						}
//						
//						Attendance a = new Attendance();
//						a.setIdEvent(event.getIdEvent());
//						a.setCard(card);
//						a.setIdAttendance(r2.getInt("id_attendance"));
//						LOG.info("RESTORE {}: Adding attendance: {}", event, a);
//						event.getAttendances().add(a);
//						LOG.info("RESTORE {}: Attendance count: {}", event, event.getAttendances().size());				
//											
//						reader.getCards().add(card);
//						LOG.info("RESTORE: {}+{} Cards count: {}", card, reader, reader.getCards().size());
//					}
//					ps2.close();
//					r2.close();
//				}
//			}
//		} catch (Exception e) {
//			LOG.error("restorePending", e);
//		} finally {
//			DbUtils.closeQuietly(con, ps, r);
//			DbUtils.closeQuietly(null, ps2, r2);
//		}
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
		for (HandsetEvent e : eventList) {			
			list.add(e.toModel());
		}
		return list;
	}

	private HandsetEvent findById(int id) {
		for (HandsetEvent e : eventList) {
			if (id == e.getHandsetEventId()) return e;
		}
		return null;
	}

	public HandsetEvent findByHandsetId(int id) {
		for (HandsetEvent e : eventList) {
			if (id == e.getHandset().getHandsetId()) return e;
		}
		return null;
	}
	
	private HandsetEvent findByHandsetTask(HandsetTask task) {
		for (HandsetEvent e : eventList) {
			if (task == e.getHandsetTask()) return e;
		}
		return null;
	}

	private HandsetEvent eventReceived(SpectralinkHandset spectralinkHandset, HandsetAlarmSetup has) {
		synchronized(eventList) {
			HandsetEvent oldEvent = findByHandsetId(spectralinkHandset.getHandsetId());
			if (oldEvent != null) {
				LOG.info("{} Ignoring duplicate event", oldEvent);
				return null;
			} 			
	
			HandsetEvent event = new HandsetEvent();
			event.setT0EventSource(EventSources.SL);
			event.setT0EventData(spectralinkHandset.getAddress());
			event.setHandsetAlarmSetup(has);
			event.setHandset(spectralinkHandset);			
			for (int i = 0; i < Spectralink.RFP_MAX; i++) {
				Rfp rfp = spectralinkHandset.getRfp(i);
				if (rfp.getRssiPercent() >= has.getMinManDownSignal()) {
					event.setRfp(i, rfp.rpn, rfp.rssi);
				}
			}
			createEvent(event);
			
			HandsetTask ht = SpectralinkTaskManager.getInstance().addEvent(event, has.getMdTask(), instance);
			event.setHandsetTask(ht);
			
			SpectralinkTaskManager.getInstance().getMessageControl().addMessage(
					spectralinkHandset.getAddress(),
					has.getMdMsg().getScreen(),
					(SpectralinkHandsetTask) ht,0);
			
			LOG.info("{}: Adding event", event);
			eventList.add(event);
			LOG.info("Event count: {}", eventList.size());

			return event;
		}
	}

	private void removeEvent(HandsetEvent e) {
		LOG.info("{}: Finished", e);
		closeEvent(e);

		SpectralinkTaskManager.getInstance().removeEvent(e.getHandsetTask().getId());
				
		eventList.remove(e);

		LOG.info("Event count: {}", eventList.size());

	}

	private void createEvent(HandsetEvent event) {
		Connection con = Tools.getConnection();
		PreparedStatement ps = null;
		ResultSet r = null;
		
		event.setT0(System.currentTimeMillis());
		
		try {
			ps = con.prepareStatement("INSERT INTO handset_events (id_handset, id_staff_member,"
					+ "t0, t0_event_source, t0_event_data, "
					+ "rpn0, rssi0, rpn1, rssi1, rpn2, rssi2, rpn3, rssi3, rpn4, rssi4) "
					+ "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)", Statement.RETURN_GENERATED_KEYS);
			int i = 1;
			ps.setInt(i++, event.getHandset().getHandsetId());
			ps.setObject(i++, event.getHandset().getStaffMember() == null ? null : event.getHandset().getStaffMember().getIdStaff());
			ps.setLong(i++, event.getT0());
			ps.setInt(i++, event.getT0EventSource().id);
			ps.setString(i++, event.getT0EventData());
			for (int x = 0; x < Spectralink.RFP_MAX; x++) {
				Rfp rfp = event.getRfp(x);
				ps.setObject(i++, Spectralink.RPN_NULL.equals(rfp.rpn) ? null : rfp.rpn);
				ps.setObject(i++, rfp.rssi);
			}
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
			r = ps.getGeneratedKeys();
			r.next();
			event.setHandsetEventId(r.getInt(1));			
		} catch (Exception e) {
			LOG.error("createEvent", e);
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}

	private void updateEvent(HandsetEvent event) {
		Connection con = Tools.getConnection();
		PreparedStatement ps = null;
		ResultSet r = null;	

		try {
			String q = "UPDATE handset_events SET "
					+ "t1=?, t1_event_source=?, t1_event_data=?,"
					+ "t2=?, t2_event_source=?, t2_event_data=?,"
					+ "t3=?, t3_event_source=?, t3_event_data=?,"
					+ "restore_time=?,"
					+ "ack_time=?, "
					+ "cancel_reason=? "
					+ "WHERE id_handset_event=?";					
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
			ps.setObject(i++, event.getRestoreTime());
			ps.setObject(i++, event.getAckTime());
			ps.setString(i++, event.getCancelReason());
			ps.setInt(i++, event.getHandsetEventId());
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
		} catch (Exception e) {
			LOG.error("updateEvent", e);
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}						
	}
	

	private void closeEvent(HandsetEvent event) {
		Connection con = Tools.getConnection();
		PreparedStatement ps = null;
		ResultSet r = null;	

		try {
			String q = "UPDATE handset_events SET "
					+ "accept_time=(((t1-t0)/1000) DIV 1),"
					+ "response_time=(((t2-t1)/1000) DIV 1),"
					+ "activity_time=(((t3-t2)/1000) DIV 1),"
					+ "total_time=(((t3-t0)/1000) DIV 1) "
					+ "WHERE id_handset_event=?";					
			ps = con.prepareStatement(q);
			ps.setInt(1, event.getHandsetEventId());
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
		} catch (Exception e) {
			LOG.error("closeEvent", e);
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}						
	}

	public boolean finish(EventSources eventSource, String source, int handsetEventId, String cancelReason) {
		synchronized(eventList) {
			HandsetEvent e = findById(handsetEventId);
			if (e == null) {
				LOG.error("[{}] Finished response for unknown event", handsetEventId);
				return false;
			}
			LOG.info("{}: FINISHING EVENT", e);
			
			e.setCancelReason(cancelReason);
			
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
			removeEvent(e);										

			return true;				
		}
	}

	public void addAction(HandsetAlarmEvent hae) { actionList.add(hae); }
	
	@Override
	public void response(HandsetTaskNotification notification) {
		LOG.debug("[{}]] Handset response: [{}:0x{}]", notification.task.getUser(), 
				notification.address, Integer.toHexString(notification.response));
		callBackList.add(notification);
	}
}
