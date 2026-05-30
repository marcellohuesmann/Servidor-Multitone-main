package com.sh.multitone.client.setup;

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
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.ComponentEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.FilterEvent;
import com.extjs.gxt.ui.client.event.GridEvent;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.SelectionChangedEvent;
import com.extjs.gxt.ui.client.event.SelectionChangedListener;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.widget.Composite;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.MessageBox;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.grid.ColumnConfig;
import com.extjs.gxt.ui.client.widget.grid.ColumnData;
import com.extjs.gxt.ui.client.widget.grid.ColumnModel;
import com.extjs.gxt.ui.client.widget.grid.Grid;
import com.extjs.gxt.ui.client.widget.grid.GridCellRenderer;
import com.extjs.gxt.ui.client.widget.grid.filters.GridFilters;
import com.extjs.gxt.ui.client.widget.grid.filters.ListFilter;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.extjs.gxt.ui.client.widget.toolbar.ToolBar;
import com.google.gwt.event.logical.shared.ValueChangeEvent;
import com.google.gwt.event.logical.shared.ValueChangeHandler;
import com.google.gwt.user.client.Command;
import com.google.gwt.user.client.Window;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.PagingToolBarEx;
import com.sh.multitone.client.Tools;
import com.sh.multitone.client.admin.CheckTreeDialog;
import com.sh.multitone.shared.ExportSettings.ExportTypes;
import com.sh.multitone.shared.KeyValueModel;
import com.sh.multitone.shared.TreeFolder;
import com.sh.multitone.shared.User.UserRights;
import com.sh.multitone.shared.task.Task;

public class BedTasksGrid extends Composite {	
	private Grid<ModelData> grid;
	
	private ListStore<KeyValueModel> storeEventTypes = new ListStore<KeyValueModel>();
	private ListStore<KeyValueModel> storeTaskAction = new ListStore<KeyValueModel>();
	private List<Integer> eventTypesFilter = null;	
	private TreeFolder eventTypesTree = null;

