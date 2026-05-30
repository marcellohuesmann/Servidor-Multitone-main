package com.sh.multitone.client.reports;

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
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.google.gwt.user.client.ui.Image;
import com.sh.multitone.client.MainMenuPanel.MainMenuOptions;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.TokenInfo;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.User.UserRights;

public class ReportsMenu extends ContentPanel {
	public interface Images extends ClientBundle {
		@Source("images/report-activity.png")
		ImageResource activityMenu();
		@Source("images/report-attendance-cards.png")
		ImageResource cardsAttendanceMenu();
		@Source("images/report-attendance-handsets.png")
		ImageResource handsetsAttendanceMenu();
		@Source("images/report-attendance.png")
		ImageResource attendanceMenu();
		@Source("images/report-cleaning.png")
		ImageResource cleaningMenu();
		@Source("images/report-cleaning-noc.png")
		ImageResource cleaningNocMenu();
		@Source("images/report-cleaning-noc.png")
		ImageResource cleaningNocAvgMenu();
		@Source("images/report-events.png")
		ImageResource eventsMenu();
		@Source("images/report-handsets.png")
		ImageResource handsetsMenu();
		@Source("images/report-performance.png")
		ImageResource performanceMenu();
		@Source("images/report-tap.png")
		ImageResource tapMenu();
		@Source("images/report-volume.png")
		ImageResource volumeMenu();		
		@Source("images/report-transport-handsets.png")
		ImageResource handsetsTransportMenu();
		@Source("images/report-transport.png")
		ImageResource transportMenu();
		@Source("images/report-transport-bar.png")
		ImageResource transportBar();
		@Source("images/report-transport-bar-grouped.png")
		ImageResource transportBarGrouped();
		@Source("images/report-transport-line.png")
		ImageResource transportLine();
		@Source("images/report-transport-area.png")
		ImageResource transportArea();
		@Source("images/report-sensor-events.png")
		ImageResource sensorEventsMenu();
		@Source("images/report-attendance-handset-sensors.png")
		ImageResource sensorEventsAttendancesMenu();
		@Source("images/report-centrak-rtls.png")
		ImageResource rtlsMenu();		
	}
	
