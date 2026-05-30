package com.sh.multitone.shared.task;

import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

import com.sh.multitone.client.setup.HandsetScreenWidget.DisplayModes;

public class HandsetScreen implements Serializable {
	private static final long serialVersionUID = 1L;
	
	public static final int R_ACCEPT = 0x2;
	public static final int R_REJECT = 0x8;
	public static final int R_START = 0x10;
	public static final int R_FINISH = 0x40;
	
	private int icon;
	private int color = DisplayModes.BLACK_WHITE.nibble;
	private String text;
	private int tone = 1;
	private int pattern = 1;
	private int volume = 0;
	private int responses;
	private boolean vibrate = false;
	private boolean enabled = true;
	
	private Map<Integer, HandsetScreen> screens = new HashMap<Integer, HandsetScreen>();

	
	public HandsetScreen() {};
	public HandsetScreen(String text) { this.text = text; }
	public HandsetScreen(String text, int volume) { this.text = text; this.volume = volume; }
	public HandsetScreen(String text, int volume, int responses) { this.text = text; this.volume = volume; this.responses = responses; }
	public void setIcon(int i) {icon = i;}
	public int getIcon() {return icon;}
	public void setColor(int i) {color = i;}
	public int getColor() {return color;}
	public void setText(String s) {text = s;}
	public String getText() {return text;}
	public void setAlertTone(int i) {tone = i;}
	public int getAlertTone() {return tone;}
	public void setAlertPattern(int i) {pattern = i;}
	public int getAlertPattern() {return pattern;}
	public void setAlertVolume(int i) {volume = i;}
	public int getAlertVolume() {return volume;}
	public void setResponses(int i) {responses = i;}
	public int getResponses() {return responses;}
	public boolean hasResponse(int response) { return (responses & response) == response; }
	public boolean isVibrate() { return vibrate; }
	public void setVibrate(boolean vibrate) { this.vibrate = vibrate; }
	
	public HandsetScreen setScreen(int responseMask, HandsetScreen screen) { screens.put(responseMask, screen); return screen; }
	public HandsetScreen getScreen(int responseMask) { return screens.get(responseMask); }
	public void setEnabled(boolean enabled) { this.enabled = enabled; }	
	public boolean isEnabled() { return enabled; }
}
