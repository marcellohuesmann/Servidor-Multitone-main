package com.sh.multitone.server.mobile.model;

public class PauseRequest {
	static class Request {
		private int minutes;
	}
	private Request pause;
	public int getMinutes() { return pause.minutes; }
}