	public static Images images = (Images) GWT.create(Images.class);
	public enum ReportsMenuOptions {
		EVENTS("events","Registro de eventos", images.eventsMenu()),
		HANDSET_ATTENDANCES("handset_attendances","Registro de atendimentos de eventos via ramais móveis", images.handsetsAttendanceMenu()),
		CARD_ATTENDANCES("card_attendances","Registro de atendimentos via cartões", images.cardsAttendanceMenu()),
		TAP("tap","Registro de envio de pagers", images.tapMenu()),
		CLEANING_AVERAGE("cleaning", "Registro de limpeza", images.cleaningMenu()),
		CLEANING_NOC("cleaning_noc", "Registro de limpeza MV", images.cleaningNocMenu()),
		CLEANING_NOC_AVG("cleaning_noc_avg", "Registro de limpeza MV - Médias", images.cleaningNocAvgMenu()),
		ACTIVITY_VOLUME("activity", "Volume de atividade", images.volumeMenu()),
		ATTENDANCE_PERFORMANCE("attendance_performance", "Performance de atendimento/minuto", images.performanceMenu()),
		HOURLY_ACTIVITY("distribuition", "Atividade por período", images.activityMenu()),		
		TRANSPORTS("transports","Registro de transportes", images.transportMenu()),
		HANDSET_TRANSPORT_ATTENDANCES("transport_attendances","Registro de atendimentos de transporte via ramais móveis", images.handsetsTransportMenu()),
		TRANSPORTS_VOLUME("transports_volume","Chamados por setor", images.transportBar()),
		TRANSPORTS_DAILY("transports_daily","Chamados por dia", images.transportArea()),
		TRANSPORTS_STATUS("transports_status","Estado dos chamados", images.transportBar()),
		TRANSPORTS_HANDSETS("transports_handsets","Chamados por ramal móvel", images.transportBarGrouped()),
		TRANSPORTS_AGENTS("transports_agents","Chamados por agente de transporte", images.transportBarGrouped()),
		TRANSPORTS_PERFORMANCE("transports_performance","Desempenho dos chamados", images.transportLine()),
		TRANSPORTS_AVG_DURATION("transports_avg_duration","Tempo médio de chamados por setor", images.transportBar()),
		TRANSPORTS_SECTOR_HOUR("transports_sector_distribuition","Chamados por setor por hora", images.transportLine()),
		TRANSPORTS_TOTAL_HOUR("transports_total_distribuition","Total de chamados por hora", images.transportLine()),
		TRANSPORTS_TOTAL_MONTH("transports_monthly", "Total de chamados últimos 12 meses", images.transportLine()),
		HANDSET_SENSOR_EVENTS("handset_sensors", "Registro de eventos homem caído", images.sensorEventsMenu()),
		HANDSET_SENSOR_ATTENDANCES("attendance_sensors", "Registro de atendimentos homem caído", images.sensorEventsAttendancesMenu()),
		HANDSET_LOG("handset", "Registro de estado dos ramais", images.handsetsMenu()),
		TAG_TRACKING("tag_tracking", "Registro de tags", images.rtlsMenu());
		public final String historyToken;
		public final String desc;
		public final ImageResource icon;
		ReportsMenuOptions(String historyToken, String desc, ImageResource icon) {this.historyToken = historyToken; this.desc = desc; this.icon = icon;}
		public boolean isAllowed(UserRights rights) {
			switch (this) {
			case TRANSPORTS_STATUS:
				return false;
			case CARD_ATTENDANCES:
				return Multitone.session.isRfid() && Multitone.user.getUserRights() != UserRights.TRANSPORT && Multitone.user.getUserRights() != UserRights.TRANSPORT_REQ;
			case HANDSET_ATTENDANCES:
			case HANDSET_LOG:
				return Multitone.session.hasHandset() && Multitone.user.getUserRights() != UserRights.TRANSPORT && Multitone.user.getUserRights() != UserRights.TRANSPORT_REQ;
			case HANDSET_TRANSPORT_ATTENDANCES:
			case TRANSPORTS:
			case TRANSPORTS_VOLUME:
			case TRANSPORTS_AGENTS:
			case TRANSPORTS_AVG_DURATION:
			case TRANSPORTS_DAILY:
			case TRANSPORTS_HANDSETS:
			case TRANSPORTS_PERFORMANCE:
			case TRANSPORTS_SECTOR_HOUR:
//			case TRANSPORTS_STATUS:
			case TRANSPORTS_TOTAL_HOUR:
			case TRANSPORTS_TOTAL_MONTH:
				return Multitone.session.hasHandset();
			case HANDSET_SENSOR_EVENTS:
			case HANDSET_SENSOR_ATTENDANCES:
				return Multitone.session.isSpectralink();
			case TAP:
				return Multitone.session.isTapTransmitter() && Multitone.user.getUserRights() != UserRights.TRANSPORT && Multitone.user.getUserRights() != UserRights.TRANSPORT_REQ;
			case TAG_TRACKING:
				return Multitone.session.isCentrak();
			case CLEANING_NOC:
			case CLEANING_NOC_AVG:
				return mvUnidac && (Multitone.user.getUserRights() == UserRights.ADMIN || Multitone.user.getUserRights() == UserRights.GESTOR || Multitone.user.getUserRights() == UserRights.SUPERVISOR);
			default:
				return Multitone.user.getUserRights() != UserRights.TRANSPORT && Multitone.user.getUserRights() != UserRights.TRANSPORT_REQ;			
			}
		}
		
