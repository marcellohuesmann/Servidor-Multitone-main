package com.sh.multitone.server.spectralink.manager;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.concurrent.Callable;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.sh.multitone.server.BackendServiceImpl;
import com.sh.multitone.server.daemons.AlarmsDaemon;
import com.sh.multitone.server.daemons.HandsetEventsDaemon;
import com.sh.multitone.server.daemons.HandsetEventsDaemon.HandsetAlarmActions;
import com.sh.multitone.server.daemons.HandsetEventsDaemon.HandsetAlarmEvent;
import com.sh.multitone.server.handset.Handset;
import com.sh.multitone.server.spectralink.Spectralink;
import com.sh.multitone.server.spectralink.SpectralinkRequest;

import com.sh.multitone.server.util.AlarmEmail;
import com.sh.multitone.server.util.Config;
import com.sh.multitone.server.util.DbUtils;
import com.sh.multitone.server.util.GsonBaseModel;
import com.sh.multitone.server.util.Tools;
import com.sh.multitone.shared.Alarm.AlarmTypes;
import com.sh.multitone.shared.HandsetAlarmSetup;
import com.sh.multitone.shared.HandsetSensors;
import com.sh.multitone.shared.MetaException;
import com.sh.multitone.shared.StaffMember;
import com.sh.multitone.shared.task.HandsetMessageAction;

public class SpectralinkHandset extends Handset {
	private enum HandsetAlarmTypes { BATTERY, SIGNAL };
	
	private static final long serialVersionUID = 1L;
	private static final Logger LOG = LoggerFactory.getLogger(SpectralinkHandset.class.getName());	
	private static final SpectralinkTaskManager HTM = SpectralinkTaskManager.getInstance();

	public class HandsetSensorConfigCall implements Callable<Void> {
		private final HandsetAlarmSetup has;
		private final boolean login;
		public final boolean success;
		public HandsetSensorConfigCall(boolean login) {
			this.has = getHandsetAlarmSetup();
			this.login = login;
			
			if (getHandsetModelId() == HandsetModels.MANDOWN.id) {
				success = true;
			} else if (has != null && has.getSensorsConfig() != null && login) {
				sendHandsetMessage(has.getMdFailed(), "Ramal não possui sensores para homem caído");	
				success = false;
			} else {
				success = false;
			}
		}
		
		private void sendHandsetMessage(HandsetMessageAction msg, String message) {
			String fmt = msg.getFormat();
			String text = msg.isSms() ? "" : (msg.getScreen().getText() == null ? "" : msg.getScreen().getText());			
			fmt = fmt.replace("$e", message);
			fmt = fmt.replace("$a", getAddress());
			fmt = fmt.replace("$m", getStaffMember() == null ? "?" : getStaffMember().getStaff());		
			fmt = fmt.replace("$t", text);
			MessageControl MC = HTM.getMessageControl();
			if (msg.isSms()) {
				MC.addMessage(getAddress(), fmt, msg.getAlertType().id, null, msg.getMessageValidity());
			} else {
				msg.getScreen().setText(fmt);
				MC.addMessage(getAddress(), msg.getScreen(), null, msg.getMessageValidity());
			}
			
		}
		
		@Override
		public Void call() throws Exception {
			try {
				Spectralink spectralink = Spectralink.getInstance();
				String address = getAddress();
				HandsetSensors config = (has == null || !login) ? null : has.getSensorsConfig();
				if (config == null) {
					config = new HandsetSensors();
					config.setInclination(0);
					config.setMotion(0);
					config.setNotificationInterval(0);
					config.setPreAlarm(0);
					config.setThreshold(0);
				}
				SpectralinkRequest r = null;
				if ("true".equals(Config.get("sl.alarm_retry_config"))) {
					r = spectralink.alarmRetryConfig(address, 0, 0, config.getNotificationInterval(), 0, 0, 0, "");
					r.getResponse();
					if (!r.isClear()) throw new MetaException(r.getError());
				}
				
				if (config.getMotion() == 0) {
					r = spectralink.sensorNoMoveConfig(address, 0, 0, false, 0);
				} else {
					r = spectralink.sensorNoMoveConfig(address, config.getPreAlarm(), config.getMotion(), true, config.getThreshold());
				}
				r.getResponse();
				if (!r.isClear()) throw new MetaException(r.getError());
				
				if (config.getMotion() == 0) {
					r = spectralink.sensorNotVerticalConfig(address, 0, 0, 0);
				} else {
					r = spectralink.sensorNotVerticalConfig(address, config.getPreAlarm(), config.getInclination(), config.getThreshold());
				}
				r.getResponse();
				if (!r.isClear()) throw new MetaException(r.getError());
				boolean sensorActive = (config.getInclination() > 0 || config.getMotion() > 0);
				if (!sensorActive) sensorDisabled();
				if (has != null) sendHandsetMessage( sensorActive ? has.getMdActive() : has.getMdInactive(), "");
			} catch (MetaException e) {
				if (has == null) return null;
				sendHandsetMessage(has.getMdFailed(), String.format("Falha ao %s sensores (%s)", login ? "ativar" : "desativar", e.getMessage()));
			} catch (Exception e) {
				LOG.error("HandsetSensorConfigCall", e);
			}
			return null;
		}
		
	}
	
