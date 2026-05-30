package com.sh.multitone.client.setup;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.Style.SelectionMode;
import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.EditorEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.GridEvent;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.SelectionChangedEvent;
import com.extjs.gxt.ui.client.event.SelectionChangedListener;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.store.Record;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.MessageBox;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.form.FormPanel;
import com.extjs.gxt.ui.client.widget.form.TextField;
import com.extjs.gxt.ui.client.widget.grid.CellEditor;
import com.extjs.gxt.ui.client.widget.grid.ColumnConfig;
import com.extjs.gxt.ui.client.widget.grid.ColumnData;
import com.extjs.gxt.ui.client.widget.grid.ColumnModel;
import com.extjs.gxt.ui.client.widget.grid.EditorGrid;
import com.extjs.gxt.ui.client.widget.grid.Grid;
import com.extjs.gxt.ui.client.widget.grid.GridCellRenderer;
import com.extjs.gxt.ui.client.widget.grid.GridSelectionModel;
import com.extjs.gxt.ui.client.widget.grid.RowNumberer;
import com.extjs.gxt.ui.client.widget.toolbar.ToolBar;
import com.google.gwt.user.client.Command;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.KeyValueModel;
import com.sh.multitone.shared.task.PagerRecipient;
import com.sh.multitone.shared.task.PagerTaskAction;
import com.sh.multitone.shared.task.Task.TaskSteps;

public class PagerTaskDialog extends TaskDialog {
	private ModelData newRecipient = null;
	private ListStore<KeyValueModel> pagerStore = new ListStore<KeyValueModel>();
	
	public PagerTaskDialog(final PagerTaskAction task, final TaskSteps step) {
		super(step);
		
		final TextField<String> txtName = Tools.createTextField(null, "Nome", false, false);
		
		final TextField<String> txtFormat = Tools.createTextField(null, "Formato", false, false);
		txtFormat.setTitle("$e\tEvento\n"
				+ "$u\tUnidade\n"
				+ "$w\tAla\n"
				+ "$r\tQuarto\n"
				+ "$rb\tQuarto[:Leito]\n"
				+ "$b\tLeito");
			
		final FormPanel form = new FormPanel();
		form.setLabelWidth(150);
		form.setHeaderVisible(false);
		form.add(txtName);
		form.add(txtFormat);
		
		add(form);
		
		List<ColumnConfig> configs = new ArrayList<ColumnConfig>();
		RowNumberer r = new RowNumberer();  
		configs.add(r);
		
		ColumnConfig column = Tools.createTimeEditorColumn("offset", "Atraso", 50, false); 
		column.setSortable(false);
		configs.add(column);

		column = new ColumnConfig("pagers", "Pagers", 150);
		column.setSortable(false);
		column.setRenderer(new GridCellRenderer<ModelData>() {
			@Override
			public Object render(ModelData model, String property,
					ColumnData config, int rowIndex, int colIndex,
					ListStore<ModelData> store, Grid<ModelData> grid) {
				@SuppressWarnings("unchecked")
				List<Integer> pagers = (List<Integer>) model.get("pagers");
				return getPagerList(pagers);
			}
		});
		configs.add(column);
		
		ColumnModel cm = new ColumnModel(configs);
		final ListStore<ModelData> store = new ListStore<ModelData>();
		final EditorGrid<ModelData> grid = new EditorGrid<ModelData>(store, cm);
		grid.addPlugin(r);
		grid.disableTextSelection(false);
		grid.getView().setForceFit(true);
		grid.getView().setEmptyText("Adicione um destinatário");
		grid.setBorders(true);
		grid.setStripeRows(true);
		grid.setColumnLines(true);
		grid.setAutoExpandColumn("pagers");
		grid.setSize(500, 350);
		Tools.disallowHideColumns(grid);		

		
		final Button btnReset = new Button("Cancelar");
		final Button btnSave = new Button("Aplicar");		
		final Button btnDelete = new Button("Excluir");
		final Button btnAddnew = new Button("Novo");
		
		final Command cmdCheckButtons = new Command() {			
			@Override
			public void execute() {
				boolean changesPending = store.getModifiedRecords().size() > 0;
				if (changesPending || newRecipient != null) {
					btnReset.setEnabled(true);
					btnSave.setEnabled(true);
					btnAddnew.setEnabled(false);
					btnDelete.setEnabled(false);
					Tools.setGridColumnEnabled(grid, false);
				}
				else {
					btnReset.setEnabled(false);
					btnSave.setEnabled(false);
					btnAddnew.setEnabled(true);
					btnDelete.setEnabled(!grid.getSelectionModel().getSelectedItems().isEmpty());
					Tools.setGridColumnEnabled(grid, true);
				}
			}
		};

		for (ColumnConfig c : configs) {
			CellEditor editor = c.getEditor();
			if (editor == null)
				continue;
			editor.addListener(Events.CancelEdit, new Listener<EditorEvent>() {
				@Override
				public void handleEvent(EditorEvent be) {
					cmdCheckButtons.execute();
				}
			});
		}

		grid.setSelectionModel(new GridSelectionModel<ModelData>());
		grid.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);
		grid.getSelectionModel().addSelectionChangedListener(new SelectionChangedListener<ModelData>() {			
			@Override
			public void selectionChanged(SelectionChangedEvent<ModelData> se) {
				cmdCheckButtons.execute();
			}
		});

