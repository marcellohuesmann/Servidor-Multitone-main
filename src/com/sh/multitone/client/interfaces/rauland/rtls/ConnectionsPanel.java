package com.sh.multitone.client.interfaces.rauland.rtls;

import java.util.ArrayList;
import java.util.List;

import com.extjs.gxt.ui.client.Style.LayoutRegion;
import com.extjs.gxt.ui.client.core.XTemplate;
import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.event.ComponentEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.util.Margins;
import com.extjs.gxt.ui.client.util.Padding;
import com.extjs.gxt.ui.client.util.Util;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.layout.BorderLayout;
import com.extjs.gxt.ui.client.widget.layout.BorderLayoutData;
import com.extjs.gxt.ui.client.widget.layout.BoxLayout.BoxLayoutPack;
import com.extjs.gxt.ui.client.widget.layout.HBoxLayout;
import com.extjs.gxt.ui.client.widget.layout.HBoxLayout.HBoxLayoutAlign;
import com.extjs.gxt.ui.client.widget.layout.HBoxLayoutData;
import com.google.gwt.core.client.Scheduler.ScheduledCommand;
import com.google.gwt.user.client.Timer;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.client.interfaces.AlarmsGrid;
import com.sh.multitone.shared.Alarm.AlarmTypes;
import com.sh.multitone.shared.SystemMonitor;

public class ConnectionsPanel extends ContentPanel {
	private class IfaceWidget extends ContentPanel {
		public IfaceWidget(final BaseModel iface, String template) {			
			setHeadingHtml((String) iface.get("label"));
			XTemplate tpl = XTemplate.create(template);  
			addText(tpl.applyTemplate(Util.getJsObject(iface, 0))); 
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
		BorderLayoutData top = new BorderLayoutData(LayoutRegion.NORTH, 250);
		top.setSplit(true);
		add(cp, top);
		
		AlarmsGrid alarms = new AlarmsGrid(AlarmTypes.IFACE_RBI, AlarmTypes.POOL_EXHAUSTED);
		add(alarms, new BorderLayoutData(LayoutRegion.CENTER));
		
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
						cp.add(new IfaceWidget(result.getRtlsWebService(), getWebServiceTemplate()), layoutData);
						cp.add(new IfaceWidget(result.getRtlsPushServer(), getPushServerTemplate()), layoutData);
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

	private native String getPushServerTemplate() /*-{ 
    return ['<tpl for=".">',
			    '<tpl if="uptime != \'\'">',
			    	'<div class="monitem connected rbi">',
						'<div class="moninner">',
							'<table>',
								'<tr class="odd">',
									'<td>Conexão:</td>',
									'<td class="right">{address}</td>',
								'</tr>',
								'<tr class="even">',
									'<td>Tempo de conexão:</td>',
									'<td class="right">{uptime}</td>',
								'</tr>',
								'<tr class="odd">',
									'<td>Conexões:</td>',
									'<td class="right">{reconnections}</td>',
								'</tr>',
								'<tr class="even">',
									'<td>Pacotes:</td>',
									'<td class="right">{packets}</td>',
								'</tr>',
							'</table>',
						'</div>',
					'</div>',		     
			    '</tpl>',
				'<tpl if="uptime == \'\'">',
					'<div class="monitem disconnected rbi">',
						'<div class="moninner">',
							'<table>',
								'<tr class="odd">',
									'<td>Último erro:</td>',
									'<td class="right">{last_error}</td>',
								'</tr>',
								'<tr class="even">',
									'<td>Conexões:</td>',
									'<td class="right">{reconnections}</td>',
								'</tr>',
								'<tr class="odd">',
									'<td>Tempo de inatividade:</td>',
									'<td class="right">{downtime}</td>',
								'</tr>',
							'</table>',
						'</div>',
					'</div>',
				'</tpl>',
			 '</tpl>',
			 '<div class="x-clear"></div>'].join(""); 
	}-*/;
	private native String getWebServiceTemplate() /*-{ 
    return [
    	'<tpl for=".">',
    		'<div class="monitem connected rbi">',
    			'<div class="moninner">',
    				'<table>',
    					'<tr class="odd">',
    						'<td>Requisições:</td>',
    						'<td class="right">{request_count}</td>',
    					'</tr>',
    					'<tr class="even">',
    						'<td>Data da última requisição:</td>',
    						'<td class="right">{last_request_date}</td>',
    					'</tr>',
    					'<tr class="odd">',
    						'<td>Última requisição:</td>',
    						'<td class="right">{last_request}</td>',
    					'</tr>',
    				'</table>',
    			'</div>',
    		'</div>',
    		'<div class="clear"></div>',
    	'</tpl>', 
    '</tpl>', 
    '<div class="x-clear"></div>'].join(""); 
  }-*/;

}