		public static ReportsMenuOptions fromHistoryToken(String token) {
			for (ReportsMenuOptions o : ReportsMenuOptions.values()) {
				if (token.matches("^" + MainMenuOptions.REPORTS.historyToken +
						"\\-" + o.historyToken + "$")) { 
					return o.isAllowed(Multitone.user.getUserRights()) ? o : null;
				}
			}
			return null;
		}		
		
	}
	public static String currentReportTitle;
	public static String currentReportToken;
	private ListViewSelectionModel<ModelData> selModel;
	private ListStore<ModelData> store = new ListStore<ModelData>();
	private Component current = null;
	private static boolean mvUnidac = false;
	private class Menu extends ContentPanel {
		public Menu() {
			setHeadingHtml("Menu");
			setLayout(new FitLayout());						
					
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
					ReportsMenuOptions o = se.getSelectedItem().get("option");
					TokenInfo ti = new TokenInfo(History.getToken());
					if (!ti.getToken().equals(MainMenuOptions.REPORTS.historyToken + "-" + o.historyToken)) {
						History.newItem(MainMenuOptions.REPORTS.historyToken + "-" +
								o.historyToken);
					}
				}
			});
		    
		    add(view);
		    
			Multitone.svc.getSettings(new AsyncCallback<BaseModel>() {				
				@Override
				public void onSuccess(BaseModel settings) {
					mvUnidac = "UNIDAC".equals(settings.get("mv.type"));
					for (ReportsMenuOptions o : ReportsMenuOptions.values()) {
						if (!o.isAllowed(Multitone.user.getUserRights())) continue;
						BaseModel model = new BaseModel();
						model.set("desc", o.desc);
						model.set("icon", new Image(o.icon).getUrl());
						model.set("option", o);
						store.add(model);
					}	
				}
				
				@Override
				public void onFailure(Throwable caught) {
					Tools.handleException("Falha ao obter configurações", caught);					
				}
			});
		    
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

		public void select(ReportsMenuOptions type) {
			selModel.select(store.findModel("option", type), false);
		}  			
	}

	public ReportsMenu() {
		setHeadingHtml(MainMenuOptions.REPORTS.title);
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
		TokenInfo ti = new TokenInfo(token);
		ReportsMenuOptions o = ReportsMenuOptions.fromHistoryToken(ti.getToken());
		if (o == null) {
			return false;
		}

		currentReportTitle = o.desc;
		currentReportToken = o.historyToken;
		Component component = null;
		switch (o) {
		case ACTIVITY_VOLUME:
			if (current instanceof ActivityVolumeGraph) return true;
			component = new ActivityVolumeGraph();
			break;
		case HANDSET_ATTENDANCES:
			if (current instanceof HandsetEventAttendancesGrid) return true;
			component = new HandsetEventAttendancesGrid();
			break;
		case HANDSET_TRANSPORT_ATTENDANCES:
			if (current instanceof HandsetTransportAttendancesGrid) return true;
			component = new HandsetTransportAttendancesGrid();
			break;
		case CARD_ATTENDANCES:
			if (current instanceof CardAttendancesGrid) return true;
			component = new CardAttendancesGrid();
			break;
		case ATTENDANCE_PERFORMANCE:
			if (current instanceof AttendancePerformanceGraph) return true;
			component = new AttendancePerformanceGraph();
			break;
		case CLEANING_AVERAGE:
			if (current instanceof CleaningAvgGrid) return true;
			component = new CleaningAvgGrid();
			break;
		case CLEANING_NOC:
			if (current instanceof CleaningNocGrid) return true;
			component = new CleaningNocGrid();
			break;
		case CLEANING_NOC_AVG:
			if (current instanceof CleaningNocAvgGrid) return true;
			component = new CleaningNocAvgGrid();
			break;
		case EVENTS:
			if (current instanceof EventsGrid) return true;
			component = new EventsGrid();
			break;
		case TRANSPORTS:
			if (current instanceof TransportsGrid) return true;
			component = new TransportsGrid();
			break;
		case TRANSPORTS_VOLUME:
			if (current instanceof TransportsVolumeGraph) return true;
			component = new TransportsVolumeGraph();
			break;
		case TRANSPORTS_DAILY:
			if (current instanceof TransportsDailyGraph) return true;
			component = new TransportsDailyGraph();
			break;
		case TRANSPORTS_STATUS:
			if (current instanceof TransportsStatusGraph) return true;
			component = new TransportsStatusGraph();
			break;
		case TRANSPORTS_HANDSETS:
			if (current instanceof TransportsHandsetsGraph) return true;
			component = new TransportsHandsetsGraph();
			break;
		case TRANSPORTS_PERFORMANCE:
			if (current instanceof TransportsPerformanceGraph) return true;
			component = new TransportsPerformanceGraph();
			break;
		case TRANSPORTS_AGENTS:
			if (current instanceof TransportsAgentsGraph) return true;
			component = new TransportsAgentsGraph();
			break;
		case TRANSPORTS_AVG_DURATION:
			if (current instanceof TransportsAverageDurationGraph) return true;
			component = new TransportsAverageDurationGraph();
			break;
		case TRANSPORTS_SECTOR_HOUR:
			if (current instanceof TransportSectorHourlyGraph) return true;
			component = new TransportSectorHourlyGraph();
			break;
		case TRANSPORTS_TOTAL_HOUR:
			if (current instanceof TransportTotalHourlyGraph) return true;
			component = new TransportTotalHourlyGraph();
			break;
		case TRANSPORTS_TOTAL_MONTH:
			if (current instanceof TransportTotalMonthlyGraph) return true;
			component = new TransportTotalMonthlyGraph();
			break;
		case HANDSET_LOG:
			if (current instanceof HandsetLogGrid) return true;
			component = new HandsetLogGrid();
			break;
		case HANDSET_SENSOR_EVENTS:
			if (current instanceof HandsetEventsGrid) return true;
			component = new HandsetEventsGrid();
			break;
		case HANDSET_SENSOR_ATTENDANCES:
			if (current instanceof HandsetEventAttendancesGrid) return true;
			component = new HandsetEventAttendancesGrid();
			break;
		case HOURLY_ACTIVITY:
			if (current instanceof HourlyActivityGraph) return true;
			component = new HourlyActivityGraph();
			break;
		case TAP:
			if (current instanceof TapGrid) return true;
			component = new TapGrid();
			break;
		case TAG_TRACKING:
			if (current instanceof TagTrackingGrid) return true;
			component = new TagTrackingGrid();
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
		setHeadingHtml(MainMenuOptions.REPORTS.title + " - " + o.desc);
		layout();
		
		selModel.select(store.findModel("option", o), false);			
		
		return true;		
	}
}
