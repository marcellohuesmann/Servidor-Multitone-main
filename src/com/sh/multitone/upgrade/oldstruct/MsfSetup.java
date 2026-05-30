package com.sh.multitone.upgrade.oldstruct;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.extjs.gxt.ui.client.data.BaseModel;
import com.sh.multitone.upgrade.oldstruct.MsfStep.RrtStates;

public class MsfSetup extends BaseModel {
	private static final long serialVersionUID = 1L;	
	
	public enum ResponseModes {
		FULL("Aceite/Início/Término"),
		START("Aceite/Início"),
		FINISH("Aceite/Término");
		public final String desc;
		ResponseModes(String desc) { this.desc = desc; }
	}
	
	public enum MemberStatus {
		OFFLINE(-3, "Sem sinal"), DISCARDED(-2, "Mínimo atingido"), UNKNOWN(-1, "Aguardando resposta"), REJECTED(0, "Rejeitado"), CONFIRMED(1, "Confirmado"), STARTED(2, "Iniciado"), FINISHED(3, "Finalizado");
		private final int value;
		private final String desc;
		MemberStatus(int value, String desc) {this.value = value; this.desc = desc;}
		public int getValue() {return value;}
		public String getDesc() {return desc;}
	}; 		
		
	private Msf cancelMsf = new Msf();
	private Msf discardedMsf = new Msf();
	private Msf singleMsf = new Msf();
	private Msf singleMsfEnd = new Msf();
	
	private Msf supportTeamMsf = new Msf();
	
	private Msf acceptTimeoutMsf = new Msf();
	private Msf totalRejectionMsf = new Msf();
	private Msf startTimeoutMsf = new Msf();
	private Msf finishTimeoutMsf = new Msf();
	private Msf finishEarlyMsf = new Msf();

	private List<MsfStep> steps = new ArrayList<MsfStep>();

	private ResponseModes responseModes = ResponseModes.FULL;	
	public MemberStatus forceSerialization;
	
	public MsfSetup() {
		setMsfSetupId(0);
		setFormat("$e $w-$r:$b $t");
		setSingleMode(false);
		setTransportStartSecs(0);
		setTransportFinishSecs(0);
		
		for (RrtStates s : RrtStates.values())
			steps.add(new MsfStep(s));
		
		singleMsf.setText("Início");
		singleMsf.setIcon(0x0a); // msf_blue_general_alarm
		singleMsf.setAlertTone(0x1); 
		singleMsf.setAlertPattern(0x1); 
		singleMsf.setAlertVolume(0x1); 
		singleMsf.setResponses(0x80);
		singleMsf.setLeftButton("Apagar");
		singleMsf.setRightButton("-");
		
		singleMsfEnd = new Msf();
		singleMsfEnd.setText("Término");
		singleMsfEnd.setIcon(0x80);
		singleMsfEnd.setAlertTone(0x1); 
		singleMsfEnd.setAlertPattern(0x1); 
		singleMsfEnd.setAlertVolume(0x1); 
		singleMsfEnd.setResponses(0x80);
		singleMsfEnd.setLeftButton("Apagar");
		singleMsfEnd.setRightButton("-");

		cancelMsf.setAlertPattern(0x1);
		cancelMsf.setAlertTone(0x1);
		cancelMsf.setAlertVolume(0);
		cancelMsf.setIcon(0x80); // green
		cancelMsf.setResponses(0x80);
		cancelMsf.setText("ENCERRADO");
		cancelMsf.setLeftButton("Apagar");
		cancelMsf.setRightButton("-");

		discardedMsf.setAlertPattern(0x1);
		discardedMsf.setAlertTone(0x1);
		discardedMsf.setAlertVolume(0);
		discardedMsf.setIcon(0x80);
		discardedMsf.setResponses(0x80);
		discardedMsf.setText("MÍNIMO ATINGIDO");
		discardedMsf.setLeftButton("Apagar");
		discardedMsf.setRightButton("-");
				
		supportTeamMsf.setText("EQUIPE DE APOIO");
		supportTeamMsf.setIcon(0x0a); // msf_blue_general_alarm
		supportTeamMsf.setAlertTone(0x1); 
		supportTeamMsf.setAlertPattern(0x1); 
		supportTeamMsf.setAlertVolume(0x1); 
		supportTeamMsf.setResponses(0x80);
		supportTeamMsf.setLeftButton("Apagar");
		supportTeamMsf.setRightButton("-");

		acceptTimeoutMsf.setText("ATRASO PARA ACEITE");
		acceptTimeoutMsf.setIcon(0x0a); 
		acceptTimeoutMsf.setAlertTone(0x1); 
		acceptTimeoutMsf.setAlertPattern(0x1); 
		acceptTimeoutMsf.setAlertVolume(0x1); 
		acceptTimeoutMsf.setResponses(0x80);
		acceptTimeoutMsf.setLeftButton("Apagar");
		acceptTimeoutMsf.setRightButton("-");

		totalRejectionMsf.setText("REJEIÇÃO TOTAL");
		totalRejectionMsf.setIcon(0x0a);
		totalRejectionMsf.setAlertTone(0x1); 
		totalRejectionMsf.setAlertPattern(0x1); 
		totalRejectionMsf.setAlertVolume(0x1); 
		totalRejectionMsf.setResponses(0x80);
		totalRejectionMsf.setLeftButton("Apagar");
		totalRejectionMsf.setRightButton("-");

		startTimeoutMsf.setText("ATRASO PARA INÍCIO");
		startTimeoutMsf.setIcon(0x0a); 
		startTimeoutMsf.setAlertTone(0x1); 
		startTimeoutMsf.setAlertPattern(0x1); 
		startTimeoutMsf.setAlertVolume(0x1); 
		startTimeoutMsf.setResponses(0x80);
		startTimeoutMsf.setLeftButton("Apagar");
		startTimeoutMsf.setRightButton("-");

		finishTimeoutMsf.setText("ATRASO PARA TÉRMINO");
		finishTimeoutMsf.setIcon(0x0a); 
		finishTimeoutMsf.setAlertTone(0x1); 
		finishTimeoutMsf.setAlertPattern(0x1); 
		finishTimeoutMsf.setAlertVolume(0x1); 
		finishTimeoutMsf.setResponses(0x80);
		finishTimeoutMsf.setLeftButton("Apagar");
		finishTimeoutMsf.setRightButton("-");
		
		finishEarlyMsf.setText("FINALIZAÇÃO INCORRETA");
		finishEarlyMsf.setIcon(0x0a); 
		finishEarlyMsf.setAlertTone(0x1); 
		finishEarlyMsf.setAlertPattern(0x1); 
		finishEarlyMsf.setAlertVolume(0x1); 
		finishEarlyMsf.setResponses(0x80);
		finishEarlyMsf.setLeftButton("Apagar");
		finishEarlyMsf.setRightButton("-");

		setEmailAcceptTimeout(new BaseModel());
		setEmailStartTimeout(new BaseModel());
		setEmailFinishTimeout(new BaseModel());
		setEmailFinishEarly(new BaseModel());
		setEmailTotalRejection(new BaseModel());
		initModel(getEmailAcceptTimeout());
		initModel(getEmailStartTimeout());
		initModel(getEmailFinishTimeout());
		initModel(getEmailFinishEarly());
		initModel(getEmailTotalRejection());
	}	
	
