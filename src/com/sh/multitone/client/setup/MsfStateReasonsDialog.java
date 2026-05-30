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
import com.sh.multitone.shared.KeyValueModel;
import com.sh.multitone.shared.MsfStateReason;
import com.sh.multitone.shared.MsfStateReason.MsfStateReasonTypes;
import com.sh.multitone.shared.RecordChange;
import com.sh.multitone.shared.User.UserRights;

public class MsfStateReasonsDialog extends Dialog {
	public EditorGrid<MsfStateReason> grid;

	private Button btnReset;
	private Button btnSave;
	private Button btnDelete;
	private Button btnAddnew;

	private MsfStateReason newMsfStateReason = null;

	public MsfStateReasonsDialog() {				
		setHeadingText("Motivos para respostas");
		setButtons("");
		setWidth(640);
		setHeight(480);
		add(createGrid());
		setLayout(new FitLayout());
	}

	private ContentPanel createGrid() {
		RpcProxy<ListLoadResult<MsfStateReason>> proxy = new RpcProxy<ListLoadResult<MsfStateReason>>() {
			@Override
			public void load(Object loadConfig, final AsyncCallback<ListLoadResult<MsfStateReason>> callback) {
				Multitone.svc.getMsfStateReasons((ListLoadConfig) loadConfig, new AsyncCallback<ListLoadResult<MsfStateReason>>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Categorias de eventos", caught);
						callback.onFailure(caught);
					}

					@Override
					public void onSuccess(ListLoadResult<MsfStateReason> result) {
						callback.onSuccess(result);
					}

				});
			}
		};

		ListLoader<ListLoadResult<MsfStateReason>> loader = new BaseListLoader<ListLoadResult<MsfStateReason>>(proxy);
		loader.setRemoteSort(true);
		loader.setSortField("id_msf_state_reason");
		loader.setSortDir(SortDir.ASC);

		final ListStore<MsfStateReason> store = new ListStore<MsfStateReason>(loader);

		List<ColumnConfig> configs = new ArrayList<ColumnConfig>();		

		ColumnConfig column = new ColumnConfig("id_msf_state_reason", "ID", 50);
		configs.add(column);
		
		ListStore<KeyValueModel> typesStore = new ListStore<KeyValueModel>();
		for (MsfStateReasonTypes r : MsfStateReasonTypes.values()) {
			typesStore.add(new KeyValueModel(r.ordinal(), r.name));
		}
		column = Tools.createComboEditorColumn("id_msf_state_reason_type", "Tipo", 150, false, typesStore); 
		configs.add(column);		

		column = new ColumnConfig("msf_state_reason", "Motivo da resposta", 200);
		TextField<String> textField = new TextField<String>();
		textField.setAllowBlank(false);
		column.setEditor(new CellEditor(textField));
		configs.add(column);

		ColumnModel cm = new ColumnModel(configs);

		grid = new EditorGrid<MsfStateReason>(store, cm);
		grid.disableTextSelection(false);
		grid.getView().setForceFit(true);
		grid.getView().setEmptyText("Não há dados a exibir");
		grid.setBorders(true);
		grid.setStripeRows(true);
		grid.setColumnLines(true);
		grid.setAutoExpandColumn("msf_state_reason");		
		Tools.disallowHideColumns(grid);		

		grid.setSelectionModel(new GridSelectionModel<MsfStateReason>());  
		grid.getSelectionModel().addSelectionChangedListener(new SelectionChangedListener<MsfStateReason>() {			
			@Override
			public void selectionChanged(SelectionChangedEvent<MsfStateReason> se) {
				checkButtons();
			}
		});

		grid.addListener(Events.BeforeEdit, new Listener<GridEvent<MsfStateReason>>() {
			@Override
			public void handleEvent(final GridEvent<MsfStateReason> be) {
				if (Multitone.user.getUserRights() != UserRights.ADMIN) {
					be.setCancelled(true);
				} else if (newMsfStateReason != null) {
					if (be.getRowIndex() != store.indexOf(newMsfStateReason)) {
						be.setCancelled(true);
						return;
					} 
				} 
			}
		});
		grid.addListener(Events.AfterEdit, new Listener<GridEvent<MsfStateReason>>() {
			@Override
			public void handleEvent(final GridEvent<MsfStateReason> be) {
				checkButtons();
			}
		});

		btnReset = new Button("Cancelar", new SelectionListener<ButtonEvent>() {  
			@Override  
			public void componentSelected(ButtonEvent ce) {  
				store.rejectChanges();
				if (newMsfStateReason != null) {
					store.remove(newMsfStateReason);
					newMsfStateReason = null;				
				}
				checkButtons();
			}  
		});
		btnSave = new Button("Salvar", new SelectionListener<ButtonEvent>() {  
			@Override  
			public void componentSelected(final ButtonEvent ce) {
				ce.getButton().setEnabled(false);
				if (newMsfStateReason == null) {
					List<RecordChange> changes = new ArrayList<RecordChange>();
					for (Record r : store.getModifiedRecords())
						for (String key : r.getChanges().keySet())
							changes.add(new RecordChange((Integer) r.getModel().get("id_msf_state_reason"), key, r.getModel().get(key)));

					Multitone.svc.updateMsfStateReason(changes, new AsyncCallback<Void>() {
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
					Multitone.svc.createMsfStateReason(newMsfStateReason, new AsyncCallback<Integer>() {
						@Override
						public void onFailure(Throwable caught) {
							Tools.handleException("Falha ao criar registro", caught);
							ce.getButton().setEnabled(true);							
						}

						@Override
						public void onSuccess(Integer result) {
							ce.getButton().setEnabled(true);
							newMsfStateReason.setId(result);
							store.commitChanges();
							grid.getSelectionModel().deselectAll();
							grid.getSelectionModel().select(false, newMsfStateReason);
							newMsfStateReason = null;
							checkButtons();
						}
					});
				}
			}  
		});

		btnAddnew = new Button("Novo", new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(ButtonEvent ce) {
				newMsfStateReason = new MsfStateReason();
				store.insert(newMsfStateReason, 0);
				grid.stopEditing(true);
				grid.startEditing(store.indexOf(newMsfStateReason), 1);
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

						final int id = grid.getSelectionModel().getSelectedItem().getId();
						Multitone.svc.deleteMsfStateReason(id, new AsyncCallback<Void>() {

							@Override
							public void onFailure(Throwable caught) {
								Tools.handleException("Erro ao excluir registro", caught);
								btnDelete.setEnabled(true);
							}

							@Override
							public void onSuccess(Void result) {
								grid.getStore().remove(store.findModel("id_msf_state_reason", id));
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
		if (changesPending || newMsfStateReason != null) {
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
			MsfStateReason selected = grid.getSelectionModel().getSelectedItem();
			if (selected == null)
				btnDelete.setEnabled(false);
			else
				btnDelete.setEnabled(true);
			Tools.setGridColumnEnabled(grid, true);
		}	
	}

}