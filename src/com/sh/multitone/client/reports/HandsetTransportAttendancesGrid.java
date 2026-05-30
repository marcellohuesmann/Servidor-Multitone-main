package com.sh.multitone.client.reports;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.Style.SortDir;
import com.extjs.gxt.ui.client.data.BaseFilterPagingLoadConfig;
import com.extjs.gxt.ui.client.data.BaseListFilterConfig;
import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.data.BaseNumericFilterConfig;
import com.extjs.gxt.ui.client.data.BasePagingLoadConfig;
import com.extjs.gxt.ui.client.data.BasePagingLoader;
import com.extjs.gxt.ui.client.data.FilterConfig;
import com.extjs.gxt.ui.client.data.FilterPagingLoadConfig;
import com.extjs.gxt.ui.client.data.ListLoadResult;
import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.data.PagingLoadResult;
import com.extjs.gxt.ui.client.data.PagingLoader;
import com.extjs.gxt.ui.client.data.RpcProxy;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.FilterEvent;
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
import com.extjs.gxt.ui.client.widget.grid.filters.NumericFilter;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.google.gwt.core.client.GWT;
import com.google.gwt.user.client.History;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.PagingToolBarEx;
import com.sh.multitone.client.TokenInfo;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.ExportSettings.ExportTypes;
import com.sh.multitone.shared.KeyValueModel;
import com.sh.multitone.shared.task.HandsetTaskAction.MemberStatus;

public class HandsetTransportAttendancesGrid extends Composite {	
	public HandsetTransportAttendancesGrid() {
		final Button btnPrint = new Button("Gerar PDF");			
		final Button btnExport = new Button("Exportar");
		final ListStore<KeyValueModel> storeSectors = new ListStore<KeyValueModel>();
		final ListStore<KeyValueModel> storeHandsets = new ListStore<KeyValueModel>();
		final ListStore<KeyValueModel> storeBuildings0 = new ListStore<KeyValueModel>();
		final ListStore<KeyValueModel> storeWings0 = new ListStore<KeyValueModel>();
		final ListStore<KeyValueModel> storeBuildings1 = new ListStore<KeyValueModel>();
		final ListStore<KeyValueModel> storeWings1 = new ListStore<KeyValueModel>();
		final ListStore<KeyValueModel> storeTransportTypes = new ListStore<KeyValueModel>();
		final ListStore<KeyValueModel> storeTransportReasons = new ListStore<KeyValueModel>();
		final ListStore<KeyValueModel> storeGroups = new ListStore<KeyValueModel>();
		final ListStore<KeyValueModel> storeMemberStates = new ListStore<KeyValueModel>();
		for (MemberStatus s : MemberStatus.values())
			storeMemberStates.add(new KeyValueModel(s.value, s.desc));
				
		RpcProxy<ListLoadResult<ModelData>> proxy = new RpcProxy<ListLoadResult<ModelData>>() {
			@Override
			public void load(Object loadConfig, final AsyncCallback<ListLoadResult<ModelData>> callback) {
				Multitone.svc.getMsfLogTransport((FilterPagingLoadConfig) loadConfig, new AsyncCallback<PagingLoadResult<ModelData>>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Registro de atendimentos de transporte", caught);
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
		loader.setSortField("id_msf_log");
		loader.setSortDir(SortDir.DESC);

		final ListStore<ModelData> store = new ListStore<ModelData>(loader);

		GridCellRenderer<ModelData> renderer = new GridCellRenderer<ModelData>() {
			@Override
			public Object render(ModelData model, String property,
					ColumnData config, int rowIndex, int colIndex,
					ListStore<ModelData> store, Grid<ModelData> grid) {

				if (property.equals("t0"))
					return model.get("t0_date");
				else if (property.equals("s0_t1")) 
					return model.get("s0_date");
				else if (property.equals("s1_t1")) 
					return model.get("s1_date");
				else if (property.equals("s2_t1")) 
					return model.get("s2_date");
				else if (property.equals("s0_elapsed"))
					return Tools.formatElapsedTime((Long) model.get(property));
				else if (property.equals("s1_elapsed"))
					return Tools.formatElapsedTime((Long) model.get(property));
				else if (property.equals("s2_elapsed"))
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
				else if (property.equals("id_exit_reason"))
					return model.get("exit_reason");
				else if (property.equals("id_handset"))
					return model.get("handset") + " (" + model.get("address") + ")";
				else if (property.equals("id_msf_state"))
					return model.get("msf_state");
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

		final GridFilters filters = new GridFilters();
		filters.getMessages().setFilterText("Filtro");
		filters.setLocal(false);  

		List<ColumnConfig> configs = new ArrayList<ColumnConfig>();
		ColumnConfig column = new ColumnConfig("id_msf_log", "ID", 50);
		configs.add(column);
		filters.addFilter(Tools.createNumericFilter("id_msf_log"));
		
		column = new ColumnConfig("id_transport", "ID Transporte", 50);
		configs.add(column);
		final NumericFilter idTransportFilter = Tools.createNumericFilter("id_transport");
		filters.addFilter(idTransportFilter);
		TokenInfo ti = new TokenInfo(History.getToken());
		if (ti.getArgs().containsKey("id_transport")) {
			try {
				List<FilterConfig> fcList = new ArrayList<FilterConfig>();
				FilterConfig config = new BaseNumericFilterConfig("numeric", "eq", Integer.parseInt(ti.getArgs().get("id_transport")));
				fcList.add(config);
				idTransportFilter.setValue(fcList);
			} catch (Exception e) {
				GWT.log(e.getMessage());
			}
		}		

		column = new ColumnConfig("id_patient", "Atendimento", 80);
		configs.add(column);
		filters.addFilter(Tools.createStringFilter("id_patient"));

		column = new ColumnConfig("requester_name", "Solicitante", 100);
		configs.add(column);
		filters.addFilter(Tools.createStringFilter("requester_name"));

		column = new ColumnConfig("patient_name", "Paciente", 100);
		configs.add(column);
		filters.addFilter(Tools.createStringFilter("patient_name"));

		column = new ColumnConfig("id_transport_type", "Tipo", 100);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createKeyValueStoreFilter("id_transport_type", storeTransportTypes));

		column = new ColumnConfig("id_transport_reason", "Motivo", 100);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createKeyValueStoreFilter("id_transport_reasons", storeTransportReasons));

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
		configs.add(column);
		filters.addFilter(Tools.createStringFilter("room1"));

		column = new ColumnConfig("id_staff_group", "Grupo", 80);
		column.setRenderer(renderer);
		configs.add(column);		
		filters.addFilter(Tools.createKeyValueStoreFilter("id_staff_group", storeGroups));
		
		column = new ColumnConfig("id_handset", "Ramal", 80);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createKeyValueStoreFilter("id_handset", storeHandsets));

		column = new ColumnConfig("staff_member", "Agente", 80);
		configs.add(column);
		filters.addFilter(Tools.createStringFilter("staff_member"));
		
		column = new ColumnConfig("id_msf_state", "Estado final", 150);
		column.setHidden(true);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createKeyValueStoreFilter("id_msf_state", storeMemberStates));
		
		column = new ColumnConfig("t0", "Data", 120);
		column.setRenderer(renderer);
		configs.add(column);		
		filters.addFilter(Tools.createDateFilter("t0"));
		
		column = new ColumnConfig("reject", "Rejeições", 80);
		column.setHidden(true);
		configs.add(column);		
		filters.addFilter(Tools.createNumericFilter("reject"));
		
		column = new ColumnConfig("timeout", "Timeouts", 80);
		column.setHidden(true);
		configs.add(column);		
		filters.addFilter(Tools.createNumericFilter("timeout"));

		column = new ColumnConfig("out_of_range", "Cobertura", 80);
		column.setHidden(true);
		configs.add(column);		
		filters.addFilter(Tools.createNumericFilter("out_of_range"));		

		column = new ColumnConfig("s0_t1", "Data aceite", 120);
		column.setRenderer(renderer);
		column.setHidden(true);
		configs.add(column);		
		filters.addFilter(Tools.createDateFilter("s0_t1"));
		
		column = new ColumnConfig("s0_elapsed", "Aceite", 60);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createNumericFilter("s0_elapsed"));

		column = new ColumnConfig("s1_t1", "Data início", 120);
		column.setRenderer(renderer);
		column.setHidden(true);
		configs.add(column);		
		filters.addFilter(Tools.createDateFilter("s1_t1"));
		
		column = new ColumnConfig("s1_elapsed", "Início", 60);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createNumericFilter("s1_elapsed"));
		
