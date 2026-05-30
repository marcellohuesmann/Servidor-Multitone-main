package com.sh.multitone.client.interfaces;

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
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.ComponentEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.widget.Composite;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.Label;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.button.ToggleButton;
import com.extjs.gxt.ui.client.widget.grid.CheckColumnConfig;
import com.extjs.gxt.ui.client.widget.grid.ColumnConfig;
import com.extjs.gxt.ui.client.widget.grid.ColumnData;
import com.extjs.gxt.ui.client.widget.grid.ColumnModel;
import com.extjs.gxt.ui.client.widget.grid.Grid;
import com.extjs.gxt.ui.client.widget.grid.GridCellRenderer;
import com.extjs.gxt.ui.client.widget.grid.filters.GridFilters;
import com.extjs.gxt.ui.client.widget.grid.filters.ListFilter;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.extjs.gxt.ui.client.widget.toolbar.ToolBar;
import com.google.gwt.core.client.Scheduler;
import com.google.gwt.core.client.Scheduler.ScheduledCommand;
import com.google.gwt.user.client.Timer;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.PagingToolBarEx;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.KeyValueModel;
import com.sh.multitone.shared.Alarm.AlarmTypes;

public class AlarmsGrid extends Composite {
	private int hours = 2;
	public AlarmsGrid(AlarmTypes ... alarmTypes) {
		final List<Integer> alarmFilters = new ArrayList<Integer>();
		for (AlarmTypes at : alarmTypes) {
			alarmFilters.add(at.getId());
		}
		
		RpcProxy<ListLoadResult<ModelData>> proxy = new RpcProxy<ListLoadResult<ModelData>>() {
			@Override
			public void load(Object loadConfig, final AsyncCallback<ListLoadResult<ModelData>> callback) {
				Multitone.svc.getAlarms(hours, alarmFilters, (FilterPagingLoadConfig) loadConfig, new AsyncCallback<PagingLoadResult<ModelData>>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Registro de alarmes", caught);
						callback.onFailure(caught);
					}

					@Override
					public void onSuccess(PagingLoadResult<ModelData> result) {
						callback.onSuccess(result);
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
		for (AlarmTypes a : alarmTypes) {
			storeAlarmTypes.add(new KeyValueModel(a.getId(), a.getText()));
		}
		storeAlarmTypes.sort("value", SortDir.ASC);
		ListFilter filter = Tools.createKeyValueStoreFilter("id_alarm_type", storeAlarmTypes);
//		filter.setValue(storeAlarmTypes.getModels());		
		filters.addFilter(filter);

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

		ContentPanel cp = new ContentPanel();
		cp.setBodyBorder(true);
		cp.setFrame(true);
		cp.setHeaderVisible(false);
		cp.setButtonAlign(HorizontalAlignment.CENTER);
		cp.setLayout(new FitLayout());

		cp.add(grid);		

		final PagingToolBarEx toolBar = new PagingToolBarEx(grid);

		final ToolBar top = new ToolBar();
		top.setAlignment(HorizontalAlignment.CENTER);
		top.add(new Label("Exibir alarmes das últimas:"));
		int[] hours = {2,4,6,8,12,24};
		SelectionListener<ButtonEvent> listener = new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(ButtonEvent ce) {
				AlarmsGrid.this.hours = ce.getButton().getData("hour");
				loader.load();
			}
		};
		
		for (Integer i : hours){
			ToggleButton b = new ToggleButton(i + "hs", listener);
			b.setToggleGroup("default");
			b.setAllowDepress(false);
			if (AlarmsGrid.this.hours == i) {
				b.toggle(true);
			}
			b.setData("hour", i);
			top.add(b);
		}			
		
		cp.setTopComponent(top);
		final Timer t = new Timer() {			
			@Override
			public void run() {
				loader.load();
			}
		};
		t.scheduleRepeating(30000);
		final Button b = new Button("Cancelar atualização automática", new SelectionListener<ButtonEvent>() {			
			@Override
			public void componentSelected(ButtonEvent ce) {
				if (ce.getButton().getHtml().contains("Cancelar")) {
					t.cancel();
					ce.getButton().setHtml("Ativar atualização automática");
				} else {
					t.scheduleRepeating(30000);
					ce.getButton().setHtml("Cancelar atualização automática");
				}
			}
		});
		
		addListener(Events.Detach, new Listener<ComponentEvent>() {
			@Override
			public void handleEvent(ComponentEvent be) {
				t.cancel();
			}
		});
		toolBar.addComponent(b);
		
		toolBar.bind(loader);
		cp.setBottomComponent(toolBar);

		Tools.adjustGridColumns(grid, cp);

		Scheduler.get().scheduleDeferred(new ScheduledCommand() {			
			@Override
			public void execute() {
				toolBar.refresh();
			}
		});
	
		initComponent(cp);

	}
}