package com.sh.multitone.client.admin;

import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.TabPanelEvent;
import com.extjs.gxt.ui.client.widget.TabItem;
import com.extjs.gxt.ui.client.widget.TabPanel;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;

public class UsersPanel extends TabPanel {
	public UsersPanel() {
		final TabItem usersTab = new TabItem("Usuários");
		usersTab.setLayout(new FitLayout());
		usersTab.add(new UsersGrid());
		
		final TabItem sessionsTab = new TabItem("Sessões");
		sessionsTab.setLayout(new FitLayout());
		final SessionsGrid sessions = new SessionsGrid();
		sessionsTab.add(sessions);
		add(usersTab);
		add(sessionsTab);
		
		addListener(Events.Select, new Listener<TabPanelEvent>() {
			@Override
			public void handleEvent(TabPanelEvent be) {
				sessions.setActive(be.getItem() == sessionsTab);
			}			
		});
	}
}
