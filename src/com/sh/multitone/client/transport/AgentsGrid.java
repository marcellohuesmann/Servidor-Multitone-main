package com.sh.multitone.client.transport;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.Style.SortDir;
import com.extjs.gxt.ui.client.data.BaseListFilterConfig;
import com.extjs.gxt.ui.client.data.BaseListLoader;
import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.data.FilterConfig;
import com.extjs.gxt.ui.client.data.ListLoadResult;
import com.extjs.gxt.ui.client.data.ListLoader;
import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.data.RpcProxy;
import com.extjs.gxt.ui.client.data.SortInfo;
import com.extjs.gxt.ui.client.event.ComponentEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.GridEvent;
import com.extjs.gxt.ui.client.event.IconButtonEvent;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.button.ToolButton;
import com.extjs.gxt.ui.client.widget.grid.ColumnConfig;
import com.extjs.gxt.ui.client.widget.grid.ColumnData;
import com.extjs.gxt.ui.client.widget.grid.ColumnModel;
import com.extjs.gxt.ui.client.widget.grid.Grid;
import com.extjs.gxt.ui.client.widget.grid.GridCellRenderer;
import com.extjs.gxt.ui.client.widget.grid.filters.BooleanFilter;
import com.extjs.gxt.ui.client.widget.grid.filters.Filter;
import com.extjs.gxt.ui.client.widget.grid.filters.GridFilters;
import com.extjs.gxt.ui.client.widget.grid.filters.ListFilter;
import com.extjs.gxt.ui.client.widget.grid.filters.NumericFilter;
import com.extjs.gxt.ui.client.widget.grid.filters.StringFilter;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.google.gwt.user.client.Timer;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.DateFilterEx;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.PreventScrollingGridView;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.GridColumns;
import com.sh.multitone.shared.GridSettings;
import com.sh.multitone.shared.KeyValueModel;
import com.sh.multitone.shared.Preferences;
import com.sh.multitone.shared.StaffGroup.StaffGroupTypes;

public class AgentsGrid extends ContentPanel {
	private static final int REFRESH = 2000;
	private Timer timer;
	private boolean paused;
	private ListStore<ModelData> store;
	private SortInfo sortInfo;
	private final String GS_NAME = "AGENTS_GRID";
	
	private enum TransportStates {
		FREE("LIVRE"),
		PENDING("AGUARDANDO"),
		CONFIRMED("A CAMINHO"),
		BUSY("OCUPADO"),
		OFFLINE("AUSENTE"),
		PAUSED("EM PAUSA"),
		REJECTED("REJEITADO");
		final String desc;
		TransportStates(String desc) { this.desc = desc; }
	}
	
