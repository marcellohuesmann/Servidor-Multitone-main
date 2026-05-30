package com.sh.multitone.shared;

import java.io.Serializable;

public class SurgeryDetail implements Serializable {	
	private static final long serialVersionUID = 1;
	

	private int id;
	private int surgeonId;
	private String surgery;
	private String surgeon;
	private String anesthetist;
	private boolean main;
	
	public SurgeryDetail() {}

	public int getId() { return id; }
	public void setId(int id) { this.id = id; }

	public String getSurgery() { return surgery; }
	public String getSurgeon() { return surgeon; }
	public String getAnesthetist() { return anesthetist; }
	public boolean isMain() { return main; }
	public void setSurgery(String surgery) { this.surgery = surgery; }
	public void setSurgeon(String surgeon) { this.surgeon = surgeon; }
	public void setAnesthetist(String anesthetist) { this.anesthetist = anesthetist; }
	public void setMain(boolean main) { this.main = main; }
	public int getSurgeonId() { return surgeonId; }
	public void setSurgeonId(int surgeonId) { this.surgeonId = surgeonId; }

}
