package com.sh.multitone.client.reports;

import java.util.ArrayList;
import java.util.List;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.Style.SortDir;
import com.extjs.gxt.ui.client.data.BaseFilterPagingLoadConfig;
import com.extjs.gxt.ui.client.data.BasePagingLoadConfig;
import com.extjs.gxt.ui.client.data.BasePagingLoader;
import com.extjs.gxt.ui.client.data.FilterPagingLoadConfig;
import com.extjs.gxt.ui.client.data.ListLoadResult;
import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.data.PagingLoadResult;
import com.extjs.gxt.ui.client.data.PagingLoader;
import com.extjs.gxt.ui.client.data.RpcProxy;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.widget.Composite;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.grid.ColumnConfig;
import com.extjs.gxt.ui.client.widget.grid.ColumnData;
import com.extjs.gxt.ui.client.widget.grid.ColumnModel;
import com.extjs.gxt.ui.client.widget.grid.Grid;
import com.extjs.gxt.ui.client.widget.grid.GridCellRenderer;
import com.extjs.gxt.ui.client.widget.grid.filters.GridFilters;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.PagingToolBarEx;
import com.sh.multitone.client.Tools;
import com.sh.multitone.client.reports.ReportsMenu.ReportsMenuOptions;
import com.sh.multitone.shared.ExportSettings.ExportTypes;

public class CleaningNocAvgGrid extends Composite {	
	private static final String GRID_NAME = ReportsMenu.currentReportToken;
	
	public CleaningNocAvgGrid() {
		final Button btnPrint = new Button("Gerar PDF");	
		final Button btnExport = new Button("Exportar");

		RpcProxy<ListLoadResult<ModelData>> proxy = new RpcProxy<ListLoadResult<ModelData>>() {
			@Override
			public void load(Object loadConfig, final AsyncCallback<ListLoadResult<ModelData>> callback) {
				Multitone.svc.getCleaningNocAvg((FilterPagingLoadConfig) loadConfig, new AsyncCallback<PagingLoadResult<ModelData>>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException(ReportsMenuOptions.CLEANING_NOC_AVG.desc, caught);
						callback.onFailure(caught);
					}

					@Override
					public void onSuccess(PagingLoadResult<ModelData> result) {
						callback.onSuccess(result);
						btnPrint.setEnabled(!result.getData().isEmpty());
						btnExport.setEnabled(btnPrint.isEnabled());
					}

				});
			}
		};

		final PagingLoader<PagingLoadResult<ModelData>> loader = new BasePagingLoader<PagingLoadResult<ModelData>>(proxy) {
			@Override
			protected Object newLoadConfig() {
				BasePagingLoadConfig config = new BaseFilterPagingLoadConfig();
				return config;
			}			
		};
		loader.setRemoteSort(true);
		loader.setSortField("sp");
		loader.setSortDir(SortDir.DESC);

		final ListStore<ModelData> store = new ListStore<ModelData>(loader);

		GridCellRenderer<ModelData> renderer = new GridCellRenderer<ModelData>() {
			@Override
			public Object render(ModelData model, String property,
					ColumnData config, int rowIndex, int colIndex,
					ListStore<ModelData> store, Grid<ModelData> grid) {

				if (property.equals("ag_l") || property.equals("l") || 
						property.equals("ag_p") || property.equals("p") || 
						property.equals("ag_m") || property.equals("m") ||
						property.equals("t")) {
					return model.get(property + "_time");
				}
				return null;
			}
		};

		GridFilters filters = new GridFilters();
		filters.getMessages().setFilterText("Filtro");
		filters.setLocal(false);  

		List<ColumnConfig> configs = new ArrayList<ColumnConfig>();
		ColumnConfig column = new ColumnConfig("sp", "Data", 80);
		configs.add(column);
		filters.addFilter(Tools.createStringFilter("sp"));

		column = new ColumnConfig("ag_l", "Ag. higienização", 150);
		column.setRenderer(renderer);
		column.setAlignment(HorizontalAlignment.CENTER);
		configs.add(column);
		filters.addFilter(Tools.createNumericFilter("ag_l"));

		column = new ColumnConfig("l", "Higienização", 150);
		column.setRenderer(renderer);
		column.setAlignment(HorizontalAlignment.CENTER);
		configs.add(column);
		filters.addFilter(Tools.createNumericFilter("l"));

		column = new ColumnConfig("ag_p", "Ag. pós-limpeza", 150);
		column.setRenderer(renderer);
		column.setAlignment(HorizontalAlignment.CENTER);
		configs.add(column);
		filters.addFilter(Tools.createNumericFilter("ag_p"));

		column = new ColumnConfig("p", "Pós-limpeza", 150);
		column.setRenderer(renderer);
		column.setAlignment(HorizontalAlignment.CENTER);
		configs.add(column);
		filters.addFilter(Tools.createNumericFilter("p"));

		column = new ColumnConfig("ag_m", "Ag. manutenção", 150);
		column.setHidden(true);
		column.setRenderer(renderer);
		column.setAlignment(HorizontalAlignment.CENTER);
		configs.add(column);
		filters.addFilter(Tools.createNumericFilter("ag_m"));
		
		column = new ColumnConfig("m", "Manutenção", 150);
		column.setHidden(true);
		column.setRenderer(renderer);
		column.setAlignment(HorizontalAlignment.CENTER);
		configs.add(column);
		filters.addFilter(Tools.createNumericFilter("m"));

		column = new ColumnConfig("t", "Total", 150);
		column.setRenderer(renderer);
		column.setAlignment(HorizontalAlignment.CENTER);
		configs.add(column);
		filters.addFilter(Tools.createNumericFilter("t"));

		ColumnModel cm = new ColumnModel(configs);

		final Grid<ModelData> grid = new Grid<ModelData>(store, cm);
		grid.disableTextSelection(false);
		grid.getView().setEmptyText("Não há dados a exibir");
		grid.getView().setForceFit(true);
		grid.addPlugin(filters);
		grid.setBorders(true);
		grid.setStripeRows(true);
		grid.setColumnLines(true);
		grid.setColumnReordering(true);
		
		Tools.setupPrintButton(btnPrint, store, ExportTypes.CLEANING_NOC_AVG);
		Tools.setupExportButton(btnExport, store, ExportTypes.CLEANING_NOC_AVG);		
		btnPrint.setEnabled(false);
		btnExport.setEnabled(false);

		ContentPanel cp = new ContentPanel();
		cp.setBodyBorder(true);
		cp.setFrame(true);
		cp.setHeaderVisible(false);
		cp.setButtonAlign(HorizontalAlignment.CENTER);
		cp.setLayout(new FitLayout());
		cp.add(grid);		

		Tools.adjustGridColumns(grid, cp);

		grid.setData("name", GRID_NAME);
		final PagingToolBarEx toolBar = new PagingToolBarEx(grid, Multitone.user);
		toolBar.addComponent(btnPrint);
		toolBar.addComponent(btnExport);
		toolBar.bind(loader);
		toolBar.setRowsPerPage(500);
		cp.setBottomComponent(toolBar);

		initComponent(cp);

		toolBar.ready();
	}
}