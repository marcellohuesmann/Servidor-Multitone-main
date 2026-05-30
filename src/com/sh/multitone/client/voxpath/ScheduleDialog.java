package com.sh.multitone.client.voxpath;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.Style.LayoutRegion;
import com.extjs.gxt.ui.client.Style.SelectionMode;
import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.GridEvent;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.MessageBoxEvent;
import com.extjs.gxt.ui.client.event.SelectionChangedEvent;
import com.extjs.gxt.ui.client.event.SelectionChangedListener;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.event.TabPanelEvent;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.store.Record;
import com.extjs.gxt.ui.client.widget.Component;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.LayoutContainer;
import com.extjs.gxt.ui.client.widget.MessageBox;
import com.extjs.gxt.ui.client.widget.TabItem;
import com.extjs.gxt.ui.client.widget.TabPanel;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.form.DateField;
import com.extjs.gxt.ui.client.widget.grid.CellEditor;
import com.extjs.gxt.ui.client.widget.grid.ColumnConfig;
import com.extjs.gxt.ui.client.widget.grid.ColumnData;
import com.extjs.gxt.ui.client.widget.grid.ColumnModel;
import com.extjs.gxt.ui.client.widget.grid.EditorGrid;
import com.extjs.gxt.ui.client.widget.grid.Grid;
import com.extjs.gxt.ui.client.widget.grid.GridCellRenderer;
import com.extjs.gxt.ui.client.widget.grid.GridSelectionModel;
import com.extjs.gxt.ui.client.widget.layout.BorderLayout;
import com.extjs.gxt.ui.client.widget.layout.BorderLayoutData;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.google.gwt.dom.client.Element;
import com.google.gwt.i18n.client.DateTimeFormat;
import com.google.gwt.user.client.Window;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.voxpath.Holiday;
import com.sh.multitone.shared.voxpath.HolidayOverwrite;
import com.sh.multitone.shared.voxpath.TimeTable;

public class ScheduleDialog extends Dialog {

	private static final String[] WD = {"Domingo", "Segunda-feira", "Terça-feira", "Quarta-feira", "Quinta-feira", "Sexta-feira", "Sábado"};
		
	public ScheduleDialog() {
		setHeadingHtml("Horários de atendimento");
		setModal(true);
		setResizable(true);
		setButtonAlign(HorizontalAlignment.CENTER);
		setHideOnButtonClick(true);
		setClosable(VoxPathPanel.readOnly);
		setButtons(VoxPathPanel.readOnly ? "" : Dialog.CLOSE);
		setSize(Math.min(Window.getClientWidth() - 60, 900),300);
		setLayout(new FitLayout());
		TabPanel tabs = new TabPanel();
		tabs.add(getTimeTable());
		tabs.add(getHolidays());
		
		ContentPanel cp = new ContentPanel();
		cp.setLayout(new FitLayout());
		cp.setHeaderVisible(false);
		cp.setBodyBorder(false);
		cp.setBorders(false);
		cp.add(tabs);
				
		add(cp);
	}
	
