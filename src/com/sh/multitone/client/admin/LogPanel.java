package com.sh.multitone.client.admin;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.Style.SelectionMode;
import com.extjs.gxt.ui.client.data.BaseListLoader;
import com.extjs.gxt.ui.client.data.ListLoadResult;
import com.extjs.gxt.ui.client.data.ListLoader;
import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.data.RpcProxy;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.GridEvent;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.SelectionChangedEvent;
import com.extjs.gxt.ui.client.event.SelectionChangedListener;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.store.Record;
import com.extjs.gxt.ui.client.widget.Composite;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.form.ComboBox.TriggerAction;
import com.extjs.gxt.ui.client.widget.form.SimpleComboBox;
import com.extjs.gxt.ui.client.widget.grid.CellEditor;
import com.extjs.gxt.ui.client.widget.grid.ColumnConfig;
import com.extjs.gxt.ui.client.widget.grid.ColumnModel;
import com.extjs.gxt.ui.client.widget.grid.EditorGrid;
import com.extjs.gxt.ui.client.widget.grid.GridSelectionModel;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.google.gwt.core.client.GWT;
import com.google.gwt.user.client.Window;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.LoggerRecord;
import com.sh.multitone.shared.LoggerRecord.LogLevel;

public class LogPanel extends Composite {	
	private EditorGrid<LoggerRecord> grid;
	
	private Button btnRefresh;
	private Button btnReset;
	private Button btnSave;
	
	public LogPanel() {		
		RpcProxy<ListLoadResult<LoggerRecord>> proxy = new RpcProxy<ListLoadResult<LoggerRecord>>() {
			@Override
			public void load(Object loadConfig, final AsyncCallback<ListLoadResult<LoggerRecord>> callback) {
				Multitone.svc.getLoggers(new AsyncCallback<ListLoadResult<LoggerRecord>>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Níveis de log", caught);
						callback.onFailure(caught);
					}

					@Override
					public void onSuccess(ListLoadResult<LoggerRecord> result) {
						callback.onSuccess(result);
					}
					
				});
			}
		};

		final ListLoader<ListLoadResult<ModelData>> loader = new BaseListLoader<ListLoadResult<ModelData>>(proxy);
		
		final ListStore<LoggerRecord> store = new ListStore<LoggerRecord>(loader);

		List<ColumnConfig> configs = new ArrayList<ColumnConfig>();

		ColumnConfig column = new ColumnConfig("logger", "Logger", 150);
		configs.add(column);

		column = new ColumnConfig("effective", "Nível efetivo", 100);
		configs.add(column);

		column = new ColumnConfig("level", "Nível configurado", 100);
		final SimpleComboBox<String> comboBox = new SimpleComboBox<String>();  
		comboBox.setForceSelection(true);  
		comboBox.setAllowBlank(true);
		comboBox.setEditable(false);
		comboBox.setForceSelection(true);
		comboBox.setTriggerAction(TriggerAction.ALL);  
		comboBox.add(Arrays.asList("[NULO]", "OFF", "ERROR", "WARN","INFO","DEBUG","TRACE"));
		column.setEditor(new CellEditor(comboBox) {  
			@Override  
			public Object preProcessValue(Object value) {
				if (value == null || value.equals("[NULO]"))
					return comboBox.findModel("[NULO]");
				return comboBox.findModel( ((LogLevel) value).toString());
			}  
			@Override  
			public Object postProcessValue(Object value) {
				if (value == null)
					return value;
				String levelString = (String) ((ModelData) value).get("value");
				if (levelString.equals("[NULO]"))
					return null;
				return LogLevel.valueOf(levelString);
			}  
		});
		configs.add(column);

		ColumnModel cm = new ColumnModel(configs);
	    
		grid = new EditorGrid<LoggerRecord>(store, cm);
		grid.disableTextSelection(false);
		grid.getView().setEmptyText("Não há dados a exibir");
		grid.setBorders(true);
		grid.setStripeRows(true);
		grid.setColumnLines(true);
		grid.setAutoExpandMax(1920);
		grid.setAutoExpandColumn("logger");		
		Tools.setGridColumnEnabled(grid, false);
		
		grid.setSelectionModel(new GridSelectionModel<LoggerRecord>());
		grid.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);
		grid.getSelectionModel().addSelectionChangedListener(new SelectionChangedListener<LoggerRecord>() {			
			@Override
			public void selectionChanged(SelectionChangedEvent<LoggerRecord> se) {
				checkButtons();
			}
		});
				
		grid.addListener(Events.AfterEdit, new Listener<GridEvent<LoggerRecord>>() {
			@Override
			public void handleEvent(final GridEvent<LoggerRecord> be) {
				checkButtons();
			}
		});
		
		btnRefresh = new Button("Atualizar", new SelectionListener<ButtonEvent>() {  
			@Override  
			public void componentSelected(ButtonEvent ce) {
				loader.load();
			}  
		});
		btnReset = new Button("Cancelar", new SelectionListener<ButtonEvent>() {  
			@Override  
			public void componentSelected(ButtonEvent ce) {  
				store.rejectChanges();
				checkButtons();
			}  
		});
		btnSave = new Button("Salvar", new SelectionListener<ButtonEvent>() {  
			@Override  
			public void componentSelected(final ButtonEvent ce) {
				ce.getButton().setEnabled(false);
				Map<String, LogLevel> changes = new HashMap<String, LogLevel>();
				for (Record r : store.getModifiedRecords()) {
					for (String key : r.getChanges().keySet())
						changes.put( (String) r.getModel().get("logger"), (LogLevel) r.getModel().get(key));
					
				}
				Multitone.svc.updateLoggers(changes, new AsyncCallback<Void>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Alterar nível de log", caught);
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
		});
							
		btnSave.setEnabled(false);
		btnReset.setEnabled(false);
	
		final ContentPanel cp = new ContentPanel();
		cp.setLayout(new FitLayout());
		cp.setBodyBorder(false);
		cp.setFrame(false);
		cp.setHeaderVisible(false);		
		cp.setButtonAlign(HorizontalAlignment.CENTER);
		cp.setLayout(new FitLayout());

		cp.add(grid);		
		cp.addButton(btnRefresh);
		cp.addButton(btnSave);  
		cp.addButton(btnReset);
		
		loader.load();
		
		Button btnDownload = new Button("Descarregar logs", new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(final ButtonEvent ce) {
				ce.getButton().setEnabled(false);
				Multitone.svc.downloadLogs(new AsyncCallback<String>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Descarregar logs", caught);
						ce.getButton().setEnabled(true);
					}

					@Override
					public void onSuccess(String result) {
						Window.open(GWT.getModuleBaseURL() + result, "_self", "");
						ce.getButton().setEnabled(true);						
					}
				});
			}
		});
		cp.addButton(btnDownload);
		
		initComponent(cp);
	}
	
	private void checkButtons() {
		boolean changesPending = grid.getStore().getModifiedRecords().size() > 0;
		if (changesPending) {
			btnRefresh.setEnabled(false);
			btnReset.setEnabled(true);
			btnSave.setEnabled(true);
		}
		else {
			btnRefresh.setEnabled(true);
			btnReset.setEnabled(false);
			btnSave.setEnabled(false);
		}	
	}
	
}
