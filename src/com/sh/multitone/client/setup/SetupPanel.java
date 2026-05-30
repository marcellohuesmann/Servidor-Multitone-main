package com.sh.multitone.client.setup;

import com.extjs.gxt.ui.client.Style.LayoutRegion;
import com.extjs.gxt.ui.client.Style.SelectionMode;
import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.event.ComponentEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.IconButtonEvent;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.SelectionChangedEvent;
import com.extjs.gxt.ui.client.event.SelectionChangedListener;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.util.Margins;
import com.extjs.gxt.ui.client.widget.Component;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.ListView;
import com.extjs.gxt.ui.client.widget.ListViewSelectionModel;
import com.extjs.gxt.ui.client.widget.button.ToolButton;
import com.extjs.gxt.ui.client.widget.layout.BorderLayout;
import com.extjs.gxt.ui.client.widget.layout.BorderLayoutData;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.google.gwt.core.client.GWT;
import com.google.gwt.core.client.Scheduler;
import com.google.gwt.event.logical.shared.ValueChangeEvent;
import com.google.gwt.event.logical.shared.ValueChangeHandler;
import com.google.gwt.event.shared.HandlerRegistration;
import com.google.gwt.resources.client.ClientBundle;
import com.google.gwt.resources.client.ImageResource;
import com.google.gwt.user.client.Command;
import com.google.gwt.user.client.History;
import com.google.gwt.user.client.ui.Image;
import com.sh.multitone.client.MainMenuPanel.MainMenuOptions;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.shared.User.UserRights;

public class SetupPanel extends ContentPanel {
	public interface Images extends ClientBundle {
		@Source("images/setup-actions.png")
		ImageResource actionsMenu();
		@Source("images/setup-beds.png")
		ImageResource bedsMenu();
		@Source("images/setup-events.png")
		ImageResource eventsMenu();
		@Source("images/setup-tasks.png")
		ImageResource tasksMenu();
		@Source("images/task-pagers.png")
		ImageResource pagersMenu();
		@Source("images/setup-staff.png")
		ImageResource staffMenu();
		@Source("images/setup-assets.png")
		ImageResource assetsMenu();		
		@Source("images/task-handsets.png")
		ImageResource handsetsIcon();
		@Source("images/task-pagers.png")
		ImageResource pagersIcon();
		@Source("images/task-messages.png")
		ImageResource messagesIcon();	
		@Source("images/setup-handset-alert.png")
		ImageResource handsetAlertMenu();		
	}
	
	public static Images images = (Images) GWT.create(Images.class);
	public enum SetupMenuOptions {
		BEDS("beds", "Leitos", images.bedsMenu()),
		EVENTS("events", "Eventos", images.eventsMenu()),
		TASKS("tasks", "Tarefas", images.tasksMenu()),
		ACTIONS("actions", "Ações", images.actionsMenu()),
		ALERTS("alerts", "Perfis de alarme", images.handsetAlertMenu()),
		STAFF("staff", "Equipe", images.staffMenu()),
		ASSETS("assets", "Equipamentos", images.assetsMenu());
		final String historyToken;
		final String desc;
		final ImageResource icon;
		SetupMenuOptions(String historyToken, String desc, ImageResource icon) {this.historyToken = historyToken; this.desc = desc; this.icon = icon;}
		public boolean isAllowed(UserRights rights) {
			switch (this) {
			case ACTIONS:
				return (Multitone.session.hasHandset() || Multitone.session.isTapTransmitter()) &&
						(rights == UserRights.ADMIN || rights == UserRights.ANALISTA || rights == UserRights.SUPERVISOR);
			case EVENTS:
				return rights == UserRights.ADMIN || rights == UserRights.ANALISTA || rights == UserRights.GESTOR || rights == UserRights.SUPERVISOR;
			case BEDS:
				return rights == UserRights.ADMIN || rights == UserRights.ANALISTA || rights == UserRights.SUPERVISOR;
			case TASKS:
				return rights == UserRights.ADMIN || rights == UserRights.ANALISTA || rights == UserRights.SUPERVISOR;
			case STAFF:
				return (Multitone.session.isTapTransmitter() || Multitone.session.isRfid() || Multitone.session.hasHandset() || Multitone.session.isFreeswitch()) && 
						(rights == UserRights.ADMIN || rights == UserRights.ANALISTA || rights == UserRights.SUPERVISOR || rights == UserRights.AUXILIAR);
			case ASSETS:
				return (Multitone.session.isCentrak()) && 
						(rights == UserRights.ADMIN || rights == UserRights.ANALISTA || rights == UserRights.SUPERVISOR || rights == UserRights.AUXILIAR);			
			case ALERTS:
				return Multitone.session.isSpectralink() && rights == UserRights.ADMIN;
			default:
				return false;
			}
		}
		
