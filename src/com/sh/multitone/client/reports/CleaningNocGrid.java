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
import com.sh.multitone.client.reports.ReportsMenu.ReportsMenuOptions;
import com.sh.multitone.shared.ExportSettings.ExportTypes;
import com.sh.multitone.shared.KeyValueModel;

public class CleaningNocGrid extends Composite {	
	private static final String GRID_NAME = ReportsMenu.currentReportToken;
	
	public CleaningNocGrid() {
		final Button btnPrint = new Button("Gerar PDF");	
		final Button btnExport = new Button("Exportar");

		final ListStore<KeyValueModel> storeBuildings = new ListStore<KeyValueModel>();
		final ListStore<KeyValueModel> storeWings = new ListStore<KeyValueModel>();

		RpcProxy<ListLoadResult<ModelData>> proxy = new RpcProxy<ListLoadResult<ModelData>>() {
			@Override
			public void load(Object loadConfig, final AsyncCallback<ListLoadResult<ModelData>> callback) {
				Multitone.svc.getCleaningNoc((FilterPagingLoadConfig) loadConfig, new AsyncCallback<PagingLoadResult<ModelData>>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException(ReportsMenuOptions.CLEANING_NOC.desc, caught);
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

				if (property.equals("sp") || 
						property.equals("ph") || 
						property.equals("l0") || property.equals("l1") || 
						property.equals("p0") || property.equals("p1") ||
						property.equals("l20") || property.equals("l21") || 
						property.equals("p20") || property.equals("p21") ||
						property.equals("sm") ||
						property.equals("m0") || property.equals("m1") ||
						property.equals("cl") || property.equals("cm") ||
						property.equals("f") 
						) {
					return model.get(property + "_date");
				} else if (property.equals("ag_l") || property.equals("l") || 
						property.equals("ag_p") || property.equals("p") || 
						property.equals("ag_m") || property.equals("m") ||
						property.equals("t")) {
					return Tools.formatElapsedTime((Long) model.get(property));
				} else if (property.equals("id_wing")) {
					return model.get("wing");
				} else if (property.equals("id_building")) {
					return model.get("building");
				} 
				return null;
			}
		};

		GridFilters filters = new GridFilters();
		filters.getMessages().setFilterText("Filtro");
		filters.setLocal(false);  

		List<ColumnConfig> configs = new ArrayList<ColumnConfig>();
		ColumnConfig column = new ColumnConfig("cd_atendimento", "Atendimento", 80);
		configs.add(column);
		filters.addFilter(Tools.createNumericFilter("cd_atendimento"));

		column = new ColumnConfig("cd_leito", "Leito MV", 60);
		column.setHidden(true);
		configs.add(column);
		filters.addFilter(Tools.createNumericFilter("cd_leito"));

		column = new ColumnConfig("id_building", "Unidade", 50);
		column.setHidden(true);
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

		column = new ColumnConfig("room", "Quarto", 50);
		configs.add(column);
		filters.addFilter(Tools.createStringFilter("room"));

		column = new ColumnConfig("bed", "L", 20);
		column.setToolTip("Leito");
		configs.add(column);
		filters.addFilter(Tools.createStringFilter("bed"));

		column = new ColumnConfig("tp_leito", "T", 30);
		column.setToolTip("Tipo de leito");
		column.setAlignment(HorizontalAlignment.CENTER);
		configs.add(column);
		filters.addFilter(Tools.createStringFilter("tp_leito"));

		column = new ColumnConfig("tp_saida_leito", "TS", 30);
		column.setToolTip("Tipo de saída do leito");
		column.setAlignment(HorizontalAlignment.CENTER);
		configs.add(column);
		filters.addFilter(Tools.createStringFilter("tp_saida_leito"));

		column = new ColumnConfig("sp", "Saída", 150);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createDateFilter("sp"));

		column = new ColumnConfig("cd_solicitacao_limpeza", "ID SL", 50);
		column.setToolTip("Código de solicitação de limpeza");
		column.setAlignment(HorizontalAlignment.CENTER);
		configs.add(column);
		filters.addFilter(Tools.createNumericFilter("cd_solicitacao_limpeza"));
		
		column = new ColumnConfig("ph", "Solicitação limpeza", 120);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createDateFilter("ph"));

