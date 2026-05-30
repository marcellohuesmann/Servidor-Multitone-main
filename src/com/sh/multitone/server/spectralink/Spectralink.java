package com.sh.multitone.server.spectralink;

import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;

import org.apache.xmlrpc.XmlRpcException;
import org.apache.xmlrpc.XmlRpcRequest;
import org.apache.xmlrpc.client.AsyncCallback;
import org.apache.xmlrpc.client.XmlRpcClient;
import org.apache.xmlrpc.client.XmlRpcClientConfigImpl;
import org.apache.xmlrpc.client.XmlRpcTransport;
import org.apache.xmlrpc.client.XmlRpcTransportFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.extjs.gxt.ui.client.data.BaseModel;
import com.sh.multitone.server.spectralink.SpectralinkRequest.FinishedReasons;
import com.sh.multitone.server.spectralink.SpectralinkRequest.RequestStates;
import com.sh.multitone.server.util.Tools;

public class Spectralink implements Runnable, AsyncCallback {

	private static final Logger LOG = LoggerFactory.getLogger(Spectralink.class.getName());	

	private static final int RECEIVE_TIMEOUT = 10;	// FIXME: parameter

	public static final int MSG_SMS = 0x1;					// reserved for future use
	public static final int MSG_ALARM = 0x2;				// priority = 0
	public static final int MSG_ALARM_ROLLING_LIST = 0x3;	// priority > 0
	public static final int MSG_ALARM_ROLLING_HIDE = 0x4;	// reserved for future use
	public static final int MSG_ALARM_ROLLING_UNHIDE = 0x5;	// reserved for future use
	public static final int MSG_ALARM_PRIORITIY = 0x6;		// priority > 0
	public static final int MSG_ALARM_REALERT = 0x07;		// priority > 0
	public static final int MSG_QUERY = 0x10;
	public static final int MSG_DOWNGRADE = 0x11;			// reserved for future use
	public static final int MSG_DELETE= 0x12;
	public static final int MSG_LED_CTRL = 0x13;
	public static final int MSG_ICON = 0x14;

	public static final int DEL_ALL = 0xff;
	public static final int DEL_UNACCEPTED = 0xfc;

	public static final int SL_NONE = 0x0;
	public static final int SL_AUTO_DELETE = 0x1;
	public static final int SL_ACCEPT = 0x2;
	public static final int SL_CALLBACK = 0x4;
	public static final int SL_REJECT = 0x8;
	public static final int SL_START = 0x10;
	public static final int SL_NEARLY = 0x20;
	public static final int SL_FINISH = 0x40;
	public static final int SL_DELETE = 0x80;

	public static final int R_NONE = 0x0;	
	public static final int R_ACCEPT = 0x81;
	public static final int R_CALLBACK = 0x82;
	public static final int R_REJECT = 0x83;
	public static final int R_START = 0x84;
	public static final int R_NEARLY = 0x85;
	public static final int R_FINISH = 0x86;
	public static final int R_DELETE = 0x88;

	public static final int MSF_NO_ICON = 0x00;

	public static final int MSF_BLUE_ATT1 = 0x01;
	public static final int MSF_BLUE_ATT2 = 0x02;
	public static final int MSF_BLUE_ATT3 = 0x03;
	public static final int MSF_BLUE_ATT4 = 0x04;
	public static final int MSF_BLUE_BED_ALARM = 0x05;
	public static final int MSF_BLUE_BED_ALARM_ASS = 0x06;
	public static final int MSF_BLUE_DOCTOR = 0x07;
	public static final int MSF_BLUE_DOOR_CALL = 0x08;
	public static final int MSF_BLUE_ELEVATOR = 0x09;
	public static final int MSF_BLUE_GENERAL_ALARM = 0x0a;
	public static final int MSF_BLUE_GENERAL_ALARM_ASS = 0x0b;
	public static final int MSF_BLUE_GENERAL_ALARM_CALL = 0x0c;
	public static final int MSF_BLUE_MEETING = 0x0d;
	public static final int MSF_BLUE_NURSE = 0x0e;
	public static final int MSF_BLUE_PULL_CORD = 0x0f;
	public static final int MSF_BLUE_TOILET_CALL = 0x10;
	public static final int MSF_BLUE_TOILET_CALL_ASS = 0x11;
	public static final int MSF_BLUE_WIRELESS_ALARM = 0x12;
	public static final int MSF_BLUE_TECHNICAL_FAIL = 0x13;

