package com.sh.multitone.client.reports;

import org.moxieapps.gwt.highcharts.client.AxisTitle;
import org.moxieapps.gwt.highcharts.client.Chart;
import org.moxieapps.gwt.highcharts.client.Credits;
import org.moxieapps.gwt.highcharts.client.Exporting;
import org.moxieapps.gwt.highcharts.client.Legend;
import org.moxieapps.gwt.highcharts.client.Point;
import org.moxieapps.gwt.highcharts.client.Series;
import org.moxieapps.gwt.highcharts.client.Style;
import org.moxieapps.gwt.highcharts.client.ToolTip;
import org.moxieapps.gwt.highcharts.client.events.SeriesLegendItemClickEvent;
import org.moxieapps.gwt.highcharts.client.events.SeriesLegendItemClickEventHandler;
import org.moxieapps.gwt.highcharts.client.labels.DataLabels;
import org.moxieapps.gwt.highcharts.client.labels.Labels;
import org.moxieapps.gwt.highcharts.client.labels.LegendLabelsData;
import org.moxieapps.gwt.highcharts.client.labels.LegendLabelsFormatter;
import org.moxieapps.gwt.highcharts.client.plotOptions.BarPlotOptions;
import org.moxieapps.gwt.highcharts.client.plotOptions.ColumnPlotOptions;
import org.moxieapps.gwt.highcharts.client.plotOptions.SeriesPlotOptions;

import com.extjs.gxt.ui.client.data.ListLoadResult;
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

public class ActivityVolumeGraph extends ContentPanel implements GraphPanelInterface {
	private Chart currentChart;
	final GraphToolbar top = new GraphToolbar(this, ExportTypes.ACTIVITY_VOLUME);

	public ActivityVolumeGraph() {
		assert(top != null);
		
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
		Multitone.svc.getActivityVolumeSeries(filter, new AsyncCallback<ListLoadResult<ModelData>>() {
			int total = 0;
			@Override
			public void onSuccess(ListLoadResult<ModelData> result) {
				int size = result.getData().size();
				String[] labels = new String[size];
				Number[] points = new Number[size];
				String[] colors = new String[size];				
				for (int i = 0; i < size; i++) {
					labels[i] = result.getData().get(i).get("event_type");
					points[i] = result.getData().get(i).get("volume");
					colors[i] = result.getData().get(i).get("background");
					total += points[i].intValue();
				}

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
					.setLabelsFormatter(new LegendLabelsFormatter() {						
						@Override
						public String format(LegendLabelsData legendLabelsData) {
							return "Volume total: " + total;
						}
					})
					.setLayout(Legend.Layout.VERTICAL)  
					.setAlign(Legend.Align.RIGHT)  
					.setVerticalAlign(Legend.VerticalAlign.TOP)  
//					.setX(-100)  
//					.setY(100)  
					.setFloating(true)  
					.setBorderWidth(1)  
					.setBackgroundColor("#FFFFFF")  
					.setShadow(true)
					.setSymbolHeight(0)
					.setSymbolWidth(0)
					.setSymbolPadding(0)
					.setItemHoverStyle(new Style()
						.setCursor("default")
						.setColor("#333")
					)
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
				.setSeriesPlotOptions(new SeriesPlotOptions()
					.setSeriesLegendItemClickEventHandler(new SeriesLegendItemClickEventHandler() {
						@Override
						public boolean onClick(
								SeriesLegendItemClickEvent seriesLegendItemClickEvent) {
							return false;
						}						
					})  
				);

				chart.getXAxis().setCategories(labels);  

				chart.getYAxis()						
				.setAxisTitle(new AxisTitle()  
					.setText("Volume")  
					.setAlign(AxisTitle.Align.HIGH)
				);  
				if (total == 0)
					chart.getYAxis().setMax(10);

				Series series = chart.createSeries().setName("Volume");
				for (int i = 0; i < size; i++) {
					series
					.addPoint(new Point(points[i])
						.setColor(colors[i])
					)
					.setPlotOptions(new ColumnPlotOptions()
						.setDataLabels(new DataLabels()  
								.setEnabled(true)  
								.setAlign(Labels.Align.CENTER)
						)
					);
				}
				chart.addSeries(series);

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
