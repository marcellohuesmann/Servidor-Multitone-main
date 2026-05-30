package com.sh.multitone.shared.task;

public class HandsetMessageAction extends Action {
	private static final long serialVersionUID = 1L;
	
	public enum SmsAlertTypes {
		SILENT(0, "Silencioso"),
		PATTERN_2(1, "Toque 9"),
		PATTERN_3(2, "Toque 6"),
		PATTERN_4(3, "Toque 7"), 
		PATTERN_5(4, "Bipe"),
		PATTERN_6(5, "Clique"),
		PATTERN_7(6, "OK"),
		VIBRATE(7, "Vibrar");
		public final int id;
		public final String desc;
		SmsAlertTypes(int id, String desc) { this.id = id; this.desc = desc; }
		public static SmsAlertTypes fromId(int id) {
			for (SmsAlertTypes a : SmsAlertTypes.values()) {
				if (a.id == id) return a;
			}
			return null;
		}
	}
	
	private String script;
	private int groupId;
	private String format;
	private SmsAlertTypes alertType = SmsAlertTypes.SILENT;
	private boolean sms;
	private HandsetScreen screen;
	private int messageValidity;
	
	public HandsetMessageAction() { 
		super(ActionTypes.SL_SMS);
		screen = new HandsetScreen();
	}
	
	public int getGroupId() { return groupId; }
	public void setGroupId(int groupId) { this.groupId = groupId; }
	public String getFormat() { return format; }
	public void setFormat(String format) { this.format = format; }
	public boolean isSms() { return sms; }
	public void setSms(boolean sms) { this.sms = sms; }
	public HandsetScreen getScreen() { return screen; }
	public void setScreen(HandsetScreen screen) { this.screen = screen; }
	public String getScript() { return script; }
	public void setScript(String script) { this.script = script; }
	public int getMessageValidity() { return messageValidity; }
	public void setMessageValidity(int messageValidity) { this.messageValidity = messageValidity; }
	public SmsAlertTypes getAlertType() { return alertType; }
	public void setAlertType(SmsAlertTypes alertType) { this.alertType = alertType; }
}
