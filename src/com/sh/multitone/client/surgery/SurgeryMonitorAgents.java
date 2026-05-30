package com.sh.multitone.client.surgery;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.Style.SortDir;
import com.extjs.gxt.ui.client.data.BaseListFilterConfig;
import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.data.SortInfo;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.GridEvent;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.store.GroupingStore;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.util.Util;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.Status;
import com.extjs.gxt.ui.client.widget.TabItem;
import com.extjs.gxt.ui.client.widget.grid.ColumnConfig;
import com.extjs.gxt.ui.client.widget.grid.ColumnData;
import com.extjs.gxt.ui.client.widget.grid.ColumnModel;
import com.extjs.gxt.ui.client.widget.grid.Grid;
import com.extjs.gxt.ui.client.widget.grid.GridCellRenderer;
import com.extjs.gxt.ui.client.widget.grid.GridGroupRenderer;
import com.extjs.gxt.ui.client.widget.grid.GroupColumnData;
import com.extjs.gxt.ui.client.widget.grid.filters.BooleanFilter;
import com.extjs.gxt.ui.client.widget.grid.filters.GridFilters;
import com.extjs.gxt.ui.client.widget.grid.filters.ListFilter;
import com.extjs.gxt.ui.client.widget.grid.filters.StringFilter;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.extjs.gxt.ui.client.widget.toolbar.ToolBar;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.PreventScrollingGroupingView;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.KeyValueModel;
import com.sh.multitone.shared.User.UserRights;

public class SurgeryMonitorAgents extends TabItem {
	private GroupingStore<ModelData> store; 
	private ListStore<KeyValueModel> loginStore = new ListStore<KeyValueModel>();
	private ListStore<KeyValueModel> groupStore = new ListStore<KeyValueModel>();
	private SortInfo sortInfo;
	private Status groupSummary;
	private Status groupsEmpty;
	private final String GS_NAME = "SURGERY_MONITOR_AGENTS";
	private Grid<ModelData> grid;
	private GridFilters filters;

	private enum AgentStates {
		FREE("LIVRE"),
		PENDING("AGUARDANDO"),
		CONFIRMED("A CAMINHO"),
		BUSY("OCUPADO"),
		OFFLINE("AUSENTE"),
		PAUSED("EM PAUSA"),
		REJECTED("REJEITADO");
		final String desc;
		AgentStates(String desc) { this.desc = desc; }
	}

