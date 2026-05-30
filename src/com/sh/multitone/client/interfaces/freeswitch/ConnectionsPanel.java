package com.sh.multitone.client.interfaces.freeswitch;

import com.extjs.gxt.ui.client.Style.LayoutRegion;
import com.extjs.gxt.ui.client.core.XTemplate;
import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.event.ComponentEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.util.Util;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.layout.BorderLayout;
import com.extjs.gxt.ui.client.widget.layout.BorderLayoutData;
import com.extjs.gxt.ui.client.widget.layout.CenterLayout;
import com.google.gwt.core.client.Scheduler.ScheduledCommand;
import com.google.gwt.user.client.Timer;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.client.interfaces.AlarmsGrid;
import com.sh.multitone.client.interfaces.InterfacesMenu.InterfacesMenuOptions;
import com.sh.multitone.shared.Alarm.AlarmTypes;

public class ConnectionsPanel extends ContentPanel {
	private Timer tmrTimer = null;
	
	private class FreeSwitchWidget extends ContentPanel {
		public FreeSwitchWidget(String status) {			
			setHeadingHtml(InterfacesMenuOptions.FREESWITCH.title);
			XTemplate tpl = XTemplate.create(status != null ? getConnectedTemplate() : getDisconnectedTemplate());
			if (status == null) status = "Falha na conexão";
			BaseModel model = new BaseModel();
			status.replaceAll("\n", "<br>");
			model.set("status", status);
			addText(tpl.applyTemplate(Util.getJsObject(model, 0))); 
			layout();			
		}
		
		private native String getConnectedTemplate() /*-{ 
	    return [
	    '<tpl for=".">',
	    '<div class="monitem freeswitch connected">',
		    '<div class="moninner">',
			    '<pre>','{status}','</pre>',
		    '</div>',
	   	'</div>',
		'</tpl>'].join(""); 
	  }-*/;

		private native String getDisconnectedTemplate() /*-{ 
	    return [
	    '<tpl for=".">',
	    '<div class="monitem disconnected">',
		    '<div class="moninner">',
			    '<div class="monerror">','{status}','</div>',
		    '</div>',
	   	'</div>',
	    '</tpl>'].join(""); 
	  }-*/;

		
	}
	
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

		AlarmsGrid alarms = new AlarmsGrid(AlarmTypes.IFACE_FS);		
		BorderLayoutData bottom = new BorderLayoutData(LayoutRegion.SOUTH, .3f);
		bottom.setSplit(true);
		add(alarms, bottom);
		
		final ScheduledCommand loader = new ScheduledCommand() {			
			@Override
			public void execute() {
				Multitone.svc.getFreeSwitchStatus(new AsyncCallback<String>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("", caught);
					}

					@Override
					public void onSuccess(String result) {
						cp.removeAll();
						cp.add(new FreeSwitchWidget(result));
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

}