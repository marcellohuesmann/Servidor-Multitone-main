package com.sh.multitone.shared;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SurgeryMap implements Serializable {
	public enum SurgeryRoomStates {
		IDLE(1, "Livre"),
		SURGERY(2, "Cirurgia"),
		PREPARATION(3, "Giro"),
		BLOCKED(4, "Bloqueio");
		public final int id;
		public final String desc;
		SurgeryRoomStates(int id, String desc) { this.id = id; this.desc = desc; }
	}
	
	public enum SurgeryMapStates {
		EDITING(1, "Em alteração"),
		READY(2, "Pronto"),
		RUNNING(3, "Executando"),
		EXECUTED(4, "Executado");
		public final int id;
		public final String desc;
		SurgeryMapStates(int id, String desc) { this.id = id; this.desc = desc; }
		public static SurgeryMapStates fromId(int id) {
			for (SurgeryMapStates s : SurgeryMapStates.values()) {
				if (id == s.id) return s; 
			}
			return null;
		}
	}
	
	private static final long serialVersionUID = 1L;

	private int id;
	private SurgeryMapStates state = SurgeryMapStates.EDITING;
	private List<Surgery> surgeries = new ArrayList<Surgery>();
	private Map<Integer,SurgeryRoomInfo> roomInfo = new HashMap<Integer,SurgeryRoomInfo>();
	
	private long mapDate;
	private long mapUpdated;
	private long mapSynched;
	private int updateUserId;
	private int editUserId;
	private String coordinator;
	
	public int getId() { return id; }
	public void setId(int id) { this.id = id; }
	public SurgeryMapStates getState() { return state; }
	public void setState(SurgeryMapStates state) { this.state = state; }
	public List<Surgery> getSurgeries() { return surgeries; }
	public void setSurgeries(List<Surgery> surgeries) { this.surgeries = surgeries; }
	public long getMapDate() { return mapDate; }
	public void setMapDate(long mapDate) { this.mapDate = mapDate; }
	public long getMapUpdated() { return mapUpdated; }
	public void setMapUpdated(long mapUpdated) { this.mapUpdated = mapUpdated; }
	public long getMapSynched() { return mapSynched; }
	public void setMapSynched(long mapSynched) { this.mapSynched = mapSynched; }
	public int getUpdateUserId() { return updateUserId; }
	public void setUpdateUserId(int updateUserId) { this.updateUserId = updateUserId; }
	public int getEditUserId() { return editUserId;	}
	public void setEditUserId(int editUserId) { this.editUserId = editUserId; }
	public boolean isEditing() { return editUserId != 0; }
	public void setCoordinator(String coordinator) { this.coordinator = coordinator; }
	public String getCoordinator() { return coordinator; }
	public Map<Integer,SurgeryRoomInfo> getRoomInfo() { return roomInfo; }

	public Surgery getSurgeryFromId(int id) {		
		for (Surgery s : surgeries) {
			if (id == s.getId()) return s;
		}
		return null;
	}
	public Surgery getSurgeryFromMvId(int mvId) {		
		for (Surgery s : surgeries) {
			if (mvId == s.getMvId()) return s;
		}
		return null;
	}
	public List<Surgery> getSurgeriesFromBedId(int bedId) {
		List<Surgery> result = new ArrayList<Surgery>();
		for (Surgery s : surgeries) {
			if (bedId == s.getBedId()) result.add(s);
		}
		return result;
	}
	
	public Surgery getSurgeryFromTag(int tag) {
		for (Surgery s : surgeries) {
			if (tag == s.getTag()) return s;
		}
		return null;
	}	
	
}
