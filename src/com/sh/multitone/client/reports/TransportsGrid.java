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
import com.sh.multitone.shared.TransportSetup;

public class TransportsGrid extends Composite {	
	public TransportsGrid() {
		final Button btnPrint = new Button("Gerar PDF");	
		final Button btnExport = new Button("Exportar");

		final ListStore<KeyValueModel> storeSectors = new ListStore<KeyValueModel>();
		final ListStore<KeyValueModel> storeBuildings0 = new ListStore<KeyValueModel>();
		final ListStore<KeyValueModel> storeWings0 = new ListStore<KeyValueModel>();
		final ListStore<KeyValueModel> storeBuildings1 = new ListStore<KeyValueModel>();
		final ListStore<KeyValueModel> storeWings1 = new ListStore<KeyValueModel>();
		final ListStore<KeyValueModel> storeTransportTypes = new ListStore<KeyValueModel>();
		final ListStore<KeyValueModel> storeTransportReasons = new ListStore<KeyValueModel>();
		final ListStore<KeyValueModel> storeEventSources = new ListStore<KeyValueModel>();
		final ListStore<KeyValueModel> storeGroups = new ListStore<KeyValueModel>();

		RpcProxy<ListLoadResult<ModelData>> proxy = new RpcProxy<ListLoadResult<ModelData>>() {
			@Override
			public void load(Object loadConfig, final AsyncCallback<ListLoadResult<ModelData>> callback) {
				Multitone.svc.getTransports(0, (FilterPagingLoadConfig) loadConfig, new AsyncCallback<PagingLoadResult<ModelData>>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Registro de transportes", caught);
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

				if (property.equals("t0") || property.equals("t1") || property.equals("t2") || property.equals("t3") || property.equals("t4"))
					return model.get(property + "_date");
				else if (property.equals("allocation_time") || property.equals("accept_time") || property.equals("response_time") || property.equals("activity_time") || property.equals("total_time"))
					return Tools.formatElapsedTime((Long) model.get(property));
				else if (property.equals("id_sector0"))
					return model.get("sector0");
				else if (property.equals("id_sector1"))
					return model.get("sector1");
				else if (property.equals("id_wing0"))
					return model.get("wing0");
				else if (property.equals("id_building0"))
					return model.get("building0");
				else if (property.equals("id_wing1"))
					return model.get("wing1");
				else if (property.equals("id_building1"))
					return model.get("building1");
				else if (property.equals("id_transport_type"))
					return model.get("transport_type");
				else if (property.equals("id_transport_reason"))
					return model.get("transport_reason");
				else if (property.equals("id_t0_event_source"))
					return model.get("t0_event_source");
				else if (property.equals("id_t1_event_source"))
					return model.get("t1_event_source");
				else if (property.equals("id_t2_event_source"))
					return model.get("t2_event_source");
				else if (property.equals("id_t3_event_source"))
					return model.get("t3_event_source");
				else if (property.equals("id_t4_event_source"))
					return model.get("t4_event_source");
				else if (property.equals("id_sector0"))
					return model.get("sector0");
				else if (property.equals("id_sector1"))
					return model.get("sector1");
				else if (property.equals("room0")) {
					String bed = model.get("bed0");
					if (bed == null || bed.trim().isEmpty()) {
						return null;
					} else {
						return model.get(property) + "-" + bed;
					}
				} else if (property.equals("room1")) {
					String bed = model.get("bed1");
					if (bed == null || bed.trim().isEmpty()) {
						return null;
					} else {
						return model.get(property) + "-" + bed;
					}
				} else if (property.equals("id_staff_group")) {
					return model.get("staff_group");
				}

				return null;
			}
		};

		GridFilters filters = new GridFilters();
		filters.getMessages().setFilterText("Filtro");
		filters.setLocal(false);  

		List<ColumnConfig> configs = new ArrayList<ColumnConfig>();
		ColumnConfig column = new ColumnConfig("id_transport", "ID", 50);
		configs.add(column);
		filters.addFilter(Tools.createNumericFilter("id_transport"));

		column = new ColumnConfig("id_patient", "Atendimento", 80);
		configs.add(column);
		filters.addFilter(Tools.createStringFilter("id_patient"));
		
		column = new ColumnConfig("priority", "P", 40);
		configs.add(column);
		String[] priorities = new String[20];
		for (int i = 0; i < TransportSetup.MAX_PRIORITY; i++) priorities[i] = (i+1) + "";
		filters.addFilter(Tools.createKeyValueStoreFilter("priority", priorities));
		 
		column = new ColumnConfig("requester_name", "Solicitante", 100);
		configs.add(column);
		filters.addFilter(Tools.createStringFilter("requester_name"));

		column = new ColumnConfig("patient_name", "Paciente", 100);
		configs.add(column);
		filters.addFilter(Tools.createStringFilter("patient_name"));

		column = new ColumnConfig("patient_social_name", "Nome social", 100);
		configs.add(column);
		filters.addFilter(Tools.createStringFilter("patient_social_name"));

		column = new ColumnConfig("id_transport_type", "Tipo", 100);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createKeyValueStoreFilter("id_transport_type", storeTransportTypes));

		column = new ColumnConfig("id_transport_reason", "Motivo", 100);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createKeyValueStoreFilter("id_transport_reason", storeTransportReasons));

