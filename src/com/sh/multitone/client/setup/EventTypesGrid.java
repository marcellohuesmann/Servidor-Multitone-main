package com.sh.multitone.client.setup;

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
import com.extjs.gxt.ui.client.data.ModelData;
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
import com.extjs.gxt.ui.client.widget.ColorPalette;
import com.extjs.gxt.ui.client.widget.Composite;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.MessageBox;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.form.CheckBox;
import com.extjs.gxt.ui.client.widget.form.ComboBox.TriggerAction;
import com.extjs.gxt.ui.client.widget.form.NumberField;
import com.extjs.gxt.ui.client.widget.form.NumberPropertyEditor;
import com.extjs.gxt.ui.client.widget.form.SimpleComboBox;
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
import com.extjs.gxt.ui.client.widget.layout.CenterLayout;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.extjs.gxt.ui.client.widget.toolbar.ToolBar;
import com.google.gwt.user.client.Element;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.ExportSettings.ExportTypes;
import com.sh.multitone.shared.KeyValueModel;
import com.sh.multitone.shared.RecordChange;
import com.sh.multitone.shared.EventType;
import com.sh.multitone.shared.EventType.ServiceEvents;
import com.sh.multitone.shared.User.UserRights;

@SuppressWarnings("deprecation")
public class EventTypesGrid extends Composite {
	public EditorGrid<EventType> grid;

	private Button btnReset;
	private Button btnSave;
	private Button btnDelete;
	private Button btnAddnew;
	private Button btnCategories;
	private Button btnPrint;
	private Button btnExport;

	private EventType newEventType = null;

	public EventTypesGrid() {				
		initComponent(createGrid());
	}

