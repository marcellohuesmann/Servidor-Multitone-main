package com.sh.multitone.shared;

import java.io.Serializable;

public class SurgeryRoomInfo implements Serializable {
	private static final long serialVersionUID = 1L;
	private int id;
	private KeyValueModel room;
	private KeyValueModel nr;
	private KeyValueModel nt;
	private KeyValueModel nrAgent;
	private KeyValueModel ntAgent;
	
	public int getId() { return id; }
	public void setId(int id) { this.id = id; }
	public KeyValueModel getRoom() { return room; }
	public KeyValueModel getNr() { return nr; }
	public KeyValueModel getNt() { return nt; }
	public void setRoom(KeyValueModel room) { this.room = room; }
	public void setNr(KeyValueModel nr) { this.nr = nr; }
	public void setNt(KeyValueModel nt) { this.nt = nt; }
	public KeyValueModel getNrAgent() { return nrAgent; }
	public void setNrAgent(KeyValueModel nrAgent) { this.nrAgent = nrAgent; }
	public KeyValueModel getNtAgent() { return ntAgent; }
	public void setNtAgent(KeyValueModel ntAgent) { this.ntAgent = ntAgent; }
}