	private long lastCheckTime; 
	private long lastAttempt;

	private Boolean charger;
//	boolean speech;
//	boolean handsfree;
//	boolean muted;
//	boolean vibrate;		
	private Integer battery;
	private Integer sensor;
//	boolean silent;
//	boolean absent;
//	boolean multicharger;
//	int volume;
	private Rfp[] rfpArray = new Rfp[Spectralink.RFP_MAX];

	private AlarmInfo aiBattery = new AlarmInfo();
	private AlarmInfo aiSignal = new AlarmInfo();
	private int signalErrors;

	private StaffMember staffMember;
	
	public SpectralinkHandset() {
		super();
		lastAttempt = lastCheckTime = System.currentTimeMillis();
		for (int i = 0; i < rfpArray.length; i++) {
			rfpArray[i] = new Rfp();
		}
	}

	@Override
	public void setLoginId(Integer staffMemberId) {
		super.setLoginId(staffMemberId);
		
		if (staffMemberId == null) {
			staffMember = null;
			return;
		}
		
		// force a refresh
		lastCheckTime = System.currentTimeMillis() - HTM.LOGOUT_HANDSET_POLL * 1000;	
				
	}
		
	@SuppressWarnings("unchecked")
	void update(Object[] rfpArray, int estatus0, int estatus1) {
		lastCheckTime = System.currentTimeMillis();
		LOG.trace("[{}] Handset update: {} {}", getAddress(), estatus0, estatus1);
		try {
			for (int i = 0; i < Spectralink.RFP_MAX; i++) {
				Map<String, Integer> rfp = (Map<String, Integer>) rfpArray[i];
				byte rpn = (byte) (rfp.get("rpn") & 0xff);
				this.rfpArray[i].rpn = (int) rpn;
				this.rfpArray[i].rssi = rfp.get("rssi");
			}

			HandsetAlarmSetup has = getHandsetAlarmSetup();
			
			charger = (estatus0 & Spectralink.ESTATUS_CHARGER) != 0;
//			speech = (estatus0 & Spectralink.ESTATUS_SPEECH) != 0;
//			handsfree = (estatus0 & Spectralink.ESTATUS_HANDSFREE) != 0;
//			muted = (estatus0 & Spectralink.ESTATUS_MUTED) != 0;
//			vibrate = (estatus0 & Spectralink.ESTATUS_VIBRATE) != 0;
			battery = estatus0 & Spectralink.ESTATUS_BATTERYMASK;

//			silent = (estatus1 & Spectralink.ESTATUS_SILENT) != 0;
//			absent = (estatus1 & Spectralink.ESTATUS_ABSENT) != 0;
//			multicharger = (estatus1 & Spectralink.ESTATUS_MULTICHARGER) != 0;
//			volume = estatus1 & Spectralink.ESTATUS_VOLUMEMASK;

			if (aiBattery.alarm) {
				if (charger) {
					emitAlarm(false, HandsetAlarmTypes.BATTERY, false);
					aiBattery.alarm = false;
					aiBattery.nextSend = 0;
					LOG.info("[{}] Handset read: BATTERY RESTORE (charging)", getAddress());
				} else if (has != null && battery >= has.getBatteryLevel()) {
					emitAlarm(false, HandsetAlarmTypes.BATTERY, false);
					aiBattery.alarm = false;
					aiBattery.nextSend = 0;
					LOG.info("[{}] Handset read: BATTERY RESTORE (level)", getAddress());
				}
			} else {
				if (has != null && battery < has.getBatteryLevel() && !charger) {
					emitAlarm(true, HandsetAlarmTypes.BATTERY, false);
					aiBattery.alarm = true;
					LOG.info("[{}] Handset read: BATTERY ALARM", getAddress());
				}
			}

			signalErrors = 0;
			if (aiSignal.alarm) {
				emitAlarm(false, HandsetAlarmTypes.SIGNAL, false);
				aiSignal.alarm = false;
				aiSignal.nextSend = 0;
				LOG.info("[{}] Handset read: SIGNAL RESTORE", getAddress());
			}

			updateDb();
			handsetLog(LogSrc.QUERY, null, null);
		} catch (Exception e) {
			LOG.error("[" + getAddress() + "] Handset update", e);
		}
	}