	public ResponseModes getResponseModes() { return responseModes; }
	public void setResponseModes(ResponseModes responseModes) { this.responseModes = responseModes; }
	public void setMsfSetupId(Integer i) { set("id_msf_rrt_setup", i); }
	public Boolean isSingleMode() { return get("single_mode"); }
	public void setSingleMode(Boolean b) { set("single_mode", b); }
	public Integer getMsfSetupId() {return get("id_msf_rrt_setup");}
	public void setName(String s) { set("msf_rrt_setup", s);}
	public String getName() {return get("msf_rrt_setup");}
	public void setFormat(String s) {set("format",s);}
	public String getFormat() {return get("format");}
	public void setFormat2(String s) { set("format2", s); } 
	public String getFormat2() { return get("format2"); }
	public void setPriority(int i) { set("priority", i); }
	public Integer getPriority() { return get("priority"); }
	public void setRrtCancel(Boolean b) {set("rrt_cancel", b);}
	public Boolean isRrtCancel() {return get("rrt_cancel");}
	public void setIdBroadcastGroup(Integer i) {set("id_broadcast_group", i);}
	public Integer getIdBroadcastGroup() {return get("id_broadcast_group");}
	public void setMinMembers(Integer i) {set("min_members", i);}
	public Integer getMinMembers() {return get("min_members");}	
	public void setMinFinish(Integer i) {set("min_finish", i);}
	public Integer getMinFinish() {return get("min_finish");}
	public void setIdSupervisorGroup(Integer i) {set("id_supervisor_group",i);}
	public Integer getIdSupervisorGroup() {return get("id_supervisor_group");}
	public void setIdSupportGroup(Integer i) {set("id_support_group", i);}
	public Integer getIdSupportGroup() {return get("id_support_group");}
	public void setRejectResendSecs(Integer i) {set("reject_resend_secs", i);}
	public Integer getRejectResendSecs() {return get("reject_resend_secs");}
	public void setMaxAcceptSecs(Integer i) {set("max_accept_secs",i);}
	public Integer getMaxAcceptSecs() {return get("max_accept_secs");}
	public void setMaxStartSecs(Integer i) {set("max_start_secs",i);}
	public Integer getMaxStartSecs() {return get("max_start_secs");}
	public void setMaxFinishSecs(Integer i) {set("max_finish_secs",i);}
	public Integer getMaxFinishSecs() {return get("max_finish_secs");}
	public void setMinFinishSecs(Integer i) {set("min_finish_secs",i);}
	public Integer getMinFinishSecs() {return get("min_finish_secs");}
	public void setEmailAcceptTimeout(BaseModel m) {set("email_accept_timeout", m);}
	public BaseModel getEmailAcceptTimeout() {return get("email_accept_timeout");}
	public void setEmailStartTimeout(BaseModel m) {set("email_start_timeout", m);}
	public BaseModel getEmailStartTimeout() {return get("email_start_timeout");}
	public void setEmailFinishTimeout(BaseModel m) {set("email_finish_timeout", m);}
	public BaseModel getEmailFinishTimeout() {return get("email_finish_timeout");}
	public void setEmailFinishEarly(BaseModel m) {set("email_finish_early",  m);}
	public BaseModel getEmailFinishEarly() {return get("email_finish_early");}	
	public void setEmailTotalRejection(BaseModel m) {set("email_total_rejection",  m);}
	public BaseModel getEmailTotalRejection() {return get("email_total_rejection");}	
	
