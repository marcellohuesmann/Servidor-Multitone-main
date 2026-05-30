package com.sh.multitone.server.freeswitch;

import com.sh.multitone.server.freeswitch.BroadcastRequest.BroadcastStatus;
import com.sh.multitone.server.spectralink.SpectralinkRequest;

public class BroadcastMember {		
	private String destination;
	private BroadcastStatus state;
	private String uuid;
	private int retries;
	private long stateTime;
	private long startTime = System.currentTimeMillis();
	private SpectralinkRequest msfRequest;
	public BroadcastMember(String destination) { 
		this.destination = destination;
		setStatus(BroadcastStatus.MSF_PENDING);
	}
	public String getDestination() { return destination; }
	public void setStatus(BroadcastStatus newStatus) {
		stateTime = System.currentTimeMillis();
		state = newStatus; 
		if (state == BroadcastStatus.JOB_PENDING) retries++;
	}
	public int getRetries() { return retries; }
	public BroadcastStatus getStatus() { return state; }
	public long getElapsedStart() { return System.currentTimeMillis() - startTime; }
	public long getElapsedState() { return System.currentTimeMillis() - stateTime; }
	public void setUuid(String uuid) { this.uuid = uuid; }
	public String getUuid() {return uuid; }
	public SpectralinkRequest getMsfRequest() { return msfRequest; }
	public void setMsfRequest(SpectralinkRequest msfRequest) { this.msfRequest = msfRequest; }

	@Override
	public String toString() { return destination + ":" + state.name(); }
}