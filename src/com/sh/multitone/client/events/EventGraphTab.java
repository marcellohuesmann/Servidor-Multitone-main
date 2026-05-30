package com.sh.multitone.client.events;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;

import org.moxieapps.gwt.highcharts.client.AxisTitle;
import org.moxieapps.gwt.highcharts.client.Chart;
import org.moxieapps.gwt.highcharts.client.Credits;
import org.moxieapps.gwt.highcharts.client.Exporting;
import org.moxieapps.gwt.highcharts.client.Legend;
import org.moxieapps.gwt.highcharts.client.Point;
import org.moxieapps.gwt.highcharts.client.Series;
import org.moxieapps.gwt.highcharts.client.ToolTip;
import org.moxieapps.gwt.highcharts.client.ToolTipData;
import org.moxieapps.gwt.highcharts.client.ToolTipFormatter;
import org.moxieapps.gwt.highcharts.client.labels.DataLabels;
import org.moxieapps.gwt.highcharts.client.plotOptions.BarPlotOptions;
import org.moxieapps.gwt.highcharts.client.plotOptions.LinePlotOptions;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.ComponentEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.Label;
import com.extjs.gxt.ui.client.widget.TabItem;
import com.extjs.gxt.ui.client.widget.TabPanel;
import com.extjs.gxt.ui.client.widget.button.ToggleButton;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.extjs.gxt.ui.client.widget.toolbar.ToolBar;
import com.google.gwt.core.client.Scheduler;
import com.google.gwt.core.client.Scheduler.ScheduledCommand;
import com.google.gwt.i18n.client.NumberFormat;
import com.google.gwt.user.client.Timer;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.KeyValueModel;

public class EventGraphTab extends TabItem {
	private int hours = 24;
	private String label = "1D";
	private Chart currentChart;
	private Timer timer;
	private boolean paused = true;
	private String eventCategoryFilters = "";
	private ContentPanel cp = new ContentPanel();
	private final static int REFRESH = 30000;
	
	public EventGraphTab() {
		setText("Gráfico");
		setLayout(new FitLayout());
		cp.setHeaderVisible(false);
		cp.setLayout(new FitLayout());
		
		final ToolBar top = new ToolBar();
		top.setAlignment(HorizontalAlignment.CENTER);
		top.add(new Label("Histórico de eventos: "));		
		
		List<KeyValueModel> timeList = new ArrayList<KeyValueModel>();
		timeList.add(new KeyValueModel(24, "1D"));
		timeList.add(new KeyValueModel(2*24, "2D"));
		timeList.add(new KeyValueModel(5*24, "5D"));
		timeList.add(new KeyValueModel(7*24, "7D"));
		timeList.add(new KeyValueModel(15*24, "15D"));
		timeList.add(new KeyValueModel(30*24, "30D"));
		timeList.add(new KeyValueModel(60*24, "60D"));
		
		SelectionListener<ButtonEvent> listener = new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(ButtonEvent ce) {
				KeyValueModel kv = ce.getButton().getData("time");
				EventGraphTab.this.hours = kv.getKey();
				EventGraphTab.this.label = kv.getValue();
				if (!paused) draw();
			}
		};
		
		for (KeyValueModel kv : timeList){
			ToggleButton b = new ToggleButton(kv.getValue(), listener);
			b.setToggleGroup("default");
			b.setAllowDepress(false);
			if (hours == kv.getKey()) {
				b.toggle(true);
			}
			b.setData("time", kv);
			top.add(b);
		}			
		
		cp.setTopComponent(top);
		timer = new Timer() {			
			@Override
			public void run() {
				draw();
			}
		};
		
		addListener(Events.Detach, new Listener<ComponentEvent>() {
			@Override
			public void handleEvent(ComponentEvent be) {
				if (timer != null) {
					timer.cancel();
					timer = null;
				}
			}
		});
		
		add(cp);
	}
	
	private void draw() {
		cp.getTopComponent().setEnabled(false);
		Multitone.svc.getEventHourlySeries(hours, eventCategoryFilters, new AsyncCallback<Map<String,List<ModelData>>>() {					
			@Override
			public void onSuccess(final Map<String,List<ModelData>> result) {
				Chart chart = new Chart()
				.setType(Series.Type.LINE)  
				.setChartTitleText("Volume de atividade - período " + label)
//				.setChartSubtitleText(top.getSelectionText())  
				.setBarPlotOptions(new BarPlotOptions()  
					.setDataLabels(new DataLabels()  
						.setEnabled(false)  
					)  
				)  
				.setLegend(new Legend()  
					.setEnabled(true)
				)
				.setCredits(new Credits()  
					.setEnabled(false)
				)
				.setToolTip(new ToolTip()
					.setEnabled(true)
					.setFormatter(new ToolTipFormatter() {						
						@Override
						public String format(ToolTipData toolTipData) {
							String sector = toolTipData.getSeriesName();
							int h = (int) toolTipData.getXAsLong();
							ModelData m = result.get(sector).get(h);
							return "Dias: <b>" + m.get("days") + "</b><br>" +
								"Média: <b>" + NumberFormat.getFormat("0.00").format((double) m.get("avg_volume")) + "</b>";
						}
					})
				)
				.setExporting(new Exporting()
					.setEnabled(false)
				)  
				.setLinePlotOptions(new LinePlotOptions()  
	            	.setEnableMouseTracking(true)  
	            	.setDataLabels(new DataLabels()  
	                	.setEnabled(true)  
	            	)  
				);
				
				String[] labels = new String[24];
				for (int i = 0; i < 24; i++) {
					labels[i] = "" + i;
				}				
				chart.getXAxis().setCategories(labels);  

				chart.getYAxis()						
					.setAxisTitle(new AxisTitle()  
						.setText("Chamados")  
						.setAlign(AxisTitle.Align.HIGH)
					)
					.setMin(0);  
					
				Iterator<Entry<String, List<ModelData>>> it = result.entrySet().iterator();
				while (it.hasNext()) {
					Entry<String, List<ModelData>> e = it.next();
					Series s = chart.createSeries().setName(e.getKey());
					for (ModelData m : e.getValue()) {
						s.addPoint(new Point((Integer) m.get("volume")).setColor((String) m.get("background")));
					}
					chart.addSeries(s);
				}
				
				if (currentChart != null) cp.remove(currentChart);
				currentChart = chart;
				cp.add(currentChart);						
				layout();
				
				cp.getTopComponent().setEnabled(true);
				
				if (!paused && timer != null) timer.schedule(REFRESH);
			}

			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Histórico transportes", caught);
				cp.getTopComponent().setEnabled(true);
				if (timer != null) {
					timer.cancel();
					timer = null;
				}
			}
		});
	}
	
	@Override
	protected void onResize(int width, int height) {
		super.onResize(width, height);
		Scheduler.get().scheduleDeferred(new ScheduledCommand() {					
			@Override
			public void execute() {
				if (currentChart != null) currentChart.reflow();
			}
		});
	}
	
	public void setEventTypeFilters(String eventTypeFilters) { 
		this.eventCategoryFilters = eventTypeFilters;
		TabPanel panel = (TabPanel) getParent();
		if (panel.getSelectedItem() == this && !paused) draw();
	}

	public void setPaused(boolean paused) {
		this.paused = paused;
		if (timer != null) timer.cancel();
		if (!paused && timer != null) {
			timer.schedule(0);
		}
	}
	
}
