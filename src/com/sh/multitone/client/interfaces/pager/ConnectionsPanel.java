package com.sh.multitone.client.interfaces.pager;

import java.util.ArrayList;
import java.util.List;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.Style.LayoutRegion;
import com.extjs.gxt.ui.client.core.XTemplate;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.ComponentEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.util.Util;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.grid.ColumnConfig;
import com.extjs.gxt.ui.client.widget.grid.ColumnModel;
import com.extjs.gxt.ui.client.widget.grid.Grid;
import com.extjs.gxt.ui.client.widget.grid.RowNumberer;
import com.extjs.gxt.ui.client.widget.layout.BorderLayout;
import com.extjs.gxt.ui.client.widget.layout.BorderLayoutData;
import com.extjs.gxt.ui.client.widget.layout.CenterLayout;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.extjs.gxt.ui.client.widget.toolbar.ToolBar;
import com.google.gwt.core.client.Scheduler.ScheduledCommand;
import com.google.gwt.user.client.Timer;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.PreventScrollingGridView;
import com.sh.multitone.client.Tools;
import com.sh.multitone.client.interfaces.AlarmsGrid;
import com.sh.multitone.shared.Alarm.AlarmTypes;
import com.sh.multitone.shared.InterfaceBase;
import com.sh.multitone.shared.SystemMonitor;
import com.sh.multitone.shared.TapQueue;
import com.sh.multitone.shared.User.UserRights;

public class ConnectionsPanel extends ContentPanel {
	private class Queue extends ContentPanel {
		private ListStore<TapQueue> store = new ListStore<TapQueue>();  
		public Queue() {		  
			RowNumberer r = new RowNumberer();  
			List<ColumnConfig> configs = new ArrayList<ColumnConfig>();  
			configs.add(r);  

			ColumnConfig column = new ColumnConfig("source", "ID Evento", 100);
			configs.add(column);  			  
			column = new ColumnConfig("address", "Pager", 50); 
			configs.add(column);  
			column = new ColumnConfig("message", "Mensagem", 250); 
			configs.add(column);  
			column = new ColumnConfig("ttl", "TTL", 40); 
			configs.add(column);  
			column = new ColumnConfig("time", "Tempo", 80); 
			configs.add(column);  

			for (ColumnConfig c : configs)
				c.setMenuDisabled(true);
			
			ColumnModel cm = new ColumnModel(configs);  

			final Grid<TapQueue> grid = new Grid<TapQueue>(store, cm);  
			grid.addPlugin(r);  
			grid.setView(new PreventScrollingGridView());
			grid.getView().setForceFit(true);  

			setHeaderVisible(false);
			setLayout(new FitLayout());  
			add(grid);  
			grid.getAriaSupport().setLabelledBy(getHeader().getId() + "-label");  
		}
		public void refresh(List<TapQueue> queue) {
			store.removeAll();
			store.add(queue);
		}
	}

	private class TapWidget extends ContentPanel {
		public TapWidget(final InterfaceBase tap) {			
			setHeadingHtml(tap.getInterface());

			if (Multitone.user.getIdUserRights().equals(UserRights.ADMIN.getId())) {
				ToolBar bar = new ToolBar();
				bar.setAlignment(HorizontalAlignment.CENTER);
				Button edit = new Button("Alterar", new SelectionListener<ButtonEvent>() {						
					@Override
					public void componentSelected(ButtonEvent ce) {
						TapInterfaceDialog dialog = new TapInterfaceDialog(tap, ports);
						dialog.show();
					}
				});
				bar.add(edit);

				Button btnTest = new Button("Teste", new SelectionListener<ButtonEvent>() {
					@Override
					public void componentSelected(ButtonEvent ce) {
						new PageTestDialog().show();							
					}
				});
				bar.add(btnTest);

				setBottomComponent(bar);
			}
			XTemplate tpl = XTemplate.create(tap.isConnected() ? getConnectedTemplate() : getDisconnectedTemplate());  
			addText(tpl.applyTemplate(Util.getJsObject(tap, 0))); 
			layout();			
		}
	}
	
	private Timer tmrTimer = null;
	private List<String> ports = new ArrayList<String>();
	
	public ConnectionsPanel() {

		setHeaderVisible(false);
		setLayout(new BorderLayout());

		CenterLayout layout = new CenterLayout();  
		final ContentPanel cp = new ContentPanel();
		cp.setLayout(layout);
		cp.setHeaderVisible(false);

		BorderLayoutData top = new BorderLayoutData(LayoutRegion.NORTH, 250);
		top.setSplit(true);
		add(cp, top);

		final Queue queue = new Queue();
		add(queue, new BorderLayoutData(LayoutRegion.CENTER));

		AlarmsGrid alarms = new AlarmsGrid(AlarmTypes.IFACE_TRANSMITTER, AlarmTypes.MESSAGE_ERROR);		
		BorderLayoutData bottom = new BorderLayoutData(LayoutRegion.SOUTH, .3f);
		bottom.setSplit(true);
		add(alarms, bottom);
		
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
						queue.refresh(result.getQueue());
						cp.removeAll();
						cp.add(new TapWidget(result.getTapRemoteEntry()));
						cp.layout();

						queue.refresh(result.getQueue());
						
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
				    '<td>Última leitura:</td>',
				    '<td class="right">{last_message_time}</td>',
			    '</tr>',
			    '<tr class="odd">',
				    '<td>Mensagens:</td>',
				    '<td class="right">{message_count}</td>',
			    '</tr>',
			    '<tr class="even">',
				    '<td>Timeouts:</td>',
				    '<td class="right">{timeout_count}</td>',
			    '</tr>',
			    '<tr class="odd">',
				    '<td>Erros de protocolo:</td>',
				    '<td class="right">{error_count}</td>',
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