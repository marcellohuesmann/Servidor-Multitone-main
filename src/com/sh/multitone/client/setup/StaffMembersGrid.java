package com.sh.multitone.client.setup;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.Style.SortDir;
import com.extjs.gxt.ui.client.data.BaseFilterPagingLoadConfig;
import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.data.BasePagingLoadConfig;
import com.extjs.gxt.ui.client.data.BasePagingLoader;
import com.extjs.gxt.ui.client.data.FilterPagingLoadConfig;
import com.extjs.gxt.ui.client.data.ListLoadResult;
import com.extjs.gxt.ui.client.data.PagingLoadResult;
import com.extjs.gxt.ui.client.data.PagingLoader;
import com.extjs.gxt.ui.client.data.RpcProxy;
import com.extjs.gxt.ui.client.event.BaseEvent;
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
import com.extjs.gxt.ui.client.widget.CheckBoxListView;
import com.extjs.gxt.ui.client.widget.Composite;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.Label;
import com.extjs.gxt.ui.client.widget.MessageBox;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.button.ToggleButton;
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
import com.extjs.gxt.ui.client.widget.toolbar.SeparatorToolItem;
import com.extjs.gxt.ui.client.widget.toolbar.ToolBar;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.PagingToolBarEx;
import com.sh.multitone.client.Tools;
import com.sh.multitone.client.centrak.CentrakReaderPanel;
import com.sh.multitone.shared.ExportSettings.ExportTypes;
import com.sh.multitone.shared.KeyValueModel;
import com.sh.multitone.shared.RecordChange;
import com.sh.multitone.shared.StaffMember;
import com.sh.multitone.shared.StaffMember.StaffDevices;
import com.sh.multitone.shared.User.UserRights;

public class StaffMembersGrid extends Composite {
	private EditorGrid<StaffMember> grid;

	private Button btnReset;
	private Button btnSave;
	private Button btnDelete;
	private Button btnAddnew;
	private Button btnPrint;
	private Button btnExport;
	private Button btnImport;
	private Button btnGroups;
	
	private FilterBar top;
	
	private GridFilters filters;
	
	private StaffMember newStaff = null;
		

	private interface FilterNotification {
		public void filter();
	}
	
	private class FilterBar extends ToolBar {
		private List<StaffDevices> staffDevices = new ArrayList<StaffDevices>();
		private List<StaffDevices> filters = new ArrayList<StaffDevices>();
		private List<ToggleButton> buttons = new ArrayList<ToggleButton>();
		
		public FilterBar(final FilterNotification listener) {
			super();

			add(new Label("&nbsp;"));
			setAlignment(HorizontalAlignment.CENTER);

			for (final StaffDevices sd : StaffDevices.values()) {
				switch (sd) {
				case CARD:
					if (!Multitone.session.isRfid()) continue;
					staffDevices.add(sd);
					break;
				case PAGER:
					if (!Multitone.session.isTapTransmitter()) continue;
					staffDevices.add(sd);
					break;
				case REGISTRATION:
					if (!Multitone.session.hasHandset() && !Multitone.session.isFreeswitch()) continue;
					staffDevices.add(sd);
					break;
				default:
					break;					
				}
			}
			
			for (final StaffDevices sd : staffDevices) {
				final ToggleButton tb = new ToggleButton(sd.desc);
				tb.addSelectionListener(new SelectionListener<ButtonEvent>() {					
					@Override
					public void componentSelected(ButtonEvent ce) {
						if (tb.isPressed()) {
							if (!filters.contains(sd)) filters.add(sd);
						} else {
							filters.remove(sd);
						}
						listener.filter();

//						ToggleButton pressed = null;
//						int count = 0;
						for (ToggleButton b : buttons) {
							b.setAllowDepress(true);
							if (b.isPressed()) {
//								pressed = b;
//								count++;
							}
						}
//						if (count == 1) {
//							for (ToggleButton b : buttons) {
//								b.setAllowDepress(false);
//							}
//							pressed.setAllowDepress(false);
//						}							
					}
				});
				tb.toggle(true);
				if (staffDevices.size() == 1) {
					tb.setAllowDepress(false);
				}
				add(tb);
				buttons.add(tb);
				if (staffDevices.indexOf(sd) < staffDevices.size() - 1) {
					SeparatorToolItem sti = new SeparatorToolItem();
					add(sti);
				}
				filters.add(sd);
			}
			add(new Label("&nbsp;"));
			layout();
		}
	}
	
