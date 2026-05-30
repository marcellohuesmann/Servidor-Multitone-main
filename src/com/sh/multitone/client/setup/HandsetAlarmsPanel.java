package com.sh.multitone.client.setup;

import com.extjs.gxt.ui.client.Style.LayoutRegion;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.layout.BorderLayout;
import com.extjs.gxt.ui.client.widget.layout.BorderLayoutData;
import com.google.gwt.event.logical.shared.ValueChangeEvent;
import com.google.gwt.event.logical.shared.ValueChangeHandler;
import com.sh.multitone.shared.HandsetAlarmSetup;

public class HandsetAlarmsPanel extends ContentPanel {
	public HandsetAlarmsPanel() {
		setHeadingHtml("Perfis de alarme");
		setLayout(new BorderLayout());
		setBorders(false);
		setBodyBorder(false);
		setFrame(true);
		
		BorderLayoutData left = new BorderLayoutData(LayoutRegion.WEST);
		left.setSplit(true);
		left.setSize(300);
		final HandsetAlarmSetupGrid grid = new HandsetAlarmSetupGrid();
		add(grid, left);
		
		final HandsetAlarmSetupPanel panel = new HandsetAlarmSetupPanel();
		BorderLayoutData center = new BorderLayoutData(LayoutRegion.CENTER);
		center.setSplit(true);
		add(panel, center);
		
		grid.addValueChangeHandler(new ValueChangeHandler<HandsetAlarmSetup>() {			
			@Override
			public void onValueChange(ValueChangeEvent<HandsetAlarmSetup> event) {
				panel.setHandsetAlarmSetup(event.getValue());
			}
		});
		
		panel.addValueChangeHandler(new ValueChangeHandler<HandsetAlarmSetup>() {
			@Override
			public void onValueChange(ValueChangeEvent<HandsetAlarmSetup> event) {
				if (event.getValue() == null) {
					grid.editCancel();
				} else {
					grid.editCompleted();
				}
			}
		});
	}
}
