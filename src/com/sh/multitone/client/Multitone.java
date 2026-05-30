package com.sh.multitone.client;

import java.util.Arrays;

import com.extjs.gxt.ui.client.Style.LayoutRegion;
import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.util.Margins;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.LayoutContainer;
import com.extjs.gxt.ui.client.widget.Viewport;
import com.extjs.gxt.ui.client.widget.layout.BorderLayout;
import com.extjs.gxt.ui.client.widget.layout.BorderLayoutData;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.google.gwt.core.client.EntryPoint;
import com.google.gwt.core.client.GWT;
import com.google.gwt.event.logical.shared.ValueChangeEvent;
import com.google.gwt.event.logical.shared.ValueChangeHandler;
import com.google.gwt.user.client.History;
import com.google.gwt.user.client.Window;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.google.gwt.user.client.ui.RootPanel;
import com.google.gwt.user.client.ui.Widget;
import com.sh.multitone.client.MainMenuPanel.MainMenuOptions;
import com.sh.multitone.client.admin.AdminMenu;
import com.sh.multitone.client.centrak.CentrakSimplePanel;
import com.sh.multitone.client.centrak.CentrakSimplePanel.TagAssociationPanelTypes;
import com.sh.multitone.client.centrak.CentrakSimplePanel2;
import com.sh.multitone.client.events.EventMonitorGrid;
import com.sh.multitone.client.interfaces.InterfacesMenu;
import com.sh.multitone.client.interfaces.InterfacesMenu.InterfacesMenuOptions;
import com.sh.multitone.client.interfaces.centrak.CentrakMenu;
import com.sh.multitone.client.interfaces.centrak.EventsPanel;
import com.sh.multitone.client.interfaces.console.ConsolesMenu;
import com.sh.multitone.client.interfaces.freeswitch.FreeSwitchMenu;
import com.sh.multitone.client.interfaces.hl7.Hl7Menu;
import com.sh.multitone.client.interfaces.marquee.MarqueesMenu;
import com.sh.multitone.client.interfaces.mobile.MobileMenu;
import com.sh.multitone.client.interfaces.mv.MvMenu;
import com.sh.multitone.client.interfaces.pager.PagerMenu;
import com.sh.multitone.client.interfaces.rauland.mc.RaulandMarqueeMenu;
import com.sh.multitone.client.interfaces.rauland.rtls.RaulandRtlsMenu;
import com.sh.multitone.client.interfaces.rauland.sip.RaulandSipMenu;
import com.sh.multitone.client.interfaces.rauland.tap.RaulandTapMenu;
import com.sh.multitone.client.interfaces.rfid.RfidMenu;
import com.sh.multitone.client.interfaces.smarthospitality.SmartHospitalityMenu;
import com.sh.multitone.client.interfaces.spectralink.SpectralinkMenu;
import com.sh.multitone.client.interfaces.tasy.TasyMenu;
import com.sh.multitone.client.reports.ReportsMenu;
import com.sh.multitone.client.setup.SetupPanel;
import com.sh.multitone.client.surgery.AbstractSurgeryMapPanel;
import com.sh.multitone.client.surgery.CompanionMonitorPanel;
import com.sh.multitone.client.surgery.SurgeonsMonitorPanel;
import com.sh.multitone.client.surgery.SurgeryMapControlPanel;
import com.sh.multitone.client.surgery.SurgeryMapSetupPanel;
import com.sh.multitone.client.surgery.SurgeryMenu;
import com.sh.multitone.client.surgery.SurgeryMenu.SurgeryMenuOptions;
import com.sh.multitone.client.surgery.SurgeryMonitorPanel;
import com.sh.multitone.client.surgery.SurgerySettingsPanel;
import com.sh.multitone.client.transport.TransportPanel;
import com.sh.multitone.shared.Session;
import com.sh.multitone.shared.User;

public class Multitone implements EntryPoint {

	public static final BackendServiceAsync svc = GWT.create(BackendService.class);
	public static final VoxPathServiceAsync voxpath = GWT.create(VoxPathService.class);
	public static final SuperDevModeIndicator superDevModeIndicator = GWT.create(SuperDevModeIndicator.class);
	private static final String title = Window.getTitle();
	private static String lastToken = null;
	private static final String SHARED_PANEL = "shared_panel";
	private static final String TAG_SURGERY_PANEL = "tag_surgery";
	private static final String TAG_STAFF_PANEL = "tag_staff";
	private static final String TAG_CHECKOUT_PANEL = "tag_checkout";
	public static final String TAG_LOCATION_PANEL = "tag_location";
	private static final String TAG_VIEW = "tag_view";
	private static final String WA = "wa.html";
	
