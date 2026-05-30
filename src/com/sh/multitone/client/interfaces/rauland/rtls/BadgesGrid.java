package com.sh.multitone.client.interfaces.rauland.rtls;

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
import com.extjs.gxt.ui.client.widget.MessageBox;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.form.NumberField;
import com.extjs.gxt.ui.client.widget.form.NumberPropertyEditor;
import com.extjs.gxt.ui.client.widget.form.TextField;
import com.extjs.gxt.ui.client.widget.grid.CellEditor;
import com.extjs.gxt.ui.client.widget.grid.ColumnConfig;
import com.extjs.gxt.ui.client.widget.grid.ColumnModel;
import com.extjs.gxt.ui.client.widget.grid.EditorGrid;
import com.extjs.gxt.ui.client.widget.grid.GridSelectionModel;
import com.extjs.gxt.ui.client.widget.grid.filters.GridFilters;
import com.extjs.gxt.ui.client.widget.grid.filters.NumericFilter;
import com.extjs.gxt.ui.client.widget.grid.filters.NumericFilter.NumericFilterMessages;
import com.extjs.gxt.ui.client.widget.grid.filters.StringFilter;
import com.extjs.gxt.ui.client.widget.grid.filters.StringFilter.StringFilterMessages;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.PagingToolBarEx;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.ExportSettings.ExportTypes;
import com.sh.multitone.shared.Badge;
import com.sh.multitone.shared.RecordChange;

public class BadgesGrid extends Composite {
	private EditorGrid<Badge> grid;

	private Button btnReset;
	private Button btnSave;
	private Button btnDelete;
	private Button btnAddnew;
	private Button btnPrint;
	private Button btnExport;
	private Button btnImport;
	
	private GridFilters filters;
	
	private Badge newCard = null;
		
	public BadgesGrid() {
		initComponent(createGrid());
	}