	void endpointRelease(int reason) {
		if (reason == 3 /*USER_NOT_IN_RAGE*/|| reason == 5 /*UNKNOWN_USER*/) {
			signalErrors++;
			for (int i = 0; i < rfpArray.length; i++) {
				rfpArray[i].rpn = Spectralink.RPN_NULL;
				rfpArray[i].rssi = Spectralink.RSSI_NULL;				
			}
			battery = null;
			charger = null;

			HandsetAlarmSetup has = getHandsetAlarmSetup();
			
			if (aiSignal.alarm == false) {
				if (has != null && getSignalErrors() >= has.getSignalErrors()) {
					emitAlarm(true, HandsetAlarmTypes.SIGNAL, false);
					aiSignal.alarm = true;			
					LOG.info("[{}] Handset release: SIGNAL ALARM", getAddress());
				}
			}
		}

		updateDb();
		handsetLog(LogSrc.RELEASE_REASON, reason, null);
	}

	void endpointAttached(boolean attached) {
		if (attached) {
			signalErrors = 0;
			if (aiSignal.alarm) {
				emitAlarm(false, HandsetAlarmTypes.SIGNAL, false);
				aiSignal.alarm = false;
				aiSignal.nextSend = 0;
				LOG.info("[{}] Handset attached: SIGNAL RESTORE", getAddress());

				deleteLastMessages();
			}

			updateDb();
			handsetLog(LogSrc.ATTACHED, null, null);

			// force a refresh
			lastCheckTime = System.currentTimeMillis() - HTM.LOGOUT_HANDSET_POLL * 1000;	
		} else {
			signalErrors++;
			for (int i = 0; i < rfpArray.length; i++) {
				rfpArray[i].rpn = Spectralink.RPN_NULL;
				rfpArray[i].rssi = Spectralink.RSSI_NULL;
			}				
			battery = null;
			charger = null;

			emitAlarm(true, HandsetAlarmTypes.SIGNAL, false);
			aiSignal.alarm = true;			
			LOG.info("[{}] Handset detached: SIGNAL ALARM", getAddress());

			updateDb();
			handsetLog(LogSrc.DETACHED, null, null);
		}
	}

	void endpointCharging(boolean charging) {
		charger = charging;

		if (aiBattery.alarm) {
			if (charger) {
				emitAlarm(false, HandsetAlarmTypes.BATTERY, false);
				aiBattery.alarm = false;
				aiBattery.nextSend = 0;
				LOG.info("[{}] Handset charging: BATTERY RESTORE", getAddress());
			}
		}

		updateDb();
		handsetLog(LogSrc.STATUS, null, null);
	}

	void updateDb() {
		Connection con = null;
		PreparedStatement ps = null;
		try {
			con = Tools.getCon();
			ps = con.prepareStatement("UPDATE handsets SET battery=?, charging=?, sensor=?, "
					+ "rpn0=?, rssi0=?,"
					+ "rpn1=?, rssi1=?,"
					+ "rpn2=?, rssi2=?,"
					+ "rpn3=?, rssi3=?,"
					+ "rpn4=?, rssi4=?,"
					+ "check_time=? "
					+ "WHERE id_handset=?");
			int i = 1;
			ps.setObject(i++, battery);
			ps.setObject(i++, (Boolean) charger);
			ps.setObject(i++, (Integer) sensor);
			for (int x = 0; x < Spectralink.RFP_MAX; x++) {
				if (Spectralink.RPN_NULL.equals(rfpArray[x].rpn)) {
					ps.setObject(i++, null);
					ps.setObject(i++, null);
				} else {
					ps.setObject(i++, rfpArray[x].rpn);
					ps.setObject(i++, rfpArray[x].rssi);
				}
			}
			ps.setLong(i++, System.currentTimeMillis());
			ps.setInt(i++, getHandsetId());
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
			updateStaffMember();
		} catch (Exception e) {
			LOG.error("updateDb", e);
		} finally {
			DbUtils.closeQuietly(con, ps, null);
		}
	}

