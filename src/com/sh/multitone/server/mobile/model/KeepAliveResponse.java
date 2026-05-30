package com.sh.multitone.server.mobile.model;

public class KeepAliveResponse {
	static class Response {
		private boolean charging;
		private int signal;
		private int battery;
	}
	private Response keepAlive;
	public boolean isCharging() { return keepAlive.charging; }
	public int getSignal() { return keepAlive.signal; }
	public int getBattery() { return keepAlive.battery; }
}
