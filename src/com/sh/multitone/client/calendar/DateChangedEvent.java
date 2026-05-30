package com.sh.multitone.client.calendar;

import java.util.Date;

import com.google.gwt.event.shared.GwtEvent;
import com.google.gwt.i18n.client.DateTimeFormat;
import com.google.gwt.i18n.client.DateTimeFormat.PredefinedFormat;

public class DateChangedEvent extends GwtEvent<DateChangedEventHandler>{

	public static final Type<DateChangedEventHandler> TYPE = new Type<DateChangedEventHandler>();
	
	private final int y;
	private final int m;
	private final int d;
	@SuppressWarnings("deprecation")
	public DateChangedEvent(String date) {
		DateTimeFormat dtf = DateTimeFormat.getFormat(PredefinedFormat.ISO_8601);
		Date dt = dtf.parse(date);
		y = dt.getYear() + 1900;
		m = dt.getMonth();
		d = dt.getDate();
	}
	public int getYear() { return y; }
	public int getMonth() { return m; }
	public int getDay() { return d; }
	
	@Override
	public com.google.gwt.event.shared.GwtEvent.Type<DateChangedEventHandler> getAssociatedType() {
		return TYPE;
	}

	@Override
	protected void dispatch(DateChangedEventHandler handler) {
		handler.onDateChange(this);
	}
}
