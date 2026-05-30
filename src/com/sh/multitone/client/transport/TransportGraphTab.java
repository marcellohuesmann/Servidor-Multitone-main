package com.sh.multitone.client.transport;

import java.util.ArrayList;
import java.util.List;

import org.moxieapps.gwt.highcharts.client.AxisTitle;
import org.moxieapps.gwt.highcharts.client.Chart;
import org.moxieapps.gwt.highcharts.client.Credits;
import org.moxieapps.gwt.highcharts.client.Exporting;
import org.moxieapps.gwt.highcharts.client.Legend;
import org.moxieapps.gwt.highcharts.client.Series;
import org.moxieapps.gwt.highcharts.client.ToolTip;
import org.moxieapps.gwt.highcharts.client.labels.DataLabels;
import org.moxieapps.gwt.highcharts.client.plotOptions.BarPlotOptions;
import org.moxieapps.gwt.highcharts.client.plotOptions.LinePlotOptions;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.ComponentEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.Label;
import com.extjs.gxt.ui.client.widget.TabItem;
import com.extjs.gxt.ui.client.widget.button.ToggleButton;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.extjs.gxt.ui.client.widget.toolbar.ToolBar;
import com.google.gwt.core.client.Scheduler;
import com.google.gwt.core.client.Scheduler.ScheduledCommand;
import com.google.gwt.user.client.Timer;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.KeyValueModel;

public class TransportGraphTab extends TabItem {
	private int hours = 24;
	private String label = "1D";
	private Chart currentChart;
	private Timer timer;
	private boolean paused;
	private ContentPanel cp = new ContentPanel();
	private final static int REFRESH = 30000;
	
	public TransportGraphTab() {
		setText("Gráfico");
		setLayout(new FitLayout());
		
		final ToolBar top = new ToolBar();
		top.setAlignment(HorizontalAlignment.CENTER);
		top.add(new Label("Histórico de transportes: "));		
		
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
				TransportGraphTab.this.hours = kv.getKey();
				TransportGraphTab.this.label = kv.getValue();
				draw();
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
		
		cp.setHeaderVisible(false);
		cp.setLayout(new FitLayout());
		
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
		Multitone.svc.getTransportGraph(hours, new AsyncCallback<List<Integer>>() {					
			@Override
			public void onSuccess(List<Integer> result) {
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
					.setEnabled(false)
				)
				.setCredits(new Credits()  
					.setEnabled(false)
				)
				.setToolTip(new ToolTip()
					.setEnabled(false)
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
				
				int total = 0;
				String[] labels = new String[24];
				Number[] points = new Number[24];
				int h = 0;
				for (int i = 0; i < 24; i++) {
					total += result.get(i);
					labels[i] = "" + h++;
					points[i] = result.get(i);
				}
				
				chart.getXAxis()
					.setCategories(labels);  

				chart.getYAxis()						
					.setAxisTitle(new AxisTitle()  
						.setText("Atividade")  
						.setAlign(AxisTitle.Align.HIGH)
					)
					.setMin(0);  
				if (total == 0)
					chart.getYAxis().setMax(10);
				
				chart.addSeries(chart.createSeries().setPoints(points));						
												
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
	
	public void setPaused(boolean paused) {
		this.paused = paused;
		if (timer != null) timer.cancel();
		if (!paused && timer != null) {
			timer.schedule(0);
		}
	}
}
