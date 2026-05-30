package com.sh.multitone.client.admin;

import java.util.ArrayList;
import java.util.Collections;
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
import com.extjs.gxt.ui.client.widget.grid.ColumnData;
import com.extjs.gxt.ui.client.widget.grid.ColumnModel;
import com.extjs.gxt.ui.client.widget.grid.EditorGrid;
import com.extjs.gxt.ui.client.widget.grid.Grid;
import com.extjs.gxt.ui.client.widget.grid.GridCellRenderer;
import com.extjs.gxt.ui.client.widget.grid.GridSelectionModel;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.extjs.gxt.ui.client.widget.toolbar.ToolBar;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.KvmSelectionDialog;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.Alarm.AlarmTypes;
import com.sh.multitone.shared.ExportSettings.ExportTypes;
import com.sh.multitone.shared.FilterData;
import com.sh.multitone.shared.KeyValueModel;
import com.sh.multitone.shared.Preferences;
import com.sh.multitone.shared.RecordChange;
import com.sh.multitone.shared.TreeFolder;
import com.sh.multitone.shared.User;
import com.sh.multitone.shared.Preferences.UserTransportPreferences;
import com.sh.multitone.shared.User.UserChildTables;
import com.sh.multitone.shared.User.UserRights;

public class UsersGrid extends Composite {
	private EditorGrid<User> grid;

	private Button btnReset;
	private Button btnSave;
	private Button btnDelete;
	private Button btnAddnew;
	private Button btnPrint;

	private User newUser;
	private TreeFolder locations;
	private TreeFolder eventTypes;

	private ListStore<KeyValueModel> storeCategories = new ListStore<KeyValueModel>();
	private ListStore<KeyValueModel> storeAlarmTypes = AlarmTypes.toListStore();
	private ListStore<KeyValueModel> storeStaffGroups = new ListStore<KeyValueModel>();