	public SurgeryMonitorAgents() {		 	   
		setText("Agentes");
		setLayout(new FitLayout());

		final StringFilter loginFilter = Tools.createStringFilter("login");
		final BooleanFilter signalFilter = Tools.createBooleanFilter("signal");
		final ListFilter groupsFilter = Tools.createKeyValueStoreFilter("group_names", groupStore);
		final ListStore<ModelData> storeStatus = new ListStore<ModelData>();
		for (AgentStates ts : AgentStates.values()) {
			BaseModel m = new BaseModel();
			m.set("value", ts.desc);
			storeStatus.add(m);
		}
		storeStatus.sort("value", SortDir.ASC);
		final ListFilter statusFilter = new ListFilter("status", storeStatus);
		statusFilter.setDisplayProperty("value");
		store = new GroupingStore<ModelData>() {
			@SuppressWarnings("unchecked")
			@Override
			protected boolean isFiltered(ModelData item, String property) {
				boolean s0 = false;
				boolean s1 = false;
				boolean s2 = false;
				boolean s3 = false;
				if (loginFilter.isActive()) {
					s0 = (item.get("login").toString().contains(loginFilter.getValue().toString()));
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
		store.groupBy("group");

		GridCellRenderer<ModelData> renderer = new GridCellRenderer<ModelData>() {
			@Override
			public Object render(ModelData model, String property,
					ColumnData config, int rowIndex, int colIndex,
					ListStore<ModelData> store, Grid<ModelData> grid) {
				if (property.equals("elapsed")) {
					Long l = model.get(property);
					if (l != null) l = l / 1000;
					return Tools.formatElapsedTime(l); 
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
					AgentStates ts = (AgentStates) model.get("status_local");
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
		config = new ColumnConfig("group", "Grupo", 100);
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
		final ColumnModel cm = new ColumnModel(configs);
		
		filters = new GridFilters();
		filters.getMessages().setFilterText("Filtro");
		filters.setLocal(true);  
		filters.addFilter(loginFilter);
		filters.addFilter(statusFilter);
		filters.addFilter(signalFilter);
		filters.addFilter(groupsFilter);		

		final PreventScrollingGroupingView view = new PreventScrollingGroupingView();  
		view.setShowGroupedColumn(false);  
		view.setForceFit(true);  
		view.setGroupRenderer(new GridGroupRenderer() {  
			public String render(GroupColumnData data) {  
				String l = data.models.size() == 1 ? "agente" : "agentes";  
				return data.group + " (" + data.models.size() + " " + l + ")";  
			}  
		});  

		grid = new Grid<ModelData>(store, cm);		
		grid.setView(view);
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
			}			
		});

		Multitone.svc.getSetupData(Arrays.asList("staff_members", "staff_groups"), new AsyncCallback<Map<String,List<? extends BaseModel>>>() {
			@SuppressWarnings("unchecked")
			@Override
			public void onSuccess(Map<String, List<? extends BaseModel>> result) {
				loginStore.add((List<? extends KeyValueModel>) result.get("staff_members"));
				//						loginFilter.setActive(true, false);
				//						loginFilter.setValue(Boolean.TRUE);
				List<KeyValueModel> allGroups = (List<KeyValueModel>) result.get("staff_groups");
				if (Multitone.user.getUserRights() == UserRights.ADMIN) {
					groupStore.add(allGroups);
				} else {
					groupsFilter.setActive(true, false);				
					ListStore<KeyValueModel> allGroupsStore = new ListStore<KeyValueModel>();
					allGroupsStore.add(allGroups);
					for (Integer id : Multitone.user.getIdStaffGroups()) {
						KeyValueModel m = null;
						if (null != (m = allGroupsStore.findModel("id", id))) {
							groupStore.add(m);
						}
					}
					BaseListFilterConfig config = new BaseListFilterConfig("list", Multitone.user.getIdStaffGroups());
					groupsFilter.setValue(Util.createList(config));
				}
			}

			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Agentes - dados de configuração", caught);
			}
		});
		
		groupSummary = new Status();
		groupSummary.addStyleName("surgery-monitor-status");
		groupSummary.setBox(true);
		groupSummary.setWidth(120);
		groupsEmpty = new Status();
		groupsEmpty.addStyleName("surgery-monitor-status missing-groups");
		groupsEmpty.setAutoWidth(true);
		final ToolBar toolBar = new ToolBar();
		toolBar.setEnableOverflow(false);
		toolBar.add(groupSummary);
		toolBar.add(groupsEmpty);
		
		ContentPanel cp = new ContentPanel();
		cp.setLayout(new FitLayout());
		cp.setHeaderVisible(false);
		cp.setBodyBorder(false);
		cp.setBorders(false);
		cp.add(grid);
		cp.setBottomComponent(toolBar);
		
		sortInfo = Tools.applyDefaultGridPreset(GS_NAME, grid, null);
		
		add(cp);		
	}

//	@SuppressWarnings("unchecked")
	public void update(List<ModelData> agents) {
		if (loginStore.getModels().isEmpty() || groupStore.getModels().isEmpty()) return;
		
		for (ModelData m : agents) {
			m.set("group", m.get("group_names"));
//			List<Integer> groupIds = (List<Integer>) m.get("group_ids");
//			if (groupIds.size() > 1) {
//				
//			}
			String data = m.get("status");
			AgentStates ts = null;
			if (null != m.get("pause_remaining")) {
				ts = AgentStates.PAUSED;
			} else if ("UNKNOWN".equals(data)) {					
				ts = AgentStates.PENDING;						
			} else if ("CONFIRMED".equals(data)) {
				ts = AgentStates.CONFIRMED;
			} else if ("STARTED".equals(data)) {
				ts = AgentStates.BUSY;
			} else if ("REJECTED".equals(data)) {
				ts = AgentStates.REJECTED;
			} else if (Boolean.FALSE.equals(m.get("signal"))) {
				ts = AgentStates.OFFLINE;
			} else {
				ts = AgentStates.FREE;
			};
			m.set("status_local", ts);
			m.set("status", ts.desc);

			ModelData login = loginStore.findModel("id", m.get("id_login"));
			m.set("login", login != null ?  login.get("value") : null);
		}

		store.removeAll();
		store.add(agents);
		
		if (sortInfo == null) {
			sortInfo = new SortInfo("id_login", SortDir.ASC);
		}
		store.sort(sortInfo.getSortField(), sortInfo.getSortDir());
		
		List<String> missing = new ArrayList<String>();
		for (KeyValueModel g : groupStore.getModels()) {
			boolean found = false;
			for (ModelData m : store.getModels()) {
				String groups = m.get("group");
				if (groups == null) continue;
				String ga[] = groups.split(",");
				for (String group : ga) {
					if (g.getValue().equals(group)) {
						found = true;
						break;
					}
				}
				if (found) break;
			}
			if (!found) missing.add(g.getValue());
		}
		groupSummary.removeStyleName("groups-ok");
		groupSummary.removeStyleName("groups-error");
		if (missing.isEmpty()) {
			groupSummary.setText("Todos os grupos ativos");
			groupSummary.addStyleName("groups-ok");
			groupsEmpty.setText("");
		} else {
			groupSummary.setText("Grupos inativos: " + missing.size() + "/" + groupStore.getCount());
			groupSummary.addStyleName("groups-error");
			groupsEmpty.setText(missing.toString().replaceAll("\\[|\\]", ""));
		}
	}

	public void updateUserPreferences() {
		Tools.updateDefaultGridPreset(GS_NAME, grid, sortInfo, null);		
	}
}