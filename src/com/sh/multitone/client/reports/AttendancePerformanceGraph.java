package com.sh.multitone.client.reports;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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
import org.moxieapps.gwt.highcharts.client.plotOptions.ColumnPlotOptions;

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

public class AttendancePerformanceGraph extends ContentPanel implements GraphPanelInterface {
	private Chart currentChart;
	private GraphToolbar top = new GraphToolbar(this, ExportTypes.ATTENDANCE_PERFORMANCE);
	
	public AttendancePerformanceGraph() {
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
		Multitone.svc.getAttendancePerformanceSeries(filter, new AsyncCallback<Map<Integer,List<ModelData>>>() {					
			@Override
			public void onSuccess(Map<Integer, List<ModelData>> result) {
				
				final Map<String, Integer> totals = new HashMap<String, Integer>();
				for (ModelData m : result.get(0)) {
					totals.put((String) m.get("event_type"), (Integer) m.get("volume"));
				}

				final String[] categories = new String[result.keySet().size() - 1];
				int i = 0;
				String last = "";
				for (Integer limit : result.keySet()) {
					if (limit == 0)
						continue;
					else if (limit == -1)
						categories[i++] = "> " + last;
					else {
						last = Tools.formatElapsedTime((long) limit);
						last = last.replace(":", "'");
						last += "\"";
						categories[i++] = "≤ " + last;
					}
				}

				final Map<String, List<ModelData>> series = new LinkedHashMap<String, List<ModelData>>();
				for (Integer key : result.keySet()) {
					if (key == 0)
						continue;
					List<ModelData> models = result.get(key);
					for (ModelData model : models) {
						String eventType = (String) model.get("event_type");
						List<ModelData> serie = series.get(eventType);
						if (serie == null) {
							serie = new ArrayList<ModelData>();
							series.put(eventType, serie);
						}
						serie.add(model);
					}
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
					.setLayout(Legend.Layout.VERTICAL)  
					.setAlign(Legend.Align.RIGHT)  
					.setVerticalAlign(Legend.VerticalAlign.TOP)  
//					.setX(-100)  
//					.setY(100)  
					.setFloating(true)  
					.setBorderWidth(1)  
					.setBackgroundColor("#FFFFFF")  
					.setShadow(true)
				)  
				.setCredits(new Credits()  
					.setEnabled(false)
				)
				.setToolTip(new ToolTip()  
					.setFormatter(new ToolTipFormatter() {  
						public String format(ToolTipData toolTipData) {
							int index = Arrays.asList(categories).indexOf(toolTipData.getXAsString());
							int total = totals.get(toolTipData.getSeriesName());
							int value = series.get(toolTipData.getSeriesName()).get(index).get("volume");
							return toolTipData.getSeriesName() + ": " + 
									NumberFormat.getFormat("0.00").format(toolTipData.getYAsDouble()) + "% "+
									"(" + value + "/" + total+ ")";
						}  
					})  
				)
				.setExporting(new Exporting()
					.setEnabled(false)
				);  

				chart.getXAxis().setCategories(categories);  

				chart.getYAxis()						
				.setAxisTitle(new AxisTitle()  
					.setText("%")  
					.setAlign(AxisTitle.Align.HIGH)
					.setRotation(0)
				)  
				.setMax(100);

				for (String key : series.keySet()) {
					List<ModelData> models = series.get(key);
					Series s = chart.createSeries().setName(key);
					String color = null;
					for (ModelData m : models) {
						if (color == null)
							color = m.get("background");
						int total = totals.get(m.get("event_type"));
						int volume = m.get("volume");
						Number p = total == 0 ? 0 : ( volume / (float) total * 100.f);

						s.addPoint(new Point(p))
						.setPlotOptions(new ColumnPlotOptions()  
							.setDataLabels(new DataLabels()  
								.setEnabled(false)
							)
						);					
					}
					s.setPlotOptions(new ColumnPlotOptions()
						.setColor(color)
					);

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
