package com.sh.multitone.client.interfaces.spectralink;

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
import com.extjs.gxt.ui.client.widget.Composite;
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
import com.sh.multitone.client.CodeDialog;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.RecordChange;
import com.sh.multitone.shared.TextApplication;

public class TextApplicationsGrid extends Composite {
	private EditorGrid<TextApplication> grid;

	private Button btnReset;
	private Button btnSave;
	private Button btnDelete;
	private Button btnAddnew;
	
	private TextApplication newTextApplication = null;

	public TextApplicationsGrid() {				
		initComponent(createGrid());
	}

	private ContentPanel createGrid() {
		RpcProxy<ListLoadResult<TextApplication>> proxy = new RpcProxy<ListLoadResult<TextApplication>>() {
			@Override
			public void load(Object loadConfig, final AsyncCallback<ListLoadResult<TextApplication>> callback) {
				Multitone.svc.getTextApplications((ListLoadConfig) loadConfig, new AsyncCallback<ListLoadResult<TextApplication>>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Aplicações de texto", caught);
						callback.onFailure(caught);
					}

					@Override
					public void onSuccess(ListLoadResult<TextApplication> result) {
						callback.onSuccess(result);
					}
					
				});
			}
		};

		final ListLoader<ListLoadResult<TextApplication>> loader = new BaseListLoader<ListLoadResult<TextApplication>>(proxy);
		loader.setRemoteSort(true);
		loader.setSortField("id_text_application");
		loader.setSortDir(SortDir.ASC);
				
		final ListStore<TextApplication> store = new ListStore<TextApplication>(loader);
		
		List<ColumnConfig> configs = new ArrayList<ColumnConfig>();

		ColumnConfig column = new ColumnConfig("id_text_application", "ID", 50);
		configs.add(column);

		column = new ColumnConfig("text_application", "Nome", 150);
		TextField<String> textField = new TextField<String>();
		textField.setAllowBlank(false);
		column.setEditor(new CellEditor(textField));
		configs.add(column);

		column = new ColumnConfig("code", "Código", 200);
		configs.add(column);

		final ColumnModel cm = new ColumnModel(configs);
	    
		grid = new EditorGrid<TextApplication>(store, cm);
		grid.disableTextSelection(false);
