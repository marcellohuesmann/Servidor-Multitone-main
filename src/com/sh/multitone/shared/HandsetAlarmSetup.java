package com.sh.multitone.shared;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

import com.extjs.gxt.ui.client.data.BaseModel;
import com.sh.multitone.shared.task.HandsetMessageAction;
import com.sh.multitone.shared.task.HandsetMessageAction.SmsAlertTypes;
import com.sh.multitone.shared.task.HandsetTaskAction;

public class HandsetAlarmSetup implements Serializable {
	private static final long serialVersionUID = 1L;
	public static final String MD_RESTORE_MSG = "Restauração homem caído";
	public static final String MD_ACK_MSG = "Resposta homem caído";
	public static final String MD_ALARM_MSG = "Alarme homem caído";
	public static final String MD_ACTIVE_MSG = "Sensores ativos";
	public static final String MD_INACTIVE_MSG = "Sensores inativos";
	public static final String MD_FAILED_MSG = "Falha ao configurar";
	private int id;
	private String name;
	private int resend;
	private HandsetMessageAction batteryMsg;
	private HandsetMessageAction signalMsg;
	private HandsetMessageAction mdMsg; 
	private HandsetMessageAction mdRestore;
	private HandsetMessageAction mdAck;
	private HandsetMessageAction mdActive;
	private HandsetMessageAction mdInactive;
	private HandsetMessageAction mdFailed;
	private HandsetTaskAction mdTask;
	private BaseModel batteryEmail;
	private BaseModel signalEmail;	
	private HandsetSensors sensorsConfig;
	
//	private BaseModel mdEmail;
	private List<Integer> rpnList = new ArrayList<Integer>();
	private int minManDownSignal = 50;
	private int batteryLevel;
	private int signalErrors;

	public HandsetAlarmSetup() {
		name = "Novo perfil de alarme";
				
		batteryMsg = new HandsetMessageAction();
		batteryMsg.setName("Alarme de bateria");
		batteryMsg.setFormat("$e: $a $m");
		batteryMsg.setAlertType(SmsAlertTypes.PATTERN_2);
		batteryMsg.setSms(true);
		
		signalMsg = new HandsetMessageAction();
		signalMsg.setName("Alarme de sinal");
		signalMsg.setFormat("$e: $a $m");
		signalMsg.setAlertType(SmsAlertTypes.PATTERN_2);
		signalMsg.setSms(true);
		
		mdActive = new HandsetMessageAction();
		mdActive.setFormat("$a ($m) Alarme homem caído ativo");
		mdActive.setName(MD_ACTIVE_MSG);
		
		mdInactive = new HandsetMessageAction();
		mdInactive.setFormat("$a ($m) Alarme homem caído inativo");
		mdInactive.setName(MD_INACTIVE_MSG);
		
		mdFailed = new HandsetMessageAction();
		mdFailed.setFormat("$a ($m) $e");
		mdFailed.setName(MD_FAILED_MSG);
		
		mdRestore = new HandsetMessageAction();
		mdRestore.setName(MD_RESTORE_MSG);
		mdRestore.setFormat("$a ($m) Sensor normalizado");
		mdRestore.setSms(true);

		mdAck = new HandsetMessageAction();
		mdAck.setFormat("$a ($m) Interação no ramal");
		mdAck.setName(MD_ACK_MSG);
		mdAck.setSms(true);

		mdMsg = new HandsetMessageAction();
		mdMsg.setName(MD_ALARM_MSG);
		mdMsg.setSms(false);
		
		mdTask = new HandsetTaskAction();
		mdTask.setFormat("$a ($m) $l");
		mdTask.setName("Tarefa homem caído");
		
		batteryEmail = initModel();
		signalEmail = initModel();
//		mdEmail = initModel();
	}
	
	private BaseModel initModel() {
		BaseModel model = new BaseModel();
		
		model.set("enabled", false);
		model.set("to", null);
		model.set("cc", null);
		model.set("bcc", null);
		model.set("subject", null);
		model.set("subject_restore", null);
		model.set("text", null);
		model.set("text_restore", null);
		
		return model;
	}
	
	public int getId() { return id; }
	public String getName() { return name; }
	public int getResend() { return resend; }
	public HandsetMessageAction getBatteryMsg() { return batteryMsg; }
	public HandsetMessageAction getSignalMsg() { return signalMsg; }
	public HandsetMessageAction getMdMsg() { return mdMsg; }
	public HandsetMessageAction getMdRestore() { return mdRestore; }
	public HandsetMessageAction getMdAck() { return mdAck; }
	public HandsetTaskAction getMdTask() { return mdTask; }
	public BaseModel getBatteryEmail() { return batteryEmail; }
	public BaseModel getSignalEmail() { return signalEmail; }
//	public BaseModel getMdEmail() { return mdEmail; }
	public void setId(int id) { this.id = id; }
	public void setName(String name) { this.name = name; }
	public void setResend(int resend) { this.resend = resend; }
	public void setBatteryMsg(HandsetMessageAction batteryMsg) { this.batteryMsg = batteryMsg; }
	public void setSignalMsg(HandsetMessageAction signalMsg) { this.signalMsg = signalMsg; }
	public void setMdMsg(HandsetMessageAction mdMsg) { this.mdMsg = mdMsg; }
 	public void setMdRestore(HandsetMessageAction mdRestore) { this.mdRestore = mdRestore; }
	public void setMdAck(HandsetMessageAction mdAck) { this.mdAck = mdAck; }
	public void setMdTask(HandsetTaskAction mdTask) { this.mdTask = mdTask; }
	public void setBatteryEmail(BaseModel batteryEmail) { this.batteryEmail = batteryEmail; }
	public void setSignalEmail(BaseModel signalEmail) { this.signalEmail = signalEmail; }
//	public void setMdEmail(BaseModel mdEmail) { this.mdEmail = mdEmail; }	 
	public List<Integer> getRpnList() { return rpnList; }
	public void setRpnList(List<Integer> rpnList) { this.rpnList = rpnList; }
	public int getMinManDownSignal() { return minManDownSignal; }
	public void setMinManDownSignal(int minManDownSignal) { this.minManDownSignal = minManDownSignal; }
	public int getBatteryLevel() { return batteryLevel; }
	public void setBatteryLevel(int batteryLevel) { this.batteryLevel = batteryLevel; }
	public int getSignalErrors() { return signalErrors; }
	public void setSignalErrors(int signalErrors) { this.signalErrors = signalErrors; }
	public HandsetMessageAction getMdActive() { return mdActive; }
	public void setMdActive(HandsetMessageAction mdActive) { this.mdActive = mdActive; }
	public HandsetMessageAction getMdInactive() { return mdInactive; }
	public void setMdInactive(HandsetMessageAction mdInactive) { this.mdInactive = mdInactive; }
	public HandsetMessageAction getMdFailed() { return mdFailed; }
	public void setMdFailed(HandsetMessageAction mdFailed) { this.mdFailed = mdFailed; }
	public HandsetSensors getSensorsConfig() { return sensorsConfig; }
	public void setSensorsConfig(HandsetSensors sensorsConfig) { this.sensorsConfig = sensorsConfig; }

	public BaseModel toModel() {
		BaseModel model = new BaseModel();
		model.set("id_handset_alarm_setup", id);
		model.set("handset_alarm_setup", name);
		model.set("has", this);
		return model;
	}
}