	public void updateStaffMember() {
		if (staffMember == null) return;

		Connection con = null;
		PreparedStatement ps = null;
		try {
			con = Tools.getCon();
			ps = con.prepareStatement("UPDATE staff_members SET "
					+ "timeouts=?,"
					+ "rejections=?,"
					+ "calls=?,"
					+ "pause_limit=? "
					+ "WHERE id_staff_member=?");
			int i = 1;
			ps.setInt(i++, staffMember.getTimeouts());
			ps.setInt(i++, staffMember.getRejections());
			ps.setInt(i++, staffMember.getCalls());
			ps.setObject(i++, staffMember.getPauseLimit());
			ps.setInt(i++, staffMember.getIdStaff());
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
		} catch (Exception e) {
			LOG.error("updateDb", e);
		} finally {
			DbUtils.closeQuietly(con, ps, null);
		}
		
	}

	
	public void handsetLog(LogSrc src, Integer releaseReason, Connection transaction) {
		Connection con = transaction;
		PreparedStatement ps = null;
		try {
			if (transaction == null) con = Tools.getCon();
			
			ps = con.prepareStatement("INSERT INTO handset_log "
					+ "(id_handset, id_handset_log_src, release_reason, id_staff_member, check_time, battery, charging,"
					+ "rpn0,rssi0,rpn1,rssi1,rpn2,rssi2,rpn3,rssi3,rpn4,rssi4) " 
					+ "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)");
			int i = 1;
			ps.setInt(i++, getHandsetId());
			ps.setInt(i++, src.ordinal());
			ps.setObject(i++, releaseReason);
			ps.setObject(i++, getLoginId());
			ps.setLong(i++, System.currentTimeMillis());
			ps.setObject(i++, battery);
			ps.setObject(i++, charger);
			for (int x = 0; x < Spectralink.RFP_MAX; x++) {
				if (Spectralink.RPN_NULL.equals(rfpArray[x].rpn)) {
					ps.setObject(i++, null);
					ps.setObject(i++, null);
				} else {
					ps.setObject(i++, rfpArray[x].rpn);
					ps.setObject(i++, rfpArray[x].rssi);
				}
			}				
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
		} catch (Exception e) {
			LOG.error("handsetLog", e);
		} finally {
			if (transaction == null) {
				DbUtils.closeQuietly(con, ps, null);
			} else {
				DbUtils.closeQuietly(null, ps, null);
			}
		}
	}

	void checkResend() {
		if (aiBattery.resend()) {
			emitAlarm(true, HandsetAlarmTypes.BATTERY, true);
		}
		if (aiSignal.resend()) {
			emitAlarm(true, HandsetAlarmTypes.SIGNAL, true);
		}
	}

