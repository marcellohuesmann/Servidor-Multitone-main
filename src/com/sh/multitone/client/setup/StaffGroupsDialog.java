package com.sh.multitone.client.setup;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.Style.SortDir;
import com.extjs.gxt.ui.client.data.BaseListLoader;
import com.extjs.gxt.ui.client.data.ListLoadConfig;
import com.extjs.gxt.ui.client.data.ListLoadResult;
import com.extjs.gxt.ui.client.data.ListLoader;
import com.extjs.gxt.ui.client.data.RpcProxy;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.ComponentEvent;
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
import com.google.gwt.user.client.Window;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.ExportSettings.ExportTypes;
import com.sh.multitone.shared.KeyValueModel;
import com.sh.multitone.shared.RecordChange;
import com.sh.multitone.shared.StaffGroup;
import com.sh.multitone.shared.StaffGroup.StaffGroupTypes;
import com.sh.multitone.shared.User.UserRights;

public class StaffGroupsDialog extends Dialog {
	public EditorGrid<StaffGroup> grid;

	private Button btnReset;
	private Button btnSave;
	private Button btnDelete;
	private Button btnAddnew;
	private Button btnPrint;
	private Button btnExport;
	
	private StaffGroup newGroup = null;

	public StaffGroupsDialog() {		
		setHeadingText("Grupos");
		setModal(true);
		setButtons("");
		setButtonAlign(HorizontalAlignment.CENTER);
		setLayout(new FitLayout());
		setSize(Window.getClientWidth() - 60, Window.getClientHeight() - 60);

		RpcProxy<ListLoadResult<StaffGroup>> proxy = new RpcProxy<ListLoadResult<StaffGroup>>() {
			@Override
			public void load(Object loadConfig, final AsyncCallback<ListLoadResult<StaffGroup>> callback) {
				Multitone.svc.getStaffGroups((ListLoadConfig) loadConfig, new AsyncCallback<ListLoadResult<StaffGroup>>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Grupos", caught);
						callback.onFailure(caught);
					}

					@Override
					public void onSuccess(ListLoadResult<StaffGroup> result) {
						Iterator<StaffGroup> it = result.getData().iterator();
						while (it.hasNext()) {
							StaffGroup sg = it.next();
							if (sg.getStaffGroup().contains("TRANSPORTE[")) it.remove();
						}
						callback.onSuccess(result);
						btnPrint.setEnabled(!result.getData().isEmpty());
						btnExport.setEnabled(!result.getData().isEmpty());						
					}

				});
			}
		};

		final ListLoader<ListLoadResult<StaffGroup>> loader = new BaseListLoader<ListLoadResult<StaffGroup>>(proxy);
		loader.setRemoteSort(true);
		loader.setSortField("id_staff_group");
		loader.setSortDir(SortDir.ASC);

		final ListStore<StaffGroup> store = new ListStore<StaffGroup>(loader);

		List<ColumnConfig> configs = new ArrayList<ColumnConfig>();
		
		ColumnConfig column = new ColumnConfig("id_staff_group", "ID", 50);
		configs.add(column);
				
		column = new ColumnConfig("staff_group", "Grupo", 100);
		TextField<String> textField = new TextField<String>();
		textField.setAllowBlank(false);
		column.setEditor(new CellEditor(textField));
		configs.add(column);

		ListStore<KeyValueModel> typesStore = new ListStore<KeyValueModel>();
		for (StaffGroupTypes p : StaffGroupTypes.values()) {
			typesStore.add(new KeyValueModel(p.ordinal(), p.desc));
		}
		column = Tools.createComboEditorColumn("id_staff_group_type", "Tipo", 150, false, typesStore); 
		configs.add(column);
		
		column = new ColumnConfig("members", "Membros", 200);
		textField = new TextField<String>();
		textField.setAllowBlank(false);
		configs.add(column);

		final ColumnModel cm = new ColumnModel(configs);

		grid = new EditorGrid<StaffGroup>(store, cm);
