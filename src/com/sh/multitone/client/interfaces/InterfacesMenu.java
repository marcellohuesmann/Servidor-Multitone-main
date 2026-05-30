package com.sh.multitone.client.interfaces;

import com.extjs.gxt.ui.client.event.IconButtonEvent;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.LayoutContainer;
import com.extjs.gxt.ui.client.widget.button.ToolButton;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.google.gwt.core.client.GWT;
import com.google.gwt.event.dom.client.ClickEvent;
import com.google.gwt.event.dom.client.ClickHandler;
import com.google.gwt.resources.client.ClientBundle;
import com.google.gwt.resources.client.ImageResource;
import com.google.gwt.user.client.History;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.Image;
import com.sh.multitone.client.MainMenuPanel.MainMenuOptions;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.shared.User.UserRights;

public class InterfacesMenu extends ContentPanel {
	public interface Images extends ClientBundle {
		@Source("images/iface-freeswitch.png")
		ImageResource freeSwitchMenu();
		@Source("images/iface-console.png")
		ImageResource consoleMenu();
		@Source("images/iface-hl7.png")
		ImageResource hl7Menu();
		@Source("images/iface-mv.png")
		ImageResource mvMenu();
		@Source("images/iface-pager.png")
		ImageResource pagerMenu();
		@Source("images/iface-rauland-rtls.png")
		ImageResource raulandRtlsMenu();
		@Source("images/iface-rauland.png")
		ImageResource raulandMenu();
		@Source("images/iface-rfid.png")
		ImageResource rfidMenu();
		@Source("images/iface-spectralink.png")
		ImageResource spectralinkMenu();		
		@Source("images/iface-marquees.png")
		ImageResource marqueesMenu();		
		@Source("images/iface-smart-hospitality.png")
		ImageResource smartHospitality();		
		@Source("images/general-menu-alarms.png")
		ImageResource alarmsMenu();		
		@Source("images/general-menu-connections.png")
		ImageResource connectionsMenu();		
		@Source("images/general-menu-settings.png")
		ImageResource settingsMenu();
		@Source("images/iface-centrak.png")
		ImageResource centrakMenu();
		@Source("images/iface-tasy.png")
		ImageResource tasyMenu();
		@Source("images/iface-mobile.png")
		ImageResource mobileMenu();
	}
	