		grid.addListener(Events.CellDoubleClick,  new Listener<GridEvent<ModelData>>() {
			@Override
			public void handleEvent(GridEvent<ModelData> be) {
				if (grid.getColumnModel().getColumn(be.getColIndex()).getId().equals("pagers")) {
					if (newRecipient != null) {
						if (be.getRowIndex() != store.indexOf(newRecipient)) {
							be.setCancelled(true);
							return;
						}					
					}
					@SuppressWarnings("unchecked")
					List<Integer> pagers = (List<Integer>) grid.getSelectionModel().getSelectedItem().get("pagers");
					final PagerSelectionDialog d = new PagerSelectionDialog(pagers);
					d.getButtonById(Dialog.OK).addSelectionListener(new SelectionListener<ButtonEvent>() {
						@Override
						public void componentSelected(ButtonEvent ce) {
							Record rec = store.getRecord(grid.getSelectionModel().getSelectedItem());
							rec.beginEdit();
							rec.set("pagers", d.getSelection());
							rec.endEdit();
							cmdCheckButtons.execute();
						}
					});
					d.show();
				}
			}			
		});
		
		grid.addListener(Events.BeforeEdit, new Listener<GridEvent<ModelData>>() {
			@Override
			public void handleEvent(final GridEvent<ModelData> be) {
				if (newRecipient != null) {
					if (be.getRowIndex() != store.indexOf(newRecipient)) {
						be.setCancelled(true);
						return;
					}					
				}
			}
		});
		grid.addListener(Events.AfterEdit, new Listener<GridEvent<ModelData>>() {
			@Override
			public void handleEvent(final GridEvent<ModelData> be) {
				cmdCheckButtons.execute();
			}
		});
		
		SelectionListener<ButtonEvent> listener = new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(final ButtonEvent be) {
				if (be.getButton() == btnReset) {
					store.rejectChanges();
					if (newRecipient != null) {
						store.remove(newRecipient);
						newRecipient = null;				
					}
				} else if (be.getButton() == btnSave) {					
					store.commitChanges();
					newRecipient = null;
				} else if (be.getButton() == btnAddnew) {
					PagerRecipient pr = new PagerRecipient();
					newRecipient = pr.toModel();
					store.add(newRecipient);
					grid.stopEditing(true);
					grid.startEditing(store.indexOf(newRecipient), 1);
				} else if (be.getButton() == btnDelete) {
					store.remove(grid.getSelectionModel().getSelectedItem());
				} else if (be.getButton() == getButtonById(Dialog.OK)) {
					if (btnReset.isEnabled()) return;
					if (store.getModels().isEmpty()) return;
					if (!form.isValid()) return;
					
					for (int i = 1; i < store.getCount(); i++) {
						PagerRecipient pr0 = PagerRecipient.fromModel(store.getModels().get(i-1));
						PagerRecipient pr1 = PagerRecipient.fromModel(store.getModels().get(i));
						if (pr1.getOffset() > pr0.getOffset()) continue;
						MessageBox.info("Envio de pager", "Os tempos de atraso devem ser progressivos", null);
						return;
					}
					
					final PagerTaskAction pta = new PagerTaskAction();
					pta.setName(txtName.getValue());
					pta.setFormat(txtFormat.getValue());
					pta.getRecipients().clear();
					for (ModelData m : store.getModels()) {
						pta.getRecipients().add(PagerRecipient.fromModel(m));
					}
					copy = pta;
					saved = true;
					hide();
				} else if (be.getButton() == getButtonById(Dialog.CANCEL)) {
					hide();
				}
				cmdCheckButtons.execute();
			}			
		};
				
		btnSave.addSelectionListener(listener);
		btnReset.addSelectionListener(listener);
		btnDelete.addSelectionListener(listener);
		btnAddnew.addSelectionListener(listener);
		
		add(grid);
		
		ToolBar toolBar = new ToolBar();
		toolBar.setAlignment(HorizontalAlignment.CENTER);
		toolBar.add(btnAddnew);
		toolBar.add(btnSave);
		toolBar.add(btnReset);
		toolBar.add(btnDelete);

		add(toolBar);
		
		setHeadingHtml("Envio de pager");
		setButtons(Dialog.OKCANCEL);
		setButtonAlign(HorizontalAlignment.CENTER);
		setHideOnButtonClick(false);
		setModal(true);		
		getButtonById(Dialog.OK).addSelectionListener(listener);
		getButtonById(Dialog.CANCEL).addSelectionListener(listener);
		setAutoWidth(true);
		setAutoHeight(true);
		
		
		Multitone.svc.getSetupData(Arrays.asList("pagers"), new AsyncCallback<Map<String,List<? extends BaseModel>>>() {
			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Falha ao carregar pagers", caught);
			}

			@Override
			public void onSuccess(Map<String, List<? extends BaseModel>> result) {
				@SuppressWarnings("unchecked")
				List<KeyValueModel> pagers = (List<KeyValueModel>) result.get("pagers");
				pagerStore.add(pagers);
				
				txtName.setValue(task.getName());
				txtFormat.setValue(task.getFormat());
				for (PagerRecipient pr : task.getRecipients()) {
					store.add(pr.toModel());
				}
				
			}
		});
		cmdCheckButtons.execute();	
	}
	
	private String getPagerList(List<Integer> ids) {
		String list = "";
		Iterator<Integer> it = ids.iterator();
		while (it.hasNext()) {
			list += pagerStore.findModel("id", it.next()).getValue();
			if (it.hasNext()) list += ",";
		}
		return list;
	}
}