	public static final int MSF_BLUE_CROSS_BED_GUARD = 0x40;
	public static final int MSF_BLUE_CROSS_DEMENSALARM = 0x41;
	public static final int MSF_BLUE_CROSS_DOOR = 0x42;
	public static final int MSF_BLUE_CROSS_PIR = 0x43;
	public static final int MSF_BLUE_CROSS_TREAD_MAT = 0x44;
	public static final int MSF_BLUE = 0x45;
	
	public static final int MSF_RED_ASSAULT = 0x60;
	public static final int MSF_RED_BATTERY_ALARM = 0x61;
	public static final int MSF_RED_EMERGENCY_CALL = 0x62;
	public static final int MSF_RED_EPI = 0x63;
	public static final int MSF_RED_FALL = 0x64;
	public static final int MSF_RED_FIRE = 0x65;
	public static final int MSF_RED_HEART_STOP = 0x66;
	public static final int MSF_RED_MAINTENANCE = 0x67;
	public static final int MSF_RED_MAN_DOWN = 0x68;
	public static final int MSF_RED_TECHNICAL_FAIL = 0x69;
	public static final int MSF_RED_UPS = 0x6a;
	public static final int MSF_RED_CROSS_PIR = 0x6b;
	public static final int MSF_RED = 0x6c;
	
	public static final int MSF_GREEN_INACTIVE_ALARM = 0x80;
	public static final int MSF_GREEN = 0x81;
	
	public static final int ALERT_SILENCE = 0x0;
	public static final int ALERT_TONE1 = 0x1;
	public static final int ALERT_TONE2 = 0x2;
	public static final int ALERT_TONE3 = 0x3;
	public static final int ALERT_TONE4 = 0x4;
	public static final int ALERT_TONE5 = 0x5;
	public static final int ALERT_TONE6 = 0x6;
	public static final int ALERT_TONE7 = 0x7;
	public static final int ALERT_TONE8 = 0x8;
	public static final int ALERT_TONE9 = 0x9;
	public static final int ALERT_USER = 0xa;
	public static final int ALERT_VIBRATE = 0xb;
	public static final int ALERT_KEY= 0xc;
	public static final int ALERT_BEEP= 0xd;
	public static final int ALERT_ACCEPT = 0xe;
	public static final int ALERT_ERROR = 0xf;

	public static final int PATTERN_USEALERT = 0x0;
	public static final int PATTERN_CONTINUOUS = 0x1;
	public static final int PATTERN_INTERNAL = 0x2;
	public static final int PATTERN_EXTERNAL = 0x3;
	public static final int PATTERN_ALARM = 0x4;
	public static final int PATTERN_PAGER = 0x5;

	public static final int SETUP_TASK = 0x1;
	public static final int SETUP_LOCAL_VOL = 0x2;
	public static final int SETUP_ALWAYS_VIBRATE = 0x4;
	public static final int SETUP_IGNORE_CHARGER = 0x8;
	public static final int SETUP_IGNORE_CALL = 0x10;
	public static final int SETUP_SILENT_CHARGER = 0x20;

	public static final int ESTATUS_CHARGER = 0x80;
	public static final int ESTATUS_SPEECH = 0x40;
	public static final int ESTATUS_HANDSFREE = 0x10;
	public static final int ESTATUS_MUTED = 0x8;
	public static final int ESTATUS_VIBRATE = 0x4;
	public static final int ESTATUS_BATTERYMASK = 0x7;

	public static final int ESTATUS_SILENT = 0x80;
	public static final int ESTATUS_ABSENT = 0x40;
	public static final int ESTATUS_MULTICHARGER = 0x20;
	public static final int ESTATUS_VOLUMEMASK = 0xF;

	public static final int RFP_MAX = 5;
	public static final Integer RSSI_NULL = null;
	public static final Integer RPN_NULL = -1;

	public static final int PRIORITY_LOW = 0;
	public static final int PRIORITY_NORMAL = 1;
	public static final int PRIORITY_HIGH = 2;

	public static final int TC = 0x80;
	public static final int DRA = 0x40;
	public static final int DLA = 0x20;
	public static final int RAE = 0x10;
	public static final int LAE = 0x08;

	public static final int HE_WRITE_CONFIG = 0x01;
	public static final int HE_READ_CONFIG = 0x02;
	public static final int HE_READ_SENSORS = 0x03;
	public static final int HE_ALARM = 0x10;
	public static final int HE_ACK = HE_ALARM;
	public static final int HE_RESTORE = 0x11;

	public static final int HE_TEAR_OFF = 0x01;
	public static final int HE_NOT_MOVING = 0x02;
	public static final int HE_FAST_MOVING = 0x03;
	public static final int HE_NOT_VERTICAL = 0x04;
	
