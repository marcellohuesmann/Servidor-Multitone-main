package com.sh.multitone.client.interfaces.spectralink;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.Style.SortDir;
import com.extjs.gxt.ui.client.data.BaseListLoader;
import com.extjs.gxt.ui.client.data.BaseModel;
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
import com.google.gwt.user.client.Command;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.CodeDialog;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.KeyValueModel;
import com.sh.multitone.shared.RecordChange;
import com.sh.multitone.shared.TextCall;

public class TextCallsGrid extends Composite {
	private EditorGrid<TextCall> grid;

	private Button btnReset;
	private Button btnSave;
	private Button btnDelete;
	private Button btnAddnew;
	
	private TextCall newTextCall = null;
	private Command loadApplications;
	
	public TextCallsGrid() {				
		initComponent(createGrid());
	}

	private ContentPanel createGrid() {
		RpcProxy<ListLoadResult<TextCall>> proxy = new RpcProxy<ListLoadResult<TextCall>>() {
			@Override
			public void load(Object loadConfig, final AsyncCallback<ListLoadResult<TextCall>> callback) {
				Multitone.svc.getTextCalls((ListLoadConfig) loadConfig, new AsyncCallback<ListLoadResult<TextCall>>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Chamadas de texto", caught);
						callback.onFailure(caught);
					}

					@Override
					public void onSuccess(ListLoadResult<TextCall> result) {
						callback.onSuccess(result);
					}
					
				});
			}
		};

		final ListLoader<ListLoadResult<TextCall>> loader = new BaseListLoader<ListLoadResult<TextCall>>(proxy);
		loader.setRemoteSort(true);
		loader.setSortField("id_text_call");
		loader.setSortDir(SortDir.ASC);
				
		final ListStore<TextCall> store = new ListStore<TextCall>(loader);
		
		List<ColumnConfig> configs = new ArrayList<ColumnConfig>();

		ColumnConfig column = new ColumnConfig("id_text_call", "ID", 50);
		configs.add(column);

		final ListStore<KeyValueModel> applicationsStore = new ListStore<KeyValueModel>();
		column = Tools.createComboEditorColumn("id_text_application", "Aplicação", 150, false, applicationsStore);
		configs.add(column);
		column = new ColumnConfig("text_call", "Descrição", 200);
		TextField<String> textField = new TextField<String>();
		textField.setAllowBlank(false);
		column.setEditor(new CellEditor(textField));
		configs.add(column);

		column = new ColumnConfig("destination", "Destino MSF", 80);
		textField = new TextField<String>();
		textField.setAllowBlank(false);
		textField.setRegex("\\d{1,4}");
		textField.setAutoValidate(true);
		textField.getMessages().setRegexText("De 1 a 4 dígitos");
		column.setEditor(new CellEditor(textField));
		configs.add(column);


		column = new ColumnConfig("arguments", "Parâmetros", 200);
		configs.add(column);

		final ColumnModel cm = new ColumnModel(configs);
	    
		grid = new EditorGrid<TextCall>(store, cm);
		grid.disableTextSelection(false);
