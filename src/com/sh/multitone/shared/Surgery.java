package com.sh.multitone.shared;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.extjs.gxt.ui.client.data.ModelData;
import com.sh.multitone.shared.SurgeryMilestone.SurgeryMilestoneStates;
import com.sh.multitone.shared.SurgeryStep.SurgerySteps;

public class Surgery implements Serializable {
	public enum SurgeryStates {
		PENDING(1, "Pendente de marcação"),
		CONFIGURED(2, "Sala marcada"),
		EXECUTED(3, "Realizada"),
		TRANSFERRED(4, "Transferida"),
		CANCELED(5, "Cancelada");
		public final int id;
		public final String desc;
		SurgeryStates(int id, String desc) { this.id = id; this.desc = desc; }
		public static SurgeryStates fromId(int id) {
			for (SurgeryStates s : SurgeryStates.values()) {
				if (id == s.id) return s; 
			}
			return null;
		}
	}
	private static final long serialVersionUID = 1;
	
	private int id;
	private int originalMapId;
	private int bedId;
	private int mvId;

	private String patient;
	private String surgery;
	private String surgeon;
	private int surgeryId;
	private int surgeonId;
	private int surgeries;
	private int tagId;
	private int tag;
	private SurgeryStates state;
	private DateInterval currentInterval;
	private DateInterval cleaningInterval;
	private DateInterval scheduleInterval;
	private DateInterval setupInterval;	
	private String remarks;
	private List<Integer> tags = new ArrayList<Integer>();
	private Map<SurgerySteps, SurgeryStep> steps = new LinkedHashMap<SurgerySteps, SurgeryStep>();
	private int startDelay;
	private int delay;
	private int finalDelay;
	private SurgeryMilestoneStates delayState = SurgeryMilestoneStates.IDLE;
	
	private ModelData report;
	
	private Integer transportId;
	
	private Integer patientDelayId;
	
	private boolean surgeonPanelReady;
	
	private boolean priorityCleaning;
	
	private transient int removeCounter;
	
	private String tagCheckin;
	private String tagRoom;
	private String tagAr;
	private String tagCheckout;
	
	public Surgery() {
		cleaningInterval = new DateInterval();
		for (SurgerySteps step : SurgerySteps.values()) {
			steps.put(step, new SurgeryStep(step));
		}		
	}

	public int getId() { return id; }
	public void setId(int id) { this.id = id; }	
	public int getOriginalMapId() { return originalMapId; }
	public void setOriginalMapId(int originalMapId) { this.originalMapId = originalMapId; }
	public int getBedId() { return bedId; }
	public void setBedId(int bedId) { this.bedId = bedId; }
	public int getMvId() { return mvId; }
	public void setMvId(int mvId) { this.mvId = mvId; }	
	public String getPatient() { return patient; }
	public void setPatient(String patient) { this.patient = patient; }
	public String getSurgery() { return surgery; }
	public void setSurgery(String surgery) { this.surgery = surgery; }
	public String getSurgeon() { return surgeon; }
	public void setSurgeon(String surgeon) { this.surgeon = surgeon; }
	public List<Integer> getTags() { return tags; }
	public String getRemarks() { return remarks; }
	public void setRemarks(String remarks) { this.remarks = remarks; }
	public void setSurgeries(int count) { surgeries = count; }
	public int getSurgeries() { return surgeries; }
	public SurgeryStates getState() { return state; }
	public void setState(SurgeryStates state) { this.state = state; }
	public SurgeryStep getStep(SurgerySteps step) { return steps.get(step); }
	public int getSurgeryId() { return surgeryId; }
	public int getSurgeonId() { return surgeonId; }
	public void setSurgeryId(int surgeryId) { this.surgeryId = surgeryId; }
	public void setSurgeonId(int surgeonId) { this.surgeonId = surgeonId; }
	public void setReport(ModelData modelData) { this.report = modelData; }
	public ModelData getReport() { return report; }

	public DateInterval getScheduleInterval() { return scheduleInterval; }
	public void setScheduleInterval(DateInterval interval) { this.scheduleInterval = interval; }
	public DateInterval getCurrentInterval() { return currentInterval; }
	public void setCurrentInterval(DateInterval interval) { this.currentInterval = interval; }
	public DateInterval getSetupInterval() { return setupInterval; }
	public void setSetupInterval(DateInterval interval) { setupInterval = interval; }
	public DateInterval getCleaningInterval() { return cleaningInterval; }
	public void setCleaningInterval(DateInterval cleaningInterval) { this.cleaningInterval = cleaningInterval; }

