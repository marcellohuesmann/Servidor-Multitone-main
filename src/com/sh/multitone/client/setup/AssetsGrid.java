package com.sh.multitone.client.setup;

import java.util.ArrayList;
import java.util.List;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.Style.SortDir;
import com.extjs.gxt.ui.client.data.BaseFilterPagingLoadConfig;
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
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.PagingToolBarEx;
import com.sh.multitone.client.Tools;
import com.sh.multitone.client.centrak.CentrakReaderPanel;
import com.sh.multitone.shared.Asset;
import com.sh.multitone.shared.ExportSettings.ExportTypes;
import com.sh.multitone.shared.RecordChange;
import com.sh.multitone.shared.User.UserRights;

public class AssetsGrid extends Composite {
	private EditorGrid<Asset> grid;

	private Button btnReset;
	private Button btnSave;
	private Button btnDelete;
	private Button btnAddnew;
	private Button btnPrint;
	private Button btnExport;
//	private Button btnImport;
	
	private GridFilters filters;
	
	private Asset newAsset = null;		

	public AssetsGrid() {
		initComponent(createGrid());
	}

	private ContentPanel createGrid() {
		RpcProxy<ListLoadResult<Asset>> proxy = new RpcProxy<ListLoadResult<Asset>>() {
			@Override
			public void load(Object loadConfig, final AsyncCallback<ListLoadResult<Asset>> callback) {
				Multitone.svc.getAssets((FilterPagingLoadConfig) loadConfig, new AsyncCallback<PagingLoadResult<Asset>>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Falha ao obter equipamentos", caught);
						callback.onFailure(caught);
					}

					@Override
					public void onSuccess(PagingLoadResult<Asset> result) {
						callback.onSuccess(result);
						checkButtons();
						btnPrint.setEnabled(!result.getData().isEmpty());
					}

				});
			}
		};

		final PagingLoader<PagingLoadResult<Asset>> loader = new BasePagingLoader<PagingLoadResult<Asset>>(proxy) {
			@Override
			protected Object newLoadConfig() {
				BasePagingLoadConfig config = new BaseFilterPagingLoadConfig();
				return config;
			}			
		};
		loader.setRemoteSort(true);
		loader.setSortField("id_asset");
		loader.setSortDir(SortDir.ASC);

		final ListStore<Asset> store = new ListStore<Asset>(loader);

		List<ColumnConfig> configs = new ArrayList<ColumnConfig>();

		ColumnConfig column = new ColumnConfig("id_asset", "ID", 50);
		configs.add(column);
		
		column = new ColumnConfig("asset", "Nome", 150);
		TextField<String> textField = Tools.createTextField(null, null, false, false);		
		column.setEditor(new CellEditor(textField));
		configs.add(column);
		
		column = new ColumnConfig("code", "Código", 150);
		textField = Tools.createTextField(null, null, false, false);		
		column.setEditor(new CellEditor(textField));
		configs.add(column);

		column = new ColumnConfig("remarks", "Observações", 150);
		textField = Tools.createTextField(null, null, true, false);
		column.setEditor(new CellEditor(textField));
		configs.add(column);

		column = new ColumnConfig("id_centrak_tag", "ID Tag", 60);
		column.setHidden(true);
		configs.add(column);
				
		column = new ColumnConfig("tag", "Tag", 120);
		column.setRenderer(new GridCellRenderer<Asset>() {
			@Override
			public Object render(Asset model, String property,
					ColumnData config, int rowIndex, int colIndex,
					ListStore<Asset> store, Grid<Asset> grid) {
				if (model.getTag() == 0) return "";
				return null;
			}
		});
		configs.add(column);

		column = new ColumnConfig("location", "Localização", 150);
		configs.add(column);

		final ColumnModel cm = new ColumnModel(configs);
		
		filters = new GridFilters();
		filters.getMessages().setFilterText("Filtro");
		filters.setLocal(false);  
		filters.addFilter(Tools.createStringFilter("asset"));
		filters.addFilter(Tools.createStringFilter("code"));
		filters.addFilter(Tools.createStringFilter("remarks"));
		filters.addFilter(Tools.createNumericFilter("id_centrak_tag"));
		
		grid = new EditorGrid<Asset>(store, cm);