	public static final int HE_PREALARM_ICON = 0x80;
	public static final int HE_ALARM_ICON = HE_PREALARM_ICON;
	public static final int HE_MOTION_COUPLED = 0x08;
	
	public static final int HE_SENSIBILITY_MASK = 0x07;
	public static final int HE_PREALARM_MASK = 0x3F;
	public static final int HE_THRESHOLD_MASK = 0x7F;
	
	public static final int HE_SENSOR_NORMAL = 0;
	public static final int HE_SENSOR_ALARM = 1;
	public static final int HE_SENSOR_DISABLED = -1;
	
	public interface SpectralinkRequestHandler {
		public void requestCompleted(SpectralinkRequest request);
		public void unsolicitedEvent(String type, HashMap<String, Object> event);
		public boolean canProcessQueue(String address);
	}

	public interface SpectralinkSessionHandler {
		public void sessionError(String error);
		public void sessionConnected();
	}

	private String host;
	private String user;
	private String password;

	private XmlRpcClient clientSession;
	private XmlRpcClient clientMessage;
	private XmlRpcClient clientTextCall;

	private Integer session;	
	private boolean running = true;
	private boolean receiving;
	private int maxProcess;
	private SpectralinkRequestHandler requestHandler;
	private SpectralinkSessionHandler sessionHandler;

	private final List<SpectralinkRequest> requestQueue = new ArrayList<SpectralinkRequest>();
	private final List<SpectralinkRequest> processQueue = new ArrayList<SpectralinkRequest>();
	private final List<SpectralinkRequest> addQueue = new ArrayList<SpectralinkRequest>();

	private String lastError;
	private long upTime;
	private int queueMax;	
	private long queueTimeMax;
	private long queueTimeSum;
	private long processTimeMax;
	private long processTimeSum;
	private long processCount;
	private long releaseErrors;
	private long processErrors;
	private long timeouts;	
	private long connectionErrors;
	
	private static Thread thread;
	private static Spectralink instance;	

	public static Spectralink getInstance() { return instance; }

	public static Spectralink createInstance(String host, String user, String password, int maxProcess, SpectralinkRequestHandler requestHandler) {	
		if (instance != null) {
			return instance;
		}
		instance = new Spectralink(host, user, password, maxProcess, requestHandler);			
		thread = new Thread(instance);
		thread.setDaemon(true);
		thread.setName("Spectralink");
		thread.start();
		return instance;
	}

	public static void shutdown() {
		if (instance == null) return;
		instance.terminate();
		try {
			thread.join();
			LOG.info("Spectralink thread stopped");
		} catch (InterruptedException e) {
			LOG.error("Shutdown", e);
		}		
		instance = null;
	}

	private Spectralink(String host, String user, String password, int maxProcess, SpectralinkRequestHandler requestHandler) {
		this.host = host;
		this.user = user;
		this.password = password;
		this.maxProcess = maxProcess;
		this.requestHandler = requestHandler;
	}

	public void setSessionHandler(SpectralinkSessionHandler handler) { sessionHandler = handler; }

	public void terminate() { running = false; }

	private SpectralinkRequest addRequest(int priority, int offset, String request, Object... params) {
		SpectralinkRequest r = new SpectralinkRequest(request, params);
		r.setPriority(priority);
		if (offset != 0) r.setSchedule(System.currentTimeMillis() + offset);

		synchronized(addQueue) {
			addQueue.add(r);
			return r;
		}
	}

	public List<SpectralinkRequest> getQueue() {return requestQueue;}

	private boolean isBroadcastPending() {
		synchronized(requestQueue) {
			for (SpectralinkRequest r : processQueue) {
				if (r.getStatus() == RequestStates.PENDING && r.isBroadcast()) return true;
			}
			return false;
		}		
	}

	public boolean isEndpointPending(String address) {
		synchronized(requestQueue) {
			if (address == null) return false;
			for (SpectralinkRequest r : processQueue) {
				if (r.getStatus() == RequestStates.PENDING && r.matches("from", address)) return true;
			}
			if (!requestHandler.canProcessQueue(address)) return true;
			return false;
		}		
	}

	public boolean isEndpointInQueue(String address) {
		synchronized(requestQueue) {
			if (address == null) return false;
			for (SpectralinkRequest r : requestQueue) {
				if (r.matches("from", address)) return true;
			}
			return false;
		}		
	}