	public int getStartDelay() { return startDelay; }
	public void setStartDelay(int startDelay) { this.startDelay = startDelay; }
	public int getDelay() { return delay; }
	public void setDelay(int delay) { this.delay = delay; }
	public int getFinalDelay() { return finalDelay; }
	public void setFinalDelay(int delay) { this.finalDelay = delay; }
	public SurgeryMilestoneStates getDelayState() { return delayState; }
	public void setDelayState(SurgeryMilestoneStates delayState) { this.delayState = delayState; }
	
	public Integer getTransportId() { return transportId; }
	public void setTransportId(Integer transportId) { this.transportId = transportId; }	
	
	public Integer getPatientDelayId() { return patientDelayId; }
	public void setPatientDelayId(Integer patientDelayId) { this.patientDelayId = patientDelayId; }
	
	public boolean isSurgeonPanelReady() { return surgeonPanelReady; }
	public void setSurgeonPanelReady(boolean surgeonPanelReady) { this.surgeonPanelReady = surgeonPanelReady; }

	public boolean isPriorityCleaning() { return priorityCleaning; }
	public void setPriorityCleaning(boolean priorityCleaning) { this.priorityCleaning = priorityCleaning; }

	public SurgeryStep getCurrentStep() {
		for (SurgerySteps s: SurgerySteps.values()) {
			SurgeryStep step = steps.get(s);
			if (!step.getFinish().isSet()) return step;
		}
		return null;
	}
	
	public SurgeryStep getLastFinishedStep() {
		for (int i = SurgerySteps.last().id; i >= SurgerySteps.first().id; i--) {
			SurgeryStep step = steps.get(SurgerySteps.fromId(i));
			if (step.getFinish().isSet()) return step;
		}
		return null;
	}
	
	public SurgeryStep getCurrentControlledStep() {
		for (SurgerySteps s: SurgerySteps.values()) {
			SurgeryStep step = steps.get(s);
			if (step.getMilestone().hasControl() && !step.getFinish().isSet()) return step;
		}
		return null;
	}

	public SurgeryStep getLastControlledFinishedStep() {
		for (int i = SurgerySteps.last().id ; i >= SurgerySteps.first().id; i--) {
			if ( i == SurgerySteps.SURGEON_ARRIVAL.id || i == SurgerySteps.ANESTHETIST_ARRIVAL.id) continue;
			SurgeryStep step = steps.get(SurgerySteps.fromId(i));
			if (step.getFinish().isSet() && step.getMilestone().hasControl()) return step;
		}
		return null;
	}

	public boolean isLocked() {
		boolean lock = false;
		if (state == SurgeryStates.EXECUTED) return false;
		if (state == SurgeryStates.CONFIGURED) {
//			SurgerySteps[] stage2 = { SurgerySteps.PATIENT_ARRIVAL, 
//					SurgerySteps.ANESTHETIST_ARRIVAL,
//					SurgerySteps.SURGEON_ARRIVAL };
			SurgerySteps[] stage2 = { SurgerySteps.PATIENT_ARRIVAL } ;
			for (SurgerySteps s : stage2) {
				if (getStep(s).getFinish().isSet()) {
					lock = true;
					break;
				}
			}
		}
		return lock;
	}
		
	public String getStart() {
		if (state == SurgeryStates.EXECUTED || isLocked()) {
			return currentInterval.getStartDate();
		} else {
			return setupInterval.getStartDate();			
		}
	}
	public String getEnd() {
		if (state == SurgeryStates.EXECUTED || isLocked()) {
			return currentInterval.getEndDate();
		} else {
			return setupInterval.getEndDate();			
		}
	}

	public int getTagId() { return tagId; }
	public void setTagId(int tagId) { this.tagId = tagId; }
	public int getTag() { return tag; }
	public void setTag(int tag) { this.tag = tag; }

	public int getRemoveCounter() { return removeCounter; }
	public void setRemoveCounter(int removeCounter) { this.removeCounter = removeCounter; }

	public String getTagCheckin() { return tagCheckin; }
	public void setTagCheckin(String tagCheckin) { 
		this.tagCheckin = "0".equals(tagCheckin) ? null : tagCheckin;
		if (this.tagCheckin != null) tagCheckout = null;
	}
	public String getTagRoom() { return tagRoom; }
	public void setTagRoom(String tagRoom) { this.tagRoom = "0".equals(tagRoom) ? null : tagRoom; }
	public String getTagAr() { return tagAr; }
	public void setTagAr(String tagAr) { this.tagAr = "0".equals(tagAr) ? null : tagAr; }
	public String getTagCheckout() { return tagCheckout; }
 	public void setTagCheckout(String tagCheckout) { this.tagCheckout = "0".equals(tagCheckout) ? null : tagCheckout; }
	
	@Override
	public String toString() {
		return mvId + ":" + currentInterval.getRange(); 
	}

}
