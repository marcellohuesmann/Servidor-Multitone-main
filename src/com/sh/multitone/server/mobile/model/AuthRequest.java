package com.sh.multitone.server.mobile.model;

@SuppressWarnings("unused")
public class AuthRequest {
	public static class Stats {
		private boolean charging;
		private int signal;
		private int battery;
		
		public boolean isCharging() { return charging; }
		public int getSignal() { return signal; }
		public int getBattery() { return battery; }
	}

	static class Login {
		private String extension;
		private String password;
		private Stats stats;
	}

	private Login authenticate = new Login();
	
	public String getExtension() { return authenticate.extension; };
	public String getPassword() { return authenticate.password; };
	public Stats getStats() { return authenticate.stats; }	
}
