package com.sh.multitone.client.voxpath.editors;

import java.util.Arrays;
import java.util.List;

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
import com.extjs.gxt.ui.client.util.IconHelper;
import com.extjs.gxt.ui.client.widget.Component;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.Label;
import com.extjs.gxt.ui.client.widget.LayoutContainer;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.form.ComboBox.TriggerAction;
import com.extjs.gxt.ui.client.widget.form.SimpleComboBox;
import com.extjs.gxt.ui.client.widget.form.TextField;
import com.extjs.gxt.ui.client.widget.grid.CellEditor;
import com.extjs.gxt.ui.client.widget.grid.ColumnConfig;
import com.extjs.gxt.ui.client.widget.grid.ColumnModel;
import com.extjs.gxt.ui.client.widget.grid.EditorGrid;
import com.extjs.gxt.ui.client.widget.grid.Grid;
import com.extjs.gxt.ui.client.widget.grid.GridSelectionModel;
import com.extjs.gxt.ui.client.widget.layout.FlowData;
import com.extjs.gxt.ui.client.widget.layout.HBoxLayout;
import com.extjs.gxt.ui.client.widget.layout.HBoxLayout.HBoxLayoutAlign;
import com.extjs.gxt.ui.client.widget.layout.HBoxLayoutData;
import com.extjs.gxt.ui.client.widget.toolbar.ToolBar;
import com.google.gwt.core.shared.GWT;
import com.google.gwt.dom.client.Element;
import com.google.gwt.user.client.Command;
import com.sh.multitone.client.Tools;
import com.sh.multitone.client.voxpath.FileTextField;
import com.sh.multitone.client.voxpath.VoxPathPanel;
import com.sh.multitone.shared.KeyValueModel;
import com.sh.multitone.shared.voxpath.MessageItem;
import com.sh.multitone.shared.voxpath.MessageItem.MessageType;
import com.sh.multitone.shared.voxpath.MessageList;

public class MessageWidget extends ContentPanel {
	private MessageList msg;
	private StopDigitsField stopDigits;
	private ListStore<ModelData> store;
	
	public MessageWidget(MessageList msg) {
		this(msg, null);
	}

		
	public MessageWidget(final MessageList msg, final List<String> localStreams) {
		this.msg = msg;
		stopDigits = new StopDigitsField();
		stopDigits.setReadOnly(VoxPathPanel.readOnly);
		
		boolean isAcd = localStreams != null;

		ToolBar top = new ToolBar();
		top.setAlignment(HorizontalAlignment.CENTER);
		top.add(new Label("Interromper com dígitos:"));
		top.add(stopDigits);
		
		ListStore<KeyValueModel> typeStore = new ListStore<KeyValueModel>();
		for (MessageType t : MessageType.values()) {
			if (isAcd) {
				if (t != MessageType.FILE && t != MessageType.LOCALSTREAM) continue;
			} else {
				if (t == MessageType.LOCALSTREAM) continue;
			}
			typeStore.add(new KeyValueModel(t.ordinal(), t.toString()));
		}
		ColumnConfig type = Tools.createComboEditorColumn("type", "Tipo", 65, false, typeStore);
		type.setSortable(false);
		
		ColumnConfig value = new ColumnConfig("value", "Valor", 150);
		value.setEditor(new CellEditor(new TextField<String>()));
		value.setSortable(false);
		
		final ColumnModel cm = new ColumnModel(Arrays.asList(type, value));
		store = new ListStore<ModelData>();
		
		final EditorGrid<ModelData> grid = new EditorGrid<ModelData>(store, cm);
//		grid.getView().setAutoFill(true);
		grid.getView().setForceFit(true);
		grid.setAutoExpandColumn("value");
		grid.setStripeRows(true);
		Tools.disallowHideColumns(grid);

		final GridSelectionModel<ModelData> sm = new GridSelectionModel<ModelData>();
		sm.setSelectionMode(SelectionMode.SINGLE);
		grid.setSelectionModel(sm);

		grid.addListener(Events.BeforeEdit, new Listener<GridEvent<ModelData>>() {
			@Override
			public void handleEvent(GridEvent<ModelData> be) {
				if (VoxPathPanel.readOnly) {
					be.setCancelled(true);
					return;
				}
				ColumnConfig column = cm.getColumn(be.getColIndex());
				if (!"value".equals(column.getId())) return;
				
				if (be.getModel().get("type").equals(MessageType.FILE.ordinal())) {
					column.setEditor(new CellEditor(new FileTextField(new Button("..."), false)));
				} else if (be.getModel().get("type").equals(MessageType.LOCALSTREAM.ordinal())) {
					final SimpleComboBox<String> streams = new SimpleComboBox<String>();
					GWT.log(localStreams.toString());
					streams.add(localStreams);
					streams.setAllowBlank(false);
					streams.setTriggerAction(TriggerAction.ALL);
					streams.setEditable(false);
					streams.setForceSelection(true);			
					
					CellEditor editor = new CellEditor(streams) {  
						@Override  
						public Object preProcessValue(Object value) {
							return streams.findModel((String) value);
						}  
						@Override  
						public Object postProcessValue(Object value) {
							return streams.getSimpleValue();
						}  
					};
					
					column.setEditor(editor);
				} else {
					column.setEditor(new CellEditor(new TextField<String>()));
				}
			}			
		});
		
		grid.addListener(Events.AfterEdit, new Listener<GridEvent<ModelData>>() {
			@Override
			public void handleEvent(GridEvent<ModelData> be) {
				store.commitChanges();
			}			
		});
		
		final Button btnAdd = new Button("", IconHelper.create("voxpath/icon-plus.png", 24, 24));
		final Button btnRemove = new Button("", IconHelper.create("voxpath/icon-minus.png", 24, 24));
		final Button btnUp = new Button("", IconHelper.create("voxpath/icon-up.png", 24, 24));
		final Button btnDown = new Button("", IconHelper.create("voxpath/icon-down.png", 24, 24));
		
		SelectionListener<ButtonEvent> listener = new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(ButtonEvent ce) {
				if (ce.getButton() == btnAdd) {
					BaseModel m = new BaseModel();
					m.set("type", MessageType.FILE.ordinal());
					m.set("value", null);
					store.add(m);
					sm.select(m, false);
					Tools.ensureModelVisible(grid, m);
				} else if (ce.getButton() == btnRemove) {
					store.remove(sm.getSelectedItem());
				} else if (ce.getButton() == btnUp) {					
					int current = store.getModels().indexOf(sm.getSelectedItem());					
					swapModels(grid, current, current - 1);
				} else if (ce.getButton() == btnDown) {
					int current = store.getModels().indexOf(sm.getSelectedItem());					
					swapModels(grid, current, current + 1);
				}				
			}
		};	
		
