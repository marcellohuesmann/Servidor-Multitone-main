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
import com.extjs.gxt.ui.client.widget.grid.filters.ListFilter;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.PagingToolBarEx;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.ExportSettings.ExportTypes;
import com.sh.multitone.shared.KeyValueModel;

public class TagTrackingGrid extends Composite {	
	private static final String GRID_NAME = ReportsMenu.currentReportToken;
	
	public TagTrackingGrid() {
		final Button btnPrint = new Button("Gerar PDF");	
		final Button btnExport = new Button("Exportar");

		final ListStore<KeyValueModel> storeBuildings = new ListStore<KeyValueModel>();
		final ListStore<KeyValueModel> storeWings = new ListStore<KeyValueModel>();

		RpcProxy<ListLoadResult<ModelData>> proxy = new RpcProxy<ListLoadResult<ModelData>>() {
			@Override
			public void load(Object loadConfig, final AsyncCallback<ListLoadResult<ModelData>> callback) {
				Multitone.svc.getCentrakTrackingReport((FilterPagingLoadConfig) loadConfig, new AsyncCallback<PagingLoadResult<ModelData>>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Registro de tags", caught);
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

				if (property.equals("t0") || property.equals("t1")) {
					return model.get(property + "_date");
				} else if (property.equals("duration")) {
					return Tools.formatElapsedTime((Long) model.get(property));
				} else if (property.equals("id_wing")) {
					return model.get("wing");
				} else if (property.equals("id_building")) {
					return model.get("building");
				} else if (property.equals("setup_start")) {
					return model.get("surgery_date");
				}
				return null;
			}
		};

		GridFilters filters = new GridFilters();
		filters.getMessages().setFilterText("Filtro");
		filters.setLocal(false);  

		List<ColumnConfig> configs = new ArrayList<ColumnConfig>();
		ColumnConfig column = new ColumnConfig("id_centrak_tag_tracking", "ID", 50);
		configs.add(column);
		filters.addFilter(Tools.createNumericFilter("id_centrak_tag_tracking"));

		column = new ColumnConfig("id_centrak_tag", "ID Tag", 50);
		filters.addFilter(Tools.createNumericFilter("id_centrak_tag"));
		column.setHidden(true);
		configs.add(column);		

		column = new ColumnConfig("tag", "Tag", 50);
		filters.addFilter(Tools.createNumericFilter("tag"));
		configs.add(column);		

		column = new ColumnConfig("id_mv", "Aviso", 80);
		configs.add(column);		
		filters.addFilter(Tools.createNumericFilter("id_mv"));

		column = new ColumnConfig("patient", "Paciente", 150);
		configs.add(column);		
		filters.addFilter(Tools.createStringFilter("patient"));
		
		column = new ColumnConfig("setup_start", "Data", 150);
		column.setRenderer(renderer);
		configs.add(column);		
		filters.addFilter(Tools.createDateFilter("setup_start"));

		column = new ColumnConfig("staff_member", "Agente", 100);
		configs.add(column);		
		filters.addFilter(Tools.createStringFilter("staff_member"));

		column = new ColumnConfig("registration", "Matrícula", 80);
		configs.add(column);
		filters.addFilter(Tools.createStringFilter("registration"));

		column = new ColumnConfig("asset", "Equipamento", 100);
		configs.add(column);		
		filters.addFilter(Tools.createStringFilter("asset"));

		column = new ColumnConfig("code", "Código", 80);
		configs.add(column);
		filters.addFilter(Tools.createStringFilter("code"));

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

		column = new ColumnConfig("t0", "Entrada", 120);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createDateFilter("t0"));

		column = new ColumnConfig("t1", "Saída", 120);
		column.setRenderer(renderer);
		column.setHidden(true);
		configs.add(column);
		filters.addFilter(Tools.createDateFilter("t1"));

		column = new ColumnConfig("duration", "Duração", 80);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createNumericFilter("duration"));
	
		column = new CheckColumnConfig("checkout", "Checkout", 60);
		column.setAlignment(HorizontalAlignment.CENTER);
		filters.addFilter(Tools.createBooleanFilter("checkout"));
		configs.add(column);
		
		ColumnModel cm = new ColumnModel(configs);

		final Grid<ModelData> grid = new Grid<ModelData>(store, cm);
		grid.disableTextSelection(false);
		grid.getView().setEmptyText("Não há dados a exibir");
		grid.addPlugin(filters);
		grid.setBorders(true);
		grid.setStripeRows(true);
		grid.setColumnLines(true);
//		grid.setAutoExpandMax(1920);
//		grid.setAutoExpandColumn("cancel_reason");		
		grid.setColumnReordering(true);
		
		grid.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);

		Tools.setupPrintButton(btnPrint, store, ExportTypes.TAG_TRACKING);
		Tools.setupExportButton(btnExport, store, ExportTypes.TAG_TRACKING);		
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

		Multitone.svc.getSetupData(Arrays.asList("buildings", "wings"), new AsyncCallback<Map<String,List<? extends BaseModel>>>() {
			@SuppressWarnings("unchecked")
			@Override
			public void onSuccess(Map<String, List<? extends BaseModel>> result) {
				storeBuildings.add( (List<KeyValueModel>) result.get("buildings"));
				storeWings.add( (List<KeyValueModel>) result.get("wings"));				
				toolBar.ready();
			}

			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Registro de eventos - dados de configuração", caught);
			}
		});

	}
}