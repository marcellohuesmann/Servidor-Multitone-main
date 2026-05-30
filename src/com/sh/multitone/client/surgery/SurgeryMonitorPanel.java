package com.sh.multitone.client.surgery;

import java.util.List;

import com.extjs.gxt.ui.client.Style.LayoutRegion;
import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.event.BaseEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.IconButtonEvent;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.MenuEvent;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.event.TabPanelEvent;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.TabPanel;
import com.extjs.gxt.ui.client.widget.button.ToolButton;
import com.extjs.gxt.ui.client.widget.layout.BorderLayout;
import com.extjs.gxt.ui.client.widget.layout.BorderLayoutData;
import com.extjs.gxt.ui.client.widget.menu.CheckMenuItem;
import com.extjs.gxt.ui.client.widget.menu.Menu;
import com.google.gwt.user.client.Command;
import com.google.gwt.user.client.History;
import com.google.gwt.user.client.Timer;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.MainMenuPanel.MainMenuOptions;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.client.surgery.SurgeryMenu.SurgeryMenuOptions;
import com.sh.multitone.shared.SurgeryConfig;

public class SurgeryMonitorPanel extends ContentPanel {
	private final int POLL_TIME = 2000;
	private static SurgeryConfig config = null;
	private Timer timer = null;
	private ModelData lastResult = null;
	private TaskDetailsDialog dialog = null;
	private String PROP_NAME = "SURGERY_PANEL";
	String showSideBar = Multitone.user.getPreferences().getProperty(PROP_NAME, "showSideBar");
	
	public SurgeryMonitorPanel() {
		setHeaderVisible(true);
		setHeadingText(MainMenuOptions.SURGERY.title + " - " + SurgeryMenuOptions.MONITOR.title);
		
		setLayout(new BorderLayout());
		final SurgeryMonitorGrid grid = new SurgeryMonitorGrid();
		add(grid, new BorderLayoutData(LayoutRegion.CENTER));
		final SurgeryMonitorAgents agents = new SurgeryMonitorAgents();
		final SurgeryMonitorLog log = new SurgeryMonitorLog();
		final TabPanel tabs = new TabPanel();
		tabs.addListener(Events.Select, new Listener<TabPanelEvent>() {
			@Override
			public void handleEvent(TabPanelEvent tpe) {
				log.setPaused(tpe.getItem() != log);
			}
		});
		tabs.add(agents);
		tabs.add(log);
		final BorderLayoutData east = new BorderLayoutData(LayoutRegion.EAST);
		east.setMinSize(200);
		east.setMaxSize(1920);
		east.setSize(500);
		east.setSplit(true);
		if (showSideBar == null) showSideBar = "true";
		if ("true".equals(showSideBar)) add(tabs, east);
			
		final Command loader = new Command() {			
			@Override
			public void execute() {
				Multitone.svc.getSurgeryMonitorData(new AsyncCallback<ModelData>() {					
					@SuppressWarnings("unchecked")
					@Override
					public void onSuccess(ModelData result) {
						lastResult = result;
						if (dialog != null) {
							ModelData m = getTaskFromId(dialog.getTaskId());
							if (m == null) {
								dialog.hide();
								dialog = null;
							} else {
								dialog.update(m);
							}
						}
						grid.update((List<ModelData>) result.get("rooms"));
						agents.update((List<ModelData>) result.get("agents"));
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
				if (dialog != null) dialog.hide();
				dialog = null;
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
		
		 
		final CheckMenuItem sidePanelItem = new CheckMenuItem("Exibir Agentes/Histórico");
		sidePanelItem.setChecked("true".equals(showSideBar));
		sidePanelItem.addListener(Events.CheckChange, new Listener<MenuEvent>() {
			@Override
			public void handleEvent(MenuEvent be) {
				if (sidePanelItem.isChecked()) {
					add(tabs, east);
				} else {
					remove(tabs);
				}
				layout();
			}			
		});
		
		final Menu menu = new Menu();
		menu.add(sidePanelItem);
				
		getHeader().addTool( new ToolButton("x-tool-gear", new SelectionListener<IconButtonEvent>() {  
			@Override  
			public void componentSelected(IconButtonEvent ce) {
				menu.show(getHeader().getElement(), "tr-br");
			}  
		}));
		
		getHeader().addTool( new ToolButton("x-tool-save", new SelectionListener<IconButtonEvent>() {  
			@Override  
			public void componentSelected(final IconButtonEvent ce) {
				Multitone.user.getPreferences().setProperty(PROP_NAME, "showSideBar", sidePanelItem.isChecked() + "");
				grid.updateUserPreferences();
				agents.updateUserPreferences();
				log.udpateUserPreferences();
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

	@SuppressWarnings("unchecked")
	private ModelData getTaskFromId(int id) {
		List<ModelData> rooms = (List<ModelData>) lastResult.get("rooms");
		for (ModelData r : rooms) {
			List<ModelData> tasks = (List<ModelData>) r.get("tasks");
			if (tasks == null) continue;
			for (ModelData t : tasks) {
				if (t.get("id").equals(id)) {
					t.set("room", r.get("room"));
					return t;
				}
			}
		}
		return null;
	}
	
	public void taskDetails(int id) {
		if (dialog != null) {
			dialog.hide();
		}
		dialog = new TaskDetailsDialog(getTaskFromId(id));
		dialog.addListener(Events.Hide, new Listener<BaseEvent>() {
			@Override
			public void handleEvent(BaseEvent be) {
				dialog = null;				
			}
		});
		dialog.show();
	}

}