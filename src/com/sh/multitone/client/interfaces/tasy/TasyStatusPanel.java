package com.sh.multitone.client.interfaces.tasy;

import java.util.List;

import com.extjs.gxt.ui.client.Style.LayoutRegion;
import com.extjs.gxt.ui.client.core.XTemplate;
import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.event.ComponentEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.util.Margins;
import com.extjs.gxt.ui.client.util.Util;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.Html;
import com.extjs.gxt.ui.client.widget.LayoutContainer;
import com.extjs.gxt.ui.client.widget.layout.BorderLayout;
import com.extjs.gxt.ui.client.widget.layout.BorderLayoutData;
import com.extjs.gxt.ui.client.widget.layout.CenterLayout;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.google.gwt.safehtml.shared.SafeHtmlUtils;
import com.google.gwt.user.client.Timer;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.client.interfaces.AlarmsGrid;
import com.sh.multitone.shared.Alarm.AlarmTypes;
import com.sh.multitone.shared.SystemMonitor;

public class TasyStatusPanel extends ContentPanel{
	private Timer timer;
	
	private class StatsWidget extends ContentPanel {
		public StatsWidget(final ModelData stats) {
//			addStyleName("marquee-widget");
			setHeaderVisible(false);			
			XTemplate tpl = XTemplate.create(getTemplate());  
			addText(tpl.applyTemplate(Util.getJsObject(stats, 0))); 
			layout();			
		}
	}


	public TasyStatusPanel() {		
		setLayout(new BorderLayout());
		setBodyStyle("padding: 5px; background: #fff;");
		setHeaderVisible(false);
		
		final ContentPanel statsContainer = new ContentPanel(new CenterLayout());
		statsContainer.setHeadingHtml("Estatísticas");
		final BorderLayoutData westData = new BorderLayoutData(LayoutRegion.WEST, 0.5f);
		westData.setSplit(true);
		westData.setMargins(new Margins(0,5,5,0));
		westData.setMinSize(0);
		westData.setMaxSize(400);
		westData.setSize(400);
		add(statsContainer, westData);
						
		final Html htmlPatientData = new Html();
		htmlPatientData.setBorders(false);
		htmlPatientData.setStyleName("mv-data");
		ContentPanel patient = new ContentPanel();
		patient.setHeadingHtml("Pessoa física");
		patient.setLayout(new FitLayout());
		patient.add(htmlPatientData);
		
		final Html htmlMovementData = new Html();
		htmlMovementData.setBorders(false);
		htmlMovementData.setStyleName("mv-data");
		ContentPanel movement = new ContentPanel();
		movement.setHeadingHtml("Movimentação de leitos");
		movement.setLayout(new FitLayout());
		movement.add(htmlMovementData);
				
		LayoutContainer lc = new LayoutContainer(new BorderLayout());
		lc.setStyleAttribute("background", "#fff");
		BorderLayoutData eastData = new BorderLayoutData(LayoutRegion.EAST, 0.5f);
		eastData.setSplit(true);
		eastData.setMargins(new Margins(0, 0, 5, 0));
		lc.add(patient, eastData);
		BorderLayoutData centerData = new BorderLayoutData(LayoutRegion.CENTER);
		centerData.setMargins(new Margins(0, 5, 5, 0));
		lc.add(movement, centerData);
		
		add(lc, new BorderLayoutData(LayoutRegion.CENTER));
		
		AlarmsGrid alarms = new AlarmsGrid(AlarmTypes.TASY_ERROR);		
		BorderLayoutData bottom = new BorderLayoutData(LayoutRegion.SOUTH, .3f);
		bottom.setSplit(true);
		add(alarms, bottom);
		
		timer = new Timer() {			
			@Override
			public void run() {
				Multitone.svc.getInterfaceStatus(new AsyncCallback<SystemMonitor>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Estatísticas Tasy", caught);
						timer.cancel();
					}

					@Override
					public void onSuccess(SystemMonitor result) {
						String html = "";
						List<String> patientData = result.getTasy().get("patientHistory");
						for (int i = patientData.size() - 1; i >= 0; i--) {
							html += "<pre>" + SafeHtmlUtils.htmlEscape(patientData.get(i)) + "</pre>";									
						}
						htmlPatientData.setHtml(html);
						html = "";
						List<String> movementData = result.getTasy().get("movementHistory");
						for (int i = movementData.size() - 1; i >= 0; i--) {
							html += "<pre>" + SafeHtmlUtils.htmlEscape(movementData.get(i)) + "</pre>";																		
						}
						htmlMovementData.setHtml(html);
						
						statsContainer.removeAll();
						statsContainer.add(new StatsWidget(result.getTasy()));
						statsContainer.layout();
					}
				});
			}
		};
		
		addListener(Events.Detach, new Listener<ComponentEvent>() {
			@Override
			public void handleEvent(ComponentEvent be) {
				timer.cancel();
			}
		});		
		timer.scheduleRepeating(1000);
	}

	private native String getTemplate() /*-{ 
    return [
    '<tpl for=".">',
    '<div class="monitem connected" style="width: 100%;">',
	    '<div class="moninner">',
		    '<table>',
			    '<tr class="odd">',
			    	'<td>Ativo:</td>',
			    	'<td class="right">{healthy}</td>',
			    '</tr>',
			    '<tr class="even">',
			    	'<td>Última atividade:</td>',
			    	'<td class="right">{lastActivity}</td>',			    	
			    '</tr>',
			    '<tr class="odd">',
				    '<td>Total de mensagens:</td>',
			    	'<td class="right">{totalCount}</td>',
			    '</tr>',
			    '<tr class="even">',
			    	'<td>PF mensagens processadas:</td>',
			    	'<td class="right">{patientProcessed}</td>',
			    '</tr>',
			    '<tr class="odd">',
				    '<td>PF mensagens descartadas:</td>',
				    '<td class="right">{patientDiscarded}</td>',
			    '</tr>',
			    '<tr class="even">',
				    '<td>PF mensagens total:</td>',
				    '<td class="right">{patientTotal}</td>',
			    '</tr>',
			    '<tr class="odd">',
				    '<td>PF última mensagem:</td>',
				    '<td class="right">{patientLastMessage}</td>',
			    '</tr>',
			    '<tr class="even">',
			    	'<td>MOV mensagens processadas:</td>',
			    	'<td class="right">{movementProcessed}</td>',
			    '</tr>',
			    '<tr class="odd">',
				    '<td>MOV mensagens descartadas:</td>',
				    '<td class="right">{movementDiscarded}</td>',
			    '</tr>',
			    '<tr class="even">',
				    '<td>MOV mensagens total:</td>',
				    '<td class="right">{movementTotal}</td>',
			    '</tr>',
			    '<tr class="odd">',
				    '<td>MOV última mensagem:</td>',
				    '<td class="right">{movementLastMessage}</td>',
			    '</tr>',
		    '</table>',
	    '</div>',
   	'</div>',
	'</tpl>'].join(""); 
  }-*/;

}
