package com.sh.multitone.server.freeswitch;

import java.io.File;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;

import org.freeswitch.esl.client.IEslEventListener;
import org.freeswitch.esl.client.transport.event.EslEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.mycila.xmltool.XMLDoc;
import com.mycila.xmltool.XMLTag;
import com.sh.multitone.server.SystemBootstrap;
import com.sh.multitone.server.VoxPathServiceImpl;
import com.sh.multitone.server.daemons.AlarmsDaemon;
import com.sh.multitone.server.freeswitch.BroadcastRequest.BroadcastStatus;
import com.sh.multitone.server.freeswitch.EslPool.EslApi;
import com.sh.multitone.server.freeswitch.EslPool.EslClient;
import com.sh.multitone.server.freeswitch.FreeSwitchTask.TaskStates;
import com.sh.multitone.server.handset.HandsetTaskManager;
import com.sh.multitone.server.util.AlarmConnectionEmail;
import com.sh.multitone.server.util.Config;
import com.sh.multitone.server.util.DbUtils;
import com.sh.multitone.server.util.Tools;
import com.sh.multitone.shared.Alarm.AlarmTypes;
import com.sh.multitone.shared.MetaException;

public class FreeSwitchController implements IEslEventListener {
	private static final Logger LOG = LoggerFactory.getLogger(FreeSwitchController.class.getName());
	private static final int STATUS_INTERVAL = 1000;
	private String localIp = "";
	private String gatewayIp = "";

	private boolean eslEnabled = false;
	private String lastStatus = null;
	private int errors = 0;
	private AlarmConnectionEmail alarmConfig;

	private class StatusTimer implements Runnable {
		private boolean running = true;
		private EslClient client = null;
		private long lastStatusCheck = System.currentTimeMillis();
		@Override
		public void run() {
			try {
				while(running) {
					if (eslEnabled) {
						try {
							if (client == null) {
								client = EslPool.getClient();							
								try { refreshDialplan(); } catch (Exception e) { }
								//							refreshDirectory();				
//								client.get().setEventSubscriptions(EventFormat.PLAIN, "all");						
								client.get().addEventListener(FreeSwitchController.this);
								client.get().setEventSubscriptions("plain", "all custom");
								client.execute("eval", "${local_ip_v4}");
								localIp = client.getLastResult().getFirst();
								gatewayIp = getGatewayIp();
								alarm(null);
								continue;
							} else if (System.currentTimeMillis() - lastStatusCheck >= STATUS_INTERVAL){
								lastStatusCheck = System.currentTimeMillis();
								client.execute(new EslApi("show", "status"), true);
								lastStatus = client.getLastResult().asString();
								client.execute(new EslApi("sofia", "status"), true);
								lastStatus += "\n" + client.getLastResult().asString();		
								client.clearResults();
							}

							processCallRequests();
							processTaskRequests();
						} catch (Exception e) {
							if (e instanceof MetaException) {
								LOG.error("StatusTimer: {}", e.getMessage());
							} else {
								LOG.error("StatusTimer", e);
							}
							try {client.get().cancelEventSubscriptions();}catch(Exception ee){}
							try {client.returnToPool();}catch(Exception ee){}
							client = null;
							lastStatus = null;
							alarm(e instanceof NullPointerException ? "Falha na configuração" : e.getMessage());
						}
					}						
					Thread.sleep(client == null ? 1000 : 300);
				}
			} catch (InterruptedException e) {				
				LOG.error("StatusTimer Thread", e);
				try {client.get().cancelEventSubscriptions();}catch(Exception ee){}
				try {client.returnToPool();}catch(Exception ee){}
				lastStatus = null;
				client = null;				
			}
		}

		private String getGatewayIp() {
			try {
				client.execute(new EslApi("sofia", "xmlstatus gateway default"));
				XMLTag doc = XMLDoc.from(client.getLastResult().asString());
				return doc.getText("//realm");
			} catch (Exception e) {
				LOG.warn("getGatewayIp", e.getMessage());
				return "";
			}

		}

		public void terminate() {running = false;}
	}

	private StatusTimer timer;
	private Thread thread;		
	private Map<Integer, BroadcastRequest> requests = new LinkedHashMap<Integer, BroadcastRequest>();
	private int requestId;	
	private Map<Integer, FreeSwitchTask> tasks = new HashMap<Integer, FreeSwitchTask>();
	
	private static FreeSwitchController instance;

	public static FreeSwitchController getInstance() { return instance; }

	public static boolean createInstance() {
		if (instance != null) return false;
		EslPool.createInstance();
		instance = new FreeSwitchController();
		return true;
	}

