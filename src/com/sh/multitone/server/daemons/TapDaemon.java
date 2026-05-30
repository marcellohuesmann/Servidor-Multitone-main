package com.sh.multitone.server.daemons;

import java.net.MalformedURLException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.sh.multitone.server.daemons.EventsDaemon.EventItem;
import com.sh.multitone.server.util.DbUtils;
import com.sh.multitone.server.util.Tools;
import com.sh.multitone.shared.task.PagerRecipient;
import com.sh.multitone.shared.task.PagerTaskAction;
import com.sh.multitone.shared.task.Task;

public class TapDaemon implements Runnable {

	private static final Logger LOG = LoggerFactory.getLogger(TapDaemon.class.getName());

	private class Step {
		long time;
		final List<String> addresses = new ArrayList<String>();
		Step(PagerRecipient pr) {
			time = System.currentTimeMillis() + pr.getOffset() * 1000;
			addresses.addAll(getPagers(pr.getPagers()));					
		}
		private List<String> getPagers(List<Integer> staffIds) {
			Connection con = null;
			Statement s = null;
			ResultSet r = null;
			List<String> list = new ArrayList<String>();
			try { 
				con = Tools.getCon();
				s = con.createStatement();
				r = s.executeQuery(String.format(
						"SELECT pager FROM staff_members "
						+ "WHERE pager IS NOT NULL "
						+ "AND id_staff_member IN (%s)",
					staffIds.toString().replaceAll("\\[|\\]", "")));
				while (r.next()) {
					list.add(r.getString("pager"));
				}
			} catch (Exception e) {
				LOG.error("getPagers", e);
			} finally {
				DbUtils.closeQuietly(con, s, r);
			}
			return list;
		}					
	}
	
	public class TapTask {
		private String text;
		private List<Step> steps = new ArrayList<Step>();
		public boolean deletable = true;
		public boolean markedForDeletion;
		public Integer id;
		public List<String> cancelAddresses = new ArrayList<String>();
		private final PagerTaskAction action;
		private Task task;
		
		public TapTask(EventItem event, PagerTaskAction action, Task task, boolean deletable) {
			id = event.getIdEvent();
			text = Tools.getLocationEvent(event.getBed(), event.getEventType(), action.getFormat());
			for (PagerRecipient step : action.getRecipients()) {
				Step s = new Step(step);
				steps.add(s);
				if (event.isRestored()) {
					s.time = event.getT0() + step.getOffset() * 1000;
					Connection con = null;
					PreparedStatement ps = null;
					ResultSet r = null;
					try {
						con = Tools.getCon();
						ps = con.prepareStatement(
								String.format("SELECT COUNT(*) AS processed FROM tap_log WHERE "
								+ "id_event=? AND id_task=? AND pager_task=? AND step=? AND address IN (%s)",
								s.addresses.toString().replaceAll("\\[|\\]", "")));								
						int i = 1;
						ps.setInt(i++, event.getIdEvent());
						ps.setInt(i++, task.getId());
						ps.setString(i++, action.getName());
						ps.setInt(i++, steps.indexOf(s));
						LOG.debug("RESTORE: {}", Tools.stripObject(ps));
						r = ps.executeQuery();
						r.next();
						if (r.getInt("processed") > 0) {
							s.time = 0;
						} 
					} catch (Exception e) {
						LOG.error("RESTORE: {}", e.getMessage());
					} finally {
						DbUtils.closeQuietly(con, ps, r);
					}				}
			}
			this.action = action;
			this.task = task;
			this.deletable = deletable;
		}	
	}

	private boolean running = true;
	private Map<Integer, TapTask> tapTasks = new LinkedHashMap<Integer, TapTask>();
	private static Thread thread;
	private static TapDaemon instance;	

	public static TapDaemon getInstance() { return instance; }

	public static TapDaemon createInstance() throws MalformedURLException {
		if (instance != null) return instance;
		
		instance = new TapDaemon();		
		thread = new Thread(instance);
		thread.setDaemon(true);
		thread.setName("TAP");
		thread.start();
		return instance;
	}

	public static void shutdown() {
		if (instance == null) return;
		instance.terminate();
		try {
			thread.join();
			LOG.info("TapDaemon thread stopped");
		} catch (InterruptedException e) {
			LOG.error("Shutdown", e);
		}
		instance = null;
	}

	public void terminate() {running = false;}

	public TapTask addEvent(EventItem event, PagerTaskAction action, Task task, boolean deletable) {
		synchronized(tapTasks) {
			TapTask e = new TapTask(event, action, task, deletable);
			tapTasks.put(event.getIdEvent(), e);
			LOG.info("[{}] TASK ADDED", e.id);
			return e;
		}
	}

	public void removeEvent(Integer id) {
		synchronized(tapTasks) {
			TapTask e = tapTasks.get(id);
			if (e != null) {
				if (e.deletable) {
					e.markedForDeletion = true;
					LOG.info("[{}] TASK MARKED FOR DELETION", e.id);
				} else {
					LOG.info("[{}] IGNORING DELETE REQUEST", e.id);
				}
			} else {
				LOG.warn("[{}] TASK NOT FOUND TO REMOVE", id);
			}
		}
	}

	public static class TapLogInfo {
		public final int taskId;
		public final int eventId;
		public final String pagerTask;		
		public final int step;
		public TapLogInfo(int eventId, int taskId, String pagerTask, int step) {
			this.eventId = eventId;
			this.taskId = taskId;
			this.pagerTask = pagerTask;
			this.step = step;
		}
	}
	
	@Override
	public void run() {
		LOG.info("TapDaemon thread entered");
		try {
			while (running) {			
				synchronized(tapTasks) {
					Iterator<TapTask> it = tapTasks.values().iterator();
					while (it.hasNext()) {
						TapTask e = it.next();

						if (e.markedForDeletion) {
							LOG.info("[{}] TASK DELETED", e.id);
							it.remove();
						} else {
							int finished = 0;
							for (Step s : e.steps) {
								if (s.time == 0) {
									finished++;
								} else if (s.time > System.currentTimeMillis()) {
									continue;
								} else if (s.addresses.size() == 0) {
									LOG.warn("[{}] EMPTY RECIPIENTS: {}", e.id, e.text);
									s.time = 0;
									finished++;
								} else {
									for (String a : s.addresses) {
										LOG.info("[{}] PAGING [{}]: {}", e.id, a, e.text);
										TapLogInfo logInfo = new TapLogInfo(e.id, e.task.getId(), e.action.getName(), e.steps.indexOf(s));
										InterfacesDaemon.getInstance().sendTapMessage("TAP_DAEMON", a, new StringBuffer(e.text), logInfo);
									}
									s.time = 0;
									finished++;
								}								
							}
							if (finished == e.steps.size()) {
								LOG.info("[{}] NOTHING ELSE TO DO. TASK DELETED", e.id);
								it.remove();
							}
						}						
					}
				}
				Thread.sleep(100);
			}			
		} catch (Exception exception) {
			LOG.error("TapDaemon", exception);
		}
		LOG.info("TapDaemon thread exited");
	}

}