	private class GroupSelectionDialog extends Dialog {
		private CheckBoxListView<KeyValueModel> view = new CheckBoxListView<KeyValueModel>();
		
		public GroupSelectionDialog(final List<Integer> selection) {
			final ListStore<KeyValueModel> storeGroups = new ListStore<KeyValueModel>();
			view.setStore(storeGroups);  
			view.setDisplayProperty("value");
			view.setWidth(200);
			view.setHeight(400);
			add(view);
			
			setHeadingHtml("Grupos");
			setModal(true);
			setButtonAlign(HorizontalAlignment.CENTER);
			setButtons(Dialog.OKCANCEL);
			setHideOnButtonClick(true);
			setAutoWidth(true);
			setAutoHeight(true);
			
			Multitone.svc.getSetupData(Arrays.asList("staff_groups"), new AsyncCallback<Map<String,List<? extends BaseModel>>>() {
				@Override
				public void onFailure(Throwable caught) {
					Tools.handleException("Falha ao obter grupos", caught);
				}

				@SuppressWarnings("unchecked")
				@Override
				public void onSuccess(Map<String, List<? extends BaseModel>> result) {
					storeGroups.add((List<? extends KeyValueModel>) result.get("staff_groups"));
					for (Integer i : selection) { 
						view.setChecked(storeGroups.findModel("id", i), true);			
					}
				}
			});			
		}
		
		public List<Integer> getSelection() {
			List<Integer> selection = new ArrayList<Integer>();
			for (KeyValueModel kvm : view.getChecked()) {
				selection.add(kvm.getKey());
			}
			return selection;
		}
	}
	
	public StaffMembersGrid() {
		initComponent(createGrid());
	}

