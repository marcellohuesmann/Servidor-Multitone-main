package com.sh.multitone.client.reports;

import org.moxieapps.gwt.highcharts.client.AxisTitle;
import org.moxieapps.gwt.highcharts.client.Chart;
import org.moxieapps.gwt.highcharts.client.Credits;
import org.moxieapps.gwt.highcharts.client.Exporting;
import org.moxieapps.gwt.highcharts.client.Legend;
import org.moxieapps.gwt.highcharts.client.Point;
import org.moxieapps.gwt.highcharts.client.Series;
import org.moxieapps.gwt.highcharts.client.ToolTip;
import org.moxieapps.gwt.highcharts.client.labels.AxisLabelsData;
import org.moxieapps.gwt.highcharts.client.labels.AxisLabelsFormatter;
import org.moxieapps.gwt.highcharts.client.labels.DataLabels;
import org.moxieapps.gwt.highcharts.client.labels.DataLabelsData;
import org.moxieapps.gwt.highcharts.client.labels.DataLabelsFormatter;
import org.moxieapps.gwt.highcharts.client.labels.Labels;
import org.moxieapps.gwt.highcharts.client.labels.YAxisLabels;
import org.moxieapps.gwt.highcharts.client.plotOptions.BarPlotOptions;
import org.moxieapps.gwt.highcharts.client.plotOptions.ColumnPlotOptions;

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

public class TransportsAverageDurationGraph extends ContentPanel implements GraphPanelInterface {
	private Chart currentChart;
	final GraphToolbar top = new GraphToolbar(this, ExportTypes.TRANSPORTS_AVG_DURATION);

	public TransportsAverageDurationGraph() {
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
		Multitone.svc.getTransportAverageDurationSeries(filter, new AsyncCallback<ListLoadResult<ModelData>>() {
			@Override
			public void onSuccess(ListLoadResult<ModelData> result) {
				int size = result.getData().size();
				String[] labels = new String[size];
				Number[] points = new Number[size];
				for (int i = 0; i < size; i++) {
					labels[i] = result.getData().get(i).get("sector");
					points[i] = result.getData().get(i).get("a");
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
				.setCredits(new Credits()  
					.setEnabled(false)
				)
				.setToolTip(new ToolTip()
					.setEnabled(false)
				)
				.setExporting(new Exporting()
					.setEnabled(false)
				)
				.setColumnPlotOptions(new ColumnPlotOptions().setDataLabels(new DataLabels().setFormatter(new DataLabelsFormatter() {					
					@Override
					public String format(DataLabelsData dataLabelsData) {
						return Tools.formatElapsedTime(dataLabelsData.getYAsLong());
					}
				})))
				.setLegend(new Legend().setEnabled(false));


				chart.getXAxis().setCategories(labels);  

				chart.getYAxis()						
				.setAxisTitle(new AxisTitle()  
					.setText("Tempo")  
					.setAlign(AxisTitle.Align.HIGH)
				)
				.setLabels(new YAxisLabels().setFormatter(new AxisLabelsFormatter() {					
					@Override
					public String format(AxisLabelsData axisLabelsData) {
						return Tools.formatElapsedTime(axisLabelsData.getValueAsLong());
					}
				}))
				.setMin(0);

				String[] colors = Tools.getColors();
				Series series = chart.createSeries().setName("Tempo médio");
				for (int i = 0; i < size; i++) {
					series
					.addPoint(new Point(points[i])
						.setColor(colors[i >= colors.length ? i % colors.length : i])
					)
					.setPlotOptions(new ColumnPlotOptions()
						.setDataLabels(new DataLabels()  
								.setEnabled(true)  
								.setAlign(Labels.Align.CENTER)
						)
					);
				}
				chart.addSeries(series);

				if (currentChart != null) remove(currentChart);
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
