package com.sh.multitone.server.mobile.model;

public class PauseUpdate {
	private Pause pauseUpdate = new Pause();
	public PauseUpdate() { }	
	public void addPause(int minute) { 
		pauseUpdate.getMinutes().add(minute); 
	}
}
