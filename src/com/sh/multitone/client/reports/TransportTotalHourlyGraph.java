package com.sh.multitone.client.reports;

import java.util.List;

import org.moxieapps.gwt.highcharts.client.AxisTitle;
import org.moxieapps.gwt.highcharts.client.Chart;
import org.moxieapps.gwt.highcharts.client.Credits;
import org.moxieapps.gwt.highcharts.client.Exporting;
import org.moxieapps.gwt.highcharts.client.Legend;
import org.moxieapps.gwt.highcharts.client.Series;
import org.moxieapps.gwt.highcharts.client.ToolTip;
import org.moxieapps.gwt.highcharts.client.ToolTipData;
import org.moxieapps.gwt.highcharts.client.ToolTipFormatter;
import org.moxieapps.gwt.highcharts.client.Series.Type;
import org.moxieapps.gwt.highcharts.client.labels.DataLabels;
import org.moxieapps.gwt.highcharts.client.labels.DataLabelsData;
import org.moxieapps.gwt.highcharts.client.labels.DataLabelsFormatter;
import org.moxieapps.gwt.highcharts.client.plotOptions.BarPlotOptions;
import org.moxieapps.gwt.highcharts.client.plotOptions.LinePlotOptions;
import org.moxieapps.gwt.highcharts.client.plotOptions.SplinePlotOptions;

import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.google.gwt.core.client.GWT;
import com.google.gwt.core.client.Scheduler;
import com.google.gwt.core.client.Scheduler.ScheduledCommand;
import com.google.gwt.i18n.client.NumberFormat;
import com.google.gwt.user.client.Window;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.client.reports.GraphToolbar.GraphPanelInterface;
import com.sh.multitone.shared.ExportSettings;
import com.sh.multitone.shared.ExportSettings.ExportTypes;
import com.sh.multitone.shared.GraphFilter;

public class TransportTotalHourlyGraph extends ContentPanel implements GraphPanelInterface {
	private Chart currentChart;
	private GraphToolbar top = new GraphToolbar(this, ExportTypes.TRANSPORTS_TOTAL_HOUR);
	
	public TransportTotalHourlyGraph() {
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
		Multitone.svc.getTransportTotalHourlySeries(filter, new AsyncCallback<List<ModelData>>() {					
			@Override
			public void onSuccess(final List<ModelData> result) {
				Chart chart = new Chart()
				.setType(Series.Type.LINE)  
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
				.setToolTip(new ToolTip()
					.setEnabled(true)
					.setFormatter(new ToolTipFormatter() {								
						@Override
						public String format(ToolTipData toolTipData) {
							if (!toolTipData.getSeriesName().equals("Média")) return null;
							int h = (int) toolTipData.getXAsLong();
							return "Dias: <b>" + result.get(h).get("days") + "</b><br>" + 
								   "Média: <b>" + NumberFormat.getFormat("0.00").format(toolTipData.getYAsDouble()) + "</b>";
						}
				}))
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
				
				int total = 0;
				String[] labels = new String[24];
				Number[] points = new Number[24];
				Number[] avg = new Number[24];
				for (int i = 0; i < 24; i++) {
					int p = (Integer) result.get(i).get("volume");
					total += p;
					labels[i] = i + "";
					points[i] = p;
					avg[i] = (Double) result.get(i).get("avg_volume");
				}
				
				chart.getXAxis()
					.setCategories(labels);  

				chart.getYAxis()						
					.setAxisTitle(new AxisTitle()  
						.setText("Chamados")  
						.setAlign(AxisTitle.Align.MIDDLE)
					)
					.setMin(0);
				chart.getYAxis(1)
					.setAxisTitle(new AxisTitle()
						.setText("Média")
						.setAlign(AxisTitle.Align.MIDDLE)
					)
					.setMin(0)
					.setOpposite(true);

				if (total == 0)
					chart.getYAxis().setMax(10);
				
				chart.addSeries(chart.createSeries().
						setName("Chamados").
						setPoints(points));
				chart.addSeries(chart.createSeries().
						setName("Média").
						setType(Type.SPLINE).
						setPoints(avg).						
						setPlotOptions(
								new SplinePlotOptions().
								setDataLabels(
										new DataLabels().
										setEnabled(true).
										setFormatter(new DataLabelsFormatter() {											
											@Override
											public String format(DataLabelsData dataLabelsData) {
												return NumberFormat.getFormat("0.00").format(dataLabelsData.getYAsDouble());
											}
										}))).
						setYAxis(1));
												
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