	public AgentsGrid() {
		final ListStore<KeyValueModel> storeLogins = new ListStore<KeyValueModel>();

		setHeadingHtml("Agentes de transporte");
		setLayout(new FitLayout());

		RpcProxy<ListLoadResult<ModelData>> proxy = new RpcProxy<ListLoadResult<ModelData>>() {
			@Override
			public void load(Object loadConfig, final AsyncCallback<ListLoadResult<ModelData>> callback) {
				Multitone.svc.getAgents(StaffGroupTypes.TRANSPORT, null, false, new AsyncCallback<ListLoadResult<ModelData>>() {
					@Override
					public void onFailure(Throwable caught) {
						timer.cancel();
						Tools.handleException("Agentes de transporte", caught);
						callback.onFailure(caught);						
					}

					@Override
					public void onSuccess(ListLoadResult<ModelData> result) {
						for (ModelData m : result.getData()) {
							String data = m.get("status");
							TransportStates ts = null;
							if (null != m.get("pause_remaining")) {
								ts = TransportStates.PAUSED;
							} else if ("UNKNOWN".equals(data)) {					
								ts = TransportStates.PENDING;						
							} else if ("CONFIRMED".equals(data)) {
								ts = TransportStates.CONFIRMED;
							} else if ("STARTED".equals(data)) {
								ts = TransportStates.BUSY;
							} else if ("REJECTED".equals(data)) {
								ts = TransportStates.REJECTED;
							} else if (Boolean.FALSE.equals(m.get("signal"))) {
								ts = TransportStates.OFFLINE;
							} else {
								ts = TransportStates.FREE;
							};
							m.set("status_local", ts);
							m.set("status", ts.desc);
							
							ModelData login = storeLogins.findModel("id", m.get("id_login"));
							m.set("login", login != null ?  login.get("value") : null);
							
							if (m.get("pause_remaining") != null) m.set("elapsed", m.get("pause_remaining"));
						}
						callback.onSuccess(result);
						if (sortInfo == null) {
							sortInfo = new SortInfo("login", SortDir.ASC);
						}
						store.sort(sortInfo.getSortField(), sortInfo.getSortDir());

						if (!paused && timer != null) {
							timer.cancel();
							timer.schedule(REFRESH);						
						}
					}
				});
			}
		};

		final ListLoader<ListLoadResult<ModelData>> loader = new BaseListLoader<ListLoadResult<ModelData>>(proxy);
		loader.setRemoteSort(false);
//		loader.setSortField("name");
//		loader.setSortDir(SortDir.ASC);
		
		final ListStore<KeyValueModel> transportTypeClasses = new ListStore<KeyValueModel>();
		final ListStore<KeyValueModel> storeTransportLogins = new ListStore<KeyValueModel>();
		final ListFilter loginFilter = Tools.createKeyValueStoreFilter("login", storeTransportLogins);
		final BooleanFilter signalFilter = Tools.createBooleanFilter("signal");
		final ListStore<KeyValueModel> storeGroups = new ListStore<KeyValueModel>();
		final ListFilter groupsFilter = Tools.createKeyValueStoreFilter("group_names", storeGroups);
		ListStore<ModelData> storeStatus = new ListStore<ModelData>();
		for (TransportStates ts : TransportStates.values()) {
			BaseModel m = new BaseModel();
			m.set("value", ts.desc);
			storeStatus.add(m);
		}
		storeStatus.sort("value", SortDir.ASC);
		final ListFilter statusFilter = new ListFilter("status", storeStatus);
		statusFilter.setDisplayProperty("value");
		/*final ListStore<ModelData>*/ store = new ListStore<ModelData>(loader) {
			@SuppressWarnings("unchecked")
			@Override
			protected boolean isFiltered(ModelData item, String property) {
				boolean s0 = false;
				boolean s1 = false;
				boolean s2 = false;
				boolean s3 = false;
				if (loginFilter.isActive()) {
					Integer id = (int) item.get("id_login");
					if (id == null) {
						s0 = false;
					} else {
						BaseListFilterConfig config = (BaseListFilterConfig) loginFilter.getSerialArgs().get(0);
						Collection<Integer> filterData = (Collection<Integer>) config.getValue();
						s0 = filterData.contains(id);
					}
				} else {
					s0 = true;
				}
				if (signalFilter.isActive()) {
					s1 = item.get("signal").equals(signalFilter.getValue());
				} else {
					s1 = true;
				}
				if (groupsFilter.isActive()) {
					List<Integer> ids = item.get("group_ids");
					BaseListFilterConfig config = (BaseListFilterConfig) groupsFilter.getSerialArgs().get(0);
					for (Integer id : (Collection<? extends Integer>) config.getValue()) {
						if (ids.contains(id)) {
							s2 = true;
							break;
						}
					}
				} else {
					s2 = true;
				}
				if (statusFilter.isActive()) {
					List<String> statusList = (List<String>) statusFilter.getValue();
					s3 = statusList.contains(item.get("status"));					
				} else {
					s3 = true;
				}
				return (s0 && s1 && s2 && s3) ? false : true;
			}
		};
		
		GridCellRenderer<ModelData> renderer = new GridCellRenderer<ModelData>() {
			@Override
			public Object render(ModelData model, String property,
					ColumnData config, int rowIndex, int colIndex,
					ListStore<ModelData> store, Grid<ModelData> grid) {
				if (property.equals("elapsed") || property.equals("login_time")) {
					try {
						Long l = model.get(property);
						if (l == null) return "";
						return Tools.formatElapsedTime(l/1000);
					} catch (Exception e) {
						return "";
					}
				} else if (property.equals("signal")) {
					return Boolean.TRUE.equals(model.get(property)) ? "SIM" : "<img style=\"width: 13px; height: 13px;\" src=\"bullet-offline.png\" />";
//				} else if (property.equals("status")) {
//					String data = model.get(property);
//					if ("UNKNOWN".equals(data)) {
//						return "AGUARDANDO";
//					} else if ("CONFIRMED".equals(data)) {
//						return "CONFIRMADO";
//					} else if ("STARTED".equals(data)) {
//						return "INICIADO";
//					} else if ("OFFLINE".equals(data)) {
//						return data;
//					} else if ("REJECTED".equals(data)) {
//						return "REJEITADO";
//					} else {
//						return "";
//					}
				} else if (property.equals("status")) {
					TransportStates ts = (TransportStates) model.get("status_local");
					config.css = "agent-" + ts.name().toLowerCase();
					return ts.desc;
				} else if (property.equals("id_patient")) {
					String status = model.get("status");
					if ("DISCARDED".equals(status)) return "";
					return model.get(property);
				} else if (property.equals("groups")) {
				} else if (property.equals("transport_type_classes")) {
					String json = model.get("login_data");
					List<Integer> values = new ArrayList<Integer>();
					for (KeyValueModel kvm : transportTypeClasses.getModels()) {
						values.add(getTransportTypeClassCount(json, kvm.getKey()));
					}
					return values.toString().replaceAll("\\[|\\]", "").replaceAll(",", " /");
				}
				return null;
			}
		};

		List<ColumnConfig> configs = new ArrayList<ColumnConfig>();
		ColumnConfig config = new ColumnConfig("address", "Ramal", 100);
		config.setAlignment(HorizontalAlignment.CENTER);
		configs.add(config);
		config = new ColumnConfig("login", "Login", 100);
		configs.add(config);
		config = new ColumnConfig("first_login", "Início", 50);
		config.setAlignment(HorizontalAlignment.CENTER);
		config.setToolTip("Horário do 1º login");
		configs.add(config);
		config = new ColumnConfig("login_time", "Tempo", 100);
		config.setRenderer(renderer);
		config.setToolTip("Tempo desde o último login");
		config.setAlignment(HorizontalAlignment.CENTER);
		configs.add(config);
		config = new ColumnConfig("logins", "L", 30);
		config.setToolTip("Logins");
		configs.add(config);
		config = new ColumnConfig("timeouts", "T", 30);
		config.setToolTip("Timeouts");
		config.setHidden(true);
		configs.add(config);
		config = new ColumnConfig("calls", "C", 30);
		config.setToolTip("Chamados");
		configs.add(config);
		config = new ColumnConfig("rejections", "R", 30);
		config.setToolTip("Rejeições");
		configs.add(config);		
		config = new ColumnConfig("transport_type_classes", "Tipo", 45);
		config.setHidden(true);
		config.setRenderer(renderer);
		configs.add(config);		
		config = new ColumnConfig("group_names", "Grupos", 100);
		config.setAlignment(HorizontalAlignment.CENTER);
		configs.add(config);		
		config = new ColumnConfig("signal", "Online", 100);
		config.setAlignment(HorizontalAlignment.CENTER);		
		config.setRenderer(renderer);
		configs.add(config);
		config = new ColumnConfig("status", "Status", 100);
		config.setAlignment(HorizontalAlignment.CENTER);
		config.setRenderer(renderer);
		configs.add(config);
		config = new ColumnConfig("elapsed", "Tempo", 100);
		config.setAlignment(HorizontalAlignment.CENTER);
		config.setRenderer(renderer);
		configs.add(config);
		config = new ColumnConfig("id_patient", "Atendimento", 100);
		config.setRenderer(renderer);
		configs.add(config);
		final ColumnModel cm = new ColumnModel(configs);

		final GridFilters filters = new GridFilters();
		filters.getMessages().setFilterText("Filtro");
		filters.setLocal(true);  
		filters.addFilter(loginFilter);
		filters.addFilter(statusFilter);
		filters.addFilter(signalFilter);
		filters.addFilter(groupsFilter);		

		final Grid<ModelData> grid = new Grid<ModelData>(store, cm);
		grid.setView(new PreventScrollingGridView());
		grid.getView().setEmptyText("Não há dados a exibir");
		grid.getView().setAutoFill(true);
		grid.addPlugin(filters);
		grid.setBorders(true);
		grid.setStripeRows(true);
		grid.setColumnLines(true);
		grid.setAutoExpandMax(1920);
		grid.setAutoExpandColumn("login");		
		grid.setColumnReordering(true);
		grid.addListener(Events.SortChange, new Listener<GridEvent<ModelData>>() {
			@Override
			public void handleEvent(GridEvent<ModelData> be) {
				sortInfo = be.getSortInfo();
			}			
		});
	
		add(grid);

		timer = new Timer() {			
			@Override
			public void run() {
				loader.load();
			}
		};

		addListener(Events.Detach, new Listener<ComponentEvent>() {
			@Override
			public void handleEvent(ComponentEvent be) {
				timer.cancel();
			}
		});

		Multitone.svc.getSetupData(Arrays.asList("transport_staff_members", "staff_members", "transport_staff_groups","transport_type_classes"), new AsyncCallback<Map<String,List<? extends BaseModel>>>() {

			@SuppressWarnings("unchecked")
			@Override
			public void onSuccess(Map<String, List<? extends BaseModel>> result) {
				transportTypeClasses.add((List<? extends KeyValueModel>) result.get("transport_type_classes"));
				storeTransportLogins.add((List<? extends KeyValueModel>) result.get("transport_staff_members"));
				storeLogins.add((List<? extends KeyValueModel>) result.get("staff_members"));
				storeGroups.add((List<? extends KeyValueModel>) result.get("transport_staff_groups"));
				List<String> classes = new ArrayList<String>();
				for (KeyValueModel kvm : transportTypeClasses.getModels()) {
					classes.add(kvm.getValue());
				}
				ColumnConfig classColumn = cm.getColumnById("transport_type_classes");
				classColumn.setToolTip(classes.toString().replaceAll("\\[|\\]", "").replaceAll(",", " /"));
				applyDefaultPreset(grid, filters);
				loader.load();
			}

			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Agentes de transporte - dados de configuração", caught);
			}
		});
				
