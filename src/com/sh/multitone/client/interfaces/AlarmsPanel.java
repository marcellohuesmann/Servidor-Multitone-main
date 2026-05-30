package com.sh.multitone.client.interfaces;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.widget.Component;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.layout.AccordionLayout;
import com.extjs.gxt.ui.client.widget.toolbar.ToolBar;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.Alarm.AlarmTypes;

public class AlarmsPanel extends ContentPanel {
	private BaseModel settings;
		
	public AlarmsPanel(final AlarmTypes ... alarms) {
		
		setHeaderVisible(false);
		setLayout(new AccordionLayout());
		
		Multitone.svc.getSettings(new AsyncCallback<BaseModel>() {			
			@Override
			public void onSuccess(BaseModel settings) {
				AlarmsPanel.this.settings = settings;
//				AlarmTypes[] alarms = {AlarmTypes.IFACE_CONSOLE}; 
				for (AlarmTypes a : alarms) {
					MailAlarmForm f = new MailAlarmForm(settings, "alarm." + a.getKey(), a.getText(), a.getVars().toString(), a.isConnection(), a.isRestorable()); 
					add(f);		
				}
				layout();
			}
			
			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Falha ao carregar as configurações", caught);
			}
		});
		
		Button btnSave = new Button("Salvar configurações", new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(final ButtonEvent ce) {
				for (Component c : getItems()) {
					if (c instanceof MailAlarmForm) {
						if (!((MailAlarmForm) c).isValid()) {
							((MailAlarmForm) c).setExpanded(true);
							return;
						}
						
					}
				}

				ce.getButton().setEnabled(false);
				Multitone.svc.setSettings(settings, new AsyncCallback<Void>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Falha ao salvar configurações", caught);
						ce.getButton().setEnabled(true);
					}

					@Override
					public void onSuccess(Void arg0) {
						ce.getButton().setEnabled(true);						
					}
				});
			}
		});
		ToolBar bar = new ToolBar();
		bar.setAlignment(HorizontalAlignment.CENTER);
		bar.add(btnSave);
		setBottomComponent(bar);
		
	}
}
