package com.sh.multitone.server.spectralink.manager;

class AlarmInfo {
	boolean alarm;
	long nextSend;
	boolean resend() {
		return (alarm && nextSend != 0 && System.currentTimeMillis() >= nextSend);								
	}
}