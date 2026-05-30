package com.sh.multitone.shared;

import java.io.Serializable;

import com.sh.multitone.shared.SurgeryStep.SurgerySteps;

public class SurgeryNotification implements Serializable {

	private static final long serialVersionUID = 1L;
	
	public enum NotificationCategories {
		TASK(1, "Tarefa"),
		NOTIFICATION(2, "Aviso"),
		ALARM(3, "Alarme");
		public final int id;
		public final String desc;
		NotificationCategories(int id, String desc) { this.id = id; this.desc = desc; }
		public static NotificationCategories fromId(int id) {
			for (NotificationCategories snt : NotificationCategories.values()) {
				if (snt.id == id) return snt;
			}
			return null;
		}		
	}
	public enum NotificationTypes {
		PATIENT_CHECK(1, "Verificação de paciente", NotificationCategories.TASK, false),
		TRANSPORT_REQUEST(2, "Solicitação de transporte", NotificationCategories.TASK, false),
		NEW_SURGERY(3, "Nova cirurgia encontrada", NotificationCategories.TASK, true),
		DELAY_LOW(4, "Cirurgia fora do prazo", NotificationCategories.ALARM, false),
		DELAY_HIGH(5, "Cirurgia fora do prazo (crítico)", NotificationCategories.ALARM, false),
		COMPROMISED(6, "Cirurgia comprometida", NotificationCategories.ALARM, false),
		INVALID_WORKFLOW_ACTION(7, "Ação do fluxo de trabalho inválida", NotificationCategories.ALARM, true),
		BACKWARD_WORKFLOW_ACTION(8, "Retrocesso no fluxo de trabalho", NotificationCategories.NOTIFICATION, true),
		SURGERY_CHANGED(9, "Cirurgia alterada", NotificationCategories.NOTIFICATION, true),
		MAP_MAINTENANCE_ENTER(10, "Mapa de cirurgias em manutenção", NotificationCategories.NOTIFICATION, false),
		MAP_MAINTENANCE_EXIT(11, "Mapa de cirurgias reconfigurado", NotificationCategories.NOTIFICATION, true),
		SURGERY_REMOVED(12, "Cirurgia removida", NotificationCategories.NOTIFICATION, true);		
		
		public final int id;
		public final String desc;
		public final NotificationCategories category;
		public final boolean closable;
		NotificationTypes(int id, String desc, NotificationCategories type, boolean closable) {
			this.id = id; this.desc = desc; this.category = type; this.closable = closable;
		}
		public static NotificationTypes fromId(int id) {
			for (NotificationTypes sat : NotificationTypes.values()) {
				if (sat.id == id) return sat;
			}
			return null;
		}
	}	
	private int id;
	private NotificationTypes type;
	private Surgery surgery;
	private SurgerySteps step;
	private String dateCreated;
	private String createReason;
	public SurgeryNotification() { }
	public int getId() { return id; }
	public NotificationTypes getType() { return type; }
	public String getDateCreated() { return dateCreated; }
	public void setId(int id) { this.id = id; }
	public void setType(NotificationTypes type) { this.type = type; }
	public void setDateCreated(String dateCreated) { this.dateCreated = dateCreated; }
	public Surgery getSurgery() { return surgery; }
	public void setSurgery(Surgery surgery) { this.surgery = surgery; }
	public String getCreateReason() { return createReason; }
	public void setCreateReason(String createReason) { this.createReason = createReason; }
	public SurgerySteps getStep() { return step; }
	public void setStep(SurgerySteps step) { this.step = step; }
}
