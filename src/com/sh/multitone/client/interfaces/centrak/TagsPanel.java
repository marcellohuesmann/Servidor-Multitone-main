package com.sh.multitone.client.interfaces.centrak;

import java.util.ArrayList;
import java.util.List;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.Style.SortDir;
import com.extjs.gxt.ui.client.data.BaseListLoader;
import com.extjs.gxt.ui.client.data.ListLoadConfig;
import com.extjs.gxt.ui.client.data.ListLoadResult;
import com.extjs.gxt.ui.client.data.ListLoader;
import com.extjs.gxt.ui.client.data.ModelData;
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
import com.extjs.gxt.ui.client.widget.MessageBox;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.form.NumberField;
import com.extjs.gxt.ui.client.widget.form.TextField;
import com.extjs.gxt.ui.client.widget.grid.CellEditor;
import com.extjs.gxt.ui.client.widget.grid.CheckColumnConfig;
import com.extjs.gxt.ui.client.widget.grid.ColumnConfig;
import com.extjs.gxt.ui.client.widget.grid.ColumnData;
import com.extjs.gxt.ui.client.widget.grid.ColumnModel;
import com.extjs.gxt.ui.client.widget.grid.EditorGrid;
import com.extjs.gxt.ui.client.widget.grid.Grid;
import com.extjs.gxt.ui.client.widget.grid.GridCellRenderer;
import com.extjs.gxt.ui.client.widget.grid.GridSelectionModel;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.extjs.gxt.ui.client.widget.toolbar.ToolBar;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.CentrakTag.TagTypes;
import com.sh.multitone.shared.CentrakTagControl;
import com.sh.multitone.shared.ExportSettings.ExportTypes;
import com.sh.multitone.shared.KeyValueModel;
import com.sh.multitone.shared.RecordChange;
import com.sh.multitone.shared.User.UserRights;

public class TagsPanel extends ContentPanel {
	public EditorGrid<CentrakTagControl> grid;

	private Button btnReset;
	private Button btnSave;
	private Button btnDelete;
	private Button btnAddnew;
	private Button btnPrint;
	private Button btnExport;
	private Button btnRefresh;
	
	private CentrakTagControl newTc = null;
	