	private SpectralinkRequest getQueuedRequest() {
		synchronized(requestQueue) {
			for (SpectralinkRequest r : requestQueue) {
				if (r.getStatus() == RequestStates.QUEUED) {
					if (r.getSchedule() == 0 || System.currentTimeMillis() >= r.getSchedule()) {
						if (r.isBroadcast()) {
							if (!isBroadcastPending()) return r;
						} else if (!isEndpointPending((String) r.getMatchValue("from"))) {
							return r;
						}
					}
				}
			}
			return null;
		}
	}

	public SpectralinkRequest readGroups(String ep) {
		int elementType = 0x6;
		int elementData = 0x0;
		return addRequest(PRIORITY_LOW, 0, "endpoint_nv_data", ep, "read", elementType, elementData);		
	}

	public SpectralinkRequest writeGroups(String ep, String groups) {
		// TODO check groups argument (hex string, max 16 bytes, unique groups)
		int elementType = 0x6;
		int elementData = 0x0;
		int len = groups.length();
		byte[] data = new byte[len / 2];
		for (int i = 0; i < len; i += 2) {
			data[i / 2] = (byte) ((Character.digit(groups.charAt(i), 16) << 4)
					+ Character.digit(groups.charAt(i+1), 16));
		}
		return addRequest(PRIORITY_LOW, 0, "endpoint_nv_data", ep, "write", elementType, elementData, data);		
	}

	public SpectralinkRequest sendSms(int priority, int offset, String ep, String callback, String display, int alerting) {
		display = display == null ? "" : display;
		return addRequest(priority, offset, "endpoint_sms", ep, callback, display, alerting);
	}

	// int session, string display, int repeat=3, string type=”all”, string to=””, int proprietary_discriminator=0x82, base64 data=””
	public SpectralinkRequest sendBroadcast(int priority, String display, int repeat, String type, String to) {
		return addRequest(priority, 0, "endpoint_broadcast", display, repeat, type, to);
	}


	@SuppressWarnings("unused")
	private SpectralinkRequest sendAdv(int priority, int offset, int action, int response, int id, int repeat, String type,
			String to, int led, int icon, int color, int setup, int alerttone, int alertpattern, 
			int alertvolume, int alerttimeout, int displaytimeout, String display, String callback, Date timestamp) {
		byte[] bcdTimestamp = {}; //{0x12, 0x34, 0x56};
		/*
		if (timestamp != null) {
			b = new byte[3];
			b[0] = toBcd(timestamp.getHours());
			b[1] = toBcd(timestamp.getMinutes());
			b[2] = toBcd(timestamp.getSeconds());
		}
		*/
		
		color = 0x10; // FIXME: FORCED PRIORITY 1 
		
		return addRequest(priority, offset, "endpoint_sms_advanced", action, response, id, repeat, type,
				to, led, icon, color, setup, alerttone, alertpattern, 
				alertvolume, alerttimeout, displaytimeout, display, callback, bcdTimestamp); 
	}

	public SpectralinkRequest sendBcst(int priority, int offset, int response, int id, String to, int icon, int color, int alerttone, boolean vibrate, 
			int alertvolume, String display, String callback) {
		int led = 0;
		int setup = Spectralink.SETUP_TASK;
		int alerttimeout = 0;
		int displaytimeout = 0;
		if (alertvolume == -1) {
			alertvolume = 0;
			setup |= Spectralink.SETUP_LOCAL_VOL; // FIXME: NOT working
		}
		if (vibrate) {
			setup |= Spectralink.SETUP_ALWAYS_VIBRATE;
		}
		int alertpattern = Spectralink.PATTERN_CONTINUOUS;
		if (alerttone == Spectralink.ALERT_VIBRATE) {
			alerttone = 0;
			alertpattern = Spectralink.PATTERN_ALARM;
		} else if (alerttone == Spectralink.ALERT_USER) { // FIXME: NOT working
			alertpattern = 0; 
		}
		color = color & 0x0F | 0x10; // FIXME: FORCED PRIORITY 1

		String type = "all".equals(to) ? "all" : "group";
		to = "all".equals(to) ? "" : to;
		
		return addRequest(priority, offset, "endpoint_sms_advanced", Spectralink.MSG_SMS, response, id, 3, type, to, 
				led, icon, color, setup, alerttone, alertpattern, 
				alertvolume, alerttimeout, displaytimeout, display, callback); 
	}

	public SpectralinkRequest sendBcstQuery(int priority, int offset, int id, String to) {
		String type = "all".equals(to) ? "all" : "group";
		to = "all".equals(to) ? "" : to;
		return addRequest(priority, offset, "endpoint_sms_advanced", Spectralink.MSG_QUERY, 0, id, 3, type, to); 
	}

