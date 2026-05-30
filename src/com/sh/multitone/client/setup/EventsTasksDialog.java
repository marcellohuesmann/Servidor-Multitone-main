package com.sh.multitone.client.setup;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.Style.SelectionMode;
import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.GridEvent;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.MenuEvent;
import com.extjs.gxt.ui.client.event.SelectionChangedEvent;
import com.extjs.gxt.ui.client.event.SelectionChangedListener;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.store.Record;
import com.extjs.gxt.ui.client.store.Store;
import com.extjs.gxt.ui.client.store.StoreFilter;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.grid.ColumnConfig;
import com.extjs.gxt.ui.client.widget.grid.ColumnData;
import com.extjs.gxt.ui.client.widget.grid.ColumnModel;
import com.extjs.gxt.ui.client.widget.grid.EditorGrid;
import com.extjs.gxt.ui.client.widget.grid.Grid;
import com.extjs.gxt.ui.client.widget.grid.GridCellRenderer;
import com.extjs.gxt.ui.client.widget.grid.GridSelectionModel;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.extjs.gxt.ui.client.widget.menu.Menu;
import com.extjs.gxt.ui.client.widget.menu.MenuItem;
import com.google.gwt.core.client.GWT;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.BedTask;
import com.sh.multitone.shared.KeyValueModel;

public class EventsTasksDialog extends Dialog {		
	private List<BedTask> actions;
	
