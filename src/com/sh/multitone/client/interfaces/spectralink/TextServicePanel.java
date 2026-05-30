package com.sh.multitone.client.interfaces.spectralink;

import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.TabPanelEvent;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.TabItem;
import com.extjs.gxt.ui.client.widget.TabPanel;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;

public class TextServicePanel extends ContentPanel {	
	public TextServicePanel() {
		setLayout(new FitLayout());
		setHeaderVisible(false);
		
		final TabItem callsTab = new TabItem("Chamadas");
		callsTab.setLayout(new FitLayout());
		final TextCallsGrid callsGrid = new TextCallsGrid();
		callsTab.add(callsGrid);
		
		callsTab.addListener(Events.Select, new Listener<TabPanelEvent>() {
			@Override
			public void handleEvent(TabPanelEvent be) {
				callsGrid.reloadApplications();
			}
		});
		
		final TabItem applicationsTab = new TabItem("Aplicações");
		applicationsTab.setLayout(new FitLayout());
		final TextApplicationsGrid applicationsGrid = new TextApplicationsGrid();
		applicationsTab.add(applicationsGrid);
		
		final TabPanel panel = new TabPanel();		
		panel.add(callsTab);
		panel.add(applicationsTab);
				
		
		add(panel);
	}
}
