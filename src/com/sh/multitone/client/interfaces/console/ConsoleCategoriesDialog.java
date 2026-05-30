package com.sh.multitone.client.interfaces.console;

import java.util.ArrayList;
import java.util.List;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.Style.SelectionMode;
import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.GridEvent;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.grid.CellEditor;
import com.extjs.gxt.ui.client.widget.grid.CheckBoxSelectionModel;
import com.extjs.gxt.ui.client.widget.grid.ColumnConfig;
import com.extjs.gxt.ui.client.widget.grid.ColumnModel;
import com.extjs.gxt.ui.client.widget.grid.EditorGrid;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.ConsoleCategory;
import com.sh.multitone.shared.ConsoleInterface;
import com.sh.multitone.shared.KeyValueModel;

public class ConsoleCategoriesDialog extends Dialog {
	public ConsoleCategoriesDialog(final ConsoleInterface console, ListStore<KeyValueModel> categoryStore) {

		List<ColumnConfig> configs = new ArrayList<ColumnConfig>();  
		final CheckBoxSelectionModel<ModelData> sm = new CheckBoxSelectionModel<ModelData>();  
		sm.setSelectionMode(SelectionMode.MULTI);
		
		configs.add(sm.getColumn());  

		ColumnConfig column = new ColumnConfig();  
		column.setId("category");  
		column.setHeaderHtml("Categoria");  
		column.setWidth(300);  
		configs.add(column);  

		column = new ColumnConfig();  
		column.setId("timeout");  
		column.setHeaderHtml("Atraso (s)");
		column.setEditor(new CellEditor(Tools.createNumericField(null, null, false, 0, 3600)));
		column.setWidth(100);  
		configs.add(column);

		final ListStore<ModelData> store = new ListStore<ModelData>();  	     
		for (KeyValueModel kvm : categoryStore.getModels()) {
			BaseModel model = new BaseModel();
			model.set("id_category", kvm.getKey());
			model.set("category", kvm.getValue());
			model.set("timeout", 0);
			store.add(model);			
		}
		ColumnModel cm = new ColumnModel(configs);  

		EditorGrid<ModelData> grid = new EditorGrid<ModelData>(store, cm);  
		grid.setSelectionModel(sm);  
		grid.setBorders(true);  
		grid.setColumnReordering(true);  
		grid.addPlugin(sm);
		grid.setWidth(500);
		grid.setHeight(500);
		
		for (ConsoleCategory cc : console.getEventCategories()) {
			ModelData model = store.findModel("id_category", cc.getCategoryId());
			if (model == null) continue;
			model.set("timeout", cc.getTimeout());
			sm.select(model, true);
		}

		grid.addListener(Events.AfterEdit, new Listener<GridEvent<ModelData>>() {
			@Override
			public void handleEvent(final GridEvent<ModelData> be) {
				store.commitChanges();
			}
		});
		
		setHeadingHtml("Categorias de eventos");
		setButtons(Dialog.OKCANCEL);
		setModal(true);
		SelectionListener<ButtonEvent> listener = new SelectionListener<ButtonEvent>() {
			
			@Override
			public void componentSelected(final ButtonEvent ce) {
				if (ce.getButton() == getButtonById(Dialog.CANCEL)) {
					hide();
					return;
				}
				
				final List<ConsoleCategory> categories = new ArrayList<ConsoleCategory>();
				for (ModelData model : sm.getSelectedItems()) {
					ConsoleCategory cc = new ConsoleCategory();
					cc.setCategory((String) model.get("category"));
					cc.setCategoryId((int) model.get("id_category"));
					cc.setTimeout((int) model.get("timeout"));
					categories.add(cc);
				}
				ce.getButton().setEnabled(false);
				Multitone.svc.updateConsoleCategories(console.getIdConsole(), categories, new AsyncCallback<Void>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Falha ao atualizar categorias de eventos", caught);
						ce.getButton().setEnabled(true);
					}

					@Override
					public void onSuccess(Void result) {
						console.getEventCategories().clear();
						console.getEventCategories().addAll(categories);
						hide();
					}
				});
			}
		};
		
		getButtonById(Dialog.OK).addSelectionListener(listener);
		getButtonById(Dialog.CANCEL).addSelectionListener(listener);
		
		setAutoHeight(true);
		setAutoWidth(true);
		setButtonAlign(HorizontalAlignment.CENTER);
		
		add(grid);
	}
}
