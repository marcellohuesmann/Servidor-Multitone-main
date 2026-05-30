package com.sh.multitone.server.mobile.model;

@SuppressWarnings("unused")
public class LogoutRequestResult {
	static class Result {
		private String result;
		private String message;
	}
	private Result logout;
	private Result serverLogout;
	private transient boolean server; 
	public LogoutRequestResult(String message, boolean server) {
		this.server = server;
		if (server) {
			serverLogout = new Result();
			serverLogout.message = message;
		} else {
			logout = new Result();
			logout.result = message == null ? "SUCCESS" : "ERROR";
			logout.message = message;
		}
	}
}