	private TabItem getTimeTable() {
		GridCellRenderer<ModelData> renderer = new GridCellRenderer<ModelData>() {
			@Override
			public Object render(ModelData model, String property,
					ColumnData config, int rowIndex, int colIndex,
					ListStore<ModelData> store, Grid<ModelData> grid) {
				if (property.startsWith("w")) {
					return model.get(property) == null ? "Sem expediente" : model.get(property);
				}
				return null;
			}
		};
		
		List<ColumnConfig> configs = new ArrayList<ColumnConfig>();
		
		ColumnConfig config = new ColumnConfig("id", "", 50);
		configs.add(config);
		
		config = new ColumnConfig("key", "Chave", 100);
		config.setEditor(new CellEditor(Tools.createTextField(null, null, false, false)));
		configs.add(config);
		
		for (int i = 0; i < WD.length; i++) {
			config = new ColumnConfig("w" + i, WD[i], 150);
			config.setRenderer(renderer);
			config.setAlignment(HorizontalAlignment.CENTER);
			config.setEditor(new CellEditor(new TimeField()));
			configs.add(config);
		}
		
		ColumnModel cm = new ColumnModel(configs);
		final ListStore<ModelData> store = new ListStore<ModelData>();
		
		final EditorGrid<ModelData> grid = new EditorGrid<ModelData>(store, cm);
		grid.setStripeRows(true);
		grid.setAutoExpandColumn("key");
		grid.getView().setForceFit(true);
		Tools.disallowHideColumns(grid);
		
		final Button btnAdd = new Button("Adicionar");
		final Button btnRemove = new Button("Remover");
		btnRemove.setEnabled(false);
		
		final GridSelectionModel<ModelData> sm = new GridSelectionModel<ModelData>();
		grid.setSelectionModel(sm);
		sm.setSelectionMode(SelectionMode.SINGLE);
		sm.addSelectionChangedListener(new SelectionChangedListener<ModelData>() {			
			@Override
			public void selectionChanged(SelectionChangedEvent<ModelData> se) {
				btnRemove.setEnabled(sm.getSelectedItem() != null);
			}
		});
		
		
		SelectionListener<ButtonEvent> listener = new SelectionListener<ButtonEvent>() {			
			@Override
			public void componentSelected(final ButtonEvent ce) {
				if (ce.getSource() == btnAdd) {
					ce.getButton().setEnabled(false);
					Multitone.voxpath.createTimeTable(new AsyncCallback<TimeTable>() {
						@Override
						public void onFailure(Throwable caught) {
							Tools.handleException("Falha ao criar expediente semanal", caught);
							ce.getButton().setEnabled(true);
						}

						@Override
						public void onSuccess(TimeTable result) {
							ModelData m = result.toModel();
							store.add(m);
							sm.select(m, false);
							Element e = grid.getView().getRow(m);
							int r = grid.getView().findRowIndex(e);
							grid.getView().ensureVisible(r, 0, false);
							ce.getButton().setEnabled(true);
						}
					});
				} else if (ce.getSource() == btnRemove) {
					MessageBox.confirm("Excluir expediente semanal", "Confirma a exclusão do expediente semanal selecionado?", 
							new Listener<MessageBoxEvent>() {							
						@Override
						public void handleEvent(MessageBoxEvent be) {
							if (be.getButtonClicked() != be.getDialog().getButtonById(Dialog.YES)) return;
							
							ce.getButton().setEnabled(false);
							TimeTable tt = sm.getSelectedItem().get("tt");
							Multitone.voxpath.deleteTimeTable(tt.idTimeTable, new AsyncCallback<Void>() {
								@Override
								public void onFailure(Throwable caught) {
									Tools.handleException("Falha ao excluir expediente semanal", caught);
									ce.getButton().setEnabled(true);						
								}
								@Override
								public void onSuccess(Void result) {
									store.remove(sm.getSelectedItem());
								}
							});
							
						}
					});								
				}
				
			}
		};
		
		btnAdd.addSelectionListener(listener);
		btnRemove.addSelectionListener(listener);
		
		grid.addListener(Events.BeforeEdit, new Listener<GridEvent<ModelData>>() {
			@Override
			public void handleEvent(GridEvent<ModelData> be) {
				be.setCancelled(VoxPathPanel.readOnly);
			}			
		});
		
		grid.addListener(Events.AfterEdit, new Listener<GridEvent<ModelData>>() {
			@Override
			public void handleEvent(GridEvent<ModelData> be) {
				store.commitChanges();
				TimeTable tt = be.getModel().get("tt");
				tt.fromModel(be.getModel());
				
				Multitone.voxpath.updateTimeTable(tt, new AsyncCallback<Void>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Falha ao atualizar expediente semanal", caught);
					}
					@Override
					public void onSuccess(Void result) {
					}
				});
			}
		});
		
		TabItem item = new TabItem("Expediente semanal");
		item.setLayout(new FitLayout());
		item.setBorders(false);
		item.add(grid);
		
		item.addListener(Events.Select, new Listener<TabPanelEvent>() {
			@Override
			public void handleEvent(TabPanelEvent be) {
				replaceButtons(btnRemove, btnAdd);
				Multitone.voxpath.retrieveTimeTables(new AsyncCallback<List<TimeTable>>() {					
					@Override
					public void onSuccess(List<TimeTable> result) {
						store.removeAll();
						for (TimeTable tt : result) {
							store.add(tt.toModel());
						}
					}
					
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Falha ao obter expediente semanal", caught);
					}
				});
			}
		});
		return item;
	}
	
	
	private TabItem getHolidays() {
		GridCellRenderer<ModelData> renderer = new GridCellRenderer<ModelData>() {
			@Override
			public Object render(ModelData model, String property,
					ColumnData config, int rowIndex, int colIndex,
					ListStore<ModelData> store, Grid<ModelData> grid) {
				if (property.equals("w")) {
					DateTimeFormat dtf = DateTimeFormat.getFormat("c");
					String w = dtf.format((Date) model.get("date"));
					return WD[Integer.parseInt(w)];
				} else if (property.equals("date")) {
					DateTimeFormat dtf = DateTimeFormat.getFormat("dd/MM/yyyy");
					return dtf.format((Date) model.get(property));
				}
				return null;
			}
		};
		
		List<ColumnConfig> configs = new ArrayList<ColumnConfig>();
		
		ColumnConfig config = new ColumnConfig("id", "", 40);
		configs.add(config);
		
		config = new ColumnConfig("holiday", "Feriado", 100);
		config.setEditor(new CellEditor(Tools.createTextField(null, null, true, false)));
		configs.add(config);
		
		config = new ColumnConfig("date", "Data", 50);
		config.setRenderer(renderer);
		config.setAlignment(HorizontalAlignment.CENTER);
		config.setEditor(new CellEditor(new DateField()));
		configs.add(config);
		
		config = new ColumnConfig("w", "Dia da semana", 50);
		config.setRenderer(renderer);
		config.setAlignment(HorizontalAlignment.CENTER);
		configs.add(config);

		config = new ColumnConfig("msg", "Mensagem", 100);
		final FileTextField msgField = new FileTextField(new Button("..."), false);
		msgField.setAbsolutePath(true);
		msgField.setAllowBlank(true);
		config.setEditor(new CellEditor(msgField));
		configs.add(config);

		ColumnModel cm = new ColumnModel(configs);
		final ListStore<ModelData> store = new ListStore<ModelData>();
		
		final EditorGrid<ModelData> grid = new EditorGrid<ModelData>(store, cm);
		grid.setStripeRows(true);
		grid.setAutoExpandColumn("holiday");
		grid.getView().setForceFit(true);
		Tools.disallowHideColumns(grid);
		
		final Button btnAdd = new Button("Adicionar");
		final Button btnRemove = new Button("Remover");
		final Button btnImport = new Button("Importar");
		btnRemove.setEnabled(false);
		
		final GridSelectionModel<ModelData> sm = new GridSelectionModel<ModelData>();
		grid.setSelectionModel(sm);
		sm.setSelectionMode(SelectionMode.SINGLE);
		sm.addSelectionChangedListener(new SelectionChangedListener<ModelData>() {			
			@Override
			public void selectionChanged(SelectionChangedEvent<ModelData> se) {
				btnRemove.setEnabled(sm.getSelectedItem() != null);
			}
		});
				
		SelectionListener<ButtonEvent> listener = new SelectionListener<ButtonEvent>() {			
			@Override
			public void componentSelected(final ButtonEvent ce) {
				if (ce.getSource() == btnAdd) {
					ce.getButton().setEnabled(false);
					Multitone.voxpath.createHoliday(new AsyncCallback<Holiday>() {
						@Override
						public void onFailure(Throwable caught) {
							Tools.handleException("Falha ao criar feriado", caught);
							ce.getButton().setEnabled(true);
						}

						@Override
						public void onSuccess(Holiday result) {
							ModelData m = result.toModel();
							store.add(m);
							sm.select(m, false);
							Element e = grid.getView().getRow(m);
							int r = grid.getView().findRowIndex(e);
							grid.getView().ensureVisible(r, 0, false);
							ce.getButton().setEnabled(true);
						}
					});
				} else if (ce.getSource() == btnRemove) {
					MessageBox.confirm("Excluir feriado", "Confirma a exclusão do feriado selecionado?", 
							new Listener<MessageBoxEvent>() {							
						@Override
						public void handleEvent(MessageBoxEvent be) {
							if (be.getButtonClicked() != be.getDialog().getButtonById(Dialog.YES)) return;
							
							ce.getButton().setEnabled(false);							
							Holiday h = sm.getSelectedItem().get("h");
							Multitone.voxpath.deleteHoliday(h.idHoliday, new AsyncCallback<Void>() {
								@Override
								public void onFailure(Throwable caught) {
									Tools.handleException("Falha ao excluir feriado", caught);
									ce.getButton().setEnabled(true);						
								}
								@Override
								public void onSuccess(Void result) {
									store.remove(sm.getSelectedItem());
								}
							});
							
						}
					});								
				} else if (ce.getSource() == btnImport) {
					MessageBox.prompt("Importar feriados", "Informe o ano (4 dígitos)", new Listener<MessageBoxEvent>() {						
						@SuppressWarnings("deprecation")
						@Override
						public void handleEvent(MessageBoxEvent be) {
							if (be.getButtonClicked() != be.getDialog().getButtonById(Dialog.OK)) return;
							
							Integer year = null;
							try { year = Integer.parseInt(be.getValue()); } catch (Exception e) { }
							if (year == null || year < new Date().getYear() || be.getValue().length() != 4) {
								MessageBox.alert("Importar feriados", "O ano informado não é válido", null);
								return;
							}
							
							ce.getButton().setEnabled(false);
							Multitone.voxpath.importHolidays(year, new AsyncCallback<List<Holiday>>() {
								@Override
								public void onFailure(Throwable caught) {
									Tools.handleException("Falha ao importar feriados", caught);
									ce.getButton().setEnabled(true);
								}

								@Override
								public void onSuccess(List<Holiday> result) {
									store.removeAll();
									for (Holiday h : result) {
										store.add(h.toModel());
									}							
									ce.getButton().setEnabled(true);
								}							
							});
						}
					});
				}
				
			}
		};
		
		btnAdd.addSelectionListener(listener);
		btnRemove.addSelectionListener(listener);
		btnImport.addSelectionListener(listener);
		
		grid.addListener(Events.BeforeEdit, new Listener<GridEvent<ModelData>>() {
			@Override
			public void handleEvent(GridEvent<ModelData> be) {
				be.setCancelled(VoxPathPanel.readOnly);
			}			
		});

		grid.addListener(Events.AfterEdit, new Listener<GridEvent<ModelData>>() {
			@Override
			public void handleEvent(GridEvent<ModelData> be) {
				store.commitChanges();
				Holiday h = be.getModel().get("h");
				h.fromModel(be.getModel());
				
				Multitone.voxpath.updateHoliday(h, new AsyncCallback<Void>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Falha ao atualizar feriado", caught);
					}
					@Override
					public void onSuccess(Void result) {
					}
				});
			}
		});
		
		LayoutContainer lc = new LayoutContainer(new BorderLayout());
		lc.add(grid, new BorderLayoutData(LayoutRegion.CENTER));
		
		Grid<ModelData> g = getHolidayOverwrite(sm);
		BorderLayoutData eastData = new BorderLayoutData(LayoutRegion.EAST);
		eastData.setSize(0.35f);
		lc.add(g, eastData);
		
		TabItem item = new TabItem("Feriados");
		item.setLayout(new FitLayout());
		item.setBorders(false);
		item.add(lc);
		
		item.addListener(Events.Select, new Listener<TabPanelEvent>() {
			@Override
			public void handleEvent(TabPanelEvent be) {
				replaceButtons(btnImport, btnRemove, btnAdd);

				Multitone.voxpath.retrieveHolidays(new AsyncCallback<List<Holiday>>() {					
					@Override
					public void onSuccess(List<Holiday> result) {
						store.removeAll();
						for (Holiday h : result) {
							store.add(h.toModel());
						}
					}
					
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Falha ao obter feriados", caught);
					}
				});
			}
		});
		return item;
	}
		
	private Grid<ModelData> getHolidayOverwrite(final GridSelectionModel<ModelData> sm) {
		GridCellRenderer<ModelData> renderer = new GridCellRenderer<ModelData>() {
			@Override
			public Object render(ModelData model, String property,
					ColumnData config, int rowIndex, int colIndex,
					ListStore<ModelData> store, Grid<ModelData> grid) {
				if (property.equals("overwrite")) {
					return model.get(property) == null ? "Sem expediente" : model.get(property);
				} else if (property.equals("msg")) {
					String msg = model.get(property);
					if (msg == null) {
						return "[Usar padrão]";
					} else if (msg.isEmpty()) {
						return "[Não reproduzir]";
					}
				}
				return null;
			}
		};
		
		List<ColumnConfig> configs = new ArrayList<ColumnConfig>();
		
		ColumnConfig config = new ColumnConfig("id", "", 40);
		configs.add(config);
		
		config = new ColumnConfig("key", "Chave", 100);
		configs.add(config);
		
		config = new ColumnConfig("overwrite", 100);
		config.setRenderer(renderer);
		config.setAlignment(HorizontalAlignment.CENTER);
		config.setEditor(new CellEditor(new TimeField()));
		configs.add(config);
		
		config = new ColumnConfig("msg", "Mensagem", 100);
		config.setToolTip("Informe um hífen \"-\" para não reproduzir a mensagem do feriado");
		config.setRenderer(renderer);
		final FileTextField msgField = new FileTextField(new Button("..."), false);
		msgField.setAbsolutePath(true);
		msgField.setAllowBlank(true);
		config.setEditor(new CellEditor(msgField));
		configs.add(config);
		
		ColumnModel cm = new ColumnModel(configs);
		final ListStore<ModelData> store = new ListStore<ModelData>();
		
		final EditorGrid<ModelData> grid = new EditorGrid<ModelData>(store, cm);
		grid.setStripeRows(true);
		grid.setAutoExpandColumn("key");
		grid.getView().setForceFit(true);
		grid.getView().setEmptyText("Selecione um feriado");
		Tools.disallowHideColumns(grid);
								
		grid.addListener(Events.BeforeEdit, new Listener<GridEvent<ModelData>>() {
			@Override
			public void handleEvent(GridEvent<ModelData> be) {
				be.setCancelled(VoxPathPanel.readOnly);
			}			
		});

		grid.addListener(Events.AfterEdit, new Listener<GridEvent<ModelData>>() {
			@Override
			public void handleEvent(GridEvent<ModelData> be) {
				for (Record r : store.getModifiedRecords()) {
					if (r.getPropertyNames().contains("msg")) {
						String m = (String) r.get("msg");
						if (m != null && m.trim().equals("-")) {
							r.set("msg", "");
						}
					}
				}
				store.commitChanges();
				HolidayOverwrite ho = be.getModel().get("ho");
				ho.fromModel(be.getModel());
				
				Multitone.voxpath.updateTimeTableHoliday(ho, new AsyncCallback<Void>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Falha ao atualizar expediente do feriado", caught);
					}
					@Override
					public void onSuccess(Void result) {
					}
				});
			}
		});
				
		sm.addSelectionChangedListener(new SelectionChangedListener<ModelData>() {
			@Override
			public void selectionChanged(SelectionChangedEvent<ModelData> se) {
				ModelData m = se.getSelectedItem();
				if (m == null) {
					store.removeAll();
					return;
				}
				Holiday h = m.get("h");
				Multitone.voxpath.retrieveTimeTableHolidays(h.idHoliday, new AsyncCallback<List<HolidayOverwrite>>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Falha ao obter expedientes do feriado", caught);
					}

					@Override
					public void onSuccess(List<HolidayOverwrite> result) {
						store.removeAll();
						for (HolidayOverwrite ho : result) {
							store.add(ho.toModel());
						}
					}
				});
				
			}
		});
		
		return grid;
	}
	

	private void replaceButtons(Button ... buttons) {
		if (VoxPathPanel.readOnly) return;
		while (getButtonBar().getItemCount() != 1) {
			for (int i = 0; i < getButtonBar().getItemCount(); i++) {
				Component b = getButtonBar().getItem(i);
				if (b == getButtonById(Dialog.CLOSE)) continue;
				getButtonBar().remove(b);
				break;
			}
		}
		
		for (Button b : buttons) {
			getButtonBar().insert(b, 0);
		}
	}
}
