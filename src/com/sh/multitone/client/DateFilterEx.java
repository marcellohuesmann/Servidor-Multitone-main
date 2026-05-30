
package com.sh.multitone.client;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import com.extjs.gxt.ui.client.data.BaseDateFilterConfig;
import com.extjs.gxt.ui.client.data.FilterConfig;
import com.extjs.gxt.ui.client.event.MenuEvent;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.widget.grid.filters.DateFilter;
import com.extjs.gxt.ui.client.widget.menu.MenuItem;
import com.extjs.gxt.ui.client.widget.menu.SeparatorMenuItem;
import com.google.gwt.i18n.client.DateTimeFormat;
import com.google.gwt.i18n.client.LocaleInfo;
import com.google.gwt.i18n.client.constants.DateTimeConstants;
import com.google.gwt.user.datepicker.client.CalendarUtil;

@SuppressWarnings("deprecation")
public class DateFilterEx extends DateFilter {

	public DateFilterEx(String dataIndex) {
		super(dataIndex);
		menu.add(new SeparatorMenuItem());

		for (int d = 0; d < 2; d++) {
			final Date day = new Date();			
			CalendarUtil.addDaysToDate(day, -d);

			MenuItem mi = new MenuItem(( d == 0 ? "Hoje" : "Ontem"), new SelectionListener<MenuEvent>() {
				@Override
				public void componentSelected(MenuEvent ce) {
					List<FilterConfig> values = new ArrayList<FilterConfig>();
					values.add(new BaseDateFilterConfig("date", "on", day));
					setValue(values);
				}
			});
			menu.add(mi);

		}
		
		for (int w = 0; w < 2; w++) {
			final Date week = new Date();
			DateTimeConstants constants = LocaleInfo.getCurrentLocale().getDateTimeConstants();
			int firstDay = Integer.parseInt(constants.firstDayOfTheWeek()) - 1;
			int offset = firstDay - week.getDay();
			week.setDate(week.getDate() + offset);
			CalendarUtil.addDaysToDate(week, -w * 7);

			MenuItem mi = new MenuItem(( w == 0 ? "Esta semana" : "Semana passada"), new SelectionListener<MenuEvent>() {
				@Override
				public void componentSelected(MenuEvent ce) {
					List<FilterConfig> values = new ArrayList<FilterConfig>();
					values.add(new BaseDateFilterConfig("date", "after", week));

					Date d1 = new Date(week.getTime());
					CalendarUtil.addDaysToDate(d1, 6);
					values.add(new BaseDateFilterConfig("date", "before", d1));

					setValue(values);
				}
			});
			menu.add(mi);

		}
		
		menu.add(new SeparatorMenuItem());

		DateTimeFormat fmtMenu = DateTimeFormat.getFormat("MMMM/yyyy");
		for (int m = 0; m < 12; m++) {
			final Date months = new Date();
			CalendarUtil.setToFirstDayOfMonth(months);
			CalendarUtil.addMonthsToDate(months, -m);

			MenuItem mi = new MenuItem(fmtMenu.format(months), new SelectionListener<MenuEvent>() {
				@Override
				public void componentSelected(MenuEvent ce) {
					List<FilterConfig> values = new ArrayList<FilterConfig>();
					values.add(new BaseDateFilterConfig("date", "after", months));

					Date d1 = new Date(months.getTime());
					CalendarUtil.addMonthsToDate(d1, 1);
					CalendarUtil.addDaysToDate(d1, -1);
					values.add(new BaseDateFilterConfig("date", "before", d1));

					setValue(values);
				}
			});
			menu.add(mi);
		}		
	}

}
