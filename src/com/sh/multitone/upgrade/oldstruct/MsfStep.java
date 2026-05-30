package com.sh.multitone.upgrade.oldstruct;

import java.io.Serializable;

public class MsfStep implements Serializable {
	private static final long serialVersionUID = 1L;

	public enum RrtStates { 
		INVITE("Passo 1", 0x2 + 0x8, "Aceito", "Rejeitado", true),
		STARTED("Passo 2", 0x10, "Iniciado", "-", false),
		FINISHED("Passo 3", 0x40, "Feito", "-", true);
		private String text;
		private int responses;
		private String leftButton;
		private String rightButton;
		private boolean endMsf;
		RrtStates(String text, int responses, String leftButton, String rightButtom, boolean endMsf) {
			this.text = text;
			this.responses = responses;
			this.leftButton = leftButton;
			this.rightButton = rightButtom;
			this.endMsf = endMsf;
		}
		public String getText() {return text;}
		public int getResponses() {return responses;}
		public String getLeftButton() {return leftButton;}
		public String getRightButton() {return rightButton;}
		public boolean hasEndMsf() {return endMsf;}
	} 
	
	private RrtStates type;
	private Msf msf;
	private Msf endMsf;
	
	public MsfStep() {}
	
	public MsfStep(RrtStates type) {
		this.type = type;

		msf = new Msf();
		msf.setText(type.getLeftButton().toUpperCase() + "?");
		msf.setIcon(0x0a); // msf_blue_general_alarm
		msf.setAlertTone(0x1); // tone 1
		msf.setAlertPattern(0x1); // continuous
		msf.setAlertVolume(0x1); // lowest
		msf.setResponses(type.responses);
		msf.setLeftButton(type.leftButton);
		msf.setRightButton(type.rightButton);
		if (!type.hasEndMsf())
			return;
		endMsf = new Msf();
		endMsf.setText(type == RrtStates.INVITE ? "REJEITADO" : "CONCLUÍDO");
		endMsf.setIcon(type == RrtStates.INVITE ? 0x0a : 0X80); // msf_green_inactive_alarm
		endMsf.setAlertTone(0x1); // tone 1
		endMsf.setAlertPattern(0x1); // continuous
		endMsf.setAlertVolume(0x0); // silent
		endMsf.setResponses(0x80); // delete
		endMsf.setLeftButton("Apagar");
		endMsf.setRightButton("-");
	}
	public RrtStates getStepType() {return type;}
	public void setMsf(Msf msf) {this.msf = msf;}
	public Msf getMsf() {return msf;}
	public void setEndMsf(Msf msf) {endMsf = msf;}
	public Msf getEndMsf() {return endMsf;}
	
}
