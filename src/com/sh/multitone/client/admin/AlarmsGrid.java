package com.sh.multitone.client.admin;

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
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.PagingToolBarEx;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.ExportSettings.ExportTypes;
import com.sh.multitone.shared.KeyValueModel;
import com.sh.multitone.shared.Alarm.AlarmTypes;

public class AlarmsGrid extends Composite {	
	public AlarmsGrid() {
		final Button btnPrint = new Button("Gerar PDF");
		final Button btnExport = new Button("Exportar");
		final List<Integer> alarmsFilter = new ArrayList<Integer>();
		RpcProxy<ListLoadResult<ModelData>> proxy = new RpcProxy<ListLoadResult<ModelData>>() {
			@Override
			public void load(Object loadConfig, final AsyncCallback<ListLoadResult<ModelData>> callback) {
				Multitone.svc.getAlarms(0, alarmsFilter, (FilterPagingLoadConfig) loadConfig, new AsyncCallback<PagingLoadResult<ModelData>>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Registro de alarmes", caught);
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
		loader.setSortField("alarm_epoch");
		loader.setSortDir(SortDir.DESC);

		final ListStore<ModelData> store = new ListStore<ModelData>(loader);
		List<ColumnConfig> configs = new ArrayList<ColumnConfig>();

		GridCellRenderer<ModelData> renderer = new GridCellRenderer<ModelData>() {
			@Override
			public Object render(ModelData model, String property,
					ColumnData config, int rowIndex, int colIndex,
					ListStore<ModelData> store, Grid<ModelData> grid) {
				if (property.equals("id_alarm_type")) {
					return model.get("alarm_type");
				} else if (property.equals("alarm_epoch")){
					return model.get("alarm_date");
				} else { // email_result
					String emailResult = model.get("email_result");
					if (emailResult.equals("N/A") || emailResult.equals("Enviado"))
						return emailResult;
					else
						return "<span class=\"cell-error\">" + emailResult + "</span>";						
				}					
			}
		};

		GridFilters filters = new GridFilters();
		filters.getMessages().setFilterText("Filtro");
		filters.setLocal(false);  

		ColumnConfig column = new ColumnConfig("id_alarm", "ID", 50);
		configs.add(column);		
		filters.addFilter(Tools.createNumericFilter("id_alarm"));

		column = new ColumnConfig("alarm_epoch", "Data", 150);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createDateFilter("alarm_epoch"));

		column = new ColumnConfig("id_alarm_type", "Tipo do alarme", 200);
		column.setRenderer(renderer);
		configs.add(column);
		ListStore<KeyValueModel> storeAlarmTypes = new ListStore<KeyValueModel>();
		for (AlarmTypes a : AlarmTypes.values()) {
			if (!a.isAllowed()) continue;
			alarmsFilter.add(a.getId());
			storeAlarmTypes.add(new KeyValueModel(a.getId(), a.getText()));
		}
		storeAlarmTypes.sort("value", SortDir.ASC);
		filters.addFilter(Tools.createKeyValueStoreFilter("id_alarm_type", storeAlarmTypes));

		column = new ColumnConfig("alarm_data", "Dados do alarme", 250);
		configs.add(column);
		filters.addFilter(Tools.createStringFilter("alarm_data"));

		column = new CheckColumnConfig("alarm", "Alarme", 80);
		column.setAlignment(HorizontalAlignment.CENTER);
		configs.add(column);
		filters.addFilter(Tools.createBooleanFilter("alarm"));

		column = new ColumnConfig("email_result", "Resultado do email", 200);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createStringFilter("email_result"));

		ColumnModel cm = new ColumnModel(configs);

		final Grid<ModelData> grid = new Grid<ModelData>(store, cm);
		grid.disableTextSelection(false);
		grid.getView().setEmptyText("Não há dados a exibir");
		grid.addPlugin(filters);
		grid.setBorders(true);
		grid.setStripeRows(true);
		grid.setColumnLines(true);
		grid.setAutoExpandMax(1920);
		grid.setAutoExpandColumn("alarm_data");		
		Tools.disallowHideColumns(grid);		

		Tools.setupPrintButton(btnPrint, store, ExportTypes.ALARMS);
		Tools.setupExportButton(btnExport, store, ExportTypes.ALARMS);

		btnPrint.setEnabled(false);
		btnExport.setEnabled(false);
		ContentPanel cp = new ContentPanel();
		cp.setBodyBorder(true);
		cp.setFrame(true);
		cp.setHeaderVisible(false);
		cp.setButtonAlign(HorizontalAlignment.CENTER);
		cp.setLayout(new FitLayout());

		cp.add(grid);		

		PagingToolBarEx toolBar = new PagingToolBarEx(grid);
		toolBar.addComponent(btnPrint);
		toolBar.addComponent(btnExport);
		
		toolBar.bind(loader);
		cp.setBottomComponent(toolBar);

		Tools.adjustGridColumns(grid, cp);

		toolBar.refresh();
	
		initComponent(cp);

	}
}