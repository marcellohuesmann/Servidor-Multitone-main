package com.sh.multitone.client.reports;

import org.moxieapps.gwt.highcharts.client.AxisTitle;
import org.moxieapps.gwt.highcharts.client.Chart;
import org.moxieapps.gwt.highcharts.client.Credits;
import org.moxieapps.gwt.highcharts.client.Exporting;
import org.moxieapps.gwt.highcharts.client.Legend;
import org.moxieapps.gwt.highcharts.client.Series;
import org.moxieapps.gwt.highcharts.client.labels.DataLabels;
import org.moxieapps.gwt.highcharts.client.plotOptions.BarPlotOptions;
import org.moxieapps.gwt.highcharts.client.plotOptions.ColumnPlotOptions;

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
import com.sh.multitone.shared.CategorySeriesData;
import com.sh.multitone.shared.ExportSettings;
import com.sh.multitone.shared.ExportSettings.ExportTypes;
import com.sh.multitone.shared.GraphFilter;

public class TransportsHandsetsGraph extends ContentPanel implements GraphPanelInterface {
	private Chart currentChart;
	private GraphToolbar top = new GraphToolbar(this, ExportTypes.TRANSPORTS_HANDSETS);
	
	public TransportsHandsetsGraph() {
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
		Multitone.svc.getTransportHandsetSeries(filter, new AsyncCallback<CategorySeriesData>() {					
			@Override
			public void onSuccess(CategorySeriesData result) {
				
				Chart chart = new Chart()
				.setType(Series.Type.COLUMN)				
				.setChartTitleText(ReportsMenu.currentReportTitle)  
				.setChartSubtitleText(top.getSelectionText())  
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
				.setExporting(new Exporting()
					.setEnabled(false)
				);  

				String[] categories = new String[result.categories.size()];
				categories = result.categories.toArray(categories);
				chart.getXAxis().setCategories(categories);  

				chart.getYAxis()						
				.setAxisTitle(new AxisTitle()  
					.setText("Total")  
					.setAlign(AxisTitle.Align.HIGH)
					.setRotation(0)
				);

				String colors[] = {"#3366FD", "#04FC06", "#FE0201"};
				int c = 0;
				for (String key : result.series.keySet()) {
					Series s = chart.createSeries()
							.setName(key)
							.setPlotOptions(new ColumnPlotOptions()
								.setColor(colors[c++])
							);
					for (Integer p : result.series.get(key)) {
						s.addPoint(p);
					}
					chart.addSeries(s);
				}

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
