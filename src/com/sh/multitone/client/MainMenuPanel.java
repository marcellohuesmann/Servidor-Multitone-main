package com.sh.multitone.client;

import com.extjs.gxt.ui.client.widget.Composite;
import com.extjs.gxt.ui.client.widget.LayoutContainer;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.google.gwt.core.client.GWT;
import com.google.gwt.event.dom.client.ClickEvent;
import com.google.gwt.event.dom.client.ClickHandler;
import com.google.gwt.resources.client.ClientBundle;
import com.google.gwt.resources.client.ImageResource;
import com.google.gwt.user.client.History;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.Image;
import com.sh.multitone.shared.User.UserRights;

public class MainMenuPanel extends Composite {
	public interface Images extends ClientBundle {
		@Source("images/menu-admin.png")
		ImageResource adminMenu();
		@Source("images/menu-events.png")
		ImageResource eventsMenu();
		@Source("images/menu-ifaces.png")
		ImageResource interfacesMenu();
		@Source("images/menu-reports.png")
		ImageResource reportsMenu();
		@Source("images/menu-setup.png")
		ImageResource setupMenu();
		@Source("images/menu-transport.png")
		ImageResource transportMenu();
		@Source("images/menu-surgery.png")
		ImageResource surgeryMenu();		
	}

	private static Images images = (Images) GWT.create(Images.class);
	
	public enum MainMenuOptions {
		INTERFACES("interfaces", "Interfaces", images.interfacesMenu()),
		SETUP("setup", "Configurações", images.setupMenu()),
		EVENTS("events", "Eventos", images.eventsMenu()),
		TRANSPORT("transport", "Transporte", images.transportMenu()),
		SURGERY("surgery", "Centro Cirúrgico", images.surgeryMenu()),
		REPORTS("reports", "Relatórios", images.reportsMenu()),
		ADMINISTRATION("administration", "Administração", images.adminMenu());		
		public final String historyToken;
		public final String title;
		public final ImageResource img;
		private MainMenuOptions(String historyToken, String title, ImageResource img) {
			this.historyToken = historyToken;
			this.title = title;
			this.img = img;
		}
		public boolean isAllowed(UserRights rights) {
			switch (this) {
			case SETUP:
				return rights == UserRights.ADMIN || rights == UserRights.ANALISTA || rights == UserRights.SUPERVISOR || rights == UserRights.AUXILIAR;
			case EVENTS:
				return rights == UserRights.ADMIN || rights == UserRights.ANALISTA || rights == UserRights.GESTOR || rights == UserRights.SUPERVISOR;
			case TRANSPORT:
				return Multitone.session.hasHandset() && 
						(rights == UserRights.ADMIN || rights == UserRights.TRANSPORT || rights == UserRights.TRANSPORT_REQ || rights == UserRights.SUPERVISOR || rights == UserRights.GESTOR);
			case INTERFACES:
				return (Multitone.session.isSmartHospitality() ||
						Multitone.session.isFreeswitch() || 
						Multitone.session.isHl7() ||
						Multitone.session.isMv() ||
						Multitone.session.isRaulandRtls() ||
						Multitone.session.isRaulandTap() ||
						Multitone.session.isRaulandMarquee() ||
						Multitone.session.isRaulandSip() ||
						Multitone.session.isRfid() ||
						Multitone.session.hasHandset() ||
						Multitone.session.isTapTransmitter() ||
						Multitone.session.isCentrak() ||
						Multitone.session.isTasy())
						&&
						(rights == UserRights.ADMIN || rights == UserRights.SUPERVISOR);
			case REPORTS:
				return rights != UserRights.TRANSPORT_REQ && rights != UserRights.AUXILIAR && rights != UserRights.PAINEL;
			case ADMINISTRATION:
				return rights == UserRights.ADMIN;
			case SURGERY:
				return Multitone.session.isSurgicalCenter() && (rights == UserRights.ADMIN || rights == UserRights.GESTOR || rights == UserRights.PAINEL);
			default:
				return false;
			}
		}
		
		public static MainMenuOptions fromHistoryToken(String token) {
			for (MainMenuOptions o : MainMenuOptions.values()) {
				if (token.matches("^" + o.historyToken + "(\\-.+)?")) { 
					return o;
				}
			}
			return null;
		}		
	}
	
	public MainMenuPanel() {		
		FlowPanel hp = new FlowPanel();
		hp.setStyleName("panel-menu");
		
		for (final MainMenuOptions o  :MainMenuOptions.values()) {
			if (!o.isAllowed(Multitone.user.getUserRights())) {
				continue;
			}			
			final Image img = new Image(o.img);
			img.setTitle(o.title);
			img.addClickHandler(new ClickHandler() {				
				@Override
				public void onClick(ClickEvent event) {
					History.newItem(o.historyToken);
				}
			});
			hp.add(img);
		}		
						
		FlowPanel outer = new FlowPanel();
		outer.setStyleName("panel-menu-outer");
		outer.add(hp);
		
		LayoutContainer lc = new LayoutContainer(new FitLayout());
		lc.add(outer);
		
		initComponent(lc);
	}
}