	private void emitAlarm(boolean alarm, HandsetAlarmTypes type, boolean isResend) {
		boolean logNow = true;
		long now = System.currentTimeMillis();
		boolean notified = false;
		int resend = 0;
		AlarmInfo ai = type == HandsetAlarmTypes.BATTERY ? aiBattery : aiSignal;

		Map<String,String> vars = new HashMap<String,String>();
		vars.put("$handset", getHandset());
		vars.put("$address", getAddress());
		vars.put("$agent", getStaffMember() == null ? "" : getStaffMember().getStaff());
		
		HandsetAlarmSetup has = getHandsetAlarmSetup();
		if (has != null) {
			resend = has.getResend();

			AlarmEmail ae = new AlarmEmail(type == HandsetAlarmTypes.BATTERY ? AlarmTypes.HANDSET_BATTERY : AlarmTypes.HANDSET_SIGNAL, type == HandsetAlarmTypes.BATTERY ? has.getBatteryEmail() : has.getSignalEmail());
			if (ae.enabled) {
				logNow = false;										
				AlarmsDaemon.getInstance().alarm(ae, alarm, vars);
				notified = true;
			}
			
			MessageControl MC = HTM.getMessageControl();
			HandsetMessageAction hma = type == HandsetAlarmTypes.BATTERY ? has.getBatteryMsg() : has.getSignalMsg();
			String format = hma.getFormat();
			format = format.replace("$e", alarm ? "Alarme" : "Restauração");
			format = format.replace("$h", getHandset());
			format = format.replace("$a", getAddress());
			format = format.replace("$m", getStaffMember() == null ? "" : getStaffMember().getStaff());
			List<Handset> spectralinkHandsets = HTM.getGroupMembers(hma.getGroupId(), hma.getScript());
			if (hma.isSms()) {
				format = format.replace("$t", "");
				for (Handset h : spectralinkHandsets) {
					MC.addMessage(h.getAddress(), format, hma.getAlertType().id, null, hma.getMessageValidity());
				}
			} else {
				String text = hma.getScreen().getText() == null ? "" : hma.getScreen().getText(); 
				format = format.replace("$t", text);
				hma.getScreen().setText(format);
				for (Handset h : spectralinkHandsets) {
					MC.addMessage(h.getAddress(), hma.getScreen(), null, hma.getMessageValidity());
				}
			}
			notified = true;
		}

		if (logNow && !isResend) {
			try {
				BackendServiceImpl.createAlarmEvent(type == HandsetAlarmTypes.BATTERY ? AlarmTypes.HANDSET_BATTERY : AlarmTypes.HANDSET_SIGNAL, alarm, vars);
			} catch (MetaException e) {
			}
		}

		if (notified && alarm && resend > 0) {
			ai.nextSend = now + (resend * 1000);
		} 
	}