	public static void shutdown() {
		if (instance == null) return;
		try {
			instance.timer.terminate();
			instance.thread.join();
			EslPool.shutdown();
			instance = null;
			LOG.info("Status thread stopped");
		} catch (InterruptedException e) {
			LOG.error("Shutdown", e);
		}
	}

	private FreeSwitchController() {
		try { eslEnabled = Boolean.parseBoolean(Config.get("freeswitch.esl")); } catch (Exception e) {}
		if (!eslEnabled) {
			lastStatus = "CONEXÃO ESL DESABILITADA";
			LOG.warn("ESL CONNECTION IS DISABLED. BROADCASTS WILL BE IGNORED!");
		}
		alarmConfig = new AlarmConnectionEmail(AlarmTypes.IFACE_FS);

		timer = new StatusTimer();
		thread = new Thread(timer);
		thread.setDaemon(true);
		thread.setName("StatusTimer");
		thread.start();		
	}

//	public void reloadConfig() {
//		alarmConfig = new AlarmConnectionEmail(AlarmTypes.IFACE_FS);
//		synchronized(requests) {
//			requests.clear();
//			errors = 0;
//		}
//	}		

	private void alarm(String error) {
		if (error != null) {
			errors++;
			if (errors < alarmConfig.retries) return;

			long now = System.currentTimeMillis();
			if (alarmConfig.lastSentEmail != 0) {
				long elapsedHours = (now - alarmConfig.lastSentEmail) / 3600000;
				if (elapsedHours < alarmConfig.repeat) {
					return;
				}
			}

			Map<String,String> vars = new HashMap<String,String>();
			vars.put("$error", error);

			AlarmsDaemon.getInstance().alarm(alarmConfig, true, vars);
			alarmConfig.lastSentEmail = now;
		} else {		
			errors = 0;
			alarmConfig.lastSentEmail = 0;
			Map<String,String> vars = new HashMap<String,String>();
			vars.put("$error", "Conexão restaurada");
			AlarmsDaemon.getInstance().alarm(alarmConfig, false, vars);
		}
	}

	public String getStatus() { return lastStatus; }

	int isMemberBusy(int requestId, String destination) {
		for (BroadcastRequest r : requests.values()) {
			if (r.getId() == requestId) return 0;
			BroadcastMember m = r.getMembers().get(destination);
			if (m == null) continue;
			if (m.getStatus() != BroadcastStatus.FINISHED) return r.getId();
		}
		return 0;
	}

	public int addBroadcast(List<String> destinations, String sms, String audio) {
		synchronized(requests) {			
			BroadcastRequest r = new BroadcastRequest(++requestId, destinations, sms, audio);
			requests.put(r.getId(), r);
			LOG.info("[{}] {} BROADCAST CREATED", r.getId(), r.getMembers().values());
			return r.getId();
		}
	}

	public void removeBroadcast(int requestId) {
		synchronized(requests) {
			BroadcastRequest r = requests.get(requestId);
			if (r == null) {
				LOG.info("[{}] BROADCAST ALREADY FINISHED", requestId);
				return;
			}
			r.stop();
			requests.remove(requestId);
			LOG.info("[{}] {} BROADCAST CANCELED", r.getId(), r.getMembers().values());
		}
	}
	
	private int getNextId() { return ++requestId; }

	public int addTask(int retries, int retryTimeout, String app, String ... args) {
		synchronized(tasks) {
			int id = getNextId();
			FreeSwitchTask task = new FreeSwitchTask(id, retries, retryTimeout, app, args);
			tasks.put(id, task);
			LOG.info("[{}] TASK CREATED: [{}] [{}]", task.getId(), app, args);
			return id;
		}
	}
	
	public void removeTask(int id) {
		synchronized(tasks) {
			tasks.remove(id);
			LOG.info("[{}] TASK REMOVED", id);
		}
	}

	private void processTaskRequests() {
		synchronized(tasks) {
			Iterator<Entry<Integer, FreeSwitchTask>> it = tasks.entrySet().iterator();
			while (it.hasNext()) {
				FreeSwitchTask task = it.next().getValue();
				if (task.isPending()) {
					task.run();
				}
			}
		}
	}
	
	private void processTaskResponse(EslEvent event) {
		synchronized(tasks) {
			try {
				int id = Integer.parseInt(event.getEventHeaders().get("task_id"));
				String result = event.getEventHeaders().get("task_result");
				if ("OK".equals(result)) {
					tasks.remove(id);
				} else {
					FreeSwitchTask task = tasks.get(id);
					if (task != null) {
						task.setLastError(result);
						if (task.getState() == TaskStates.FAILED) {
							tasks.remove(id);
						}
					}
				}
			} catch (Exception e) {
				LOG.error("processTaskResponse", e);
			}
		}
	}
	
