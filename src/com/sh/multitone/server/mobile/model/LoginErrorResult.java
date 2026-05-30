package com.sh.multitone.server.mobile.model;

public class LoginErrorResult {
	static class Result {
		@SuppressWarnings("unused")
		private String result = "ERROR";
		@SuppressWarnings("unused")
		private String message;
		
		Result(String message) { this.message = message; }
	}

	@SuppressWarnings("unused")
	private Result login;

	public LoginErrorResult(String message) {
		login = new Result(message);
	}
	
}
