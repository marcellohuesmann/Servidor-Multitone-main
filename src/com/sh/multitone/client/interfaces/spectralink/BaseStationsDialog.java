package com.sh.multitone.client.interfaces.spectralink;

import java.util.ArrayList;
import java.util.List;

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
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.GridEvent;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.MessageBoxEvent;
import com.extjs.gxt.ui.client.event.SelectionChangedEvent;
import com.extjs.gxt.ui.client.event.SelectionChangedListener;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.store.Record;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.MessageBox;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.form.NumberField;
import com.extjs.gxt.ui.client.widget.form.TextField;
import com.extjs.gxt.ui.client.widget.grid.CellEditor;
import com.extjs.gxt.ui.client.widget.grid.ColumnConfig;
import com.extjs.gxt.ui.client.widget.grid.ColumnModel;
import com.extjs.gxt.ui.client.widget.grid.EditorGrid;
import com.extjs.gxt.ui.client.widget.grid.GridSelectionModel;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.extjs.gxt.ui.client.widget.toolbar.ToolBar;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.ExportSettings.ExportTypes;
import com.sh.multitone.shared.RecordChange;
import com.sh.multitone.shared.User.UserRights;

public class BaseStationsDialog extends Dialog {
	public EditorGrid<ModelData> grid;

	private Button btnReset;
	private Button btnSave;
	private Button btnDelete;
	private Button btnAddnew;
	private Button btnPrint;
	private Button btnExport;

	private ModelData newBaseStation = null;

	public BaseStationsDialog() {				
		setHeadingText("Antenas");
		setButtons("");
		setWidth(640);
		setHeight(480);
		add(createGrid());
		setLayout(new FitLayout());
	}

