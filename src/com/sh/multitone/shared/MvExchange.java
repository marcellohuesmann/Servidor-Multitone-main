package com.sh.multitone.shared;

import java.io.Serializable;

public class MvExchange implements Serializable {
	private static final long serialVersionUID = 1L;
	public String sent;
	public String received;
	public MvExchange() {}
	public MvExchange(String sent, String received) {
		this.sent = sent;
		this.received = received;
	}
}
