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

public class HandsetEventAttendancesGrid extends Composite {	
	public HandsetEventAttendancesGrid() {
		final Button btnPrint = new Button("Gerar PDF");			
		final Button btnExport = new Button("Exportar");
		final ListStore<KeyValueModel> storeHandsets = new ListStore<KeyValueModel>();
		final ListStore<KeyValueModel> storeBuildings = new ListStore<KeyValueModel>();
		final ListStore<KeyValueModel> storeWings = new ListStore<KeyValueModel>();
		final ListStore<KeyValueModel> storeEventCategories = new ListStore<KeyValueModel>();
		final ListStore<KeyValueModel> storeEventTypes = new ListStore<KeyValueModel>();
		final ListStore<KeyValueModel> storeMemberStates = new ListStore<KeyValueModel>();
		for (MemberStatus s : MemberStatus.values())
			storeMemberStates.add(new KeyValueModel(s.value, s.desc));
				
		RpcProxy<ListLoadResult<ModelData>> proxy = new RpcProxy<ListLoadResult<ModelData>>() {
			@Override
			public void load(Object loadConfig, final AsyncCallback<ListLoadResult<ModelData>> callback) {
				Multitone.svc.getMsfLog((FilterPagingLoadConfig) loadConfig, new AsyncCallback<PagingLoadResult<ModelData>>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Registro de atendimentos de eventos", caught);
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
				else if (property.equals("id_wing"))
					return model.get("wing");
				else if (property.equals("id_building"))
					return model.get("building");
				else if (property.equals("id_event_type"))
					return model.get("event_type");
				else if (property.equals("id_event_category"))
					return model.get("event_category");
				else if (property.equals("id_exit_reason"))
					return model.get("exit_reason");
				else if (property.equals("id_handset"))
					return model.get("handset") + " (" + model.get("address") + ")";
				else if (property.equals("id_msf_state"))
					return model.get("msf_state");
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
		
		column = new ColumnConfig("id_event", "ID Evento", 50);
		configs.add(column);
		final NumericFilter idEventFilter = Tools.createNumericFilter("id_event");
		filters.addFilter(idEventFilter);
		TokenInfo ti = new TokenInfo(History.getToken());
		String urlEventId = ti.getArgs().get("id_event");
		if (urlEventId != null) {
			try {
				idEventFilter.setValue(Arrays.asList(new BaseNumericFilterConfig("numeric", "eq", Integer.parseInt(urlEventId))));
			} catch (Exception e) {
				GWT.log(e.getMessage());
			}
		}		

		column = new ColumnConfig("id_event_category", "Categoria", 100);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createKeyValueStoreFilter("id_event_category", storeEventCategories));

		column = new ColumnConfig("id_event_type", "Tipo do evento", 100);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createKeyValueStoreFilter("id_event_type", storeEventTypes));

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

		column = new ColumnConfig("id_handset", "Ramal", 80);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createKeyValueStoreFilter("id_handset", storeHandsets));

		column = new ColumnConfig("staff_member", "Login", 80);
		configs.add(column);
		filters.addFilter(Tools.createStringFilter("staff_member"));

		column = new ColumnConfig("id_msf_state", "Estado", 150);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createKeyValueStoreFilter("id_msf_state", storeMemberStates));
		
		column = new ColumnConfig("t0", "Data evento", 150);
		column.setRenderer(renderer);
		configs.add(column);		
		filters.addFilter(Tools.createDateFilter("t0"));

		column = new ColumnConfig("s0_t1", "Data aceite", 150);
		column.setRenderer(renderer);
		column.setHidden(true);
		configs.add(column);		
		filters.addFilter(Tools.createDateFilter("s0_t1"));
		
		column = new ColumnConfig("s0_elapsed", "Aceite", 80);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createNumericFilter("s0_elapsed"));

		column = new ColumnConfig("s1_t1", "Data início", 150);
		column.setRenderer(renderer);
		column.setHidden(true);
		configs.add(column);		
		filters.addFilter(Tools.createDateFilter("s1_t1"));
		
		column = new ColumnConfig("s1_elapsed", "Início", 80);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createNumericFilter("s1_elapsed"));
		
		column = new ColumnConfig("s2_t1", "Data término", 150);
		column.setRenderer(renderer);
		column.setHidden(true);
		configs.add(column);		
		filters.addFilter(Tools.createDateFilter("s2_t1"));
		
		column = new ColumnConfig("s2_elapsed", "Término", 80);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createNumericFilter("s2_elapsed"));
				
		ColumnModel cm = new ColumnModel(configs);
				
		final Grid<ModelData> grid = new Grid<ModelData>(store, cm);
		grid.disableTextSelection(false);
		grid.getView().setEmptyText("Não há dados a exibir");
		grid.addPlugin(filters);
		grid.setBorders(true);
		grid.setStripeRows(true);
		grid.setColumnLines(true);
		grid.setAutoExpandMax(1920);
		grid.setAutoExpandColumn("id_msf_state");		
		grid.setColumnReordering(true);
		
		Tools.setupPrintButton(btnPrint, store, ExportTypes.HANDSET_ATTENDANCES);
		Tools.setupExportButton(btnExport, store, ExportTypes.HANDSET_ATTENDANCES);		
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

		Multitone.svc.getSetupData(Arrays.asList("handsets", "buildings", "wings", "event_types", "event_categories"), new AsyncCallback<Map<String,List<? extends BaseModel>>>() {
			@SuppressWarnings("unchecked")
			@Override
			public void onSuccess(Map<String, List<? extends BaseModel>> result) {
				storeHandsets.add( (List<KeyValueModel>) result.get("handsets"));			
				storeBuildings.add( (List<KeyValueModel>) result.get("buildings"));
				storeWings.add( (List<KeyValueModel>) result.get("wings"));
				storeEventCategories.add( (List<KeyValueModel>) result.get("event_categories"));
				storeEventTypes.add( (List<KeyValueModel>) result.get("event_types"));
				if (idEventFilter.isActive()) {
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