	private ContentPanel createGrid() {
		RpcProxy<ListLoadResult<StaffMember>> proxy = new RpcProxy<ListLoadResult<StaffMember>>() {
			@Override
			public void load(Object loadConfig, final AsyncCallback<ListLoadResult<StaffMember>> callback) {
				Multitone.svc.getStaffMembers((FilterPagingLoadConfig) loadConfig, top.filters, new AsyncCallback<PagingLoadResult<StaffMember>>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Falha ao obter equipe", caught);
						callback.onFailure(caught);
					}

					@Override
					public void onSuccess(PagingLoadResult<StaffMember> result) {
						callback.onSuccess(result);
						checkButtons();
						btnPrint.setEnabled(!result.getData().isEmpty());
					}

				});
			}
		};

		final PagingLoader<PagingLoadResult<StaffMember>> loader = new BasePagingLoader<PagingLoadResult<StaffMember>>(proxy) {
			@Override
			protected Object newLoadConfig() {
				BasePagingLoadConfig config = new BaseFilterPagingLoadConfig();
				return config;
			}			
		};
		loader.setRemoteSort(true);
		loader.setSortField("id_staff_member");
		loader.setSortDir(SortDir.ASC);

		final ListStore<StaffMember> store = new ListStore<StaffMember>(loader);

		List<ColumnConfig> configs = new ArrayList<ColumnConfig>();

		ColumnConfig column = new ColumnConfig("id_staff_member", "ID", 50);
		configs.add(column);
		
		column = new ColumnConfig("staff_member", "Nome", 150);
		TextField<String> textField = Tools.createTextField(null, null, true, false);		
		textField.setRegex("[\\w\\s'-]+");
		textField.getMessages().setRegexText("Caracteres válidos: letras não acentuadas, apóstrofo, hífen e espaços");
		column.setEditor(new CellEditor(textField));
		configs.add(column);
		
		column = new ColumnConfig("registration", "Matrícula", 150);
		textField = Tools.createTextField(null, null, true, false);		
		textField.setRegex("\\d+");
		textField.getMessages().setRegexText("Caracteres válidos: números");
		column.setEditor(new CellEditor(textField));
		column.setHidden(!(Multitone.session.isFreeswitch() || Multitone.session.hasHandset()));
		configs.add(column);

		column = new ColumnConfig("password", "Senha", 150);
		textField = Tools.createTextField(null, null, true, false);		
		textField.setRegex("\\d+");
		textField.getMessages().setRegexText("Caracteres válidos: números");
		column.setEditor(new CellEditor(textField));
		column.setHidden(!(Multitone.session.isFreeswitch() || Multitone.session.hasHandset()));
		configs.add(column);
		
		column = new ColumnConfig("card", "Cartão", 150);
		column.setEditor(new CellEditor(Tools.createNumericFieldLong(null, null, true, 1, Long.MAX_VALUE)));
		column.setHidden(!Multitone.session.isRfid());
		configs.add(column);

		column = new ColumnConfig("pager", "Pager", 150);
		textField = Tools.createTextField(null, null, true, false);		
		textField.setRegex("\\d+");
		textField.getMessages().setRegexText("Caracteres válidos: números");
		column.setEditor(new CellEditor(textField));
		column.setHidden(!Multitone.session.isTapTransmitter());
		configs.add(column);
		
		column = new ColumnConfig("remarks", "Observações", 150);
		column.setEditor(new CellEditor(Tools.createTextField(null, null, true, false)));
		configs.add(column);
		textField = Tools.createTextField(null, null, true, false);
		column = new ColumnConfig("login_data", "Parâmetros de login", 200);
		column.setEditor(new CellEditor(textField));
		configs.add(column);
		column = new ColumnConfig("data_label", "Dados de login", 200);
		configs.add(column);
		textField = Tools.createTextField(null, null, true, false);
		column.setEditor(new CellEditor(textField));
	
		final ListStore<KeyValueModel> storeAlarmSetup = new ListStore<KeyValueModel>();
		storeAlarmSetup.add(new KeyValueModel(null, "Desabilitado"));
		column = Tools.createComboEditorColumn("id_handset_alarm_setup", "Perfil de alarme", 100, false, storeAlarmSetup);
		configs.add(column);
	
		if (Multitone.session.isCentrak()) {
			column = new ColumnConfig("tag", "Tag", 80);
			column.setRenderer(new GridCellRenderer<StaffMember>() {
				@Override
				public Object render(StaffMember model, String property,
						ColumnData config, int rowIndex, int colIndex,
						ListStore<StaffMember> store, Grid<StaffMember> grid) {
					if (model.getTag() == 0) return "";
					return null;
				}
			});
			configs.add(column);
	
			column = new ColumnConfig("location", "Localização", 150);
			configs.add(column);
		}
		
		column = new ColumnConfig("groups", "Grupos", 200);
		configs.add(column);

		final ColumnModel cm = new ColumnModel(configs);
		
		filters = new GridFilters();
		filters.getMessages().setFilterText("Filtro");
		filters.setLocal(false);  
		filters.addFilter(Tools.createStringFilter("staff_member"));
		filters.addFilter(Tools.createNumericFilter("card"));
		filters.addFilter(Tools.createStringFilter("registration"));
		filters.addFilter(Tools.createStringFilter("pager"));
		filters.addFilter(Tools.createStringFilter("remarks"));
		filters.addFilter(Tools.createStringFilter("login_data"));
		filters.addFilter(Tools.createStringFilter("data_label"));
		filters.addFilter(Tools.createStringFilter("groups"));
		
		grid = new EditorGrid<StaffMember>(store, cm);
