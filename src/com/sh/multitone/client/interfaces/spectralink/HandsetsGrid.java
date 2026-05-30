package com.sh.multitone.client.interfaces.spectralink;

import java.util.ArrayList;
import java.util.List;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.Style.SortDir;
import com.extjs.gxt.ui.client.data.BaseFilterPagingLoadConfig;
import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.data.BasePagingLoadConfig;
import com.extjs.gxt.ui.client.data.BasePagingLoader;
import com.extjs.gxt.ui.client.data.FilterPagingLoadConfig;
import com.extjs.gxt.ui.client.data.ListLoadResult;
import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.data.PagingLoadResult;
import com.extjs.gxt.ui.client.data.PagingLoader;
import com.extjs.gxt.ui.client.data.RpcProxy;
import com.extjs.gxt.ui.client.event.BaseEvent;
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
import com.extjs.gxt.ui.client.widget.Composite;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.MessageBox;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.form.TextField;
import com.extjs.gxt.ui.client.widget.grid.CellEditor;
import com.extjs.gxt.ui.client.widget.grid.ColumnConfig;
import com.extjs.gxt.ui.client.widget.grid.ColumnData;
import com.extjs.gxt.ui.client.widget.grid.ColumnModel;
import com.extjs.gxt.ui.client.widget.grid.EditorGrid;
import com.extjs.gxt.ui.client.widget.grid.Grid;
import com.extjs.gxt.ui.client.widget.grid.GridCellRenderer;
import com.extjs.gxt.ui.client.widget.grid.GridSelectionModel;
import com.extjs.gxt.ui.client.widget.grid.filters.GridFilters;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.extjs.gxt.ui.client.widget.toolbar.ToolBar;
import com.google.gwt.i18n.client.NumberFormat;
import com.google.gwt.user.client.Timer;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.PagingToolBarEx;
import com.sh.multitone.client.PreventScrollingGridView;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.ExportSettings.ExportTypes;
import com.sh.multitone.shared.HandsetRecord;
import com.sh.multitone.shared.HandsetRecord.HandsetModels;
import com.sh.multitone.shared.KeyValueModel;
import com.sh.multitone.shared.RecordChange;
import com.sh.multitone.shared.User.UserRights;

public class HandsetsGrid extends Composite {
	private static final int REFRESH_TIMEOUT = 2000;
	private static final String GS_NAME = "HANDSET_EVENTS_GRID";
	private static final NumberFormat PERC_FMT = NumberFormat.getFormat("##.##%");
	private static final String NO_LOGIN = "Login/Logout";
	
	private EditorGrid<HandsetRecord> grid;
	
	private Button btnReset;
	private Button btnLogin;
	private Button btnSensors;
	private Button btnBaseStations;
	private Button btnSave;
	private Button btnDelete;
	private Button btnAddnew;
	private Button btnPrint;
	private Button btnExport;
	private Button btnImport;
	private Button btnRefresh;
	
	private GridFilters filters;
	private PagingToolBarEx bottomBar;
	private HandsetRecord newHandset = null;

	private boolean autoRefresh = true;
	private Timer tmrTimer;
	
	private List<HandsetRecord> lastResult;
	private TaskDetailsDialog dialog;
	
	public HandsetsGrid() {
		initComponent(createGrid());
	}

