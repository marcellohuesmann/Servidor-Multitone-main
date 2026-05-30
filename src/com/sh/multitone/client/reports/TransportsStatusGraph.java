package com.sh.multitone.client.reports;

import org.moxieapps.gwt.highcharts.client.Chart;
import org.moxieapps.gwt.highcharts.client.Credits;
import org.moxieapps.gwt.highcharts.client.Exporting;
import org.moxieapps.gwt.highcharts.client.Point;
import org.moxieapps.gwt.highcharts.client.Series;
import org.moxieapps.gwt.highcharts.client.ToolTip;
import org.moxieapps.gwt.highcharts.client.plotOptions.PiePlotOptions;

import com.extjs.gxt.ui.client.data.ListLoadResult;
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

public class TransportsStatusGraph extends ContentPanel implements GraphPanelInterface {
	private Chart currentChart;
	final GraphToolbar top = new GraphToolbar(this, ExportTypes.TRANSPORTS_STATUS);

	public TransportsStatusGraph() {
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
		Multitone.svc.getTransportStatusSeries(filter, new AsyncCallback<ListLoadResult<ModelData>>() {
			@Override
			public void onSuccess(ListLoadResult<ModelData> result) {				
				Chart chart = new Chart()
				.setType(Series.Type.PIE)  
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

				int i = 0;
				for (ModelData m : result.getData()) {
					int total = m.get("Total");
					Series s = chart.createSeries();
					switch (i) {
					case 0:
						s.setName("Total");
						s.setPlotOptions(new PiePlotOptions().setSize(.3f).setInnerSize(.5f));
						break;
					case 1:
						s.setName("Diurno");
						s.setPlotOptions(new PiePlotOptions().setCenter(.2f,.5f).setSize(.3f).setInnerSize(.5f));
						break;
					default:
						s.setName("Noturno");
						s.setPlotOptions(new PiePlotOptions().setCenter(.8f,.5f).setSize(.3f).setInnerSize(.5f));
						break;
					}
					for (String label : m.getPropertyNames()) {
						if (label.equals("Total")) continue;
						int value = (Integer) m.get(label);
						s.addPoint(new Point(value).setName(label + " (" + value + "): " + NumberFormat.getFormat("0.00").format((double) value/total * 100 ) + "%"));
					}
					s.setOption("/title/format","<b>{name}</b><br>" + total);
					s.setOption("/title/align","center");
					s.setOption("/title/verticalAlign","middle");
					chart.addSeries(s);
					i++;
				}
				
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
