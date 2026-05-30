package com.sh.multitone.client.reports;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.store.GroupingStore;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.widget.Composite;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.grid.AggregationRenderer;
import com.extjs.gxt.ui.client.widget.grid.AggregationRowConfig;
import com.extjs.gxt.ui.client.widget.grid.ColumnConfig;
import com.extjs.gxt.ui.client.widget.grid.ColumnData;
import com.extjs.gxt.ui.client.widget.grid.ColumnModel;
import com.extjs.gxt.ui.client.widget.grid.Grid;
import com.extjs.gxt.ui.client.widget.grid.GridCellRenderer;
import com.extjs.gxt.ui.client.widget.grid.GroupSummaryView;
import com.extjs.gxt.ui.client.widget.grid.SummaryColumnConfig;
import com.extjs.gxt.ui.client.widget.grid.SummaryRenderer;
import com.extjs.gxt.ui.client.widget.grid.SummaryType;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.google.gwt.core.client.GWT;
import com.google.gwt.i18n.client.NumberFormat;
import com.google.gwt.user.client.Window;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.client.reports.GraphToolbar.GraphPanelInterface;
import com.sh.multitone.shared.ExportSettings;
import com.sh.multitone.shared.ExportSettings.ExportTypes;
import com.sh.multitone.shared.GraphFilter;

public class CleaningAvgGrid extends Composite implements GraphPanelInterface {	
	private GroupingStore<ModelData> store = new GroupingStore<ModelData>(); 
	private GraphToolbar top = new GraphToolbar(this, ExportTypes.CLEANING_AVG);

	public CleaningAvgGrid() {	
	    store.groupBy("building");  
	    
		SummaryColumnConfig<Integer> wing = new SummaryColumnConfig<Integer>("wing", "Ala", 65);
		wing.setSummaryType(SummaryType.COUNT);  
	    wing.setSummaryRenderer(new SummaryRenderer() {  
	      public String render(Number value, Map<String, Number> data) {  
	        return "Total unidade";  
	      }  
	    });  

	    SummaryColumnConfig<Double> count = new SummaryColumnConfig<Double>("count", "Limpezas", 65);
		count.setSummaryType(SummaryType.SUM);  
	    count.setSummaryRenderer(new SummaryRenderer() {  
	      public String render(Number value, Map<String, Number> data) {  
	        return value.intValue() + "";  
	      }  
	    });  
	    count.setAlignment(HorizontalAlignment.CENTER);
	    count.setGroupable(false);
	    
	    GridCellRenderer<ModelData> renderer = new GridCellRenderer<ModelData>() {			
			@Override
			public Object render(ModelData model, String property, ColumnData config,
					int rowIndex, int colIndex, ListStore<ModelData> store,
					Grid<ModelData> grid) {
				Number n = model.get(property);
				return Tools.formatElapsedTime(n.longValue());
			}
		};
		
		SummaryColumnConfig<Double> min = new SummaryColumnConfig<Double>("min", "Tempo mínimo", 65);
		min.setSummaryType(SummaryType.MIN);  
	    min.setSummaryRenderer(new SummaryRenderer() {  
	      public String render(Number value, Map<String, Number> data) {  
	        return Tools.formatElapsedTime(value.longValue());  
	      }  
	    });  
	    min.setRenderer(renderer);
	    min.setAlignment(HorizontalAlignment.CENTER);
	    min.setHidden(true);
	    
		SummaryColumnConfig<Double> max = new SummaryColumnConfig<Double>("max", "Tempo máximo", 65);
		max.setSummaryType(SummaryType.MAX);  
	    max.setSummaryRenderer(new SummaryRenderer() {  
	      public String render(Number value, Map<String, Number> data) {  
	        return Tools.formatElapsedTime(value.longValue());  
	      }  
	    });  
	    max.setRenderer(renderer);
	    max.setAlignment(HorizontalAlignment.CENTER);
	    max.setHidden(true);
	    
		SummaryColumnConfig<Double> avg = new SummaryColumnConfig<Double>("avg", "Tempo médio", 65);
		avg.setSummaryType(SummaryType.AVG);  
	    avg.setSummaryRenderer(new SummaryRenderer() {  
	      public String render(Number value, Map<String, Number> data) {  
	        return Tools.formatElapsedTime(value.longValue());  
	      }  
	    });  
	    avg.setRenderer(renderer);
	    avg.setAlignment(HorizontalAlignment.CENTER);
	    
	    List<ColumnConfig> configs = new ArrayList<ColumnConfig>();
		configs.add(wing);
		configs.add(count);
		configs.add(min);
		configs.add(max);
		configs.add(avg);
				
		ColumnModel cm = new ColumnModel(configs);
		
		AggregationRowConfig<ModelData> total = new AggregationRowConfig<ModelData>();
		total.setHtml("wing", "Total");
		
		AggregationRenderer<ModelData> aggregationRenderer = new AggregationRenderer<ModelData>() {			
			@Override
			public Object render(Number value, int colIndex, Grid<ModelData> grid, ListStore<ModelData> store) {
				try {
					return Tools.formatElapsedTime(value.longValue());
				} catch (Exception e) {
					return value == null ? "" : value + "";
				}
			}
		};
		total.setSummaryType("count", SummaryType.SUM);
		total.setSummaryFormat("count", NumberFormat.getFormat("0"));
		total.setSummaryType("min", SummaryType.MIN);
		total.setRenderer("min", aggregationRenderer);
		total.setSummaryType("max", SummaryType.MAX);
		total.setRenderer("max", aggregationRenderer);
		total.setSummaryType("avg", SummaryType.AVG);
		total.setRenderer("avg", aggregationRenderer);		
		
		cm.addAggregationRow(total);
		
		GroupSummaryView summary = new GroupSummaryView();  
	    summary.setForceFit(true);  
	    summary.setShowGroupedColumn(false);  
	    summary.setEnableGroupingMenu(false);
	    summary.setEnableNoGroups(false);
	    
		final Grid<ModelData> grid = new Grid<ModelData>(store, cm);
		grid.addStyleName("cleaning-avg");
		grid.disableTextSelection(false);
		grid.setView(summary);
		grid.getView().setEmptyText("Não há dados a exibir");
		grid.setBorders(true);
		Tools.disallowHideColumns(grid);
		
		ContentPanel cp = new ContentPanel();
		cp.setBodyBorder(true);
		cp.setFrame(true);
		cp.setHeaderVisible(false);
		cp.setLayout(new FitLayout());
		cp.add(grid);		
		cp.setTopComponent(top);
		initComponent(cp);
				
	}

	@Override
	public void draw() {
		GraphFilter filter = top.getFilter();
		if (filter == null) {
			return;
		}
		Multitone.svc.getCleaningAvg(filter, new AsyncCallback<List<ModelData>>() {
			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Registro de limpeza", caught);
			}

			@Override
			public void onSuccess(List<ModelData> result) {
				store.removeAll();
				store.add(result);
			}					
		});				
	}

	@Override
	public void print(Button b) {
		downloadFile(b, null);
	}

	@Override
	public void export(Button b, ExportSettings settings) {
		downloadFile(b, settings);
	}
	
	private void downloadFile(final Button b, ExportSettings settings) {
		GraphFilter filter = top.getFilter();
		if (filter == null) {
			return;
		}
		b.setEnabled(false);
		Multitone.svc.getReportFile(ExportTypes.CLEANING_AVG, settings, filter, new AsyncCallback<String>() {
			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Erro ao gerar arquivo", caught);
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