	private ContentPanel createGrid() {
		tmrTimer = new Timer() {							
			@Override
			public void run() {
				bottomBar.refresh();
			}
		};

		RpcProxy<ListLoadResult<HandsetRecord>> proxy = new RpcProxy<ListLoadResult<HandsetRecord>>() {
			@Override
			public void load(Object loadConfig, final AsyncCallback<ListLoadResult<HandsetRecord>> callback) {
				Multitone.svc.getHandsets((FilterPagingLoadConfig) loadConfig, new AsyncCallback<PagingLoadResult<HandsetRecord>>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Ramais móveis", caught);
						callback.onFailure(caught);
					}

					@Override
					public void onSuccess(PagingLoadResult<HandsetRecord> result) {
						lastResult = result.getData();
						if (dialog != null) {
							ModelData m = getTaskFromId(dialog.getTaskId());
							if (m == null) {
								dialog.hide();
								dialog = null;
							} else {
								dialog.update(m);
							}
						}
						
						callback.onSuccess(result);
						checkButtons();
						if ( autoRefresh ) {
							tmrTimer.schedule(REFRESH_TIMEOUT);
						}						
					}

				});
			}
		};

		final PagingLoader<PagingLoadResult<HandsetRecord>> loader = new BasePagingLoader<PagingLoadResult<HandsetRecord>>(proxy) {
			@Override
			protected Object newLoadConfig() {
				BasePagingLoadConfig config = new BaseFilterPagingLoadConfig();
				return config;
			}			
		};
		loader.setRemoteSort(true);
		loader.setSortField("id_handset");
		loader.setSortDir(SortDir.ASC);

		final ListStore<HandsetRecord> store = new ListStore<HandsetRecord>(loader);

		GridCellRenderer<HandsetRecord> renderer = new GridCellRenderer<HandsetRecord>() {
			@Override
			public Object render(HandsetRecord model, String property,
					ColumnData config, int rowIndex, int colIndex,
					ListStore<HandsetRecord> store, Grid<HandsetRecord> grid) {
				if (property.equals("battery")) {
					Integer b = (Integer) model.get(property);
					if (b != null) {				
						Boolean charging = (Boolean) model.get("charging");
						return "<img class='battery' src='battery" + b + (charging ? "c" : "") + ".png' "
						+ "alt='" + b + "/7' title='" + (charging ? "Carregando " : "") + b + "/7 (" + PERC_FMT.format(b/7.) + ")' />";
					} else
						return "<img class='offline' src='offline.png' alt='Sem sinal ou desligado' title='Sem sinal ou desligado' />";
				} else if (property.startsWith("base_station")) {
					int index = Integer.parseInt(property.substring(12));
					Integer rssi = model.get("rssi" + index);
					if (rssi == null) return null; 
					String rpn = model.get("rpn" + index);
					return rpn + " (" + PERC_FMT.format(rssi/128.) + ")"; 
				} else if (property.startsWith("rssi")) {
					Integer rssi = model.get(property);
					if (rssi != null)
						return getProgressBar(rssi/128.);
					else
						return "<img class='offline' src='offline.png' alt='Sem sinal ou desligado' title='Sem sinal ou desligado' />";
				} else if (property.startsWith("rpn")) {
					String rpn = model.get("rpn" + property.substring(3,4));
					if  (rpn != null)
						return rpn;
					else
						return "<img class='offline' src='offline.png' alt='Sem sinal ou desligado' title='Sem sinal ou desligado' />";
				} else if (property.equals("check_time")) {
					return model.get("check_date");
				} else if (property.equals("login_time")) {
					if (model.get("staff_member") == null) return "";
					return model.get("login_date");
				} else if (property.equals("sensor")) {
					if (model.get(property) == null) return null;
					String icon = "";
					int state = (int) model.get(property);
					switch (state) {
					case 0:
						icon = "<img class='mandown' src='man-down-normal.png' alt='Sensor normal' title='Sensor normal' />";
						break;
					case 1:
						icon = "<img class='mandown' src='man-down-alarm.png' alt='Sensor ativo' title='Sensor ativo' />";
						break;
					case -1:
						icon = "<img class='mandown' src='man-down-disabled.png' alt='Sensor desabilitado' title='Sensor desabilitado' />";
						break;
					default:
						return null;
					}
					if (model.get("man_down_event") == null) {
						return icon;
					}
					int id = (int) model.get("id_handset_event");
					return "<a href=\"#\" onClick=\"manDownTaskDetails(" + id + "); return false;\">" + 
							icon + "<img class='mandown' src='man-down-event.png' alt='Tarefa ativa' title='Tarefa ativa' /></a>";
				}
				return null;
			}
		};

		
		List<ColumnConfig> configs = new ArrayList<ColumnConfig>();

		ColumnConfig column = new ColumnConfig("id_handset", "ID", 40);
		configs.add(column);

		
		final ListStore<KeyValueModel> handsetModelStore = new ListStore<KeyValueModel>();
		for (HandsetModels hm : HandsetModels.values()) {
			if (hm == HandsetModels.MOBILE) continue;
			handsetModelStore.add(new KeyValueModel(hm.id, hm.desc));
		}
		column = Tools.createComboEditorColumn("id_handset_model", "Modelo", 80, false, handsetModelStore);
		configs.add(column);

		column = new ColumnConfig("address", "Ramal", 60);
		TextField<String> textField = new TextField<String>();
		textField.setAllowBlank(false);
		textField.setRegex("\\d+");
		textField.getMessages().setRegexText("Caracteres válidos: números");
		textField.setAutoValidate(true);
		column.setEditor(new CellEditor(textField));
		configs.add(column);

		column = new ColumnConfig("handset", "Usuário", 80);
		textField = new TextField<String>();
		textField.setAllowBlank(false);
		textField.setAutoValidate(true);
		column.setEditor(new CellEditor(textField));
		configs.add(column);
		
		column = new ColumnConfig("staff_member", "Login", 120);
		configs.add(column);

		column = new ColumnConfig("login_time", "Data Login", 120);
		column.setAlignment(HorizontalAlignment.CENTER);
		column.setRenderer(renderer);
		configs.add(column);
		
		column = new ColumnConfig("pause_remaining", "Pausa", 80);
		column.setAlignment(HorizontalAlignment.CENTER);
		configs.add(column);
	
		column = new ColumnConfig("sensor", "HC", 80);
		column.setToolTip("Sensores e tarefa homem caído ativa");
		column.setRenderer(renderer);
		column.setAlignment(HorizontalAlignment.CENTER);
		column.setSortable(false);
		column.setHidden(true);
		configs.add(column);
		
		column = new ColumnConfig("check_time", "Data atualização", 120);
		column.setAlignment(HorizontalAlignment.CENTER);
		column.setRenderer(renderer);
		configs.add(column);

		column = new ColumnConfig("check_elapsed", "Atualização", 80);
		column.setHidden(true);
		column.setAlignment(HorizontalAlignment.CENTER);
		configs.add(column);

		column = new ColumnConfig("battery", "Bateria", 50);
		column.setAlignment(HorizontalAlignment.CENTER);
		column.setRenderer(renderer);
		configs.add(column);

		for (int i = 0; i < 5; i++) {
			
			column = new ColumnConfig("base_station" + i, "Antena " + (i+1), 100);
			column.setSortable(false);
			column.setAlignment(HorizontalAlignment.CENTER);
			column.setRenderer(renderer);
			configs.add(column);
			column.setHidden( true );

			column = new ColumnConfig("rpn" + i, "Antena "  + (i+1), 100);
			column.setAlignment(HorizontalAlignment.CENTER);
			column.setRenderer(renderer);
			configs.add(column);
			column.setHidden( i != 0 );

			column = new ColumnConfig("rssi" + i, "Sinal "  + (i+1), 50);
			column.setAlignment(HorizontalAlignment.CENTER);
			column.setRenderer(renderer);
			configs.add(column);
			column.setHidden( i != 0 );
		}

		ColumnModel cm = new ColumnModel(configs);

		filters = new GridFilters();
		filters.getMessages().setFilterText("Filtro");
		filters.setLocal(false);  
		filters.addFilter(Tools.createStringFilter("address"));
		filters.addFilter(Tools.createStringFilter("handset"));

		grid = new EditorGrid<HandsetRecord>(store, cm);