		column = new ColumnConfig("l0", "Início higienização", 120);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createDateFilter("l0"));

		column = new ColumnConfig("l1", "Fim higienização", 120);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createDateFilter("l1"));

		column = new ColumnConfig("p0", "Início pós-limpeza", 120);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createDateFilter("p0"));

		column = new ColumnConfig("p1", "Fim pós-limpeza", 120);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createDateFilter("p1"));

		column = new ColumnConfig("cd_solicitacao_manut", "ID SM", 50);		
		column.setToolTip("Código de solicitação de manutenção");
		column.setAlignment(HorizontalAlignment.CENTER);
		configs.add(column);
		filters.addFilter(Tools.createNumericFilter("cd_solicitacao_manut"));

		column = new ColumnConfig("sm", "Solicitação manutenção", 120);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createDateFilter("sm"));

		column = new ColumnConfig("m0", "Início manutenção", 120);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createDateFilter("m0"));

		column = new ColumnConfig("m1", "Fim manutenção", 120);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createDateFilter("m1"));

		column = new ColumnConfig("l20", "Início higienização 2", 120);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createDateFilter("l20"));

		column = new ColumnConfig("l21", "Fim higienização 2", 120);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createDateFilter("l21"));

//		column = new ColumnConfig("p20", "Início pós-limpeza 2", 120);
//		column.setRenderer(renderer);
//		configs.add(column);
//		filters.addFilter(Tools.createDateFilter("p20"));
//
//		column = new ColumnConfig("p21", "Fim pós-limpeza 2", 120);
//		column.setRenderer(renderer);
//		configs.add(column);
//		filters.addFilter(Tools.createDateFilter("p21"));
		
		column = new ColumnConfig("cl", "Canc. limpeza", 120);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createDateFilter("cl"));

		column = new ColumnConfig("cm", "Canc. manut.", 120);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createDateFilter("cm"));

		column = new ColumnConfig("f", "Liberação", 120);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createDateFilter("f"));

		column = new ColumnConfig("ag_l", "Ag. higienização", 80);
		column.setAlignment(HorizontalAlignment.CENTER);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createNumericFilter("ag_l"));

		column = new ColumnConfig("l", "Higienização", 80);
		column.setAlignment(HorizontalAlignment.CENTER);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createNumericFilter("l"));

		column = new ColumnConfig("ag_p", "Ag. PL", 80);
		column.setAlignment(HorizontalAlignment.CENTER);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createNumericFilter("ag_p"));

		column = new ColumnConfig("p", "Pós-limpeza", 80);
		column.setAlignment(HorizontalAlignment.CENTER);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createNumericFilter("p"));
		
		column = new ColumnConfig("ag_m", "Ag. M", 80);
		column.setAlignment(HorizontalAlignment.CENTER);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createNumericFilter("ag_m"));

		column = new ColumnConfig("m", "Manutenção", 80);
		column.setAlignment(HorizontalAlignment.CENTER);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createNumericFilter("m"));

		column = new ColumnConfig("t", "Total giro", 80);
		column.setAlignment(HorizontalAlignment.CENTER);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createNumericFilter("t"));

		ColumnModel cm = new ColumnModel(configs);

		final Grid<ModelData> grid = new Grid<ModelData>(store, cm);
		grid.disableTextSelection(false);
		grid.getView().setEmptyText("Não há dados a exibir");
//		grid.getView().setForceFit(true);
		grid.addPlugin(filters);
		grid.setBorders(true);
		grid.setStripeRows(true);
		grid.setColumnLines(true);
		grid.setColumnReordering(true);
		
		Tools.setupPrintButton(btnPrint, store, ExportTypes.CLEANING_NOC);
		Tools.setupExportButton(btnExport, store, ExportTypes.CLEANING_NOC);		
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
				Tools.handleException(ReportsMenuOptions.CLEANING_NOC.desc +  " - dados de configuração", caught);
			}
		});

	}
}