	public SpectralinkRequest sendBcstDelete(int priority, int offset, int id, String to) {
		String type = "all".equals(to) ? "all" : "group";
		to = "all".equals(to) ? "" : to;
		return addRequest(priority, offset, "endpoint_sms_advanced", Spectralink.MSG_DELETE, 0, id, 3, type, to); 
	}

	public SpectralinkRequest sendMsg(int priority, int offset, int response, int id, String to, int icon, int color, int alerttone, boolean vibrate, 
			int alertvolume, String display, String callback) {
		int led = 0;
		int setup = Spectralink.SETUP_TASK;
		int alerttimeout = 0;
		int displaytimeout = 0;
		if (alertvolume == -1) {
			alertvolume = 0;
			setup |= Spectralink.SETUP_LOCAL_VOL; // FIXME: NOT working
		}
		if (vibrate) {
			setup |= Spectralink.SETUP_ALWAYS_VIBRATE;
		}
		int alertpattern = Spectralink.PATTERN_CONTINUOUS;
		if (alerttone == Spectralink.ALERT_VIBRATE) {
			alerttone = 0;
			alertpattern = Spectralink.PATTERN_ALARM;
		} else if (alerttone == Spectralink.ALERT_USER) { // FIXME: NOT working
			alertpattern = 0; 
		}
		color = color & 0x0F | 0x10; // FIXME: FORCED PRIORITY 1
		response = response | Spectralink.SL_DELETE;
		display = display == null ? "" : display;
		return addRequest(priority, offset, "endpoint_sms_advanced", Spectralink.MSG_SMS, response, id, 0, "endpoint", to, 
				led, icon, color, setup, alerttone, alertpattern, 
				alertvolume, alerttimeout, displaytimeout, display, callback); 
	}

	public SpectralinkRequest sendQuery(int priority, int offset, int id, String to) {
		return addRequest(priority, offset, "endpoint_sms_advanced", Spectralink.MSG_QUERY, 0, id, 0, "endpoint", to); 
	}

	public SpectralinkRequest sendDelete(int priority, int offset, int id, String to) {
		return addRequest(priority, offset, "endpoint_sms_advanced", Spectralink.MSG_DELETE, 0, id, 0, "endpoint", to); 
	}

	public SpectralinkRequest callAccept(int callId) {
		SpectralinkRequest request = new SpectralinkRequest("endpoint_call_accept", callId);
		try {
			request.execute(clientTextCall, session);
		} catch (XmlRpcException e) {
			request.finish(0, FinishedReasons.FAILED);
		}
		return request;
	}

	public SpectralinkRequest callMenu(int callId, String[] items) {
		SpectralinkRequest request = new SpectralinkRequest("endpoint_call_menu", callId, items);
		try {
			request.execute(clientTextCall, session);
		} catch (XmlRpcException e) {
			request.finish(0, FinishedReasons.FAILED);
		}
		return request;
	}

	public SpectralinkRequest callDisplay(int callId, String display, int setup) {
		SpectralinkRequest request = new SpectralinkRequest("endpoint_call_display", callId, "", display, setup);
		try {
			request.execute(clientTextCall, session);
		} catch (XmlRpcException e) {
			request.finish(0, FinishedReasons.FAILED);
		}
		return request;
	}

	public SpectralinkRequest callPrompt(int callId, String display, String mode) {
		SpectralinkRequest request = new SpectralinkRequest("endpoint_call_prompt", callId, display, mode, 0, 72);
		try {
			request.execute(clientTextCall, session);
		} catch (XmlRpcException e) {
			request.finish(0, FinishedReasons.FAILED);
		}
		return request;
	}

	public SpectralinkRequest callRelease(int callId) {
		SpectralinkRequest request = new SpectralinkRequest("endpoint_call_release", callId, 0);
		try {
			request.execute(clientTextCall, session);
		} catch (XmlRpcException e) {
			request.finish(0, FinishedReasons.FAILED);
		}
		return request;
	}

	@SuppressWarnings("unused")
	private byte toBcd(int x) {
		if (x > 99) return 0;
		return (byte) ((x % 10) + ((x / 10) << 4));
	}

	public SpectralinkRequest enableHeartBeat(String ep, int interval, int reaction_time) {
		return addRequest(PRIORITY_LOW, 0, "endpoint_heartbeat_config", ep, 1, interval, reaction_time);
	}

	public SpectralinkRequest disableHeartBeat(String ep) {
		return addRequest(PRIORITY_LOW, 0, "endpoint_heartbeat_config", ep, 0);
	}

