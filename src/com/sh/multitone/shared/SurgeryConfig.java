package com.sh.multitone.shared;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.extjs.gxt.ui.client.store.ListStore;
import com.sh.multitone.shared.SurgeryMap.SurgeryRoomStates;
import com.sh.multitone.shared.SurgeryNotification.NotificationTypes;
import com.sh.multitone.shared.SurgeryStep.SurgerySteps;

public class SurgeryConfig implements Serializable {

	private static final long serialVersionUID = 1L;

	private List<KeyValueModel> rooms = new ArrayList<KeyValueModel>();
	private List<KeyValueModel> tags = new ArrayList<KeyValueModel>();
	private Map<NotificationTypes, String> notificationColors = new HashMap<SurgeryNotification.NotificationTypes, String>();
	private Map<SurgerySteps, String> surgeryMilestones = new HashMap<SurgerySteps, String>();
	private Map<SurgeryRoomStates, String> roomStateColors = new HashMap<SurgeryRoomStates, String>();
	private String mode;
	private int surgicalSuitId;
	private int minGapMinutes;
	private int minDurationMinutes;
	private int nextSurgeryStartMinutes;
	private int stage3PreSurgeryMinutes;
	private int maintenanceSeconds;
	private int maintenanceLimitSeconds;
	private int maxSurgeryRemoveCount;
	private int cpRetainTime;
	private String pendingColor;
	private String overlappedColor;
	private String savedColor;
	private String onTimeColor;
	private String delayColor;
	private String criticalDelayColor;
	private String earlyFinishedColor;
	private String finishedColor;
	private String arLocationRegExp;
	private String preLocationRegExp;
	private float spTargetPercent;
	private int spMaxDelay;
	private boolean allowCollapsedSurgeries;
	
	public SurgeryConfig() {
		for (NotificationTypes sat : NotificationTypes.values()) {
			notificationColors.put(sat, "#FFFFFF");
		}
		for (SurgerySteps s : SurgerySteps.values()) {
			surgeryMilestones.put(s, s.defConfig);
		}
		for (SurgeryRoomStates rs : SurgeryRoomStates.values()) {
			roomStateColors.put(rs, "#FFFFFF");
		}
	}

