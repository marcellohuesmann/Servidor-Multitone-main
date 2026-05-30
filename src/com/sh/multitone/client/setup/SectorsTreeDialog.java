package com.sh.multitone.client.setup;

import java.util.ArrayList;
import java.util.List;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.Style.SelectionMode;
import com.extjs.gxt.ui.client.data.BaseTreeModel;
import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.data.ModelIconProvider;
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
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.MessageBox;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.form.TextField;
import com.extjs.gxt.ui.client.widget.grid.CellEditor;
import com.extjs.gxt.ui.client.widget.grid.ColumnConfig;
import com.extjs.gxt.ui.client.widget.grid.ColumnModel;
import com.extjs.gxt.ui.client.widget.grid.EditorGrid.ClicksToEdit;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.extjs.gxt.ui.client.widget.menu.Menu;
import com.extjs.gxt.ui.client.widget.menu.MenuItem;
import com.extjs.gxt.ui.client.widget.treegrid.EditorTreeGrid;
import com.extjs.gxt.ui.client.widget.treegrid.TreeGridCellRenderer;
import com.extjs.gxt.ui.client.widget.treegrid.TreeGridSelectionModel;
import com.extjs.gxt.ui.client.widget.treegrid.TreeGridView;
import com.google.gwt.dom.client.Element;
import com.google.gwt.user.client.Command;
import com.google.gwt.user.client.Window;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.google.gwt.user.client.ui.AbstractImagePrototype;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.Building.BedSetup;
import com.sh.multitone.shared.KeyValueModel;
import com.sh.multitone.shared.RecordChange;
import com.sh.multitone.shared.User.UserRights;

public class SectorsTreeDialog extends Dialog {
	private class GridViewEx extends TreeGridView {
		public int getHoverRow() {
			return overRow == null ? -1 : findRowIndex(overRow);
		}
	}
	private Command checkButtons;
	private boolean sectorsChanged;	
	public SectorsTreeDialog(final ListStore<KeyValueModel> sectors, final TreeStore<ModelData> setup) {
		setHeadingHtml("Setores");
		setModal(true);
		setButtons("");
		setLayout(new FitLayout());
		setSize(400, Window.getClientHeight() - 60);

		final BaseTreeModel sectorsModel = new BaseTreeModel();
		sectorsModel.set("name", "");
		sectorsModel.set("type", "sectors_root");
		
		for (KeyValueModel s : sectors.getModels()) {
			if (null == s.getKey()) continue;
			BaseTreeModel m = new BaseTreeModel();
			m.set("name", s.getValue());
			m.set("id", s.getKey());
			m.set("type", "sector");
			for (ModelData md : setup.findModels("id_sector", s.getKey())) {
				addBed(m, (BaseTreeModel) md);
			}			
			sectorsModel.add(m);
		}
		final TreeStore<ModelData> store = new TreeStore<ModelData>();
		store.add(sectorsModel, true);
		
		List<ColumnConfig> configs = new ArrayList<ColumnConfig>();
		
		ColumnConfig config = new ColumnConfig("name", "Nome", 100);  
		config.setRenderer(new TreeGridCellRenderer<ModelData>());  
		TextField<String> text = new TextField<String>();  
		text.setAllowBlank(false);  
		config.setEditor(new CellEditor(text));  
		configs.add(config);
		
		final ColumnModel cm = new ColumnModel(configs);  
		final GridViewEx view = new GridViewEx();
		final EditorTreeGrid<ModelData> tree = new EditorTreeGrid<ModelData>(store, cm) {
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
		tree.setHideHeaders(true);
		tree.setSelectionModel(sm);
		tree.setView(view);
		tree.setAutoExpand(true);
		tree.setAutoExpandMax(1920);
		tree.setAutoExpandColumn("name");  
		tree.setClicksToEdit(ClicksToEdit.ONE);
		tree.setBorders(true);  
		tree.setTrackMouseOver(true);
		tree.setIconProvider(new ModelIconProvider<ModelData>() {			
			@Override
			public AbstractImagePrototype getIcon(ModelData model) {
				String type = (String) model.get("type");
				if ("sectors_root".equals(type)) {
					return null;
				} else if ("sector".equals(type)) {
					return IconHelper.create("sector.png"); 
				} else {
					String icon = BedSetup.fromType(type).icon;
					if (icon == null) {
						return null;
					}
					return IconHelper.create(icon);
				}
			}
		});

		final Button btnSave = new Button("Salvar", new SelectionListener<ButtonEvent>() {		
			@Override
			public void componentSelected(final ButtonEvent ce) {
				List<RecordChange> modifiedRecords = new ArrayList<RecordChange>();
				for (Record r : store.getModifiedRecords()) {
					for (String f : r.getChanges().keySet()) {
						if (f.equals("reader")) continue;
						modifiedRecords.add(new RecordChange(
								(Integer) r.getModel().get("id"),
								f.equals("name") ? "sector" : f,
										r.getModel().get(f)));
					}
				}
				Multitone.svc.updateSectors(modifiedRecords, new AsyncCallback<Void>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Falha ao atualizar setores", caught);
						ce.getButton().setEnabled(true);
					}

					@Override
					public void onSuccess(Void result) {
						store.commitChanges();
						checkButtons.execute();
						sectorsChanged = true;
					}
				});
			}
		});

