package com.sh.multitone.client.interfaces.spectralink;

import java.util.ArrayList;
import java.util.List;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.Style.LayoutRegion;
import com.extjs.gxt.ui.client.core.XTemplate;
import com.extjs.gxt.ui.client.data.BaseModel;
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
import com.google.gwt.core.client.GWT;
import com.google.gwt.core.client.Scheduler.ScheduledCommand;
import com.google.gwt.user.client.Timer;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.PreventScrollingGridView;
import com.sh.multitone.client.Tools;
import com.sh.multitone.client.interfaces.AlarmsGrid;
import com.sh.multitone.shared.Alarm.AlarmTypes;
import com.sh.multitone.shared.SystemMonitor;
import com.sh.multitone.shared.User.UserRights;

public class ConnectionsPanel extends ContentPanel {

	private class SpectralinkWidget extends ContentPanel {
		public SpectralinkWidget(final BaseModel spectralink, final BaseModel settings) {			
			setHeadingHtml("XML-RPC");

			if (Multitone.user.getIdUserRights().equals(UserRights.ADMIN.getId())) {
				ToolBar bar = new ToolBar();
				bar.setAlignment(HorizontalAlignment.CENTER);
				Button edit = new Button("Alterar", new SelectionListener<ButtonEvent>() {						
					@Override
					public void componentSelected(ButtonEvent ce) {
						(new SpectralinkDialog(settings)).show();
					}
				});
				bar.add(edit);

				setBottomComponent(bar);
			}
			XTemplate tpl = XTemplate.create(spectralink.get("uptime") == null ? getDisconnectedTemplate() : getSpectralinkTemplate());  
			addText(tpl.applyTemplate(Util.getJsObject(spectralink, 0))); 
			layout();			
		}
	}
	
	private class SpectralinkQueue extends ContentPanel {
		private ListStore<BaseModel> store = new ListStore<BaseModel>();  
		public SpectralinkQueue() {		  
			RowNumberer r = new RowNumberer();  
			List<ColumnConfig> configs = new ArrayList<ColumnConfig>();  
			configs.add(r);  

			ColumnConfig column = new ColumnConfig("q_time", "Fila (s)", 80);
			configs.add(column);
			column = new ColumnConfig("priority", "Prioridade", 80); 
			configs.add(column);  
			column = new ColumnConfig("request", "Mensagem", 250); 
			configs.add(column);  
			column = new ColumnConfig("p_time", "Execução (s)", 80); 
			configs.add(column);  
			column = new ColumnConfig("schedule", "Agendado", 80); 
			configs.add(column);  

			for (ColumnConfig c : configs)
				c.setMenuDisabled(true);
			
			ColumnModel cm = new ColumnModel(configs);  

			final Grid<BaseModel> grid = new Grid<BaseModel>(store, cm);  
			grid.addPlugin(r);
			grid.setView(new PreventScrollingGridView());
			grid.getView().setForceFit(true);  

			setHeaderVisible(false);
			setLayout(new FitLayout());  
			add(grid);  
			grid.getAriaSupport().setLabelledBy(getHeader().getId() + "-label");  
		}
		public void refresh(List<BaseModel> queue) {
			store.removeAll();
			store.add(queue);
		}
	}
	
	private Timer tmrTimer = null;
	
	public ConnectionsPanel() {
		GWT.log("ConnectionsPanel CONSTRUCTOR");
		setHeaderVisible(false);
		setLayout(new BorderLayout());

		CenterLayout layout = new CenterLayout();  
		final ContentPanel cp = new ContentPanel();
		cp.setLayout(layout);
		cp.setHeaderVisible(false);

		BorderLayoutData top = new BorderLayoutData(LayoutRegion.NORTH, 250);
		top.setSplit(true);
		add(cp, top);

		final SpectralinkQueue queue = new SpectralinkQueue();
		BorderLayoutData centerData = new BorderLayoutData(LayoutRegion.CENTER);
		add(queue, centerData);

		AlarmsGrid alarms = new AlarmsGrid(AlarmTypes.IFACE_SL, AlarmTypes.ACCEPT_TIMEOUT, AlarmTypes.FINISH_EARLY, AlarmTypes.FINISH_TIMEOUT, AlarmTypes.FINISH_TIMEOUT, AlarmTypes.HANDSET_BATTERY, AlarmTypes.HANDSET_SIGNAL, AlarmTypes.START_TIMEOUT, AlarmTypes.TOTAL_REJECTION);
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

					@SuppressWarnings("unchecked")
					@Override
					public void onSuccess(SystemMonitor result) {
						queue.refresh((List<BaseModel>) result.getSpectralink().get("queue"));
						cp.removeAll();
						cp.add(new SpectralinkWidget((BaseModel) result.getSpectralink().get("stats"),
								(BaseModel) result.getSpectralink().get("settings")));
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

		addListener(Events.Detach, new Listener<ComponentEvent>() {
			@Override
			public void handleEvent(ComponentEvent be) {
				tmrTimer.cancel();
				tmrTimer = null;
			}		
		});
		
		loader.execute(); 			
		
	}

	private native String getSpectralinkTemplate() /*-{ 
    return [
    '<tpl for=".">',
    '<div class="monitem connected">',
	    '<div class="moninner sl">',
		    '<table>',
			    '<tr class="odd">',
			    	'<td>Servidor:</td>',
			    	'<td class="right">{host}</td>',
			    '</tr>',
			    '<tr class="even">',
			    	'<td>Tempo de conexão:</td>',
			    	'<td class="right">{uptime}</td>',
			    '</tr>',
			    '<tr class="odd">',
			    	'<td>Fila máxima:</td>',
			    	'<td class="right">{qc_max}</td>',
			    '</tr>',
			    '<tr class="even">',
				    '<td>Espera máxima:</td>',
				    '<td class="right">{qt_max}ms</td>',
			    '</tr>',
			    '<tr class="odd">',
				    '<td>Espera média:</td>',
				    '<td class="right">{qt_avg}ms</td>',
			    '</tr>',
			    '<tr class="even">',
				    '<td>Execução máxima:</td>',
				    '<td class="right">{pt_max}ms</td>',
			    '</tr>',
			    '<tr class="odd">',
				    '<td>Execução média:</td>',
				    '<td class="right">{pt_avg}ms</td>',
			    '</tr>',
			    '<tr class="even">',
				    '<td>Erros:</td>',
				    '<td class="right">{errors}</td>',
			    '</tr>',
			    '<tr class="odd">',
				    '<td>Timeouts:</td>',
				    '<td class="right">{timeouts}</td>',
			    '</tr>',
			    '<tr class="even">',
				    '<td>Total de mensagens:</td>',
				    '<td class="right">{total}</td>',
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