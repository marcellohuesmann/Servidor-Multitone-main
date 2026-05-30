package com.sh.multitone.client.setup;

import java.util.ArrayList;
import java.util.List;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.Style.SelectionMode;
import com.extjs.gxt.ui.client.Style.SortDir;
import com.extjs.gxt.ui.client.data.BaseFilterPagingLoadConfig;
import com.extjs.gxt.ui.client.data.BasePagingLoadConfig;
import com.extjs.gxt.ui.client.data.BasePagingLoadResult;
import com.extjs.gxt.ui.client.data.BasePagingLoader;
import com.extjs.gxt.ui.client.data.FilterPagingLoadConfig;
import com.extjs.gxt.ui.client.data.ListLoadResult;
import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.data.PagingLoadResult;
import com.extjs.gxt.ui.client.data.PagingLoader;
import com.extjs.gxt.ui.client.data.RpcProxy;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.FieldEvent;
import com.extjs.gxt.ui.client.event.GridEvent;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.MessageBoxEvent;
import com.extjs.gxt.ui.client.event.SelectionChangedEvent;
import com.extjs.gxt.ui.client.event.SelectionChangedListener;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.store.Store;
import com.extjs.gxt.ui.client.store.StoreFilter;
import com.extjs.gxt.ui.client.widget.Composite;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.MessageBox;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.form.TextField;
import com.extjs.gxt.ui.client.widget.grid.ColumnConfig;
import com.extjs.gxt.ui.client.widget.grid.ColumnModel;
import com.extjs.gxt.ui.client.widget.grid.Grid;
import com.extjs.gxt.ui.client.widget.grid.filters.GridFilters;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.extjs.gxt.ui.client.widget.toolbar.ToolBar;
import com.google.gwt.event.logical.shared.HasValueChangeHandlers;
import com.google.gwt.event.logical.shared.ValueChangeEvent;
import com.google.gwt.event.logical.shared.ValueChangeHandler;
import com.google.gwt.event.shared.EventBus;
import com.google.gwt.event.shared.GwtEvent;
import com.google.gwt.event.shared.HandlerRegistration;
import com.google.gwt.event.shared.SimpleEventBus;
import com.google.gwt.user.client.Command;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.User.UserRights;
import com.sh.multitone.shared.task.Task;

public class TasksGrid extends Composite implements HasValueChangeHandlers<Task> {
	private EventBus bus = new SimpleEventBus();
	private Grid<ModelData> grid;
	
