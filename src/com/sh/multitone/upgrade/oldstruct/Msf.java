package com.sh.multitone.upgrade.oldstruct;

import java.io.Serializable;

public class Msf implements Serializable {
	private static final long serialVersionUID = 1L;
	
	private int icon;
	private int color;
	private String text;
	private int alertTone;
	private int alertPattern;
	private int alertVolume;
	private int responses;
	private String leftButton;
	private String rightButton;
	private boolean vibrate = false;
	
	public Msf() {};
	public void setIcon(int i) {icon = i;}
	public int getIcon() {return icon;}
	public void setColor(int i) {color = i;}
	public int getColor() {return color;}
	public void setText(String s) {text = s;}
	public String getText() {return text;}
	public void setAlertTone(int i) {alertTone = i;}
	public int getAlertTone() {return alertTone;}
	public void setAlertPattern(int i) {alertPattern = i;}
	public int getAlertPattern() {return alertPattern;}
	public void setAlertVolume(int i) {alertVolume = i;}
	public int getAlertVolume() {return alertVolume;}
	public void setResponses(int i) {responses = i;}
	public int getResponses() {return responses;}
	public void setLeftButton(String s) {leftButton = s;}
	public String getLeftButton() {return leftButton;}
	public void setRightButton(String s) {rightButton = s;}
	public String getRightButton() {return rightButton;}
	public boolean isVibrate() { return vibrate; }
	public void setVibrate(boolean vibrate) { this.vibrate = vibrate; }
	
}
