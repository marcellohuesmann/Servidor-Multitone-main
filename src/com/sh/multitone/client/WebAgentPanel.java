package com.sh.multitone.client;

import java.util.ArrayList;
import java.util.List;

import com.extjs.gxt.ui.client.Style.ButtonScale;
import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.event.BaseEvent;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.util.Margins;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.Html;
import com.extjs.gxt.ui.client.widget.LayoutContainer;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.layout.BoxLayout.BoxLayoutPack;
import com.extjs.gxt.ui.client.widget.layout.CenterLayout;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.extjs.gxt.ui.client.widget.layout.VBoxLayout;
import com.extjs.gxt.ui.client.widget.layout.VBoxLayout.VBoxLayoutAlign;
import com.extjs.gxt.ui.client.widget.layout.VBoxLayoutData;
import com.google.gwt.user.client.Timer;
import com.google.gwt.user.client.Window;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.shared.Bed;
import com.sh.multitone.shared.EventType;

public class WebAgentPanel extends ContentPanel {
	interface PanelUpdatable {
		void refresh();
	}
	
	private class MenuPanel extends LayoutContainer implements PanelUpdatable {
		List<Button> buttons = new ArrayList<Button>();
		MenuPanel(List<BaseModel> events, SelectionListener<ButtonEvent> listener) {
			VBoxLayout layout = new VBoxLayout();
			layout.setPack(BoxLayoutPack.CENTER);
			layout.setVBoxLayoutAlign(VBoxLayoutAlign.STRETCH);
			setLayout(layout);
			
			VBoxLayoutData ld = new VBoxLayoutData(new Margins(10));
			Html title = new Html("SELECIONE UM CÓDIGO");
			title.setStyleName("wa-menu-title");
			add(title, ld);
			
			for (final BaseModel m : events) {
				Button b = new Button();
				b.setStyleName("wa-button");
				b.setScale(ButtonScale.LARGE);
				b.setHeight(80);
				b.setWidth(10);
				b.setData("event", m);
				b.addSelectionListener(listener);
				buttons.add(b);				
				ld = new VBoxLayoutData(new Margins(10, 20, 10, 10));
				add(b, ld);
			}
			
			refresh();			
		}
		
		@Override
		public void refresh() {
			for (Button b : buttons) {
				BaseModel m = b.getData("event");
				final Bed bed = m.get("bed");
				String location = bed.getWing() + "<br>" + bed.getRoom();
				if (bed.getBeds() > 1) location += "-" + bed.getBed();
				
				final EventType eventType = m.get("event_type"); 
				final String eventData = m.get("t0_event_data");
				long reftime = m.get("reftime");
				long t0 = m.get("t0");
				long elapsed = ((reftime-t0) / 1000) + counter;
				b.setHtml("<b>" + eventType.getEventType() + "</b><br>" +
						"<b>" + eventData + "</b><br" +
						location + "<br>" + 
						Tools.formatElapsedTime(elapsed));
			}

		}
	}
	
