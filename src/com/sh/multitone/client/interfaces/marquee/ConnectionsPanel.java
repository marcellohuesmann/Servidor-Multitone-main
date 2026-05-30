package com.sh.multitone.client.interfaces.marquee;

import java.util.ArrayList;
import java.util.List;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.Style.LayoutRegion;
import com.extjs.gxt.ui.client.Style.Scroll;
import com.extjs.gxt.ui.client.core.XTemplate;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.ComponentEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.MessageBoxEvent;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.util.Util;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.LayoutContainer;
import com.extjs.gxt.ui.client.widget.MessageBox;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.layout.BorderLayout;
import com.extjs.gxt.ui.client.widget.layout.BorderLayoutData;
import com.extjs.gxt.ui.client.widget.toolbar.ToolBar;
import com.google.gwt.core.client.Scheduler.ScheduledCommand;
import com.google.gwt.core.shared.GWT;
import com.google.gwt.user.client.Timer;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.KvmSelectionDialog;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.client.admin.CheckTreeDialog;
import com.sh.multitone.client.interfaces.AlarmsGrid;
import com.sh.multitone.shared.Alarm.AlarmTypes;
import com.sh.multitone.shared.FilterData;
import com.sh.multitone.shared.KeyValueModel;
import com.sh.multitone.shared.MarqueeInterface;
import com.sh.multitone.shared.SystemMonitor;
import com.sh.multitone.shared.TreeFolder;
import com.sh.multitone.shared.User.UserRights;

public class ConnectionsPanel extends ContentPanel {
	private ListStore<KeyValueModel> categoriesStore = new ListStore<KeyValueModel>();
	private TreeFolder locationsTree;
	
	private class MarqueeWidget extends ContentPanel {
		public MarqueeWidget(final MarqueeInterface marquee) {
			addStyleName("marquee-widget");
			setHeadingHtml(marquee.getName());
			if (Multitone.user.getIdUserRights().equals(UserRights.ADMIN.getId())) {
				ToolBar bar = new ToolBar();
				bar.setAlignment(HorizontalAlignment.CENTER);

				Button categories = new Button("Categorias", new SelectionListener<ButtonEvent>() {
					@Override
					public void componentSelected(ButtonEvent ce) {
						final KvmSelectionDialog d = new KvmSelectionDialog("Categorias de eventos", categoriesStore, marquee.getIdEventCategories());
						d.getButtonById(Dialog.OK).addSelectionListener(new SelectionListener<ButtonEvent>() {
							@Override
							public void componentSelected(ButtonEvent ce) {
								Multitone.svc.updateMarqueeCategories(marquee.getIdMarquee(), d.getSelection(), new AsyncCallback<Void>() {
									@Override
									public void onFailure(Throwable caught) {
										Tools.handleException("Falha ao atualizar categorias de eventos", caught);
									}

									@Override
									public void onSuccess(Void result) {
									}
								});
							}
						});
						d.show();
					}					
				});
				bar.add(categories);
				
				Button locations = new Button("Localidades", new SelectionListener<ButtonEvent>() {
					@Override
					public void componentSelected(ButtonEvent ce) {
						GWT.log(marquee.getIdLocations().size() + "");
						final CheckTreeDialog d = new CheckTreeDialog("Localidades", locationsTree, marquee.getIdLocations().isEmpty() ? null : marquee.getIdLocations(), false);
						d.getButtonById(Dialog.OK).addSelectionListener(new SelectionListener<ButtonEvent>() {
							@Override
							public void componentSelected(ButtonEvent ce) {
								Multitone.svc.updateMarqueeLocations(marquee.getIdMarquee(), d.getSelection(), new AsyncCallback<Void>() {
									@Override
									public void onFailure(Throwable caught) {
										Tools.handleException("Falha ao atualizar localidades", caught);
									}
									@Override
									public void onSuccess(Void arg0) {
									}
								});
							}
						});
						d.show();
					}					
				});
				bar.add(locations);
				
				Button edit = new Button("Alterar", new SelectionListener<ButtonEvent>() {						
					@Override
					public void componentSelected(ButtonEvent ce) {
						MarqueeInterfaceDialog dialog = new MarqueeInterfaceDialog(marquee, ports);
						dialog.show();
					}
				});
				bar.add(edit);
								
				Button delete = new Button("Excluir", new SelectionListener<ButtonEvent>() {
					@Override
					public void componentSelected(ButtonEvent ce) {
						MessageBox.confirm("Excluir marquee", "Confirma a exclusão do marquee selecionado?", new Listener<MessageBoxEvent>() {							
							@Override
							public void handleEvent(MessageBoxEvent be) {
								if (!be.getButtonClicked().getItemId().equals(Dialog.YES))
									return;
								Multitone.svc.deleteMarqueeInterface( marquee.getIdMarquee(), new AsyncCallback<Void>() {

									@Override
									public void onFailure(Throwable caught) {
										Tools.handleException("Excluir marquee", caught);
									}

									@Override
									public void onSuccess(Void result) {
									}
								});
							}
						});
					}
				});
				bar.add(delete);

				setBottomComponent(bar);
			}
			XTemplate tpl = XTemplate.create(getConnectedTemplate());  
			addText(tpl.applyTemplate(Util.getJsObject(marquee, 0))); 
			layout();			
		}
	}

