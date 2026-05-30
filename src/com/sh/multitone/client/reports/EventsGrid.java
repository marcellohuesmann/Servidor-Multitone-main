package com.sh.multitone.client.reports;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.Style.SelectionMode;
import com.extjs.gxt.ui.client.Style.SortDir;
import com.extjs.gxt.ui.client.data.BaseFilterPagingLoadConfig;
import com.extjs.gxt.ui.client.data.BaseListFilterConfig;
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
import com.extjs.gxt.ui.client.event.FilterEvent;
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
import com.extjs.gxt.ui.client.widget.grid.filters.ListFilter;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.google.gwt.core.client.GWT;
import com.google.gwt.user.client.Window;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.MainMenuPanel.MainMenuOptions;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.PagingToolBarEx;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.ExportSettings.ExportTypes;
import com.sh.multitone.shared.KeyValueModel;

public class EventsGrid extends Composite {	
	private static final String GRID_NAME = ReportsMenu.currentReportToken;
	
	public EventsGrid() {
		final Button btnPrint = new Button("Gerar PDF");	
		final Button btnExport = new Button("Exportar");

		final ListStore<KeyValueModel> storeBuildings = new ListStore<KeyValueModel>();
		final ListStore<KeyValueModel> storeWings = new ListStore<KeyValueModel>();
		final ListStore<KeyValueModel> storeEventTypes = new ListStore<KeyValueModel>();
		final ListStore<KeyValueModel> storeEventCategories = new ListStore<KeyValueModel>();
		final ListStore<KeyValueModel> storeEventSources = new ListStore<KeyValueModel>();

		RpcProxy<ListLoadResult<ModelData>> proxy = new RpcProxy<ListLoadResult<ModelData>>() {
			@Override
			public void load(Object loadConfig, final AsyncCallback<ListLoadResult<ModelData>> callback) {
				Multitone.svc.getEvents(0, null, (FilterPagingLoadConfig) loadConfig, new AsyncCallback<PagingLoadResult<ModelData>>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Registro de eventos", caught);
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

				if (property.equals("t0") || property.equals("t1") || property.equals("t2") || property.equals("t3"))
					return model.get(property + "_date");
				else if (property.equals("accept_time") || property.equals("response_time") || property.equals("activity_time") || property.equals("total_time"))
					return Tools.formatElapsedTime((Long) model.get(property));
				else if (property.equals("id_wing"))
					return model.get("wing");
				else if (property.equals("id_building"))
					return model.get("building");
				else if (property.equals("id_event_type"))
					return model.get("event_type");
				else if (property.equals("id_event_category"))
					return model.get("event_category");
				else if (property.equals("id_t0_event_source"))
					return model.get("t0_event_source");
				else if (property.equals("id_t1_event_source"))
					return model.get("t1_event_source");
				else if (property.equals("id_t2_event_source"))
					return model.get("t2_event_source");
				else if (property.equals("id_t3_event_source"))
					return model.get("t3_event_source");
				return null;
			}
		};

		GridFilters filters = new GridFilters();
		filters.getMessages().setFilterText("Filtro");
		filters.setLocal(false);  

		List<ColumnConfig> configs = new ArrayList<ColumnConfig>();
		ColumnConfig column = new ColumnConfig("id_event", "ID", 50);
		configs.add(column);
		filters.addFilter(Tools.createNumericFilter("id_event"));

		column = new ColumnConfig("id_mv", "Atend.", 60);
		column.setHidden(true);
		configs.add(column);
		filters.addFilter(Tools.createNumericFilter("id_mv"));

		column = new ColumnConfig("last_id_mv", "Atend. ant.", 60);
		column.setHidden(true);
		configs.add(column);
		filters.addFilter(Tools.createNumericFilter("last_id_mv"));

		column = new ColumnConfig("id_mv_bed", "Leito MV", 60);
		column.setHidden(true);
		configs.add(column);
		filters.addFilter(Tools.createStringFilter("id_mv_bed"));

		column = new ColumnConfig("id_event_category", "Categoria", 100);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createKeyValueStoreFilter("id_event_category", storeEventCategories));

		column = new ColumnConfig("id_event_type", "Tipo do evento", 100);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createKeyValueStoreFilter("id_event_type", storeEventTypes));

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

		column = new ColumnConfig("id_building", "Unidade", 50);
		column.setRenderer(renderer);
		configs.add(column);		