	private ContentPanel createGrid() {
		RpcProxy<ListLoadResult<EventType>> proxy = new RpcProxy<ListLoadResult<EventType>>() {
			@Override
			public void load(Object loadConfig, final AsyncCallback<ListLoadResult<EventType>> callback) {
				Multitone.svc.getEventTypes((ListLoadConfig) loadConfig, new AsyncCallback<ListLoadResult<EventType>>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Tipos de eventos", caught);
						callback.onFailure(caught);
					}

					@Override
					public void onSuccess(ListLoadResult<EventType> result) {
						callback.onSuccess(result);
						btnPrint.setEnabled(!result.getData().isEmpty());
						btnExport.setEnabled(!result.getData().isEmpty());
					}

				});
			}
		};

		final ListLoader<ListLoadResult<EventType>> loader = new BaseListLoader<ListLoadResult<EventType>>(proxy);
		loader.setRemoteSort(true);
		loader.setSortField("id_event_type");
		loader.setSortDir(SortDir.ASC);

		final ListStore<EventType> store = new ListStore<EventType>(loader);

		List<ColumnConfig> configs = new ArrayList<ColumnConfig>();		

		ColumnConfig column = new ColumnConfig("id_event_type", "ID", 50);
		configs.add(column);

		final ListStore<KeyValueModel> storeCategories = new ListStore<KeyValueModel>();
		column = Tools.createComboEditorColumn("id_event_category", "Categoria", 120, false, storeCategories);
		column.setRenderer(new GridCellRenderer<EventType>() {
			@Override
			public Object render(EventType model, String property, ColumnData config, int rowIndex, int colIndex, ListStore<EventType> store, Grid<EventType> grid) {
				Integer id = model.get("id_event_category");
				if (id == null)
					return "";

				KeyValueModel m = storeCategories.findModel("id", id);
				if (m == null)
					return null;
				return m.getValue();
			}
		});		
		configs.add(column);

		column = new ColumnConfig("priority", "Prioridade", 80);
		final SimpleComboBox<Integer> cboPriority = new SimpleComboBox<Integer>();
		cboPriority.setAllowBlank(false);
		cboPriority.setTriggerAction(TriggerAction.ALL);
		cboPriority.setForceSelection(true);
		for (int i = 1 ; i < EventType.MAX_PRIORITY; i++)
			cboPriority.add(i);
		cboPriority.setEditable(false);
		CellEditor editor = new CellEditor(cboPriority) {
			@Override
			public Object preProcessValue(Object value) {
				if (value == null) {
					return value;
				}
				return cboPriority.findModel((Integer) value);
			}

			@Override
			public Object postProcessValue(Object value) {
				if (value == null) {
					return value;
				}
				return ((ModelData) value).get("value");
			}
		};
		column.setEditor(editor);
		configs.add(column);

		column = new ColumnConfig("event_type", "Tipo de evento", 200);
		TextField<String> textField = new TextField<String>();
		textField.setAllowBlank(false);
		column.setEditor(new CellEditor(textField));
		configs.add(column);

		final ListStore<KeyValueModel> storeServiceEvents = new ListStore<KeyValueModel>();
		storeServiceEvents.add(new KeyValueModel(null, "[Desabilitado]"));
		for (ServiceEvents e : ServiceEvents.values()) {
			storeServiceEvents.add(new KeyValueModel(e.id, e.desc));
		}
		column = Tools.createComboEditorColumn("id_mv_event", "Serviços", 120, true, storeServiceEvents);
		column.setRenderer(new GridCellRenderer<ModelData>() {
			@Override
			public Object render(ModelData model, String property, ColumnData config, int rowIndex, int colIndex, ListStore<ModelData> store, Grid<ModelData> grid) {
				Integer id = model.get("id_mv_event");
				if (id == null)
					return "";
				KeyValueModel m = storeServiceEvents.findModel("id", id);
				if (m == null)
					return null;
				return m.getValue();
			}
		});		
		configs.add(column);

		if (Multitone.session.isRauland()) {
			column = new ColumnConfig("r4", "Rauland", 200);
			textField = new TextField<String>();
			textField.setAllowBlank(true);
			column.setEditor(new CellEditor(textField));
			configs.add(column);
		}
		
		if (Multitone.session.isHl7()) {
			column = new ColumnConfig("hl7", "HL7", 150);
			textField = new TextField<String>();
			textField.setAllowBlank(true);
			column.setEditor(new CellEditor(textField));
			configs.add(column);
		}
		
		if (Multitone.session.isFreeswitch()) {
			column = new ColumnConfig("extension", "Ramal", 150);
			textField = new TextField<String>();
			textField.setAllowBlank(true);
			column.setEditor(new CellEditor(textField));
			configs.add(column);
		}
		
		if (Multitone.session.isSmartHospitality()) {
			column = new ColumnConfig("smart_hospitality", "Smart Hospitality", 150);
			textField = new TextField<String>();
			textField.setAllowBlank(true);
			column.setEditor(new CellEditor(textField));
			configs.add(column);
		}
		
		if (Multitone.session.isFreeswitch() && Multitone.session.isRauland()) {
			column = new ColumnConfig("r5k_dtmf", "Rauland DTMF", 150);
			column.setAlignment(HorizontalAlignment.CENTER);
			textField = new TextField<String>();
			textField.setAllowBlank(true);
			textField.setMaxLength(1);
			textField.setRegex("[1-4]");
			textField.setAutoValidate(true);
			textField.getMessages().setRegexText("Valores válidos: 1-4");
			column.setEditor(new CellEditor(textField));
			configs.add(column);			
		}

		column = new CheckColumnConfig("preferred", "Preferencial", 80);
		column.setAlignment(HorizontalAlignment.CENTER);
		column.setEditor(new CellEditor(new CheckBox()));
		configs.add(column);
		
		column = new ColumnConfig("timeout", "Timeout (s)", 80);
		NumberField numberField = new NumberField();
		numberField.setPropertyEditor(new NumberPropertyEditor(Integer.class));
		numberField.setMinValue(1);
		numberField.setMaxValue(Integer.MAX_VALUE);
		numberField.getMessages().setMinText("O valor mínimo para o campo é 1");
		numberField.getMessages().setMaxText("O valor máximo para o campo é " + Integer.MAX_VALUE);
		numberField.setAutoValidate(true);
		numberField.setAllowBlank(true);
		column.setEditor(new CellEditor(numberField));
		configs.add(column);
		
		column = new ColumnConfig("background", "Cor", 200);
		column.setRenderer(new GridCellRenderer<EventType>() {
			@Override
			public Object render(EventType model, String property,
					ColumnData config, int rowIndex, int colIndex,
					ListStore<EventType> store, Grid<EventType> grid) {
				if (model.getBackground() == null)
					return null;
				return "<span style=\"width: 100px; text-align: center; display: block; color: " + model.getColor() + "; background:" + model.getBackground() + "\">" + model.getBackground() + "</span>";
			}
		});
		configs.add(column);

		ColumnModel cm = new ColumnModel(configs);

		grid = new EditorGrid<EventType>(store, cm);
		grid.disableTextSelection(false);
		grid.getView().setForceFit(true);
		grid.getView().setEmptyText("Não há dados a exibir");
		grid.setBorders(true);
		grid.setStripeRows(true);
		grid.setColumnLines(true);
		grid.setAutoExpandColumn("event_type");		
		Tools.disallowHideColumns(grid);		

		grid.setSelectionModel(new GridSelectionModel<EventType>());  
		grid.getSelectionModel().addSelectionChangedListener(new SelectionChangedListener<EventType>() {			
			@Override
			public void selectionChanged(SelectionChangedEvent<EventType> se) {
				checkButtons();
			}
		});

		grid.addListener(Events.CellDoubleClick,  new Listener<GridEvent<EventType>>() {
			@Override
			public void handleEvent(GridEvent<EventType> be) {
				if (Multitone.user.getUserRights() != UserRights.ADMIN) return;

				String property = grid.getColumnModel().getColumn(be.getColIndex()).getDataIndex();

				if (property.equals("background")) {
					if (newEventType != null) {
						if (be.getRowIndex() != store.indexOf(newEventType)) {
							be.setCancelled(true);
							return;
						}					
					}

					final ColorPalette palette = new ColorPalette();
					if (grid.getSelectionModel().getSelectedItem().getBackground() != null)
						palette.setValue(grid.getSelectionModel().getSelectedItem().getBackground());
					ContentPanel p = new ContentPanel();
					p.add(palette);
					p.setHeaderVisible(false);
					Dialog d = new Dialog();
					d.setLayout(new CenterLayout());
					d.setSize(200, 200);
					d.setButtons(Dialog.OKCANCEL);
					d.getButtonBar().setAlignment(HorizontalAlignment.CENTER);
					d.setHeadingText("Selecione a cor do evento");
					d.add(p);
					d.setHideOnButtonClick(true);
					d.setModal(true);					
					d.show();					
					d.alignTo((Element) grid.getView().getCell(be.getRowIndex(), be.getColIndex()), "bl", new int[] {0, 0});					
					d.getButtonById(Dialog.OK).addSelectionListener(new SelectionListener<ButtonEvent>() {
						@Override
						public void componentSelected(ButtonEvent ce) {
							if (palette.getValue() == null)
								return;

							Record rec = grid.getStore().getRecord(grid.getSelectionModel().getSelectedItem());
							rec.beginEdit();
							rec.set("color", Tools.getContrastColor(palette.getValue()));
							rec.set("background", "#" + palette.getValue());
							rec.endEdit();
							checkButtons();

						}
					});
				}
			}			
		});

		grid.addListener(Events.BeforeEdit, new Listener<GridEvent<EventType>>() {
			@Override
			public void handleEvent(final GridEvent<EventType> be) {
				if (Multitone.user.getUserRights() != UserRights.ADMIN) {
					be.setCancelled(true);
				} else if (newEventType != null) {
					if (be.getRowIndex() != store.indexOf(newEventType)) {
						be.setCancelled(true);
						return;
					} 
				} else if (be.getRecord().get("id_event_type").equals(EventType.EVENT_AP) &&
						!be.getProperty().equals("event_type") &&
						!be.getProperty().equals("id_event_category") &&
						!be.getProperty().equals("extension") &&
						!be.getProperty().equals("priority") &&
						!be.getProperty().equals("timeout")) {
					be.setCancelled(true);
					return;
				}
			}
		});
		grid.addListener(Events.AfterEdit, new Listener<GridEvent<EventType>>() {
			@Override
			public void handleEvent(final GridEvent<EventType> be) {
				checkButtons();
			}
		});

		btnReset = new Button("Cancelar", new SelectionListener<ButtonEvent>() {  
			@Override  
			public void componentSelected(ButtonEvent ce) {  
				store.rejectChanges();
				if (newEventType != null) {
					store.remove(newEventType);
					newEventType = null;				
				}
				checkButtons();
			}  
		});
		btnSave = new Button("Salvar", new SelectionListener<ButtonEvent>() {  
			@Override  
			public void componentSelected(final ButtonEvent ce) {
				ce.getButton().setEnabled(false);
				if (newEventType == null) {
					List<RecordChange> changes = new ArrayList<RecordChange>();
					for (Record r : store.getModifiedRecords())
						for (String key : r.getChanges().keySet())
							changes.add(new RecordChange((Integer) r.getModel().get("id_event_type"), key, r.getModel().get(key)));

					Multitone.svc.updateEventTypes(changes, new AsyncCallback<Void>() {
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
					Multitone.svc.createEventType(newEventType, new AsyncCallback<Integer>() {
						@Override
						public void onFailure(Throwable caught) {
							Tools.handleException("Falha ao criar tipo de evento", caught);
							ce.getButton().setEnabled(true);							
						}

						@Override
						public void onSuccess(Integer result) {
							ce.getButton().setEnabled(true);
							newEventType.setIdEventType(result);
							store.commitChanges();
							grid.getSelectionModel().deselectAll();
							grid.getSelectionModel().select(false, newEventType);
							newEventType = null;
							checkButtons();
						}
					});
				}
			}  
		});

		btnAddnew = new Button("Novo", new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(ButtonEvent ce) {
				newEventType = new EventType();
				store.insert(newEventType, 0);
				grid.stopEditing(true);
				grid.startEditing(store.indexOf(newEventType), 1);
				checkButtons();
			}				
		});

		btnDelete = new Button("Excluir", new SelectionListener<ButtonEvent>() {			
			@Override
			public void componentSelected(ButtonEvent ce) {			
				MessageBox.confirm("Excluir tipo de evento", "Confirma a exclusão do tipo de evento selecionado?", new Listener<MessageBoxEvent>() {
					@Override
					public void handleEvent(MessageBoxEvent be) {
						if (!be.getButtonClicked().getItemId().equals("yes")) {
							btnDelete.setEnabled(true);
							return;
						}

						final int id = grid.getSelectionModel().getSelectedItem().getIdEventType();
						Multitone.svc.deleteEventType(id, new AsyncCallback<Void>() {

							@Override
							public void onFailure(Throwable caught) {
								Tools.handleException("Erro ao excluir tipo de evento", caught);
								btnDelete.setEnabled(true);
							}

							@Override
							public void onSuccess(Void result) {
								grid.getStore().remove(store.findModel("id_event_type", id));
								btnDelete.setEnabled(true);
								checkButtons();
							}
						});
					}
				});
			}
		});

		btnCategories = new Button("Categorias", new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(ButtonEvent ce) {
				final EventCategoriesDialog d = new EventCategoriesDialog();
				d.addListener(Events.Hide, new Listener<ComponentEvent>() {
					@Override
					public void handleEvent(ComponentEvent be) {
						Multitone.svc.getSetupData(Arrays.asList("event_categories"), new AsyncCallback<Map<String,List<? extends BaseModel>>>() {
							@Override
							public void onFailure(Throwable caught) {
								Tools.handleException("Tipos de eventos", caught);
							}

							@SuppressWarnings("unchecked")
							@Override
							public void onSuccess(Map<String, List<? extends BaseModel>> result) {
								storeCategories.removeAll();
								List<KeyValueModel> categories = (List<KeyValueModel>) result.get("event_categories");
								for (KeyValueModel kv : categories) {
									storeCategories.add(kv);
								}				
								loader.load();
							}
						});
					}
				});
				d.show();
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
		
		ContentPanel cp = new ContentPanel();
		cp.setBodyBorder(true);
		cp.setFrame(true);
		cp.setHeaderVisible(false);
		cp.setButtonAlign(HorizontalAlignment.CENTER);
		cp.setLayout(new FitLayout());

		cp.add(grid);

		ToolBar bar = new ToolBar();
		bar.setAlignment(HorizontalAlignment.CENTER);
		if (Multitone.user.getUserRights() == UserRights.ADMIN) {
			if (Multitone.session.isMobile()) {
				Button btnReasons = new Button("Motivos de resposta", new SelectionListener<ButtonEvent>() {			
					@Override
					public void componentSelected(ButtonEvent ce) {
						MsfStateReasonsDialog d = new MsfStateReasonsDialog();
						d.show();
					}
				});
				bar.add(btnReasons);
			}
			bar.add(btnCategories);
			bar.add(btnSave);  
			bar.add(btnReset);  
			bar.add(btnAddnew);
			bar.add(btnDelete);			
		}
		bar.add(btnPrint);
//		bar.add(btnExport);

		cp.setBottomComponent(bar);
		
		Multitone.svc.getSetupData(Arrays.asList("event_categories"), new AsyncCallback<Map<String,List<? extends BaseModel>>>() {
			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Tipos de eventos", caught);
			}

			@SuppressWarnings("unchecked")
			@Override
			public void onSuccess(Map<String, List<? extends BaseModel>> result) {
				List<KeyValueModel> categories = (List<KeyValueModel>) result.get("event_categories");
				for (KeyValueModel kv : categories) {
					storeCategories.add(kv);
				}				
				loader.load();
			}
		});

		return cp;

	}

	private void checkButtons() {
		boolean changesPending = grid.getStore().getModifiedRecords().size() > 0;
		if (changesPending || newEventType != null) {			
			btnReset.setEnabled(true);
			btnSave.setEnabled(true);
			btnAddnew.setEnabled(false);
			btnDelete.setEnabled(false);
			btnPrint.setEnabled(false);
			btnCategories.setEnabled(false);
			Tools.setGridColumnEnabled(grid, false);
		}
		else {
			btnReset.setEnabled(false);
			btnSave.setEnabled(false);
			btnAddnew.setEnabled(true);
			btnCategories.setEnabled(true);
			EventType selected = grid.getSelectionModel().getSelectedItem();
			if (selected == null || selected.getIdEventType() == EventType.EVENT_AP)
				btnDelete.setEnabled(false);
			else
				btnDelete.setEnabled(true);
			Tools.setGridColumnEnabled(grid, true);
			btnPrint.setEnabled(false);
		}	
	}

}