//		grid.disableTextSelection(false);
//		grid.getView().setForceFit(true);
		grid.getView().setEmptyText("Não há dados a exibir");
		grid.setBorders(true);
		grid.setStripeRows(true);
		grid.setColumnLines(true);
		grid.setAutoExpandMax(1920);
		grid.setAutoExpandColumn("members");		
		Tools.disallowHideColumns(grid);		
		grid.setSelectionModel(new GridSelectionModel<StaffGroup>());
		grid.getSelectionModel().addSelectionChangedListener(new SelectionChangedListener<StaffGroup>() {			
			@Override
			public void selectionChanged(SelectionChangedEvent<StaffGroup> se) {
				checkButtons();
			}
		});

		grid.addListener(Events.BeforeEdit, new Listener<GridEvent<StaffGroup>>() {
			@Override
			public void handleEvent(final GridEvent<StaffGroup> be) {
				if (Multitone.user.getUserRights() != UserRights.ADMIN && Multitone.user.getUserRights() != UserRights.SUPERVISOR) {
					be.setCancelled(true);
					return;
				} if (newGroup != null) {
					if (be.getRowIndex() != store.indexOf(newGroup)) {
						be.setCancelled(true);
						return;
					}					
				}
			}
		});
		grid.addListener(Events.AfterEdit, new Listener<GridEvent<StaffGroup>>() {
			@Override
			public void handleEvent(final GridEvent<StaffGroup> be) {
				checkButtons();
			}
		});

		grid.addListener(Events.CellDoubleClick, new Listener<GridEvent<StaffGroup>>() {
			@Override
			public void handleEvent(final GridEvent<StaffGroup> be) {
				if (Multitone.user.getUserRights() != UserRights.ADMIN && Multitone.user.getUserRights() != UserRights.SUPERVISOR) {
					be.setCancelled(true);
					return;
				}
				int col = be.getColIndex();
				if (!"members".equals(cm.getColumnId(col)) || newGroup != null) {
					be.setCancelled(true);
					return;
				}
				
				int staffGroupId = grid.getSelectionModel().getSelectedItem().getIdStaffGroup();				
				final StaffMemberGroupsDialog d = new StaffMemberGroupsDialog(staffGroupId);
				d.addListener(Events.Hide, new Listener<ComponentEvent>() {
					@Override
					public void handleEvent(ComponentEvent be) {
						loader.load();
					}
				});
				d.show();
				
			}
		});

		btnReset = new Button("Cancelar", new SelectionListener<ButtonEvent>() {  
			@Override  
			public void componentSelected(ButtonEvent ce) {  
				store.rejectChanges();
				if (newGroup != null) {
					store.remove(newGroup);
					newGroup = null;				
				}
				checkButtons();
			}  
		});
		btnSave = new Button("Salvar", new SelectionListener<ButtonEvent>() {  
			@Override  
			public void componentSelected(final ButtonEvent ce) {
				ce.getButton().setEnabled(false);
				if (newGroup == null) {
					List<RecordChange> changes = new ArrayList<RecordChange>();
					for (Record r : store.getModifiedRecords()) {
						for (String key : r.getChanges().keySet()) {
							changes.add(new RecordChange((Integer) r.getModel().get("id_staff_group"), key, r.getModel().get(key)));
						}
					}

					Multitone.svc.updateStaffGroups(changes, new AsyncCallback<Void>() {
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
					Multitone.svc.createStaffGroup(newGroup, new AsyncCallback<Integer>() {
						@Override
						public void onFailure(Throwable caught) {
							Tools.handleException("Falha ao criar grupo", caught);
							ce.getButton().setEnabled(true);							
						}

						@Override
						public void onSuccess(Integer result) {
							ce.getButton().setEnabled(true);
							newGroup.setIdStaffGroup(result);
							store.commitChanges();
							grid.getSelectionModel().deselectAll();
							grid.getSelectionModel().select(false, newGroup);
							newGroup = null;
							checkButtons();
						}
					});
				}
			}  
		});

		btnAddnew = new Button("Novo", new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(ButtonEvent ce) {
				newGroup = new StaffGroup();
				store.insert(newGroup, 0);
				grid.stopEditing(true);
				grid.startEditing(store.indexOf(newGroup), 1);
				checkButtons();
			}				
		});

		btnDelete = new Button("Excluir", new SelectionListener<ButtonEvent>() {			
			@Override
			public void componentSelected(ButtonEvent ce) {			
				MessageBox.confirm("Excluir grupo", "Confirma a exclusão do grupo selecionado?", new Listener<MessageBoxEvent>() {
					@Override
					public void handleEvent(MessageBoxEvent be) {
						if (!be.getButtonClicked().getItemId().equals("yes")) {
							btnDelete.setEnabled(true);
							return;
						}

						final int id = grid.getSelectionModel().getSelectedItem().getIdStaffGroup();
						Multitone.svc.deleteStaffGroup(id, new AsyncCallback<Void>() {

							@Override
							public void onFailure(Throwable caught) {
								Tools.handleException("Erro ao excluir grupo de ramais", caught);
								btnDelete.setEnabled(true);
							}

							@Override
							public void onSuccess(Void result) {
								grid.getStore().remove(store.findModel("id_staff_group", id));
								btnDelete.setEnabled(true);
								checkButtons();
							}
						});
					}
				});
			}
		});
		
		btnPrint = new Button("Gerar PDF"); 
		Tools.setupPrintButton(btnPrint, store, ExportTypes.GROUPS);
		btnExport = new Button("Exportar"); 
		Tools.setupExportButton(btnExport, store, ExportTypes.GROUPS);

		btnSave.setEnabled(false);
		btnReset.setEnabled(false);
		btnDelete.setEnabled(false);
		btnPrint.setEnabled(false);
		btnExport.setEnabled(false);
		
		ContentPanel cp = new ContentPanel();
		cp.setBodyBorder(false);
		cp.setFrame(false);
		cp.setHeaderVisible(false);
		cp.setButtonAlign(HorizontalAlignment.CENTER);
		cp.setLayout(new FitLayout());

		cp.add(grid);
		
		addButton(btnSave);  
		addButton(btnReset);  
		if (Multitone.user.getUserRights() == UserRights.ADMIN) {
			addButton(btnAddnew);
		}
		if (Multitone.user.getUserRights() == UserRights.ADMIN || Multitone.user.getUserRights() == UserRights.SUPERVISOR) {
			addButton(btnDelete);
		}
		addButton(btnPrint);
//		addButton(btnExport);
		
		loader.load();

		add(cp);
	}

	private void checkButtons() {
		boolean changesPending = grid.getStore().getModifiedRecords().size() > 0;
		if (changesPending || newGroup != null) {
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
			btnDelete.setEnabled(true);
			Tools.setGridColumnEnabled(grid, true);
			btnPrint.setEnabled(true);
			btnExport.setEnabled(true);
		}	
	}
	
	public List<StaffGroup> getSelection() {
		return grid.getSelectionModel().getSelectedItems();
	}

}