		column = new ColumnConfig("id_wing", "Ala", 50);
		column.setRenderer(renderer);
		configs.add(column);

		final ListFilter wingsFilter = Tools.createKeyValueStoreFilter("id_wing", storeWings); 
		filters.addFilter(wingsFilter);

		final ListFilter buildingsFilter = Tools.createKeyValueStoreFilter("id_building", storeBuildings); 
		filters.addFilter(buildingsFilter);
		Listener<FilterEvent> filterListener = new Listener<FilterEvent>() {
			@SuppressWarnings("unchecked")
			@Override
			public void handleEvent(FilterEvent be) {
				wingsFilter.setActive(false, false);
				BaseListFilterConfig config = (BaseListFilterConfig) buildingsFilter.getSerialArgs().get(0);
				List<Integer> buildingIds = new ArrayList<Integer>();				
				buildingIds.addAll((Collection<? extends Integer>) config.getValue());
				Multitone.svc.getWings(buildingIds, new AsyncCallback<List<KeyValueModel>>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Falha ao obter alas", caught);
					}

					@Override
					public void onSuccess(List<KeyValueModel> arg0) {
						storeWings.removeAll();
						storeWings.add(arg0);
					}
				});
			}			
		};
		buildingsFilter.addListener(Events.Activate, filterListener);
		buildingsFilter.addListener(Events.Deactivate, filterListener);
		buildingsFilter.addListener(Events.Update, filterListener);

		column = new ColumnConfig("room", "Quarto", 80);
		configs.add(column);
		filters.addFilter(Tools.createStringFilter("room"));

		column = new ColumnConfig("bed", "Leito", 50);
		configs.add(column);
		filters.addFilter(Tools.createStringFilter("bed"));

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

		column = new ColumnConfig("accept_time", "Aceite", 80);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createNumericFilter("accept_time"));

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

		column = new ColumnConfig("remarks", "Observações", 100);
		column.setHidden(true);
		configs.add(column);		
		filters.addFilter(Tools.createStringFilter("remarks"));

		column = new ColumnConfig("cancel_reason", "Cancelamento", 200);
		configs.add(column);
		filters.addFilter(Tools.createStringFilter("cancel_reason"));

		if (Multitone.session.hasHandset()) {
			column = new ColumnConfig("handset_attendances", "Ramais móveis", 200);
			column.setHidden(true);
			configs.add(column);
			filters.addFilter(Tools.createStringFilter("handset_attendances"));
		}
		if (Multitone.session.isRfid()) {
			column = new ColumnConfig("card_attendances", "Cartões", 200);
			column.setHidden(true);
			configs.add(column);
			filters.addFilter(Tools.createStringFilter("card_attendances"));
		}
		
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
					Window.open(GWT.getHostPageBaseURL() + "#" + MainMenuOptions.REPORTS.historyToken + "-" + ReportsMenu.ReportsMenuOptions.HANDSET_ATTENDANCES.historyToken + "?id_event=" + grid.getSelectionModel().getSelectedItem().get("id_event"), "_blank", "");
				} else if (property.equals("card_attendances")) {
					Window.open(GWT.getHostPageBaseURL() + "#" + MainMenuOptions.REPORTS.historyToken + "-" + ReportsMenu.ReportsMenuOptions.CARD_ATTENDANCES.historyToken + "?id_event=" + grid.getSelectionModel().getSelectedItem().get("id_event"), "_blank", "");
				}
			}			
		});

		Tools.setupPrintButton(btnPrint, store, ExportTypes.EVENTS);
		Tools.setupExportButton(btnExport, store, ExportTypes.EVENTS);		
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

		Multitone.svc.getSetupData(Arrays.asList("event_sources", "buildings", "wings", "event_types", "event_categories"), new AsyncCallback<Map<String,List<? extends BaseModel>>>() {
			@SuppressWarnings("unchecked")
			@Override
			public void onSuccess(Map<String, List<? extends BaseModel>> result) {
				storeBuildings.add( (List<KeyValueModel>) result.get("buildings"));
				storeWings.add( (List<KeyValueModel>) result.get("wings"));				
				storeEventTypes.add( (List<KeyValueModel>) result.get("event_types"));
				storeEventSources.add((List<KeyValueModel>) result.get("event_sources"));
				storeEventCategories.add( (List<KeyValueModel>) result.get("event_categories"));
				toolBar.ready();
			}

			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Registro de eventos - dados de configuração", caught);
			}
		});

	}
}