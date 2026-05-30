package com.sh.multitone.client.interfaces.rauland.rtls;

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
import com.sh.multitone.shared.Alarm.AlarmTypes;
import com.sh.multitone.shared.User.UserRights;

public class RaulandRtlsMenu extends ContentPanel {
	public interface Images extends ClientBundle {
		@Source("images/rtls-badges.png")
		ImageResource badgesMenu();
		@Source("images/rtls-events.png")
		ImageResource eventsMenu();
	}

	public static Images images = (Images) GWT.create(Images.class);	
	public enum RaulandTapMenuOptions {
		CONNECTIONS("connections", "Conexões", InterfacesMenu.images.connectionsMenu()),
		BADGES("badges", "Pool de identidades Rauland", images.badgesMenu()),
		EVENTS("events", "Eventos", images.eventsMenu()),
		SETTINGS("settings", "Configurações", InterfacesMenu.images.settingsMenu()),
		ALARMS("alarms", "Alarmes", InterfacesMenu.images.alarmsMenu());
		final String historyToken;
		final String desc;
		final ImageResource icon;
		RaulandTapMenuOptions(String historyToken, String desc, ImageResource icon) {this.historyToken = historyToken; this.desc = desc; this.icon = icon;}
		public boolean isAllowed(UserRights rights) {
			switch (this) {
			case ALARMS:
				return rights == UserRights.ADMIN;
			case BADGES:
				return rights == UserRights.ADMIN;
			case CONNECTIONS:
				return true;
			case EVENTS:
				return true;
			case SETTINGS:
				return rights == UserRights.ADMIN;
			default:
				return false;
			}
		}
		
		public static RaulandTapMenuOptions fromHistoryToken(String token) {
			for (RaulandTapMenuOptions o : RaulandTapMenuOptions.values()) {
				if (token.matches("^" + MainMenuOptions.INTERFACES.historyToken +
						"\\-" + InterfacesMenuOptions.RAULAND_RTLS.historyToken +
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
						
			for (RaulandTapMenuOptions o : RaulandTapMenuOptions.values()) {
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
					RaulandTapMenuOptions o = se.getSelectedItem().get("option");
					History.newItem(MainMenuOptions.INTERFACES.historyToken + "-" +
									InterfacesMenuOptions.RAULAND_RTLS.historyToken + "-" + 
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

		public void select(RaulandTapMenuOptions type) {
			selModel.select(store.findModel("option", type), false);
		}  			
	}

	public RaulandRtlsMenu() {
		setHeadingHtml(MainMenuOptions.INTERFACES.title + " - " + InterfacesMenuOptions.RAULAND_RTLS.title);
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
		RaulandTapMenuOptions o = RaulandTapMenuOptions.fromHistoryToken(token);
		if (o == null) {
			return false;
		}
		
		Component content = null;
		switch (o) {
		case ALARMS:
			content = new AlarmsPanel(AlarmTypes.IFACE_RBI, AlarmTypes.POOL_EXHAUSTED);
			break;
		case CONNECTIONS:
			content = new ConnectionsPanel();
			break;
		case SETTINGS:
			content = new SettingsPanel();
			break;
		case BADGES:
			content = new BadgesGrid();
			break;
		case EVENTS:
			content = new EventsPanel();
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
		setHeadingHtml(MainMenuOptions.INTERFACES.title + " - " + InterfacesMenuOptions.RAULAND_RTLS.title + " - " + o.desc);
		layout();
		
		selModel.select(store.findModel("option", o), false);
		
		return true;
	}
}
