package com.sh.multitone.server.mobile.model;

import com.sh.multitone.shared.TransportRequest;

@SuppressWarnings("unused")
public class Transport {
	private Location srcLocation;
	private Location dstLocation;
	private String type;
	private String reason;
	private String remarks;
	private String precaution;
	private Patient patient;
	public Transport(com.sh.multitone.server.daemons.TransportsDaemon.Transport transport) {
		srcLocation = new Location(transport.getBed0());
		dstLocation = new Location(transport.getBed1());
		type = transport.getTransportType();
		reason = transport.getTransportReason();
		TransportRequest tr = transport.getTransportRequest();
		precaution = tr.getPrecaution();
		remarks = tr.getRemark();
		patient = new Patient(tr.getPatientName(), tr.getPatientBirthDate(), tr.getPatientId());
	}
}
