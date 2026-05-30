package com.sh.multitone.upgrade.oldstruct;

import java.io.Serializable;

public class MsfAlarm implements Serializable {
	private static final long serialVersionUID = 1L;

	private String format;
	private Msf alarmMsf = new Msf();
	private Msf restoreMsf = new Msf();
	private MsfAlarmTypes alarmType;
	
	public enum MsfAlarmTypes { BATTERY, SIGNAL };
	
	public MsfAlarm() {}
	public MsfAlarm(MsfAlarmTypes type) {
		alarmType = type;
		format = "$t: ramal $a";
				
		alarmMsf.setAlertPattern(0x1);
		alarmMsf.setAlertTone(0x1);
		alarmMsf.setAlertVolume(1);
		alarmMsf.setIcon(type == MsfAlarmTypes.BATTERY ? 0x61 : 0x12); //MSF_RED_BATTERY_ALARM || MSF_BLUE_WIRELESS_ALARM 
		alarmMsf.setResponses(0x80); 
		alarmMsf.setText("Alarme");
		alarmMsf.setLeftButton("Apagar");
		alarmMsf.setRightButton("-");

		restoreMsf.setAlertPattern(0x1);
		restoreMsf.setAlertTone(0x1);
		restoreMsf.setAlertVolume(1);
		restoreMsf.setIcon(0x80);
		restoreMsf.setResponses(0x80);
		restoreMsf.setText("Normal");
		restoreMsf.setLeftButton("Apagar");
		restoreMsf.setRightButton("-");	
	}	
	
	public void setFormat(String s) {format = s;}
	public String getFormat() {return format;}	
	public Msf getAlarmMsf() {return alarmMsf;}
	public Msf getRestoreMsf() {return restoreMsf;}
	public MsfAlarmTypes getAlarmType() {return alarmType;}	
}
