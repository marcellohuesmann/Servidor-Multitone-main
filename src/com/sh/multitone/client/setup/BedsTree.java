package com.sh.multitone.client.setup;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.Style.SelectionMode;
import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.data.BaseTreeModel;
import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.data.ModelIconProvider;
import com.extjs.gxt.ui.client.event.BaseEvent;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.ComponentEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.GridEvent;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.MenuEvent;
import com.extjs.gxt.ui.client.event.MessageBoxEvent;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.store.Record;
import com.extjs.gxt.ui.client.store.TreeStore;
import com.extjs.gxt.ui.client.util.IconHelper;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.MessageBox;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.form.TextField;
import com.extjs.gxt.ui.client.widget.grid.CellEditor;
import com.extjs.gxt.ui.client.widget.grid.ColumnConfig;
import com.extjs.gxt.ui.client.widget.grid.ColumnData;
import com.extjs.gxt.ui.client.widget.grid.ColumnModel;
import com.extjs.gxt.ui.client.widget.grid.EditorGrid.ClicksToEdit;
import com.extjs.gxt.ui.client.widget.grid.Grid;
import com.extjs.gxt.ui.client.widget.grid.GridCellRenderer;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.extjs.gxt.ui.client.widget.menu.Menu;
import com.extjs.gxt.ui.client.widget.menu.MenuItem;
import com.extjs.gxt.ui.client.widget.treegrid.EditorTreeGrid;
import com.extjs.gxt.ui.client.widget.treegrid.TreeGridCellRenderer;
import com.extjs.gxt.ui.client.widget.treegrid.TreeGridSelectionModel;
import com.extjs.gxt.ui.client.widget.treegrid.TreeGridView;
import com.google.gwt.core.client.GWT;
import com.google.gwt.dom.client.Element;
import com.google.gwt.user.client.Command;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.google.gwt.user.client.ui.AbstractImagePrototype;
import com.sh.multitone.client.KvmSelectionDialog;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.BedSetupData;
import com.sh.multitone.shared.Building.BedSetup;
import com.sh.multitone.shared.KeyValueModel;
import com.sh.multitone.shared.RecordChange;
import com.sh.multitone.shared.User.UserRights;

public class BedsTree extends ContentPanel {
	private class GridViewEx extends TreeGridView {
		public int getHoverRow() {
			return overRow == null ? -1 : findRowIndex(overRow);
		}
	}
	private Command checkButtons;