		btnAdd.addSelectionListener(listener);
		btnRemove.addSelectionListener(listener);
		btnUp.addSelectionListener(listener);
		btnDown.addSelectionListener(listener);
		
		final Command checkButtons = new Command() {			
			@Override
			public void execute() {
				btnRemove.setEnabled(false);
				btnUp.setEnabled(false);
				btnDown.setEnabled(false);

				ModelData m = sm.getSelectedItem();
				if (m == null) return;
				btnRemove.setEnabled(true);
				if (store.getModels().size() == 0) return;

				Element e = grid.getView().getRow(m);
				int r = grid.getView().findRowIndex(e);				
				btnUp.setEnabled(r != 0);
				btnDown.setEnabled(r != store.getModels().size() - 1);
			}
		};
		
		sm.addSelectionChangedListener(new SelectionChangedListener<ModelData>() {			
			@Override
			public void selectionChanged(SelectionChangedEvent<ModelData> se) {
				checkButtons.execute();				
			}
		});
		
		LayoutContainer lc = new LayoutContainer();
		FlowData data = new FlowData(2);		
		lc.add(btnUp, data);
		lc.add(btnDown, data);
		lc.add(btnAdd, data);
		lc.add(btnRemove, data);
		for (Component c : lc.getItems()) ((Button)c).setSize(28, 24);
		
		HBoxLayout cpLayout = new HBoxLayout();		
		cpLayout.setHBoxLayoutAlign(HBoxLayoutAlign.STRETCHMAX);
		setLayout(cpLayout);
		setHeaderVisible(false);
		setBorders(false);
		setBodyBorder(false);
						
		HBoxLayoutData hdata = new HBoxLayoutData();
		hdata.setFlex(1);		
		add(grid, hdata);
		
		if (VoxPathPanel.readOnly) {
			grid.setHeight(200);
		} else {
			hdata = new HBoxLayoutData();
			hdata.setFlex(0);		
			add(lc, hdata);
		}
		
		if (!isAcd) {
			stopDigits.setValue(msg.getStopDigits());
			setTopComponent(top);
		} 
		
		for (MessageItem mi : msg.getMessages()) {
			store.add(mi.toModel());
		}
		
		
		checkButtons.execute();
	}

	private void swapModels(Grid<ModelData> grid, int i0, int i1) {
		ListStore<ModelData> store = grid.getStore();
		ModelData m0 = store.getAt(i0);
		ModelData m1 = store.getAt(i1);
		BaseModel temp = new BaseModel(m0.getProperties());
		m0.set("type", m1.get("type"));
		m0.set("value", m1.get("value"));
		m1.set("type", temp.get("type"));
		m1.set("value", temp.get("value"));
		store.update(m0);
		store.update(m1);
		grid.getSelectionModel().select(m1, false);
		Tools.ensureModelVisible(grid, m1);
	}

	public void commit() {
		msg.setStopDigits(stopDigits.getValue());
		msg.getMessages().clear();
		for (ModelData m : store.getModels()) {
			MessageItem mi = new MessageItem();
			mi.fromModel(m);
			msg.getMessages().add(mi);
		}
	}
	
	public boolean isValid() { 
		return stopDigits.isValid();
	}
}
