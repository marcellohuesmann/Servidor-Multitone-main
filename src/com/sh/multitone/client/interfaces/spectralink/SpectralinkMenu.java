package com.sh.multitone.client.interfaces.spectralink;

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

public class SpectralinkMenu extends ContentPanel {
	public interface Images extends ClientBundle {
		@Source("images/spectralink-text-calls.png")
		ImageResource textCallsMenu();
		@Source("images/setup-handsets.png")
		ImageResource handsetsMenu();
	}

	public static Images images = (Images) GWT.create(Images.class);
	public enum SpectralinkMenuOptions {
		CONNECTIONS("connections", "Conexões", InterfacesMenu.images.connectionsMenu()),
		CALLS("text_calls", "Serviços de texto", images.textCallsMenu()),
		HANDSETS("handsets", "Ramais móveis", images.handsetsMenu()),
		ALARMS("alarms", "Alarmes", InterfacesMenu.images.alarmsMenu());
		final String historyToken;
		final String desc;
		final ImageResource icon;
		SpectralinkMenuOptions(String historyToken, String desc, ImageResource icon) {this.historyToken = historyToken; this.desc = desc; this.icon = icon;}
		public boolean isAllowed(UserRights rights) {
			switch (this) {
			case ALARMS:
				return rights == UserRights.ADMIN;
			case CONNECTIONS:
				return true;
			case HANDSETS:
				return true;
			case CALLS:
				return rights == UserRights.ADMIN;
			default:
				return false;			
			}
		}
		
		public static SpectralinkMenuOptions fromHistoryToken(String token) {
			for (SpectralinkMenuOptions o : SpectralinkMenuOptions.values()) {
				if (token.matches("^" + MainMenuOptions.INTERFACES.historyToken +
						"\\-" + InterfacesMenuOptions.SPECTRALINK.historyToken +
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
						
			for (SpectralinkMenuOptions o : SpectralinkMenuOptions.values()) {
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
					SpectralinkMenuOptions o = se.getSelectedItem().get("option");
					History.newItem(MainMenuOptions.INTERFACES.historyToken + "-" +
							InterfacesMenuOptions.SPECTRALINK.historyToken + "-" + 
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

		public void select(SpectralinkMenuOptions type) {
			selModel.select(store.findModel("option", type), false);
		}  			
	}

	public SpectralinkMenu() {
		GWT.log("SpectralinkMenu CONSTRUCTOR");
		setHeadingHtml(MainMenuOptions.INTERFACES.title + " - " + InterfacesMenuOptions.SPECTRALINK.title);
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
		SpectralinkMenuOptions o = SpectralinkMenuOptions.fromHistoryToken(token);
		if (o == null) {
			return false;
		}
		
		Component content = null;
		switch (o) {
		case ALARMS:
			content = new AlarmsPanel(AlarmTypes.IFACE_SL);
			break;
		case CONNECTIONS:
			content = new ConnectionsPanel();
			break;
		case HANDSETS:
			content = new HandsetsGrid();
			break;
		case CALLS:
			content = new TextServicePanel();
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
		setHeadingHtml(MainMenuOptions.INTERFACES.title + " - " + InterfacesMenuOptions.SPECTRALINK.title + " - " + o.desc);
		layout();
		
		selModel.select(store.findModel("option", o), false);
		
		return true;
	}

	public void manDownTaskDetails(int id) {
		if (current instanceof HandsetsGrid) {
			((HandsetsGrid) current).manDownTaskDetails(id);
		}
		
	}
}
