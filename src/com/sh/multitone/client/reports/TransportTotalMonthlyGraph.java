package com.sh.multitone.client.reports;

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

import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.google.gwt.core.client.GWT;
import com.google.gwt.core.client.Scheduler;
import com.google.gwt.core.client.Scheduler.ScheduledCommand;
import com.google.gwt.user.client.Window;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.client.reports.GraphToolbar.GraphPanelInterface;
import com.sh.multitone.shared.ExportSettings;
import com.sh.multitone.shared.ExportSettings.ExportTypes;
import com.sh.multitone.shared.GraphFilter;

public class TransportTotalMonthlyGraph extends ContentPanel implements GraphPanelInterface {
	private Chart currentChart;
	private GraphToolbar top = new GraphToolbar(this, ExportTypes.TRANSPORTS_TOTAL_MONTH);
	
	public TransportTotalMonthlyGraph() {
		setHeaderVisible(false);
		setBodyBorder(true);
		setFrame(true);
		setLayout(new FitLayout());
		setTopComponent(top);		
	}

	@Override
	protected void onResize(int width, int height) {
		super.onResize(width, height);
		Scheduler.get().scheduleDeferred(new ScheduledCommand() {					
			@Override
			public void execute() {
				if (currentChart != null)
					currentChart.reflow();
			}
		});
	}

	@Override
	public void draw() {
		GraphFilter filter = top.getFilter();
		if (filter == null) {
			return;
		}
		top.setEnabled(false);
		Multitone.svc.getTransportTotalMonthlySeries(filter, new AsyncCallback<List<ModelData>>() {					
			@Override
			public void onSuccess(final List<ModelData> result) {
				Chart chart = new Chart()
				.setType(Series.Type.LINE)  
				.setChartTitleText(ReportsMenu.currentReportTitle)  
				.setBarPlotOptions(new BarPlotOptions()  
					.setDataLabels(new DataLabels()  
						.setEnabled(false)  
					)  
				)  
				.setLegend(new Legend()  
					.setEnabled(true)
				)
				.setToolTip(new ToolTip()
					.setEnabled(true	)
				)
				.setCredits(new Credits()  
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
				
				List<String> dateList = new ArrayList<String>();
				List<Number> finishedList = new ArrayList<Number>();
				List<Number> canceledList = new ArrayList<Number>();
				for (ModelData m : result) {
					dateList.add((String) m.get("date"));
					finishedList.add((Integer) m.get("finished"));
					canceledList.add((Integer) m.get("canceled"));
				}
				String[] dates = new String[dateList.size()];
				dateList.toArray(dates);
				Number[] finished = new Number[finishedList.size()];
				finishedList.toArray(finished);
				Number[] canceled = new Number[canceledList.size()];
				canceledList.toArray(canceled);
								
				chart.getXAxis()
					.setCategories(dates);  

				chart.getYAxis()						
					.setAxisTitle(new AxisTitle()  
						.setText("Total")  
						.setAlign(AxisTitle.Align.HIGH)
					)
					.setMin(0);

				chart.addSeries(chart.createSeries().
						setName("Chamados").
						setPoints(finished));
				chart.addSeries(chart.createSeries().
						setName("Cancelados").
						setPoints(canceled));												
				if (currentChart != null)
					remove(currentChart);
				currentChart = chart;
				add(currentChart);						
				layout();
				
				top.setEnabled(true);
			}

			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException(getHeadingHtml(), caught);
				top.setEnabled(true);
			}
		});
	}

	@Override
	public void print(Button b) {
		currentChart.print();
	}

	@Override
	public void export(final Button b, final ExportSettings settings) {
		b.setEnabled(false);
		Multitone.svc.getGraphTsv(settings, new AsyncCallback<String>() {
			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Erro ao gerar " + settings.format + " " + settings.export.getHeader(), caught);
				b.setEnabled(true);
			}

			@Override
			public void onSuccess(String result) {
				Window.open(GWT.getModuleBaseURL() + result, "_self", "");
				b.setEnabled(true);
			}
		});		
	}
}