	public UsersGrid() {				
		RpcProxy<ListLoadResult<User>> proxy = new RpcProxy<ListLoadResult<User>>() {
			@Override
			public void load(Object loadConfig, final AsyncCallback<ListLoadResult<User>> callback) {
				Multitone.svc.getUsers((ListLoadConfig) loadConfig, new AsyncCallback<ListLoadResult<User>>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Usuários", caught);
						callback.onFailure(caught);
					}

					@Override
					public void onSuccess(ListLoadResult<User> result) {
						callback.onSuccess(result);
						btnPrint.setEnabled(!result.getData().isEmpty());
					}

				});
			}
		};

		final ListLoader<ListLoadResult<User>> loader = new BaseListLoader<ListLoadResult<User>>(proxy);
		loader.setRemoteSort(true);
		loader.setSortField("id_user");
		loader.setSortDir(SortDir.ASC);

		final GridCellRenderer<User> renderer = new GridCellRenderer<User>() {
			@Override
			public Object render(User model, String property,
					ColumnData config, int rowIndex, int colIndex,
					ListStore<User> store, Grid<User> grid) {
				if (property.equals("md5_pwd")) {
					if (model.get("md5_pwd") == null) {
						if (model == newUser) {
							return newUser.getMd5Pwd(); 						
						} else {
							return "<span style=\"font-style: italic; color:#333;\">Editar para alterar a senha</span>";
						}
					}
					return "<span style=\"font-style: italic; color:#333;\">Senha alterada</span>";
				} else if (property.equals("id_user_beds")) {
					return getLocations(model);
				} else if (property.equals("id_user_event_types")) {
					return getEventTypes(model);
				} else if (property.equals("id_user_alarm_types")) {
					return getListString(model, storeAlarmTypes, model.getIdAlarmTypes(), "TODOS", "tipos de alarmes", 3);
				} else if (property.equals("id_user_staff_groups")) {
					return getListString(model, storeStaffGroups, model.getIdStaffGroups(), "TODOS", "grupos de agente", 5);
				} else if (property.equals("transport_permissions")) {
					if (model.getUserRights() == UserRights.ADMIN) return "TODAS";
					List<String> values = new ArrayList<String>();
					for (UserTransportPreferences p : UserTransportPreferences.values()) {
						String value = model.getPreferences().getProperty(Preferences.TRANSPORT_PERMISSIONS, p.name().toLowerCase());
						if (value == null || "true".equals(value)) values.add(p.desc);
					}
					if (values.size() == UserTransportPreferences.values().length) return "TODAS";
					return values.toString().replaceAll("\\[|\\]", "");
				}
				return null;
			}
		};

		final ListStore<User> store = new ListStore<User>(loader);

		List<ColumnConfig> configs = new ArrayList<ColumnConfig>();

		ColumnConfig column = new ColumnConfig("id_user", "ID", 50);
		configs.add(column);

		column = new ColumnConfig("login", "Login", 150);
		TextField<String> textField = new TextField<String>();
		textField.setAllowBlank(false);
		column.setEditor(new CellEditor(textField));
		configs.add(column);

		column = new ColumnConfig("name", "Nome", 150);
		textField = new TextField<String>();
		textField.setAllowBlank(false);
		column.setEditor(new CellEditor(textField));
		configs.add(column);

		column = new ColumnConfig("md5_pwd", "Senha", 200);
		column.setRenderer(renderer);
		textField = new TextField<String>();
		textField.setPassword(true);
		textField.setAllowBlank(false);
		column.setEditor(new CellEditor(textField));
		column.setMenuDisabled(true);
		configs.add(column);
		
		column = new ColumnConfig("ip_regexp", "IPs pré-autenticados", 300);
		textField = Tools.createRegExpTextField(null, null, true);
		column.setEditor(new CellEditor(textField));
		configs.add(column);
		
		ListStore<KeyValueModel> storeRights = new ListStore<KeyValueModel>();
		for (UserRights p : UserRights.values())
			storeRights.add(new KeyValueModel(p.getId(), p.getDesc()));
		column = Tools.createComboEditorColumn("id_user_rights", "Direitos", 150, false, storeRights); 
		configs.add(column);

		column = new ColumnConfig("id_user_beds", "Localidades", 250);
		column.setRenderer(renderer);
		configs.add(column);

		column = new ColumnConfig("id_user_event_types", "Tipos de eventos", 250);
		column.setRenderer(renderer);
		configs.add(column);

		column = new ColumnConfig("id_user_staff_groups", "Grupos de atendimento", 250);
		column.setRenderer(renderer);
		configs.add(column);

		column = new ColumnConfig("id_user_alarm_types", "Tipos de alarmes", 250);
		column.setRenderer(renderer);
		configs.add(column);
		
		column = new ColumnConfig("transport_permissions", "Permissões de transporte", 250);
		column.setRenderer(renderer);
		configs.add(column);

		ColumnModel cm = new ColumnModel(configs);

		grid = new EditorGrid<User>(store, cm);
		grid.disableTextSelection(false);
		grid.getView().setForceFit(true);
		grid.getView().setEmptyText("Não há dados a exibir");
		grid.setBorders(true);
		grid.setStripeRows(true);
		grid.setColumnLines(true);
		grid.setAutoExpandColumn("name");		
		Tools.disallowHideColumns(grid);		

		grid.setSelectionModel(new GridSelectionModel<User>());  
		grid.getSelectionModel().addSelectionChangedListener(new SelectionChangedListener<User>() {			
			@Override
			public void selectionChanged(SelectionChangedEvent<User> se) {
				checkButtons();
			}
		});

		grid.addListener(Events.CellDoubleClick, new Listener<GridEvent<User>>() {
			private TreeFolder treeFolder;
			private ListStore<KeyValueModel> store;
			private List<Integer> list;
			private UserChildTables uct;			
			private User user;
			@Override
			public void handleEvent(final GridEvent<User> be) {
				String prop = grid.getColumnModel().getColumn(be.getColIndex()).getId();
				if (newUser != null || be.getModel().getUserRights() == UserRights.ADMIN) {
					return;
				} else if (null == (user = be.getModel())) {
					return;
				}
				
				store = null;
				treeFolder = null;
				
				if (prop.equals("id_user_beds")) {
					treeFolder = locations;
					list = user.getIdLocations();
					uct = UserChildTables.LOCATIONS;
				} else if (prop.equals("id_user_event_types")) {
					treeFolder = eventTypes;
					uct = UserChildTables.EVENT_TYPES;
					list = user.getIdEventTypes();
				} else if (prop.equals("id_user_alarm_types")) {
					store = storeAlarmTypes;
					list = user.getIdAlarmTypes();
					uct = UserChildTables.ALARM_TYPES;
				} else if (prop.equals("id_user_staff_groups")) {
					store = storeStaffGroups;
					list = user.getIdStaffGroups();
					uct = UserChildTables.STAFF_GROUPS;
				} else if (prop.equals("transport_permissions")) {
					
				} else {
					return;
				}

				if (treeFolder != null) {
					final CheckTreeDialog d = new CheckTreeDialog(uct.title, treeFolder, list, true);
					d.getButtonById(Dialog.OK).addSelectionListener(new SelectionListener<ButtonEvent>() {
						@Override
						public void componentSelected(ButtonEvent ce) {
							Multitone.svc.updateUserChildTable(be.getModel().getIdUser(), d.getSelection(), uct, new AsyncCallback<Void> () {
								@Override
								public void onFailure(Throwable caught) {
									Tools.handleException("Falha ao atualizar " + uct.title, caught);								}

								@Override
								public void onSuccess(Void result) {
									switch (uct) {
									case LOCATIONS:
										user.setIdLocations(d.getSelection());
										break;
									case EVENT_TYPES:
										user.setIdEventTypes(d.getSelection());
										break;
									default:
										break;								
									}
									grid.getStore().update(user);
									
								}
							});
						}
					});
					d.show();
					return;
				} else if (store != null) {
					final KvmSelectionDialog d = new KvmSelectionDialog(uct.title, store, list);
					d.getButtonById(Dialog.OK).addSelectionListener(new SelectionListener<ButtonEvent>() {
						@Override
						public void componentSelected(ButtonEvent ce) {
							Multitone.svc.updateUserChildTable(user.getIdUser(), d.getSelection(), uct, new AsyncCallback<Void>() {
								@Override
								public void onFailure(Throwable caught) {
									Tools.handleException(uct.title, caught);
								}

								@Override
								public void onSuccess(Void result) {
									switch (uct) {
									case ALARM_TYPES:
										user.setIdAlarmTypes(d.getSelection());
										break;
									case STAFF_GROUPS:
										user.setIdStaffGroups(d.getSelection());
										break;
									default:
										break;								
									}
									grid.getStore().update(user);
								}
							});
						}
					});
					d.show();
				} else {
					final UserTransportPreferencesDialog d = new UserTransportPreferencesDialog(user.getPreferences());
					d.getButtonById(Dialog.OK).addSelectionListener(new SelectionListener<ButtonEvent>() {
						@Override
						public void componentSelected(ButtonEvent ce) {
							d.updatePreferences();
							Multitone.svc.updateUserPreferences(user.getIdUser(), user.getPreferences(), new AsyncCallback<Void>() {

								@Override
								public void onFailure(Throwable caught) {
									Tools.handleException("Permissões de transporte", caught);									
								}

								@Override
								public void onSuccess(Void result) {
									grid.getStore().update(user);
								}								
							});
						}
					});
					d.show();
				}
			}
		});

		grid.addListener(Events.BeforeEdit, new Listener<GridEvent<User>>() {
			@Override
			public void handleEvent(final GridEvent<User> be) {
				if (newUser != null) {
					if (be.getRowIndex() != store.indexOf(newUser)) {
						be.setCancelled(true);
						return;
					}					
				}
			}
		});
		grid.addListener(Events.AfterEdit, new Listener<GridEvent<User>>() {
			@Override
			public void handleEvent(final GridEvent<User> be) {
				checkButtons();
			}
		});

		btnReset = new Button("Cancelar", new SelectionListener<ButtonEvent>() {  
			@Override  
			public void componentSelected(ButtonEvent ce) {  
				store.rejectChanges();
				if (newUser != null) {
					store.remove(newUser);
					newUser = null;				
				}
				checkButtons();
			}  
		});
		btnSave = new Button("Salvar", new SelectionListener<ButtonEvent>() {  
			@Override  
			public void componentSelected(final ButtonEvent ce) {
				ce.getButton().setEnabled(false);
				if (newUser == null) {
					List<RecordChange> changes = new ArrayList<RecordChange>();
					for (Record r : store.getModifiedRecords()) {
						for (String key : r.getChanges().keySet()) {
							if (key.equals("md5_pwd"))
								changes.add(new RecordChange((Integer) r.getModel().get("id_user"), key, Tools.md5((String) r.getModel().get(key))));
							else
								changes.add(new RecordChange((Integer) r.getModel().get("id_user"), key, r.getModel().get(key)));
						}
					}
					Multitone.svc.updateUsers(changes, new AsyncCallback<Void>() {
						@Override
						public void onFailure(Throwable caught) {
							Tools.handleException("Erro ao salvar alterações", caught);
							ce.getButton().setEnabled(true);
						}

						@Override
						public void onSuccess(Void result) {
							for (int i = 0; i < store.getCount(); i++) { 
								store.getAt(i).set("md5_pwd", null);
							}
							store.commitChanges();
							ce.getButton().setEnabled(true);
							checkButtons();
						}
					});					
				}
				else {
					if (newUser.getMd5Pwd() != null) {
						newUser.setMd5Pwd(Tools.md5(newUser.getMd5Pwd()));
					}
					Multitone.svc.createUser(newUser, new AsyncCallback<Integer>() {
						@Override
						public void onFailure(Throwable caught) {
							Tools.handleException("Falha ao criar usuário", caught);
							ce.getButton().setEnabled(true);							
						}

						@Override
						public void onSuccess(Integer result) {
							ce.getButton().setEnabled(true);							
							newUser.setIdUser(result);
							newUser.setMd5Pwd(null);
							newUser = null;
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
				newUser = new User();				
				store.insert(newUser, 0);
				grid.stopEditing(true);
				grid.startEditing(store.indexOf(newUser), 1);
				checkButtons();
			}				
		});

		btnDelete = new Button("Excluir", new SelectionListener<ButtonEvent>() {			
			@Override
			public void componentSelected(ButtonEvent ce) {			
				MessageBox.confirm("Excluir usuário", "Confirma a exclusão do usuário selecionado?", new Listener<MessageBoxEvent>() {
					@Override
					public void handleEvent(MessageBoxEvent be) {
						if (!be.getButtonClicked().getItemId().equals("yes")) {
							btnDelete.setEnabled(true);
							return;
						}

						final int id = grid.getSelectionModel().getSelectedItem().getIdUser();
						Multitone.svc.deleteUser(id, new AsyncCallback<Void>() {

							@Override
							public void onFailure(Throwable caught) {
								Tools.handleException("Erro ao excluir usuário", caught);
								btnDelete.setEnabled(true);
							}

							@Override
							public void onSuccess(Void result) {
								grid.getStore().remove(store.findModel("id_user", id));
								btnDelete.setEnabled(true);
								checkButtons();
							}
						});
					}
				});
			}
		});

		btnPrint = new Button("Gerar PDF");
		Tools.setupPrintButton(btnPrint, store, ExportTypes.USERS);

		btnSave.setEnabled(false);
		btnReset.setEnabled(false);
		btnDelete.setEnabled(false);
		btnPrint.setEnabled(false);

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
		bar.add(btnPrint);
		cp.setBottomComponent(bar);

		Multitone.svc.getFilterData(new AsyncCallback<FilterData>() {
			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Usuários - dados de configuração", caught);				
			}

			@Override
			public void onSuccess(FilterData result) {
				storeCategories.add(result.eventCategories);
				storeStaffGroups.add(result.staffGroups);
				locations = result.beds;
				eventTypes = result.eventTypes;
				loader.load();
			}
		});

		initComponent(cp);
	}

	private String getListString(User user, ListStore<KeyValueModel> store, List<Integer> listId, String allLabel, String manyLabel, int itemLimit) {
		if (listId.isEmpty()) {
			return user.getUserRights() == UserRights.ADMIN ? allLabel : "";
		} else if (listId.size() == store.getCount()) {
			return allLabel;
		} else if (listId.size() < itemLimit) {
			List<String> list = new ArrayList<String>();		
			for (Integer id : listId) {
				KeyValueModel m = store.findModel("id", id);
				if (m != null) list.add(m.getValue());
			}
			Collections.sort(list);
			return list.toString().replaceAll("\\[|\\]", "");
		} else {
			return listId.size() + " " + manyLabel;
		}
	}

	private String getLocations(User user) {
		if (user.getIdLocations().isEmpty()) {
			return user.getUserRights() == UserRights.ADMIN ? "TODAS" : "";
		} else if (user.getIdLocations().size() == Tools.getLeafCount(locations)) {
			return "TODAS";
		} else if (user.getIdLocations().size() == 1) {
			return "1 localidade";
		} else {
			return user.getIdLocations().size() + " localidades";
		}
	}

	private String getEventTypes(User user) {
		if (user.getIdEventTypes().isEmpty()) {
			return user.getUserRights() == UserRights.ADMIN ? "TODOS" : "";
		} else if (user.getIdEventTypes().size() == Tools.getLeafCount(eventTypes)) {
			return "TODOS";
		} else if (user.getIdEventTypes().size() == 1) {
			return "1 tipo de evento";
		} else {
			return user.getIdEventTypes().size() + " tipos de eventos";
		}
	}

	private void checkButtons() {
		boolean changesPending = grid.getStore().getModifiedRecords().size() > 0;
		if (changesPending || newUser != null) {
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
			User selected = grid.getSelectionModel().getSelectedItem();
			btnDelete.setEnabled(selected != null);
			Tools.setGridColumnEnabled(grid, true);
			grid.getColumnModel().getColumnById("md5_pwd").setMenuDisabled(true);
			btnPrint.setEnabled(true);
		}	
	}

}