	public static User user = null;
	public static Session session = null;
	public static LayoutContainer centerContainer;
	public static Viewport vp;

	private static ContentPanel cp;

	public static Widget content;

	public void onModuleLoad() {
		if (Window.Location.getHref().contains(WA)) {
			showWebAgentPanel();
			return;
		} 
		
		exportStaticMethods();

		History.addValueChangeHandler(new ValueChangeHandler<String>() {
			@Override
			public void onValueChange(ValueChangeEvent<String> event) {
				loadContent(event.getValue());
			}
		});	
		svc.getSession(new AsyncCallback<Session>() {
			@Override
			public void onFailure(Throwable caught) {
				GWT.log("Multitone::getSession: " + caught.getMessage());				
				loadContent(History.getToken());
			}

			@Override
			public void onSuccess(Session result) {
				if (result == null) {
					showLogin();
				} else {
					loggedIn(result);
				}
			}
		});
	}

	public static native String getLogo() /*-{
	return $wnd.customLogo;
	}-*/;

	public static native String getTitle() /*-{
	return $wnd.customTitle;
	}-*/;

	public static native String getWindowTitle() /*-{
	return $wnd.windowTitle;
	}-*/;

	public static void logout() {
		if (user == null) {
			GWT.log("Logout item WITHOUT session...");
			if (!History.getToken().isEmpty())
				History.newItem("");
			else
				showLogin();
			return;
		}

		GWT.log("Logout item with session. Logging out");
		svc.logout(new AsyncCallback<Void>() {

			@Override
			public void onFailure(Throwable caught) {
				GWT.log("Statmeup::logout(): " + caught.getMessage());
				user = null;
				if (!History.getToken().isEmpty())
					History.newItem("");
				else
					showLogin();
			}

			@Override
			public void onSuccess(Void result) {
				GWT.log("LOGOUT");
				user = null;
				if (!History.getToken().isEmpty())
					History.newItem("");
				else
					showLogin();
			}
		});
	}

	private static void showLogin() {
		RootPanel.get().clear();
		RootPanel.get().add(LoginPanel.getInstance());
		return;
	}

	public static void loggedIn(Session session) {
		Multitone.session = session;
		Multitone.user = session.getUser();

		showContentPanel();

		loadContent(History.getToken());
	}

	private static void showContentPanel() {
		vp = new Viewport();
		vp.addStyleName("custombg");
		vp.setLayout(new BorderLayout());
		BorderLayoutData ld = new BorderLayoutData(LayoutRegion.NORTH, 55);
		ld.setMargins(new Margins(0, 0, 0, 0));
		vp.add(new Top(), ld);

		centerContainer = new LayoutContainer(new BorderLayout());		
		vp.add(centerContainer, new BorderLayoutData(LayoutRegion.CENTER));

		cp = new ContentPanel();
		cp.setHeaderVisible(false);
		cp.setLayout(new FitLayout());

		centerContainer.add(cp, new BorderLayoutData(LayoutRegion.CENTER));

		RootPanel.get().clear();
		RootPanel.get().add(vp);
		vp.layout();
	}