//		grid.disableTextSelection(false);
		grid.getView().setEmptyText("Não há dados a exibir");
		grid.addPlugin(filters);
		grid.setBorders(true);
		grid.setStripeRows(true);
		grid.setColumnLines(true);
		grid.setAutoExpandMax(1920);
		grid.setAutoExpandColumn("groups");		
		Tools.disallowHideColumns(grid);		

		grid.setSelectionModel(new GridSelectionModel<StaffMember>());  
		grid.getSelectionModel().addSelectionChangedListener(new SelectionChangedListener<StaffMember>() {			
			@Override
			public void selectionChanged(SelectionChangedEvent<StaffMember> se) {
				checkButtons();
			}
		});

		grid.addListener(Events.BeforeEdit, new Listener<GridEvent<StaffMember>>() {
			@Override
			public void handleEvent(final GridEvent<StaffMember> be) {
				if (newStaff != null) {
					if (be.getRowIndex() != store.indexOf(newStaff)) {
						be.setCancelled(true);
						return;
					}					
				} 
			}
		});
		
		grid.addListener(Events.CellDoubleClick, new Listener<GridEvent<StaffMember>>() {
			@Override
			public void handleEvent(final GridEvent<StaffMember> be) {
				int col= be.getColIndex();
				if (newStaff != null) {
					return;
				}
				
				if ("groups".equals(cm.getColumnId(col))) {
					final int staffMemberId = be.getModel().getIdStaff();
					List<Integer> ids = Tools.getIdListFromString((String) be.getModel().get("id_groups"));
					final GroupSelectionDialog d = new GroupSelectionDialog(ids);
					d.getButtonById(Dialog.OK).addSelectionListener(new SelectionListener<ButtonEvent>() {
						@Override
						public void componentSelected(ButtonEvent ce) {
							Multitone.svc.updateMemberGroups(staffMemberId, d.getSelection(), new AsyncCallback<Void>() {									
								@Override
								public void onSuccess(Void arg0) {
									loader.load();
								}
								
								@Override
								public void onFailure(Throwable caught) {
									Tools.handleException("Falha ao associar membro aos grupos", caught);
								}
							});
						}
					});
					d.show();
				} else if ("tag".equals(cm.getColumnId(col))) {
					final Dialog d = new Dialog();
					final CentrakReaderPanel crp;
					d.setHeadingHtml("Tag");
					d.setSize(500,500);
					d.setLayout(new FitLayout());
					d.add(crp = new CentrakReaderPanel(grid.getSelectionModel().getSelectedItem()));
					d.setButtons("");
					d.setModal(true);
					d.addListener(Events.Hide, new Listener<BaseEvent>() {
						@Override
						public void handleEvent(BaseEvent be) {
							loader.load();
						}
					});
					d.show();
					crp.setActive(true);
				}
			}			
		});
		
		grid.addListener(Events.AfterEdit, new Listener<GridEvent<StaffMember>>() {
			@Override
			public void handleEvent(final GridEvent<StaffMember> be) {
				checkButtons();
			}
		});

		btnReset = new Button("Cancelar", new SelectionListener<ButtonEvent>() {  
			@Override  
			public void componentSelected(ButtonEvent ce) {  
				store.rejectChanges();
				if (newStaff != null) {
					store.remove(newStaff);
					newStaff = null;				
				}
				checkButtons();
			}  
		});
		btnSave = new Button("Salvar", new SelectionListener<ButtonEvent>() {  
			@Override  
			public void componentSelected(final ButtonEvent ce) {
				ce.getButton().setEnabled(false);
				if (newStaff == null) {
					List<RecordChange> changes = new ArrayList<RecordChange>();
					for (Record r : store.getModifiedRecords())
						for (String key : r.getChanges().keySet())
							changes.add(new RecordChange((Integer) r.getModel().get("id_staff_member"), key, r.getModel().get(key)));

					Multitone.svc.updateStaffMember(changes, new AsyncCallback<Void>() {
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
					Multitone.svc.createStaffMember(newStaff, new AsyncCallback<Integer>() {
						@Override
						public void onFailure(Throwable caught) {
							Tools.handleException("Falha ao criar agente", caught);
							ce.getButton().setEnabled(true);							
						}

						@Override
						public void onSuccess(Integer result) {
							ce.getButton().setEnabled(true);
							newStaff.setIdStaff(result);
							store.commitChanges();
							newStaff = null;
							checkButtons();
						}
					});
				}
			}  
		});

		btnAddnew = new Button("Novo", new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(ButtonEvent ce) {
				newStaff = new StaffMember();
				store.insert(newStaff, 0);
				grid.stopEditing(true);
				grid.startEditing(store.indexOf(newStaff), 1);
				checkButtons();
			}				
		});

		btnDelete = new Button("Excluir", new SelectionListener<ButtonEvent>() {			
			@Override
			public void componentSelected(ButtonEvent ce) {			
				MessageBox.confirm("Excluir agente", "Confirma a exclusão do agente selecionado?",
						new Listener<MessageBoxEvent>() {
					@Override
					public void handleEvent(MessageBoxEvent be) {
						if (!be.getButtonClicked().getItemId().equals("yes")) {
							btnDelete.setEnabled(true);
							return;
						}

						final int id = grid.getSelectionModel().getSelectedItem().getIdStaff();
						Multitone.svc.deleteStaffMember(id, new AsyncCallback<Void>() {
							@Override
							public void onFailure(Throwable caught) {
								Tools.handleException("Erro ao excluir agente", caught);
								btnDelete.setEnabled(true);
							}

							@Override
							public void onSuccess(Void result) {
								grid.getStore().remove(store.findModel("id_staff_member", id));
								checkButtons();
							}
						});
					}
				});
			}
		});

		btnPrint = new Button("Gerar PDF");
		Tools.setupPrintButton(btnPrint, store, ExportTypes.STAFF);
		
		btnExport = new Button("Exportar");
		Tools.setupExportButton(btnExport, store, ExportTypes.STAFF);
		
		btnImport = new Button("Importar", new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(ButtonEvent ce) {
				final StaffImportDialog dialog = new StaffImportDialog();
				dialog.show();
				dialog.addListener(Events.Hide, new Listener<BaseEvent>() {
					@Override
					public void handleEvent(BaseEvent be) {
						if (dialog.changed) {
							loader.load();
						}
					}
				});
			}			
		});
		
		btnGroups = new Button("Grupos", new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(ButtonEvent ce) {
				final StaffGroupsDialog dialog = new StaffGroupsDialog();
				dialog.show();
				dialog.addListener(Events.Hide, new Listener<BaseEvent>() {
					@Override
					public void handleEvent(BaseEvent be) {
//						if (dialog.changed) {
							loader.load();
//						}
					}
				});
			}
		});

		btnSave.setEnabled(false);
		btnReset.setEnabled(false);
		btnDelete.setEnabled(false);
		btnPrint.setEnabled(false);
		btnExport.setEnabled(false);		
		
		ContentPanel cp = new ContentPanel();
		cp.setBodyBorder(true);
		cp.setFrame(true);
		cp.setHeaderVisible(false);
		cp.setButtonAlign(HorizontalAlignment.CENTER);
		cp.setLayout(new FitLayout());

		cp.add(grid);		

		Tools.adjustGridColumns(grid, cp);
		
		final PagingToolBarEx toolBar = new PagingToolBarEx(grid);		
		toolBar.addComponent(btnSave);  
		toolBar.addComponent(btnReset);  
		toolBar.addComponent(btnAddnew);
		toolBar.addComponent(btnDelete);
		if (Multitone.user.getUserRights() != UserRights.AUXILIAR) toolBar.addComponent(btnImport);
		toolBar.addComponent(btnPrint);
		toolBar.addComponent(btnExport);
		if (Multitone.user.getUserRights() != UserRights.AUXILIAR) toolBar.addComponent(btnGroups);
		toolBar.bind(loader);
		cp.setBottomComponent(toolBar);
		
		top = new FilterBar(new FilterNotification() {			
			@Override
			public void filter() {
				toolBar.refresh();
			}
		});
		if (top.staffDevices.size() > 1) {
			cp.setTopComponent(top);
		}	
		
		Multitone.svc.getSetupData(Arrays.asList("handset_alarm_setup"), new AsyncCallback<Map<String,List<? extends BaseModel>>>() {			
			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Agentes - dados de configuração", caught);
			}

			@SuppressWarnings("unchecked")
			@Override
			public void onSuccess(Map<String, List<? extends BaseModel>> result) {
				
				storeAlarmSetup.add( (List<KeyValueModel>) result.get("handset_alarm_setup"));				
				toolBar.refresh();				
			}
		});

		return cp;

	}

	private void checkButtons() {
		boolean changesPending = grid.getStore().getModifiedRecords().size() > 0;
		if (changesPending || newStaff != null) {
			btnReset.setEnabled(true);
			btnSave.setEnabled(true);
			btnAddnew.setEnabled(false);
			btnDelete.setEnabled(false);
			Tools.setGridColumnEnabled(grid, false);
			btnPrint.setEnabled(false);
			btnExport.setEnabled(false);
			btnImport.setEnabled(false);
			btnGroups.setEnabled(false);
		}
		else {
			btnReset.setEnabled(false);
			btnSave.setEnabled(false);
			btnAddnew.setEnabled(true);
			StaffMember selected = grid.getSelectionModel().getSelectedItem();
			btnDelete.setEnabled(selected != null);
			Tools.setGridColumnEnabled(grid, true);
			btnPrint.setEnabled(true);
			btnImport.setEnabled(true);
			btnExport.setEnabled(true);
			btnGroups.setEnabled(true);
		}	
	}

}