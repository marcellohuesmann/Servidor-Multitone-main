package com.sh.multitone.client.transport;

import java.util.ArrayList;
import java.util.List;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.Style.SelectionMode;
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
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.Label;
import com.extjs.gxt.ui.client.widget.TabItem;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.button.ToggleButton;
import com.extjs.gxt.ui.client.widget.grid.ColumnConfig;
import com.extjs.gxt.ui.client.widget.grid.ColumnData;
import com.extjs.gxt.ui.client.widget.grid.ColumnModel;
import com.extjs.gxt.ui.client.widget.grid.Grid;
import com.extjs.gxt.ui.client.widget.grid.GridCellRenderer;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.extjs.gxt.ui.client.widget.toolbar.ToolBar;
import com.google.gwt.user.client.Timer;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.PagingToolBarEx;
import com.sh.multitone.client.Tools;

public class TransportLogGridTab extends TabItem {
	private static final int REFRESH = 30000;
	private int hours = 2;
	private PagingToolBarEx toolBar;
	private boolean paused;
	private Timer timer;
	private Button btnPause;

	public TransportLogGridTab() {
		setText("Histórico");
		setLayout(new FitLayout());
		
		RpcProxy<ListLoadResult<ModelData>> proxy = new RpcProxy<ListLoadResult<ModelData>>() {
			@Override
			public void load(Object loadConfig, final AsyncCallback<ListLoadResult<ModelData>> callback) {
				Multitone.svc.getTransports(hours, (FilterPagingLoadConfig) loadConfig, new AsyncCallback<PagingLoadResult<ModelData>>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Registro de transporte", caught);
						callback.onFailure(caught);
					}

					@Override
					public void onSuccess(PagingLoadResult<ModelData> result) {
						callback.onSuccess(result);
						if (!paused && timer != null) {
							timer.cancel();
							timer.schedule(REFRESH);						
						}						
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

				if (property.equals("t0") || property.equals("t1") || property.equals("t2") || property.equals("t4"))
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
				}

				return null;
			}
		};

		List<ColumnConfig> configs = new ArrayList<ColumnConfig>();
		ColumnConfig column = new ColumnConfig("id_transport", "ID", 50);
		configs.add(column);

		column = new ColumnConfig("id_patient", "Atendimento", 80);
		configs.add(column);
		
		column = new ColumnConfig("priority", "P", 40);
		configs.add(column);
		 
		column = new ColumnConfig("requester_name", "Solicitante", 100);
		configs.add(column);

		column = new ColumnConfig("patient_name", "Paciente", 100);
		configs.add(column);

		column = new ColumnConfig("id_transport_type", "Tipo", 100);
		column.setRenderer(renderer);
		configs.add(column);

		column = new ColumnConfig("id_transport_reason", "Motivo", 100);
		column.setRenderer(renderer);
		configs.add(column);

		column = new ColumnConfig("id_t0_event_source", "T0 origem", 100);
		column.setHidden(true);
		column.setRenderer(renderer);
		configs.add(column);

		column = new ColumnConfig("t0_event_data", "T0 dados", 80);
		column.setHidden(true);
		configs.add(column);

		column = new ColumnConfig("id_t1_event_source", "T1 origem", 100);
		column.setHidden(true);
		column.setRenderer(renderer);
		configs.add(column);

		column = new ColumnConfig("t1_event_data", "T1 dados", 80);
		column.setHidden(true);
		configs.add(column);

		column = new ColumnConfig("id_t2_event_source", "T2 origem", 100);
		column.setHidden(true);
		column.setRenderer(renderer);
		configs.add(column);

		column = new ColumnConfig("t2_event_data", "T2 dados", 80);
		column.setHidden(true);
		configs.add(column);

		column = new ColumnConfig("id_t3_event_source", "T3 origem", 100);
		column.setHidden(true);
		column.setRenderer(renderer);
		configs.add(column);

		column = new ColumnConfig("t3_event_data", "T3 dados", 80);
		column.setHidden(true);
		configs.add(column);

		column = new ColumnConfig("id_t4_event_source", "T4 origem", 100);
		column.setHidden(true);
		column.setRenderer(renderer);
		configs.add(column);

		column = new ColumnConfig("t4_event_data", "T4 dados", 80);
		column.setHidden(true);
		configs.add(column);

		column = new ColumnConfig("id_sector0", "Setor", 80);
		column.setRenderer(renderer);
		configs.add(column);		

		column = new ColumnConfig("id_building0", "Unidade O", 50);
		column.setRenderer(renderer);
		configs.add(column);		

		column = new ColumnConfig("id_wing0", "Ala O", 50);
		column.setRenderer(renderer);
		configs.add(column);

		column = new ColumnConfig("room0", "Quarto O", 80);
		column.setRenderer(renderer);
		configs.add(column);

		column = new ColumnConfig("id_sector1", "Setor D", 80);
		column.setHidden(true);
		column.setRenderer(renderer);
		configs.add(column);		

		column = new ColumnConfig("id_building1", "Unidade D", 50);
		column.setRenderer(renderer);
		configs.add(column);		

		column = new ColumnConfig("id_wing1", "Ala D", 50);
		column.setRenderer(renderer);
		configs.add(column);

		column = new ColumnConfig("room1", "Quarto D", 80);
		column.setRenderer(renderer);
		configs.add(column);

		column = new ColumnConfig("t0", "Data", 120);
		column.setRenderer(renderer);
		configs.add(column);

		column = new ColumnConfig("t1", "Data alocação", 120);
		column.setRenderer(renderer);
		column.setHidden(true);
		configs.add(column);
		
		column = new ColumnConfig("t2", "Data aceite", 120);
		column.setRenderer(renderer);
		column.setHidden(true);
		configs.add(column);

		column = new ColumnConfig("t3", "Data início", 120);
		column.setRenderer(renderer);
		column.setHidden(true);
		configs.add(column);

		column = new ColumnConfig("t4", "Data finalização", 120);
		column.setRenderer(renderer);
		column.setHidden(true);
		configs.add(column);

		column = new ColumnConfig("allocation_time", "Alocação", 60);
		column.setHidden(true);
		column.setRenderer(renderer);
		configs.add(column);

		column = new ColumnConfig("accept_time", "Aceite", 60);
		column.setRenderer(renderer);
		configs.add(column);

		column = new ColumnConfig("response_time", "Início", 60);
		column.setRenderer(renderer);
		configs.add(column);

		column = new ColumnConfig("activity_time", "Atividade", 60);
		column.setRenderer(renderer);
		configs.add(column);

		column = new ColumnConfig("total_time", "Total", 60);
		column.setRenderer(renderer);
		configs.add(column);

		column = new ColumnConfig("cancel_reason", "Cancelamento", 150);
		column.setHidden(true);
		configs.add(column);

		column = new ColumnConfig("handsets", "Ramais móveis", 150);
		configs.add(column);
		
		column = new ColumnConfig("remarks", "Observações", 150);
		column.setHidden(true);
		configs.add(column);

		ColumnModel cm = new ColumnModel(configs);

		final Grid<ModelData> grid = new Grid<ModelData>(store, cm);
		grid.disableTextSelection(false);
		grid.getView().setEmptyText("Não há dados a exibir");
		grid.setBorders(true);
		grid.setStripeRows(true);
		grid.setColumnLines(true);
		grid.setAutoExpandMax(1920);
		grid.setAutoExpandColumn("cancel_reason");		

		grid.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);

