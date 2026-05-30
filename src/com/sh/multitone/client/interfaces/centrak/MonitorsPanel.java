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
import com.extjs.gxt.ui.client.widget.form.CheckBox;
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
import com.sh.multitone.shared.CentrakMonitor;
import com.sh.multitone.shared.CentrakMonitor.MonitorTypes;
import com.sh.multitone.shared.ExportSettings.ExportTypes;
import com.sh.multitone.shared.KeyValueModel;
import com.sh.multitone.shared.RecordChange;
import com.sh.multitone.shared.User.UserRights;

public class MonitorsPanel extends ContentPanel {
	public EditorGrid<CentrakMonitor> grid;

	private Button btnReset;
	private Button btnSave;
	private Button btnDelete;
	private Button btnAddnew;
	private Button btnPrint;
	private Button btnExport;
	private Button btnRefresh;

	private CentrakMonitor newCentrakMonitor = null;
	
	public MonitorsPanel() {				
		RpcProxy<ListLoadResult<CentrakMonitor>> proxy = new RpcProxy<ListLoadResult<CentrakMonitor>>() {
			@Override
			public void load(Object loadConfig, final AsyncCallback<ListLoadResult<CentrakMonitor>> callback) {
				Multitone.svc.getCentrakMonitors((ListLoadConfig) loadConfig, new AsyncCallback<ListLoadResult<CentrakMonitor>>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Monitores", caught);
						callback.onFailure(caught);
					}

					@Override
					public void onSuccess(ListLoadResult<CentrakMonitor> result) {
						callback.onSuccess(result);
						btnPrint.setEnabled(!result.getData().isEmpty());
						btnExport.setEnabled(!result.getData().isEmpty());
						btnRefresh.setEnabled(true);
					}

				});
			}
		};

		final ListLoader<ListLoadResult<CentrakMonitor>> loader = new BaseListLoader<ListLoadResult<CentrakMonitor>>(proxy);
		loader.setRemoteSort(false);
		loader.setSortField("id_centrak_monitor");
		loader.setSortDir(SortDir.ASC);

		final ListStore<CentrakMonitor> store = new ListStore<CentrakMonitor>(loader);

		List<ColumnConfig> configs = new ArrayList<ColumnConfig>();		

		ColumnConfig column = new ColumnConfig("id_centrak_monitor", "ID", 50);
		configs.add(column);

		column = new ColumnConfig("centrak_monitor", "Nome", 200);
		TextField<String> textField = new TextField<String>();
		textField.setAllowBlank(false);
		column.setEditor(new CellEditor(textField));
		configs.add(column);

		final ListStore<KeyValueModel> monitorTypeStore = new ListStore<KeyValueModel>();
		for (MonitorTypes t : MonitorTypes.values()) {
			monitorTypeStore.add(new KeyValueModel(t.id, t.desc));
		}		
		column = Tools.createComboEditorColumn("id_centrak_monitor_type", "Tipo", 120, false, monitorTypeStore);
		column.setRenderer(new GridCellRenderer<CentrakMonitor>() {
			@Override
			public Object render(CentrakMonitor model, String property, ColumnData config, int rowIndex, int colIndex, ListStore<CentrakMonitor> store, Grid<CentrakMonitor> grid) {
				Integer id = model.get("id_centrak_monitor_type");
				if (id == null) return "";

				KeyValueModel m = monitorTypeStore.findModel("id", id);
				if (m == null) return null;
				return m.getValue();
			}
		});					
		configs.add(column);
				
		column = new CheckColumnConfig("out_of_range", "Alarme tag fora de área", 80);
		column.setAlignment(HorizontalAlignment.CENTER);
		column.setEditor(new CellEditor(new CheckBox()));
		configs.add(column);
		
		column = new ColumnConfig("monitor", "Monitor #", 100);
		NumberField numberField = Tools.createNumericField(null, null, false, 1, 9999999);
		column.setEditor(new CellEditor(numberField));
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
		column.setRenderer(new GridCellRenderer<ModelData>() {
			@Override
			public Object render(ModelData model, String property,
					ColumnData config, int rowIndex, int colIndex,
					ListStore<ModelData> store, Grid<ModelData> grid) {
				Long time = model.get("last_read");
				return Tools.getDateTime(time);
			}
		});
		configs.add(column);
		
		ColumnModel cm = new ColumnModel(configs);

		grid = new EditorGrid<CentrakMonitor>(store, cm);
		grid.disableTextSelection(false);
		grid.getView().setForceFit(true);
		grid.getView().setEmptyText("Não há dados a exibir");
		grid.setBorders(true);
		grid.setStripeRows(true);
		grid.setColumnLines(true);
		grid.setAutoExpandColumn("centrak_monitor");		
		Tools.disallowHideColumns(grid);		

		grid.setSelectionModel(new GridSelectionModel<CentrakMonitor>());  
		grid.getSelectionModel().addSelectionChangedListener(new SelectionChangedListener<CentrakMonitor>() {			
			@Override
			public void selectionChanged(SelectionChangedEvent<CentrakMonitor> se) {
				checkButtons();
			}
		});

		grid.addListener(Events.BeforeEdit, new Listener<GridEvent<CentrakMonitor>>() {
			@Override
			public void handleEvent(final GridEvent<CentrakMonitor> be) {
				if (Multitone.user.getUserRights() != UserRights.ADMIN) {
					be.setCancelled(true);
				} else if (newCentrakMonitor != null) {
					if (be.getRowIndex() != store.indexOf(newCentrakMonitor)) {
						be.setCancelled(true);
						return;
					} 
				}
			}
		});
		grid.addListener(Events.AfterEdit, new Listener<GridEvent<CentrakMonitor>>() {
			@Override
			public void handleEvent(final GridEvent<CentrakMonitor> be) {
				checkButtons();
			}
		});

		btnReset = new Button("Cancelar", new SelectionListener<ButtonEvent>() {  
			@Override  
			public void componentSelected(ButtonEvent ce) {  
				store.rejectChanges();
				if (newCentrakMonitor != null) {
					store.remove(newCentrakMonitor);
					newCentrakMonitor = null;				
				}
				checkButtons();
			}  
		});
		btnSave = new Button("Salvar", new SelectionListener<ButtonEvent>() {  
			@Override  
			public void componentSelected(final ButtonEvent ce) {
				ce.getButton().setEnabled(false);
				if (newCentrakMonitor == null) {
					List<RecordChange> changes = new ArrayList<RecordChange>();
					for (Record r : store.getModifiedRecords())
						for (String key : r.getChanges().keySet())
							changes.add(new RecordChange((Integer) r.getModel().get("id_centrak_monitor"), key, r.getModel().get(key)));

					Multitone.svc.updateCentrakMonitors(changes, new AsyncCallback<Void>() {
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
					Multitone.svc.createCentrakMonitor(newCentrakMonitor, new AsyncCallback<Integer>() {
						@Override
						public void onFailure(Throwable caught) {
							Tools.handleException("Falha ao criar monitor", caught);
							ce.getButton().setEnabled(true);							
						}

						@Override
						public void onSuccess(Integer result) {
							ce.getButton().setEnabled(true);
							newCentrakMonitor.setCentrakMonitorId(result);
							store.commitChanges();
							grid.getSelectionModel().deselectAll();
							grid.getSelectionModel().select(false, newCentrakMonitor);
							newCentrakMonitor = null;
							checkButtons();
						}
					});
				}
			}  
		});

		btnAddnew = new Button("Novo", new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(ButtonEvent ce) {
				newCentrakMonitor = new CentrakMonitor();
				store.insert(newCentrakMonitor, 0);
				grid.stopEditing(true);
				grid.startEditing(store.indexOf(newCentrakMonitor), 1);
				checkButtons();
			}				
		});

		btnDelete = new Button("Excluir", new SelectionListener<ButtonEvent>() {			
			@Override
			public void componentSelected(ButtonEvent ce) {			
				MessageBox.confirm("Excluir monitor", "Confirma a exclusão do monitor selecionado?", new Listener<MessageBoxEvent>() {
					@Override
					public void handleEvent(MessageBoxEvent be) {
						if (!be.getButtonClicked().getItemId().equals("yes")) {
							btnDelete.setEnabled(true);
							return;
						}

						final int id = grid.getSelectionModel().getSelectedItem().getCentrakMonitorId();
						Multitone.svc.deleteCentrakMonitor(id, new AsyncCallback<Void>() {

							@Override
							public void onFailure(Throwable caught) {
								Tools.handleException("Erro ao excluir monitor", caught);
								btnDelete.setEnabled(true);
							}

							@Override
							public void onSuccess(Void result) {
								grid.getStore().remove(store.findModel("id_centrak_monitor", id));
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
		if (changesPending || newCentrakMonitor != null) {			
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
			CentrakMonitor selected = grid.getSelectionModel().getSelectedItem();
			if (selected == null)
				btnDelete.setEnabled(false);
			else
				btnDelete.setEnabled(true);
			Tools.setGridColumnEnabled(grid, true);
			btnPrint.setEnabled(false);
			btnRefresh.setEnabled(true);
		}	
	}
}
