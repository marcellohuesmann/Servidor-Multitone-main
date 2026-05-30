package com.sh.multitone.server.mobile.model;

public class AuthErrorResult {
	static class Result {
		@SuppressWarnings("unused")
		private String result = "ERROR";
		@SuppressWarnings("unused")
		private String message;
		
		Result(String message) { this.message = message; }
	}

	@SuppressWarnings("unused")
	private Result authenticate;

	public AuthErrorResult(String message) {
		authenticate = new Result(message);
	}
	
}
