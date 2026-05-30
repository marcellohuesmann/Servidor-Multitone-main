package com.sh.multitone.client.events;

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
import com.extjs.gxt.ui.client.data.ListLoadResult;
import com.extjs.gxt.ui.client.data.ListLoader;
import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.data.RpcProxy;
import com.extjs.gxt.ui.client.data.SortInfo;
import com.extjs.gxt.ui.client.event.ComponentEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.GridEvent;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.util.Util;
import com.extjs.gxt.ui.client.widget.Composite;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.grid.ColumnConfig;
import com.extjs.gxt.ui.client.widget.grid.ColumnData;
import com.extjs.gxt.ui.client.widget.grid.ColumnModel;
import com.extjs.gxt.ui.client.widget.grid.Grid;
import com.extjs.gxt.ui.client.widget.grid.GridCellRenderer;
import com.extjs.gxt.ui.client.widget.grid.filters.BooleanFilter;
import com.extjs.gxt.ui.client.widget.grid.filters.GridFilters;
import com.extjs.gxt.ui.client.widget.grid.filters.ListFilter;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.google.gwt.core.shared.GWT;
import com.google.gwt.user.client.Timer;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.PreventScrollingGridView;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.KeyValueModel;
import com.sh.multitone.shared.StaffGroup.StaffGroupTypes;
import com.sh.multitone.shared.User.UserRights;

public class AgentsGrid extends Composite {
	private static final int REFRESH = 2000;
	private Timer timer;
	private boolean paused;
	private ListStore<ModelData> store;
	private SortInfo sortInfo;
	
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
		final ListStore<KeyValueModel> storeGroups = new ListStore<KeyValueModel>();

		RpcProxy<ListLoadResult<ModelData>> proxy = new RpcProxy<ListLoadResult<ModelData>>() {
			@Override
			public void load(Object loadConfig, final AsyncCallback<ListLoadResult<ModelData>> callback) {
				Multitone.svc.getAgents(StaffGroupTypes.CODES, null, false, new AsyncCallback<ListLoadResult<ModelData>>() {
					@Override
					public void onFailure(Throwable caught) {
						timer.cancel();
						Tools.handleException("Falha ao obter agentes", caught);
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
							sortInfo = new SortInfo("id_login", SortDir.ASC);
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

		final BooleanFilter loginFilter = Tools.createBooleanFilter("login");
		final BooleanFilter signalFilter = Tools.createBooleanFilter("signal");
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
					s0 = (item.get("login") == null) != (boolean) loginFilter.getValue();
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
					Long l = model.get(property);
					if (l == null) return "";
					return Tools.formatElapsedTime(l/1000); 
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
		config = new ColumnConfig("group_names", "Grupos", 100);
		config.setAlignment(HorizontalAlignment.CENTER);
		configs.add(config);
		config = new ColumnConfig("data_label", "Dados", 100);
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
		config = new ColumnConfig("location", "Localidade", 100);
		config.setRenderer(renderer);
		configs.add(config);
		ColumnModel cm = new ColumnModel(configs);
		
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
		grid.setAutoExpandColumn("name");
		
		grid.addListener(Events.SortChange, new Listener<GridEvent<ModelData>>() {
			@Override
			public void handleEvent(GridEvent<ModelData> be) {
				sortInfo = be.getSortInfo();
				if (be.getSortInfo() == null) {
					GWT.log("null sortinfo");
				} else {
					GWT.log(be.getSortInfo().getSortField() + " " + be.getSortInfo().getSortDir());	
				}				
			}			
		});
	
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
				timer = null;
			}
		});

		Multitone.svc.getSetupData(Arrays.asList("staff_members", "staff_groups"), new AsyncCallback<Map<String,List<? extends BaseModel>>>() {
			@SuppressWarnings("unchecked")
			@Override
			public void onSuccess(Map<String, List<? extends BaseModel>> result) {
				storeLogins.add((List<? extends KeyValueModel>) result.get("staff_members"));
//						loginFilter.setActive(true, false);
//						loginFilter.setValue(Boolean.TRUE);
				List<KeyValueModel> allGroups = (List<KeyValueModel>) result.get("staff_groups");
				if (Multitone.user.getUserRights() == UserRights.ADMIN) {
					storeGroups.add(allGroups);
				} else {
					groupsFilter.setActive(true, false);				
					ListStore<KeyValueModel> allGroupsStore = new ListStore<KeyValueModel>();
					allGroupsStore.add(allGroups);
					for (Integer id : Multitone.user.getIdStaffGroups()) {
						KeyValueModel m = null;
						if (null != (m = allGroupsStore.findModel("id", id))) {
							storeGroups.add(m);
						}
					}
					BaseListFilterConfig config = new BaseListFilterConfig("list", Multitone.user.getIdStaffGroups());
					groupsFilter.setValue(Util.createList(config));
				}
				setPaused(false);
			}

			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Agentes - dados de configuração", caught);
			}
		});
		
		setPaused(true);
		
		ContentPanel cp = new ContentPanel();
		cp.setHeadingHtml("Agentes");
		cp.setLayout(new FitLayout());
		cp.add(grid);
		initComponent(cp);

	}
		
	public void setPaused(boolean paused) {
		this.paused = paused;
		if (timer != null) timer.cancel();
		
		if (paused == false) {
			if (timer != null) {
				timer.schedule(0);
			}
		}
	}
}
