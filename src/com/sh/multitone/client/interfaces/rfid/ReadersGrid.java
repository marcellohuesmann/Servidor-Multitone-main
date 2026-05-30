package com.sh.multitone.client.interfaces.rfid;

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
import com.extjs.gxt.ui.client.event.EditorEvent;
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
import com.extjs.gxt.ui.client.widget.Label;
import com.extjs.gxt.ui.client.widget.MessageBox;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.form.ComboBox;
import com.extjs.gxt.ui.client.widget.form.ComboBox.TriggerAction;
import com.extjs.gxt.ui.client.widget.form.NumberField;
import com.extjs.gxt.ui.client.widget.form.NumberPropertyEditor;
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
import com.sh.multitone.shared.Reader;
import com.sh.multitone.shared.RecordChange;

public class ReadersGrid extends Composite {
	private EditorGrid<Reader> grid;

	private Button btnReset;
	private Button btnSave;
	private Button btnDelete;
	private Button btnAddnew;

	private Reader newReader = null;
	private ComboBox<KeyValueModel> cbo = new ComboBox<KeyValueModel>();

	public ReadersGrid() {
		initComponent(createGrid());
	}

	private ContentPanel createGrid() {

		RpcProxy<ListLoadResult<Reader>> proxy = new RpcProxy<ListLoadResult<Reader>>() {
			@Override
			public void load(Object loadConfig, final AsyncCallback<ListLoadResult<Reader>> callback) {
				Multitone.svc.getReaders((ListLoadConfig) loadConfig, cbo.getValue().getKey(), new AsyncCallback<ListLoadResult<Reader>>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Leitores", caught);
						callback.onFailure(caught);
					}

					@Override
					public void onSuccess(ListLoadResult<Reader> result) {
						callback.onSuccess(result);
					}

				});
			}
		};

		final ListLoader<ListLoadResult<Reader>> loader = new BaseListLoader<ListLoadResult<Reader>>(proxy);
		loader.setRemoteSort(true);
		loader.setSortField("id_reader");
		loader.setSortDir(SortDir.ASC);

		final ListStore<Reader> store = new ListStore<Reader>(loader);

		List<ColumnConfig> configs = new ArrayList<ColumnConfig>();

		ColumnConfig column = new ColumnConfig("id_reader", "ID", 50);
		configs.add(column);

		column = new ColumnConfig("reader", "Leitor", 200);
		TextField<String> textField = new TextField<String>();
		textField.setAllowBlank(false);
		column.setEditor(new CellEditor(textField));
		configs.add(column);

		column = new ColumnConfig("address", "Endereço", 150);
		NumberField numberField = new NumberField();
		numberField.setPropertyEditor(new NumberPropertyEditor(Integer.class));
		numberField.setMinValue(101);
		numberField.setMaxValue(255);
		numberField.getMessages().setMinText("O valor mínimo para o campo é 101");
		numberField.getMessages().setMaxText("O valor máximo para o campo é 255");
		numberField.setAutoValidate(true);
		numberField.setAllowBlank(false);
		column.setEditor(new CellEditor(numberField));
		configs.add(column);
		
		if (Multitone.session.isRaulandRtls()) {
			column = new ColumnConfig("rauland", "Rauland", 100);
			textField = new TextField<String>();
			textField.setAllowBlank(true);
			column.setEditor(new CellEditor(textField));
			configs.add(column);
		}
		
		for (ColumnConfig c : configs) {
			CellEditor editor = c.getEditor();
			if (editor == null)
				continue;
			editor.addListener(Events.CancelEdit, new Listener<EditorEvent>() {
				@Override
				public void handleEvent(EditorEvent be) {
					checkButtons();
				}
			});
		}
		
		ColumnModel cm = new ColumnModel(configs);

		grid = new EditorGrid<Reader>(store, cm);
		grid.disableTextSelection(false);
		grid.getView().setForceFit(true);
		grid.getView().setEmptyText("Selecione uma interface");
		grid.setBorders(true);
		grid.setStripeRows(true);
		grid.setColumnLines(true);
		grid.setAutoExpandColumn("reader");		
		Tools.disallowHideColumns(grid);		

		grid.setSelectionModel(new GridSelectionModel<Reader>());  
		grid.getSelectionModel().addSelectionChangedListener(new SelectionChangedListener<Reader>() {			
			@Override
			public void selectionChanged(SelectionChangedEvent<Reader> se) {
				checkButtons();
			}
		});

		grid.addListener(Events.BeforeEdit, new Listener<GridEvent<Reader>>() {
			@Override
			public void handleEvent(final GridEvent<Reader> be) {
				if (newReader != null) {
					if (be.getRowIndex() != store.indexOf(newReader)) {
						be.setCancelled(true);
						return;
					}					
				}
			}
		});
		grid.addListener(Events.AfterEdit, new Listener<GridEvent<Reader>>() {
			@Override
			public void handleEvent(final GridEvent<Reader> be) {
				checkButtons();
			}
		});

		btnReset = new Button("Cancelar", new SelectionListener<ButtonEvent>() {  
			@Override  
			public void componentSelected(ButtonEvent ce) {  
				store.rejectChanges();
				if (newReader != null) {
					store.remove(newReader);
					newReader = null;				
				}
				checkButtons();
			}  
		});
		btnSave = new Button("Salvar", new SelectionListener<ButtonEvent>() {  
			@Override  
			public void componentSelected(final ButtonEvent ce) {
				ce.getButton().setEnabled(false);
				if (newReader == null) {
					List<RecordChange> changes = new ArrayList<RecordChange>();
					for (Record r : store.getModifiedRecords())
						for (String key : r.getChanges().keySet())
							changes.add(new RecordChange((Integer) r.getModel().get("id_reader"), key, r.getModel().get(key)));

					Multitone.svc.updateReaders(changes, new AsyncCallback<Void>() {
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
					Multitone.svc.createReader(newReader, new AsyncCallback<Integer>() {

						@Override
						public void onFailure(Throwable caught) {
							Tools.handleException("Falha ao criar leitor", caught);
							ce.getButton().setEnabled(true);							
						}

						@Override
						public void onSuccess(Integer result) {
							ce.getButton().setEnabled(true);
							newReader.setIdReader(result);
							store.commitChanges();
							newReader = null;
							checkButtons();
						}
					});
				}
			}  
		});

		btnAddnew = new Button("Novo", new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(ButtonEvent ce) {
				newReader = new Reader();
				newReader.setIdInterface(cbo.getValue().getKey());
				store.insert(newReader, 0);
				grid.stopEditing(true);
				grid.startEditing(store.indexOf(newReader), 1);
				checkButtons();
			}				
		});

		btnDelete = new Button("Excluir", new SelectionListener<ButtonEvent>() {			
			@Override
			public void componentSelected(ButtonEvent ce) {			
				MessageBox.confirm("Excluir leitor", "Confirma a exclusão do leitor selecionado?",
						new Listener<MessageBoxEvent>() {
					@Override
					public void handleEvent(MessageBoxEvent be) {
						if (!be.getButtonClicked().getItemId().equals("yes")) {
							btnDelete.setEnabled(true);
							return;
						}

						final int id = grid.getSelectionModel().getSelectedItem().getIdReader();
						Multitone.svc.deleteReader(id, new AsyncCallback<Void>() {
							@Override
							public void onFailure(Throwable caught) {
								Tools.handleException("Erro ao excluir leitor", caught);
								btnDelete.setEnabled(true);
							}

							@Override
							public void onSuccess(Void result) {
								grid.getStore().remove(store.findModel("id_reader", id));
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
		btnAddnew.setEnabled(false);
		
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
		
		ToolBar top = new ToolBar();
		top.setAlignment(HorizontalAlignment.CENTER);
		top.add(new Label("Interface:"));
		final ListStore<KeyValueModel> interfaces = new ListStore<KeyValueModel>();
		cbo.setAllowBlank(true);
		cbo.setEditable(false);
		cbo.setTriggerAction(TriggerAction.ALL);
		cbo.setDisplayField("value");
		cbo.setStore(interfaces);
		cbo.setEmptyText("Selecione");
		cbo.addSelectionChangedListener(new SelectionChangedListener<KeyValueModel>() {
			@Override
			public void selectionChanged(SelectionChangedEvent<KeyValueModel> se) {
				loader.load();
				checkButtons();
				grid.getView().setEmptyText("Não há dados a exibir");
			}
		});
		top.add(cbo);
		cp.setTopComponent(top);
		
		Multitone.svc.getSetupData(Arrays.asList("reader_interfaces"), new AsyncCallback<Map<String, List<? extends BaseModel>>>() {
			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Leitores - dados de configuração", caught);
			}

			@SuppressWarnings("unchecked")
			@Override
			public void onSuccess(Map<String, List<? extends BaseModel>> result) {
				interfaces.add((List<? extends KeyValueModel>) result.get("reader_interfaces"));
				if (interfaces.getCount() == 0) return;
				cbo.setValue(interfaces.getModels().get(0));
			}
		});
		return cp;
	}

	private void checkButtons() {
		boolean changesPending = grid.getStore().getModifiedRecords().size() > 0;
		if (changesPending || newReader != null) {
			btnReset.setEnabled(true);
			btnSave.setEnabled(true);
			btnAddnew.setEnabled(false);
			btnDelete.setEnabled(false);
			Tools.setGridColumnEnabled(grid, false);
		}
		else {
			btnReset.setEnabled(false);
			btnSave.setEnabled(false);
			btnAddnew.setEnabled(cbo.getValue().getKey() != null);
			Reader selected = grid.getSelectionModel().getSelectedItem();
			btnDelete.setEnabled(selected != null);
			Tools.setGridColumnEnabled(grid, true);
		}	
	}
}