		final Button btnCancel = new Button("Cancelar", new SelectionListener<ButtonEvent>() {		
			@Override
			public void componentSelected(ButtonEvent ce) {
				store.rejectChanges();
				checkButtons.execute();
			}
		});
		
		btnSave.setEnabled(false);
		btnCancel.setEnabled(false);
		
		checkButtons = new Command() {		
			@Override
			public void execute() {
				btnSave.setEnabled(!store.getModifiedRecords().isEmpty());
				btnCancel.setEnabled(btnSave.isEnabled());
			}
		};
		
		final Menu contextMenu = new Menu();  

		final MenuItem insert = new MenuItem();  
		insert.setText("Adicionar");  
		insert.setIcon(IconHelper.create("add.gif"));  
		insert.addSelectionListener(new SelectionListener<MenuEvent>() {  
			public void componentSelected(MenuEvent ce) {
				Multitone.svc.createSector(new AsyncCallback<KeyValueModel>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Falha ao criar setor", caught);
					}

					@Override
					public void onSuccess(final KeyValueModel result) {
						BaseTreeModel btm = new BaseTreeModel();
						btm.set("id", result.getKey());
						btm.set("name", result.getValue());
						btm.set("type", "sector");
						store.add(sectorsModel, btm, true);
						tree.setExpanded(btm, true);
						tree.getSelectionModel().select(btm, false);
						Element e = tree.getView().getRow(btm);
						int row = tree.getView().findRowIndex(e);
						tree.getView().ensureVisible(row, 0, false);
						sectorsChanged = true;
					}
				});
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
				MessageBox.confirm("Excluir setor", "Excluir o setor selecionado?",new Listener<MessageBoxEvent>() {
					@Override
					public void handleEvent(MessageBoxEvent be) {
						if (!be.getButtonClicked().getItemId().equals(Dialog.YES)) {
							return;
						}
						final int id = (Integer) selected.get("id");
						Multitone.svc.deleteSector(id, new AsyncCallback<Void>() {								
							@Override
							public void onSuccess(Void result) {
								store.remove(selected);
								sectorsChanged = true;
							}

							@Override
							public void onFailure(Throwable caught) {
								Tools.handleException("Falha ao excluir o setor", caught);
							}
						});
					}					
				});
			}
		});
		contextMenu.add(remove);
		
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
				insert.setVisible(type.equals("sectors_root"));
				remove.setVisible(type.equals("sector"));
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
				if (!type.equals("sector")) be.setCancelled(true);;
			}
		});

		tree.addListener(Events.AfterEdit, new Listener<GridEvent<ModelData>>() {
			@Override
			public void handleEvent(final GridEvent<ModelData> be) {
				checkButtons.execute();
			}
		});

		if (Multitone.user.getUserRights() == UserRights.ADMIN) {
			setButtonAlign(HorizontalAlignment.CENTER);
			addButton(btnSave);
			addButton(btnCancel);
		}
				
		add(tree);		
	}
	
	private void addBed(BaseTreeModel sector, BaseTreeModel bed) {		
		BaseTreeModel room = (BaseTreeModel) bed.getParent();
		BaseTreeModel wing =  (BaseTreeModel) room.getParent();
		BaseTreeModel unit = (BaseTreeModel) wing.getParent();
		
		BaseTreeModel sectorUnit = findOrCreateModel(sector, unit);
		BaseTreeModel sectorWing = findOrCreateModel(sectorUnit, wing);
		BaseTreeModel sectorRoom = findOrCreateModel(sectorWing, room);
		findOrCreateModel(sectorRoom, bed);
	}
	
	private BaseTreeModel findOrCreateModel(BaseTreeModel btm, ModelData m) {
		int id = (Integer) m.get("id");
		for (ModelData model : btm.getChildren()) {
			if (id == (Integer) model.get("id")) return (BaseTreeModel) model;
		}
		BaseTreeModel t = new BaseTreeModel();
		t.set("id", m.get("id"));
		t.set("name", m.get("name"));
		t.set("type", m.get("type"));
		
		btm.add(t);
		
		return t;		
	}
	
	public boolean isSectorsChanged() { return sectorsChanged; }	
}
