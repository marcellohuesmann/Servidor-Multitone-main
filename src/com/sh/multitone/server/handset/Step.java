package com.sh.multitone.server.handset;

import java.util.Arrays;

import com.extjs.gxt.ui.client.data.BaseModel;
import com.sh.multitone.server.mobile.MobileRequest;
import com.sh.multitone.server.spectralink.Spectralink;
import com.sh.multitone.server.spectralink.SpectralinkRequest;
import com.sh.multitone.shared.task.HandsetScreen;

public class Step {
	private Member parent;
	private int response;
	private Integer reason;
	private long start;
	private long t0;
	private long t1;
	private final HandsetScreen screen;
	private SpectralinkRequest request;
	private MobileRequest mobileRequest;

	public Step(Member parent, HandsetScreen screen) {
		this.parent = parent;
		this.screen = screen;
		this.response = Spectralink.R_NONE;
	}

	public void setT0(long l) {
		t0 = l;
		parent.updateDb(this);
	}

	public void setT1(long l) {
		t1 = l;
		parent.updateDb(this);
	}

	BaseModel toModel() {
		BaseModel m = new BaseModel();
		if (response == Spectralink.R_DELETE) {
			m.set("elapsed", "---");
		} else if (t0 != 0) {
			if (t1 != 0)  {
				m.set("elapsed", (t1 - t0) / 1000);
			} else {
				m.set("elapsed", (System.currentTimeMillis() - t0) / 1000);
			}
		} else {
			m.set("elapsed", "---");
		}
		return m;
	}

	public boolean hasElapsed(int seconds) {
		if (start == 0) return true;
		if (seconds == 0) return false;
		return (System.currentTimeMillis() - start) > seconds * 1000;
	}
	
	void reset(int r, long time) {
		response = r;
		t0 = t1 = time;
		request = null;
		mobileRequest = null;
		start = 0;
		parent.updateDb(this);
	}

	public void reset(int r) { reset(r, 0); }
	
	public int getResponse() { return response; }
	
	public void setReason(Integer reason) { this.reason = reason; }
	
	public Integer getReason() { return reason; }
	
	public boolean hasResponse(int response) { return screen.hasResponse(response); }

	public boolean hasInteraction() {
		for (int response : Arrays.asList(Spectralink.SL_ACCEPT, Spectralink.SL_START, Spectralink.SL_FINISH)) {
			if (screen.hasResponse(response)) return true;
		}
		return false;
	}

	public void setResponse(int response) { this.response = response; }
	
	public void setResponse(int response, Integer reason) { this.response = response; this.reason = reason; }

	public long getT1() { return t1; }

	public HandsetScreen getScreen() { return screen; }

	public long getStart() { return start; }

	public void setStart(long start) { this.start = start; }

	public long getT0() { return t0; }

	public SpectralinkRequest getRequest() { return request; }

	public void setRequest(SpectralinkRequest request) { this.request = request; }
	
	public MobileRequest getMobileRequest() { return mobileRequest; }
	
	public void setMobileRequest(MobileRequest request) { this.mobileRequest = request; }
	
}