	public static Images images = (Images) GWT.create(Images.class);
	public enum InterfacesMenuOptions {
		RAULAND_TAP("rauland_tap", "Rauland TAP", images.raulandMenu()),
		RAULAND_MARQUEE("rauland_mc", "Rauland Marquee", images.raulandMenu()),
		RAULAND_SIP("rauland_sip", "Rauland SIP", images.raulandMenu()),
		RAULAND_RTLS("rauland_rtls", "Rauland RTLS", images.raulandRtlsMenu()),
		RFID("rfid", "Leitores RFID", images.rfidMenu()),
		SPECTRALINK("spectralink", "Spectralink", images.spectralinkMenu()),
		PAGER("transmitter", "Transmissor TAP", images.pagerMenu()),
		FREESWITCH("freeswitch", "FreeSWITCH", images.freeSwitchMenu()),
		YEALINK("consoles", "Consoles", images.consoleMenu()),
		MARQUEE("marquees", "Painéis LCD", images.marqueesMenu()),
		MV("mv", "MV", images.mvMenu()),
		SMART_HOSPITALITY("smart_hospitality", "Smart Hospitality", images.smartHospitality()),
		HL7("hl7", "HL7", images.hl7Menu()),
		CENTRAK("centrak", "Centrak", images.centrakMenu()),
		TASY("tasy", "Tasy", images.tasyMenu()),
		MOBILE("mobile", "Mobile", images.mobileMenu());
		public final String historyToken;
		public final String title;
		public final ImageResource img;
		private InterfacesMenuOptions(String historyToken, String title, ImageResource img) {
			this.historyToken = historyToken;
			this.title = title;
			this.img = img;
		}
		public boolean isAllowed(UserRights rights) {
			switch (this) {
			case FREESWITCH:
				return Multitone.session.isFreeswitch() && (rights == UserRights.ADMIN || rights == UserRights.SUPERVISOR);
			case YEALINK:
				return Multitone.session.isYealink() && (rights == UserRights.ADMIN || rights == UserRights.SUPERVISOR);
			case MV:
				return Multitone.session.isMv() && (rights == UserRights.ADMIN);
			case PAGER:
				return Multitone.session.isTapTransmitter() && (rights == UserRights.ADMIN || rights == UserRights.SUPERVISOR);
			case RAULAND_RTLS:
				return Multitone.session.isRaulandRtls() && (rights == UserRights.ADMIN || rights == UserRights.SUPERVISOR || rights == UserRights.AUXILIAR);
			case RAULAND_MARQUEE:
				return Multitone.session.isRaulandMarquee() && (rights == UserRights.ADMIN || rights == UserRights.SUPERVISOR || rights == UserRights.AUXILIAR);
			case RAULAND_TAP:
				return Multitone.session.isRaulandTap() && (rights == UserRights.ADMIN || rights == UserRights.SUPERVISOR || rights == UserRights.AUXILIAR);
			case RAULAND_SIP:
				return Multitone.session.isRaulandSip() && (rights == UserRights.ADMIN || rights == UserRights.SUPERVISOR || rights == UserRights.AUXILIAR);
			case RFID:
				return Multitone.session.isRfid() && (rights == UserRights.ADMIN || rights == UserRights.SUPERVISOR || rights == UserRights.AUXILIAR);
			case SPECTRALINK:
				return Multitone.session.isSpectralink() && (rights == UserRights.ADMIN || rights == UserRights.SUPERVISOR);
			case HL7:
				return Multitone.session.isHl7() && (rights == UserRights.ADMIN || rights == UserRights.SUPERVISOR);
			case MARQUEE:
				return Multitone.session.isMarquee() && (rights == UserRights.ADMIN || rights == UserRights.SUPERVISOR);
			case SMART_HOSPITALITY:
				return Multitone.session.isSmartHospitality() && (rights == UserRights.ADMIN || rights == UserRights.SUPERVISOR);
			case CENTRAK:
				return Multitone.session.isCentrak() && (rights == UserRights.ADMIN || rights == UserRights.SUPERVISOR);
			case TASY:
				return Multitone.session.isTasy() && (rights == UserRights.ADMIN || rights == UserRights.SUPERVISOR);
			case MOBILE:
				return Multitone.session.isMobile() && (rights == UserRights.ADMIN || rights == UserRights.SUPERVISOR);
			default:
				return false;
			}
		}		
		public static InterfacesMenuOptions fromHistoryToken(String token) {
			for (InterfacesMenuOptions o : InterfacesMenuOptions.values()) {
				if (token.matches("^" + MainMenuOptions.INTERFACES.historyToken + "\\-" + o.historyToken + "(\\-.+)?")) {
					return o.isAllowed(Multitone.user.getUserRights()) ? o : null;
				}
			}
			return null;
		}
	}
	
	public InterfacesMenu() {
		setHeadingText(MainMenuOptions.INTERFACES.title);
		setLayout(new FitLayout());

		getHeader().addTool( new ToolButton("x-tool-close", new SelectionListener<IconButtonEvent>() {  
			@Override  
			public void componentSelected(IconButtonEvent ce) {
				History.newItem("");
			}  
		}));

		FlowPanel hp = new FlowPanel();
		hp.setStyleName("panel-menu");
		
		for (final InterfacesMenuOptions o : InterfacesMenuOptions.values()) {
			if (!o.isAllowed(Multitone.user.getUserRights())) {
				continue;
			}			
			final Image img = new Image(o.img);
			img.setTitle(o.title);
			img.addClickHandler(new ClickHandler() {				
				@Override
				public void onClick(ClickEvent event) {
					History.newItem(MainMenuOptions.INTERFACES.historyToken + "-" + o.historyToken);
				}
			});
			hp.add(img);
		}		
						
		FlowPanel outer = new FlowPanel();
		outer.setStyleName("panel-menu-outer");
		outer.add(hp);
		
		LayoutContainer lc = new LayoutContainer(new FitLayout());
		lc.add(outer);
		
		FlowPanel container = new FlowPanel();
		container.add(hp);
		add(container);
	}
}
