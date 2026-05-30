package com.sh.multitone.shared;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class TransportRequest implements Serializable {
	private static final long serialVersionUID = 1L;

	private Integer surgeryId;
	private String patientId;
	private String patientName;
	private String patientSocialName;
	private String patientBirthDate;
	private String requesterName;
	private int transportTypeId;
	private int transportReasonId;
	private int bedId0;
	private int bedId1;
	private String remark;
	private Integer numTransporters;
	private Integer staffGroupId;
	private List<Integer> agentList = new ArrayList<Integer>();
	private int priority = 1;
	private String precaution;
	private String t0IsoDate;
	public TransportRequest() {}
	
	public String getPatientId() { return patientId; }
	public void setPatientId(String patientId) { this.patientId = patientId; }
	public String getPatientName() { return patientName; }
	public void setPatientName(String patientName) { this.patientName = patientName; }
	public String getPatientSocialName() { return patientSocialName; }
	public void setPatientSocialName(String patientSocialName) { this.patientSocialName = patientSocialName; }
	public String getPatientBirthDate() { return patientBirthDate; }
	public void setPatientBirthDate(String patientBirthDate) { this.patientBirthDate = patientBirthDate; }
	public String getRequesterName() { return requesterName; }
	public void setRequesterName(String requesterName) { this.requesterName = requesterName; }
	public int getTransportTypeId() { return transportTypeId; }
	public void setTransportTypeId(int transportTypeId) { this.transportTypeId = transportTypeId; }
	public int getTransportReasonId() { return transportReasonId; }
	public void setTransportReasonId(int transportReasonId) { this.transportReasonId = transportReasonId; }
	public int getBedId0() { return bedId0; }
	public void setBedId0(int bedId0) { this.bedId0 = bedId0; }
	public int getBedId1() { return bedId1; }
	public void setBedId1(int bedId1) { this.bedId1 = bedId1; }
	public String getRemark() { return remark; }
	public void setRemark(String remark1) { this.remark = remark1; }
	public Integer getNumTransporters() { return numTransporters; }
	public void setNumTransporters(Integer numTransporters) { this.numTransporters = numTransporters; }
	public void setStaffGroupId(Integer staffGroupId) { this.staffGroupId = staffGroupId; } 
	public Integer getStaffGroupId() { return staffGroupId; }
	public int getPriority() { return priority; }
	public void setPriority(int priority) { this.priority = priority; }
	public String getPrecaution() { return precaution; }
	public void setPrecaution(String precaution) { this.precaution = precaution; }
	public List<Integer> getAgentList() { return agentList; }	
	public boolean isPending() { return agentList.isEmpty() && staffGroupId == null; }
	public Integer getSurgeryId() { return surgeryId; }
	public void setSurgeryId(Integer surgeryId) { this.surgeryId = surgeryId; }
	public String getT0IsoDate() { return t0IsoDate; }
	public void setT0IsoDate(String t0IsoDate) { this.t0IsoDate = t0IsoDate; }
	
	@Override
	public String toString() {return patientId + ":" + bedId0 + ":" + bedId1;}


}
