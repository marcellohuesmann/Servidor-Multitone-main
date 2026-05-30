package com.sh.multitone.client;

import java.util.List;
import java.util.Map;

import com.extjs.gxt.ui.client.Style.SortDir;
import com.extjs.gxt.ui.client.data.FilterConfig;
import com.extjs.gxt.ui.client.data.LoadEvent;
import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.MenuEvent;
import com.extjs.gxt.ui.client.event.MessageBoxEvent;
import com.extjs.gxt.ui.client.event.SelectionChangedEvent;
import com.extjs.gxt.ui.client.event.SelectionChangedListener;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.widget.Component;
import com.extjs.gxt.ui.client.widget.ComponentPlugin;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.Label;
import com.extjs.gxt.ui.client.widget.MessageBox;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.form.ComboBox.TriggerAction;
import com.extjs.gxt.ui.client.widget.form.SimpleComboBox;
import com.extjs.gxt.ui.client.widget.form.SimpleComboValue;
import com.extjs.gxt.ui.client.widget.grid.ColumnConfig;
import com.extjs.gxt.ui.client.widget.grid.ColumnModel;
import com.extjs.gxt.ui.client.widget.grid.Grid;
import com.extjs.gxt.ui.client.widget.grid.filters.BooleanFilter;
import com.extjs.gxt.ui.client.widget.grid.filters.Filter;
import com.extjs.gxt.ui.client.widget.grid.filters.GridFilters;
import com.extjs.gxt.ui.client.widget.grid.filters.ListFilter;
import com.extjs.gxt.ui.client.widget.grid.filters.NumericFilter;
import com.extjs.gxt.ui.client.widget.grid.filters.StringFilter;
import com.extjs.gxt.ui.client.widget.menu.Menu;
import com.extjs.gxt.ui.client.widget.menu.MenuItem;
import com.extjs.gxt.ui.client.widget.toolbar.FillToolItem;
import com.extjs.gxt.ui.client.widget.toolbar.PagingToolBar;
import com.extjs.gxt.ui.client.widget.toolbar.SeparatorToolItem;
import com.google.gwt.core.shared.GWT;
import com.google.gwt.user.client.Command;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.shared.GridColumns;
import com.sh.multitone.shared.GridSettings;
import com.sh.multitone.shared.Preferences;
import com.sh.multitone.shared.User;

public class PagingToolBarEx extends PagingToolBar {
	private static final int ROWSPERPAGE = 300;
	private Button filterButton;
	private SimpleComboBox<String> cboPreset;
	private SimpleComboBox<Integer> cboPageSize;
	private Grid<? extends ModelData> grid;
	private Preferences pref;
	private String gridName;

	public PagingToolBarEx(final Grid<? extends ModelData> grid, User user) {		
		this(ROWSPERPAGE, grid, user);
	}
	public PagingToolBarEx(final Grid<? extends ModelData> grid) {		
		this(ROWSPERPAGE, grid, null);
	}
	public PagingToolBarEx() {
		this(ROWSPERPAGE, null, null);
	}