	public void setSteps(List<MsfStep> steps) {
		this.steps.clear();
		this.steps.addAll(steps);
	}
	public List<MsfStep> getSteps() {return steps;}
	public Msf getSingleMsf() {return singleMsf;}
	public Msf getSingleMsfEnd() {return singleMsfEnd;}
	public Msf getCancelMsf() {return cancelMsf;}
	public Msf getDiscardedMsf() {return discardedMsf;}	
	public Msf getSupportTeamMsf() {return supportTeamMsf;}
	public Msf getAcceptTimeoutMsf() {return acceptTimeoutMsf;}
	public Msf getTotalRejectionMsf() {return totalRejectionMsf;}
	public Msf getStartTimeoutMsf() {return startTimeoutMsf;}
	public Msf getFinishTimeoutMsf() {return finishTimeoutMsf;}
	public Msf getFinishEarlyMsf() {return finishEarlyMsf;}


	public Integer getTransportStartSecs() { return get("transport_start_secs"); };
	public void setTransportStartSecs(Integer i) { set("transport_start_secs", i); }
	public Integer getTransportFinishSecs() { return get("transport_finish_secs"); }
	public void setTransportFinishSecs(Integer i) { set("transport_finish_secs", i); }

	public Map<String, Msf> getScreenMap() {
		Map<String, Msf> map = new LinkedHashMap<String, Msf>();
		map.put("cancelMsf", cancelMsf);
		map.put("discardedMsf", discardedMsf);		
		map.put("supportTeamMsf", supportTeamMsf);		
		map.put("acceptTimeoutMsf", acceptTimeoutMsf);
		map.put("totalRejectionMsf", totalRejectionMsf);
		map.put("startTimeoutMsf", startTimeoutMsf);
		map.put("finishTimeoutMsf", finishTimeoutMsf);
		map.put("finishEarlyMsf", finishEarlyMsf);
		map.put("singleMsf", singleMsf);
		map.put("singleMsfEnd", singleMsfEnd);
		return map;
	}
	
	public void setScreenMap(Map<String, Msf> map) {
		cancelMsf = map.get("cancelMsf");
		discardedMsf = map.get("discardedMsf");		
		supportTeamMsf = map.get("supportTeamMsf");		
		acceptTimeoutMsf = map.get("acceptTimeoutMsf");
		totalRejectionMsf = map.get("totalRejectionMsf");
		startTimeoutMsf = map.get("startTimeoutMsf");
		finishTimeoutMsf = map.get("finishTimeoutMsf");
		finishEarlyMsf = map.get("finishEarlyMsf");
		singleMsf = map.get("singleMsf");
		singleMsfEnd = map.get("singleMsfEnd");
		
		// backward compatibility
		if (singleMsf == null) {
			singleMsf = new Msf();
			singleMsf.setText("Início");
			singleMsf.setIcon(0x0a); // msf_blue_general_alarm
			singleMsf.setAlertTone(0x1); 
			singleMsf.setAlertPattern(0x1); 
			singleMsf.setAlertVolume(0x1); 
			singleMsf.setResponses(0x80);
			singleMsf.setLeftButton("Apagar");
			singleMsf.setRightButton("-");
		}
		// backward compatibility
		if (singleMsfEnd == null) {
			singleMsfEnd = new Msf();
			singleMsfEnd.setText("Término");
			singleMsfEnd.setIcon(0x80);
			singleMsfEnd.setAlertTone(0x1); 
			singleMsfEnd.setAlertPattern(0x1); 
			singleMsfEnd.setAlertVolume(0x1); 
			singleMsfEnd.setResponses(0x80);
			singleMsfEnd.setLeftButton("Apagar");
			singleMsfEnd.setRightButton("-");
		}
	}

	
	private void initModel(BaseModel model) {
		model.set("enabled", false);
		model.set("to", null);
		model.set("cc", null);
		model.set("bcc", null);
		model.set("subject", null);
		model.set("subject_restore", null);
		model.set("text", null);
		model.set("text_restore", null);
	}

}