//		grid.getView().setForceFit(true);
		grid.getView().setEmptyText("Não há dados a exibir");
		grid.setBorders(true);
		grid.setStripeRows(true);
		grid.setColumnLines(true);
		grid.setAutoExpandMax(1920);
		grid.setAutoExpandColumn("arguments");		
		Tools.disallowHideColumns(grid);		
				
		grid.setSelectionModel(new GridSelectionModel<TextCall>());  
		grid.getSelectionModel().addSelectionChangedListener(new SelectionChangedListener<TextCall>() {			
			@Override
			public void selectionChanged(SelectionChangedEvent<TextCall> se) {
				checkButtons();
			}
		});

		grid.addListener(Events.CellDoubleClick, new Listener<GridEvent<TextCall>>() {
			@Override
			public void handleEvent(final GridEvent<TextCall> be) {
				if (newTextCall != null) {
					if (be.getRowIndex() != store.indexOf(newTextCall)) {
						return;
					}					
				}
				
				String column = cm.getColumnId(be.getColIndex());
				if (column.equals("arguments")) {
					final CodeDialog d = new CodeDialog("Parâmetros da aplicação", be.getModel().getArguments());					
					d.getButtonById(Dialog.OK).addSelectionListener(new SelectionListener<ButtonEvent>() {
						@Override
						public void componentSelected(ButtonEvent ce) {
							Record r = store.getRecord(be.getModel());
							r.beginEdit();
							r.set("arguments", d.getValue());
							r.endEdit();
							checkButtons();
							btnSave.fireEvent(Events.Select);
						}
					});
					d.show();
				} 
			}			
		});
		
		grid.addListener(Events.BeforeEdit, new Listener<GridEvent<TextCall>>() {
			@Override
			public void handleEvent(final GridEvent<TextCall> be) {
				if (newTextCall != null) {
					if (be.getRowIndex() != store.indexOf(newTextCall)) {
						be.setCancelled(true);
						return;
					}					
				}				
			}
		});
		grid.addListener(Events.AfterEdit, new Listener<GridEvent<TextCall>>() {
			@Override
			public void handleEvent(final GridEvent<TextCall> be) {
				checkButtons();
			}
		});
		
		btnReset = new Button("Cancelar", new SelectionListener<ButtonEvent>() {  
			@Override  
			public void componentSelected(ButtonEvent ce) {  
				store.rejectChanges();
				if (newTextCall != null) {
					store.remove(newTextCall);
					newTextCall = null;				
				}
				checkButtons();
			}  
		});
		btnSave = new Button("Salvar", new SelectionListener<ButtonEvent>() {  
			@Override  
			public void componentSelected(final ButtonEvent ce) {
				ce.getButton().setEnabled(false);
				if (newTextCall == null) {
					List<RecordChange> changes = new ArrayList<RecordChange>();
					for (Record r : store.getModifiedRecords()) {
						for (String key : r.getChanges().keySet()) {
							changes.add(new RecordChange((Integer) r.getModel().get("id_text_call"), key, r.getModel().get(key)));
						}
					}
					Multitone.svc.updateTextCalls(changes, new AsyncCallback<Void>() {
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
					Multitone.svc.createTextCall(newTextCall, new AsyncCallback<Integer>() {

						@Override
						public void onFailure(Throwable caught) {
							Tools.handleException("Falha ao criar chamada de texto", caught);
							ce.getButton().setEnabled(true);							
						}

						@Override
						public void onSuccess(Integer result) {
							ce.getButton().setEnabled(true);							
							newTextCall.setTextCallId(result);
							newTextCall = null;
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
				newTextCall = new TextCall();				
				store.insert(newTextCall, 0);
				grid.stopEditing(true);
				grid.startEditing(store.indexOf(newTextCall), 1);
				checkButtons();
			}				
		});
		
		btnDelete = new Button("Excluir", new SelectionListener<ButtonEvent>() {			
			@Override
			public void componentSelected(ButtonEvent ce) {			
				MessageBox.confirm("Excluir chamada de texto", "Confirma a exclusão da chamada de texto selecionada?", new Listener<MessageBoxEvent>() {
					@Override
					public void handleEvent(MessageBoxEvent be) {
						if (!be.getButtonClicked().getItemId().equals("yes")) {
							btnDelete.setEnabled(true);
							return;
						}
						
						final int id = grid.getSelectionModel().getSelectedItem().getTextCallId();
						Multitone.svc.deleteTextCall(id, new AsyncCallback<Void>() {

							@Override
							public void onFailure(Throwable caught) {
								Tools.handleException("Erro ao excluir chamada de texto", caught);
								btnDelete.setEnabled(true);
							}

							@Override
							public void onSuccess(Void result) {
								grid.getStore().remove(store.findModel("id_text_call", id));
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
		
		
		loadApplications = new Command() {			
			@Override
			public void execute() {
				Multitone.svc.getSetupData(Arrays.asList("text_applications"), new AsyncCallback<Map<String,List<? extends BaseModel>>>() {

					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Chamadas de texto - dados de configuração", caught);				
					}

					@SuppressWarnings("unchecked")
					@Override
					public void onSuccess(Map<String, List<? extends BaseModel>> result) {
						applicationsStore.removeAll();
						applicationsStore.add((List<KeyValueModel>) result.get("text_applications"));
						loader.load();				
					}
				});				
			}
		};
				
		loadApplications.execute();
		
		return cp;

	}
	
	private void checkButtons() {
		boolean changesPending = grid.getStore().getModifiedRecords().size() > 0;
		if (changesPending || newTextCall != null) {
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
			TextCall selected = grid.getSelectionModel().getSelectedItem();
			btnDelete.setEnabled(selected != null);
			Tools.setGridColumnEnabled(grid, true);
		}	
	}
	
	public void reloadApplications() {
		loadApplications.execute();
	}
	
}