	public BedTasksGrid() {
		final Button btnPrint = new Button("Gerar PDF");
		final Button btnExport = new Button("Exportar");
		final Button btnTasks = new Button("Definir tarefas");

		final ListStore<KeyValueModel> storeWings = new ListStore<KeyValueModel>();
		final ListStore<KeyValueModel> storeBuildings = new ListStore<KeyValueModel>();

		RpcProxy<ListLoadResult<ModelData>> proxy = new RpcProxy<ListLoadResult<ModelData>>() {
			@Override
			public void load(Object loadConfig, final AsyncCallback<ListLoadResult<ModelData>> callback) {
				Multitone.svc.getAllBeds(eventTypesFilter, (FilterPagingLoadConfig) loadConfig, new AsyncCallback<PagingLoadResult<ModelData>>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Consultar leitos", caught);
						callback.onFailure(caught);
					}

					@Override
					public void onSuccess(PagingLoadResult<ModelData> result) {
						callback.onSuccess(result);
						btnPrint.setEnabled(!result.getData().isEmpty());
						btnExport.setEnabled(!result.getData().isEmpty());
						btnTasks.setEnabled(false);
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
		loader.setSortField("wing");
		loader.setSortDir(SortDir.ASC);

		final ListStore<ModelData> store = new ListStore<ModelData>(loader);

		GridCellRenderer<ModelData> renderer = new GridCellRenderer<ModelData>() {
			@SuppressWarnings("unchecked")
			@Override
			public Object render(ModelData model, String property,
					ColumnData config, int rowIndex, int colIndex,
					ListStore<ModelData> store, Grid<ModelData> grid) {

				if (property.equals("id_wing")) {
					return model.get("wing");
				} else if (property.equals("id_building")) {
					return model.get("building");
				} else if (property.equals("event_tasks")) {
					return getHtmlAction( (Map<Integer,Integer>) model.get("event_tasks_map"));
				} 

				return null;
			}
		};

		GridFilters filters = new GridFilters();
		filters.getMessages().setFilterText("Filtro");
		filters.setLocal(false);  

		List<ColumnConfig> configs = new ArrayList<ColumnConfig>();
		ColumnConfig column = new ColumnConfig("id_bed", "ID", 50);
		column.setHidden(true);
		configs.add(column);
		filters.addFilter(Tools.createNumericFilter("id_bed"));

		column = new ColumnConfig("id_building", "Unidade", 80);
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
		
		if (Multitone.session.hasHandset() || Multitone.session.isFreeswitch() || Multitone.session.isTapTransmitter()) {
			column = new ColumnConfig("event_tasks", "Eventos ⇨ Tarefas", 250);
			column.setRenderer(renderer);
			configs.add(column);
			// FIXME: disabled for now (event_tasks is an alias);
//			filters.addFilter(Tools.createStringFilter("event_tasks"));
		}
		
		ColumnModel cm = new ColumnModel(configs);

		grid = new Grid<ModelData>(store, cm);
		grid.getView().setEmptyText("Não há dados a exibir");
		grid.addPlugin(filters);
		grid.setBorders(true);
		grid.setStripeRows(true);
		grid.setColumnLines(true);
		grid.setAutoExpandMax(1920);
		grid.setAutoExpandColumn("event_tasks");		
		Tools.disallowHideColumns(grid);

		grid.getSelectionModel().setSelectionMode(SelectionMode.MULTI);
		grid.getSelectionModel().addSelectionChangedListener(new SelectionChangedListener<ModelData>() {			
			@Override
			public void selectionChanged(SelectionChangedEvent<ModelData> se) {
				if (grid.getSelectionModel().getSelectedItems().size() == 0) {
					btnTasks.setEnabled(false);
				}
				else {
					btnTasks.setEnabled(true);
				}
			}
		});
		final Command eventTasksCommand = new Command() {			
			@Override
			public void execute() {
				final EventsTasksDialog d = new EventsTasksDialog(eventTypesFilter, grid.getSelectionModel().getSelectedItems(), storeEventTypes, storeTaskAction);
				d.show();
				d.addListener(Events.Hide, new Listener<ComponentEvent>() {
					@Override
					public void handleEvent(ComponentEvent be) { 
						if (d.getActions() == null) return;
						loader.load();
					}
				});
			}
		};

		grid.addListener(Events.RowDoubleClick,  new Listener<GridEvent<ModelData>>() {
			@Override
			public void handleEvent(GridEvent<ModelData> be) {
				if (Multitone.user.getUserRights() != UserRights.ADMIN) return;
				eventTasksCommand.execute();
			}			
		});

		btnTasks.addSelectionListener(new SelectionListener<ButtonEvent>() {			
			@Override
			public void componentSelected(ButtonEvent ce) {
				eventTasksCommand.execute();
			}
		});
		btnTasks.setEnabled(false);		

		Tools.setupPrintButton(btnPrint, store, ExportTypes.BEDS);		
		btnPrint.setEnabled(false);
		Tools.setupExportButton(btnExport, store, ExportTypes.BEDS);		
		btnExport.setEnabled(false);

		ContentPanel cp = new ContentPanel();

		cp.setBodyBorder(true);
		cp.setFrame(true);
		cp.setHeaderVisible(false);
		cp.setButtonAlign(HorizontalAlignment.CENTER);
		cp.setLayout(new FitLayout());

		cp.add(grid);				

		Tools.adjustGridColumns(grid, cp);

		Button eventTypes = new Button("Tipos de eventos", new SelectionListener<ButtonEvent>() {			
			@Override
			public void componentSelected(ButtonEvent ce) {
				final CheckTreeDialog d = new CheckTreeDialog("Selecione os tipos de eventos", eventTypesTree, eventTypesFilter, true);
				d.getButtonById(Dialog.OK).addSelectionListener(new SelectionListener<ButtonEvent>() {
					@Override
					public void componentSelected(ButtonEvent ce) {
						if (d.getSelection() != null && d.getSelection().isEmpty()) {
							MessageBox.info("Tipos de eventos", "Nenhum tipo de evento selecionado", null);
							return;
						}
						eventTypesFilter = d.getSelection();
						loader.load();
					}
				});
				d.show();			
			}
		});
		
		ToolBar top = new ToolBar();		
		top.setAlignment(HorizontalAlignment.CENTER);
		top.add(eventTypes);
		cp.setTopComponent(top);
		
		PagingToolBarEx toolBar = new PagingToolBarEx(grid);
		toolBar.addComponent(btnTasks);
		toolBar.addComponent(btnPrint);
		toolBar.addComponent(btnExport);		
		toolBar.bind(loader);
		cp.setBottomComponent(toolBar);

		initComponent(cp);

		Multitone.svc.getTreeEventTypes(new AsyncCallback<TreeFolder>() {
			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Falha ao obter dados de configuração", caught);
			}

			@Override
			public void onSuccess(TreeFolder result) {
				eventTypesTree = result;
				Multitone.svc.getSetupData(Arrays.asList("buildings", "wings", "event_types_all", "tasks"), new AsyncCallback<Map<String,List<? extends BaseModel>>>() {
					
					@SuppressWarnings("unchecked")
					@Override
					public void onSuccess(Map<String, List<? extends BaseModel>> result) {
						storeWings.add( (List<KeyValueModel>) result.get("wings"));
						storeBuildings.add( (List<KeyValueModel>) result.get("buildings"));
						storeEventTypes.add( (List<KeyValueModel>) result.get("event_types_all"));
						storeTaskAction.removeAll();
						storeTaskAction.add(new KeyValueModel(null, "[SEM TAREFA]"));
						storeTaskAction.add( (List<KeyValueModel>) result.get("tasks"));
						loader.load();
					}

					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Falha ao obter dados de configuração", caught);
					}
				});		
				
			}
		});
	}

//	private String getHtmlAction(String actions) {
//		if (actions == null)
//			return null;
//		
//		String html = "<div class=\"action-list\">";
//		String[] args = actions.split(",");
//		for (String a : args) {
//			String[] kv = a.split(":");
//			KeyValueModel e = storeEventTypes.findModel("value", kv[0]);
//			
//			html += "<div class=\"action\" style=\"color:" + e.get("color") + ";" + "background:" + e.get("background") + ";\">" +
//					"<span>" + kv[0] + "</span>" +
//					"<hr>" + 
//					"<span>" + kv[1] + "</span>" +
//					"</div>";
//		}
//		html += "</div>";
//		return html;								
//	}
	
	private String getHtmlAction(Map<Integer, Integer> eventTasksMap) {
		if (eventTasksMap == null) return null;
		
		String html = "<div class=\"action-list\">";
		String h = "<div class=\"action\" "+
				"style=\"color:$1; background: $2;\">" +
				"<span>$3</span>" +
				"<hr>" + 
				"<a href=\"#setup-actions\" onclick=\"editTask($4); return false;\" " +
				"style=\"color:$1; background: $2;\">$5</a>" +
				"</div>";
		for (Integer key : eventTasksMap.keySet()) {
			KeyValueModel event = storeEventTypes.findModel("id", key);
			KeyValueModel task = storeTaskAction.findModel("id", eventTasksMap.get(key));
			html += h.replace("$1", (String) event.get("color"))
					 .replace("$2", (String) event.get("background"))
					 .replace("$3", (String) event.getValue())
					 .replace("$4", task.getKey() + "")
					 .replace("$5", (String) task.getValue());
		}
		html += "</div>";
		return html;								
	}
	
	public void editTask(int id) {
		Multitone.svc.getTask(id, new AsyncCallback<Task>() {
			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Falha ao obter tarefa", caught);
			}

			@Override
			public void onSuccess(Task result) {
				final Dialog d = new Dialog();
				d.setHeadingHtml("Alterar tarefa");
				d.setWidth(800);
				d.setHeight(Window.getClientHeight()- 60);
				d.setButtons("");
				d.setHideOnButtonClick(true);
				d.setModal(true);
				d.setLayout(new FitLayout());
				TasksSetupPanel setup = new TasksSetupPanel();
				setup.setTask(result);
				setup.setHeaderVisible(false);
				setup.addValueChangeHandler(new ValueChangeHandler<Task>() {					
					@Override
					public void onValueChange(ValueChangeEvent<Task> event) {
						if (event.getValue() != null) {			
							Multitone.svc.getSetupData(Arrays.asList("tasks"), new AsyncCallback<Map<String,List<? extends BaseModel>>>() {
								
								@SuppressWarnings("unchecked")
								@Override
								public void onSuccess(Map<String, List<? extends BaseModel>> result) {
									storeTaskAction.removeAll();
									storeTaskAction.add(new KeyValueModel(null, "[SEM TAREFA]"));
									storeTaskAction.add( (List<KeyValueModel>) result.get("tasks"));
									grid.getView().refresh(false);
								}

								@Override
								public void onFailure(Throwable caught) {
									Tools.handleException("Falha ao obter dados de configuração", caught);
								}
							});		
							
						}
						d.hide();
					}
				});
				d.add(setup);
				d.show();
			}			
		});	
	}	
}