package com.sh.multitone.shared;

import java.io.Serializable;

public class SurgeryMilestone implements Serializable {
	private static final long serialVersionUID = 1L;

	public enum SurgeryMilestoneStates {
		IDLE("Aguardando"),
		ON_TIME("No prazo"),
		DELAY("Alerta"),
		ALARM("Alarme");
		public final String desc;
		SurgeryMilestoneStates(String desc) { this.desc = desc; }
	}
		
	private SurgeryMilestoneStates state = SurgeryMilestoneStates.IDLE; 
	private String config;
	private DateInterval expected = new DateInterval();
	private String alert;
	private String alarm;
	
	public SurgeryMilestone() { }
	public SurgeryMilestone(String config) { this.config = config; }
	public SurgeryMilestoneStates getState() { return state; }
	public void setState(SurgeryMilestoneStates state) { this.state = state; }
	public String getConfig() { return config; }
	public void setConfig(String config) { this.config = config; }
	public String getAlert() { return alert; }
	public String getAlarm() { return alarm; }
	public void setAlert(String alert) { this.alert = alert; }
	public void setAlarm(String alarm) { this.alarm = alarm; }
	public boolean hasControl() { return alert != null || alarm != null; }
	public DateInterval getExpected() { return expected; }
	public void setExpected(DateInterval expected) { this.expected = expected; }
	
}