	private class EventPanel extends LayoutContainer implements PanelUpdatable {
		BaseModel m;
		Html eventLocation;
		EventPanel(final BaseModel m) {
			VBoxLayout layout = new VBoxLayout();
			layout.setPack(BoxLayoutPack.CENTER);
			layout.setVBoxLayoutAlign(VBoxLayoutAlign.STRETCH);
			setLayout(layout);
			
			this.m = m;
			final EventType eventType = m.get("event_type"); 
			Html eventLabel = new Html(eventType.getEventType());
			eventLabel.setStyleName("wa-event-title");
			
			VBoxLayoutData ld = new VBoxLayoutData(new Margins(10));
			add(eventLabel, ld);

			Html eventData = new Html((String) m.get("t0_event_data"));
			eventData.setStyleName("wa-event-data");
			add(eventData);
			
			eventLocation = new Html();
			eventLocation.setStyleName("wa-event-location");
			add(eventLocation, ld);
			
			ld = new VBoxLayoutData(new Margins(10, 20, 10, 10));
			final Button button1 = new Button();
			button1.setStyleName("wa-button");
			button1.setScale(ButtonScale.LARGE);
			add(button1, ld);
			final Button button2 = new Button();
			button2.setScale(ButtonScale.LARGE);
			button2.setStyleName("wa-button");
			add(button2, ld);
			
			if (m.get("t1") == null) {
				button1.setHtml("ACEITAR");
				button2.setHtml("REJEITAR");
			} else {
				button1.setHtml("INICIAR");
				button2.setHtml("FINALIZAR");
				
				button1.setEnabled(m.get("t2") == null);
			}
			
			SelectionListener<ButtonEvent> listener = new SelectionListener<ButtonEvent>() {
				@Override
				public void componentSelected(final ButtonEvent ce) {
					int eventId = m.get("id_event");
					String bl = ce.getButton().getHtml();
					final String command;
					final String success;
					if (bl.equals("ACEITAR")) {
						command = "ACCEPT";
						success = "CÓDIGO ACEITO COM SUCESSO";
					} else if (bl.equals("REJEITAR")) {
						command = "REJECT";
						success = "CÓDIGO REJEITADO COM SUCESSO";
					} else if (bl.equals("INICIAR")) {
						command = "START";
						success = "CÓDIGO INICIADO COM SUCESSO";
					} else {
						command = "FINISH";
						success = "CÓDIGO FINALIZADO COM SUCESSO";
					}
					
					ce.getButton().setEnabled(false);
					
					Multitone.svc.updateWebAgent(extension, eventId, command, new AsyncCallback<Void>() {

						@Override
						public void onFailure(Throwable caught) {
							remove(button1);
							remove(button2);
							Html error = new Html(caught.getMessage());
							error.setStyleName("wa-error");
							VBoxLayoutData ld = new VBoxLayoutData(new Margins(10));
							add(error, ld);
							layout();
							Timer reload = new Timer() {								
								@Override
								public void run() {
									Window.Location.reload();
								}
							};
							reload.schedule(5000);
						}

						@Override
						public void onSuccess(Void result) {
							remove(button1);
							remove(button2);
							Html msg = new Html(success);
							msg.setStyleName("wa-success");
							VBoxLayoutData ld = new VBoxLayoutData(new Margins(10));
							add(msg, ld);
							layout();
							Timer reload = new Timer() {								
								@Override
								public void run() {
									Window.Location.reload();
								}
							};
							reload.schedule(5000);
						}
					});
				}
			};
			button1.addSelectionListener(listener);
			button2.addSelectionListener(listener);
			
			refresh();
		}
		
		@Override
		public void refresh() {
			final Bed bed = m.get("bed");
			String location = bed.getWing() + "<br>" + bed.getRoom();
			if (bed.getBeds() > 1) location += ":" + bed.getBed();

			long reftime = m.get("reftime");
			long t0 = m.get("t0");
			long elapsed = ((reftime-t0) / 1000) + counter;
			eventLocation.setHtml(location + "<br>" + 
					Tools.formatElapsedTime(elapsed));
		}
	}
	
	private Timer timer = null;
	private int counter = 0;
	private String extension = null;
	private LayoutContainer content = null;
	
	public WebAgentPanel() {
		setBodyBorder(false);
		setBorders(false);
		setHeaderVisible(false);
		addStyleName("wa-panel");
		
		final TokenInfo i = new TokenInfo(Window.Location.getHref());
		extension = i.getArgs().get("extension");
		if (extension == null) {
			setLayout(new CenterLayout());
			Html error = new Html("RAMAL NÃO IDENTIFICADO");
			error.setStyleName("wa-no-extension");
			add(error);
			return;
		}
		
		Multitone.svc.getWebAgentEvents(extension, new AsyncCallback<List<BaseModel>>() {
			@Override
			public void onFailure(Throwable caught) {
				setLayout(new CenterLayout());
				Html error = new Html(caught.getMessage());
				error.setStyleName("wa-fatal-error");
				add(error);
				layout();
			}

			@Override
			public void onSuccess(List<BaseModel> result) {
				if (result.size() == 0) {
					setLayout(new CenterLayout());
					Html error = new Html("NÃO EXISTEM CÓDIGOS ASSOCIADOS A ESTE RAMAL");
					error.setStyleName("wa-no-events");
					add(error);
					layout();
				} else if (result.size() == 1) {
					setLayout(new FitLayout());
					content = new EventPanel(result.get(0));
					add(content);
					layout();
				} else {
					SelectionListener<ButtonEvent> listener = new SelectionListener<ButtonEvent>() {						
						@Override
						public void componentSelected(ButtonEvent ce) {
							setLayout(new FitLayout());
							Button b = ce.getButton();
							BaseModel m = b.getData("event");
							removeAll();
							content = new EventPanel(m);
							add(content);
							layout();
						}
					};
					setLayout(new FitLayout());
					content = new MenuPanel(result, listener);
					add(content);
					layout();
				}
				
				if (content != null) {
					timer = new Timer() {						
						@Override
						public void run() {
							counter++;
							((PanelUpdatable) content).refresh();
							layout();
						}
					};
					timer.scheduleRepeating(1000);
					
					addListener(Events.Detach, new Listener<BaseEvent>() {
						@Override
						public void handleEvent(BaseEvent be) {
							if (timer != null) {
								timer.cancel();
								timer = null;
							}
						}
					});
				}
			}
		});
	}
	
}