	private static void loadContent(String tokenUrl) {
		GWT.log("*******************************************************");
		GWT.log("tokenUrl: " + tokenUrl);
		GWT.log("lastToken: " + lastToken);
		GWT.log("current: " + ((content == null) ? "NULL" : content.getClass().getName()));
		GWT.log("*******************************************************");

		if (RootPanel.get().getWidget(0) instanceof SharedPanel) {
			showContentPanel();
		}

		final TokenInfo i = new TokenInfo(tokenUrl);

		if (i.getToken().equals(lastToken)) {
			GWT.log("Ignoring history item: " + lastToken);
			return;			
		} else if (user == null) {
			GWT.log("No user. Logging in");
			lastToken = null;
			showLogin();
			return;
		} else if (i.getToken().isEmpty()) {
			GWT.log("Empty history item with session. Forwarding to: empty token");
			cp.removeAll();
			content = new MainMenuPanel();
			cp.add(content);
			centerContainer.layout();
			Window.setTitle(title);
			lastToken = null;
			return;
		} else if (i.getToken().equals(SHARED_PANEL)) {
			showSharedPanel();
			return;
		} else if (i.getToken().equals(TAG_VIEW)) {
			showCentrakTestPanel();
			return;
		} else if (Arrays.asList(TAG_CHECKOUT_PANEL, TAG_STAFF_PANEL, TAG_SURGERY_PANEL, TAG_LOCATION_PANEL).contains(i.getToken())) {
			Multitone.svc.getSetting("surgery.tagEnabled", new AsyncCallback<String>() {
				
				@Override
				public void onSuccess(String result) {
					boolean tagEnabled = "true".equals(result);
					if (i.getToken().equals(TAG_CHECKOUT_PANEL)) {
						content = new CentrakSimplePanel(TagAssociationPanelTypes.CHECKOUT, tagEnabled); 
						cp.removeAll();
						cp.add(content);
						centerContainer.layout();
						return;
					} else if (i.getToken().equals(TAG_STAFF_PANEL)) {
						content = new CentrakSimplePanel(TagAssociationPanelTypes.STAFF, tagEnabled); 
						cp.removeAll();
						cp.add(content);
						centerContainer.layout();
						return;
					} else if (i.getToken().equals(TAG_SURGERY_PANEL)) {
						content = new CentrakSimplePanel(TagAssociationPanelTypes.SURGERY, tagEnabled); 
						cp.removeAll();
						cp.add(content);
						centerContainer.layout();
						return;
					} else if (i.getToken().equals(TAG_LOCATION_PANEL)) {
						content = new CentrakSimplePanel2(tagEnabled); 
						cp.removeAll();
						cp.add(content);
						centerContainer.layout();
						return;
					}
				}
				
				@Override
				public void onFailure(Throwable caught) {
					Tools.handleException("Falha ao obter configurações", caught);
				}
			});
			return;
		}

		final MainMenuOptions o = MainMenuOptions.fromHistoryToken(i.getToken());
		if (o == null || !o.isAllowed(user.getUserRights())) {
			History.newItem("");
			return;
		}

		switch (o) {
		case SETUP:
			if (content instanceof SetupPanel) return;
			content = new SetupPanel();
			break;		
		case EVENTS:
			if (content instanceof EventMonitorGrid) return;
			// FIXME: UGLY AND DIRTY!
			Multitone.svc.getSettings(new AsyncCallback<BaseModel>() {
				@Override
				public void onFailure(Throwable caught) {
					Tools.handleException("Falha ao obter configurações", caught);
				}

				@Override
				public void onSuccess(BaseModel result) {
					GWT.log(result.get("events.showBottomPanel") + "");
					GWT.log(result.get("events.showAlarms") + "");
					boolean showBottomPanel = Boolean.TRUE.equals(result.get("events.showBottomPanel"));
					boolean showAlarms = Boolean.TRUE.equals(result.get("events.showAlarms"));
					content = new EventMonitorGrid(showBottomPanel, showAlarms);
					lastToken = i.getToken();
					replaceContent(content);

					Window.setTitle(title + " - " + o.title);

					GWT.log("NEW CONTENT: " + content.getClass().getName());
				}
			});
			return;
		case TRANSPORT:
			if (content instanceof TransportPanel) return;
			content = new TransportPanel();
			break;
		case SURGERY:
			if (i.getToken().equals(o.historyToken)) {
				content = new SurgeryMenu();
			} else {
				SurgeryMenuOptions imo = SurgeryMenuOptions.fromHistoryToken(i.getToken());
				if (imo == null) {
					return;
				}
				switch (imo) {
				case COMPANION:
					if (content instanceof CompanionMonitorPanel) return;
					content = new CompanionMonitorPanel();
					break;
				case SURGEONS:
					if (content instanceof SurgeonsMonitorPanel) return;
					content = new SurgeonsMonitorPanel();
					break;
				case MONITOR:
					if (content instanceof SurgeryMonitorPanel) return;
					content = new SurgeryMonitorPanel();
					break;
				case OPERATION:
					if (content instanceof SurgeryMapControlPanel) return;
					content = new SurgeryMapControlPanel();
					break;
				case SETTINGS:
					if (content instanceof SurgerySettingsPanel) return;
					content = new SurgerySettingsPanel();
					break;					
				case SETUP:
					if (content instanceof SurgeryMapSetupPanel) return;
					content = new SurgeryMapSetupPanel();
					break;
				default:
					content = null;
					break;				
				}
			}
			break;
		case INTERFACES:
			if (i.getToken().equals(o.historyToken)) {
				content = new InterfacesMenu();
			} else {
				InterfacesMenuOptions imo = InterfacesMenuOptions.fromHistoryToken(i.getToken());
				if (imo == null) {
					return;
				}
				switch (imo) {
				case FREESWITCH:
					if (content instanceof FreeSwitchMenu) return;
					content = new FreeSwitchMenu();
					break;
				case HL7:
					if (content instanceof Hl7Menu) return;
					content = new Hl7Menu();
					break;
				case MV:
					if (content instanceof MvMenu) return;
					content = new MvMenu();
					break;
				case RAULAND_RTLS:
					if (content instanceof RaulandRtlsMenu) return;
					content = new RaulandRtlsMenu();
					break;
				case RAULAND_TAP:
					if (content instanceof RaulandTapMenu) return;
					content = new RaulandTapMenu();
					break;
				case RAULAND_MARQUEE:
					if (content instanceof RaulandMarqueeMenu) return;
					content = new RaulandMarqueeMenu();
					break;
				case RAULAND_SIP:
					if (content instanceof RaulandSipMenu) return;
					content = new RaulandSipMenu();
					break;
				case RFID:
					if (content instanceof RfidMenu) return;
					content = new RfidMenu();
					break;
				case SPECTRALINK:
					if (content instanceof SpectralinkMenu) return;
					content = new SpectralinkMenu();
					break;
				case MOBILE:
					if (content instanceof MobileMenu) return;
					content = new MobileMenu();
					break;					
				case PAGER:
					if (content instanceof PagerMenu) return;
					content = new PagerMenu();
					break;
				case YEALINK:
					if (content instanceof ConsolesMenu) return;
					content = new ConsolesMenu();
					break;
				case MARQUEE:
					if (content instanceof MarqueesMenu) return;
					content = new MarqueesMenu();
					break;
				case SMART_HOSPITALITY:
					if (content instanceof SmartHospitalityMenu) return;
					content = new SmartHospitalityMenu();
					break;
				case CENTRAK:
					if (content instanceof CentrakMenu) return;
					content = new CentrakMenu();
					break;
				case TASY:
					if (content instanceof TasyMenu) return;
					content = new TasyMenu();
					break;
				default:
					content = null;
					break;				
				}				
			}
			break;
		case ADMINISTRATION:
			if (content instanceof AdminMenu) return;
			content = new AdminMenu();
			break;
		case REPORTS:
			if (content instanceof ReportsMenu) return;
			content = new ReportsMenu();
			break;
		default:
			content = null;
			break;
		}							

		if (content == null) {
			History.newItem("");
			lastToken = null;
			return;
		}

		lastToken = i.getToken();
		replaceContent(content);

		Window.setTitle(title + " - " + o.title);

		GWT.log("NEW CONTENT: " + content.getClass().getName());
	}	