		final ContentPanel cp = new ContentPanel();
		cp.setBodyBorder(true);
		cp.setFrame(true);
		cp.setHeaderVisible(false);
		cp.setButtonAlign(HorizontalAlignment.CENTER);
		cp.setLayout(new FitLayout());
		cp.add(grid);		

		Tools.adjustGridColumns(grid, cp);

		toolBar = new PagingToolBarEx();
		toolBar.bind(loader);
		cp.setBottomComponent(toolBar);		
				
		final ToolBar top = new ToolBar();
		top.setAlignment(HorizontalAlignment.CENTER);
		top.add(new Label("Exibir registros das últimas:"));
		int[] hours = {2,4,6,8,12,24};
		SelectionListener<ButtonEvent> listener = new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(ButtonEvent ce) {
				TransportLogGridTab.this.hours = ce.getButton().getData("hour");
				loader.load();
			}
		};
		
		for (Integer i : hours){
			ToggleButton b = new ToggleButton(i + "hs", listener);
			b.setToggleGroup("default");
			b.setAllowDepress(false);
			if (TransportLogGridTab.this.hours == i) {
				b.toggle(true);
			}
			b.setData("hour", i);
			top.add(b);
		}			
		
		cp.setTopComponent(top);

		btnPause = new Button("", new SelectionListener<ButtonEvent>() {			
			@Override
			public void componentSelected(ButtonEvent ce) {
				setPaused(!paused);
			}
		});
		
		addListener(Events.Detach, new Listener<ComponentEvent>() {
			@Override
			public void handleEvent(ComponentEvent be) {
				if (timer != null) {
					timer.cancel();
					timer = null;
				}
			}
		});
		toolBar.addComponent(btnPause);

		add(cp);		
		
		timer = new Timer() {
			@Override
			public void run() {
				loader.load();
			}			
		};
		
		setPaused(true);
	}
	
	public void setPaused(boolean paused) {
		this.paused = paused;
		btnPause.setHtml(paused ? "Ativar atualização automática": "Cancelar atualização automática");
		if (timer != null) timer.cancel();
		
		if (paused == false && timer != null) {
			timer.schedule(0);
		}
	}
	
}