	private void processCallRequests() {
		synchronized(requests) {
			Iterator<Entry<Integer, BroadcastRequest>> it = requests.entrySet().iterator();
			while (it.hasNext()) {
				BroadcastRequest r = it.next().getValue();
				if (r.isFinished()) {
					it.remove();
					LOG.info("[{}] {} BROADCAST FINISHED", r.getId(), r.getMembers().values());
				} else {
					r.step();
				}
			}
		}
	}

	private void processCallResponse(EslEvent event) {
		try {
			int requestId = Integer.parseInt(event.getEventHeaders().get("bcst_request"));
			String destination = event.getEventHeaders().get("bcst_destination");
			String result = event.getEventHeaders().get("bcst_result");

			synchronized(requests) {
				BroadcastRequest r = requests.get(requestId);
				if (r == null) {
					LOG.warn("[{}] Invalid request", requestId);
					return;
				}

				BroadcastMember m = r.getMembers().get(destination);
				if (m == null) {
					LOG.warn("[{}] Invalid member", destination);
					return;
				}

				m.setStatus("OK".equals(result) ? BroadcastStatus.FINISHED : BroadcastStatus.ERROR);
				LOG.info("[{}:{}]", r.getId(), m);
				if (m.getStatus() == BroadcastStatus.FINISHED) {
					String sms;
					if (HandsetTaskManager.getInstance().isKnown(destination)) {
						sms = String.format("SIP|0000|%s@%s|%s|text/plain", m.getDestination(), localIp, r.getSms()); 							
					} else {
						sms = String.format("SIP|0000|external/sip:%s@%s|%s|text/plain", m.getDestination(), gatewayIp, r.getSms());
					}
					EslPool.execute(new EslApi("chat", sms));
				}
			}
		} catch (Exception e) {
			LOG.error("processCallResponse", e);
		}
	}

	private void processCallProgress(EslEvent event) {
		try {
			int requestId = Integer.parseInt(event.getEventHeaders().get("bcst_request"));
			String destination = event.getEventHeaders().get("bcst_destination");
			String uuid = event.getEventHeaders().get("bcst_uuid");
			synchronized(requests) {
				BroadcastRequest r = requests.get(requestId);
				if (r == null) {
					LOG.warn("[{}] Invalid request", requestId);
					return;
				}

				BroadcastMember m = r.getMembers().get(destination);
				if (m == null) {
					LOG.warn("[{}] Invalid member", destination);
					return;
				}

				m.setUuid(uuid);
				m.setStatus(BroadcastStatus.PROGRESS);
				LOG.info("[{}:{}]", r.getId(), m);
			}
		} catch (Exception e) {
			LOG.error("processCallProgress", e);
		}
	}

	@Override
	public void backgroundJobResultReceived(EslEvent event) {
	}

	@Override
	public void eventReceived(EslEvent event) {
		if ("CUSTOM".equals(event.getEventName()) && "multitone_task".equals(event.getEventHeaders().get("Event-Subclass"))) {
			dumpEsl(event);
			processTaskResponse(event);
		} else if ("CUSTOM".equals(event.getEventName()) && "bcst_progress".equals(event.getEventHeaders().get("Event-Subclass"))) {
			dumpEsl(event);
			processCallProgress(event);
		} else if ("CUSTOM".equals(event.getEventName()) && "bcst_result".equals(event.getEventHeaders().get("Event-Subclass"))) {
			dumpEsl(event);
			processCallResponse(event);
		} else {
			dumpEsl(event);
		}

	}
//	@Override
//	public void onEslEvent(Context context, EslEvent event) {
//		if ("CUSTOM".equals(event.getEventName()) && "bcst_progress".equals(event.getEventHeaders().get("Event-Subclass"))) {
//			dumpEsl(event);
//			processCallProgress(event);
//		} else 	if ("CUSTOM".equals(event.getEventName()) && "bcst_result".equals(event.getEventHeaders().get("Event-Subclass"))) {
//			dumpEsl(event);
//			processCallResponse(event);
//		}
//	}

