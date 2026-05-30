package com.sh.multitone.server.util;

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Collection;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.TreeSet;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.sh.multitone.shared.Alarm.AlarmTypes;
import com.sh.multitone.shared.SurgeryMap.SurgeryRoomStates;
import com.sh.multitone.shared.SurgeryNotification.NotificationTypes;
import com.sh.multitone.shared.SurgeryStep.SurgerySteps;

public class Config {
	private static final Logger LOG = LoggerFactory.getLogger(Config.class.getName());

	private static final String PROP_FILE = "multitone.properties";
	private static final String ENV_PROP_PATH = "multitone_config_path";
	private static Properties prop;
	public static String path;

	public static class ConfigSetting {
		public final String key;
		public final Class<?> klass;
		public final String def;

		public ConfigSetting(String key, Class<?> klass, String def) {
			this.key = key;
			this.klass = klass;
			this.def = def;
		}
	}

	private static final Map<String, ConfigSetting> map = new HashMap<String, ConfigSetting>();

	@SuppressWarnings("serial")
	public static void create(String path) {
		String envPath = System.getProperty(ENV_PROP_PATH);
		if (envPath != null) {
			if (!envPath.endsWith("/")) envPath += "/";
			Config.path = envPath;
		} else {		
			Config.path = path;
		}
		prop = new Properties() {
			@Override
			public synchronized Enumeration<Object> keys() {
				return Collections.enumeration(new TreeSet<Object>(
						super.keySet()));
			}
		};

		add("email.server", String.class, "smtp.email.com.br");
		add("email.port", Integer.class, "587");
		add("email.security", String.class, "STARTTLS");
		add("email.user", String.class, "user");
		add("email.password", String.class, "password");
		add("email.from", String.class, "user@email.com.br");

		add("interfaces", String.class, "");
		add("interfaces.reconnectInterval", Integer.class, "30");
		add("interfaces.heartBeatInterval", Integer.class, "30");
		add("interfaces.heartBeatTimeout", Integer.class, "5");

		add("readers.doubleReadInterval", Integer.class, "5");
		add("readers.maxPresenceTime", Integer.class, "60");
		add("readers.generateRaulandEvent", Boolean.class, "false");
		add("readers.cancelRaulandEvent", Boolean.class, "false");
		add("readers.callTimeout", Integer.class, "3");
		add("readers.eventTypeId", Integer.class, "");

		add("rbi.address", String.class, "127.0.0.1");
		add("rbi.port", Integer.class, "2031");
		add("rbi.heartBeatInterval", Integer.class, "30");
		add("rbi.heartBeatBadge", String.class, "HEARTBEAT");
		add("rbi.heartBeatLocation", String.class, "999");
		add("rbi.useNameAsBadgeID", Boolean.class, "true");
		add("rbi.useRtlsBadgePool", Boolean.class, "false");

		add("mv.enabled", Boolean.class, "false");
		add("mv.ws", String.class, "http://localhost/MvSimul/unidata?wsdl");
		add("mv.identificacaoCliente", String.class, "01745428000126");
		add("mv.empresaDestino", Integer.class, "1");
		add("mv.empresaOrigem", Integer.class, "2");
		add("mv.sistemaDestino", String.class, "SOULMV");
		add("mv.sistemaOrigem", String.class, "MULTITONE");
		add("mv.usuario", String.class, "usuario");
		add("mv.senha", String.class, "senha");
		add("mv.type", String.class, "UNIDAC");
		add("mv.ignoreErrors", Boolean.class, "false");
		add("mv.autoEmptyOnError", Boolean.class, "false");
		add("mv.autoEmpty", Boolean.class, "false");
		add("mv.maxDeltaSecs", Integer.class, "1800");
		add("mv.dbenabled", Boolean.class, "false");
		add("mv.dbserver", String.class, "localhost:1521");
		add("mv.dbuser", String.class, "usuario");
		add("mv.dbpwd", String.class, "senha");
		add("mv.dbname", String.class, "mv");
		add("mv.dbreadonly", Boolean.class, "false");
		add("mv.skipSurgeriesSynch", Boolean.class, "false");
		add("mv.versaoXML", String.class, "1");
		add("mv.servico", String.class, "ATUALIZA_STATUS_LEITO");
		add("sip.destination", String.class, "RGSOUT");
		add("sip.delay", Integer.class, "3");
		add("sip.pattern", String.class, "^(\\d\\d)(.*?)(?:\\_(.*?))?\\s(.*)$");
		add("sip.cancelPattern", String.class, "^(.+)?Cancel$");

		add("tap.delay", Integer.class, "3");
		add("tap.pattern", String.class, "^(\\d\\d)(.*?)(?:\\:(.*?))?\\s(.*)$");
		add("tap.cancelPattern", String.class, "^(.+)?Cancel$");

		add("tap.re.maxAddressLength", Integer.class, "3");
		add("tap.re.prefix", String.class, "");
		add("tap.re.settings", String.class, "Transmissor,0,127.0.0.1,10001");
		add("tap.re.ttl", Integer.class, "1");

		add("performance.times", String.class, "90,180,270,360,450,540");

		add("maintenance.time", Integer.class, "3");
		add("maintenance.events", Integer.class, "0");
		add("maintenance.handset_events", Integer.class, "0");
		add("maintenance.transports", Integer.class, "0");
		add("maintenance.alarms", Integer.class, "60");
		add("maintenance.handset_log", Integer.class, "15");

		add("freeswitch.esl", Boolean.class, "true");
		add("freeswitch.host", String.class, "localhost");
		add("freeswitch.port", Integer.class, "8021");
		add("freeswitch.pwd", String.class, "ClueCon");
		add("freeswitch.timeout", Integer.class, "2");
		add("freeswitch.path", String.class, "C:/Program Files/FreeSWITCH/");
		add("freeswitch.rrt.diaplan", String.class, "^(\\*\\d{4})$");
		add("freeswitch.rrt.app", Integer.class, "1");
		add("freeswitch.rauland.ip", String.class, "127.0.0.1");

		add("sp.url", String.class, "");
		add("sp.fontWidthRatio", Integer.class, "5");
		add("sp.fontMultiplier", Integer.class, "100");

		add("mc.pattern", String.class, "^(.*?)\\:(.*?)(?:\\:(.*?))?\\s(.*)$");

		add("console.web_server", String.class, "127.0.0.1");
		add("console.sip_server", String.class, "127.0.0.1");
		// add("console.events_line", Integer.class, "");
		add("console.events_softkey", Integer.class, "2");
		add("console.priority.0", String.class, ",GREEN,OFF,OFF,10");
		add("console.priority.1", String.class,
				"rauland_chamada,GREEN,ON,ON,10");
		add("console.priority.2", String.class,
				"rauland_chamada,GREEN,SLOWFLASH,ON,10");
		add("console.priority.3", String.class,
				"rauland_chamada,GREEN,FASTFLASH,ON,10");
		add("console.priority.4", String.class,
				"rauland_pera_fora,ORANGE,ON,SLOWFLASH,10");
		add("console.priority.5", String.class,
				"rauland_pera_fora,ORANGE,SLOWFLASH,SLOWFLASH,10");
		add("console.priority.6", String.class,
				"rauland_pera_fora,ORANGE,FASTFLASH,SLOWFLASH,10");
		add("console.priority.7", String.class,
				"rauland_codigo_amarelo,RED,ON,FASTFLASH,10");
		add("console.priority.8", String.class,
				"rauland_codigo_azul,RED,SLOWFLASH,FASTFLASH,10");
		add("console.priority.9", String.class,
				"rauland_codigo_azul,RED,FASTFLASH,FASTFLASH,10");

		add("marquee.connect_timeout", Integer.class, "2");
		add("marquee.response_timeout", Integer.class, "5");
		add("marquee.refresh_interval", Integer.class, "60");
		add("marquee.speed", Integer.class, "3");
		add("marquee.first_transition", String.class, "SCROLL_UP");
		add("marquee.transition", String.class, "SCROLL_DOWN");
		add("marquee.delay", Integer.class, "1");

		add("smarthospitality.port", Integer.class, "10000");
		add("smarthospitality.callTimeout", Integer.class, "5");
		add("smarthospitality.eventTimeout", Integer.class, "5");
		add("smarthospitality.whiteList", String.class, ".*");
		add("smarthospitality.ignoreErrors", Boolean.class, "false");
		add("smarthospitality.verifyEvent", Boolean.class, "true");

		Map<String, Boolean> alarms = new HashMap<String, Boolean>();
		for (AlarmTypes a : AlarmTypes.values())
			if (a.isPreference())
				alarms.put(a.getKey(), a.isConnection());
		for (String key : alarms.keySet()) {
			add("alarm." + key + ".enabled", Boolean.class, "false");
			if (alarms.get(key)) {
				add("alarm." + key + ".retries", Integer.class, "1");
				add("alarm." + key + ".repeat", Integer.class, "1");
			}
			add("alarm." + key + ".to", String.class, "");
			add("alarm." + key + ".cc", String.class, "");
			add("alarm." + key + ".bcc", String.class, "");
			add("alarm." + key + ".subject", String.class, "");
			add("alarm." + key + ".subject_restore", String.class, "");
		}

		add("location.default", String.class, "$u/$w-$r:$b");

		add("api.toggleEvent", String.class, "false");
		add("api.dontDisableOnToggle", String.class, "false");
		add("api.whiteList", String.class, ".*");
		add("api.eventUrl", String.class, "");

		add("sl.host", String.class, "127.0.0.1");
		add("sl.user", String.class, "GW-DECT/admin");
		add("sl.password", String.class, "ip6000");
		add("sl.delete_delay", Integer.class, "15000");
		add("sl.max_processes", Integer.class, "4");
		add("sl.resend_timeout", Integer.class, "3000");
		add("sl.response_timeout", Integer.class, "10000");
		add("sl.out_of_range_timeout", Integer.class, "30000");
		add("sl.text_call_timeout", Integer.class, "30000");
		add("sl.member_request_timeout", Integer.class, "30000");
		add("sl.login_handset_poll", Integer.class, "60");
		add("sl.logout_handset_poll", Integer.class, "300");
		add("sl.alarm_retry_config", Boolean.class, "true");
		add("sl.attach_task_delete_hours", Integer.class, "72");
		add("sl.delete_validity_minutes", Integer.class, "60");

		add("hl7.serverPort", Integer.class, "20000");
		add("hl7.forward.enabled", Boolean.class, "false");
		add("hl7.forward.serverName", String.class, "localhost");
		add("hl7.forward.serverPort", Integer.class, "20000");
		add("hl7.forward.useTls", Boolean.class, "false");
		add("hl7.forward.facility", String.class, "MultitoneServer");
		add("hl7.forward.ackTimeoutMs", Integer.class, "5000");
		add("hl7.adt.enabled", Boolean.class, "false");
		add("hl7.adt.roomId", String.class, "PV1-3-3");
		add("hl7.adt.roomName", String.class, "PV1-3-2");

		add("custom.logo", String.class, "logo-login.png");
		add("custom.title", String.class, "Multitone");

		String transportSetup = "{\"finishedScreen\":{\"icon\":0,\"color\":1,\"text\":\"ENCERRADO\",\"tone\":1,\"pattern\":1,\"volume\":0,\"responses\":0,\"vibrate\":false,\"enabled\":true,\"screens\":{}},\"discardedScreen\":{\"icon\":0,\"color\":1,\"text\":\"MÍNIMO ATINGIDO\",\"tone\":1,\"pattern\":1,\"volume\":0,\"responses\":0,\"vibrate\":false,\"enabled\":true,\"screens\":{}},\"initialScreen\":{\"icon\":0,\"color\":1,\"text\":\"Aceitar?\",\"tone\":1,\"pattern\":1,\"volume\":1,\"responses\":10,\"vibrate\":false,\"enabled\":true,\"screens\":{\"2\":{\"icon\":0,\"color\":1,\"text\":\"Iniciado?\",\"tone\":1,\"pattern\":1,\"volume\":1,\"responses\":16,\"vibrate\":false,\"enabled\":true,\"screens\":{\"16\":{\"icon\":0,\"color\":1,\"text\":\"Finalizado?\",\"tone\":1,\"pattern\":1,\"volume\":1,\"responses\":64,\"vibrate\":false,\"enabled\":true,\"screens\":{\"64\":{\"icon\":0,\"color\":1,\"text\":\"Concluído\",\"tone\":1,\"pattern\":1,\"volume\":0,\"responses\":0,\"vibrate\":false,\"enabled\":true,\"screens\":{}}}}}},\"8\":{\"icon\":0,\"color\":1,\"text\":\"Rejeitado\",\"tone\":1,\"pattern\":1,\"volume\":0,\"responses\":0,\"vibrate\":false,\"enabled\":true,\"screens\":{}}}},\"supervisor\":{\"supervisorNotification\":{\"START_DELAY\":{\"handsetScreen\":{\"icon\":0,\"color\":1,\"text\":\"Atraso para início\",\"tone\":1,\"pattern\":1,\"volume\":1,\"responses\":0,\"vibrate\":false,\"enabled\":true,\"screens\":{}},\"email\":{\"map\":{},\"allowNestedValues\":true}},\"TRANSPORT_DELAY\":{\"handsetScreen\":{\"icon\":0,\"color\":1,\"text\":\"Atraso no transporte\",\"tone\":1,\"pattern\":1,\"volume\":1,\"responses\":0,\"vibrate\":false,\"enabled\":true,\"screens\":{}},\"email\":{\"map\":{},\"allowNestedValues\":true}},\"TOTAL_REJECTION\":{\"handsetScreen\":{\"icon\":0,\"color\":1,\"text\":\"Rejeição total\",\"tone\":1,\"pattern\":1,\"volume\":1,\"responses\":0,\"vibrate\":false,\"enabled\":true,\"screens\":{}},\"email\":{\"map\":{},\"allowNestedValues\":true}},\"FINISH_TOO_EARLY\":{\"handsetScreen\":{\"icon\":0,\"color\":1,\"text\":\"Finalização incorreta\",\"tone\":1,\"pattern\":1,\"volume\":1,\"responses\":0,\"vibrate\":false,\"enabled\":true,\"screens\":{}},\"email\":{\"map\":{},\"allowNestedValues\":true}},\"ACCEPT_DELAY\":{\"handsetScreen\":{\"icon\":0,\"color\":1,\"text\":\"Atraso para aceite\",\"tone\":1,\"pattern\":1,\"volume\":1,\"responses\":0,\"vibrate\":false,\"enabled\":true,\"screens\":{}},\"email\":{\"map\":{},\"allowNestedValues\":true}},\"FINISH_DELAY\":{\"handsetScreen\":{\"icon\":0,\"color\":1,\"text\":\"Atraso para finalização\",\"tone\":1,\"pattern\":1,\"volume\":1,\"responses\":0,\"vibrate\":false,\"enabled\":true,\"screens\":{}},\"email\":{\"map\":{},\"allowNestedValues\":true}},\"NO_AGENT\":{\"handsetScreen\":{\"icon\":0,\"color\":1,\"text\":\"Nenhum agente logado\",\"tone\":1,\"pattern\":1,\"volume\":1,\"responses\":0,\"vibrate\":false,\"enabled\":true,\"screens\":{}},\"email\":{\"map\":{},\"allowNestedValues\":true}}},\"supervisorGroupId\":0,\"maxAccept\":0,\"maxStart\":0,\"maxFinish\":0,\"minFinish\":0},\"scripts\":{\"RESPONSE_RECEIVED\":\"importPackage(com.sh.multitone.server.util);\\n\\nif (MEMBER.getCurrent().getResponse() \\u003d\\u003d SL.R_ACCEPT) {\\n    var e \\u003d TASK.getUser();\\n    var display \\u003d \\\"[P$p] $rb0 \\u003e\\u003e $rb1 | $i | $n | $d | $r | $y | $o\\\";\\n    display \\u003d Tools.getTransportLocation(0, e.getBed0(), display);\\n    display \\u003d Tools.getTransportLocation(1, e.getBed1(), display);\\n    display \\u003d display.replace(\\\"$i\\\", e.getTransportRequest().getPatientId() + \\\"\\\");\\n    display \\u003d display.replace(\\\"$r\\\", e.getTransportReason());\\n    display \\u003d display.replace(\\\"$y\\\", e.getTransportType());\\n    display \\u003d display.replace(\\\"$n\\\", e.getTransportRequest().getPatientName());\\n    display \\u003d display.replace(\\\"$p\\\", e.getTransportRequest().getPriority() + \\\"\\\");\\n    if (e.getTransportRequest().getPatientBirthDate() \\u003d\\u003d null || e.getTransportRequest().getPatientBirthDate().isEmpty()) {\\n        display \\u003d display.replace(\\\"$d\\\", \\\"00/00/0000\\\");\\n    } else {\\n        display \\u003d display.replace(\\\"$d\\\", e.getTransportRequest().getPatientBirthDate());\\n    }\\n    \\n    var remark \\u003d e.getTransportRequest().getRemark();\\n    if (remark \\u003d\\u003d null) remark \\u003d \\\"\\\";\\n    if (e.getTransportRequest().isBiohazard()) remark \\u003d \\\"PRECAUÇÃO \\\" + remark;\\n    if (!remark \\u003d\\u003d \\\"\\\") remark \\u003d \\\"(\\\" + remark.trim() + \\\")\\\";\\n    display \\u003d display.replace(\\\"$o\\\", remark).trim();\\n    LOG.debug(\\\"[{}] [{}] {}\\\", e, display.length(), display);\\n    \\n    var validity \\u003d 5 * 60;\\n    HTM.getMessageControl().addMessage(MEMBER.getHandset().getAddress(), display, 6, null, validity);\\n} \\n\\n\"},\"responseModes\":\"ACCEPT_REJECT_START_FINISH\",\"callMode\":\"CYCLIC\",\"format\":\"[P$p] $i $rb0 \\u003e\\u003e $rb1\",\"priority\":0,\"minMembers\":1,\"minFinish\":1,\"resetRejectedSecs\":30,\"startDelaySecs\":60,\"finishDelaySecs\":300,\"type\":\"SL_TASK\",\"name\":\"Transporte\"}";
		add("transport.setup", String.class, transportSetup);
		add("transport.scripts", String.class,
				"{\"CREATE\":\"\",\"FINISH\":\"\"}");
		add("transport.agentsFromType", Boolean.class, "true");
		add("transport.prioritySeconds", Integer.class, "0");
		add("transport.allowChangeAgents", Boolean.class, "false");
		add("transport.priorityFromReason", Boolean.class, "true");
		add("transport.allowChangePriority", Boolean.class, "false");
		add("transport.allowAgentSelect", Boolean.class, "true");
		add("transport.allowFinish", Boolean.class, "true");
		add("transport.allowSchedule", Boolean.class, "false");
		add("transport.autoAllocateGroupId", Integer.class, "0");
		add("transport.autoAllocateEnabled", Boolean.class, "false");
		add("transport.requireHisId", Boolean.class, "true");
		add("transport.multiAgentPriorityOn1stAccept", Boolean.class, "false");

		add("events.waitCleaningPreCleaningOnTimeout", Boolean.class, "true");
		add("events.showBottomPanel", Boolean.class, "true");
		add("events.showAlarms", Boolean.class, "true");
		add("events.replaceSameCategory", Boolean.class, "false");
		add("events.enableEventChain", Boolean.class, "true");
		add("location.default", String.class, "$u/$w-$r:$b");

		add("window.title", String.class, "Soluções em Gestão Hospitalar");

		add("pdf.enabled", Boolean.class, "false");

		add("surgery.mode", String.class, "MV");
		add("surgery.tasy.ws", String.class, "");
		add("surgery.tasy.username", String.class, "");
		add("surgery.tasy.password", String.class, "");
		add("surgery.tasy.strictSsl", Boolean.class, "false");
		add("surgery.mv.ws", String.class, "");
		add("surgery.mv.key", String.class, "");
		add("surgery.mv.username", String.class, "");
		add("surgery.mv.password", String.class, "");
		add("surgery.mv.hospital", String.class, "");
		add("surgery.mv.hisuser", String.class, "");
		add("surgery.mv.strictSsl", Boolean.class, "false");
		add("surgery.tagEnabled", Boolean.class, "true");
		
		add("surgery.surgicalSuitId", Integer.class, "1");
		add("surgery.minimumGapMinutes", Integer.class, "30");
		add("surgery.minimumDurationMinutes", Integer.class, "5");
		add("surgery.nextSurgeryStartMinutes", Integer.class, "60");
		add("surgery.stage2PreSurgeryMinutes", Integer.class, "10");
		add("surgery.maintenanceSeconds", Integer.class, "60");
		add("surgery.maintenanceLimitSeconds", Integer.class, "120");
		add("surgery.maxSurgeryRemoveCount", Integer.class, "5");
		add("surgery.arLocationRegExp", String.class, "RA\\d");
		add("surgery.preLocationRegExp", String.class, "");
		add("surgery.nrGroupId", Integer.class, "0");
		add("surgery.ntGroupId", Integer.class, "0");
		add("surgery.spTargetPercent", Integer.class, "75");
		add("surgery.spMaxDelay", Integer.class, "60");
		add("surgery.cleaningEventId", Integer.class, "0");
		add("surgery.pharmacyEventId", Integer.class, "0");
		add("surgery.allowCollapsedSurgeries", Boolean.class, "true");
		add("surgery.cpRetainTime", Integer.class, "120");
		
		add("surgery.color.pendingColor", String.class, "#F2F2F2");
		add("surgery.color.overlappedColor", String.class, "#FF0000");
		add("surgery.color.savedColor", String.class, "#2E64FE");
		add("surgery.color.onTime", String.class, "#2EFE2E");
		add("surgery.color.delay", String.class, "#FF8000");
		add("surgery.color.criticalDelay", String.class, "#FF0000");
		add("surgery.color.earlyFinished", String.class, "#298A08");
		add("surgery.color.finished", String.class, "#CC2EFA");

		for (NotificationTypes nt : NotificationTypes.values()) {
			add("surgery.notification." + nt.name()
											.toLowerCase(), String.class,
					"#FFFFFF");
		}
		for (SurgeryRoomStates rs : SurgeryRoomStates.values()) {
			add("surgery.room." + rs.name()
									.toLowerCase(), String.class, "#FFFFFF");
		}
		for (SurgerySteps s : SurgerySteps.values()) {
			add("surgery.milestone." + s.name()
										.toLowerCase(), String.class,
					s.defConfig);
		}

		add("script.global", String.class, "");

		add("centrak.port", Integer.class, "7166");
		add("centrak.script", String.class, "");

		add("tasy.kafkaBootstrapServer", String.class, "");
		add("tasy.ConfluentUsername", String.class, "");
		add("tasy.ConfluentPassword", String.class, "");
		add("tasy.kafkaGroupId", String.class, "");		
		add("tasy.kafkaPatientMovementTopic", String.class, "");
		add("tasy.kafkaPatientTopic", String.class, "");
		add("tasy.locationId", Integer.class, "-1");
		add("tasy.unusedPatientDeleteInterval", Integer.class, "24");		
		add("tasy.kafkaConsumerConfig", String.class, "bootstrap.servers\\=${tasy.kafkaBootstrapServer}\\nsecurity.protocol\\=SASL_SSL\\nsasl.jaas.config\\=org.apache.kafka.common.security.plain.PlainLoginModule required username\\='${tasy.ConfluentUsername}' password\\='${tasy.ConfluentPassword}';\\nsasl.mechanism\\=PLAIN\\nclient.dns.lookup\\=use_all_dns_ips\\nsession.timeout.ms\\=45000\\ngroup.id\\=${tasy.kafkaGroupId}\\nauto.offset.reset\\=earliest\\n");

		add("mobile.password", String.class, "1@multitone");
		add("mobile.script.login", String.class, "");
		add("mobile.script.pause", String.class, "");
		
		try {
			prop.load(new FileInputStream(Config.path + PROP_FILE));
		} catch (IOException e) {
			LOG.error("Fatal config error", e);
		}
	}

	private static void add(String k, Class<?> c, String d) {
		map.put(k, new ConfigSetting(k, c, d));
	}

	public static Collection<ConfigSetting> getValues() {
		return map.values();
	}

	public static String get(String key) {
		String value = prop.getProperty(key);
		if (value == null) {
			ConfigSetting cs = map.get(key);
			if (cs != null)
				return cs.def;
		}
		return value;
	}

	public static void set(String key, String value) {
		prop.setProperty(key, value);
	}

	public static void save() throws IOException {
		prop.store(new FileOutputStream(path + PROP_FILE), null);
	}

	public static void main(String[] args) {
		String envPath = System.getenv("MULTITONE_PROP_PATH");
		System.out.println("MULTITONE_PROP_PATH=" + envPath);
		System.out.println("is null = " + (envPath == null ? "yes" : "no"));
	}
}