	public SpectralinkRequest queryHeartBeat(String ep) {
		return addRequest(PRIORITY_LOW, 0, "endpoint_heartbeat_config", ep);
	}

	public SpectralinkRequest sensorNoMoveConfig(String to, int preAlarm, int sensitivity, boolean coupled, int threshold) {
		String type = "endpoint";
		byte data1 = (byte) (((preAlarm != 0) ? HE_PREALARM_ICON : 0x00) | preAlarm); 
		byte data2 = (byte) (HE_ALARM_ICON | (coupled ? 0x08 : 0x00) | sensitivity);
		byte data3 = (byte) threshold;
		byte[] d = {data1, data2, data3};
		return addRequest(PRIORITY_HIGH, 0, "endpoint_hardware_extension", HE_NOT_MOVING, HE_WRITE_CONFIG, 0, type, to, d);
	}
	
	
	public SpectralinkRequest sensorNotVerticalConfig(String to, int preAlarm, int sensitivity, int threshold) {
		String type = "endpoint";
		byte data1 = (byte) (((preAlarm != 0) ? HE_PREALARM_ICON : 0x00) | preAlarm); 
		byte data2 = (byte) (HE_ALARM_ICON | sensitivity);
		byte data3 = (byte) threshold;
		byte[] d = {data1, data2, data3};
		return addRequest(PRIORITY_HIGH, 0, "endpoint_hardware_extension", HE_NOT_VERTICAL, HE_WRITE_CONFIG, 0, type, to, d);
	}

	public SpectralinkRequest sensorConfigQuery(int hardware, String to) {
		int action = HE_READ_CONFIG;
		int repeat = 0;
		String type = "endpoint";
		byte[] d = new byte[0];
		return addRequest(PRIORITY_HIGH, 0, "endpoint_hardware_extension", hardware, action, repeat, type, to, d);
	}

	public SpectralinkRequest sensorQuery(int hardware, String to) {
		int action = HE_READ_SENSORS;
		int repeat = 0;
		String type = "endpoint";
		byte[] d = new byte[0];
		return addRequest(PRIORITY_HIGH, 0, "endpoint_hardware_extension", hardware, action, repeat, type, to, d);
	}
			
	public SpectralinkRequest alarmRetryConfig(String to, int preTextRetries, int maxTries, int retryTimeout, int alertPattern, int alertTone, int alertTimeout, String text) {
		int enable = 1;
		int enableBgr139 = 0;
		return addRequest(PRIORITY_HIGH, 0, "endpoint_retry_config", to, enable, enableBgr139, preTextRetries, maxTries, retryTimeout, alertPattern, alertTone, alertTimeout, text);
	}

	public SpectralinkRequest alarmRetryDisable(String to) {
		int disable = 0;
		return addRequest(PRIORITY_HIGH, 0, "endpoint_retry_config", to, disable);
	}

	public SpectralinkRequest alarmRetryQuery(String to) {
		return addRequest(PRIORITY_HIGH, 0, "endpoint_retry_config", to);
	}

	public SpectralinkRequest alarmAck(String to, int hardware) {
		int action = HE_ACK;
		int repeat = 0;
		String type = "endpoint";
		byte[] d = new byte[0];
		return addRequest(PRIORITY_HIGH, 0, "endpoint_hardware_extension", hardware, action, repeat, type, to, d);
	}
	
	private void spectralinkEvent(HashMap<String, Object> eventData) {
		String type = (String) eventData.get("type");
		if (type == null) {
			LOG.error("Mandatory 'type' field not found");
			return;
		}

		synchronized(requestQueue) {
			for (SpectralinkRequest r : processQueue) {
				if (r.isResponseEvent(type, eventData)) {
					LOG.trace("{}: response received", r);
					requestHandler.requestCompleted(r);
					processQueue.remove(r);
					requestQueue.remove(r);	
					updateStatistics(r);
					return;
				}
			}
			requestHandler.unsolicitedEvent(type, eventData);
		}
	}

	private void updateStatistics(SpectralinkRequest r) {
		processCount++;
		processTimeSum += r.getProcessTime();
		if (r.getProcessTime() > processTimeMax)
			processTimeMax = r.getProcessTime();
		queueTimeSum += r.getQueueTime();
		if (r.getQueueTime() > queueTimeMax)
			queueTimeMax = r.getQueueTime();
		switch (r.getFinishedReason()) {
		case FAILED:
			processErrors++;
			break;
		case TIMEDOUT:
			timeouts++;
			break;
		case SUCCEEDED:
			if (!r.isClear()) releaseErrors++;
			break;
		}
	}

