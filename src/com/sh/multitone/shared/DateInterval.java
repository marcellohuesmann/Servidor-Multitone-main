package com.sh.multitone.shared;

import java.io.Serializable;

public class DateInterval implements Serializable {
	private static final long serialVersionUID = 1L;
	private String startDate;
	private String endDate;
	
	public DateInterval() {}
	
	public DateInterval(String d0, String d1) { startDate = d0; endDate = d1; }
	public String getStartDate() { return startDate; }
	public void setStartDate(String startDate) { this.startDate = startDate; }
	public String getEndDate() { return endDate; }
	public void setEndDate(String endDate) { this.endDate = endDate; }
	public String getRange() {
		String range = startDate;
		if (startDate == null && endDate == null) return "";
		if (startDate == null) return "/" + endDate;
		if (endDate != null) range += "/" + endDate;
		return range;
	}
	public boolean isValid() {
		return (startDate != null && endDate != null && startDate.compareTo(endDate) <= 0);
	}
	public boolean isFinish() { return endDate != null; }
	
	public static DateInterval fromProp(String range) {
		try {
			String[] args = range.split("/");
			return new DateInterval(args[0], args[1]);
		} catch (Exception e) {
			return null;
		}
	}
	
	@Override
	public String toString() { return getRange(); }
}