	public TagsPanel() {				
		RpcProxy<ListLoadResult<CentrakTagControl>> proxy = new RpcProxy<ListLoadResult<CentrakTagControl>>() {
			@Override
			public void load(Object loadConfig, final AsyncCallback<ListLoadResult<CentrakTagControl>> callback) {
				Multitone.svc.getCentrakTagControl((ListLoadConfig) loadConfig, new AsyncCallback<ListLoadResult<CentrakTagControl>>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Controle de tags", caught);
						callback.onFailure(caught);
					}

					@Override
					public void onSuccess(ListLoadResult<CentrakTagControl> result) {
						callback.onSuccess(result);
						btnPrint.setEnabled(!result.getData().isEmpty());
						btnExport.setEnabled(!result.getData().isEmpty());
						btnRefresh.setEnabled(true);
					}

				});
			}
		};

		final ListLoader<ListLoadResult<CentrakTagControl>> loader = new BaseListLoader<ListLoadResult<CentrakTagControl>>(proxy);
		loader.setRemoteSort(false);
		loader.setSortField("id_centrak_tag_control");
		loader.setSortDir(SortDir.ASC);

		final ListStore<CentrakTagControl> store = new ListStore<CentrakTagControl>(loader);

		final ListStore<KeyValueModel> tagTypeStore = new ListStore<KeyValueModel>();
		for (TagTypes t : TagTypes.values()) {
			tagTypeStore.add(new KeyValueModel(t.id, t.desc));
		}		
		final GridCellRenderer<CentrakTagControl> renderer = new GridCellRenderer<CentrakTagControl>() {
			@Override
			public Object render(CentrakTagControl model, String property, ColumnData config, int rowIndex, int colIndex, ListStore<CentrakTagControl> store, Grid<CentrakTagControl> grid) {
				if (property.equals("id_centrak_tag_type")) {
					Integer id = model.get("id_centrak_tag_type");
					if (id == null) return "";
	
					KeyValueModel m = tagTypeStore.findModel("id", id);
					if (m == null) return null;
					return m.getValue();
				} else if (property.equals("last_read") || property.equals("created") || property.equals("checkin")) {
					Long time = model.get(property);
					return Tools.getDateTime(time);
				}
				return null;
			}
		};
		
		List<ColumnConfig> configs = new ArrayList<ColumnConfig>();		

		ColumnConfig column = new ColumnConfig("id_centrak_tag_control", "ID", 50);
		configs.add(column);

		column = Tools.createComboEditorColumn("id_centrak_tag_type", "Tipo", 120, false, tagTypeStore);
		column.setRenderer(renderer);					
		configs.add(column);
						
		column = new ColumnConfig("created", "Data cadastro", 120);
		column.setRenderer(renderer);
		configs.add(column);

		column = new ColumnConfig("tag", "Tag #", 100);
		NumberField numberField = Tools.createNumericField(null, null, false, 1, 9999999);
		column.setEditor(new CellEditor(numberField));
		configs.add(column);

		column = new ColumnConfig("remarks", "Observações", 150);
		TextField<String> textField = new TextField<String>();
		column.setEditor(new CellEditor(textField));
		configs.add(column);
		
		column = new ColumnConfig("checkin", "Data checkin", 120);
		column.setRenderer(renderer);
		configs.add(column);

		column = new ColumnConfig("association", "Associação", 120);
		configs.add(column);

		column = new CheckColumnConfig("lbi", "Bateria baixa", 80) {
			@Override
			protected String getCheckState(ModelData model, String property, int rowIndex, int colIndex) {
				Boolean v = model.get(property);
				if (v == null) {
					return "-disabled";
				} else if (true == v) {
					return "-on";
				} else {
					return "";
				}
			}			
		};
		column.setAlignment(HorizontalAlignment.CENTER);
		configs.add(column);
		
		column = new ColumnConfig("last_read", "Última leitura", 120);
		column.setRenderer(renderer);
		configs.add(column);
		
		column = new ColumnConfig("monitor", "Monitor #", 120);
		configs.add(column);

		column = new ColumnConfig("location", "Localidade", 120);
		configs.add(column);


		ColumnModel cm = new ColumnModel(configs);

		grid = new EditorGrid<CentrakTagControl>(store, cm);
		grid.disableTextSelection(false);
		grid.getView().setForceFit(true);
		grid.getView().setEmptyText("Não há dados a exibir");
		grid.setBorders(true);
		grid.setStripeRows(true);
		grid.setColumnLines(true);
		grid.setAutoExpandColumn("remarks");		
		Tools.disallowHideColumns(grid);		

		grid.setSelectionModel(new GridSelectionModel<CentrakTagControl>());  
		grid.getSelectionModel().addSelectionChangedListener(new SelectionChangedListener<CentrakTagControl>() {			
			@Override
			public void selectionChanged(SelectionChangedEvent<CentrakTagControl> se) {
				checkButtons();
			}
		});

		grid.addListener(Events.BeforeEdit, new Listener<GridEvent<CentrakTagControl>>() {
			@Override
			public void handleEvent(final GridEvent<CentrakTagControl> be) {
				if (Multitone.user.getUserRights() != UserRights.ADMIN) {
					be.setCancelled(true);
				} else if (newTc != null) {
					if (be.getRowIndex() != store.indexOf(newTc)) {
						be.setCancelled(true);
						return;
					} 
				}
			}
		});
		grid.addListener(Events.AfterEdit, new Listener<GridEvent<CentrakTagControl>>() {
			@Override
			public void handleEvent(final GridEvent<CentrakTagControl> be) {
				checkButtons();
			}
		});

		btnReset = new Button("Cancelar", new SelectionListener<ButtonEvent>() {  
			@Override  
			public void componentSelected(ButtonEvent ce) {  
				store.rejectChanges();
				if (newTc != null) {
					store.remove(newTc);
					newTc = null;				
				}
				checkButtons();
			}  
		});
		btnSave = new Button("Salvar", new SelectionListener<ButtonEvent>() {  
			@Override  
			public void componentSelected(final ButtonEvent ce) {
				ce.getButton().setEnabled(false);
				if (newTc == null) {
					List<RecordChange> changes = new ArrayList<RecordChange>();
					for (Record r : store.getModifiedRecords())
						for (String key : r.getChanges().keySet())
							changes.add(new RecordChange((Integer) r.getModel().get("id_centrak_tag_control"), key, r.getModel().get(key)));

					Multitone.svc.updateCentrakTagControl(changes, new AsyncCallback<Void>() {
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
					Multitone.svc.createCentrakTagControl(newTc, new AsyncCallback<CentrakTagControl>() {
						@Override
						public void onFailure(Throwable caught) {
							Tools.handleException("Falha ao criar controle de tag", caught);
							ce.getButton().setEnabled(true);							
						}

						@Override
						public void onSuccess(CentrakTagControl result) {
							ce.getButton().setEnabled(true);
							newTc.setCentrakTagControlId(result.getCentrakTagControlId());
							newTc.setCreated(result.getCreated());
							store.commitChanges();
							grid.getSelectionModel().deselectAll();
							grid.getSelectionModel().select(false, newTc);
							newTc = null;
							checkButtons();
						}
					});
				}
			}  
		});

		btnAddnew = new Button("Novo", new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(ButtonEvent ce) {
				newTc = new CentrakTagControl();
				store.insert(newTc, 0);
				grid.stopEditing(true);
				grid.startEditing(store.indexOf(newTc), 1);
				checkButtons();
			}				
		});

		btnDelete = new Button("Excluir", new SelectionListener<ButtonEvent>() {			
			@Override
			public void componentSelected(ButtonEvent ce) {			
				MessageBox.confirm("Excluir controle de tag", "Confirma a exclusão do controle de tag selecionado?", new Listener<MessageBoxEvent>() {
					@Override
					public void handleEvent(MessageBoxEvent be) {
						if (!be.getButtonClicked().getItemId().equals("yes")) {
							btnDelete.setEnabled(true);
							return;
						}

						final int id = grid.getSelectionModel().getSelectedItem().getCentrakTagControlId();
						Multitone.svc.deleteCentrakTagControl(id, new AsyncCallback<Void>() {

							@Override
							public void onFailure(Throwable caught) {
								Tools.handleException("Erro ao excluir controle de tag", caught);
								btnDelete.setEnabled(true);
							}

							@Override
							public void onSuccess(Void result) {
								grid.getStore().remove(store.findModel("id_centrak_tag_control", id));
								btnDelete.setEnabled(true);
								checkButtons();
							}
						});
					}
				});
			}
		});

		btnRefresh = new Button("Atualizar", new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(ButtonEvent ce) {
				btnRefresh.setEnabled(false);
				loader.load();
			}
		});
		
		btnPrint = new Button("Gerar PDF"); 
		Tools.setupPrintButton(btnPrint, store, ExportTypes.EVENT_TYPES);
		btnExport = new Button("Exportar"); 
		Tools.setupExportButton(btnExport, store, ExportTypes.EVENT_TYPES);

		btnSave.setEnabled(false);
		btnReset.setEnabled(false);
		btnDelete.setEnabled(false);
		btnPrint.setEnabled(false);
		btnExport.setEnabled(false);;
		btnRefresh.setEnabled(false);
		
		setBodyBorder(true);
		setFrame(true);
		setHeaderVisible(false);
		setButtonAlign(HorizontalAlignment.CENTER);
		setLayout(new FitLayout());

		add(grid);

		ToolBar bar = new ToolBar();
		bar.setAlignment(HorizontalAlignment.CENTER);
		bar.add(btnRefresh);
		if (Multitone.user.getUserRights() == UserRights.ADMIN) {
			bar.add(btnSave);  
			bar.add(btnReset);  
			bar.add(btnAddnew);
			bar.add(btnDelete);			
		}		
//		bar.add(btnPrint);
//		bar.add(btnExport);

		setBottomComponent(bar);
		
		loader.load();
	}

	private void checkButtons() {
		boolean changesPending = grid.getStore().getModifiedRecords().size() > 0;
		if (changesPending || newTc != null) {			
			btnReset.setEnabled(true);
			btnSave.setEnabled(true);
			btnAddnew.setEnabled(false);
			btnDelete.setEnabled(false);
			btnPrint.setEnabled(false);
			btnRefresh.setEnabled(false);
			Tools.setGridColumnEnabled(grid, false);
		}
		else {
			btnReset.setEnabled(false);
			btnSave.setEnabled(false);
			btnAddnew.setEnabled(true);
			CentrakTagControl selected = grid.getSelectionModel().getSelectedItem();
			if (selected == null)
				btnDelete.setEnabled(false);
			else
				btnDelete.setEnabled(true);
			Tools.setGridColumnEnabled(grid, true);
			btnPrint.setEnabled(true);
			btnRefresh.setEnabled(true);
		}	
	}
}
