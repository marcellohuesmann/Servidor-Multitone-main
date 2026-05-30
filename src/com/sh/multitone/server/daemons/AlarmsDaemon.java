package com.sh.multitone.server.daemons;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.extjs.gxt.ui.client.data.BaseModel;
import com.sh.multitone.server.DesktopClientSocket;
import com.sh.multitone.server.BackendServiceImpl;
import com.sh.multitone.server.util.AlarmEmail;
import com.sh.multitone.server.util.Config;
import com.sh.multitone.server.util.Mailer;
import com.sh.multitone.shared.Alarm.AlarmTypes;
import com.sh.multitone.shared.MailSettings;
import com.sh.multitone.shared.MailSettings.MailSecurity;

public class AlarmsDaemon {
	private static final Logger LOG = LoggerFactory.getLogger(AlarmsDaemon.class.getName());
		
	private static AlarmsDaemon instance = null;
	public static AlarmsDaemon createInstance() { return instance == null ? (instance = new AlarmsDaemon()) : null; }
	public static AlarmsDaemon getInstance() { return instance; }
	public static void shutdown() { 
		if (instance == null) return;
		try {
			if (instance.executor != null) instance.executor.shutdownNow();
			instance = null;
			LOG.info("Alarms Daemon finished");
		} catch (Exception e) {
			LOG.error("Shutdown", e);
		}
	}
	
	private class AsyncMail implements Callable<Boolean> {
		private MailSettings ms;
		private String to;
		private String cc;
		private String bcc;
		private String subject;
		private String content;
		private int alarmId;
		public AsyncMail(MailSettings ms, String to, String cc, String bcc, String subject, String content, int alarmId) {
			this.ms = ms;
			this.to = to;
			this.cc = cc;
			this.bcc = bcc;
			this.subject = subject;
			this.content = content;
			this.alarmId = alarmId;
		}

		@Override
		public Boolean call() throws Exception {
			String result = "";
			try {
				LOG.debug("Sending [{}] [{}] [{}] [{}]", to, cc, bcc, subject);
				Mailer.send(ms, to, cc, bcc, subject, content);
				return true;
			} catch (Exception e) {
				LOG.error("Sending [{}] [{}] [{}] [{}] failed: {}", to, cc, bcc, subject, e.getMessage());
				result = e.getMessage();
			}
			if (alarmId > 0) BackendServiceImpl.updateAlarmEvent(alarmId, result);
			return result.isEmpty();
		}		
	}
	
	private ExecutorService executor = Executors.newCachedThreadPool(); 

	private AlarmsDaemon() { }
	
	public void alarm(AlarmEmail ae, boolean alarm, Map<String,String> vars) {
		
		try {			
			// Create db alarm
			int alarmId = BackendServiceImpl.createAlarmEvent(ae.type, alarm, vars);
			
			// Websockets
			BaseModel m = new BaseModel();
			m.set("type", "ALARM");
			m.set("id", ae.type.getId());
			m.set("desc", ae.type.getText());
			m.set("alarm", alarm);
			m.set("date", new SimpleDateFormat("dd/MM/yyyy HH:mm:ss").format(new Date()));			
			BaseModel m2 = new BaseModel();
			for (String key : vars.keySet()) {
				String value = vars.get(key);
				m2.set(AlarmTypes.getVarDesc(key), value);
			}
			m.set("data", m2);
			List<String> orderedKeys = new ArrayList<String>();
			for (String key : ae.type.getVars()) {
				orderedKeys.add(AlarmTypes.getVarDesc(key));
			}
			m.set("orderedKeys", orderedKeys.toString().replaceAll("\\[|\\]", ""));
			DesktopClientSocket.broadcastAlarm(m);
			
			// Send e-mail?
			if (ae == null || !ae.enabled) return;
			
			// E-mail settings
			MailSettings ms = new MailSettings();
			ms.setServer(Config.get("email.server"));
			ms.setPort(Integer.parseInt(Config.get("email.port")));
			ms.setSecurity(MailSecurity.valueOf(Config.get("email.security")));
			ms.setUser(Config.get("email.user"));
			ms.setPassword(Config.get("email.password"));
			ms.setFrom(Config.get("email.from"));
			
			// E-mail data
			String subject = alarm ? ae.subject : ae.subjectRestore;
			String content = alarm ? ae.text : ae.textRestore;
			
			if (subject == null) subject = "";
			if (content == null) content = "";
			
			// Replace vars;
			for (String key : vars.keySet()) {
				String value = vars.get(key);			
				subject = subject.replace(key, value);
				content = content.replace(key, value);
			}
			executor.submit(new AsyncMail(ms, ae.to, ae.cc, ae.bcc, subject, content, alarmId));
		} catch (Exception e) {
			LOG.error("alarm", e);
		}
	}
	
	public void sendMail(String to, String cc, String bcc, String subject, String content) {
		MailSettings ms = new MailSettings();
		ms.setServer(Config.get("email.server"));
		ms.setPort(Integer.parseInt(Config.get("email.port")));
		ms.setSecurity(MailSecurity.valueOf(Config.get("email.security")));
		ms.setUser(Config.get("email.user"));
		ms.setPassword(Config.get("email.password"));
		ms.setFrom(Config.get("email.from"));

		executor.submit(new AsyncMail(ms, to, cc, bcc, subject, content, 0));
	}
}
