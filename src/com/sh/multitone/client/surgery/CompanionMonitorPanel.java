package com.sh.multitone.client.surgery;

import java.util.List;

import com.extjs.gxt.ui.client.Style.LayoutRegion;
import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.event.BaseEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.IconButtonEvent;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.button.ToolButton;
import com.extjs.gxt.ui.client.widget.layout.BorderLayout;
import com.extjs.gxt.ui.client.widget.layout.BorderLayoutData;
import com.google.gwt.user.client.Command;
import com.google.gwt.user.client.History;
import com.google.gwt.user.client.Timer;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.MainMenuPanel.MainMenuOptions;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.client.surgery.SurgeryMenu.SurgeryMenuOptions;
import com.sh.multitone.shared.SurgeryConfig;

public class CompanionMonitorPanel extends ContentPanel {
	private final int POLL_TIME = 2000;
	private static SurgeryConfig config = null;
	private Timer timer = null;
	
	public CompanionMonitorPanel() {
		setHeaderVisible(true);
		setHeadingText(MainMenuOptions.SURGERY.title + " - " + SurgeryMenuOptions.COMPANION.title);
		
		setLayout(new BorderLayout());
		final CompanionMonitorGrid grid = new CompanionMonitorGrid();
		add(grid, new BorderLayoutData(LayoutRegion.CENTER));
			
		final Command loader = new Command() {			
			@Override
			public void execute() {
				Multitone.svc.getCompanionMonitorData(new AsyncCallback<List<ModelData>>() {					
					@Override
					public void onSuccess(List<ModelData> result) {
						grid.update(result);
						timer.schedule(POLL_TIME);
					}
					
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Falha ao obter dados de monitoramento", caught);
					}
				});
			}
		};
		
		timer = new Timer() {			
			@Override
			public void run() {
				loader.execute();
			}
		};
		
		addListener(Events.Detach, new Listener<BaseEvent>() {
			@Override
			public void handleEvent(BaseEvent be) {
				if (timer != null) timer.cancel();
				timer = null;	
			}
		});

		Multitone.svc.getSurgeryConfig(new AsyncCallback<SurgeryConfig>() {			
			@Override
			public void onSuccess(SurgeryConfig result) {
				config = result;
				loader.execute();
			}
			
			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Falha ao obter configurações", caught);				
			}
		});
				 			
		getHeader().addTool( new ToolButton("x-tool-save", new SelectionListener<IconButtonEvent>() {  
			@Override  
			public void componentSelected(final IconButtonEvent ce) {
				grid.updateUserPreferences();
				ce.getIconButton().setEnabled(false);
				Multitone.svc.updatePreferences(Multitone.user.getPreferences(), new AsyncCallback<Void>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Falha ao salvar preferências do usuário", caught);
						ce.getIconButton().setEnabled(true);
					}
					@Override
					public void onSuccess(Void result) {
						ce.getIconButton().setEnabled(true);
					}
				});
			}  
		}));
		
		getHeader().addTool( new ToolButton("x-tool-close", new SelectionListener<IconButtonEvent>() {  
			@Override  
			public void componentSelected(IconButtonEvent ce) {
				History.newItem(MainMenuOptions.SURGERY.historyToken);
			}  
		}));
		
	}
	
	public static SurgeryConfig getConfig() { return config; }
}