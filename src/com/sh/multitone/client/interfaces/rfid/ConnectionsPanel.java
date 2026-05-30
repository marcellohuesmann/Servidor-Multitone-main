package com.sh.multitone.client.interfaces.rfid;

import java.util.ArrayList;
import java.util.List;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.Style.LayoutRegion;
import com.extjs.gxt.ui.client.core.XTemplate;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.ComponentEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.MessageBoxEvent;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.util.Margins;
import com.extjs.gxt.ui.client.util.Padding;
import com.extjs.gxt.ui.client.util.Util;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.MessageBox;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.layout.BorderLayout;
import com.extjs.gxt.ui.client.widget.layout.BorderLayoutData;
import com.extjs.gxt.ui.client.widget.layout.BoxLayout.BoxLayoutPack;
import com.extjs.gxt.ui.client.widget.layout.HBoxLayout;
import com.extjs.gxt.ui.client.widget.layout.HBoxLayout.HBoxLayoutAlign;
import com.extjs.gxt.ui.client.widget.layout.HBoxLayoutData;
import com.extjs.gxt.ui.client.widget.toolbar.ToolBar;
import com.google.gwt.core.client.Scheduler.ScheduledCommand;
import com.google.gwt.user.client.Timer;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.client.interfaces.AlarmsGrid;
import com.sh.multitone.shared.Alarm.AlarmTypes;
import com.sh.multitone.shared.InterfaceBase;
import com.sh.multitone.shared.ReaderInterface;
import com.sh.multitone.shared.SystemMonitor;
import com.sh.multitone.shared.User.UserRights;

public class ConnectionsPanel extends ContentPanel {
	private class ConnectionWidget extends ContentPanel {
		public ConnectionWidget(final InterfaceBase reader) {			
			setHeadingHtml(reader.getInterface());

			if (Multitone.user.getIdUserRights().equals(UserRights.ADMIN.getId())) {
				ToolBar bar = new ToolBar();
				bar.setAlignment(HorizontalAlignment.CENTER);
				Button edit = new Button("Alterar", new SelectionListener<ButtonEvent>() {						
					@Override
					public void componentSelected(ButtonEvent ce) {
						ReaderInterfaceDialog dialog = new ReaderInterfaceDialog(reader, ports);
						dialog.show();
					}
				});
				bar.add(edit);

				Button delete = new Button("Excluir", new SelectionListener<ButtonEvent>() {
					@Override
					public void componentSelected(ButtonEvent ce) {
						MessageBox.confirm("Excluir interface", "Confirma a exclusão da interface selecionada?", new Listener<MessageBoxEvent>() {							
							@Override
							public void handleEvent(MessageBoxEvent be) {
								if (!be.getButtonClicked().getItemId().equals(Dialog.YES))
									return;
								Multitone.svc.deleteReaderInterface( ((ReaderInterface) reader).getIdInterface(), new AsyncCallback<Void>() {

									@Override
									public void onFailure(Throwable caught) {
										Tools.handleException("Excluir interface", caught);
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
			XTemplate tpl = XTemplate.create(reader.isConnected() ? getConnectedTemplate() : getDisconnectedTemplate());  
			addText(tpl.applyTemplate(Util.getJsObject(reader, 0))); 
			layout();			
		}
	}

	private Timer tmrTimer = null;
	private List<String> ports = new ArrayList<String>();
	
	public ConnectionsPanel() {

		setHeaderVisible(false);
		setLayout(new BorderLayout());

		HBoxLayout layout = new HBoxLayout();  
		layout.setPadding(new Padding(5));  
		layout.setHBoxLayoutAlign(HBoxLayoutAlign.MIDDLE);  
		layout.setPack(BoxLayoutPack.CENTER);  
		final HBoxLayoutData layoutData = new HBoxLayoutData(new Margins(0, 5, 0, 0));

		final ContentPanel cp = new ContentPanel();
		cp.setLayout(layout);
		cp.setHeaderVisible(false);
		if (Multitone.user.getIdUserRights().equals(UserRights.ADMIN.getId())) {
			ToolBar bar = new ToolBar();
			bar.setAlignment(HorizontalAlignment.CENTER);
			Button add = new Button("Nova conexão", new SelectionListener<ButtonEvent>() {						
				@Override
				public void componentSelected(ButtonEvent ce) {
					ReaderInterfaceDialog dialog = new ReaderInterfaceDialog(new ReaderInterface(), ports);
					dialog.show();
				}
			});
			bar.add(add);
			cp.setTopComponent(bar);
		}
		BorderLayoutData top = new BorderLayoutData(LayoutRegion.NORTH, .5f);
		top.setSplit(true);
		add(cp, top);
		
		AlarmsGrid alarms = new AlarmsGrid(AlarmTypes.IFACE_READER, AlarmTypes.INVALID_CARD, AlarmTypes.EXIT_TIMEOUT, AlarmTypes.DOUBLE_ENTRY);
		BorderLayoutData centerData = new BorderLayoutData(LayoutRegion.CENTER);
		centerData.setMinSize(0);
		add(alarms, centerData);
		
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
						cp.removeAll();
						for (ReaderInterface reader : result.getReaderList()) {
							cp.add(new ConnectionWidget(reader), layoutData);
						}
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
    '<div class="monitem connected">',
	    '<div class="moninner">',
		    '<table>',
			    '<tr class="odd">',
			    	'<td>Transporte:</td>',
			    	'<td class="right">{type}</td>',
			    '</tr>',
			    '<tr class="even">',
			    	'<td>Configurações:</td>',
			    	'<td class="right">{settings}</td>',
			    '</tr>',
			    '<tr class="odd">',
			    	'<td>Tempo de conexão:</td>',
			    	'<td class="right">{uptime}</td>',
			    '</tr>',
			    '<tr class="even">',
				    '<td>Erros de protocolo:</td>',
				    '<td class="right">{error_count}</td>',
			    '</tr>',
			    '<tr class="odd">',
				    '<td>Última leitura:</td>',
				    '<td class="right">{last_message_time}</td>',
			    '</tr>',
			    '<tr class="even">',
				    '<td>Leituras total:</td>',
				    '<td class="right">{message_count}</td>',
			    '</tr>',
			    '<tr class="odd">',
				    '<td>Cartões válidos:</td>',
				    '<td class="right">{read_count}</td>',
			    '</tr>',
			    '<tr class="even">',
				    '<td>Cartões inválidos:</td>',
				    '<td class="right">{invalid_card_count}</td>',
			    '</tr>',
			    '<tr class="odd">',
				    '<td>Leituras ignoradas:</td>',
				    '<td class="right">{ignored_read_count}</td>',
			    '</tr>',
			    '<tr class="even">',
				    '<td>Último cartão:</td>',
				    '<td class="right">{last_card_read}</td>',
			    '</tr>',
			    '<tr class="odd">',
				    '<td>Último leitor:</td>',
				    '<td class="right">{last_reader}</td>',
			    '</tr>',
		    '</table>',
	    '</div>',
   	'</div>',
	'</tpl>'].join(""); 
  }-*/;

	private native String getDisconnectedTemplate() /*-{ 
    return [
    '<tpl for=".">',
    '<div class="monitem disconnected">',
	    '<div class="moninner">',
		    '<div class="monerror">','{last_error}','</div>',
	    '</div>',
   	'</div>',
    '</tpl>'].join(""); 
  }-*/;


}