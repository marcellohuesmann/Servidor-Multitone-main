package com.sh.multitone.server.mobile;

public class MobileRequest {
	public enum MobileRequestStates { PENDING, ACKNOWLEDGED, FAILED }

	private MobileRequestStates state;
	private long t0;
	private long t1;
	private String reason;
	
	public void setState(MobileRequestStates state ) { this.state = state; }
	public void setT0(long t0) { this.t0 = t0; }
	public void setT1(long t1) { this.t1 = t1; }
	public void setReason(String reason) { this.reason = reason; }
	public MobileRequestStates getState() { return state; }
	public long getT0() { return t0; }
	public long getT1() { return t1; }
	public String getReason() { return reason; }
	
}