	private void deleteLastMessages() {
		Connection con = null;
		PreparedStatement ps = null;
		ResultSet r = null;
		try {
			long t2 = System.currentTimeMillis();
			long t1 = t2 - Integer.parseInt(Config.get("sl.attach_task_delete_hours")) * 60 * 60 * 1000;
			int validityInSeconds = Integer.parseInt(Config.get("sl.delete_validity_minutes")) * 60;
			MessageControl mc = SpectralinkTaskManager.getInstance().getMessageControl();

			con = Tools.getCon();
			ps = con.prepareStatement("SELECT id_msf " + 
					"FROM msf_log m " + 
					"LEFT JOIN events e ON m.id_event=e.id_event " + 
					"LEFT JOIN transports t ON m.id_transport=t.id_transport " + 
					"LEFT JOIN handset_events he ON m.id_handset_event=he.id_handset_event " + 
					"WHERE m.id_handset=? AND " + 
					"(CASE " + 
					"WHEN m.id_event IS NOT NULL AND e.t0 BETWEEN ? AND ? AND e.t3 IS NOT NULL THEN 1 " + 
					"WHEN m.id_transport IS NOT NULL AND t.t0 BETWEEN ? AND ? AND t.t4 IS NOT NULL THEN 2 " + 
					"WHEN m.id_handset_event IS NOT NULL AND he.t0 BETWEEN ? AND ? AND he.t3 IS NOT NULL THEN 3 " + 
					"END) IN (1,2,3)");
			int i = 1;
			ps.setInt(i++, getHandsetId());
			ps.setLong(i++, t1);
			ps.setLong(i++, t2);
			ps.setLong(i++, t1);
			ps.setLong(i++, t2);
			ps.setLong(i++, t1);
			ps.setLong(i++, t2);			
			LOG.debug(Tools.stripObject(ps));
			r = ps.executeQuery();
			while (r.next()) {
				mc.addDelete(Spectralink.PRIORITY_LOW, getAddress() + "", r.getInt("id_msf"), validityInSeconds, 0);
				LOG.info("[{}] ATTACHED: DELETE EVENT {} QUEUED", getAddress(), r.getInt("id_msf"));
			}
		} catch (Exception e) {
			LOG.error("deleteLastMessage", e);
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}

	private void updateRfpFromSensorData(byte[] data) {
		if (data == null || data.length < 2 + (Spectralink.RFP_MAX * 2) ) return;
		int index = 0;
		int estatus0 = data[index++] & 0xff;
		int estatus1 = data[index++] & 0xff;
		Object[] rfpArray = new Object[Spectralink.RFP_MAX];
		for (int i = 0; i < Spectralink.RFP_MAX; i++) {
			Map<String, Integer> rfpMap = new HashMap<String, Integer>();
			rfpMap.put("rpn", (int) data[index++] & 0xff);
			rfpMap.put("rssi", (int) data[index++] & 0xff);
			rfpArray[i] = rfpMap;
		}
		update(rfpArray, estatus0, estatus1);
	}
	
	public void sensorDisabled() {
		if (!Objects.equals(Spectralink.HE_SENSOR_DISABLED, sensor)) {
			sensor = Spectralink.HE_SENSOR_DISABLED;
			updateDb();
		}
	}
	
	public void sensorAlarm(int element, byte[] data) {
		try {
			updateRfpFromSensorData(data);
			if (!Objects.equals(Spectralink.HE_SENSOR_ALARM, sensor)) {
				sensor = Spectralink.HE_SENSOR_ALARM;
				updateDb();
			}
			handsetLog(LogSrc.SENSOR_ALARM, null, null);
			HandsetAlarmSetup has = getHandsetAlarmSetup();
			if (has == null) return;
			boolean proceed = false;
			for (Rfp rfp : rfpArray) {
				if (rfp.getRssiPercent() >= has.getMinManDownSignal() && has.getRpnList().contains(rfp.rpn)) {
					proceed = true;
					break;
				}
			}
			if (proceed == false) return;
			HandsetAlarmEvent hae = new HandsetAlarmEvent();
			hae.action = HandsetAlarmActions.ADD;
			hae.spectralinkHandset = this;
			hae.has = has;
			HandsetEventsDaemon.getInstance().addAction(hae);
		} catch (Exception e) {
			LOG.error("sensorAlarm", e);
		}
	}

	public void sensorRestore(int element, byte[] data) {
		try {
			updateRfpFromSensorData(data);
			if (!Objects.equals(Spectralink.HE_SENSOR_NORMAL, sensor)) {
				sensor = Spectralink.HE_SENSOR_NORMAL;
				updateDb();
			}
			handsetLog(LogSrc.SENSOR_RESTORE, null, null);		
	
			HandsetAlarmSetup has = getHandsetAlarmSetup();
			if (has == null) return;
			
			HandsetAlarmEvent hae = new HandsetAlarmEvent();
			hae.action = HandsetAlarmActions.RESTORE;
			hae.spectralinkHandset = this;
			HandsetEventsDaemon.getInstance().addAction(hae);
		} catch (Exception e) {
			LOG.error("sensorRestore", e);
		}		
	}
	
	public void handsetResponse() {
		HandsetAlarmSetup has = getHandsetAlarmSetup();
		if (has == null) return;
		
		HandsetAlarmEvent hae = new HandsetAlarmEvent();
		hae.action = HandsetAlarmActions.ACK;
		hae.spectralinkHandset = this;
		HandsetEventsDaemon.getInstance().addAction(hae);
	}

	private HandsetAlarmSetup getHandsetAlarmSetup() {
		StaffMember member = getStaffMember();
		if (member == null) return null;
		Integer handsetAlarmSetupId = member.getHandsetAlarmSetupId();
		if (handsetAlarmSetupId == null) return null;
		
		Connection con = null;
		PreparedStatement ps = null;
		ResultSet r = null;

		try {
			con = Tools.getCon();
			ps = con.prepareStatement("SELECT * FROM handset_alarm_setup WHERE id_handset_alarm_setup=?");
			ps.setInt(1, handsetAlarmSetupId);
			LOG.debug(Tools.stripObject(ps));
			r = ps.executeQuery();
			if (r.next()) {
				HandsetAlarmSetup has = GsonBaseModel.gson.fromJson(r.getString("setup"), HandsetAlarmSetup.class);
				return has;
			}
			return null;
		} catch (Exception e) {
			LOG.error("getHandsetAlarmSetup", e);
			return null;
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}			
	}

	public Rfp getRfp(int i) { return rfpArray[i]; }
	public int getSignalErrors() { return signalErrors; }
	public long getLastAttempt() { return lastAttempt; }
	public void setLastAttempt(long lastAttempt) { this.lastAttempt = lastAttempt; }
	public long getLastCheckTime() { return lastCheckTime; }
	public void setLastCheckTime(long lastCheckTime) { this.lastCheckTime = lastCheckTime; }
	public Boolean isCharging() { return charger; }

	public void randomizeNextCheck() {
		int pollTime = getLoginId() == null ? HTM.LOGOUT_HANDSET_POLL : HTM.LOGIN_HANDSET_POLL;
		lastCheckTime = System.currentTimeMillis() - ( 1000 * new Random().nextInt(pollTime) );
	}
}