		public static SetupMenuOptions fromHistoryToken(String token) {
			for (SetupMenuOptions o : SetupMenuOptions.values()) {
				if (token.matches("^" + MainMenuOptions.SETUP.historyToken +
						"\\-" + o.historyToken + "$")) { 
					return o.isAllowed(Multitone.user.getUserRights()) ? o : null;
				}
			}
			return null;
		}		
		
	}	
	private ListViewSelectionModel<ModelData> selModel;
	private ListStore<ModelData> store = new ListStore<ModelData>();
	private Component current = null;
	private class Menu extends ContentPanel {
		public Menu() {
			setHeadingHtml("Menu");
			setLayout(new FitLayout());
						
			for (SetupMenuOptions o : SetupMenuOptions.values()) {
				if (!o.isAllowed(Multitone.user.getUserRights())) continue;
				BaseModel model = new BaseModel();
				model.set("desc", o.desc);
				model.set("icon", new Image(o.icon).getUrl());
				model.set("option", o);
				store.add(model);
			}			
			ListView<ModelData> view = new ListView<ModelData>();
		    view.setTemplate(getTemplate());  
		    view.setStore(store);  
		    view.setItemSelector("div.menu-selection");
		    view.setBorders(false);
		    selModel = view.getSelectionModel(); 
		    selModel.setSelectionMode(SelectionMode.SINGLE);
		    selModel.addSelectionChangedListener(new SelectionChangedListener<ModelData>() {				
				@Override
				public void selectionChanged(SelectionChangedEvent<ModelData> se) {
					if (se.getSelectedItem() == null)
						return;
					SetupMenuOptions o = se.getSelectedItem().get("option");
					History.newItem(MainMenuOptions.SETUP.historyToken + "-" +
							o.historyToken);
				}
			});
		    
		    add(view);
		}

		private native String getTemplate() /*-{ 
		 return ['<tpl for=".">', 
		 '<div class="menu-selection">',
			 '<div class="settings-menu">',
				 '<div class="settings-icon">',
					 '<img src="{icon}" title="{desc}">',
					 '<span>{desc}</span>',
				 '</div>',
			 '</div>',
		 '</div>',
		 '</tpl>', 
		 '<div class="x-clear"></div>'].join(""); 		      
		}-*/;
		
		public void select(SetupMenuOptions type) {
			selModel.select(store.findModel("option", type), false);
		}  			
	}

	public SetupPanel() {
		setHeadingHtml(MainMenuOptions.SETUP.title);
		setLayout(new BorderLayout());
		
		getHeader().addTool( new ToolButton("x-tool-close", new SelectionListener<IconButtonEvent>() {  
			@Override  
			public void componentSelected(IconButtonEvent ce) {
				History.newItem("");
			}  
		}));

		BorderLayoutData westData = new BorderLayoutData(LayoutRegion.WEST);
		westData.setMargins(new Margins(5, 0, 5, 5));
		westData.setSize(200);
		westData.setCollapsible(true);
		
		final Menu settingsMenu = new Menu();
		add(settingsMenu, westData);
		BorderLayoutData centerData = new BorderLayoutData(LayoutRegion.CENTER);
		centerData.setMargins(new Margins(5));		
		
		final HandlerRegistration registration = History.addValueChangeHandler(new ValueChangeHandler<String>() {			
			@Override
			public void onValueChange(ValueChangeEvent<String> history) {
				processToken(history.getValue());
			}
		});
		
		addListener(Events.Detach, new Listener<ComponentEvent>(){
			@Override
			public void handleEvent(ComponentEvent be) {
				registration.removeHandler();
			}			
		});
		
		if (!processToken(History.getToken())) {
			Scheduler.get().scheduleDeferred(new Command() {				
				@Override
				public void execute() {
					selModel.select(store.getModels().get(0), false);
				}
			});
		}
	}
	
	public boolean processToken(String token) {
		SetupMenuOptions o = SetupMenuOptions.fromHistoryToken(token);
		if (o == null) {
			return false;
		}

		Component component = null;
		switch (o) {
		case BEDS:
			component = new BedsTree();
			break;
		case ACTIONS:
			component = new BedTasksGrid();
			break;
		case TASKS:
			component = new TasksPanel();
			break;
		case EVENTS:
			component = new EventTypesGrid();
			break;
		case STAFF:
			component = new StaffMembersGrid();
			break;
		case ASSETS:
			component = new AssetsGrid();
			break;
		case ALERTS:
			component = new HandsetAlarmsPanel();
			break;			
		default:
			break;
		}
		if (current != null) {
			remove(current);
		}		
		BorderLayoutData data = new BorderLayoutData(LayoutRegion.CENTER);
		data.setMargins(new Margins(5));
		add(current = component, data);
		setHeadingHtml(MainMenuOptions.SETUP.title + " - " + o.desc);
		layout();
		
		selModel.select(store.findModel("option", o), false);
		
		return true;		
	}

	public void editTask(int id) {
		if (false == current instanceof BedTasksGrid) return;
		((BedTasksGrid) current).editTask(id);		
	}
}