	private void dumpEsl(EslEvent event, String ... filters) {
		if (!LOG.isTraceEnabled()) return;

		if (filters.length == 0 || filterMatches(event, filters)) {
			LOG.trace("------------- {} -------------------", event.getEventName());
			LOG.trace(event.getEventBodyLines().toString());
			for (String key : event.getEventHeaders().keySet()) {
				String h = event.getEventHeaders().get(key);
				LOG.trace("{}: {}", key, h);
			}
		}
	}

	private boolean filterMatches(EslEvent event, String ... filters) {
		for (String f : filters) {
			if (f == null || f.isEmpty()) continue;
			int pos = f.indexOf('=');
			String key = null;
			String value;
			if (pos == -1) {
				if (event.getEventHeaders().values().contains(f)) {
					return true;
				}
			} else if (pos + 1 == f.length() - 1) {
				key = f.substring(0, pos);
				if (event.getEventHeaders().containsKey(key)) {
					return true;
				}
			} else {
				key = f.substring(0, pos);
				value = f.substring(pos + 1);
				String match = event.getEventHeaders().get(key); 
				if (match != null && match.contains(value)) {
					return true;
				}
			}
		}

		return false;
	}

	public void refreshDialplan() throws MetaException {
		createDefaultDialplan();
		updateConsolesDialplan();
	}
	
	private String createRrtApp() {
		Connection con = null;
		PreparedStatement ps = null;
		ResultSet r = null;
		
		try {
			con = Tools.getCon();
			ps = con.prepareStatement("SELECT * FROM vp_apps WHERE id_vp_app=?");
			ps.setString(1, Config.get("freeswitch.rrt.app"));
			LOG.debug(Tools.stripObject(ps));
			r = ps.executeQuery();
			if (!r.next()) return null;
			VoxPathServiceImpl.saveApp(r.getString("vp_app"), r.getString("code"));
			return r.getString("vp_app");
		} catch (Exception e) {
			LOG.error(Tools.stripObject(ps), e);
			return null;
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}
	private void createDefaultDialplan() throws MetaException {
		try {
			String xml = Config.get("freeswitch.path") + "conf/dialplan/default/multitone.xml";
			File fXmlFile = new File(xml);
	
			XMLTag doc = XMLDoc.from(fXmlFile, true);
			
			doc.gotoTag("//X-PRE-PROCESS[@cmd='set']").setAttribute("data", "rauland_msc_ip=" + Config.get("freeswitch.rauland.ip"));
			doc.gotoTag("//extension[@name='rrt']/condition[@field='destination_number']").setAttribute("expression", Config.get("freeswitch.rrt.diaplan"));
			doc.gotoTag("//action[@application='javascript']").setAttribute("data", "shvp/shvp.js " + createRrtApp());
			if (SystemBootstrap.settings.isRaulandSip()) {
				doc.gotoTag("//extension[@name='rauland_sip']/condition[@field='destination_number']").setAttribute("expression", Config.get("sip.destination"));				
			}
			Tools.saveXml(doc, fXmlFile);
			EslPool.execute("reloadxml");
		} catch (Exception e) {
			LOG.error("createDefaultDialplan", e);
			throw new MetaException(e.getMessage());
		}
	}
	
	public void updateConsolesDialplan() throws MetaException {
		Connection con = null;
		Statement s = null;
		ResultSet r = null;
		try {
			con = Tools.getCon();
			s = con.createStatement();
			r = s.executeQuery("SELECT * FROM view_console_beds WHERE extension IS NOT NULL ORDER BY id_console, CHAR_LENGTH(extension)");

			XMLTag doc = XMLDoc.newDocument(true).addRoot("include");
			while (r.next()) {
				doc.addTag("extension")
					.addAttribute("name", r.getString("console") + "-" + r.getString("extension"))
						.addTag("condition")
								.addAttribute("field", "caller_id_number")
								.addAttribute("expression", "^" + r.getString("sip_user") + "$")
						.gotoParent()
						.addTag("condition")
							.addAttribute("field", "destination_number")
							.addAttribute("expression", "^" + r.getString("extension") + "$")
							.addTag("action")
								.addAttribute("application", "bridge")
								.addAttribute("data", String.format("sofia/internal/sip:%s@${rauland_msc_ip}", r.getString("rauland_sip_user")))
							.gotoParent()
						.gotoParent()
					.gotoParent();
			}
			
			String xml = Config.get("freeswitch.path") + "conf/dialplan/default/multitone/consoles.xml";
			File fXmlFile = new File(xml);
			Tools.saveXml(doc, fXmlFile);
			EslPool.execute("reloadxml");		
			
		} catch (Exception e) {
			LOG.error("updateConsolesDialPlan", e);
			throw new MetaException(e.getMessage());
		}
	}

}
