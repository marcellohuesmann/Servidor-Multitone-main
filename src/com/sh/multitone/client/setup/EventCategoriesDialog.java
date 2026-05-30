package com.sh.multitone.client.setup;

import java.util.ArrayList;
import java.util.List;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.Style.SortDir;
import com.extjs.gxt.ui.client.data.BaseListLoader;
import com.extjs.gxt.ui.client.data.ListLoadConfig;
import com.extjs.gxt.ui.client.data.ListLoadResult;
import com.extjs.gxt.ui.client.data.ListLoader;
import com.extjs.gxt.ui.client.data.RpcProxy;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.GridEvent;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.MessageBoxEvent;
import com.extjs.gxt.ui.client.event.SelectionChangedEvent;
import com.extjs.gxt.ui.client.event.SelectionChangedListener;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.store.Record;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.MessageBox;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.form.TextField;
import com.extjs.gxt.ui.client.widget.grid.CellEditor;
import com.extjs.gxt.ui.client.widget.grid.ColumnConfig;
import com.extjs.gxt.ui.client.widget.grid.ColumnModel;
import com.extjs.gxt.ui.client.widget.grid.EditorGrid;
import com.extjs.gxt.ui.client.widget.grid.GridSelectionModel;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.extjs.gxt.ui.client.widget.toolbar.ToolBar;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.ExportSettings.ExportTypes;
import com.sh.multitone.shared.RecordChange;
import com.sh.multitone.shared.EventCategory;
import com.sh.multitone.shared.User.UserRights;

public class EventCategoriesDialog extends Dialog {
	public EditorGrid<EventCategory> grid;

	private Button btnReset;
	private Button btnSave;
	private Button btnDelete;
	private Button btnAddnew;
	private Button btnPrint;
	private Button btnExport;

	private EventCategory newEventCategory = null;

	public EventCategoriesDialog() {				
		setHeadingText("Categorias de eventos");
		setButtons("");
		setWidth(640);
		setHeight(480);
		add(createGrid());
		setLayout(new FitLayout());
	}

