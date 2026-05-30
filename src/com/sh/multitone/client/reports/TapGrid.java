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
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.PagingToolBarEx;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.ExportSettings.ExportTypes;
import com.sh.multitone.shared.KeyValueModel;

public class TapGrid extends Composite {	
	public TapGrid() {
		final Button btnPrint = new Button("Gerar PDF");			
		final Button btnExport = new Button("Exportar");
		final ListStore<KeyValueModel> storeBuildings = new ListStore<KeyValueModel>();
		final ListStore<KeyValueModel> storeWings = new ListStore<KeyValueModel>();
		final ListStore<KeyValueModel> storeEventCategories = new ListStore<KeyValueModel>();
		final ListStore<KeyValueModel> storeEventTypes = new ListStore<KeyValueModel>();
				
		RpcProxy<ListLoadResult<ModelData>> proxy = new RpcProxy<ListLoadResult<ModelData>>() {
			@Override
			public void load(Object loadConfig, final AsyncCallback<ListLoadResult<ModelData>> callback) {
				Multitone.svc.getTapLog((FilterPagingLoadConfig) loadConfig, new AsyncCallback<PagingLoadResult<ModelData>>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Registro TAP", caught);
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
		loader.setSortField("id_tap_log");
		loader.setSortDir(SortDir.DESC);

		final ListStore<ModelData> store = new ListStore<ModelData>(loader);

		GridCellRenderer<ModelData> renderer = new GridCellRenderer<ModelData>() {
			@Override
			public Object render(ModelData model, String property,
					ColumnData config, int rowIndex, int colIndex,
					ListStore<ModelData> store, Grid<ModelData> grid) {

				if (property.equals("start_time")) 
					return model.get("start_date");
				else if (property.equals("end_time")) 
					return model.get("end_date");
				else if (property.equals("total_time"))
					return Tools.formatElapsedTime((Long) model.get(property));
				else if (property.equals("id_building"))
					return model.get("building");
				else if (property.equals("id_wing"))
					return model.get("wing");
				else if (property.equals("id_event_category"))
					return model.get("event_category");
				else if (property.equals("id_event_type"))
					return model.get("event_type");
				return null;
			}
		};

		GridFilters filters = new GridFilters();
		filters.getMessages().setFilterText("Filtro");
		filters.setLocal(false);  

		List<ColumnConfig> configs = new ArrayList<ColumnConfig>();
		ColumnConfig column = new ColumnConfig("id_tap_log", "ID", 50);
		configs.add(column);
		filters.addFilter(Tools.createNumericFilter("id_tap_log"));
		
		column = new ColumnConfig("id_event", "ID Evento", 50);
		configs.add(column);
		filters.addFilter(Tools.createNumericFilter("id_event"));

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
		
		column = new ColumnConfig("start_time", "Data inicial", 150);
		column.setRenderer(renderer);
		configs.add(column);		
		filters.addFilter(Tools.createDateFilter("start_time"));
		
		column = new ColumnConfig("end_time", "Data final", 150);
		column.setRenderer(renderer);
		column.setHidden(true);
		configs.add(column);		
		filters.addFilter(Tools.createDateFilter("end_time"));
		
		column = new ColumnConfig("total_time", "Duração", 80);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createNumericFilter("total_time"));
				
		column = new ColumnConfig("ttl", "TTL", 150);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createNumericFilter("ttl"));

		column = new ColumnConfig("address", "Pager", 150);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createStringFilter("address"));

		column = new ColumnConfig("message", "Mensagem", 150);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createStringFilter("message"));
				
		column = new ColumnConfig("response", "Resposta", 150);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createStringFilter("response"));

		ColumnModel cm = new ColumnModel(configs);
				
		final Grid<ModelData> grid = new Grid<ModelData>(store, cm);
		grid.disableTextSelection(false);
		grid.getView().setEmptyText("Não há dados a exibir");
		grid.addPlugin(filters);
		grid.setBorders(true);
		grid.setStripeRows(true);
		grid.setColumnLines(true);
		grid.setAutoExpandMax(1920);
		grid.setAutoExpandColumn("message");		
		grid.setColumnReordering(true);
		
		Tools.setupPrintButton(btnPrint, store, ExportTypes.TAP);
		Tools.setupExportButton(btnExport, store, ExportTypes.TAP);		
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

		Multitone.svc.getSetupData(Arrays.asList("buildings", "wings", "event_types", "event_categories"), new AsyncCallback<Map<String,List<? extends BaseModel>>>() {
			@SuppressWarnings("unchecked")
			@Override
			public void onSuccess(Map<String, List<? extends BaseModel>> result) {
				storeBuildings.add( (List<KeyValueModel>) result.get("buildings"));
				storeWings.add( (List<KeyValueModel>) result.get("wings"));				
				storeEventCategories.add( (List<KeyValueModel>) result.get("event_categories"));
				storeEventTypes.add( (List<KeyValueModel>) result.get("event_types"));
				toolBar.ready();				
			}
			
			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("TAP - dados de configuração", caught);
			}
		});

	}
}