	private Timer tmrTimer = null;
	private List<String> ports = new ArrayList<String>();
	
	public ConnectionsPanel() {

		setHeaderVisible(false);
		setLayout(new BorderLayout());

		final LayoutContainer lc = new LayoutContainer();

		final ContentPanel cp = new ContentPanel();
		cp.setHeaderVisible(false);
		cp.add(lc);
		cp.setScrollMode(Scroll.AUTO);
		
		if (Multitone.user.getIdUserRights().equals(UserRights.ADMIN.getId())) {
			ToolBar bar = new ToolBar();
			bar.setAlignment(HorizontalAlignment.CENTER);
			Button add = new Button("Nova conexão", new SelectionListener<ButtonEvent>() {						
				@Override
				public void componentSelected(ButtonEvent ce) {
					MarqueeInterfaceDialog dialog = new MarqueeInterfaceDialog(new MarqueeInterface(), ports);
					dialog.show();
				}
			});
			bar.add(add);
			cp.setTopComponent(bar);
		}		
		add(cp, new BorderLayoutData(LayoutRegion.CENTER));
		
		AlarmsGrid alarms = new AlarmsGrid(AlarmTypes.IFACE_CONSOLE);
		BorderLayoutData southData = new BorderLayoutData(LayoutRegion.SOUTH, 250);
		southData.setSplit(true);
		southData.setMaxSize(1920);
		add(alarms, southData);
		
		final ScheduledCommand loader = new ScheduledCommand() {			
			@Override
			public void execute() {
				Multitone.svc.getInterfaceStatus(new AsyncCallback<SystemMonitor>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("", caught);
					}

					@Override
					public void onSuccess(SystemMonitor result) {
						lc.removeAll();
						for (MarqueeInterface mc : result.getMarqueeList())
							lc.add(new MarqueeWidget(mc)/*, layoutData*/);
						cp.layout();
																		
						if (tmrTimer != null) tmrTimer.schedule(1000);
					}
				});
			}
		};

		tmrTimer = new Timer() {							
			@Override
			public void run() {
				loader.execute();
			}
		};					

		Multitone.svc.getFilterData(new AsyncCallback<FilterData>() {

			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Usuários - dados de configuração", caught);				
			}

			@Override
			public void onSuccess(FilterData result) {
				categoriesStore.removeAll();
				categoriesStore.add(result.eventCategories);
				locationsTree = result.beds;

				if (Multitone.user.getIdUserRights().equals(UserRights.ADMIN.getId())) {
					Multitone.svc.getCommPorts(new AsyncCallback<List<String>>() {
						@Override
						public void onFailure(Throwable caught) {
							Tools.handleException("", caught);
						}

						@Override
						public void onSuccess(List<String> result) {
							ports.addAll(result);
							loader.execute();
						}
					});
				} else {
					loader.execute(); 			
				}			

			}
		});

		
		addListener(Events.Detach, new Listener<ComponentEvent>() {
			@Override
			public void handleEvent(ComponentEvent be) {
				tmrTimer.cancel();
				tmrTimer = null;
			}		
		});
		
	}

	private native String getConnectedTemplate() /*-{ 
    return [
    '<tpl for=".">',
    '<div class="monitem connected" style="width: 100%;">',
	    '<div class="moninner">',
		    '<table>',
			    '<tr class="odd">',
			    	'<td>Endereço:</td>',
			    	'<td class="right">{address}:{port}</td>',
			    '</tr>',
			    '<tr class="even">',
			    	'<td>Categorias:</td>',
			    	'<tpl if="marquee_event_categories != null"><td class="right">{marquee_event_categories}</td></tpl>',
			    	'<tpl if="marquee_event_categories == null"><td class="right">TODAS</td></tpl>',
			    '</tr>',
			    '<tr class="odd">',
				    '<td>Leitos:</td>',
			    	'<tpl if="locations != 0"><td class="right">{locations}</td></tpl>',
			    	'<tpl if="locations == 0"><td class="right">TODOS</td></tpl>',
			    '</tr>',
			    '<tr class="even">',
			    	'<td>Envios:</td>',
			    	'<td class="right">{sent}</td>',
			    '</tr>',
			    '<tr class="odd">',
				    '<td>Último envio:</td>',
				    '<td class="right">{last_sent}</td>',
			    '</tr>',
			    '<tr class="even">',
				    '<td>Erros:</td>',
				    '<td class="right">{errors}</td>',
			    '</tr>',
		    '</table>',
	    '</div>',
   	'</div>',
	'</tpl>'].join(""); 
  }-*/;

}