	private ContentPanel createGrid() {
		RpcProxy<ListLoadResult<EventCategory>> proxy = new RpcProxy<ListLoadResult<EventCategory>>() {
			@Override
			public void load(Object loadConfig, final AsyncCallback<ListLoadResult<EventCategory>> callback) {
				Multitone.svc.getEventCategories((ListLoadConfig) loadConfig, new AsyncCallback<ListLoadResult<EventCategory>>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Categorias de eventos", caught);
						callback.onFailure(caught);
					}

					@Override
					public void onSuccess(ListLoadResult<EventCategory> result) {
						callback.onSuccess(result);
						btnPrint.setEnabled(!result.getData().isEmpty());
						btnExport.setEnabled(!result.getData().isEmpty());
					}

				});
			}
		};

		ListLoader<ListLoadResult<EventCategory>> loader = new BaseListLoader<ListLoadResult<EventCategory>>(proxy);
		loader.setRemoteSort(true);
		loader.setSortField("id_event_category");
		loader.setSortDir(SortDir.ASC);

		final ListStore<EventCategory> store = new ListStore<EventCategory>(loader);

		List<ColumnConfig> configs = new ArrayList<ColumnConfig>();		

		ColumnConfig column = new ColumnConfig("id_event_category", "ID", 50);
		configs.add(column);

		column = new ColumnConfig("event_category", "Categoria de evento", 200);
		TextField<String> textField = new TextField<String>();
		textField.setAllowBlank(false);
		column.setEditor(new CellEditor(textField));
		configs.add(column);

		ColumnModel cm = new ColumnModel(configs);

		grid = new EditorGrid<EventCategory>(store, cm);
		grid.disableTextSelection(false);
		grid.getView().setForceFit(true);
		grid.getView().setEmptyText("Não há dados a exibir");
		grid.setBorders(true);
		grid.setStripeRows(true);
		grid.setColumnLines(true);
		grid.setAutoExpandColumn("event_category");		
		Tools.disallowHideColumns(grid);		

		grid.setSelectionModel(new GridSelectionModel<EventCategory>());  
		grid.getSelectionModel().addSelectionChangedListener(new SelectionChangedListener<EventCategory>() {			
			@Override
			public void selectionChanged(SelectionChangedEvent<EventCategory> se) {
				checkButtons();
			}
		});

		grid.addListener(Events.BeforeEdit, new Listener<GridEvent<EventCategory>>() {
			@Override
			public void handleEvent(final GridEvent<EventCategory> be) {
				if (Multitone.user.getUserRights() != UserRights.ADMIN) {
					be.setCancelled(true);
				} else if (newEventCategory != null) {
					if (be.getRowIndex() != store.indexOf(newEventCategory)) {
						be.setCancelled(true);
						return;
					} 
				} 
			}
		});
		grid.addListener(Events.AfterEdit, new Listener<GridEvent<EventCategory>>() {
			@Override
			public void handleEvent(final GridEvent<EventCategory> be) {
				checkButtons();
			}
		});

		btnReset = new Button("Cancelar", new SelectionListener<ButtonEvent>() {  
			@Override  
			public void componentSelected(ButtonEvent ce) {  
				store.rejectChanges();
				if (newEventCategory != null) {
					store.remove(newEventCategory);
					newEventCategory = null;				
				}
				checkButtons();
			}  
		});
		btnSave = new Button("Salvar", new SelectionListener<ButtonEvent>() {  
			@Override  
			public void componentSelected(final ButtonEvent ce) {
				ce.getButton().setEnabled(false);
				if (newEventCategory == null) {
					List<RecordChange> changes = new ArrayList<RecordChange>();
					for (Record r : store.getModifiedRecords())
						for (String key : r.getChanges().keySet())
							changes.add(new RecordChange((Integer) r.getModel().get("id_event_category"), key, r.getModel().get(key)));

					Multitone.svc.updateEventCategories(changes, new AsyncCallback<Void>() {
						@Override
						public void onFailure(Throwable caught) {
							Tools.handleException("Erro ao salvar alterações", caught);
							ce.getButton().setEnabled(true);
						}

						@Override
						public void onSuccess(Void result) {
							store.commitChanges();
							ce.getButton().setEnabled(true);
							checkButtons();
						}
					});					
				}
				else {
					Multitone.svc.createEventCategory(newEventCategory, new AsyncCallback<Integer>() {
						@Override
						public void onFailure(Throwable caught) {
							Tools.handleException("Falha ao criar categoria de evento", caught);
							ce.getButton().setEnabled(true);							
						}

						@Override
						public void onSuccess(Integer result) {
							ce.getButton().setEnabled(true);
							newEventCategory.setIdEventCategory(result);
							store.commitChanges();
							grid.getSelectionModel().deselectAll();
							grid.getSelectionModel().select(false, newEventCategory);
							newEventCategory = null;
							checkButtons();
						}
					});
				}
			}  
		});

		btnAddnew = new Button("Nova", new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(ButtonEvent ce) {
				newEventCategory = new EventCategory();
				store.insert(newEventCategory, 0);
				grid.stopEditing(true);
				grid.startEditing(store.indexOf(newEventCategory), 1);
				checkButtons();
			}				
		});

		btnDelete = new Button("Excluir", new SelectionListener<ButtonEvent>() {			
			@Override
			public void componentSelected(ButtonEvent ce) {			
				MessageBox.confirm("Excluir categoria de evento", "Confirma a exclusão da categoria de evento selecionado?", new Listener<MessageBoxEvent>() {
					@Override
					public void handleEvent(MessageBoxEvent be) {
						if (!be.getButtonClicked().getItemId().equals("yes")) {
							btnDelete.setEnabled(true);
							return;
						}

						final int id = grid.getSelectionModel().getSelectedItem().getIdEventCategory();
						Multitone.svc.deleteEventCategory(id, new AsyncCallback<Void>() {

							@Override
							public void onFailure(Throwable caught) {
								Tools.handleException("Erro ao excluir categoria de evento", caught);
								btnDelete.setEnabled(true);
							}

							@Override
							public void onSuccess(Void result) {
								grid.getStore().remove(store.findModel("id_event_category", id));
								btnDelete.setEnabled(true);
								checkButtons();
							}
						});
					}
				});
			}
		});

		btnPrint = new Button("Gerar PDF"); 
		Tools.setupPrintButton(btnPrint, store, ExportTypes.EVENT_CATEGORIES);
		btnExport = new Button("Exportar"); 
		Tools.setupExportButton(btnExport, store, ExportTypes.EVENT_CATEGORIES);

		btnSave.setEnabled(false);
		btnReset.setEnabled(false);
		btnDelete.setEnabled(false);
		btnPrint.setEnabled(false);
		btnExport.setEnabled(false);;

		ContentPanel cp = new ContentPanel();
		cp.setBodyBorder(true);
		cp.setFrame(true);
		cp.setHeadingText("");
		cp.setButtonAlign(HorizontalAlignment.CENTER);
		cp.setLayout(new FitLayout());

		cp.add(grid);

		ToolBar bar = new ToolBar();
		bar.setAlignment(HorizontalAlignment.CENTER);
		if (Multitone.user.getUserRights() == UserRights.ADMIN) {
			bar.add(btnSave);  
			bar.add(btnReset);  
			bar.add(btnAddnew);
			bar.add(btnDelete);
		}
		bar.add(btnPrint);
//		bar.add(btnExport);

		cp.setBottomComponent(bar);
		loader.load();

		return cp;

	}

	private void checkButtons() {
		boolean changesPending = grid.getStore().getModifiedRecords().size() > 0;
		if (changesPending || newEventCategory != null) {
			btnReset.setEnabled(true);
			btnSave.setEnabled(true);
			btnAddnew.setEnabled(false);
			btnDelete.setEnabled(false);
			btnPrint.setEnabled(false);
			Tools.setGridColumnEnabled(grid, false);
		}
		else {
			btnReset.setEnabled(false);
			btnSave.setEnabled(false);
			btnAddnew.setEnabled(true);
			EventCategory selected = grid.getSelectionModel().getSelectedItem();
			if (selected == null)
				btnDelete.setEnabled(false);
			else
				btnDelete.setEnabled(true);
			Tools.setGridColumnEnabled(grid, true);
			btnPrint.setEnabled(false);
		}	
	}

}