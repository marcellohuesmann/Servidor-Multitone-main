package com.sh.multitone.client.transport;

import java.util.ArrayList;
import java.util.List;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.Style.SortDir;
import com.extjs.gxt.ui.client.data.BaseListLoadResult;
import com.extjs.gxt.ui.client.data.BaseListLoader;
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
import com.extjs.gxt.ui.client.widget.form.CheckBox;
import com.extjs.gxt.ui.client.widget.form.NumberField;
import com.extjs.gxt.ui.client.widget.form.TextField;
import com.extjs.gxt.ui.client.widget.grid.CellEditor;
import com.extjs.gxt.ui.client.widget.grid.CheckColumnConfig;
import com.extjs.gxt.ui.client.widget.grid.ColumnConfig;
import com.extjs.gxt.ui.client.widget.grid.ColumnModel;
import com.extjs.gxt.ui.client.widget.grid.EditorGrid;
import com.extjs.gxt.ui.client.widget.grid.GridSelectionModel;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.extjs.gxt.ui.client.widget.toolbar.ToolBar;
import com.google.gwt.user.client.Command;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.EventType;
import com.sh.multitone.shared.KeyValueModel;
import com.sh.multitone.shared.RecordChange;
import com.sh.multitone.shared.TransportRequestData;
import com.sh.multitone.shared.TransportRequestData.TransportDataTypes;
import com.sh.multitone.shared.TransportSetup;
import com.sh.multitone.shared.User.UserRights;

public class TransportDataDialog extends Dialog {	
	private KeyValueModel newItem;
	private boolean changed;
	
