package com.sh.multitone.client.reports;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.Style.SelectionMode;
import com.extjs.gxt.ui.client.Style.SortDir;
import com.extjs.gxt.ui.client.data.BaseFilterPagingLoadConfig;
import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.data.BasePagingLoadConfig;
import com.extjs.gxt.ui.client.data.BasePagingLoader;
import com.extjs.gxt.ui.client.data.FilterPagingLoadConfig;
import com.extjs.gxt.ui.client.data.ListLoadResult;
import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.data.PagingLoadResult;
import com.extjs.gxt.ui.client.data.PagingLoader;
import com.extjs.gxt.ui.client.data.RpcProxy;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.GridEvent;
import com.extjs.gxt.ui.client.event.Listener;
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
import com.google.gwt.core.client.GWT;
import com.google.gwt.i18n.client.NumberFormat;
import com.google.gwt.user.client.Window;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.MainMenuPanel.MainMenuOptions;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.PagingToolBarEx;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.ExportSettings.ExportTypes;
import com.sh.multitone.shared.KeyValueModel;

public class HandsetEventsGrid extends Composite {	
	private static final String GRID_NAME = ReportsMenu.currentReportToken;
	private static final NumberFormat PERC_FMT = NumberFormat.getFormat("0.##");
	
	public HandsetEventsGrid() {
		final Button btnPrint = new Button("Gerar PDF");	
		final Button btnExport = new Button("Exportar");

		final ListStore<KeyValueModel> storeAgents = new ListStore<KeyValueModel>();
		final ListStore<KeyValueModel> storeEventSources = new ListStore<KeyValueModel>();

		RpcProxy<ListLoadResult<ModelData>> proxy = new RpcProxy<ListLoadResult<ModelData>>() {
			@Override
			public void load(Object loadConfig, final AsyncCallback<ListLoadResult<ModelData>> callback) {
				Multitone.svc.getHandsetSensorEvents((FilterPagingLoadConfig) loadConfig, new AsyncCallback<PagingLoadResult<ModelData>>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException(GRID_NAME, caught);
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
		loader.setSortField("t0");
		loader.setSortDir(SortDir.DESC);

		final ListStore<ModelData> store = new ListStore<ModelData>(loader);

		GridCellRenderer<ModelData> renderer = new GridCellRenderer<ModelData>() {
			@Override
			public Object render(ModelData model, String property,
					ColumnData config, int rowIndex, int colIndex,
					ListStore<ModelData> store, Grid<ModelData> grid) {

				if (property.equals("t0") || property.equals("t1") || property.equals("t2") || property.equals("t3") || property.equals("ack") || property.equals("restore"))
					return model.get(property + "_date");
				else if (property.equals("accept_time") || property.equals("response_time") || property.equals("activity_time") || property.equals("total_time"))
					return Tools.formatElapsedTime((Long) model.get(property));
				else if (property.equals("id_staff_member"))
					return model.get("staff_member");
				else if (property.equals("id_t0_event_source"))
					return model.get("t0_event_source");
				else if (property.equals("id_t0_event_source"))
					return model.get("t0_event_source");
				else if (property.equals("id_t1_event_source"))
					return model.get("t1_event_source");
				else if (property.equals("id_t2_event_source"))
					return model.get("t2_event_source");
				else if (property.equals("id_t3_event_source"))
					return model.get("t3_event_source");
				else if (property.contains("_perc")) {
					Double d = (Double) model.get(property);
					if (d != null)
						return PERC_FMT.format(d) + "%";
				}
				return null;
			}
		};

		GridFilters filters = new GridFilters();
		filters.getMessages().setFilterText("Filtro");
		filters.setLocal(false);  

		List<ColumnConfig> configs = new ArrayList<ColumnConfig>();
		ColumnConfig column = new ColumnConfig("id_handset_event", "ID", 50);
		configs.add(column);
		filters.addFilter(Tools.createNumericFilter("id_handset_event"));

		column = new ColumnConfig("address", "Ramal", 80);
		configs.add(column);
		filters.addFilter(Tools.createStringFilter("address"));

		column = new ColumnConfig("handset", "Nome", 80);
		configs.add(column);
		filters.addFilter(Tools.createStringFilter("handset"));
		
		column = new ColumnConfig("id_staff_member", "Agente", 100);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createKeyValueStoreFilter("id_staff_member", storeAgents));

		column = new ColumnConfig("id_t0_event_source", "T0 origem", 100);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createKeyValueStoreFilter("id_t0_event_source", storeEventSources));

		column = new ColumnConfig("t0_event_data", "T0 dados", 80);
		configs.add(column);
		filters.addFilter(Tools.createStringFilter("t0_event_data"));

		column = new ColumnConfig("id_t1_event_source", "T1 origem", 100);
		column.setHidden(true);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createKeyValueStoreFilter("id_t1_event_source", storeEventSources));

		column = new ColumnConfig("t1_event_data", "T1 dados", 80);
		column.setHidden(true);
		configs.add(column);
		filters.addFilter(Tools.createStringFilter("t1_event_data"));

		column = new ColumnConfig("id_t2_event_source", "T2 origem", 100);
		column.setHidden(true);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createKeyValueStoreFilter("id_t2_event_source", storeEventSources));