	private ContentPanel createGrid() {
		RpcProxy<ListLoadResult<Badge>> proxy = new RpcProxy<ListLoadResult<Badge>>() {
			@Override
			public void load(Object loadConfig, final AsyncCallback<ListLoadResult<Badge>> callback) {
				Multitone.svc.getBadges((FilterPagingLoadConfig) loadConfig, new AsyncCallback<PagingLoadResult<Badge>>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Cartões", caught);
						callback.onFailure(caught);
					}

					@Override
					public void onSuccess(PagingLoadResult<Badge> result) {
						callback.onSuccess(result);
						btnPrint.setEnabled(!result.getData().isEmpty());
					}

				});
			}
		};

		final PagingLoader<PagingLoadResult<Badge>> loader = new BasePagingLoader<PagingLoadResult<Badge>>(proxy) {
			@Override
			protected Object newLoadConfig() {
				BasePagingLoadConfig config = new BaseFilterPagingLoadConfig();
				return config;
			}			
		};
		loader.setRemoteSort(true);
		loader.setSortField("badge");
		loader.setSortDir(SortDir.ASC);

		final ListStore<Badge> store = new ListStore<Badge>(loader);

		List<ColumnConfig> configs = new ArrayList<ColumnConfig>();

		ColumnConfig column = new ColumnConfig("id_badge", "ID", 50);
		configs.add(column);

		column = new ColumnConfig("badge", "Identificação", 150);
		NumberField numberField = new NumberField();
		numberField.setPropertyEditor(new NumberPropertyEditor(Long.class));
		numberField.setMinValue(1);
		numberField.setMaxValue(Long.MAX_VALUE);
		numberField.getMessages().setMinText("O valor mínimo para o campo é 1");
		numberField.getMessages().setMaxText("O valor máximo para o campo é " + Long.MAX_VALUE);
		numberField.setAutoValidate(true);
		numberField.setAllowBlank(false);
		column.setEditor(new CellEditor(numberField));
		configs.add(column);
		
		column = new ColumnConfig("badge_name", "Nome", 150);
		TextField<String> textField = new TextField<String>();
		textField.setAllowBlank(false);
		textField.setRegex("[\\w\\s'-]+");
		textField.getMessages().setRegexText("Caracteres válidos: letras não acentuadas, apóstrofo, hífen e espaços");
		textField.setAutoValidate(true);
		column.setEditor(new CellEditor(textField));
		configs.add(column);

		ColumnModel cm = new ColumnModel(configs);

		StringFilter sf = new StringFilter("badge_name");
		StringFilterMessages sfm = new StringFilterMessages();
		sfm.setEmptyText("Informe o filtro...");
		sf.setMessages(sfm);
		
		NumericFilter nf = new NumericFilter("badge");
		NumericFilterMessages nfm = new NumericFilterMessages();
		nfm.setEmptyText("Informe o filtro...");
		nf.setMessages(nfm);
		
		filters = new GridFilters();
		filters.getMessages().setFilterText("Filtro");
		filters.setLocal(false);  
		filters.addFilter(sf);
		filters.addFilter(nf);

		grid = new EditorGrid<Badge>(store, cm);
		grid.disableTextSelection(false);
		grid.getView().setEmptyText("Não há dados a exibir");
		grid.addPlugin(filters);
		grid.setBorders(true);
		grid.setStripeRows(true);
		grid.setColumnLines(true);
		grid.setAutoExpandMax(1920);
		grid.setAutoExpandColumn("badge_name");		
		Tools.disallowHideColumns(grid);		

		grid.setSelectionModel(new GridSelectionModel<Badge>());  
		grid.getSelectionModel().addSelectionChangedListener(new SelectionChangedListener<Badge>() {			
			@Override
			public void selectionChanged(SelectionChangedEvent<Badge> se) {
				checkButtons();
			}
		});

		grid.addListener(Events.BeforeEdit, new Listener<GridEvent<Badge>>() {
			@Override
			public void handleEvent(final GridEvent<Badge> be) {
				if (newCard != null) {
					if (be.getRowIndex() != store.indexOf(newCard)) {
						be.setCancelled(true);
						return;
					}					
				}
			}
		});
		grid.addListener(Events.AfterEdit, new Listener<GridEvent<Badge>>() {
			@Override
			public void handleEvent(final GridEvent<Badge> be) {
				checkButtons();
			}
		});

		btnReset = new Button("Cancelar", new SelectionListener<ButtonEvent>() {  
			@Override  
			public void componentSelected(ButtonEvent ce) {  
				store.rejectChanges();
				if (newCard != null) {
					store.remove(newCard);
					newCard = null;				
				}
				checkButtons();
			}  
		});
		btnSave = new Button("Salvar", new SelectionListener<ButtonEvent>() {  
			@Override  
			public void componentSelected(final ButtonEvent ce) {
				ce.getButton().setEnabled(false);
				if (newCard == null) {
					List<RecordChange> changes = new ArrayList<RecordChange>();
					for (Record r : store.getModifiedRecords())
						for (String key : r.getChanges().keySet())
							changes.add(new RecordChange((Integer) r.getModel().get("id_badge"), key, r.getModel().get(key)));

					Multitone.svc.updateBadges(changes, new AsyncCallback<Void>() {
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
					Multitone.svc.createBadge(newCard, new AsyncCallback<Integer>() {
						@Override
						public void onFailure(Throwable caught) {
							Tools.handleException("Falha ao criar identificação", caught);
							ce.getButton().setEnabled(true);							
						}

						@Override
						public void onSuccess(Integer result) {
							ce.getButton().setEnabled(true);
							newCard.setIdBadge(result);
							store.commitChanges();
							newCard = null;
							checkButtons();
						}
					});
				}
			}  
		});

		btnAddnew = new Button("Novo", new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(ButtonEvent ce) {
				newCard = new Badge();
				store.insert(newCard, 0);
				grid.stopEditing(true);
				grid.startEditing(store.indexOf(newCard), 1);
				checkButtons();
			}				
		});

		btnDelete = new Button("Excluir", new SelectionListener<ButtonEvent>() {			
			@Override
			public void componentSelected(ButtonEvent ce) {			
				MessageBox.confirm("Excluir identificação", "Confirma a exclusão da identificação selecionada?",
						new Listener<MessageBoxEvent>() {
					@Override
					public void handleEvent(MessageBoxEvent be) {
						if (!be.getButtonClicked().getItemId().equals("yes")) {
							btnDelete.setEnabled(true);
							return;
						}

						final int id = grid.getSelectionModel().getSelectedItem().getIdBadge();
						Multitone.svc.deleteBadge(id, new AsyncCallback<Void>() {
							@Override
							public void onFailure(Throwable caught) {
								Tools.handleException("Erro ao excluir identificação", caught);
								btnDelete.setEnabled(true);
							}

							@Override
							public void onSuccess(Void result) {
								grid.getStore().remove(store.findModel("id_badge", id));
								checkButtons();
							}
						});
					}
				});
			}
		});

		btnPrint = new Button("Gerar PDF");
		Tools.setupPrintButton(btnPrint, store, ExportTypes.BADGES);
		
		btnExport = new Button("Exportar");
		Tools.setupExportButton(btnExport, store, ExportTypes.BADGES);
		
		btnImport = new Button("Importar", new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(ButtonEvent ce) {
				final ImportBadgesDialog dialog = new ImportBadgesDialog();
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
		
		PagingToolBarEx toolBar = new PagingToolBarEx(grid);
		toolBar.addComponent(btnSave);  
		toolBar.addComponent(btnReset);  
		toolBar.addComponent(btnAddnew);
		toolBar.addComponent(btnDelete);
		toolBar.addComponent(btnImport);
		toolBar.addComponent(btnPrint);
		toolBar.addComponent(btnExport);
		toolBar.bind(loader);
		cp.setBottomComponent(toolBar);
		
		toolBar.refresh();

		return cp;

	}

	private void checkButtons() {
		boolean changesPending = grid.getStore().getModifiedRecords().size() > 0;
		if (changesPending || newCard != null) {
			btnReset.setEnabled(true);
			btnSave.setEnabled(true);
			btnAddnew.setEnabled(false);
			btnDelete.setEnabled(false);
			Tools.setGridColumnEnabled(grid, false);
			btnPrint.setEnabled(false);
			btnExport.setEnabled(false);
			btnImport.setEnabled(false);
		}
		else {
			btnReset.setEnabled(false);
			btnSave.setEnabled(false);
			btnAddnew.setEnabled(true);
			Badge selected = grid.getSelectionModel().getSelectedItem();
			btnDelete.setEnabled(selected != null);
			Tools.setGridColumnEnabled(grid, true);
			btnPrint.setEnabled(true);
			btnImport.setEnabled(true);
			btnExport.setEnabled(true);
		}	
	}

}