	public PagingToolBarEx(int rowsPerPage, final Grid<? extends ModelData> grid, final User user) {
		super(rowsPerPage);

		cboPageSize = new SimpleComboBox<Integer>();
		
		if (grid != null) {
			this.grid = grid;			
			
			final GridFilters filters = getFilters();
			if (filters != null) {
				filterButton = new Button("Limpar filtros", new SelectionListener<ButtonEvent>() {			
					@Override
					public void componentSelected(ButtonEvent ce) {
						filters.clearFilters();
					}
				});
				addComponent(filterButton);
				filterButton.setEnabled(false);
			}
		}

		if (user != null && grid != null && grid.getData("name") != null) {
			gridName = grid.getData("name");
			pref = user.getPreferences();

			final Button btnPreset = new Button("Perfil");
			final Menu menu = new Menu();
			final MenuItem newMenu = new MenuItem("Novo");
			final MenuItem saveMenu = new MenuItem("Salvar");
			final MenuItem deleteMenu = new MenuItem("Excluir");
			menu.add(newMenu);
			menu.add(saveMenu);
			menu.add(deleteMenu);			
			btnPreset.setMenu(menu);
			addComponent(btnPreset);

			cboPreset = Tools.createComboBox(null, null, true);
			cboPreset.setEmptyText("Nenhum");
			for (String k : pref.getGridSettings(gridName).keySet()) {
				cboPreset.add(k);
			}
			cboPreset.getStore().sort("value", SortDir.ASC);
			cboPreset.setValue(cboPreset.getStore().findModel("value", "[Padrão]"));
			addComponent(cboPreset, false);

			final Command updateMenu = new Command() {				
				@Override
				public void execute() {
					boolean visible = cboPreset.getSelectedIndex() != -1;
					saveMenu.setVisible(visible);
					deleteMenu.setVisible(visible && !"[Padrão]".equals(cboPreset.getSimpleValue()));
				}
			};

			cboPreset.addSelectionChangedListener(new SelectionChangedListener<SimpleComboValue<String>>() {
				@Override
				public void selectionChanged(SelectionChangedEvent<SimpleComboValue<String>> se) {					
					updateMenu.execute();
					applyPreset();
				}
			});
			
			SelectionListener<MenuEvent> listener = new SelectionListener<MenuEvent>() {
				@Override
				public void componentSelected(MenuEvent ce) {
					if (ce.getItem() == newMenu) {
						MessageBox msg = MessageBox.prompt("Novo perfil", "Informe o nome do novo perfil");
						msg.addCallback(new Listener<MessageBoxEvent>() {						
							@Override
							public void handleEvent(MessageBoxEvent be) {
								if (be.getValue() == null || be.getValue().trim().isEmpty()) return;
								final String preset = be.getValue().trim();
								if (user.getPreferences().getGridSettings(gridName).containsKey(preset)) {
									MessageBox.info("Novo perfil", "Os nomes dos perfis devem ser únicos", null);
									return;
								}
								updateGridSettings(preset);
								Multitone.svc.updatePreferences(pref, new AsyncCallback<Void>() {
									@Override
									public void onFailure(Throwable caught) {
										Tools.handleException("Salvar preferências do usuário", caught);
									}

									@Override
									public void onSuccess(Void result) {
										cboPreset.add(preset);
										cboPreset.getStore().sort("value", SortDir.ASC);
										cboPreset.setValue(cboPreset.getStore().findModel("value", preset));
									}
								});
							}
						});
					} else if (ce.getItem() == saveMenu) {
						final String preset = cboPreset.getSimpleValue();
						updateGridSettings(preset);
						Multitone.svc.updatePreferences(pref, new AsyncCallback<Void>() {
							@Override
							public void onFailure(Throwable caught) {
								Tools.handleException("Salvar preferências do usuário", caught);
							}

							@Override
							public void onSuccess(Void result) {
							}
						});

					} else if (ce.getItem() == deleteMenu) {
						MessageBox.confirm("Excluir preset", "Confirma a exclusão do perfil?", new Listener<MessageBoxEvent>() {
							@Override
							public void handleEvent(MessageBoxEvent be) {
								if (!be.getButtonClicked().getItemId().equals(Dialog.YES)) return;
								final String preset = cboPreset.getSimpleValue();
								pref.getGridSettings(gridName).remove(preset);
								Multitone.svc.updatePreferences(pref, new AsyncCallback<Void>() {									
									@Override
									public void onSuccess(Void result) {
										cboPreset.remove(preset);
										cboPreset.setValue(cboPreset.getStore().getAt(0));
										updateMenu.execute();
									}

									@Override
									public void onFailure(Throwable caught) {
										Tools.handleException("Salvar preferências do usuário", caught);
									}
								});
							}
						});
					}
				}
			};
			newMenu.addSelectionListener(listener);
			saveMenu.addSelectionListener(listener);
			deleteMenu.addSelectionListener(listener);
			
			updateMenu.execute();
			applyPreset();
		}		
		
		cboPageSize.setTriggerAction(TriggerAction.ALL);
		cboPageSize.setEditable(false);
		cboPageSize.setWidth(50);
		cboPageSize.setForceSelection(true);		
		cboPageSize.add(25);
		cboPageSize.add(50);
		cboPageSize.add(75);
		cboPageSize.add(100);
		cboPageSize.add(200);
		cboPageSize.add(300);
		cboPageSize.add(400);
		cboPageSize.add(500);
		cboPageSize.add(600);
		cboPageSize.add(600);
		cboPageSize.add(700);
		cboPageSize.add(800);
		cboPageSize.add(900);
		cboPageSize.add(1000);
		cboPageSize.setSimpleValue(pageSize);
		final SelectionChangedListener<SimpleComboValue<Integer>> cboPageSizeListener = new SelectionChangedListener<SimpleComboValue<Integer>>() {			
			@Override
			public void selectionChanged(SelectionChangedEvent<SimpleComboValue<Integer>> se) {
				setPageSize(cboPageSize.getSimpleValue());
				first();
			
			}
		};
		cboPageSize.addSelectionChangedListener(cboPageSizeListener);
		add(new FillToolItem());
		
		add(new Label("Linhas/página:"));
		add(cboPageSize);
		add(new SeparatorToolItem());	
		getMessages().setEmptyMsg("Não há dados a exibir");
		setReuseConfig(false);
	}

	@Override
	protected void doLoadRequest(int offset, int limit) {
		loader.setLimit(pageSize);
		loader.load(offset, limit);
	}

	@Override
	protected void onLoad(LoadEvent event) {
		super.onLoad(event);
		GridFilters filters;
		if (null == (filters = getFilters())) return;
		filterButton.setEnabled(!filters.getFilterData().isEmpty());
		setEnabled(true);
	}

	private GridFilters getFilters() {
		if (grid == null) return null;
		for (ComponentPlugin p : grid.getPlugins()) {
			if (p instanceof GridFilters) return (GridFilters) p;
		}
		return null;
	}

	public void addComponent(Component c) {
		addComponent(c, true);
	}
	
