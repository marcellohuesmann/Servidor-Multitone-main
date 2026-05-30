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
import com.extjs.gxt.ui.client.event.ComponentEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.widget.Composite;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.grid.CheckColumnConfig;
import com.extjs.gxt.ui.client.widget.grid.ColumnConfig;
import com.extjs.gxt.ui.client.widget.grid.ColumnData;
import com.extjs.gxt.ui.client.widget.grid.ColumnModel;
import com.extjs.gxt.ui.client.widget.grid.Grid;
import com.extjs.gxt.ui.client.widget.grid.GridCellRenderer;
import com.extjs.gxt.ui.client.widget.grid.filters.GridFilters;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.google.gwt.i18n.client.NumberFormat;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.PagingToolBarEx;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.ExportSettings.ExportTypes;
import com.sh.multitone.shared.KeyValueModel;

public class HandsetLogGrid extends Composite {	
	
	private static final NumberFormat PERC_FMT = NumberFormat.getFormat("0.##");

	public HandsetLogGrid() {
		
		final Button btnPrint = new Button("Gerar PDF");
		final Button btnExport = new Button("Exportar");

		RpcProxy<ListLoadResult<ModelData>> proxy = new RpcProxy<ListLoadResult<ModelData>>() {
			@Override
			public void load(Object loadConfig, final AsyncCallback<ListLoadResult<ModelData>> callback) {
				Multitone.svc.getHandsetLog((FilterPagingLoadConfig) loadConfig, new AsyncCallback<PagingLoadResult<ModelData>>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("", caught);
						callback.onFailure(caught);
					}

					@Override
					public void onSuccess(PagingLoadResult<ModelData> result) {
						callback.onSuccess(result);
						btnPrint.setEnabled(!result.getData().isEmpty());
						btnExport.setEnabled(!result.getData().isEmpty());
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
		loader.setSortField("check_time");
		loader.setSortDir(SortDir.DESC);

		final ListStore<ModelData> store = new ListStore<ModelData>(loader);
		List<ColumnConfig> configs = new ArrayList<ColumnConfig>();

		GridCellRenderer<ModelData> renderer = new GridCellRenderer<ModelData>() {
			@Override
			public Object render(ModelData model, String property,
					ColumnData config, int rowIndex, int colIndex,
					ListStore<ModelData> store, Grid<ModelData> grid) {
				if (property.equals("id_handset_log_src")) {
					return model.get("handset_log_src");
				} else if (property.equals("check_time")){
					return model.get("check_date");
				} else if (property.contains("_perc")) {
					Double d = model.get(property);
					if (d != null)
						return PERC_FMT.format(d) + "%";
				}
				
				return null;
			}
		};

		GridFilters filters = new GridFilters();
		filters.getMessages().setFilterText("Filtro");
		filters.setLocal(false);  

		ColumnConfig column = new ColumnConfig("id_handset_log", "ID", 50);
		configs.add(column);		
		filters.addFilter(Tools.createNumericFilter("id_handset_log"));

		column = new ColumnConfig("check_time", "Data", 150);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createDateFilter("check_time"));
		
		column = new ColumnConfig("address", "Ramal", 80);
		configs.add(column);
		filters.addFilter(Tools.createStringFilter("address"));

		column = new ColumnConfig("handset", "Usuário", 150);
		configs.add(column);
		filters.addFilter(Tools.createStringFilter("handset"));

		column = new ColumnConfig("staff_member", "Login", 150);
		configs.add(column);
		filters.addFilter(Tools.createStringFilter("staff_member"));

		column = new ColumnConfig("battery_perc", "Bateria", 80);
		column.setRenderer(renderer);
		column.setAlignment(HorizontalAlignment.CENTER);
		configs.add(column);
		filters.addFilter(Tools.createNumericFilter("battery_perc"));

		column = new CheckColumnConfig("charging", "Carregador", 80);
		column.setAlignment(HorizontalAlignment.CENTER);
		configs.add(column);
		filters.addFilter(Tools.createBooleanFilter("charging"));

		for (int i = 0; i < 5; i++) {
			column = new ColumnConfig("rpn" + i, "RPN " + i, 50);
			column.setAlignment(HorizontalAlignment.CENTER);
			configs.add(column);
			filters.addFilter(Tools.createStringFilter("rpn" + i));
			column = new ColumnConfig("rssi" + i + "_perc", "RSSI " + i, 50);
			column.setAlignment(HorizontalAlignment.CENTER);
			column.setRenderer(renderer);
			configs.add(column);
			filters.addFilter(Tools.createNumericFilter("rssi" + i + "_perc"));
		}
		
		column = new ColumnConfig("release_reason", "Release reason", 120);
		configs.add(column);
		filters.addFilter(Tools.createStringFilter("release_reason"));
		
		column = new ColumnConfig("id_handset_log_src", "Origem", 200);
		column.setRenderer(renderer);
		configs.add(column);
		ListStore<KeyValueModel> storeAlarmTypes = new ListStore<KeyValueModel>();
		String[] vals = {"QUERY", "ATTACHED", "DETACHED", "STATUS", "RELEASE_REASON", "LOGIN", "LOGOUT", "PAUSE_START", "PAUSE_FINISH", "SENSOR_ALARM", "SENSOR_RESTORE"};
		int i = 0;
		for (String v : vals)
			storeAlarmTypes.add(new KeyValueModel(i++, v));
		filters.addFilter(Tools.createKeyValueStoreFilter("id_handset_log_src", storeAlarmTypes));

		ColumnModel cm = new ColumnModel(configs);

		final Grid<ModelData> grid = new Grid<ModelData>(store, cm);
		grid.disableTextSelection(false);
		grid.getView().setEmptyText("Não há dados a exibir");
		grid.addPlugin(filters);
		grid.setBorders(true);
		grid.setStripeRows(true);
		grid.setColumnLines(true);
		grid.setAutoExpandMax(1920);
		grid.setAutoExpandColumn("id_handset_log_src");	
		grid.setColumnReordering(true);
		
//		Tools.disallowHideColumns(grid);		

		Tools.setupPrintButton(btnPrint, store, ExportTypes.HANDSET_LOG);
		Tools.setupExportButton(btnExport, store, ExportTypes.HANDSET_LOG);

		btnPrint.setEnabled(false);
		btnExport.setEnabled(false);
		
		ContentPanel cp = new ContentPanel();
		cp.setBodyBorder(true);
		cp.setFrame(true);
		cp.setHeaderVisible(false);
		cp.setButtonAlign(HorizontalAlignment.CENTER);
		cp.setLayout(new FitLayout());

		cp.add(grid);		

		grid.setData("name", ReportsMenu.currentReportToken);
		final PagingToolBarEx toolBar = new PagingToolBarEx(grid, Multitone.user);
		toolBar.addComponent(btnPrint);
		toolBar.addComponent(btnExport);
		
		toolBar.bind(loader);
		cp.setBottomComponent(toolBar);

		Tools.adjustGridColumns(grid, cp);

		addListener(Events.Render, new Listener<ComponentEvent>() {

			@Override
			public void handleEvent(ComponentEvent be) {
				toolBar.ready();
			}
		});
//		toolBar.refresh();
	
		initComponent(cp);

	}
}