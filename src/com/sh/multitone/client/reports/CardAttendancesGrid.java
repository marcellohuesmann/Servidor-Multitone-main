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
import com.sh.multitone.shared.Card.ExitReasons;
import com.sh.multitone.shared.ExportSettings.ExportTypes;
import com.sh.multitone.shared.KeyValueModel;
import com.sh.multitone.shared.task.HandsetTaskAction.MemberStatus;

public class CardAttendancesGrid extends Composite {	
	public CardAttendancesGrid() {
		final Button btnPrint = new Button("Gerar PDF");			
		final Button btnExport = new Button("Exportar");
		final ListStore<KeyValueModel> handsetStore = new ListStore<KeyValueModel>();
		final ListStore<KeyValueModel> buildingStore = new ListStore<KeyValueModel>();
		final ListStore<KeyValueModel> wingStore = new ListStore<KeyValueModel>();
		final ListStore<KeyValueModel> eventCategorieStore = new ListStore<KeyValueModel>();
		final ListStore<KeyValueModel> eventTypeStore = new ListStore<KeyValueModel>();
		final ListStore<KeyValueModel> storeMemberStates = new ListStore<KeyValueModel>();
		final ListStore<KeyValueModel> storeExitReasons = new ListStore<KeyValueModel>();
		final ListStore<KeyValueModel> staffGroupStore = new ListStore<KeyValueModel>();
		for (MemberStatus s : MemberStatus.values())
			storeMemberStates.add(new KeyValueModel(s.value, s.desc));
		for (ExitReasons e : ExitReasons.values())
			storeExitReasons.add(new KeyValueModel(e.ordinal(), e.getDesc()));
				
		RpcProxy<ListLoadResult<ModelData>> proxy = new RpcProxy<ListLoadResult<ModelData>>() {
			@Override
			public void load(Object loadConfig, final AsyncCallback<ListLoadResult<ModelData>> callback) {
				Multitone.svc.getAttendances((FilterPagingLoadConfig) loadConfig, new AsyncCallback<PagingLoadResult<ModelData>>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Registro de atendimentos", caught);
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
		loader.setSortField("id_attendance");
		loader.setSortDir(SortDir.DESC);

		final ListStore<ModelData> store = new ListStore<ModelData>(loader);

		GridCellRenderer<ModelData> renderer = new GridCellRenderer<ModelData>() {
			@Override
			public Object render(ModelData model, String property,
					ColumnData config, int rowIndex, int colIndex,
					ListStore<ModelData> store, Grid<ModelData> grid) {

				if (property.equals("enter_epoch")) {
					return model.get("enter_date");				
				} else if (property.equals("exit_epoch")) { 
					return model.get("exit_date");
				} else if (property.equals("elapsed")) {
					return Tools.formatElapsedTime((Long) model.get(property));
				} else if (property.equals("id_wing")) {
					return model.get("wing");
				} else if (property.equals("id_building")) {
					return model.get("building");
				} else if (property.equals("id_event_type")) {
					return model.get("event_type");
				} else if (property.equals("id_event_category")) {
					return model.get("event_category");
				} else if (property.equals("id_exit_reason")) {
					return model.get("exit_reason");
				} else if (property.equals("card") || property.equals("staff_member")) {
					if (model.get("id_staff_member") == null) {
						return "<span style=\"color: red;\">" + model.get(property) + "</span>";					
					} else {
						return model.get(property);
					}
				} else if (property.equals("groups")) {
					List<Integer> groupIds = Tools.getIdListFromString((String) model.get("id_groups"));
					List<String> groups = new ArrayList<String>();
					for (int id : groupIds) {
						KeyValueModel sg = staffGroupStore.findModel("id", id);
						if (sg == null) continue;
						groups.add(sg.getValue());
					}
					if (groups.isEmpty()) return "";
					return groups.toString().replaceAll("\\[|\\]", "");
				}
				return null;
			}
		};

		final GridFilters filters = new GridFilters();
		filters.getMessages().setFilterText("Filtro");
		filters.setLocal(false);  

		List<ColumnConfig> configs = new ArrayList<ColumnConfig>();
		ColumnConfig column = new ColumnConfig("id_attendance", "ID", 50);
		configs.add(column);
		filters.addFilter(Tools.createNumericFilter("id_attendance"));
		
		column = new ColumnConfig("id_event", "ID Evento", 50);
		configs.add(column);
		final NumericFilter idEventFilter = Tools.createNumericFilter("id_event");
		filters.addFilter(idEventFilter);
		TokenInfo ti = new TokenInfo(History.getToken());
		if (ti.getArgs().containsKey("id_event")) {
			try {
				List<FilterConfig> fcList = new ArrayList<FilterConfig>();
				FilterConfig config = new BaseNumericFilterConfig("numeric", "eq", Integer.parseInt(ti.getArgs().get("id_event")));
				fcList.add(config);
				idEventFilter.setValue(fcList);
			} catch (Exception e) {
				GWT.log(e.getMessage());
			}
		}		


		column = new ColumnConfig("id_event_category", "Categoria", 100);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createKeyValueStoreFilter("id_event_category", eventCategorieStore));

		column = new ColumnConfig("id_event_type", "Tipo do evento", 100);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createKeyValueStoreFilter("id_event_type", eventTypeStore));

		column = new ColumnConfig("id_building", "Unidade", 50);
		column.setRenderer(renderer);
		configs.add(column);

		column = new ColumnConfig("id_wing", "Ala", 50);
		column.setRenderer(renderer);
		configs.add(column);
		final ListFilter wingsFilter = Tools.createKeyValueStoreFilter("id_wing", wingStore); 
		filters.addFilter(wingsFilter);

		final ListFilter buildingsFilter = Tools.createKeyValueStoreFilter("id_building", buildingStore); 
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
						wingStore.removeAll();
						wingStore.add(arg0);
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

		column = new ColumnConfig("staff_member", "Nome", 150);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createStringFilter("staff_member"));

		column = new ColumnConfig("groups", "Grupos", 150);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createStringFilter("groups"));