	public BedsTree() {
		setLayout(new FitLayout());
		setHeadingHtml("Leitos");
		setHeaderVisible(false);
		setFrame(true);

		final TreeStore<ModelData> treeStore = new TreeStore<ModelData>();
		final ListStore<KeyValueModel> sectorStore = new ListStore<KeyValueModel>();
		final ListStore<KeyValueModel> surgicalSuitStore = new ListStore<KeyValueModel>();
		final ListStore<KeyValueModel> centrakMonitorStore = new ListStore<KeyValueModel>();
		
		List<ColumnConfig> configs = new ArrayList<ColumnConfig>();
		ColumnConfig config = new ColumnConfig("id", "ID", 50);
		config.setHidden(true);
		configs.add(config);
		
		config = new ColumnConfig("name", "Nome", 100);  
		config.setRenderer(new TreeGridCellRenderer<ModelData>());  
		TextField<String> text = new TextField<String>();  
		text.setAllowBlank(false);  
		config.setEditor(new CellEditor(text));  
		configs.add(config);
		
		config = Tools.createComboEditorColumn("id_sector", "Setor", 100, true, sectorStore);
		configs.add(config);
		
		if (Multitone.session.isRauland()) {
			ColumnConfig column = new ColumnConfig("r4", "Rauland", 100);  
			column.setEditor(new CellEditor(new TextField<String>()));
			configs.add(column);
		}
		
		if (Multitone.session.isRauland()) {
			ColumnConfig column = new ColumnConfig("r5_ext", "Ramal Rauland", 100);  
			column.setEditor(new CellEditor(new TextField<String>()));
			configs.add(column);
		}
		
		if (Multitone.session.isFreeswitch()) {
			ColumnConfig column = new ColumnConfig("extension", "Ramal URA", 100);  
			column.setEditor(new CellEditor(new TextField<String>()));
			configs.add(column);
		}
		
		if (Multitone.session.isHl7()) {		
			ColumnConfig column = new ColumnConfig("hl7", "HL7", 100);  
			column.setEditor(new CellEditor(new TextField<String>()));
			configs.add(column);
		}
		
		if (Multitone.session.isSurgicalCenter() || Multitone.session.isMv() || Multitone.session.isTasy()) {
			ColumnConfig column = new ColumnConfig("id_mv_bed", "HIS", 100);
			column.setEditor(new CellEditor(new TextField<String>()));
			configs.add(column);
		}
		
		if (Multitone.session.isSmartHospitality()) {		
			ColumnConfig column = new ColumnConfig("smart_hospitality", "Smart Hospitality", 100);  
			column.setEditor(new CellEditor(new TextField<String>()));
			configs.add(column);
		}

		if (Multitone.session.isRfid()) {
			ColumnConfig column = new ColumnConfig("id_reader", "Leitor", 100);  
			column.setRenderer(new GridCellRenderer<ModelData>() {
				@Override
				public Object render(ModelData model, String property, ColumnData config, int rowIndex, int colIndex, ListStore<ModelData> store, Grid<ModelData> grid) {
					String value = model.get("reader");
					return value == null ? "" : value;
				}
			});
			column.setEditor(new CellEditor(new TextField<String>()));
			configs.add(column);
		}
		
		if (Multitone.session.isCentrak()) {
			ColumnConfig column = new ColumnConfig("centrak_monitors", "Monitores Centrak", 200);
			column.setRenderer(new GridCellRenderer<ModelData>() {
				@Override
				public Object render(ModelData model, String property,
						ColumnData config, int rowIndex, int colIndex,
						ListStore<ModelData> store, Grid<ModelData> grid) {
					List<Integer> ids = Tools.getIdListFromString((String) model.get(property));
					List<String> values = Tools.buildValueList(centrakMonitorStore, ids);
					return values.toString().replaceAll("\\[|\\]", "");
				}
			});
			column.setEditor(new CellEditor(new TextField<String>()));
			configs.add(column);
		}
		
		if (Multitone.session.isSurgicalCenter()) {		
			config = Tools.createComboEditorColumn("id_surgical_center", "Centro Cirúrgico", 100, true, surgicalSuitStore);
			configs.add(config);
		}
		
		if (Multitone.session.hasHandset()) {		
			ColumnConfig column = new ColumnConfig("transport_max_time", "Tempo de transporte", 120);  
			column.setEditor(new CellEditor(Tools.createNumericField(null, null, false, 0, 120)));
			configs.add(column);
		}

		final ColumnModel cm = new ColumnModel(configs);  
		final GridViewEx view = new GridViewEx();
		final EditorTreeGrid<ModelData> tree = new EditorTreeGrid<ModelData>(treeStore, cm) {
			protected void onRightClick(ComponentEvent ce) {
				super.onRightClick(ce);
				GridViewEx view = (GridViewEx) getView();
				int index = view.getHoverRow();
				if (index == -1) {
					return;
				}
				getSelectionModel().select(index, false);
			}
		};
		TreeGridSelectionModel<ModelData> sm = new TreeGridSelectionModel<ModelData>();
		sm.setSelectionMode(SelectionMode.SINGLE);
		tree.setSelectionModel(sm);
		tree.setView(view);
//		tree.setAutoExpand(true);
		tree.setAutoExpandMax(1920);
		tree.setAutoExpandColumn("name");  
		tree.setClicksToEdit(ClicksToEdit.ONE);
		tree.setBorders(true);  
		tree.setTrackMouseOver(true);
		tree.setIconProvider(new ModelIconProvider<ModelData>() {			
			@Override
			public AbstractImagePrototype getIcon(ModelData model) {
				String icon = BedSetup.fromType((String) model.get("type")).icon;
				if (icon == null) {
					return null;
				}
				return IconHelper.create(icon);
			}
		});

		final Button btnSave = new Button("Salvar", new SelectionListener<ButtonEvent>() {		
			@Override
			public void componentSelected(final ButtonEvent ce) {
				List<RecordChange> modifiedRecords = new ArrayList<RecordChange>();
				for (Record r : treeStore.getModifiedRecords()) {
					BedSetup bs = BedSetup.fromType((String) r.getModel().get("type"));
					for (String f : r.getChanges().keySet()) {
						if (f.equals("reader")) continue;
						modifiedRecords.add(new RecordChange(
								(Integer) r.getModel().get("id"),
								f.equals("name") ? bs.field : f,
										r.getModel().get(f),
										bs.table,
										bs.pk));
					}
				}
				Multitone.svc.updateBedSetup(modifiedRecords, new AsyncCallback<Void>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Falha ao atualizar configurações", caught);
						ce.getButton().setEnabled(true);
					}

					@Override
					public void onSuccess(Void result) {
						treeStore.commitChanges();
						checkButtons.execute();				
					}
				});
			}
		});

		final Button btnCancel = new Button("Cancelar", new SelectionListener<ButtonEvent>() {		
			@Override
			public void componentSelected(ButtonEvent ce) {
				treeStore.rejectChanges();
				checkButtons.execute();
			}
		});
		
		final Button btnSectors = new Button("Setores", new SelectionListener<ButtonEvent>() {		
			@Override
			public void componentSelected(ButtonEvent ce) {
				final SectorsTreeDialog d = new SectorsTreeDialog(sectorStore, treeStore);
				d.addListener(Events.Hide, new Listener<BaseEvent>() {
					@Override
					public void handleEvent(BaseEvent be) {
						if (!d.isSectorsChanged()) return;
						sectorStore.removeAll();
						Multitone.svc.getSetupData(Arrays.asList("sectors"), new AsyncCallback<Map<String,List<? extends BaseModel>>>() {
							
							@SuppressWarnings("unchecked")
							@Override
							public void onSuccess(Map<String, List<? extends BaseModel>> result) {
								sectorStore.removeAll();
								sectorStore.add(new KeyValueModel(null, "[NULO]"));
								sectorStore.add( (List<KeyValueModel>) result.get("sectors"));
								for (ModelData m : treeStore.getAllItems()) {
									BaseTreeModel t = (BaseTreeModel) m;
									if (!t.isLeaf()) continue;
									Integer idSector = (Integer) m.get("id_sector");
									if (idSector == null) continue;
									if (null == sectorStore.findModel("id", idSector)) {
										m.set("id_sector", null);
									} 
									treeStore.update(m);							
								}
								
							}

							@Override
							public void onFailure(Throwable caught) {
								Tools.handleException("Falha ao atualizar setores", caught);
							}
						});								
					}
				});
				d.show();
			}
		});
		

		btnSave.setEnabled(false);
		btnCancel.setEnabled(false);

		if (Multitone.user.getUserRights() == UserRights.ADMIN) {
			setButtonAlign(HorizontalAlignment.CENTER);
			addButton(btnSave);
			addButton(btnCancel);
		}
		addButton(btnSectors);

		checkButtons = new Command() {		
			@Override
			public void execute() {
				btnSave.setEnabled(!treeStore.getModifiedRecords().isEmpty());
				btnCancel.setEnabled(btnSave.isEnabled());
				btnSectors.setEnabled(treeStore.getModifiedRecords().isEmpty());
			}
		};

		final Menu contextMenu = new Menu();  

		final MenuItem insert = new MenuItem();  
		insert.setText("Adicionar");  
		insert.setIcon(IconHelper.create("add.gif"));  
		insert.addSelectionListener(new SelectionListener<MenuEvent>() {  
			public void componentSelected(MenuEvent ce) {	    	  
				final BaseTreeModel folder = (BaseTreeModel) tree.getSelectionModel().getSelectedItem();
				if (folder == null) {
					return;
				}
				final BedSetup bs = BedSetup.fromType((String) folder.get("type")); 
				AsyncCallback<BaseTreeModel> callback = new AsyncCallback<BaseTreeModel>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Falha ao criar " + bs.label, caught);
					}

					@Override
					public void onSuccess(final BaseTreeModel result) {
						treeStore.add(folder, result, true);
						tree.setExpanded(result, true);
						tree.getSelectionModel().select(result, false);
						Element e = tree.getView().getRow(result);
						int row = tree.getView().findRowIndex(e);
						tree.getView().ensureVisible(row, 0, false);						
					}
				};

				if (bs == BedSetup.ROOT) {
					Multitone.svc.createBuilding(callback);
				} else if (bs == BedSetup.BUILDING) {
					Multitone.svc.createWing((Integer) folder.get("id"), callback);
				} else if (bs == BedSetup.WING) {
					Multitone.svc.createRoom((Integer) folder.get("id"), callback);
				} else if (bs == BedSetup.ROOM) {
					Multitone.svc.createBed((Integer) folder.get("id"), callback); 
				}  
			}
		});  
		contextMenu.add(insert);  

		final MenuItem remove = new MenuItem();  
		remove.setText("Excluir");  
		remove.setIcon(IconHelper.create("delete.gif"));  
		remove.addSelectionListener(new SelectionListener<MenuEvent>() {
			public void componentSelected(MenuEvent ce) {
				final ModelData selected = tree.getSelectionModel().getSelectedItem();
				if (selected == null) {
					return;
				}
				final BedSetup bs = BedSetup.fromType((String) selected.get("type"));
				MessageBox.confirm("Excluir " + bs.label + " <i>" + selected.get("name") + "</i>",
						"Excluir " + bs.gender + " " + bs.label + " selecionad" + bs.gender + "?",new Listener<MessageBoxEvent>() {
					@Override
					public void handleEvent(MessageBoxEvent be) {
						if (!be.getButtonClicked().getItemId().equals(Dialog.YES)) {
							return;
						}
						AsyncCallback<Void> callback = new AsyncCallback<Void>() {								
							@Override
							public void onSuccess(Void result) {
								treeStore.remove(selected);
							}

							@Override
							public void onFailure(Throwable caught) {
								Tools.handleException("Falha ao excluir " + bs.label, caught);
							}
						};
						final int id = (Integer) selected.get("id");
						if (bs == BedSetup.BUILDING) {
							Multitone.svc.deleteBuilding(id, callback);
						} else if (bs == BedSetup.WING) {
							Multitone.svc.deleteWing(id, callback);
						} else if (bs == BedSetup.ROOM) {
							Multitone.svc.deleteRoom(id, callback);
						} else if (bs == BedSetup.BED) {
							Multitone.svc.deleteBed(id, callback);
						}						
					}					
				});
			}
		});
		contextMenu.add(remove);
		
		final Menu sectorsMenu = new Menu();
		sectorsMenu.addListener(Events.BeforeShow, new Listener<MenuEvent>() {
			@Override
			public void handleEvent(MenuEvent be) {
				sectorsMenu.removeAll();
				for (final KeyValueModel s : sectorStore.getModels()) {
					MenuItem item = new MenuItem(s.getValue());
					item.addSelectionListener(new SelectionListener<MenuEvent>() {
						public void componentSelected(MenuEvent ce) {
							final ModelData selected = tree.getSelectionModel().getSelectedItem();
							if (selected == null) {
								return;
							}
							for (ModelData m : treeStore.getChildren(selected, true)) {
								if (!((BaseTreeModel) m).isLeaf()) continue;
								Record r = treeStore.getRecord(m);
								r.beginEdit();
								r.set("id_sector", s.getKey());
								r.endEdit();
							}
							checkButtons.execute();
						}
					});
					sectorsMenu.add(item);
				}
			}			
		});
		final MenuItem sectors = new MenuItem("Setores");
		sectors.setIcon(IconHelper.create("sector.png"));
		sectors.setSubMenu(sectorsMenu);
		contextMenu.add(sectors);

		final Menu surgicalSuitsMenu = new Menu();
		surgicalSuitsMenu.addListener(Events.BeforeShow, new Listener<MenuEvent>() {
			@Override
			public void handleEvent(MenuEvent be) {
				surgicalSuitsMenu.removeAll();
				for (final KeyValueModel s : surgicalSuitStore.getModels()) {
					MenuItem item = new MenuItem(s.getValue());
					item.addSelectionListener(new SelectionListener<MenuEvent>() {
						public void componentSelected(MenuEvent ce) {
							final ModelData selected = tree.getSelectionModel().getSelectedItem();
							if (selected == null) {
								return;
							}
							for (ModelData m : treeStore.getChildren(selected, true)) {
								if (!((BaseTreeModel) m).isLeaf()) continue;
								Record r = treeStore.getRecord(m);
								r.beginEdit();
								r.set("id_surgical_center", s.getKey());
								r.endEdit();
							}
							checkButtons.execute();
						}
					});
					surgicalSuitsMenu.add(item);
				}
			}			
		});
		final MenuItem surgicalSuits = new MenuItem("Centros Cirúrgicos");
		surgicalSuits.setIcon(IconHelper.create("rauland-generate.png"));
		surgicalSuits.setSubMenu(surgicalSuitsMenu);
		contextMenu.add(surgicalSuits);
		
		final Menu transportMenu = new Menu();
		final int[] mins = {0, 5, 10, 15, 20, 25, 30 ,35, 40, 45, 60, 75, 90, 105, 120 };
		for (final int min : mins) {
			MenuItem item = new MenuItem(min == 0 ? "N/A" : min + " min");			
			item.addSelectionListener(new SelectionListener<MenuEvent>() {
				public void componentSelected(MenuEvent ce) {
					final ModelData selected = tree.getSelectionModel().getSelectedItem();
					if (selected == null) {
						return;
					}
					for (ModelData m : treeStore.getChildren(selected, true)) {
						if (!((BaseTreeModel) m).isLeaf()) continue;
						Record r = treeStore.getRecord(m);
						r.beginEdit();
						r.set("transport_max_time", min);
						r.endEdit();
					}
					checkButtons.execute();
				}
			});
			transportMenu.add(item);
			
		}
		final MenuItem transport = new MenuItem("Transporte");
		transport.setIcon(IconHelper.create("stopwatch.png"));
		transport.setSubMenu(transportMenu);
		contextMenu.add(transport);
		
		final MenuItem expand = new MenuItem();  
		expand.setText("Expandir");  
		expand.setIcon(IconHelper.create("ns-expand.gif"));  
		expand.addSelectionListener(new SelectionListener<MenuEvent>() {  
			public void componentSelected(MenuEvent ce) {
				ModelData model= tree.getSelectionModel().getSelectedItem();
				tree.setExpanded(model, true, true);
			}
		});
		contextMenu.add(expand);

		final MenuItem collapse = new MenuItem();  
		collapse.setText("Contrair");  
		collapse.setIcon(IconHelper.create("ns-collapse.gif"));  
		collapse.addSelectionListener(new SelectionListener<MenuEvent>() {  
			public void componentSelected(MenuEvent ce) {
				ModelData model= tree.getSelectionModel().getSelectedItem();
				tree.setExpanded(model, false, true);
			}
		});
		contextMenu.add(collapse);
		tree.setContextMenu(contextMenu);		

		tree.addListener(Events.ContextMenu, new Listener<ComponentEvent>() {
			@Override
			public void handleEvent(ComponentEvent be) {
				final ModelData selected = tree.getSelectionModel().getSelectedItem();
				if (selected == null) {
					be.cancelBubble();
					return;
				}
				final String type = selected.get("type");
				if ("root".equals(type)) {
					insert.setHtml("Adicionar unidade");
					insert.setVisible(true);
				} else if ("b".equals(type)) {
					insert.setVisible(true);
					insert.setHtml("Adicionar ala");
				} else if ("w".equals(type)) {
					insert.setHtml("Adicionar quarto");
					insert.setVisible(true);
				} else if ("r".equals(type)) {
					insert.setHtml("Adicionar leito");
					insert.setVisible(true);
				} else {
					insert.setVisible(false);
				}				
				if (sectorStore.getModels().size() == 1 || type.equals("")) {
					sectors.setVisible(false);
				} else {
					sectors.setVisible(true);
				}
				
				if (!Multitone.session.isSurgicalCenter() || surgicalSuitStore.getModels().size() == 1 || type.equals("")) {
					surgicalSuits.setVisible(false);
				} else {
					surgicalSuits.setVisible(true);
				}
				
				if (type.equals("")) {
					transport.setVisible(false);
				} else {
					transport.setVisible(true);
				}
				
				remove.setVisible(!type.equals("root"));
				collapse.setVisible(!type.equals(""));
				expand.setVisible(!type.equals(""));
			}
		});
		
		tree.addListener(Events.BeforeEdit, new Listener<GridEvent<ModelData>>() {
			@Override
			public void handleEvent(final GridEvent<ModelData> be) {
				if (Multitone.user.getUserRights() != UserRights.ADMIN) {
					be.setCancelled(true);
					return;
				} 
				final BaseTreeModel selected = (BaseTreeModel) be.getModel();
				if (selected == null) {
					return;
				}
				String type = selected.get("type");
				String column = cm.getColumnId(be.getColIndex());
				GWT.log("type: " + type + " column: " + column);
				if (type.isEmpty()) {
					if (column.equals("id_reader")) {
						final ReadersTreeDialog d = new ReadersTreeDialog(null, (Integer) selected.get("id_reader"));
						d.getButtonById(Dialog.OK).addSelectionListener(new SelectionListener<ButtonEvent>() {
							@Override
							public void componentSelected(ButtonEvent ce) {
								treeStore.getRecord(selected).beginEdit();
								treeStore.getRecord(selected).set("id_reader", d.getReaderId());
								treeStore.getRecord(selected).set("reader", d.getReader());
								treeStore.getRecord(selected).endEdit();
								checkButtons.execute();
							}
						});
						d.show();						
						be.setCancelled(true);
					} else if(column.equals("centrak_monitors")) {
						final int bedId = (int) selected.get("id");
						final List<Integer> ids = Tools.getIdListFromString((String) selected.get("centrak_monitors"));
						final KvmSelectionDialog d = new KvmSelectionDialog("Selecione os monitores Centrak", centrakMonitorStore, ids);						
						d.getButtonById(Dialog.OK).addSelectionListener(new SelectionListener<ButtonEvent>() {							
							@Override
							public void componentSelected(ButtonEvent ce) {
								Multitone.svc.updateBedCentrakMonitors(bedId, d.getSelection(), new AsyncCallback<Void>() {
									@Override
									public void onFailure(Throwable caught) {
										Tools.handleException("Falha ao atualizar monitores Centrak", caught);
									}
									
									@Override
									public void onSuccess(Void result) {
										treeStore.getRecord(selected).beginEdit();
										treeStore.getRecord(selected).set("centrak_monitors", d.getSelection().isEmpty() ? null : d.getSelection().toString().replaceAll("\\[|\\]", ""));
										treeStore.getRecord(selected).endEdit();
										treeStore.commitChanges();
										checkButtons.execute();
									}
								});								
							}
						});
						d.show();
						be.setCancelled(true);
					}
					return;
				} else if (type.equals("root")) {
					be.setCancelled(true);
				} else if (type.equals("b") && !column.equals("name")) {
					be.setCancelled(true);
				} else if ("wr".contains(type) && !column.matches("name|r4|r5_ext")) {
					be.setCancelled(true);
				}
			}
		});

		tree.addListener(Events.AfterEdit, new Listener<GridEvent<ModelData>>() {
			@Override
			public void handleEvent(final GridEvent<ModelData> be) {
				checkButtons.execute();
			}
		});

		add(tree);

		Multitone.svc.getBedSetup(new AsyncCallback<BedSetupData>() {
			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Configuração de leitos", caught);
			}

			@Override
			public void onSuccess(BedSetupData result) {
				sectorStore.add(new KeyValueModel(null, "[NULO]"));
				sectorStore.add(result.sectors); 
				surgicalSuitStore.add(new KeyValueModel(null, "[NULO]"));
				surgicalSuitStore.add(result.surgicalSuits);
				centrakMonitorStore.add(result.centrakMonitors);
				treeStore.add(result.tree, true);
			}
		});		
	}
}