	public void addComponent(Component c, boolean sep) {
		for (int i = 0; i < getItemCount(); i++) {
			if (getItem(i) instanceof FillToolItem) {
				if (sep) {
					insert(new SeparatorToolItem(), i);
					insert(c, i+1);
				} else {
					insert(c, i);
				}
				break;
			}
		}
	}


	public void ready() {
		GridFilters filters = getFilters();
		if (filters == null) return;
		
		String preset = cboPreset.getSimpleValue();
		if (preset == null) return;
		GWT.log("Applying preset FIX: " + preset);
		
		GridSettings gs = pref.getGridSettings(gridName, preset);
		if (gs == null) return;
		
		filters.setAutoReload(false);
		filters.clearFilters();
		Map<String, List<FilterConfig>> map = gs.getFilterConfigsMap();
		for (String field : map.keySet()) {
			Filter filter = filters.getFilter(field);
			if (filter == null) continue;
		
			if (filter instanceof NumericFilter) {
				filter.setValue(map.get(field));
			} else if (filter instanceof BooleanFilter) {
				filter.setValue(map.get(field).get(0).getValue());
			} else if (filter instanceof StringFilter) {
				filter.setValue(map.get(field).get(0).getValue()); 
			} else if (filter instanceof DateFilterEx) {
				filter.setValue(map.get(field));
			} else if (filter instanceof ListFilter) {
				filter.setValue(map.get(field));
			}
		}
		filters.setAutoReload(true);
		refresh();
	}
	
	public void applyPreset() {
		try {
			GridFilters filters = getFilters();
			if (filters == null) return;
	
			String preset = cboPreset.getSimpleValue();
			if (preset == null) return;
			GWT.log("Applying preset: " + preset);
	
			GridSettings gs = pref.getGridSettings(gridName, preset);
			if (gs == null) return;
	
			pageSize = gs.getPageSize();		
			if (grid.isRendered()) cboPageSize.setRawValue(pageSize + "");
			
			ColumnModel cm = grid.getColumnModel();
			for (GridColumns c : gs.getColumns()) {
				ColumnConfig cc = cm.getColumnById(c.getId());
				if (cc == null) continue;
				cc.setHidden(c.isHidden());
				int oldIndex = cm.getIndexById(c.getId());
				if (oldIndex != c.getIndex()) cm.moveColumn(oldIndex, c.getIndex());						
			}
	//		if (grid.isRendered()) {
	//			GWT.log("refreshing view");
				grid.getView().refresh(true);
	//		}
	
			if (gs.getSortInfo().getSortField() != null) {
				grid.getStore().getLoader().setSortDir(gs.getSortInfo().getSortDir());
				grid.getStore().getLoader().setSortField(gs.getSortInfo().getSortField());
			}
	
			if (!grid.isRendered()) return;
			
			filters.setAutoReload(false);
			filters.clearFilters();
			Map<String, List<FilterConfig>> map = gs.getFilterConfigsMap();
			for (String field : map.keySet()) {
				Filter filter = filters.getFilter(field);
				if (filter == null) continue;
	
				if (filter instanceof NumericFilter) {
					filter.setValue(map.get(field));
				} else if (filter instanceof BooleanFilter) {
					filter.setValue(map.get(field).get(0).getValue());
				} else if (filter instanceof StringFilter) {
					filter.setValue(map.get(field).get(0).getValue()); 
				} else if (filter instanceof DateFilterEx) {
					filter.setValue(map.get(field));
				} else if (filter instanceof ListFilter) {
					filter.setValue(map.get(field));
				}
			}
			filters.setAutoReload(true);
			refresh();
		} catch (Exception e) {
			GWT.log(e.getMessage());
		}
	}				

	private GridSettings updateGridSettings(String preset) {
		GridSettings gs = pref.getGridSettings(gridName, preset);
		gs.getColumns().clear();
		ColumnModel cm = grid.getColumnModel();
		for (int i = 0; i < cm.getColumnCount(); i++) {
			ColumnConfig c = cm.getColumn(i);
			GridColumns gc = new GridColumns();
			gc.setId(c.getDataIndex());
			gc.setHidden(c.isHidden());
			gc.setIndex(i);
			gs.getColumns().add(gc);
		}
		gs.getSortInfo().setSortDir(loader.getSortDir());
		gs.getSortInfo().setSortField(loader.getSortField());
		gs.setPageSize(pageSize);
		GridFilters filters = getFilters();
		if (filters != null) gs.setFilterConfigs(filters.buildQuery(filters.getFilterData()));
		return gs;
	}

	public void setRowsPerPage(int rowsPerPage) {
		SimpleComboValue<Integer> model = cboPageSize.findModel(rowsPerPage);
		if (model == null) return;
		cboPageSize.setValue(model);
	}
	
	public Integer getRowsPerPage() { 
		return cboPageSize.getValue() == null ? null : cboPageSize.getValue().getValue();
	}

	public void setClearFilterVisible(boolean visible) {
		if (filterButton == null) return;
		filterButton.setVisible(visible);
		layout();
	}
}