		column = new ColumnConfig("card", "Cartão", 150);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createNumericFilter("card"));
		
		column = new ColumnConfig("badge", "Rauland ID", 150);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createNumericFilter("badge"));
		
		column = new ColumnConfig("badge_name", "Rauland", 150);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createStringFilter("badge_name"));
		
		column = new ColumnConfig("enter_epoch", "Entrada", 150);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createDateFilter("enter_epoch"));
		
		column = new ColumnConfig("exit_epoch", "Saída", 150);
		column.setRenderer(renderer);
		column.setHidden(true);
		configs.add(column);
		filters.addFilter(Tools.createDateFilter("exit_epoch"));

		column = new ColumnConfig("elapsed", "Duração", 80);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createNumericFilter("elapsed"));
				
		column = new ColumnConfig("id_exit_reason", "Tipo da saída", 150);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createKeyValueStoreFilter("id_exit_reason", storeExitReasons));
				
		ColumnModel cm = new ColumnModel(configs);
				
		final Grid<ModelData> grid = new Grid<ModelData>(store, cm);
		grid.disableTextSelection(false);
		grid.getView().setEmptyText("Não há dados a exibir");
		grid.addPlugin(filters);
		grid.setBorders(true);
		grid.setStripeRows(true);
		grid.setColumnLines(true);
		grid.setAutoExpandMax(1920);
		grid.setAutoExpandColumn("id_exit_reason");		
		grid.setColumnReordering(true);
		
		Tools.setupPrintButton(btnPrint, store, ExportTypes.CARD_ATTENDANCES);
		Tools.setupExportButton(btnExport, store, ExportTypes.CARD_ATTENDANCES);		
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

		Multitone.svc.getSetupData(Arrays.asList("staff_groups","handsets", "buildings", "wings", "event_types", "event_categories"), new AsyncCallback<Map<String,List<? extends BaseModel>>>() {
			@SuppressWarnings("unchecked")
			@Override
			public void onSuccess(Map<String, List<? extends BaseModel>> result) {
				staffGroupStore.add( (List<KeyValueModel>) result.get("staff_groups"));
				handsetStore.add( (List<KeyValueModel>) result.get("handsets"));			
				buildingStore.add( (List<KeyValueModel>) result.get("buildings"));
				wingStore.add( (List<KeyValueModel>) result.get("wings"));
				eventCategorieStore.add( (List<KeyValueModel>) result.get("event_categories"));
				eventTypeStore.add( (List<KeyValueModel>) result.get("event_types"));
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