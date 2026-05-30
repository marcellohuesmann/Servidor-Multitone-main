package com.sh.multitone.client.admin;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.Style.Scroll;
import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.LayoutContainer;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.extjs.gxt.ui.client.widget.toolbar.ToolBar;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;

public class GeneralSettingsPanel extends ContentPanel {
	private BaseModel settings;
	private DefaultLocationForm location;
	private ApiForm api;
	private InterfacesForm ifaces;
	private GraphPerformanceForm graph;
	private SharedPanelForm sp;
	private TransportForm transport;
	private EventsForm events;
	private ScriptsForm scripts;
	
	public GeneralSettingsPanel() {
		setHeaderVisible(false);
		setLayout(new FitLayout());
		setScrollMode(Scroll.AUTOY);
		Multitone.svc.getSettings(new AsyncCallback<BaseModel>() {			
			@Override
			public void onSuccess(BaseModel result) {
				settings = result;
				LayoutContainer lc = new LayoutContainer();
				lc.add(location = new DefaultLocationForm(result));
				lc.add(api = new ApiForm(result));
				lc.add(scripts = new ScriptsForm(result));
				if (Multitone.session.isRaulandTap()
						|| Multitone.session.isRaulandMarquee()
						|| Multitone.session.isTapTransmitter()) {
					lc.add(ifaces = new InterfacesForm(result));
				}
				lc.add(graph = new GraphPerformanceForm(result));
				lc.add(sp = new SharedPanelForm(result));
				if (Multitone.session.hasHandset()) {
					lc.add(transport = new TransportForm(result));
				}
				lc.add(events = new EventsForm(result));
				add(lc);
				layout();
			}
			
			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Falha ao obter configurações", caught);
			}
		});
		
		Button btnSave = new Button("Salvar configurações", new SelectionListener<ButtonEvent>() {			
			@Override
			public void componentSelected(final ButtonEvent ce) {
				if (!(location.isValid() && api.isValid() && graph.isValid()) && sp.isValid()) {
					return;
				}
				if (ifaces != null && !ifaces.isValid()) return;
				if (transport != null && !transport.isValid()) return;
				if (events != null && !events.isValid()) return;
				if (scripts != null && !scripts.isValid()) return;
				
				ce.getButton().setEnabled(false);

				Multitone.svc.setSettings(settings, new AsyncCallback<Void>() {			
					@Override
					public void onSuccess(Void result) {
						ce.getButton().setEnabled(true);
					}
					
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Falha ao salvar configurações", caught);
						ce.getButton().setEnabled(true);
					}
				});
				
			}
		});	
		ToolBar bar = new ToolBar();
		bar.setAlignment(HorizontalAlignment.CENTER);
		bar.add(btnSave);
		setBottomComponent(bar);
		
	}
}