	public EventsTasksDialog(final List<Integer> eventTypesFilter, final List<ModelData> selection, final ListStore<KeyValueModel> eventTypesStore, final ListStore<KeyValueModel> tasksStore) {				
		final ListStore<BedTask> store = new ListStore<BedTask>();
		List<ColumnConfig> configs = new ArrayList<ColumnConfig>();		
		GridCellRenderer<BedTask> renderer = new GridCellRenderer<BedTask>() {
			@Override
			public Object render(BedTask model, String property,
					ColumnData config, int rowIndex, int colIndex,
					ListStore<BedTask> store, Grid<BedTask> grid) {				
				if (property.equals("id_event_type"))
					return eventTypesStore.findModel("id", model.getIdEventType()).getValue();
				else if (property.equals("id_task")) { 
					if (model.get(property) == null) return null;
					return tasksStore.findModel("id", model.getIdTask()).getValue();
				} 
				return null;
			}
		};
		ColumnConfig column = new ColumnConfig("id_event_type", "Evento", 150);
		column.setRenderer(renderer);
		configs.add(column);
		
		column = Tools.createComboEditorColumn("id_task", "Tarefa", 150, true, tasksStore);
		column.setRenderer(renderer);
		configs.add(column);

		ColumnModel cm = new ColumnModel(configs);
	    
		final EditorGrid<BedTask> grid = new EditorGrid<BedTask>(store, cm);
		grid.getView().setEmptyText("Não há dados a exibir");
		grid.getView().setForceFit(true);
		grid.setBorders(true);
		grid.setStripeRows(true);
		grid.setColumnLines(true);
		
		Tools.setGridColumnEnabled(grid, false);
				
		final Menu menu = new Menu();
		SelectionListener<MenuEvent> listener = new SelectionListener<MenuEvent>() {
			@Override
			public void componentSelected(MenuEvent ce) {
				Integer taskId = (Integer) ce.getItem().getData("id_task");
				for (BedTask model : grid.getSelectionModel().getSelectedItems()) {
					Record r = grid.getStore().getRecord(model);
					r.beginEdit();
					r.set("id_task", taskId);
					r.endEdit();					
				}
				grid.getStore().commitChanges();
			}
		};
		for (KeyValueModel task  : tasksStore.getModels()) {
			MenuItem item = new MenuItem(task.getValue());
			item.setData("id_task", task.getKey());
			item.addSelectionListener(listener);
			menu.add(item);
		}
		
		for (KeyValueModel event : eventTypesStore.getModels()) {
			BedTask bt = new BedTask();
			bt.setIdEventType(event.getKey());
			
			if (selection.size() == 1) {
				@SuppressWarnings("unchecked")
				Map<Integer, Integer> map = (Map<Integer, Integer>) selection.get(0).get("event_tasks_map_unfiltered");
				if (map != null) bt.setIdTask(map.get(event.getKey()));
			} else {
				Integer taskId = null;
				for (int i = 0; i < selection.size() - 1; i++) {
					ModelData m = selection.get(i);
					@SuppressWarnings("unchecked")
					Map<Integer, Integer> map1 = (Map<Integer, Integer>) m.get("event_tasks_map_unfiltered");
					m = selection.get(i+1);
					@SuppressWarnings("unchecked")
					Map<Integer, Integer> map2 = (Map<Integer, Integer>) m.get("event_tasks_map_unfiltered");
					Integer t1 = map1 == null ? null : map1.get(event.getKey());
					Integer t2 = map2 == null ? null : map2.get(event.getKey());
					if (!Objects.equals(t1,t2)) {
						taskId = null;
						break;
					} 
					taskId = t1;
				}
				bt.setIdTask(taskId);
			}
			store.add(bt);
		}
		final Button btnTasks = new Button("Tarefas");
		btnTasks.setMenu(menu);
		btnTasks.setEnabled(false);
				
		final GridSelectionModel<BedTask> sm = new GridSelectionModel<BedTask>();
		grid.setSelectionModel(sm);
		sm.setSelectionMode(SelectionMode.MULTI);
		sm.addSelectionChangedListener(new SelectionChangedListener<BedTask>() {		
			@Override
			public void selectionChanged(SelectionChangedEvent<BedTask> se) {
				btnTasks.setEnabled(grid.getSelectionModel().getSelectedItems().size() > 0);
			}
		});
		
		grid.addListener(Events.BeforeEdit, new Listener<GridEvent<BedTask>>() {
			@Override
			public void handleEvent(final GridEvent<BedTask> be) {
			}
		});
		
		grid.addListener(Events.AfterEdit, new Listener<GridEvent<BedTask>>() {
			@Override
			public void handleEvent(final GridEvent<BedTask> be) {
				store.commitChanges();
			}
		});
										
		final ContentPanel cp = new ContentPanel();
		cp.setBodyBorder(false);
		cp.setFrame(false);
		cp.setHeaderVisible(false);		
		cp.setButtonAlign(HorizontalAlignment.CENTER);
		cp.setLayout(new FitLayout());

		cp.add(grid);		
				
		setLayout(new FitLayout());
		setHeadingText("Eventos ⇨ Tarefas");
		setModal(true);
		setButtons(Dialog.OKCANCEL);
		setButtonAlign(HorizontalAlignment.CENTER);
		setModal(true);
		addButton(btnTasks);
		setSize(350, 350);

		add(cp);
		
		getButtonById(Dialog.OK).addSelectionListener(new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(ButtonEvent ce) {
				GWT.log("BEFORE FILTER: " + store.getCount());
				store.clearFilters();
				GWT.log("AFTER FILTER: " + store.getCount());
				
				final List<BedTask> list = new ArrayList<BedTask>();
				for (BedTask r : store.getModels()) {
					if (r.getIdTask() != null) list.add(r);
				}				
				List<Integer> beds = new ArrayList<Integer>();
				for (ModelData m : selection) {
					beds.add((Integer) m.get("id_bed"));
				}
				GWT.log("ACTIONS: " + list.size());
				Multitone.svc.updateBedTasks(beds, list, new AsyncCallback<Void>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Erro ao salvar configurações", caught);
					}

					@Override
					public void onSuccess(Void result) {
						actions = list;
						hide();
					}
				});
			}
		});

		getButtonById(Dialog.CANCEL).addSelectionListener(new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(ButtonEvent ce) {
				hide();
			}
		});
		
		GWT.log("BEFORE FILTER: " + store.getCount());
		store.addFilter(new StoreFilter<BedTask>() {			
			@Override
			public boolean select(Store<BedTask> store, BedTask parent, BedTask item, String property) {
				if (eventTypesFilter == null) return true;
				return eventTypesFilter.contains(item.getIdEventType());
			}
		});
		store.filter("id_event_type");
		GWT.log("AFTER FILTER: " + store.getCount());
	}	
	
	public List<BedTask> getActions() {return actions;}
}
