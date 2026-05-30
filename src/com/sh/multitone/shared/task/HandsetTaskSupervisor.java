package com.sh.multitone.shared.task;

import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

public class HandsetTaskSupervisor implements Serializable {
	private static final long serialVersionUID = 1L;

	public enum Checks {
		TOTAL_REJECTION("Rejeição total"),
		ACCEPT_DELAY("Atraso para aceite"),
		START_DELAY("Atraso para início"),
		FINISH_DELAY("Atraso para finalização"),
		FINISH_TOO_EARLY("Finalização incorreta"),
		NO_AGENT("Nenhum agente logado"), 
		TRANSPORT_DELAY("Atraso no transporte");
		public final String desc;
		Checks(String desc) { this.desc = desc; }
	}
	
	private Map<Checks, SupervisorNotification> supervisorNotification  = new HashMap<Checks, SupervisorNotification>();
	private int supervisorGroupId;
	private int maxAccept;
	private int maxStart;
	private int maxFinish;
	private int minFinish;
	
	public HandsetTaskSupervisor() {
		for (Checks sp : Checks.values()) {
			supervisorNotification.put(sp, new SupervisorNotification(sp));
		}
	}
	
	public void setSupervisorGroupId(int id) { supervisorGroupId = id; }
	public int getSupervisorGroupId() { return supervisorGroupId; }
	public int getMaxAccept() { return maxAccept; }
	public void setMaxAccept(int secs) { this.maxAccept = secs; }
	public int getMaxStart() { return maxStart; }
	public void setMaxStart(int secs) { this.maxStart = secs; }
	public int getMaxFinish() { return maxFinish; }
	public void setMaxFinish(int secs) { this.maxFinish = secs; }
	public int getMinFinish() { return minFinish; }
	public void setMinFinish(int secs) { this.minFinish = secs; }
	public SupervisorNotification getNotification(Checks sp) { 
		SupervisorNotification sn = supervisorNotification.get(sp);
		return sn == null ? new SupervisorNotification(sp) : sn;
	}

}
