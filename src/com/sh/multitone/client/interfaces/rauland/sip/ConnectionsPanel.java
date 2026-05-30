package com.sh.multitone.client.interfaces.rauland.sip;

import java.util.ArrayList;
import java.util.List;

import com.extjs.gxt.ui.client.Style.LayoutRegion;
import com.extjs.gxt.ui.client.core.XTemplate;
import com.extjs.gxt.ui.client.data.ModelData;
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
	private class SipWidget extends ContentPanel {
		public SipWidget(final ModelData tap) {			
			setHeadingHtml("Rauland SIP");

			if (tap != null) {
				XTemplate tpl = XTemplate.create(getConnectedTemplate());  
				addText(tpl.applyTemplate(Util.getJsObject(tap, 0))) ; 
			} else {
				addText(getDisconnectedTemplate());
			}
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

		AlarmsGrid alarms = new AlarmsGrid(AlarmTypes.INVALID_SIP);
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
						cp.add(new SipWidget(result.getRaulandSip()), layoutData);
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

	private native String getConnectedTemplate() /*-{ 
	    return [
	    '<tpl for=".">',
	    '<div class="monitem connected">',
		    '<div class="moninner">',
			    '<table>',
				    '<tr class="even">',
					    '<td>Última leitura:</td>',
					    '<td class="right">{last_message_time}</td>',
				    '</tr>',
				    '<tr class="odd">',
					    '<td>Mensagens:</td>',
					    '<td class="right">{message_count}</td>',
				    '</tr>',
				    '<tr class="even">',
					    '<td>Erros:</td>',
					    '<td class="right">{error_count}</td>',
				    '</tr>',
			    '</table>',
		    '</div>',
	   	'</div>',
		'</tpl>'].join(""); 
	  }-*/;

	private native String getDisconnectedTemplate() /*-{ 
    return [
    '<div class="monitem disconnected">',
	    '<div class="moninner">',
		    '<div class="monerror">FreeSWITCH desconectado</div>',
	    '</div>',
   	'</div>'].join(""); 
  }-*/;
	
}