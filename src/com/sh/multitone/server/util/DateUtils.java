package com.sh.multitone.server.util;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.sh.multitone.shared.DateInterval;

public class DateUtils {
	private static final Logger LOG = LoggerFactory.getLogger(DateUtils.class.getName());

	private static SimpleDateFormat ISO_FORMAT = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss");
	private static SimpleDateFormat DATE_FORMAT = new SimpleDateFormat("yyyy-MM-dd");
	private static SimpleDateFormat TIME_FORMAT_SHORT = new SimpleDateFormat("HH:mm");

	public static Long getEpochFromIsoString(String date) {
		if (date == null) return null;
		Calendar cal = getFromIsoString(date);
		if (cal == null) return null;
		return cal.getTimeInMillis();
	}
	
	public static Calendar getFromIsoString(String date) {
		return getFromIsoString(date, false);
	}
	
	public synchronized static Calendar getFromIsoString(String date, boolean stripTime) {
		try {
			Calendar cal = Calendar.getInstance();
			cal.setTime(ISO_FORMAT.parse(date));
			cal.set(Calendar.MILLISECOND, 0);
			if (stripTime) {
				removeTime(cal);
			}
			return cal;
		} catch (Exception e) {
			LOG.error("getFromIsoString", e);
			return null;
		}
	}
	
	public static void removeTime(Calendar cal) {
		cal.set(Calendar.HOUR_OF_DAY, 0);
		cal.set(Calendar.MINUTE, 0);
		cal.set(Calendar.SECOND, 0);
		cal.set(Calendar.MILLISECOND, 0);
	}
	
	public static long getMidnightEpoch(Date d) {
		Calendar cal = Calendar.getInstance();
		cal.setTime(d);
		removeTime(cal);
		return cal.getTimeInMillis();
	}

	public static long getNextMidnightEpoch() {
		 Calendar cal = Calendar.getInstance();
		 cal.set(Calendar.HOUR_OF_DAY, 0);
		 cal.set(Calendar.MINUTE, 0);
		 cal.set(Calendar.SECOND, 0);
		 cal.set(Calendar.MILLISECOND, 0);
		 cal.add(Calendar.DAY_OF_MONTH, 1);
		 return cal.getTimeInMillis();
	}
	
	public static long getLastSecondEpoch(Date d) {
		return getMidnightEpoch(d) + 86399999;
	}
	
	public synchronized static String getDate(long timeInMilliseconds) {
		try {
			Calendar cal = Calendar.getInstance();
			cal.setTimeInMillis(timeInMilliseconds);
			return DATE_FORMAT.format(cal.getTime());
		} catch (Exception e) {
			LOG.error("getDate", e);
			return null;
		}
	}
	
	public static String getIsoDateTime(Calendar cal) {
		return getIsoDateTime(cal.getTimeInMillis());
	}

	public static String getIsoDateTime(long timeInMilliseconds) {
		try {
			Calendar cal = Calendar.getInstance();
			cal.setTimeInMillis(timeInMilliseconds);
			return ISO_FORMAT.format(cal.getTime());
		} catch (Exception e) {
			LOG.error("getIsoDateTime", e);
			return null;
		}		
	}

	public synchronized static String getIntervalShort(DateInterval interval) {
		try {
			Calendar start = getFromIsoString(interval.getStartDate(), false);
			Calendar end = getFromIsoString(interval.getEndDate(), false);
			return String.format("%s-%s", TIME_FORMAT_SHORT.format(start.getTime()), TIME_FORMAT_SHORT.format(end.getTime()));
		} catch (Exception e) {
			return "??:??-??:??";
		}
	}

	public synchronized static String getTimeShort(String date) {
		try {
			if (date == null) return "??:??"; 
			Calendar start = getFromIsoString(date, false);
			return TIME_FORMAT_SHORT.format(start.getTime());
		} catch (Exception e) {
			return "??:??";
		}
	}

}