	private static void showWebAgentPanel() {
		Viewport vp = new Viewport();
		vp.addStyleName("custombg");
		vp.setLayout(new BorderLayout());

		WebAgentPanel webAgentPanel = new WebAgentPanel();
		vp.add(webAgentPanel, new BorderLayoutData(LayoutRegion.CENTER));

		RootPanel.get().clear();
		RootPanel.get().add(vp);
		vp.layout();
	}

	private static void showSharedPanel() {
		RootPanel.get().clear();
		RootPanel.get().add(new SharedPanel());		
	}


	private static void showCentrakTestPanel() {
		Viewport vp = new Viewport();
		vp.addStyleName("custombg");
		vp.setLayout(new BorderLayout());

		EventsPanel centrakTestPanel = new EventsPanel(false);
		vp.add(centrakTestPanel, new BorderLayoutData(LayoutRegion.CENTER));

		RootPanel.get().clear();
		RootPanel.get().add(vp);
		vp.layout();
	}
	
	private static void showWebAgent() {
		Viewport vp = new Viewport();
		vp.addStyleName("custombg");
		vp.setLayout(new BorderLayout());

		EventsPanel centrakTestPanel = new EventsPanel(false);
		vp.add(centrakTestPanel, new BorderLayoutData(LayoutRegion.CENTER));

		RootPanel.get().clear();
		RootPanel.get().add(vp);
		vp.layout();
	}