		getHeader().addTool( new ToolButton("x-tool-save", new SelectionListener<IconButtonEvent>() {  
			@Override  
			public void componentSelected(final IconButtonEvent ce) {
				GridSettings gs = Multitone.user.getPreferences().getGridSettings(GS_NAME, Preferences.DEFAULT_PRESET); 
				gs.getColumns().clear();
				ColumnModel cm = grid.getColumnModel();
				for (int i = 0; i < cm.getColumnCount(); i++) {
					ColumnConfig c = cm.getColumn(i);
					GridColumns gc = new GridColumns();
					gc.setId(c.getDataIndex());
					gc.setHidden(c.isHidden());
					gc.setIndex(i);
					gs.getColumns().add(gc);
				}
				gs.getSortInfo().setSortDir(loader.getSortDir());
				gs.getSortInfo().setSortField(loader.getSortField());
				if (filters != null) gs.setFilterConfigs(filters.buildQuery(filters.getFilterData()));
				ce.getIconButton().setEnabled(false);
				Multitone.svc.updatePreferences(Multitone.user.getPreferences(), new AsyncCallback<Void>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Falha ao salvar preferências do usuário", caught);
						ce.getIconButton().setEnabled(true);
					}
					@Override
					public void onSuccess(Void result) {
						ce.getIconButton().setEnabled(true);
					}
				});
			}  
		}));
	}
		
	public void applyDefaultPreset(Grid<ModelData> grid, GridFilters filters) {
		if (filters == null) return;
		GridSettings gs = Multitone.user.getPreferences().getGridSettings(GS_NAME, Preferences.DEFAULT_PRESET);
		if (gs == null) return;
		ColumnModel cm = grid.getColumnModel();
		for (GridColumns c : gs.getColumns()) {
			ColumnConfig cc = cm.getColumnById(c.getId());
			if (cc == null) continue;
			cc.setHidden(c.isHidden());
			int oldIndex = cm.getIndexById(c.getId());
			if (oldIndex != c.getIndex()) cm.moveColumn(oldIndex, c.getIndex());						
		}
		grid.getView().refresh(true);
		
		if (gs.getSortInfo().getSortField() != null) {
			grid.getStore().getLoader().setSortDir(gs.getSortInfo().getSortDir());
			grid.getStore().getLoader().setSortField(gs.getSortInfo().getSortField());
		}
		
		filters.clearFilters();		
		Map<String, List<FilterConfig>> map = gs.getFilterConfigsMap();
		for (String field : map.keySet()) {
			Filter filter = filters.getFilter(field);
			if (filter == null) continue;

			if (filter instanceof NumericFilter) {
				filter.setValue(map.get(field));
			} else if (filter instanceof BooleanFilter) {
				filter.setValue(map.get(field).get(0).getValue());
			} else if (filter instanceof StringFilter) {
				filter.setValue(map.get(field).get(0).getValue());
			} else if (filter instanceof DateFilterEx) {
				filter.setValue(map.get(field));
			} else if (filter instanceof ListFilter) {
				if (((ListFilter) filter).getStore().getModels().get(0) instanceof KeyValueModel) {
					filter.setValue(map.get(field));
				} else {
					List<ModelData> models = new ArrayList<ModelData>();
					@SuppressWarnings("unchecked")
					List<String> values = (List<String>) map.get(field).get(0).getValue();
					for (String v : values) {
						ModelData m = ((ListFilter) filter).getStore().findModel("value", v);
						if (m != null) models.add(m);
						models.add(m);
					}
					filter.setValue(models)	;
				}
			}
		}
	}				

	public void setPaused(boolean paused) {
		this.paused = paused;
		if (timer != null) {
			timer.cancel();
			if (paused == false) {
				timer.schedule(REFRESH);
			}
		}		
	}

	private static native int getTransportTypeClassCount(String json, int id) /*-{
		try {
			var jso = JSON.parse(json);			
			if (typeof jso.transport_type_classes === 'undefined') return 0;
			var ret = parseInt(jso.transport_type_classes[id + ""]);
			return Number.isNaN(ret) ? 0 : ret;
		} catch (e) {
			return 0;
		}
	}-*/;

}