		column = new ColumnConfig("s2_t1", "Data término", 120);
		column.setRenderer(renderer);
		column.setHidden(true);
		configs.add(column);		
		filters.addFilter(Tools.createDateFilter("s2_t1"));
		
		column = new ColumnConfig("s2_elapsed", "Término", 60);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createNumericFilter("s2_elapsed"));
				
		ColumnModel cm = new ColumnModel(configs);
				
		final Grid<ModelData> grid = new Grid<ModelData>(store, cm);
		grid.disableTextSelection(false);
		grid.getView().setEmptyText("Não há dados a exibir");
		grid.getView().setAutoFill(true);
		grid.addPlugin(filters);
		grid.setBorders(true);
		grid.setStripeRows(true);
		grid.setColumnLines(true);
		grid.setAutoExpandMax(1920);
		grid.setAutoExpandColumn("id_msf_state");		
		grid.setColumnReordering(true);
		
		Tools.setupPrintButton(btnPrint, store, ExportTypes.HANDSET_TRANSPORT_ATTENDANCES);
		Tools.setupExportButton(btnExport, store, ExportTypes.HANDSET_TRANSPORT_ATTENDANCES);		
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

		Multitone.svc.getSetupData(Arrays.asList("sectors", "transport_handsets", "transport_groups", "buildings", "wings", "transport_types", "transport_reasons"), new AsyncCallback<Map<String,List<? extends BaseModel>>>() {
			@SuppressWarnings("unchecked")
			@Override
			public void onSuccess(Map<String, List<? extends BaseModel>> result) {
				storeSectors.add( (List<KeyValueModel>) result.get("sectors"));
				storeHandsets.add( (List<KeyValueModel>) result.get("transport_handsets"));			
				storeBuildings0.add( (List<KeyValueModel>) result.get("buildings"));
				storeWings0.add( (List<KeyValueModel>) result.get("wings"));				
				storeBuildings1.add( (List<KeyValueModel>) result.get("buildings"));
				storeWings1.add( (List<KeyValueModel>) result.get("wings"));				
				storeTransportTypes.add( (List<KeyValueModel>) result.get("transport_types"));
				storeTransportReasons.add( (List<KeyValueModel>) result.get("transport_reasons"));
				storeGroups.add( (List<KeyValueModel>) result.get("transport_groups"));
				if (idTransportFilter.isActive()) {
					BaseFilterPagingLoadConfig config = new BaseFilterPagingLoadConfig();
					config.setFilterConfigs(filters.buildQuery(filters.getFilterData()));
					loader.load(config);
					// FIXME
				} else {
					toolBar.ready();
				}
			}
			
			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Atendimentos - dados de configuração", caught);
			}
		});

	}
}