		column = new ColumnConfig("t2_event_data", "T2 dados", 80);
		column.setHidden(true);
		configs.add(column);
		filters.addFilter(Tools.createStringFilter("t2_event_data"));

		column = new ColumnConfig("id_t3_event_source", "T3 origem", 100);
		column.setHidden(true);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createKeyValueStoreFilter("id_t3_event_source", storeEventSources));

		column = new ColumnConfig("t3_event_data", "T3 dados", 80);
		column.setHidden(true);
		configs.add(column);
		filters.addFilter(Tools.createStringFilter("t3_event_data"));

		column = new ColumnConfig("t0", "Data", 150);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createDateFilter("t0"));

		column = new ColumnConfig("t1", "Data aceite", 150);
		column.setRenderer(renderer);
		column.setHidden(true);
		configs.add(column);
		filters.addFilter(Tools.createDateFilter("t1"));

		column = new ColumnConfig("t2", "Data início", 150);
		column.setRenderer(renderer);
		column.setHidden(true);
		configs.add(column);
		filters.addFilter(Tools.createDateFilter("t2"));

		column = new ColumnConfig("t3", "Data finalização", 150);
		column.setRenderer(renderer);
		column.setHidden(true);
		configs.add(column);
		filters.addFilter(Tools.createDateFilter("t3"));

		column = new ColumnConfig("ack", "Data resposta", 150);
		column.setRenderer(renderer);
		column.setHidden(true);
		configs.add(column);
		filters.addFilter(Tools.createDateFilter("ack"));

		column = new ColumnConfig("restore", "Data restauração", 80);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createNumericFilter("restore"));

		column = new ColumnConfig("response_time", "Início", 80);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createNumericFilter("response_time"));

		column = new ColumnConfig("activity_time", "Atividade", 80);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createNumericFilter("activity_time"));

		column = new ColumnConfig("total_time", "Total", 80);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createNumericFilter("total_time"));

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
		
		column = new ColumnConfig("remarks", "Observações", 100);
		column.setHidden(true);
		configs.add(column);		
		filters.addFilter(Tools.createStringFilter("remarks"));

		column = new ColumnConfig("cancel_reason", "Cancelamento", 200);
		configs.add(column);
		filters.addFilter(Tools.createStringFilter("cancel_reason"));

		
		column = new ColumnConfig("handset_attendances", "Ramais móveis", 200);
		column.setHidden(true);
		configs.add(column);
		filters.addFilter(Tools.createStringFilter("handset_attendances"));
		
		ColumnModel cm = new ColumnModel(configs);

		final Grid<ModelData> grid = new Grid<ModelData>(store, cm);
		grid.disableTextSelection(false);
		grid.getView().setEmptyText("Não há dados a exibir");
		grid.addPlugin(filters);
		grid.setBorders(true);
		grid.setStripeRows(true);
		grid.setColumnLines(true);
		grid.setAutoExpandMax(1920);
		grid.setAutoExpandColumn("cancel_reason");		
		grid.setColumnReordering(true);
		
		grid.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);

		grid.addListener(Events.CellDoubleClick, new Listener<GridEvent<ModelData>>() {
			@Override
			public void handleEvent(GridEvent<ModelData> be) {
				String property = grid.getColumnModel().getColumn(be.getColIndex()).getDataIndex();
				if (property.equals("handset_attendances")) {
					Window.open(GWT.getHostPageBaseURL() + "#" + MainMenuOptions.REPORTS.historyToken + "-" + ReportsMenu.ReportsMenuOptions.HANDSET_SENSOR_ATTENDANCES.historyToken + "?id_handset_event=" + grid.getSelectionModel().getSelectedItem().get("id_handset_event"), "_blank", "");
				} 
			}			
		});

		Tools.setupPrintButton(btnPrint, store, ExportTypes.HANDSET_EVENTS);
		Tools.setupExportButton(btnExport, store, ExportTypes.HANDSET_EVENTS);		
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
		cp.setBottomComponent(toolBar);

		initComponent(cp);

		Multitone.svc.getSetupData(Arrays.asList("event_sources", "staff_members"), new AsyncCallback<Map<String,List<? extends BaseModel>>>() {
			@SuppressWarnings("unchecked")
			@Override
			public void onSuccess(Map<String, List<? extends BaseModel>> result) {
				storeAgents.add( (List<KeyValueModel>) result.get("staff_members"));
				storeEventSources.add((List<KeyValueModel>) result.get("event_sources"));
				toolBar.ready();
			}

			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException(GRID_NAME + " - dados de configuração", caught);
			}
		});

	}
}