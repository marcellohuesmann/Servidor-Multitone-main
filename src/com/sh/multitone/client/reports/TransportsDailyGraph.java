package com.sh.multitone.client.reports;

import org.moxieapps.gwt.highcharts.client.AxisTitle;
import org.moxieapps.gwt.highcharts.client.Chart;
import org.moxieapps.gwt.highcharts.client.Credits;
import org.moxieapps.gwt.highcharts.client.Exporting;
import org.moxieapps.gwt.highcharts.client.Point;
import org.moxieapps.gwt.highcharts.client.Series;
import org.moxieapps.gwt.highcharts.client.Series.Type;
import org.moxieapps.gwt.highcharts.client.ToolTip;
import org.moxieapps.gwt.highcharts.client.labels.DataLabels;
import org.moxieapps.gwt.highcharts.client.labels.Labels;
import org.moxieapps.gwt.highcharts.client.plotOptions.AreaPlotOptions;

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

public class TransportsDailyGraph extends ContentPanel implements GraphPanelInterface {
	private Chart currentChart;
	final GraphToolbar top = new GraphToolbar(this, ExportTypes.TRANSPORTS_DAILY);

	public TransportsDailyGraph() {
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
		Multitone.svc.getTransportDailySeries(filter, new AsyncCallback<ListLoadResult<ModelData>>() {
			int total = 0;
			@Override
			public void onSuccess(ListLoadResult<ModelData> result) {
				int size = result.getData().size();
				String[] labels = new String[size];
				Number[] dayPoints = new Number[size];
				Number[] nightPoints = new Number[size];
				Number[] totalPoints = new Number[size];
				for (int i = 0; i < size; i++) {
					labels[i] = result.getData().get(i).get("date");
					labels[i] = labels[i].substring(0, labels[i].length() - 5);
					dayPoints[i] = result.getData().get(i).get("day");
					nightPoints[i] = result.getData().get(i).get("night");
					totalPoints[i] = result.getData().get(i).get("total");
					total += totalPoints[i].intValue();
				}

				Chart chart = new Chart()
				.setType(Series.Type.AREA)  
				.setChartTitleText(ReportsMenu.currentReportTitle)  
				.setChartSubtitleText(top.getSelectionText())  
				.setCredits(new Credits()  
					.setEnabled(false)
				)
				.setToolTip(new ToolTip()
					.setEnabled(false)
				)
				.setExporting(new Exporting()
					.setEnabled(false)
				);

				chart.getXAxis().setCategories(labels);  

				chart.getYAxis()						
				.setAxisTitle(new AxisTitle()  
					.setText("Volume")  
					.setAlign(AxisTitle.Align.HIGH)
				);  
				if (total == 0) chart.getYAxis().setMax(10);

				Series daySeries = chart.createSeries().setName("Diurno");
				Series nightSeries = chart.createSeries().setName("Noturno");
				Series totalSeries = chart.createSeries().setName("Total");
				for (int i = 0; i < size; i++) {
					daySeries.addPoint(new Point(dayPoints[i]));					
					nightSeries.addPoint(new Point(nightPoints[i]));					
					totalSeries.addPoint(new Point(totalPoints[i]));
				}
				daySeries
				.setPlotOptions(new AreaPlotOptions()
					.setDataLabels(new DataLabels()  
							.setEnabled(true)  
							.setAlign(Labels.Align.CENTER)
					)
					.setColor("#4457FD")
				);				
				nightSeries
				.setPlotOptions(new AreaPlotOptions()
					.setDataLabels(new DataLabels()  
						.setEnabled(true)  
						.setAlign(Labels.Align.CENTER)
					)
					.setColor("#717074")
					.setFillOpacity(0.5)
				);
				totalSeries
				.setType(Type.LINE)
				.setPlotOptions(new AreaPlotOptions()
					.setDataLabels(new DataLabels()  
						.setEnabled(true)  
						.setAlign(Labels.Align.CENTER)
					)
					.setColor("#90ED7D")
				);
				chart.addSeries(daySeries);
				chart.addSeries(nightSeries);
				chart.addSeries(totalSeries);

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