	public TasksGrid() {
		addStyleName("soft-mask");
		final Button btnNew = new Button("Novo");	
		final Button btnClone = new Button("Clonar");
		final Button btnDelete = new Button("Excluir");
		
		final Command checkButtonsCmd = new Command() {
			@Override
			public void execute() {
				boolean selected = grid.getSelectionModel().getSelectedItem() != null;
				btnClone.setEnabled(selected);
				btnDelete.setEnabled(selected);
				btnNew.setEnabled(true);
			}			
		};

		
		RpcProxy<ListLoadResult<ModelData>> proxy = new RpcProxy<ListLoadResult<ModelData>>() {
			@Override
			public void load(Object loadConfig, final AsyncCallback<ListLoadResult<ModelData>> callback) {
				Multitone.svc.getTasks((FilterPagingLoadConfig) loadConfig, new AsyncCallback<List<Task>>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Falha ao obter tarefas", caught);
						callback.onFailure(caught);
					}

					@Override
					public void onSuccess(List<Task> result) {
						List<ModelData> list = new ArrayList<ModelData>();
						for (Task group : result) {
							list.add(group.toModel());
						}
						BasePagingLoadResult<ModelData> loadResult = new BasePagingLoadResult<ModelData>(list);
						callback.onSuccess(loadResult);
						checkButtonsCmd.execute();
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
		loader.setSortField("id_task");
		loader.setSortDir(SortDir.DESC);

		final ListStore<ModelData> store = new ListStore<ModelData>(loader);
			
		List<ColumnConfig> configs = new ArrayList<ColumnConfig>();
		ColumnConfig column = new ColumnConfig("id_task", "ID", 50);
		configs.add(column);

		column = new ColumnConfig("task", "Nome", 150);
		configs.add(column);

//		column = new ColumnConfig("remarks", "Observações", 100);
//		configs.add(column);
		
		ColumnModel cm = new ColumnModel(configs);

		GridFilters filters = new GridFilters();
		filters.getMessages().setFilterText("Filtro");
		filters.setLocal(false);  
		filters.addFilter(Tools.createStringFilter("task"));
		filters.addFilter(Tools.createStringFilter("remarks"));

		grid = new Grid<ModelData>(store, cm);
		grid.addPlugin(filters);
		grid.getView().setEmptyText("Não há dados a exibir");
		grid.setBorders(true);
		grid.setStripeRows(true);
		grid.setColumnLines(true);
		grid.setAutoExpandMax(1920);
		grid.setAutoExpandColumn("task");		
		
		grid.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);
		
		grid.addListener(Events.RowDoubleClick, new Listener<GridEvent<ModelData>>() {
			@Override
			public void handleEvent(GridEvent<ModelData> be) {
				checkButtonsCmd.execute();
				if (grid.getSelectionModel().getSelectedItem() == null) return;
				Task group = (Task) grid.getSelectionModel().getSelectedItem().get("t");
				ValueChangeEvent.fire(TasksGrid.this, group);
				setEnabled(false);
			}
		});
		
		grid.getSelectionModel().addSelectionChangedListener(new SelectionChangedListener<ModelData>() {			
			@Override
			public void selectionChanged(SelectionChangedEvent<ModelData> se) {
				checkButtonsCmd.execute();
			}
		});

		btnDelete.addSelectionListener(new SelectionListener<ButtonEvent>() {			
			@Override
			public void componentSelected(final ButtonEvent ce) {
				MessageBox.confirm("Excluir tarefa", "Confirma a exclusão da tarefa selecionada?", new Listener<MessageBoxEvent>() {
					@Override
					public void handleEvent(MessageBoxEvent be) {
						if (!be.getButtonClicked().getItemId().equals(Dialog.YES)) {
							return;
						}

						ce.getButton().setEnabled(false);
						final ModelData m = grid.getSelectionModel().getSelectedItem();
						Multitone.svc.deleteTask((int) m.get("id_task"), new AsyncCallback<Void>() {
							public void onFailure(Throwable caught) {
								Tools.handleException("Falha ao excluir tarefa", caught);
								ce.getButton().setEnabled(true);
							}

							@Override
							public void onSuccess(Void result) {
								store.remove(m);
								ce.getButton().setEnabled(true);
								checkButtonsCmd.execute();
							}					
						});
					}
				});				
			}
		});
		btnDelete.setEnabled(false);

		SelectionListener<ButtonEvent> listener = new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(ButtonEvent ce) {
				Task group;
				if (ce.getButton() == btnNew) {
					group = new Task();
					group.setName("Novo");				
				} else /*btnClone*/{
					group = grid.getSelectionModel().getSelectedItem().get("t");
					group.setId(0);
					group.setName("Clone de " + group.getName());
				}
				ValueChangeEvent.fire(TasksGrid.this, group);
				setEnabled(false);
			}
		};
		btnNew.addSelectionListener(listener);
		btnClone.addSelectionListener(listener);		
		
		final TextField<String> filter = new TextField<String>();
//		filter.setWidth("100%");
		filter.setAutoValidate(true);
		filter.addListener(Events.Valid, new Listener<FieldEvent>() {
			@Override
			public void handleEvent(FieldEvent be) {
				store.filter("task");
			}			
		});

		store.addFilter(new StoreFilter<ModelData>() {			
			@Override
			public boolean select(Store<ModelData> store, ModelData parent, ModelData item, String property) {
				String text = filter.getValue();
				if (text == null) return true;
				text = text.toLowerCase();
				return item.get("task").toString().toLowerCase().contains(text);
			}
		});
		filter.setEmptyText("Localizar");

		ToolBar top = new ToolBar();
		top.setAlignment(HorizontalAlignment.CENTER);
		top.add(filter);
		
		ContentPanel cp = new ContentPanel();
		cp.setBodyBorder(true);
		cp.setFrame(true);
		cp.setHeaderVisible(false);
		cp.setButtonAlign(HorizontalAlignment.CENTER);
		cp.setLayout(new FitLayout());
		cp.setTopComponent(top);
		cp.add(grid);		
		
	
		Tools.adjustGridColumns(grid, cp);
		Tools.disallowHideColumns(grid);

		final ToolBar toolBar = new ToolBar();
		toolBar.setAlignment(HorizontalAlignment.CENTER);
		if (Multitone.user.getUserRights() == UserRights.ADMIN) {
			toolBar.add(btnNew);
			toolBar.add(btnClone);
			toolBar.add(btnDelete);		
		}
		cp.setBottomComponent(toolBar);

		initComponent(cp);
		
		checkButtonsCmd.execute();
		loader.load();
	}
	
	@Override
	public void fireEvent(GwtEvent<?> event) {
		bus.fireEvent(event);
	}

	@Override
	public HandlerRegistration addValueChangeHandler(ValueChangeHandler<Task> handler) {
		return bus.addHandler(ValueChangeEvent.getType(), handler);
	}

	public void editCancel() {
		setEnabled(true);
		grid.getStore().getLoader().load();
	}

	public void editCompleted() {
		setEnabled(true);
		grid.getStore().getLoader().load();
	}	
}