package com.sh.multitone.client.surgery;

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

public class SurgeryMenu extends ContentPanel {
	public interface Images extends ClientBundle {
		@Source("images/companion-monitor.png")
		ImageResource companionMenu();
		@Source("images/surgeons-monitor.png")
		ImageResource surgeonsMenu();
		@Source("images/surgery-monitor.png")
		ImageResource monitorMenu();
		@Source("images/surgery-map-setup.png")
		ImageResource mapSetupMenu();
		@Source("images/surgery-map-oper.png")
		ImageResource mapOperationMenu();
		@Source("images/general-menu-settings.png")
		ImageResource settingsMenu();
	}
	
	public static Images images = (Images) GWT.create(Images.class);
	public enum SurgeryMenuOptions {
		COMPANION("companion_panel", "Pacientes em Procedimento Cirúrgico", images.companionMenu()),
		SURGEONS("surgeons_panel", "Painel médicos", images.surgeonsMenu()),
		MONITOR("monitor", "Monitoramento", images.monitorMenu()),
		SETUP("setup","Mapa de Cirurgias - Configuração", images.mapSetupMenu()),
		OPERATION("control","Mapa de Cirurgias - Operação", images.mapOperationMenu()),
		SETTINGS("settings","Configurações", images.settingsMenu());
		public final String historyToken;
		public final String title;
		public final ImageResource img;
		SurgeryMenuOptions(String historyToken, String desc, ImageResource icon) {this.historyToken = historyToken; this.title = desc; this.img = icon;}
		public boolean isAllowed(UserRights rights) {
			if (!Multitone.session.isSurgicalCenter()) return false;
			switch (this) {
			case COMPANION:
			case SURGEONS:
				return rights == UserRights.ADMIN || rights == UserRights.GESTOR || rights == UserRights.PAINEL;
			case MONITOR:
			case SETUP:
			case OPERATION:			 
				return rights == UserRights.ADMIN || rights == UserRights.GESTOR;
			default:
				return rights == UserRights.ADMIN;			
			}
		}
		
		public static SurgeryMenuOptions fromHistoryToken(String token) {
			for (SurgeryMenuOptions o : SurgeryMenuOptions.values()) {
				if (token.matches("^" + MainMenuOptions.SURGERY.historyToken +
						"\\-" + o.historyToken + "$")) { 
					return o.isAllowed(Multitone.user.getUserRights()) ? o : null;
				}
			}
			return null;
		}		
	}

	public SurgeryMenu() {
		setHeadingHtml(MainMenuOptions.SURGERY.title);
		setLayout(new FitLayout());
		
		getHeader().addTool( new ToolButton("x-tool-close", new SelectionListener<IconButtonEvent>() {  
			@Override  
			public void componentSelected(IconButtonEvent ce) {
				History.newItem("");
			}  
		}));

		FlowPanel hp = new FlowPanel();
		hp.setStyleName("panel-menu");

		for (final SurgeryMenuOptions o : SurgeryMenuOptions.values()) {
			if (!o.isAllowed(Multitone.user.getUserRights())) {
				continue;
			}			
			final Image img = new Image(o.img);
			img.setTitle(o.title);
			img.addClickHandler(new ClickHandler() {				
				@Override
				public void onClick(ClickEvent event) {
					History.newItem(MainMenuOptions.SURGERY.historyToken + "-" + o.historyToken);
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
