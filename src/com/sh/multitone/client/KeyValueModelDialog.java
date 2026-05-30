package com.sh.multitone.client;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.Style.SortDir;
import com.extjs.gxt.ui.client.data.BaseListLoadResult;
import com.extjs.gxt.ui.client.data.BaseListLoader;
import com.extjs.gxt.ui.client.data.BaseModel;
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
import com.sh.multitone.shared.KeyValueModel;
import com.sh.multitone.shared.RecordChange;
import com.sh.multitone.shared.User.UserRights;

public class KeyValueModelDialog extends Dialog {
	public EditorGrid<KeyValueModel> grid;

	private String table;
	private String heading;
	private String label;
	private String idField;
	private String valueField;
	private Button btnReset;
	private Button btnSave;
	private Button btnDelete;
	private Button btnAddnew;
	private KeyValueModel newKeyValueModel = null;

	public KeyValueModelDialog(final String heading, final String table, final String label) {
		this.heading = heading;
		this.table = table;
		this.label = label;
		this.valueField = table.substring(0, table.length() - 1);
		this.idField = "id_" + valueField; 
		setHeadingText(heading);
		setButtons("");
		setWidth(640);
		setHeight(480);
		add(createGrid());
		setLayout(new FitLayout());
	}

	private ContentPanel createGrid() {
		RpcProxy<ListLoadResult<KeyValueModel>> proxy = new RpcProxy<ListLoadResult<KeyValueModel>>() {
			@Override
			public void load(Object loadConfig, final AsyncCallback<ListLoadResult<KeyValueModel>> callback) {
				Multitone.svc.getSetupData(Arrays.asList(table), new AsyncCallback<Map<String,List<? extends BaseModel>>>() {
					
					@SuppressWarnings("unchecked")
					@Override
					public void onSuccess(Map<String, List<? extends BaseModel>> result) {
						callback.onSuccess(new BaseListLoadResult<KeyValueModel>((List<KeyValueModel>) result.get(table)));
					}
					
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException(heading, caught);
						callback.onFailure(caught);
					}
				}
				);
			}
		};

		ListLoader<ListLoadResult<KeyValueModel>> loader = new BaseListLoader<ListLoadResult<KeyValueModel>>(proxy);
		loader.setRemoteSort(false);
		loader.setSortField("id");
		loader.setSortDir(SortDir.ASC);

		final ListStore<KeyValueModel> store = new ListStore<KeyValueModel>(loader);

		List<ColumnConfig> configs = new ArrayList<ColumnConfig>();		

		ColumnConfig column = new ColumnConfig("id", "ID", 50);
		configs.add(column);

		column = new ColumnConfig("value", label, 200);
		TextField<String> textField = new TextField<String>();
		textField.setAllowBlank(false);
		column.setEditor(new CellEditor(textField));
		configs.add(column);

		ColumnModel cm = new ColumnModel(configs);

		grid = new EditorGrid<KeyValueModel>(store, cm);
		grid.disableTextSelection(false);
		grid.getView().setForceFit(true);
		grid.getView().setEmptyText("Não há dados a exibir");
		grid.setBorders(true);
		grid.setStripeRows(true);
		grid.setColumnLines(true);
		grid.setAutoExpandColumn("value");		
		Tools.disallowHideColumns(grid);		

		grid.setSelectionModel(new GridSelectionModel<KeyValueModel>());  
		grid.getSelectionModel().addSelectionChangedListener(new SelectionChangedListener<KeyValueModel>() {			
			@Override
			public void selectionChanged(SelectionChangedEvent<KeyValueModel> se) {
				checkButtons();
			}
		});

		grid.addListener(Events.BeforeEdit, new Listener<GridEvent<KeyValueModel>>() {
			@Override
			public void handleEvent(final GridEvent<KeyValueModel> be) {
				if (Multitone.user.getUserRights() != UserRights.ADMIN) {
					be.setCancelled(true);
				} else if (newKeyValueModel != null) {
					if (be.getRowIndex() != store.indexOf(newKeyValueModel)) {
						be.setCancelled(true);
						return;
					} 
				} 
			}
		});
		grid.addListener(Events.AfterEdit, new Listener<GridEvent<KeyValueModel>>() {
			@Override
			public void handleEvent(final GridEvent<KeyValueModel> be) {
				checkButtons();
			}
		});

