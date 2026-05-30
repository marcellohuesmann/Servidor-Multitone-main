package com.sh.multitone.shared;

import java.io.Serializable;

public class HandsetSensors implements Serializable {
	private static final long serialVersionUID = 1L;
	
	public HandsetSensors() {
		preAlarm = 5;
		motion = 1;
		inclination = 1;
		threshold = 0;
		notificationInterval = 15;
	}
	
	private int preAlarm;
	private int motion;
	private int inclination;
	private int threshold;
	private int notificationInterval;

	public int getPreAlarm() { return preAlarm; }
	public int getMotion() { return motion; }
	public int getInclination() { return inclination; }
	public int getThreshold() { return threshold; }
	public int getNotificationInterval() { return notificationInterval; }
	public void setPreAlarm(int preAlarm) { this.preAlarm = preAlarm; }
	public void setMotion(int motion) { this.motion = motion; }
	public void setInclination(int inclination) { this.inclination = inclination; }
	public void setThreshold(int threshold) { this.threshold = threshold; }
	public void setNotificationInterval(int notificationInterval) { this.notificationInterval = notificationInterval; }
	
}