//		grid.getView().setForceFit(true);
		grid.getView().setEmptyText("Não há dados a exibir");
		grid.setBorders(true);
		grid.setStripeRows(true);
		grid.setColumnLines(true);
		grid.setAutoExpandMax(1920);
		grid.setAutoExpandColumn("code");		
		Tools.disallowHideColumns(grid);		
				
		grid.setSelectionModel(new GridSelectionModel<TextApplication>());  
		grid.getSelectionModel().addSelectionChangedListener(new SelectionChangedListener<TextApplication>() {			
			@Override
			public void selectionChanged(SelectionChangedEvent<TextApplication> se) {
				checkButtons();
			}
		});

		grid.addListener(Events.CellDoubleClick, new Listener<GridEvent<TextApplication>>() {
			@Override
			public void handleEvent(final GridEvent<TextApplication> be) {
				if (newTextApplication != null) {
					if (be.getRowIndex() != store.indexOf(newTextApplication)) {
						return;
					}					
				}
				
				String column = cm.getColumnId(be.getColIndex());
				if (column.equals("code")) {
					final CodeDialog d = new CodeDialog("Código da aplicação", be.getModel().getCode());					
					d.getButtonById(Dialog.OK).addSelectionListener(new SelectionListener<ButtonEvent>() {
						@Override
						public void componentSelected(ButtonEvent ce) {
							Record r = store.getRecord(be.getModel());
							r.beginEdit();
							r.set("code", d.getValue());
							r.endEdit();
							checkButtons();
							btnSave.fireEvent(Events.Select);
						}
					});
					d.show();
				} 
			}			
		});
		
		grid.addListener(Events.BeforeEdit, new Listener<GridEvent<TextApplication>>() {
			@Override
			public void handleEvent(final GridEvent<TextApplication> be) {
				if (newTextApplication != null) {
					if (be.getRowIndex() != store.indexOf(newTextApplication)) {
						be.setCancelled(true);
						return;
					}					
				}				
			}
		});
		grid.addListener(Events.AfterEdit, new Listener<GridEvent<TextApplication>>() {
			@Override
			public void handleEvent(final GridEvent<TextApplication> be) {
				checkButtons();
			}
		});
		
		btnReset = new Button("Cancelar", new SelectionListener<ButtonEvent>() {  
			@Override  
			public void componentSelected(ButtonEvent ce) {  
				store.rejectChanges();
				if (newTextApplication != null) {
					store.remove(newTextApplication);
					newTextApplication = null;				
				}
				checkButtons();
			}  
		});
		btnSave = new Button("Salvar", new SelectionListener<ButtonEvent>() {  
			@Override  
			public void componentSelected(final ButtonEvent ce) {
				ce.getButton().setEnabled(false);
				if (newTextApplication == null) {
					List<RecordChange> changes = new ArrayList<RecordChange>();
					for (Record r : store.getModifiedRecords()) {
						for (String key : r.getChanges().keySet()) {
							changes.add(new RecordChange((Integer) r.getModel().get("id_text_application"), key, r.getModel().get(key)));
						}
					}
					Multitone.svc.updateTextApplications(changes, new AsyncCallback<Void>() {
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
					Multitone.svc.createTextApplication(newTextApplication, new AsyncCallback<Integer>() {

						@Override
						public void onFailure(Throwable caught) {
							Tools.handleException("Falha ao criar aplicação de texto", caught);
							ce.getButton().setEnabled(true);							
						}

						@Override
						public void onSuccess(Integer result) {
							ce.getButton().setEnabled(true);							
							newTextApplication.setTextApplicationId(result);
							newTextApplication = null;
							store.commitChanges();
							checkButtons();
						}
					});
				}
			}  
		});

		btnAddnew = new Button("Novo", new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(ButtonEvent ce) {
				newTextApplication = new TextApplication();				
				store.insert(newTextApplication, 0);
				grid.stopEditing(true);
				grid.startEditing(store.indexOf(newTextApplication), 1);
				checkButtons();
			}				
		});
		
		btnDelete = new Button("Excluir", new SelectionListener<ButtonEvent>() {			
			@Override
			public void componentSelected(ButtonEvent ce) {			
				MessageBox.confirm("Excluir aplicação de texto", "Confirma a exclusão da aplicação de texto selecionada?", new Listener<MessageBoxEvent>() {
					@Override
					public void handleEvent(MessageBoxEvent be) {
						if (!be.getButtonClicked().getItemId().equals("yes")) {
							btnDelete.setEnabled(true);
							return;
						}
						
						final int id = grid.getSelectionModel().getSelectedItem().getTextApplicationId();
						Multitone.svc.deleteTextApplication(id, new AsyncCallback<Void>() {

							@Override
							public void onFailure(Throwable caught) {
								Tools.handleException("Erro ao excluir aplicação", caught);
								btnDelete.setEnabled(true);
							}

							@Override
							public void onSuccess(Void result) {
								grid.getStore().remove(store.findModel("id_text_application", id));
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
		cp.setHeaderVisible(false);
		cp.setButtonAlign(HorizontalAlignment.CENTER);
		cp.setLayout(new FitLayout());

		cp.add(grid);
		
		ToolBar bar = new ToolBar();
		bar.setAlignment(HorizontalAlignment.CENTER);
		bar.add(btnSave);  
		bar.add(btnReset);  
		bar.add(btnAddnew);
		bar.add(btnDelete);
		cp.setBottomComponent(bar);
		
		loader.load();				
				
		return cp;
	}
	
	private void checkButtons() {
		boolean changesPending = grid.getStore().getModifiedRecords().size() > 0;
		if (changesPending || newTextApplication != null) {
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
			TextApplication selected = grid.getSelectionModel().getSelectedItem();
			btnDelete.setEnabled(selected != null);
			Tools.setGridColumnEnabled(grid, true);
		}	
	}
	
}