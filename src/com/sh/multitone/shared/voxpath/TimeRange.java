package com.sh.multitone.shared.voxpath;

import java.io.Serializable;
import java.util.Date;

import com.google.gwt.core.client.GWT;
import com.google.gwt.i18n.shared.DateTimeFormat;

public class TimeRange implements Serializable {
	private static final long serialVersionUID = 1L;

	public boolean enabled;
	public String start;
	public String end;

	public TimeRange() {
	}

	@Override
	public String toString() {
		if (enabled) {
			try {
				return getDesc(start) + "-" + getDesc(end);
			} catch (Exception e) {
			}
		}
		return null;
	}

	@SuppressWarnings("deprecation")
	private String getDesc(String t) {
		DateTimeFormat hms = DateTimeFormat.getFormat("HH:mm:ss");
		DateTimeFormat hm = DateTimeFormat.getFormat("HH:mm");
		DateTimeFormat h = DateTimeFormat.getFormat("HH");

		Date time = hms.parse(t);
		if (time.getSeconds() == 0 && time.getMinutes() == 0) {
			return h.format(time);
		} else if (time.getSeconds() == 0) {
			return hm.format(time);
		} else {
			return hms.format(time);
		}
	}

	public boolean parseTimeRange(String time) {
		if (time == null) {
			enabled = false;
			start = null;
			end = null;
			return true;
		}

		try {
			String[] args = time.split("-");
			String t0 = args[0].trim();
			String t1 = args[1].trim();

			Date time0 = getTime(t0);
			Date time1 = getTime(t1);
			if (time0 == null || time1 == null) {
				return false;
			} else if (time0.getTime() >= time1.getTime()) {
				return false;
			}

			DateTimeFormat hms = DateTimeFormat.getFormat("HH:mm:ss");

			start = hms.format(time0);
			end = hms.format(time1);
			enabled = true;
			return true;
		} catch (Exception e) {
			GWT.log(e.getMessage());
			enabled = false;
			start = null;
			end = null;
			return false;
		}
	}

	private Date getTime(String t) {
		DateTimeFormat hms = DateTimeFormat.getFormat("HH:mm:ss");
		DateTimeFormat hm = DateTimeFormat.getFormat("HH:mm");
		DateTimeFormat h = DateTimeFormat.getFormat("HH");

		DateTimeFormat[] dtfs = { hms, hm, h };
		Date time = null;
		for (DateTimeFormat dtf : dtfs) {
			time = getTime(t, dtf);
			if (time != null)
				break;
		}
		return time;
	}

	private Date getTime(String t, DateTimeFormat dtf) {
		try {
			return dtf.parse(t);
		} catch (Exception e) {
			return null;
		}
	}

}