package com.sh.multitone.server.mobile.model;

@SuppressWarnings("unused")
public class Patient {
	private String name;
	private String birthDate;
	private String hisId;
	public Patient(String name, String birthDate, String hisId) {
		this.name = name;
		this.birthDate = birthDate;
		this.hisId = hisId;
	}
}
