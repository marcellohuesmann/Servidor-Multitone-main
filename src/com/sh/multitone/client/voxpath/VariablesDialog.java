package com.sh.multitone.client.voxpath;

import java.util.Arrays;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.Style.SelectionMode;
import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.GridEvent;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.SelectionChangedEvent;
import com.extjs.gxt.ui.client.event.SelectionChangedListener;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.grid.CellEditor;
import com.extjs.gxt.ui.client.widget.grid.ColumnConfig;
import com.extjs.gxt.ui.client.widget.grid.ColumnModel;
import com.extjs.gxt.ui.client.widget.grid.EditorGrid;
import com.extjs.gxt.ui.client.widget.grid.GridSelectionModel;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.google.gwt.dom.client.Element;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.voxpath.App;


public class VariablesDialog extends Dialog {
	private ListStore<ModelData> store;
	
	public VariablesDialog(App app) {
		setHeadingHtml("Variáveis");
		setModal(true);
		setResizable(false);
		setClosable(VoxPathPanel.readOnly);
		setHideOnButtonClick(false);
		setButtons(VoxPathPanel.readOnly ? "" : Dialog.OKCANCEL);
		setButtonAlign(HorizontalAlignment.CENTER);
		setLayout(new FitLayout());
		setSize(400, 400);
		ColumnConfig var = new ColumnConfig("var", "Variável", 80);
		var.setEditor(new CellEditor(Tools.createTextField(null, null, false, false)));		
		ColumnConfig val = new ColumnConfig("val", "Valor", 100);
		val.setEditor(new CellEditor(Tools.createTextField(null, null, false, false)));
		
		ColumnModel cm = new ColumnModel(Arrays.asList(var, val));
		
		store = new ListStore<ModelData>();
		Iterator<Entry<String, String>> it = app.getVars().entrySet().iterator();
		while (it.hasNext()) {
			Entry<String, String> e = it.next();
			BaseModel m = new BaseModel();			
			m.set("var", e.getKey());
			m.set("val", e.getValue());
			store.add(m);
		}
		
		final EditorGrid<ModelData> grid = new EditorGrid<ModelData>(store, cm);
		grid.setStripeRows(true);
		grid.getView().setForceFit(true);
		grid.setAutoExpandColumn("val");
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
				store.commitChanges();
			}
		});
		
		final Button btnAdd = new Button("Adicionar");
		final Button btnRemove = new Button("Remover");
		
		final GridSelectionModel<ModelData> sm = new GridSelectionModel<ModelData>();
		grid.setSelectionModel(sm);
		sm.setSelectionMode(SelectionMode.SINGLE);
		sm.addSelectionChangedListener(new SelectionChangedListener<ModelData>() {			
			@Override
			public void selectionChanged(SelectionChangedEvent<ModelData> se) {
				btnRemove.setEnabled(se.getSelectedItem() != null);
			}
		});
		
		final SelectionListener<ButtonEvent> listener = new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(ButtonEvent ce) {
				if (ce.getSource() == btnAdd) {
					BaseModel m = new BaseModel();
					m.set("var", "nova_variavel");
					m.set("val", "Novo valor");
					store.add(m);					
					Element e = grid.getView().getRow(m);
					int r = grid.getView().findRowIndex(e);
					grid.getView().ensureVisible(r, 0, false);
					sm.select(m, false);
				} else if (ce.getSource() == btnRemove){
					store.remove(sm.getSelectedItem());					
				} else {
					hide();
				}
			}
		};
		
		if (!VoxPathPanel.readOnly) {
			getButtonById(Dialog.OK).addSelectionListener(listener);
			getButtonById(Dialog.CANCEL).addSelectionListener(listener);
			getButtonBar().insert(btnRemove, 0);
			getButtonBar().insert(btnAdd, 0);
		}
		
		btnAdd.addSelectionListener(listener);
		btnRemove.addSelectionListener(listener);
		btnRemove.setEnabled(false);

		ContentPanel cp = new ContentPanel();
		cp.setLayout(new FitLayout());
		cp.setHeaderVisible(false);
		cp.setBodyBorder(false);
		cp.setBorders(false);
		cp.add(grid);
		
		add(cp);
	}
	
	public Map<String, String> getVars() {
		Map<String, String> map = new LinkedHashMap<String, String>();
		for (ModelData m : store.getModels()) {
			map.put((String) m.get("var"), (String) m.get("val"));
		}
		return map;
	}
}
