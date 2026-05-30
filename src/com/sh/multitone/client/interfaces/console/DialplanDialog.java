package com.sh.multitone.client.interfaces.console;

import java.util.ArrayList;
import java.util.List;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.data.BaseListLoader;
import com.extjs.gxt.ui.client.data.ListLoadConfig;
import com.extjs.gxt.ui.client.data.ListLoadResult;
import com.extjs.gxt.ui.client.data.ListLoader;
import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.data.RpcProxy;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.GridEvent;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.store.Record;
import com.extjs.gxt.ui.client.widget.Dialog;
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
import com.google.gwt.user.client.Command;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.RecordChange;
import com.sh.multitone.shared.User;
import com.sh.multitone.shared.User.UserRights;

public class DialplanDialog extends Dialog {

	public DialplanDialog(final int consoleId) {
		
		setHeadingHtml("Plano de numeração");
//		setLayout(new FitLayout());
		setModal(true);
		setHideOnButtonClick(true);
		setButtons(Dialog.CLOSE);
		setAutoWidth(true);
		setAutoHeight(true);
		getButtonBar().setAlignment(HorizontalAlignment.CENTER);
		final Button btnSave = new Button("Salvar");
		final Button btnReset = new Button("Cancelar");
		getButtonBar().insert(btnReset, 0);
		getButtonBar().insert(btnSave, 0);		
		
		List<ColumnConfig> configs = new ArrayList<ColumnConfig>();
		ColumnConfig config = new ColumnConfig("building", "Unidade", 100);
		configs.add(config);
		config = new ColumnConfig("wing", "Ala", 100);
		configs.add(config);
		config = new ColumnConfig("room", "Quarto", 100);
		config.setRenderer(new GridCellRenderer<ModelData>() {
			@Override
			public Object render(ModelData model, String property,
					ColumnData config, int rowIndex, int colIndex,
					ListStore<ModelData> store, Grid<ModelData> grid) {				
				return model.get("room") + ":" + model.get("bed");
			}
		});
		configs.add(config);
		config = new ColumnConfig("extension", "Número", 100);
		config.setEditor(new CellEditor(new TextField<String>()));		
		configs.add(config);
		ColumnModel cm = new ColumnModel(configs);
		
		RpcProxy<ListLoadResult<ModelData>> proxy = new RpcProxy<ListLoadResult<ModelData>>() {
			@Override
			public void load(Object loadConfig, final AsyncCallback<ListLoadResult<ModelData>> callback) {
				Multitone.svc.getConsoleDialplan((ListLoadConfig) loadConfig, consoleId, new AsyncCallback<ListLoadResult<ModelData>>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Plano de numeração", caught);
						callback.onFailure(caught);
					}

					@Override
					public void onSuccess(ListLoadResult<ModelData> result) {
						callback.onSuccess(result);
					}
					
				});
			}
		};		
		final ListLoader<ListLoadResult<User>> loader = new BaseListLoader<ListLoadResult<User>>(proxy);
		loader.setRemoteSort(true);		
		final ListStore<ModelData> store = new ListStore<ModelData>(loader);

		final EditorGrid<ModelData> grid = new EditorGrid<ModelData>(store, cm);
		grid.setWidth(400);
		grid.setHeight(500);
		grid.disableTextSelection(false);
		grid.getView().setForceFit(true);
		grid.getView().setEmptyText("Não há dados a exibir");
		grid.setBorders(true);
		grid.setStripeRows(true);
		grid.setColumnLines(true);
		grid.setAutoExpandColumn("extension");
		Tools.disallowHideColumns(grid);		
				
		final Command checkButtons = new Command() {			
			@Override
			public void execute() {
				boolean changesPending = grid.getStore().getModifiedRecords().size() > 0;
				if (changesPending) {
					btnReset.setEnabled(true);
					btnSave.setEnabled(true);
					Tools.setGridColumnEnabled(grid, false);
				} else {
					btnReset.setEnabled(false);
					btnSave.setEnabled(false);
					Tools.setGridColumnEnabled(grid, true);
				}
			}			
		};

		grid.setSelectionModel(new GridSelectionModel<ModelData>());  
		
		grid.addListener(Events.BeforeEdit, new Listener<GridEvent<User>>() {
			@Override
			public void handleEvent(final GridEvent<User> be) {
				if (Multitone.user.getUserRights() != UserRights.ADMIN) {
					be.setCancelled(true);
					return;
				}
			}
		});
		
		grid.addListener(Events.AfterEdit, new Listener<GridEvent<User>>() {
			@Override
			public void handleEvent(final GridEvent<User> be) {
				checkButtons.execute();
			}
		});
		
		btnReset.addSelectionListener(new SelectionListener<ButtonEvent>() {  
			@Override  
			public void componentSelected(ButtonEvent ce) {  
				store.rejectChanges();
				checkButtons.execute();
			}  
		});
		
		btnSave.addSelectionListener(new SelectionListener<ButtonEvent>() {  
			@Override  
			public void componentSelected(final ButtonEvent ce) {
				ce.getButton().setEnabled(false);
				List<RecordChange> changes = new ArrayList<RecordChange>();
				for (Record r : store.getModifiedRecords()) {
					for (String key : r.getChanges().keySet()) {
						changes.add(new RecordChange((Integer) r.getModel().get("id_console_bed"), key, r.getModel().get(key)));
					}
				}
				Multitone.svc.updateConsoleBeds(changes, new AsyncCallback<Void>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Erro ao salvar alterações", caught);
						ce.getButton().setEnabled(true);
					}

					@Override
					public void onSuccess(Void result) {
						store.commitChanges();
						ce.getButton().setEnabled(true);
						checkButtons.execute();
					}
				});								
			}  
		});
		
		checkButtons.execute();
		
		loader.load();
				
		add(grid);		
	}
}