//		grid.disableTextSelection(false);
		grid.setView(new PreventScrollingGridView());
		grid.getView().setEmptyText("Não há dados a exibir");
		grid.addPlugin(filters);
		grid.setBorders(true);
		grid.setStripeRows(true);
		grid.setColumnLines(true);
		grid.setAutoExpandMax(1920);
		grid.setAutoExpandColumn("staff_member");	
		grid.setColumnReordering(true);
//		Tools.disallowHideColumns(grid);		

		grid.setSelectionModel(new GridSelectionModel<HandsetRecord>());  
		grid.getSelectionModel().addSelectionChangedListener(new SelectionChangedListener<HandsetRecord>() {			
			@Override
			public void selectionChanged(SelectionChangedEvent<HandsetRecord> se) {
				checkButtons();
			}
		});

		grid.addListener(Events.BeforeEdit, new Listener<GridEvent<HandsetRecord>>() {
			@Override
			public void handleEvent(final GridEvent<HandsetRecord> be) {
				if (autoRefresh) {
					be.setCancelled(true);
					return;
				} else if (newHandset != null) {
					if (be.getRowIndex() != store.indexOf(newHandset)) {
						be.setCancelled(true);
						return;
					}
				}
			}
		});
		grid.addListener(Events.AfterEdit, new Listener<GridEvent<HandsetRecord>>() {
			@Override
			public void handleEvent(final GridEvent<HandsetRecord> be) {
				checkButtons();
			}
		});

		btnReset = new Button("Cancelar", new SelectionListener<ButtonEvent>() {  
			@Override  
			public void componentSelected(ButtonEvent ce) {  
				store.rejectChanges();
				if (newHandset != null) {
					store.remove(newHandset);
					newHandset = null;				
				}
				checkButtons();
			}  
		});
		btnSave = new Button("Salvar", new SelectionListener<ButtonEvent>() {  
			@Override  
			public void componentSelected(final ButtonEvent ce) {
				ce.getButton().setEnabled(false);
				if (newHandset == null) {
					List<RecordChange> changes = new ArrayList<RecordChange>();
					for (Record r : store.getModifiedRecords())
						for (String key : r.getChanges().keySet())
							changes.add(new RecordChange((Integer) r.getModel().get("id_handset"), key, r.getModel().get(key)));

					Multitone.svc.updateHandset(changes, new AsyncCallback<Void>() {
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
					Multitone.svc.createHandset(newHandset, new AsyncCallback<Integer>() {
						@Override
						public void onFailure(Throwable caught) {
							Tools.handleException("Falha ao criar ramal móvel", caught);
							ce.getButton().setEnabled(true);							
						}

						@Override
						public void onSuccess(Integer result) {
							ce.getButton().setEnabled(true);
							newHandset.setHandsetId(result);
							store.commitChanges();
							newHandset = null;
							checkButtons();
						}
					});
				}
			}  
		});

		btnAddnew = new Button("Novo", new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(ButtonEvent ce) {
				newHandset = new HandsetRecord();
				store.insert(newHandset, 0);
				grid.stopEditing(true);
				grid.startEditing(store.indexOf(newHandset), 1);
				checkButtons();
			}				
		});

		btnDelete = new Button("Excluir", new SelectionListener<ButtonEvent>() {			
			@Override
			public void componentSelected(ButtonEvent ce) {			
				MessageBox.confirm("Excluir ramal móvel", "Confirma a exclusão do ramal móvel selecionado?",
						new Listener<MessageBoxEvent>() {
					@Override
					public void handleEvent(MessageBoxEvent be) {
						if (!be.getButtonClicked().getItemId().equals("yes")) {
							btnDelete.setEnabled(true);
							return;
						}

						final int id = grid.getSelectionModel().getSelectedItem().getHandsetId();
						Multitone.svc.deleteHandset(id, new AsyncCallback<Void>() {
							@Override
							public void onFailure(Throwable caught) {
								Tools.handleException("Erro ao excluir ramal móvel", caught);
								btnDelete.setEnabled(true);
							}

							@Override
							public void onSuccess(Void result) {
								grid.getStore().remove(store.findModel("id_handset", id));
								btnDelete.setEnabled(true);
								checkButtons();
							}
						});
					}
				});
			}
		});		
		
		btnBaseStations = new Button("Antenas", new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(ButtonEvent ce) {
				final BaseStationsDialog d = new BaseStationsDialog();
				d.show();			}			
		});
		btnBaseStations.setEnabled(false);
		
		btnLogin = new Button(NO_LOGIN, new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(ButtonEvent ce) {
				if (btnLogin.getHtml().equals("Login")) {
					final StaffMemberLoginDialog d = new StaffMemberLoginDialog(grid.getSelectionModel().getSelectedItem());
					d.addListener(Events.Hide, new Listener<BaseEvent>() {
						@Override
						public void handleEvent(BaseEvent be) {
							grid.getStore().getLoader().load();
						}
					});
					d.show();
				} else {
					MessageBox.confirm("Logout de agentes", "Confirma o logout dos agentes selecionados?", new Listener<MessageBoxEvent>() {
						@Override
						public void handleEvent(MessageBoxEvent be) {
							if (be.getButtonClicked() != be.getDialog().getButtonById(Dialog.YES)) return;
							List<String> addresses = new ArrayList<String>();
							for (HandsetRecord h : grid.getSelectionModel().getSelectedItems()) {
								addresses.add(h.getAddress());
							}
							Multitone.svc.agentLogout(addresses, new AsyncCallback<Void>() {								
								@Override
								public void onSuccess(Void result) {
									grid.getStore().getLoader().load();
								}
								
								@Override
								public void onFailure(Throwable caught) {
									Tools.handleException("Falha ao efetuar logout dos agentes", caught);
								}
							});
						}
					});
				}
			}
		});
		btnLogin.setEnabled(false);
		
		btnSensors = new Button("Sensores");
		btnSensors.addSelectionListener(new SelectionListener<ButtonEvent>() {			
			@Override
			public void componentSelected(ButtonEvent ce) {
				HandsetRecord h = grid.getSelectionModel().getSelectedItem();
				HandsetSensorsDialog d = new HandsetSensorsDialog(h.getAddress(), null);
				d.show();
			}
		});
		btnSensors.setEnabled(false);
		
		btnPrint = new Button("Gerar PDF");
		Tools.setupPrintButton(btnPrint, store, ExportTypes.HANDSETS);
		btnExport = new Button("Exportar");
		Tools.setupExportButton(btnExport, store, ExportTypes.HANDSETS);

		btnImport = new Button("Importar", new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(ButtonEvent ce) {
				final ImportHandsetsDialog d = new ImportHandsetsDialog();
				d.show();
				d.addListener(Events.Hide, new Listener<ComponentEvent>() {
					@Override
					public void handleEvent(ComponentEvent be) {
						if (d.changed)
							grid.getStore().getLoader().load();
					}
				});
			}
		});
		
		btnRefresh = new Button("Configurar", new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(ButtonEvent ce) {
				if (autoRefresh) {
					autoRefresh = false;
					checkButtons();
					tmrTimer.cancel();
				} else {
					autoRefresh = true;
					checkButtons();
					bottomBar.refresh();
				}
				btnRefresh.setText(autoRefresh ? "Configurar" : "Monitorar");
			}
		});
				
		ContentPanel cp = new ContentPanel();
		cp.addListener(Events.Detach, new Listener<BaseEvent>() {
			@Override
			public void handleEvent(BaseEvent be) {
				autoRefresh = false;
				tmrTimer.cancel();
				tmrTimer = null;
				if (dialog != null) dialog.hide();
				dialog = null;
			}
		});
		cp.setBodyBorder(true);
		cp.setFrame(true);
		cp.setHeaderVisible(false);
		cp.setButtonAlign(HorizontalAlignment.CENTER);
		cp.setLayout(new FitLayout());

		cp.add(grid);		

		Tools.adjustGridColumns(grid, cp);

		grid.setData("name", GS_NAME);
		ToolBar topBar = new ToolBar();
		topBar.setAlignment(HorizontalAlignment.CENTER);		
		topBar.add(btnLogin);
		topBar.add(btnBaseStations);
		topBar.add(btnSensors);
		if (Multitone.user.getUserRights() == UserRights.ADMIN || Multitone.user.getUserRights() == UserRights.SUPERVISOR) {
			topBar.add(btnImport);
		}
		if (Multitone.user.getUserRights() == UserRights.ADMIN) {
			topBar.add(btnRefresh);
		}

		bottomBar = new PagingToolBarEx(grid, Multitone.user);
		bottomBar.addComponent(btnSave);  
		bottomBar.addComponent(btnReset);  
		if (Multitone.user.getUserRights() == UserRights.ADMIN || Multitone.user.getUserRights() == UserRights.SUPERVISOR) {
			bottomBar.addComponent(btnDelete);
		}
		bottomBar.addComponent(btnAddnew);
		bottomBar.addComponent(btnPrint);
		bottomBar.addComponent(btnExport);
		checkButtons();
		bottomBar.bind(loader);
		cp.setTopComponent(topBar);
		cp.setBottomComponent(bottomBar);
		
		bottomBar.ready();

		return cp;

	}

	private void checkButtons() {
		boolean changesPending = grid.getStore().getModifiedRecords().size() > 0;
		if (autoRefresh) {
			btnBaseStations.setEnabled(false);
			btnLogin.setEnabled(false);
			btnReset.setEnabled(false);
			btnSave.setEnabled(false);
			btnAddnew.setEnabled(false);
			btnDelete.setEnabled(false);
			Tools.setGridColumnEnabled(grid, true);
			btnPrint.setEnabled(false);
			btnExport.setEnabled(false);
			btnImport.setEnabled(false);
			btnSensors.setEnabled(false);
			btnRefresh.setEnabled(true);
		} else if (changesPending || newHandset != null) {
			btnBaseStations.setEnabled(false);
			btnLogin.setEnabled(false);
			btnReset.setEnabled(true);
			btnSave.setEnabled(true);
			btnAddnew.setEnabled(false);
			btnDelete.setEnabled(false);
			Tools.setGridColumnEnabled(grid, false);
			btnPrint.setEnabled(false);
			btnExport.setEnabled(false);
			btnImport.setEnabled(false);
			btnSensors.setEnabled(false);
			btnRefresh.setEnabled(false);
		}
		else {
			btnBaseStations.setEnabled(true);
			btnLogin.setHtml(getLoginButtonLabel());
			btnLogin.setEnabled(!btnLogin.getHtml().equals(NO_LOGIN));
			btnReset.setEnabled(false);
			btnSave.setEnabled(false);
			btnAddnew.setEnabled(true);
			int selected = grid.getSelectionModel().getSelectedItems().size();
			btnDelete.setEnabled(selected == 1);
			Tools.setGridColumnEnabled(grid, true);
			btnPrint.setEnabled(grid.getStore().getCount() > 0);
			btnExport.setEnabled(grid.getStore().getCount() > 0);
			btnSensors.setEnabled(selected == 1 && grid.getSelectionModel().getSelectedItem().getHandsetModelId() == HandsetModels.MANDOWN.id);
			btnImport.setEnabled(true);
			btnRefresh.setEnabled(true);
		}	
	}

	private String getLoginButtonLabel() {
		String result = null;
		for (HandsetRecord h : grid.getSelectionModel().getSelectedItems()) {
			if (h.get("staff_member") == null) {
				if (result == null) {
					result = "Login";
				} else if (result.equals("Login")) {
					continue;
				} else {
					return NO_LOGIN;
				}
			} else {
				if (result == null) {
					result = "Logout";
				} else if (result.equals("Logout")) {
					continue;
				} else {
					return NO_LOGIN;
				}
			}
		}
		
		if ("Login".equals(result) && grid.getSelectionModel().getSelectedItems().size() > 1) {
			return NO_LOGIN;
		}
		return result == null ? NO_LOGIN : result;
	}
	
	private String getProgressBar(double value) {
		String strength;
		if (value < .45)
			strength = "low";
		else if (value < .75)
			strength = "medium";
		else
			strength = "high";
		
		if (value > 1) value = 1;
		String percent = PERC_FMT.format(value);
		return   "<div class='progress-bar'>"
		+ "<div id='pbar' class='" + strength + "' style='width:" + percent.replace(',', '.') + "'>"
		+ "<p>" + percent + "</p>"
		+ "</div>"
		+ "</div>";
	}

	private ModelData getTaskFromId(int id) {
		for (HandsetRecord model : lastResult) {
			Integer handsetEventId = (Integer) model.get("id_handset_event");
			if (handsetEventId == null || id != handsetEventId) continue;
			BaseModel task = (BaseModel) model.get("man_down_event");
			if (task == null) continue;
			return task;
		}
		return null;
	}
	
	public void manDownTaskDetails(int id) {
		if (dialog != null) {
			dialog.hide();
		}
		dialog = new TaskDetailsDialog(getTaskFromId(id), id);
		dialog.addListener(Events.Hide, new Listener<BaseEvent>() {
			@Override
			public void handleEvent(BaseEvent be) {
				dialog = null;				
			}
		});
		dialog.show();
	}

}