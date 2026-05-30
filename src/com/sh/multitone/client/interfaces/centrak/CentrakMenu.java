package com.sh.multitone.client.interfaces.centrak;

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
import com.sh.multitone.client.interfaces.AlarmsPanel;
import com.sh.multitone.client.interfaces.InterfacesMenu;
import com.sh.multitone.client.interfaces.InterfacesMenu.InterfacesMenuOptions;
import com.sh.multitone.client.interfaces.rfid.RfidMenu;
import com.sh.multitone.shared.Alarm.AlarmTypes;
import com.sh.multitone.shared.User.UserRights;

public class CentrakMenu extends ContentPanel {
	public interface Images extends ClientBundle {
		@Source("images/centrak-tag.png")
		ImageResource tagsSetup();
		@Source("images/centrak-monitor.png")
		ImageResource monitorSetup();

	}
	public static Images images = (Images) GWT.create(Images.class);
	public enum CentrakMenuOptions {
		CONNECTIONS("connections", "Conexão", InterfacesMenu.images.connectionsMenu()),
		SETTINGS("settings", "Configurações", InterfacesMenu.images.settingsMenu()),
		TAGS("tags", "Controle de tags", images.tagsSetup()),
		MONITORS("monitors", "Monitores", images.monitorSetup()),
		EVENTS("active_tags", "Tags ativas", RfidMenu.images.eventsMenu()),
		ALARMS("alarms", "Alarmes", InterfacesMenu.images.alarmsMenu());
		final String historyToken;
		final String desc;
		final ImageResource icon;
		CentrakMenuOptions(String historyToken, String desc, ImageResource icon) {this.historyToken = historyToken; this.desc = desc; this.icon = icon;}
		public boolean isAllowed(UserRights rights) {
			return rights == UserRights.ADMIN;
		}
		
		public static CentrakMenuOptions fromHistoryToken(String token) {
			for (CentrakMenuOptions o : CentrakMenuOptions.values()) {
				if (token.matches("^" + MainMenuOptions.INTERFACES.historyToken +
						"\\-" + InterfacesMenuOptions.CENTRAK.historyToken +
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
						
			for (CentrakMenuOptions o : CentrakMenuOptions.values()) {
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
					CentrakMenuOptions o = se.getSelectedItem().get("option");
					History.newItem(MainMenuOptions.INTERFACES.historyToken + "-" +
							InterfacesMenuOptions.CENTRAK.historyToken + "-" + 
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

		public void select(CentrakMenuOptions type) {
			selModel.select(store.findModel("option", type), false);
		}  			
	}

	public CentrakMenu() {
		setHeadingHtml(MainMenuOptions.INTERFACES.title + " - " + InterfacesMenuOptions.CENTRAK.title);
		setLayout(new BorderLayout());
		
		getHeader().addTool( new ToolButton("x-tool-close", new SelectionListener<IconButtonEvent>() {  
			@Override  
			public void componentSelected(IconButtonEvent ce) {
				History.newItem(MainMenuOptions.INTERFACES.historyToken);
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
		CentrakMenuOptions o = CentrakMenuOptions.fromHistoryToken(token);
		if (o == null) {
			return false;
		}
		
		Component content = null;
		switch (o) {
		case CONNECTIONS:
			content = new ConnectionsPanel();
			break;
		case SETTINGS:
			content = new SettingsPanel();
			break;
		case MONITORS:
			content = new MonitorsPanel();
			break;
		case TAGS:
			content = new TagsPanel();
			break;
		case EVENTS:
			content = new EventsPanel(true);
			break;
		case ALARMS:
			content = new AlarmsPanel(AlarmTypes.INVALID_CENTRAK_DATA, AlarmTypes.TAG_OUT_OF_RANGE);
			break;
		default:
			break;
		}
		if (current != null) {
			remove(current);
		}		
		BorderLayoutData data = new BorderLayoutData(LayoutRegion.CENTER);
		data.setMargins(new Margins(5));
		add(current = content, data);
		setHeadingHtml(MainMenuOptions.INTERFACES.title + " - " + InterfacesMenuOptions.CENTRAK.title + " - " + o.desc);
		layout();
		
		selModel.select(store.findModel("option", o), false);
		
		return true;
	}	
}