	public int getQueueMax() {return queueMax;}	
	public long getQueueTimeMax() {return queueTimeMax;}
	public long getQueueTimeAvg() {return processCount == 0 ? 0 : queueTimeSum / processCount;}
	public long getProcessTimeMax() {return processTimeMax;} 
	public long getProcessTimeAvg() {return processCount == 0 ? 0 : processTimeSum / processCount;}
	public long getProcessCount() {return processCount;}
	public long getReleaseErrors() {return releaseErrors;}
	public long getProcessErrors() {return processErrors;}
	public long getTimeouts() {return timeouts;}	
	public long getConnectionErrors() {return connectionErrors;}

	@Override
	public void run() {
		LOG.info("Spectralink thread entered");
		try {
			XmlRpcClientConfigImpl config = new XmlRpcClientConfigImpl();
			config.setServerURL(new URL("http://" + host + "/RPC2"));
			config.setReplyTimeout(2 * RECEIVE_TIMEOUT * 1000);
			config.setConnectionTimeout(2 * RECEIVE_TIMEOUT * 1000);
			config.setEnabledForExceptions(true);
			clientSession = new XmlRpcClient();
			clientSession.setConfig(config);					
			clientSession.setTransportFactory(new XmlRpcTransportFactory() {
				public XmlRpcTransport getTransport() {
					return new MessageLoggingTransport(clientSession);
				}						
			});

			clientMessage = new XmlRpcClient();
			clientMessage.setConfig(config);					
			clientMessage.setTransportFactory(new XmlRpcTransportFactory() {
				public XmlRpcTransport getTransport() {
					return new MessageLoggingTransport(clientMessage);
				}
			});

			clientTextCall = new XmlRpcClient();
			clientTextCall.setConfig(config);					
			clientTextCall.setTransportFactory(new XmlRpcTransportFactory() {
				public XmlRpcTransport getTransport() {
					return new MessageLoggingTransport(clientTextCall);
				}
			});

			while (running) {
				if (session == null) {
					upTime = 0;
					try {
						lastError = "Conectando: " + config.getServerURL().toString();
						session = SpectralinkRequest.spectralinkExecute(Integer.class, clientSession, null, "session_login", user, password);
						if (session == null || session <= 0) {
							sessionError("run(login)", "session_login: " + session);
							Thread.sleep(1000); // FIXME: parameter
							continue;
						} else {
							LOG.info("Spectralink Session: {}", session);
							upTime = System.currentTimeMillis();
							connectionErrors = 0;							
							if (sessionHandler != null) sessionHandler.sessionConnected();
						}
					} catch (XmlRpcException e) {
						sessionError("run(login)", e.getMessage());
						Thread.sleep(1000); // FIXME: parameter
						continue;
					}
				}

				if (!receiving) {
					clientSession.executeAsync("session_receive", new Object[] {session, RECEIVE_TIMEOUT}, this);
					receiving = true;
				}

				synchronized(requestQueue) {
					while (processQueue.size() < maxProcess) {
						SpectralinkRequest r = getQueuedRequest();
						if (r == null) break;
						try {
							Integer result = r.execute(clientMessage, session);
							if (result != 0) {
								sessionError("run(processQueue)", getErrorMessage(result));
								r.finish(0, FinishedReasons.FAILED);
								requestHandler.requestCompleted(r);							
								requestQueue.remove(r);
//								updateStatistics(r);
							} else {
								LOG.trace("{}: {}", r, result);
								processQueue.add(r);
							}						
						} catch (XmlRpcException e) {
							sessionError("run(processQueue)", e.getMessage());
							break;
						}
					} 
					Iterator<SpectralinkRequest> it = processQueue.iterator();
					while (it.hasNext()) {
						SpectralinkRequest r = it.next();
						if (r.hasTimedOut()) {
							LOG.error("{}: TIMEOUT", r);
							r.finish(0, FinishedReasons.TIMEDOUT);
							requestHandler.requestCompleted(r);
							it.remove();
							requestQueue.remove(r);
							updateStatistics(r);
						}
					}					
					synchronized(addQueue) {
						if (!addQueue.isEmpty()) {
							requestQueue.addAll(addQueue);
							queueMax = Math.max(requestQueue.size(), queueMax);							
							addQueue.clear();

							Collections.sort(requestQueue, new Comparator<SpectralinkRequest>() {
								@Override
								public int compare(SpectralinkRequest lhs, SpectralinkRequest rhs) {
									// -1 - less than, 1 - greater than, 0 - equal, all inverted for descending
									return lhs.getPriority() > rhs.getPriority() ? -1 : (lhs.getPriority() < rhs.getPriority() ) ? 1 : 0;
								}
							});
						}
					}
				}
				Thread.sleep(10);
			}

			if (session != null) {
				try {clientSession.execute("session_logout", new Object[] {session});} catch (XmlRpcException e) {};
			}

		} catch (Exception e) {
			LOG.error("Spectralink thread", e);
		}
		LOG.info("Spectralink thread exited");
	}