	public static void showEventDetails (int id, String taskName) {
		if ( !(content instanceof EventMonitorGrid)) return;		
		((EventMonitorGrid) content).showEventDetails(id, taskName);
	}

	public static void cancelEvent (int id) {
		if ( !(content instanceof EventMonitorGrid))
			return;		
		((EventMonitorGrid) content).cancelEvent(id);
	}	

	public static void showTransportDetails (int id) {
		if ( !(content instanceof TransportPanel))
			return;		
		((TransportPanel) content).showTransportDetails(id);
	}

	public static void cancelTransport (int id) {
		if ( !(content instanceof TransportPanel))
			return;		
		((TransportPanel) content).cancelTransport(id);
	}	

	public static void finishTransport (int id) {
		if ( !(content instanceof TransportPanel))
			return;		
		((TransportPanel) content).finishTransport(id);
	}	

	public static void allocateTransport (int id) {
		if ( !(content instanceof TransportPanel))
			return;		
		((TransportPanel) content).allocateTransport(id);
	}

	public static void reconfigureTransport (int id) {
		if ( !(content instanceof TransportPanel))
			return;		
		((TransportPanel) content).reconfigureTransport(id);
	}

	public static void playConsoleAudio (int id) {
		if ( !(content instanceof ConsolesMenu))
			return;		
		((ConsolesMenu) content).playConsoleAudio(id);
	}

	public static void editTask(int id) {
		if ( !(content instanceof SetupPanel))
			return;		
		((SetupPanel) content).editTask(id);
	}

	public static void updateRoomAgent(int roomId, int nr) {
		if ( !(content instanceof AbstractSurgeryMapPanel )) return;
		((AbstractSurgeryMapPanel) content).updateRoomAgent(roomId, nr==1);
	}

	public static void taskDetails(int id) {
		if ( !(content instanceof SurgeryMonitorPanel )) return;
		((SurgeryMonitorPanel) content).taskDetails(id);
	}
	
	public static void updateSurgeryReport() {
		if ( !(content instanceof SurgeryMapControlPanel)) return;
		((SurgeryMapControlPanel) content).updateSurgeryReport();
	}

	public static void manDownTaskDetails(int id) {
		if ( !(content instanceof SpectralinkMenu )) return;
		((SpectralinkMenu) content).manDownTaskDetails(id);
	}

	private static native void exportStaticMethods()
	/*-{
       $wnd.showEventDetails = $entry(@com.sh.multitone.client.Multitone::showEventDetails(ILjava/lang/String;));
       $wnd.cancelEvent = $entry(@com.sh.multitone.client.Multitone::cancelEvent(I));
       $wnd.showTransportDetails = $entry(@com.sh.multitone.client.Multitone::showTransportDetails(I));
       $wnd.cancelTransport = $entry(@com.sh.multitone.client.Multitone::cancelTransport(I));
       $wnd.finishTransport = $entry(@com.sh.multitone.client.Multitone::finishTransport(I));
       $wnd.allocateTransport = $entry(@com.sh.multitone.client.Multitone::allocateTransport(I));
       $wnd.reconfigureTransport = $entry(@com.sh.multitone.client.Multitone::reconfigureTransport(I));
       $wnd.playConsoleAudio = $entry(@com.sh.multitone.client.Multitone::playConsoleAudio(I));
       $wnd.editTask = $entry(@com.sh.multitone.client.Multitone::editTask(I));
       $wnd.updateRoomAgent = $entry(@com.sh.multitone.client.Multitone::updateRoomAgent(II));
       $wnd.taskDetails = $entry(@com.sh.multitone.client.Multitone::taskDetails(I));
       $wnd.updateSurgeryReport = $entry(@com.sh.multitone.client.Multitone::updateSurgeryReport());
       $wnd.manDownTaskDetails = $entry(@com.sh.multitone.client.Multitone::manDownTaskDetails(I));
    }-*/;

	public static void replaceContent(Widget content) {
		cp.removeAll();
		cp.add(content);
		centerContainer.layout();
	}

}