	public TransportDataDialog(final TransportDataTypes type) {
		setHeadingHtml(type.getTitle());
		setButtons("");
		setModal(true);
		setWidth(300);
		setHeight(300);
		setClosable(true);
		setLayout(new FitLayout());
		
		final ListStore<KeyValueModel> classStore = new ListStore<KeyValueModel>();
		RpcProxy<ListLoadResult<KeyValueModel>> proxy = new RpcProxy<ListLoadResult<KeyValueModel>>() {
			@Override
			public void load(Object loadConfig, final AsyncCallback<ListLoadResult<KeyValueModel>> callback) {
				Multitone.svc.getTransportRequestData(new AsyncCallback<TransportRequestData>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException(type.getTitle(), caught);
						callback.onFailure(caught);
					}

					@Override
					public void onSuccess(TransportRequestData result) {
						classStore.removeAll();
						classStore.add(new KeyValueModel(null, "N/A"));
						classStore.add(result.transportClasses);
						callback.onSuccess(new BaseListLoadResult<KeyValueModel>(
							(List<KeyValueModel>) (type == TransportDataTypes.TRANSPORT_PRECAUTIONS ? result.transportPrecautions : type == TransportDataTypes.TRANSPORT_TYPES ? result.transportTypes : result.transportReasons)));						
					}
				});
			}
		};
		
		final ListLoader<ListLoadResult<KeyValueModel>> loader = new BaseListLoader<ListLoadResult<KeyValueModel>>(proxy);
		loader.setRemoteSort(false);
		loader.setSortField("id");
		loader.setSortDir(SortDir.ASC);

		final ListStore<KeyValueModel> store = new ListStore<KeyValueModel>(loader);

		List<ColumnConfig> configs = new ArrayList<ColumnConfig>();		

		ColumnConfig column = new ColumnConfig("id", "ID", 50);
		configs.add(column);

		column = new CheckColumnConfig("enabled", "Habilitar", 80);
		column.setEditor(new CellEditor(new CheckBox()));
		configs.add(column);
		
		column = new ColumnConfig("value", type.title, 200);
		TextField<String> textField = new TextField<String>();
		textField.setAllowBlank(false);
		column.setEditor(new CellEditor(textField));
		configs.add(column);
		
		if (type == TransportDataTypes.TRANSPORT_TYPES) {
			column = new ColumnConfig("min_members", "Agentes", 100);
			NumberField field = Tools.createNumericField(null, null, false, 1, 5);
			column.setEditor(new CellEditor(field));
			configs.add(column);
			column = Tools.createComboEditorColumn("id_transport_type_class", "Grupo", 120, false, classStore);
			configs.add(column);
		} else if (type == TransportDataTypes.TRANSPORT_REASONS) {
			ListStore<KeyValueModel> priorityStore = new ListStore<KeyValueModel>();
			for (int i = 0; i < TransportSetup.MAX_PRIORITY; i++) {
				priorityStore.add(new KeyValueModel(i+1, (i+1 + "")));
			}
			column = Tools.createComboEditorColumn("priority", "Prioridade", 200, false, priorityStore);
			configs.add(column);
		}
		
		ColumnModel cm = new ColumnModel(configs);

		final EditorGrid<KeyValueModel> grid = new EditorGrid<KeyValueModel>(store, cm);
		grid.disableTextSelection(false);
		grid.getView().setForceFit(true);
		grid.getView().setEmptyText("Não há dados a exibir");
		grid.setBorders(true);
		grid.setStripeRows(true);
		grid.setColumnLines(true);
		grid.setAutoExpandColumn("value");		
		Tools.disallowHideColumns(grid);		

		final Button btnReset = new Button("Cancelar");
		final Button btnSave = new Button("Salvar");
		final Button btnAddnew = new Button("Novo");
		final Button btnDelete = new Button("Excluir");
		
		final Command checkButtons = new Command() {			
			@Override
			public void execute() {
				boolean changesPending = grid.getStore().getModifiedRecords().size() > 0;
				if (changesPending || newItem != null) {			
					btnReset.setEnabled(true);
					btnSave.setEnabled(true);
					btnAddnew.setEnabled(false);
					btnDelete.setEnabled(false);
					Tools.setGridColumnEnabled(grid, false);
				}
				else {
					btnReset.setEnabled(false);
					btnSave.setEnabled(false);
					btnAddnew.setEnabled(true);
					btnDelete.setEnabled(grid.getSelectionModel().getSelectedItem() != null);
					Tools.setGridColumnEnabled(grid, true);
				}				
			}
		};
		
		grid.setSelectionModel(new GridSelectionModel<KeyValueModel>());  
		grid.getSelectionModel().addSelectionChangedListener(new SelectionChangedListener<KeyValueModel>() {			
			@Override
			public void selectionChanged(SelectionChangedEvent<KeyValueModel> se) {
				checkButtons.execute();
			}
		});
		
		grid.addListener(Events.BeforeEdit, new Listener<GridEvent<EventType>>() {
			@Override
			public void handleEvent(final GridEvent<EventType> be) {
				if (Multitone.user.getUserRights() != UserRights.ADMIN) {
					be.setCancelled(true);
				} else if (newItem != null) {
					if (be.getRowIndex() != store.indexOf(newItem)) {
						be.setCancelled(true);
						return;
					} 
				}
			}
		});
		grid.addListener(Events.AfterEdit, new Listener<GridEvent<EventType>>() {
			@Override
			public void handleEvent(final GridEvent<EventType> be) {
				checkButtons.execute();
			}
		});

		SelectionListener<ButtonEvent> listener = new SelectionListener<ButtonEvent>() {  
			@Override  
			public void componentSelected(final ButtonEvent ce) {
				if (ce.getSource() == btnReset) {
					store.rejectChanges();
					if (newItem != null) {
						store.remove(newItem);
						newItem = null;				
					}
					checkButtons.execute();
				} else if (ce.getSource() == btnSave) {
					ce.getButton().setEnabled(false);
					if (newItem == null) {
						List<RecordChange> changes = new ArrayList<RecordChange>();
						for (Record r : store.getModifiedRecords()) {
							for (String key : r.getChanges().keySet()) {
								if (key.equals("min_members") || key.equals("priority") || key.equals("id_transport_type_class") || key.equals("enabled")) {
									changes.add(new RecordChange((Integer) r.getModel().get("id"), key, r.getModel().get(key)));
								} else {
									changes.add(new RecordChange((Integer) r.getModel().get("id"), type.field, r.getModel().get(key)));
								}
							}
						}
						
						Multitone.svc.updateTransportData(type, changes, new AsyncCallback<Void>() {
							@Override
							public void onFailure(Throwable caught) {
								Tools.handleException("Erro ao salvar alterações", caught);
								ce.getButton().setEnabled(true);
							}

							@Override
							public void onSuccess(Void result) {
								changed = true;
								store.commitChanges();
								ce.getButton().setEnabled(true);
								checkButtons.execute();
							}
						});
					} else {
						Multitone.svc.createTransportData(type, newItem, new AsyncCallback<Integer>() {
							@Override
							public void onFailure(Throwable caught) {
								Tools.handleException("Falha ao criar " + type.title.toLowerCase() + " de transporte", caught);
								ce.getButton().setEnabled(true);							
							}

							@Override
							public void onSuccess(Integer result) {
								changed = true;
								ce.getButton().setEnabled(true);
								newItem.setKey(result);
								store.commitChanges();
								grid.getSelectionModel().deselectAll();
								grid.getSelectionModel().select(false, newItem);
								newItem = null;
								checkButtons.execute();
							}
						});
					}
				} else if (ce.getSource() == btnAddnew) {
					newItem = new KeyValueModel();
					newItem.set("enabled", true);
					if (type == TransportDataTypes.TRANSPORT_TYPES) {
						newItem.set("min_members", 1);
					} else if (type == TransportDataTypes.TRANSPORT_REASONS) {
						newItem.set("priority", 1);
					}
					store.insert(newItem, 0);
					grid.stopEditing(true);
					grid.startEditing(store.indexOf(newItem), 2);
					checkButtons.execute();
				} else if (ce.getSource() == btnDelete) {
					final String label = type.title.toLowerCase() + " de transporte";
					MessageBox.confirm("Excluir " + label, "Confirma a exclusão do " + label + " selecionado?", new Listener<MessageBoxEvent>() {
						@Override
						public void handleEvent(MessageBoxEvent be) {
							if (!be.getButtonClicked().getItemId().equals("yes")) {
								btnDelete.setEnabled(true);
								return;
							}

							final int id = grid.getSelectionModel().getSelectedItem().getKey();
							Multitone.svc.deleteTransportData(type, id, new AsyncCallback<Void>() {

								@Override
								public void onFailure(Throwable caught) {
									Tools.handleException("Erro ao excluir " + label, caught);
									btnDelete.setEnabled(true);
								}

								@Override
								public void onSuccess(Void result) {
									changed = true;
									grid.getStore().remove(store.findModel("id", id));
									checkButtons.execute();
								}
							});
						}
					});
				}				
			}
		};
		btnAddnew.addSelectionListener(listener);
		btnDelete.addSelectionListener(listener);
		btnReset.addSelectionListener(listener);
		btnSave.addSelectionListener(listener);
		
		ContentPanel cp = new ContentPanel();
		cp.setHeaderVisible(false);
		cp.setBodyBorder(true);
		cp.setFrame(true);
		cp.setHeaderVisible(false);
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
		cp.setBottomComponent(bar);
		
		add(cp);
		
		checkButtons.execute();
		
		loader.load();
	}
	
	public boolean isChanged() { return changed; }
	
}
