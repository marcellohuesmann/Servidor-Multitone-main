package com.sh.multitone.server.mobile.model;

public class LoginRequest {
	static class Login {
		private String user;
		private String password;
	}

	private Login login = new Login();
	
	public String getUser() { return login.user; }
	public String getPassword() { return login.password; };
	
}
