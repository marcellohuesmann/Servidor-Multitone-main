package com.sh.multitone.client.interfaces.smarthospitality;

import java.util.ArrayList;
import java.util.List;

import com.extjs.gxt.ui.client.Style.LayoutRegion;
import com.extjs.gxt.ui.client.core.XTemplate;
import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.event.ComponentEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.util.Util;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.layout.BorderLayout;
import com.extjs.gxt.ui.client.widget.layout.BorderLayoutData;
import com.extjs.gxt.ui.client.widget.layout.CenterLayout;
import com.google.gwt.core.client.Scheduler.ScheduledCommand;
import com.google.gwt.core.shared.GWT;
import com.google.gwt.user.client.Timer;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.client.interfaces.AlarmsGrid;
import com.sh.multitone.shared.Alarm.AlarmTypes;
import com.sh.multitone.shared.SystemMonitor;
import com.sh.multitone.shared.User.UserRights;

public class ConnectionsPanel extends ContentPanel {

	private class ConnectionWidget extends ContentPanel {
		public ConnectionWidget(final ModelData data) {			
			setHeadingHtml("Smart Hospitality");
			GWT.log(data.getProperties().toString());
			boolean running = (boolean) data.get("running");
			XTemplate tpl = XTemplate.create(running ? getConnectedTemplate() : getDisconnectedTemplate());  
			addText(tpl.applyTemplate(Util.getJsObject(data, 0))); 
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

		BorderLayoutData top = new BorderLayoutData(LayoutRegion.CENTER);
		top.setSplit(true);
		add(cp, top);

		AlarmsGrid alarms = new AlarmsGrid(AlarmTypes.IFACE_SH, AlarmTypes.SH_MESSAGE);		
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
						cp.removeAll();
						cp.add(new ConnectionWidget(result.getSmartHospitality()));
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
			    '<tr class="even">',
				    '<td>Tempo de conexão:</td>',
				    '<td class="right">{uptime}</td>',
			    '</tr>',
			    '<tr class="odd">',
			    	'<td>Última solicitação:</td>',
			    	'<td class="right">{last_request}</td>',
			    '</tr>',
			    '<tr class="even">',
				    '<td>Última resposta:</td>',
				    '<td class="right">{last_response}</td>',
			    '</tr>',
			    '<tr class="odd">',
				    '<td>Solicitações:</td>',
				    '<td class="right">{requests}</td>',
			    '</tr>',
			    '<tr class="even">',
				    '<td>Respostas:</td>',
				    '<td class="right">{responses}</td>',
			    '</tr>',
			    '<tr class="odd">',
				    '<td>Timeouts:</td>',
				    '<td class="right">{timeouts}</td>',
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