		btnReset = new Button("Cancelar", new SelectionListener<ButtonEvent>() {  
			@Override  
			public void componentSelected(ButtonEvent ce) {  
				store.rejectChanges();
				if (newKeyValueModel != null) {
					store.remove(newKeyValueModel);
					newKeyValueModel = null;				
				}
				checkButtons();
			}  
		});
		btnSave = new Button("Salvar", new SelectionListener<ButtonEvent>() {  
			@Override  
			public void componentSelected(final ButtonEvent ce) {
				ce.getButton().setEnabled(false);
				if (newKeyValueModel == null) {
					List<RecordChange> changes = new ArrayList<RecordChange>();
					for (Record r : store.getModifiedRecords())
						for (String key : r.getChanges().keySet())
							changes.add(new RecordChange((Integer) r.getModel().get("id"), valueField, r.getModel().get(key)));

					Multitone.svc.updateKeyValueModelTable(table, idField, changes, new AsyncCallback<Void>() {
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
					Multitone.svc.createKeyValueModelRecord(table, valueField, newKeyValueModel, new AsyncCallback<Integer>() {
						@Override
						public void onFailure(Throwable caught) {
							Tools.handleException("Falha ao criar registro", caught);
							ce.getButton().setEnabled(true);							
						}

						@Override
						public void onSuccess(Integer result) {
							ce.getButton().setEnabled(true);
							newKeyValueModel.setKey(result);
							store.commitChanges();
							grid.getSelectionModel().deselectAll();
							grid.getSelectionModel().select(false, newKeyValueModel);
							newKeyValueModel = null;
							checkButtons();
						}
					});
				}
			}  
		});

		btnAddnew = new Button("Novo", new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(ButtonEvent ce) {
				newKeyValueModel = new KeyValueModel();
				store.insert(newKeyValueModel, 0);
				grid.stopEditing(true);
				grid.startEditing(store.indexOf(newKeyValueModel), 1);
				checkButtons();
			}				
		});

		btnDelete = new Button("Excluir", new SelectionListener<ButtonEvent>() {			
			@Override
			public void componentSelected(ButtonEvent ce) {			
				MessageBox.confirm("Excluir registro", "Confirma a exclusão do registro selecionado?", new Listener<MessageBoxEvent>() {
					@Override
					public void handleEvent(MessageBoxEvent be) {
						if (!be.getButtonClicked().getItemId().equals("yes")) {
							btnDelete.setEnabled(true);
							return;
						}

						final int id = grid.getSelectionModel().getSelectedItem().getKey();
						Multitone.svc.deleteKeyValueModelRecord(table, idField, id, new AsyncCallback<Void>() {

							@Override
							public void onFailure(Throwable caught) {
								Tools.handleException("Erro ao excluir registro", caught);
								btnDelete.setEnabled(true);
							}

							@Override
							public void onSuccess(Void result) {
								grid.getStore().remove(store.findModel("id", id));
								btnDelete.setEnabled(true);
								checkButtons();
							}
						});
					}
				});
			}
		});

		btnSave.setEnabled(false);
		btnReset.setEnabled(false);
		btnDelete.setEnabled(false);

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

		cp.setBottomComponent(bar);
		loader.load();

		return cp;

	}

	private void checkButtons() {
		boolean changesPending = grid.getStore().getModifiedRecords().size() > 0;
		if (changesPending || newKeyValueModel != null) {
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
			KeyValueModel selected = grid.getSelectionModel().getSelectedItem();
			if (selected == null)
				btnDelete.setEnabled(false);
			else
				btnDelete.setEnabled(true);
			Tools.setGridColumnEnabled(grid, true);
		}	
	}

}