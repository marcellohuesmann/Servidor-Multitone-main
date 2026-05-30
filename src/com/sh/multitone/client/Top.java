package com.sh.multitone.client;

import java.util.Map;

import com.extjs.gxt.ui.client.event.BaseEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.MessageBoxEvent;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.Html;
import com.extjs.gxt.ui.client.widget.MessageBox;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.google.gwt.event.dom.client.ClickEvent;
import com.google.gwt.event.dom.client.ClickHandler;
import com.google.gwt.user.client.ui.Anchor;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.HTMLPanel;
import com.sh.multitone.shared.User;

public class Top extends ContentPanel {

	public static Map<String,String> tokens;

	public Top() {
		setHeaderVisible(false);
		setBorders(true);
		setBodyBorder(true);
		setFrame(true);
		setLayout(new FitLayout());
		
		FlowPanel h = new FlowPanel();
		h.setStyleName("topo");
		//logo-small.png
		Html logo = new Html("<img class=\"topoLogo\" src=\"logo/" + Multitone.getLogo() + "\">");
		h.add(logo);

		FlowPanel outerCenter = new FlowPanel();
		outerCenter.setStyleName("outer-center");
		FlowPanel innerCenter = new FlowPanel();
		innerCenter.setStyleName("inner-center");
		Html title = new Html(Multitone.getTitle() + " :: " + Multitone.getWindowTitle());
		title.setStyleName("title");
		innerCenter.add(title);
		outerCenter.add(innerCenter);
		h.add(outerCenter);

		User user = Multitone.user;
		String htmlPerfil = "";
		if (user != null) {
			htmlPerfil = 				
					"<p>" + 
					"<span>" + user.getName() + "</span><br>" + 
					"<div id=\"changePwd\"></div>&nbsp;|&nbsp;<div id=\"logout\"></div>" + 
					"</p>";
		}		
		HTMLPanel profile = new HTMLPanel(htmlPerfil);
		profile.setStyleName("topoPerfil");

		Anchor lnkChangePwd = new Anchor("Alterar senha");		
		profile.addAndReplaceElement(lnkChangePwd, "changePwd");
		lnkChangePwd.addClickHandler(new ClickHandler() {			
			@Override
			public void onClick(ClickEvent event) {
				final ChangePasswordDialog a = new ChangePasswordDialog();
				a.show();
				a.addListener(Events.Hide, new Listener<BaseEvent>() {
					@Override
					public void handleEvent(BaseEvent be) {
						if (a.getChanged()) {
							MessageBox.info("Senha alterada", "Faça um novo login", new Listener<MessageBoxEvent>() {

								@Override
								public void handleEvent(MessageBoxEvent be) {
									Multitone.logout();
								}
							});
						}
					}
				});
			}
		});
		
		Anchor lnkLogout = new Anchor("Sair");
		profile.addAndReplaceElement(lnkLogout, "logout");
		lnkLogout.addClickHandler(new ClickHandler() {			
			@Override
			public void onClick(ClickEvent event) {
				Multitone.logout();
			}
		});
		h.add(profile);
		
		add(h);		
	}	
	
}