//		grid.disableTextSelection(false);
		grid.getView().setEmptyText("Não há dados a exibir");
		grid.addPlugin(filters);
		grid.setBorders(true);
		grid.setStripeRows(true);
		grid.setColumnLines(true);
		grid.setAutoExpandMax(1920);
		grid.setAutoExpandColumn("remarks");		
		Tools.disallowHideColumns(grid);		

		grid.setSelectionModel(new GridSelectionModel<Asset>());  
		grid.getSelectionModel().addSelectionChangedListener(new SelectionChangedListener<Asset>() {			
			@Override
			public void selectionChanged(SelectionChangedEvent<Asset> se) {
				checkButtons();
			}
		});

		grid.addListener(Events.BeforeEdit, new Listener<GridEvent<Asset>>() {
			@Override
			public void handleEvent(final GridEvent<Asset> be) {
				if (newAsset != null) {
					if (be.getRowIndex() != store.indexOf(newAsset)) {
						be.setCancelled(true);
						return;
					}					
				} 
			}
		});		
		
		grid.addListener(Events.AfterEdit, new Listener<GridEvent<Asset>>() {
			@Override
			public void handleEvent(final GridEvent<Asset> be) {
				checkButtons();
			}
		});

		grid.addListener(Events.CellDoubleClick,  new Listener<GridEvent<Asset>>() {
			@Override
			public void handleEvent(GridEvent<Asset> be) {
				if (Multitone.user.getUserRights() != UserRights.ADMIN) return;

				String property = grid.getColumnModel().getColumn(be.getColIndex()).getDataIndex();

				if (property.contains("tag")) {
					if (newAsset != null) {
						if (be.getRowIndex() != store.indexOf(newAsset)) {
							be.setCancelled(true);
							return;
						}					
					}
					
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
		
		btnReset = new Button("Cancelar", new SelectionListener<ButtonEvent>() {  
			@Override  
			public void componentSelected(ButtonEvent ce) {  
				store.rejectChanges();
				if (newAsset != null) {
					store.remove(newAsset);
					newAsset = null;				
				}
				checkButtons();
			}  
		});
		btnSave = new Button("Salvar", new SelectionListener<ButtonEvent>() {  
			@Override  
			public void componentSelected(final ButtonEvent ce) {
				ce.getButton().setEnabled(false);
				if (newAsset == null) {
					List<RecordChange> changes = new ArrayList<RecordChange>();
					for (Record r : store.getModifiedRecords())
						for (String key : r.getChanges().keySet())
							changes.add(new RecordChange((Integer) r.getModel().get("id_asset"), key, r.getModel().get(key)));

					Multitone.svc.updateAssets(changes, new AsyncCallback<Void>() {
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
					Multitone.svc.createAsset(newAsset, new AsyncCallback<Integer>() {
						@Override
						public void onFailure(Throwable caught) {
							Tools.handleException("Falha ao criar equipamento", caught);
							ce.getButton().setEnabled(true);							
						}

						@Override
						public void onSuccess(Integer result) {
							ce.getButton().setEnabled(true);
							newAsset.setAssetId(result);
							store.commitChanges();
							newAsset = null;
							checkButtons();
						}
					});
				}
			}  
		});

		btnAddnew = new Button("Novo", new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(ButtonEvent ce) {
				newAsset = new Asset();
				store.insert(newAsset, 0);
				grid.stopEditing(true);
				grid.startEditing(store.indexOf(newAsset), 1);
				checkButtons();
			}				
		});

		btnDelete = new Button("Excluir", new SelectionListener<ButtonEvent>() {			
			@Override
			public void componentSelected(ButtonEvent ce) {			
				MessageBox.confirm("Excluir equipamento", "Confirma a exclusão do equipamento selecionado?",
						new Listener<MessageBoxEvent>() {
					@Override
					public void handleEvent(MessageBoxEvent be) {
						if (!be.getButtonClicked().getItemId().equals("yes")) {
							btnDelete.setEnabled(true);
							return;
						}

						final int id = grid.getSelectionModel().getSelectedItem().getAssetId();
						Multitone.svc.deleteAsset(id, new AsyncCallback<Void>() {
							@Override
							public void onFailure(Throwable caught) {
								Tools.handleException("Erro ao excluir equipamento", caught);
								btnDelete.setEnabled(true);
							}

							@Override
							public void onSuccess(Void result) {
								grid.getStore().remove(store.findModel("id_asset", id));
								checkButtons();
							}
						});
					}
				});
			}
		});

		btnPrint = new Button("Gerar PDF");
		Tools.setupPrintButton(btnPrint, store, ExportTypes.ASSETS);
		
		btnExport = new Button("Exportar");
		Tools.setupExportButton(btnExport, store, ExportTypes.ASSETS);
		
//		btnImport = new Button("Importar", new SelectionListener<ButtonEvent>() {
//			@Override
//			public void componentSelected(ButtonEvent ce) {
//				final StaffImportDialog dialog = new StaffImportDialog();
//				dialog.show();
//				dialog.addListener(Events.Hide, new Listener<BaseEvent>() {
//					@Override
//					public void handleEvent(BaseEvent be) {
//						if (dialog.changed) {
//							loader.load();
//						}
//					}
//				});
//			}			
//		});		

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
//		if (Multitone.user.getUserRights() != UserRights.AUXILIAR) toolBar.addComponent(btnImport);
		toolBar.addComponent(btnPrint);
		toolBar.addComponent(btnExport);
		toolBar.bind(loader);
		cp.setBottomComponent(toolBar);
				
		toolBar.refresh();				

		return cp;

	}

	private void checkButtons() {
		boolean changesPending = grid.getStore().getModifiedRecords().size() > 0;
		if (changesPending || newAsset != null) {
			btnReset.setEnabled(true);
			btnSave.setEnabled(true);
			btnAddnew.setEnabled(false);
			btnDelete.setEnabled(false);
			Tools.setGridColumnEnabled(grid, false);
			btnPrint.setEnabled(false);
			btnExport.setEnabled(false);
//			btnImport.setEnabled(false);
		}
		else {
			btnReset.setEnabled(false);
			btnSave.setEnabled(false);
			btnAddnew.setEnabled(true);
			Asset selected = grid.getSelectionModel().getSelectedItem();
			btnDelete.setEnabled(selected != null);
			Tools.setGridColumnEnabled(grid, true);
			btnPrint.setEnabled(true);
//			btnImport.setEnabled(true);
			btnExport.setEnabled(true);
		}	
	}

}