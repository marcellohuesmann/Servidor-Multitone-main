package com.sh.multitone.shared;

import java.io.Serializable;

public class SurgeryStep implements Serializable {
	public enum SurgerySteps {		
		PATIENT_CHECK(1, 0, "Verificação de paciente", "I-60,I-45,I-30,I-30"),
		TRANSPORT_REQ(2, 1, "Solicitação de transporte", "I-30,I-15,,I"), 
		PATIENT_ARRIVAL(3, 2, "Paciente", "I,I,,I"), 
		ANESTHETIST_ARRIVAL(4, 2, "Anestesista", "I,I,,I"), 
		SURGEON_ARRIVAL(5, 2, "Médico", "I,I,,I"),
		ANESTHESIA_START(6, 3, "Início de anestesia", "I+15,I+15,I+30,I+15"),
		TIMEOUT(7, 3, "Timeout","I+15,,,F-15"),
		SURGERY_START(8, 3, "Início de cirurgia","I+15,,,F-15"),
		SURGERY_END(9, 3, "Fim de cirurgia","I+15,,,F-15"),
		ANESTHESIA_END(10, 3,"Fim de anestesia","F-15,F-30,F-15,F-15"),
		PATIENT_EXIT(11, 3, "Saída paciente","F,F,,F"),
		ROOM_PREPARE(12, 4, "Em preparo","F,F,,F+5"),
		CLEANING(13, 4, "Limpeza","F+5,F+5,,F+10"),
		PHARMACY(14, 4, "Farmácia","F+10,F+10,,F+15"),
		READY(15, 4, "Pronta Livre","F+15,,,F+15");
		public final String desc;
		public final int id;
		public final int stage;
		public final String defConfig;
		public final String initials;
		SurgerySteps(int id, int stage, String desc, String defConfig) { 
			this.id = id; 
			this.stage = stage; 
			this.desc = desc;
			this.defConfig = defConfig;
			initials = getInitials(desc);
		}
		public static SurgerySteps fromId(int id) {
			for (SurgerySteps step : SurgerySteps.values()) {
				if (step.id == id) return step;
			}
			return null;
		}
		public static SurgerySteps first() { return PATIENT_CHECK; }
		public static SurgerySteps last() { return PHARMACY; }
	}

	private static final long serialVersionUID = 1L;
	private SurgerySteps step;
//	private EventData start = new EventData();
	private EventData finish = new EventData();
	private SurgeryMilestone milestone = new SurgeryMilestone();
	
	public SurgeryStep() { }
	public SurgeryStep(SurgerySteps step) { this.step = step; }
//	public SurgeryStep(SurgerySteps step, EventData start) { this.step = step; this.start = start; }
	
	public SurgerySteps getStep() { return step; }
//	public EventData getStart() { return start; }
	public EventData getFinish() { return finish; }

	public void setStep(SurgerySteps step) { this.step = step; }
//	public void setStart(EventData start) { this.start = start; }
	public void setFinish(EventData finish) { this.finish = finish; }
	public SurgeryMilestone getMilestone() { return milestone; }
	public void setMilestone(SurgeryMilestone milestone) {  this.milestone = milestone; }	
	

	private static String getInitials(String value) {
		String firstInitial = value.substring(0,1);
		int lastPos = value.lastIndexOf(' ');
		if (lastPos == -1) return firstInitial;
		String lastInitial = value.substring(lastPos+1, lastPos+2);
		return firstInitial + lastInitial.toUpperCase();
	}
//	
//	public static void main(String args[]) {
//		int stage = -1;
//		for (SurgerySteps s : SurgerySteps.values()) {
//			if (stage != s.stage) {
//				stage = s.stage;
//				System.out.println("* Estágio " + (stage + 1) + " *");
//			}
//			System.out.println(getInitials(s.desc));
//		}
//	}

}