	private void sessionError(String source, String reason) {
		LOG.error("[{}] RPC error: {}", source, reason);
		connectionErrors++;
		lastError = reason;
		if (sessionHandler != null) sessionHandler.sessionError(reason);
		session = null;
		receiving = false;
	}
	
	@Override
	public void handleError(XmlRpcRequest request, Throwable e) {
		LOG.error("Spectralink session_receive: {}", e.getMessage());
		sessionError("handleError", e.getMessage());
	}

	@SuppressWarnings("unchecked")
	@Override
	public void handleResult(XmlRpcRequest request, Object o) {
		LOG.trace("Sepctralink session_receive: {}", o);
		if (o instanceof Object[]) {
			Object[] ar = (Object[]) o;
			for (Object e : ar) {
				if (e instanceof HashMap) {
					LOG.debug(e.toString());
					spectralinkEvent((HashMap<String, Object>) e);
				} else if (e == null) {
					sessionError("handleResult", "Expected HashMap, received NULL");
				} else {
					sessionError("handleResult", String.format("Expected HashMap, received %s", o.getClass().getName()));
				}
			}
		} else if (o instanceof Integer) {
			int rc = (int) o;
			switch (rc) {
			case -1: // RPC_UNKOWN_SESSION
			case -3: // RPC_RECV_ACTIVE
			case -4: // RPC_LOGIN_INCORRECT
				sessionError("handleResult", getErrorMessage(rc));
				break;
			default:
				LOG.warn("Sepctralink session_receive: {}", getErrorMessage(rc));
				return;
			}
		} else if ( o == null ){
			sessionError("handleResult", "Expected Object[], received NULL");
		} else {
			sessionError("handleResult", String.format("Expected Object[], received %s", o.getClass().getName()));
		}
		
		receiving = false;
	}	

	public BaseModel toModel() {
		synchronized(requestQueue) {
			BaseModel stats = new BaseModel();
			stats.set("host", host);
			stats.set("last_error", lastError);
			stats.set("uptime", upTime == 0 ? null : Tools.formatElapsedTime(System.currentTimeMillis() - upTime));
			stats.set("last_error", lastError);
			stats.set("qc_max", queueMax);
			stats.set("qt_max", queueTimeMax);
			stats.set("qt_avg", getQueueTimeAvg());
			stats.set("pt_max", getProcessTimeMax());
			stats.set("pt_avg", getProcessTimeAvg());
			stats.set("errors", getProcessErrors());
			stats.set("timeouts", getTimeouts());
			stats.set("total", processCount);
			List<BaseModel> queue = new ArrayList<BaseModel>();
			for (SpectralinkRequest r : requestQueue) {
				BaseModel q = new BaseModel();
				q.set("q_time", r.getQueueTime() / 1000);
				q.set("request", r.toString());
				if (r.getStatus() == RequestStates.PENDING) {
					q.set("p_time", r.getProcessTime() / 1000);
				} else {
					q.set("p_time", null);
				}
				q.set("q_time", r.getQueueTime() / 1000);
				q.set("priority", r.getPriority());
				if (r.getSchedule() == 0) {
					q.set("schedule", null);
				} else {
					q.set("schedule", Math.max(0, (r.getSchedule() - System.currentTimeMillis()) / 1000));
				}
				queue.add(q);
			}

			BaseModel m = new BaseModel();
			m.set("stats", stats);
			m.set("queue", queue);
			return m;
		}
	}

	public static String getErrorMessage(Integer result) {
		if (result == null) return "RC: NULL";
		switch (result) {
		case 0:
			return "OK";
		case -1:
			return "RPC_UNKOWN_SESSION";
		case -2:
			return "RPC_USER_BUSY";
		case -3:
			return "RPC_RECV_ACTIVE";
		case -4:
			return "RPC_LOGIN_INCORRECT";
		case -5:
			return "RPC_UNKOWN_CALL";
		case -6:
			return "RPC_INVALID_INPUT";
		case -7:
			return "RPC_ENDPOINT_ERROR";
		default:
			return "RC: " + result;
		}	
	}
}