	private ContentPanel createGrid() {
		RpcProxy<ListLoadResult<ModelData>> proxy = new RpcProxy<ListLoadResult<ModelData>>() {
			@Override
			public void load(Object loadConfig, final AsyncCallback<ListLoadResult<ModelData>> callback) {
				Multitone.svc.getBaseStations((ListLoadConfig) loadConfig, new AsyncCallback<ListLoadResult<ModelData>>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Antenas", caught);
						callback.onFailure(caught);
					}

					@Override
					public void onSuccess(ListLoadResult<ModelData> result) {
						callback.onSuccess(result);
						btnPrint.setEnabled(!result.getData().isEmpty());
						btnExport.setEnabled(!result.getData().isEmpty());
					}

				});
			}
		};

		ListLoader<ListLoadResult<ModelData>> loader = new BaseListLoader<ListLoadResult<ModelData>>(proxy);
		loader.setRemoteSort(true);
		loader.setSortField("id_base_station");
		loader.setSortDir(SortDir.ASC);

		final ListStore<ModelData> store = new ListStore<ModelData>(loader);

		List<ColumnConfig> configs = new ArrayList<ColumnConfig>();		

		ColumnConfig column = new ColumnConfig("id_base_station", "ID", 50);
		configs.add(column);

		column = new ColumnConfig("rpn", "RPN", 50);
		NumberField numberField = Tools.createNumericField(null, null, false, 0, 255);
		column.setEditor(new CellEditor(numberField));
		configs.add(column);

		column = new ColumnConfig("base_station", "Antena", 200);
		TextField<String> textField = new TextField<String>();
		textField.setAllowBlank(false);
		column.setEditor(new CellEditor(textField));
		configs.add(column);

		ColumnModel cm = new ColumnModel(configs);

		grid = new EditorGrid<ModelData>(store, cm);
		grid.disableTextSelection(false);
		grid.getView().setForceFit(true);
		grid.getView().setEmptyText("Não há dados a exibir");
		grid.setBorders(true);
		grid.setStripeRows(true);
		grid.setColumnLines(true);
		grid.setAutoExpandColumn("base_station");		
		Tools.disallowHideColumns(grid);		

		grid.setSelectionModel(new GridSelectionModel<ModelData>());  
		grid.getSelectionModel().addSelectionChangedListener(new SelectionChangedListener<ModelData>() {			
			@Override
			public void selectionChanged(SelectionChangedEvent<ModelData> se) {
				checkButtons();
			}
		});

		grid.addListener(Events.BeforeEdit, new Listener<GridEvent<ModelData>>() {
			@Override
			public void handleEvent(final GridEvent<ModelData> be) {
				if (Multitone.user.getUserRights() != UserRights.ADMIN) {
					be.setCancelled(true);
				} else if (newBaseStation != null) {
					if (be.getRowIndex() != store.indexOf(newBaseStation)) {
						be.setCancelled(true);
						return;
					} 
				} 
			}
		});
		grid.addListener(Events.AfterEdit, new Listener<GridEvent<ModelData>>() {
			@Override
			public void handleEvent(final GridEvent<ModelData> be) {
				checkButtons();
			}
		});

		btnReset = new Button("Cancelar", new SelectionListener<ButtonEvent>() {  
			@Override  
			public void componentSelected(ButtonEvent ce) {  
				store.rejectChanges();
				if (newBaseStation != null) {
					store.remove(newBaseStation);
					newBaseStation = null;				
				}
				checkButtons();
			}  
		});
		btnSave = new Button("Salvar", new SelectionListener<ButtonEvent>() {  
			@Override  
			public void componentSelected(final ButtonEvent ce) {
				ce.getButton().setEnabled(false);
				if (newBaseStation == null) {
					List<RecordChange> changes = new ArrayList<RecordChange>();
					for (Record r : store.getModifiedRecords())
						for (String key : r.getChanges().keySet())
							changes.add(new RecordChange((Integer) r.getModel().get("id_base_station"), key, r.getModel().get(key)));

					Multitone.svc.updateBaseStations(changes, new AsyncCallback<Void>() {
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
					Multitone.svc.createBaseStation(newBaseStation, new AsyncCallback<Integer>() {
						@Override
						public void onFailure(Throwable caught) {
							Tools.handleException("Falha ao criar estação base", caught);
							ce.getButton().setEnabled(true);							
						}

						@Override
						public void onSuccess(Integer result) {
							ce.getButton().setEnabled(true);
							newBaseStation.set("id_base_station", result);
							store.commitChanges();
							grid.getSelectionModel().deselectAll();
							grid.getSelectionModel().select(false, newBaseStation);
							newBaseStation = null;
							checkButtons();
						}
					});
				}
			}  
		});

		btnAddnew = new Button("Nova", new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(ButtonEvent ce) {
				newBaseStation = new BaseModel();
				store.insert(newBaseStation, 0);
				grid.stopEditing(true);
				grid.startEditing(store.indexOf(newBaseStation), 1);
				checkButtons();
			}				
		});

		btnDelete = new Button("Excluir", new SelectionListener<ButtonEvent>() {			
			@Override
			public void componentSelected(ButtonEvent ce) {			
				MessageBox.confirm("Excluir antena", "Confirma a exclusão da antena?", new Listener<MessageBoxEvent>() {
					@Override
					public void handleEvent(MessageBoxEvent be) {
						if (!be.getButtonClicked().getItemId().equals("yes")) {
							btnDelete.setEnabled(true);
							return;
						}

						final int id = (Integer) grid.getSelectionModel().getSelectedItem().get("id_base_station");
						Multitone.svc.deleteBaseStation(id, new AsyncCallback<Void>() {

							@Override
							public void onFailure(Throwable caught) {
								Tools.handleException("Erro ao excluir antena", caught);
								btnDelete.setEnabled(true);
							}

							@Override
							public void onSuccess(Void result) {
								grid.getStore().remove(store.findModel("id_base_station", id));
								btnDelete.setEnabled(true);
								checkButtons();
							}
						});
					}
				});
			}
		});

		// FIXME
		btnPrint = new Button("Gerar PDF"); 
		Tools.setupPrintButton(btnPrint, store, ExportTypes.EVENT_CATEGORIES);
		btnExport = new Button("Exportar"); 
		Tools.setupExportButton(btnExport, store, ExportTypes.EVENT_CATEGORIES);

		btnSave.setEnabled(false);
		btnReset.setEnabled(false);
		btnDelete.setEnabled(false);
		btnPrint.setEnabled(false);
		btnExport.setEnabled(false);;

		ContentPanel cp = new ContentPanel();
		cp.setBodyBorder(true);
		cp.setFrame(true);
		cp.setHeadingText("");
		cp.setButtonAlign(HorizontalAlignment.CENTER);
		cp.setLayout(new FitLayout());

		cp.add(grid);

		ToolBar bar = new ToolBar();
		bar.setAlignment(HorizontalAlignment.CENTER);
		if (Multitone.user.getUserRights() == UserRights.ADMIN) {
			bar.add(btnSave);  
			bar.add(btnReset);  
			bar.add(btnAddnew);
			bar.add(btnDelete);
		}
//		bar.add(btnPrint);
//		bar.add(btnExport);

		cp.setBottomComponent(bar);
		loader.load();

		return cp;

	}

	private void checkButtons() {
		boolean changesPending = grid.getStore().getModifiedRecords().size() > 0;
		if (changesPending || newBaseStation != null) {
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
			ModelData selected = grid.getSelectionModel().getSelectedItem();
			if (selected == null)
				btnDelete.setEnabled(false);
			else
				btnDelete.setEnabled(true);
			Tools.setGridColumnEnabled(grid, true);
			btnPrint.setEnabled(false);
		}	
	}

}