	public void setMode(String mode) { this.mode = mode; }
	public String getMode() { return mode; }
	public List<KeyValueModel> getRooms() { return rooms; }
	public List<KeyValueModel> getTags() { return tags; }
	public String getNotificationColor(NotificationTypes nt) { return notificationColors.get(nt); }
	public void setNotificationColor(NotificationTypes nt, String color) { notificationColors.put(nt, color); }
	public int getSurgicalSuitId() { return surgicalSuitId; }
	public int getMinGapMinutes() { return minGapMinutes; }
	public int getMinDurationMinutes() { return minDurationMinutes; }
	public int getNextSurgeryStartMinutes() { return nextSurgeryStartMinutes; }
	public String getPendingColor() { return pendingColor; }
	public String getOverlappedColor() { return overlappedColor; }
	public String getSavedColor() { return savedColor; }
	public void setRooms(List<KeyValueModel> rooms) { this.rooms = rooms; }
	public void setTags(List<KeyValueModel> tags) { this.tags = tags; }
	public void setSurgicalSuitId(int surgicalSuitId) { this.surgicalSuitId = surgicalSuitId; }
	public void setMinGapMinutes(int minGapMinutes) { this.minGapMinutes = minGapMinutes; }
	public void setMinDurationMinutes(int minDurationMinutes) { this.minDurationMinutes = minDurationMinutes; }
	public void setNextSurgeryStartMinutes(int nextSurgeryStartMinutes) { this.nextSurgeryStartMinutes = nextSurgeryStartMinutes; }
	public void setPendingColor(String pendingColor) { this.pendingColor = pendingColor; }
	public void setOverlappedColor(String overlappedColor) { this.overlappedColor = overlappedColor; }
	public void setSavedColor(String savedColor) { this.savedColor = savedColor; }
	public String getTagLabelById(int id) { return getValue(tags, id); }
	public String getRoomLabelById(int id) { return getValue(rooms, id); }
	public String getMilestone(SurgerySteps s) { return surgeryMilestones.get(s); }
	public void setMilestone(SurgerySteps s, String config) { surgeryMilestones.put(s, config); }
	private String getValue(List<KeyValueModel> kvList, int id) {
		ListStore<KeyValueModel> store = new ListStore<KeyValueModel>();
		store.add(kvList);
		KeyValueModel kvm = store.findModel("id", id);
		return kvm == null ? "" : kvm.getValue();
	}
	public KeyValueModel getRoomById(int id) {
		ListStore<KeyValueModel> store = new ListStore<KeyValueModel>();
		store.add(rooms);
		return store.findModel("id", id);
	}
	public String getOnTimeColor() { return onTimeColor; }
	public String getDelayColor() { return delayColor; }
	public String getCriticalDelayColor() { return criticalDelayColor; }
	public String getFinishedColor() { return finishedColor; }
	public void setOnTimeColor(String onTimeColor) { this.onTimeColor = onTimeColor; }
	public void setDelayColor(String delayColor) { this.delayColor = delayColor; }
	public void setCriticalDelayColor(String criticalDelayColor) { this.criticalDelayColor = criticalDelayColor; }
	public void setFinishedColor(String finishedColor) { this.finishedColor = finishedColor; }
	public String getEarlyFinishedColor() { return earlyFinishedColor; }
	public void setEarlyFinishedColor(String earlyFinishedColor) { this.earlyFinishedColor = earlyFinishedColor; }
	public void setRoomStateColor(SurgeryRoomStates state, String color) { roomStateColors.put(state, color); }
	public String getRoomStateColor(SurgeryRoomStates state) { return roomStateColors.get(state); }
	public int getStage2PreSurgeryMinutes() { return stage3PreSurgeryMinutes; }
	public void setStage2PreSurgeryMinutes(int stage1PreSurgeryMinutes) { this.stage3PreSurgeryMinutes = stage1PreSurgeryMinutes; }
	public int getMaintenanceSeconds() { return maintenanceSeconds; }
	public void setMaintenanceSeconds(int maintenanceSeconds) { this.maintenanceSeconds = maintenanceSeconds; }
	public int getMaintenanceLimitSeconds() { return maintenanceLimitSeconds; }
	public void setMaintenanceLimitSeconds(int maintenanceLimitSeconds) { this.maintenanceLimitSeconds = maintenanceLimitSeconds; }
	public int getMaxSurgeryRemoveCount() { return maxSurgeryRemoveCount; }
	public void setMaxSurgeryRemoveCount(int maxSurgeryRemoveCount) { this.maxSurgeryRemoveCount = maxSurgeryRemoveCount; }
	public String getArLocationRegExp() { return arLocationRegExp; }
	public void setArLocationRegExp(String arLocationRegExp) { this.arLocationRegExp = arLocationRegExp; }
	public String getPreLocationRegExp() { return preLocationRegExp; }
	public void setPreLocationRegExp(String preLocationRegExp) { this.preLocationRegExp = preLocationRegExp; }
	public float getSpTargetPercent() { return spTargetPercent; }
	public void setSpTargetPercent(float spTargetPercent) { this.spTargetPercent = spTargetPercent; }
	public int getSpMaxDelay() { return spMaxDelay; }
	public void setSpMaxDelay(int spMaxDelay) { this.spMaxDelay = spMaxDelay; }	
	public boolean isAllowCollapsedSurgeries() { return allowCollapsedSurgeries; }
	public void setAllowCollapsedSurgeries(boolean allowCollapsedSurgeries) { this.allowCollapsedSurgeries = allowCollapsedSurgeries; }
	public int getCpRetainTime() { return cpRetainTime; }
	public void setCpRetainTime(int cpRetainTime) { this.cpRetainTime = cpRetainTime; }
	
		
}