		column = new ColumnConfig("precaution", "Precaução", 100);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createStringFilter("precaution"));

		column = new ColumnConfig("id_t0_event_source", "T0 origem", 100);
		column.setHidden(true);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createKeyValueStoreFilter("id_t0_event_source", storeEventSources));

		column = new ColumnConfig("t0_event_data", "T0 dados", 80);
		column.setHidden(true);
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

		column = new ColumnConfig("id_t4_event_source", "T4 origem", 100);
		column.setHidden(true);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createKeyValueStoreFilter("id_t4_event_source", storeEventSources));

		column = new ColumnConfig("t4_event_data", "T4 dados", 80);
		column.setHidden(true);
		configs.add(column);
		filters.addFilter(Tools.createStringFilter("t4_event_data"));

		column = new ColumnConfig("id_sector0", "Setor", 80);
		column.setRenderer(renderer);
		configs.add(column);		
		filters.addFilter(Tools.createKeyValueStoreFilter("id_sector0", storeSectors));

		column = new ColumnConfig("id_building0", "Unidade O", 50);
		column.setRenderer(renderer);
		configs.add(column);		

		column = new ColumnConfig("id_wing0", "Ala O", 50);
		column.setRenderer(renderer);
		configs.add(column);

		final ListFilter wingsFilter = Tools.createKeyValueStoreFilter("id_wing0", storeWings0); 
		filters.addFilter(wingsFilter);

		final ListFilter buildingsFilter = Tools.createKeyValueStoreFilter("id_building0", storeBuildings0); 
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
						storeWings0.removeAll();
						storeWings0.add(arg0);
					}
				});
			}			
		};
		buildingsFilter.addListener(Events.Activate, filterListener);
		buildingsFilter.addListener(Events.Deactivate, filterListener);
		buildingsFilter.addListener(Events.Update, filterListener);

		column = new ColumnConfig("room0", "Quarto O", 80);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createStringFilter("room0"));

		column = new ColumnConfig("id_sector1", "Setor D", 80);
		column.setHidden(true);
		column.setRenderer(renderer);
		configs.add(column);		
		filters.addFilter(Tools.createKeyValueStoreFilter("id_sector1", storeSectors));

		column = new ColumnConfig("id_building1", "Unidade D", 50);
		column.setRenderer(renderer);
		configs.add(column);		

		column = new ColumnConfig("id_wing1", "Ala D", 50);
		column.setRenderer(renderer);
		configs.add(column);

		final ListFilter wingsFilter1 = Tools.createKeyValueStoreFilter("id_wing1", storeWings1); 
		filters.addFilter(wingsFilter1);

		final ListFilter buildingsFilter1 = Tools.createKeyValueStoreFilter("id_building1", storeBuildings1); 
		filters.addFilter(buildingsFilter1);
		Listener<FilterEvent> filterListener1 = new Listener<FilterEvent>() {
			@SuppressWarnings("unchecked")
			@Override
			public void handleEvent(FilterEvent be) {
				wingsFilter1.setActive(false, false);
				BaseListFilterConfig config = (BaseListFilterConfig) buildingsFilter1.getSerialArgs().get(0);
				List<Integer> buildingIds = new ArrayList<Integer>();				
				buildingIds.addAll((Collection<? extends Integer>) config.getValue());
				Multitone.svc.getWings(buildingIds, new AsyncCallback<List<KeyValueModel>>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Falha ao obter alas", caught);
					}

					@Override
					public void onSuccess(List<KeyValueModel> arg0) {
						storeWings1.removeAll();
						storeWings1.add(arg0);
					}
				});
			}			
		};
		buildingsFilter1.addListener(Events.Activate, filterListener1);
		buildingsFilter1.addListener(Events.Deactivate, filterListener1);
		buildingsFilter1.addListener(Events.Update, filterListener1);

		column = new ColumnConfig("room1", "Quarto D", 80);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createStringFilter("room1"));

		column = new ColumnConfig("t0", "Data", 120);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createDateFilter("t0"));

		column = new ColumnConfig("t1", "Data alocação", 120);
		column.setRenderer(renderer);
		column.setHidden(true);
		configs.add(column);
		filters.addFilter(Tools.createDateFilter("t1"));
		
		column = new ColumnConfig("t2", "Data aceite", 120);
		column.setRenderer(renderer);
		column.setHidden(true);
		configs.add(column);
		filters.addFilter(Tools.createDateFilter("t2"));

		column = new ColumnConfig("t3", "Data início", 120);
		column.setRenderer(renderer);
		column.setHidden(true);
		configs.add(column);
		filters.addFilter(Tools.createDateFilter("t3"));

		column = new ColumnConfig("t4", "Data finalização", 120);
		column.setRenderer(renderer);
		column.setHidden(true);
		configs.add(column);
		filters.addFilter(Tools.createDateFilter("t4"));

		column = new ColumnConfig("allocation_time", "Alocação", 60);
		column.setHidden(true);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createNumericFilter("allocation_time"));

		column = new ColumnConfig("accept_time", "Aceite", 60);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createNumericFilter("accept_time"));

		column = new ColumnConfig("response_time", "Início", 60);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createNumericFilter("response_time"));

		column = new ColumnConfig("activity_time", "Atividade", 60);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createNumericFilter("activity_time"));

		column = new ColumnConfig("total_time", "Total", 60);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createNumericFilter("total_time"));

		column = new ColumnConfig("cancel_reason", "Cancelamento", 150);
		column.setHidden(true);
		configs.add(column);
		filters.addFilter(Tools.createStringFilter("cancel_reason"));

		column = new ColumnConfig("id_staff_group", "Grupo", 80);
		column.setRenderer(renderer);
		configs.add(column);		
		filters.addFilter(Tools.createKeyValueStoreFilter("id_staff_group", storeGroups));

		column = new ColumnConfig("handsets", "Ramais móveis", 150);
		configs.add(column);
		filters.addFilter(Tools.createStringFilter("handsets"));
		
		column = new ColumnConfig("remarks", "Observações", 150);
		column.setHidden(true);
		configs.add(column);
		filters.addFilter(Tools.createStringFilter("remarks"));

		ColumnModel cm = new ColumnModel(configs);

		final Grid<ModelData> grid = new Grid<ModelData>(store, cm);
		grid.disableTextSelection(false);
		grid.getView().setEmptyText("Não há dados a exibir");
		grid.addPlugin(filters);
		grid.setBorders(true);
		grid.setStripeRows(true);
		grid.setColumnLines(true);
		grid.setAutoExpandMax(1920);
		grid.setAutoExpandColumn("handsets");		
		grid.setColumnReordering(true);
		
		grid.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);

		grid.addListener(Events.CellDoubleClick, new Listener<GridEvent<ModelData>>() {
			@Override
			public void handleEvent(GridEvent<ModelData> be) {
				String property = grid.getColumnModel().getColumn(be.getColIndex()).getDataIndex();
				if (property.equals("handsets")) {
					Window.open(GWT.getHostPageBaseURL() + "#" + MainMenuOptions.REPORTS.historyToken + "-" + ReportsMenu.ReportsMenuOptions.HANDSET_TRANSPORT_ATTENDANCES.historyToken + "?id_transport=" + grid.getSelectionModel().getSelectedItem().get("id_transport"), "_blank", "");
				} 
			}			
		});

		Tools.setupPrintButton(btnPrint, store, ExportTypes.TRANSPORTS);
		Tools.setupExportButton(btnExport, store, ExportTypes.TRANSPORTS);		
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

		grid.setData("name", ReportsMenu.currentReportToken);
		final PagingToolBarEx toolBar = new PagingToolBarEx(grid, Multitone.user);
		toolBar.addComponent(btnPrint);
		toolBar.addComponent(btnExport);
		toolBar.bind(loader);
		cp.setBottomComponent(toolBar);

		initComponent(cp);

		Multitone.svc.getSetupData(Arrays.asList("event_sources", "sectors", "buildings", "wings", "transport_types", "transport_reasons", "transport_groups"), new AsyncCallback<Map<String,List<? extends BaseModel>>>() {
			@SuppressWarnings("unchecked")
			@Override
			public void onSuccess(Map<String, List<? extends BaseModel>> result) {
				storeSectors.add((List<KeyValueModel>) result.get("sectors"));
				storeBuildings0.add( (List<KeyValueModel>) result.get("buildings"));
				storeWings0.add( (List<KeyValueModel>) result.get("wings"));				
				storeBuildings1.add( (List<KeyValueModel>) result.get("buildings"));
				storeWings1.add( (List<KeyValueModel>) result.get("wings"));				
				storeTransportTypes.add( (List<KeyValueModel>) result.get("transport_types"));
				storeEventSources.add((List<KeyValueModel>) result.get("event_sources"));
				storeTransportReasons.add( (List<KeyValueModel>) result.get("transport_reasons"));
				storeGroups.add( (List<KeyValueModel>) result.get("transport_groups"));
				toolBar.ready();			
			}

			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Registro de transportes - dados de configuração", caught);
			}
		});

	}
}