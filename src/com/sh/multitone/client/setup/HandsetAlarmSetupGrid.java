package com.sh.multitone.client.setup;

import java.util.ArrayList;
import java.util.List;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.Style.SelectionMode;
import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.GridEvent;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.MessageBoxEvent;
import com.extjs.gxt.ui.client.event.SelectionChangedEvent;
import com.extjs.gxt.ui.client.event.SelectionChangedListener;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.widget.Composite;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.MessageBox;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.grid.ColumnConfig;
import com.extjs.gxt.ui.client.widget.grid.ColumnModel;
import com.extjs.gxt.ui.client.widget.grid.Grid;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.extjs.gxt.ui.client.widget.toolbar.ToolBar;
import com.google.gwt.event.logical.shared.HasValueChangeHandlers;
import com.google.gwt.event.logical.shared.ValueChangeEvent;
import com.google.gwt.event.logical.shared.ValueChangeHandler;
import com.google.gwt.event.shared.EventBus;
import com.google.gwt.event.shared.GwtEvent;
import com.google.gwt.event.shared.HandlerRegistration;
import com.google.gwt.event.shared.SimpleEventBus;
import com.google.gwt.user.client.Command;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.HandsetAlarmSetup;
import com.sh.multitone.shared.User.UserRights;

public class HandsetAlarmSetupGrid extends Composite implements HasValueChangeHandlers<HandsetAlarmSetup> {
	private EventBus bus = new SimpleEventBus();
	private Grid<ModelData> grid;
	private Command loader;
	
	public HandsetAlarmSetupGrid() {
		addStyleName("soft-mask");
		final Button btnNew = new Button("Novo");	
		final Button btnDelete = new Button("Excluir");
		
		final Command checkButtonsCmd = new Command() {
			@Override
			public void execute() {
				boolean selected = grid.getSelectionModel().getSelectedItem() != null;
				btnDelete.setEnabled(selected);
				btnNew.setEnabled(true);
			}			
		};

		final ListStore<ModelData> store = new ListStore<ModelData>();
		
		loader = new Command() {
			@Override
			public void execute() {
				Multitone.svc.getHandsetAlarmSetupList(new AsyncCallback<List<HandsetAlarmSetup>>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Falha ao obter perfis de alarme", caught);
					}
	
					@Override
					public void onSuccess(List<HandsetAlarmSetup> result) {
						List<ModelData> list = new ArrayList<ModelData>();
						for (HandsetAlarmSetup has : result) {
							list.add(has.toModel());
						}
						store.removeAll();
						store.add(list);
						checkButtonsCmd.execute();
					}
				});
			}			
		};
			
		List<ColumnConfig> configs = new ArrayList<ColumnConfig>();
		ColumnConfig column = new ColumnConfig("id_handset_alarm_setup", "ID", 50);
		configs.add(column);

		column = new ColumnConfig("handset_alarm_setup", "Nome", 150);
		configs.add(column);
		
		ColumnModel cm = new ColumnModel(configs);

		grid = new Grid<ModelData>(store, cm);
		grid.getView().setEmptyText("Não há dados a exibir");
		grid.setBorders(true);
		grid.setStripeRows(true);
		grid.setColumnLines(true);
		grid.setAutoExpandMax(1920);
		grid.setAutoExpandColumn("handset_alarm_setup");		
		
		grid.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);
		
		grid.addListener(Events.RowDoubleClick, new Listener<GridEvent<ModelData>>() {
			@Override
			public void handleEvent(GridEvent<ModelData> be) {
				checkButtonsCmd.execute();
				if (grid.getSelectionModel().getSelectedItem() == null) return;
				HandsetAlarmSetup has = (HandsetAlarmSetup) grid.getSelectionModel().getSelectedItem().get("has");
				ValueChangeEvent.fire(HandsetAlarmSetupGrid.this, has);
				setEnabled(false);
			}
		});
		
		grid.getSelectionModel().addSelectionChangedListener(new SelectionChangedListener<ModelData>() {			
			@Override
			public void selectionChanged(SelectionChangedEvent<ModelData> se) {
				checkButtonsCmd.execute();
			}
		});

		btnDelete.addSelectionListener(new SelectionListener<ButtonEvent>() {			
			@Override
			public void componentSelected(final ButtonEvent ce) {
				MessageBox.confirm("Excluir perfil de alarme", "Confirma a exclusão do perfil de alerta selecionado?", new Listener<MessageBoxEvent>() {
					@Override
					public void handleEvent(MessageBoxEvent be) {
						if (!be.getButtonClicked().getItemId().equals(Dialog.YES)) {
							return;
						}

						ce.getButton().setEnabled(false);
						final ModelData m = grid.getSelectionModel().getSelectedItem();
						Multitone.svc.deleteHandsetAlarmSetup((Integer) m.get("id_handset_alarm_setup"), new AsyncCallback<Void>() {
							public void onFailure(Throwable caught) {
								Tools.handleException("Falha ao excluir perfil de alarme", caught);
								ce.getButton().setEnabled(true);
							}

							@Override
							public void onSuccess(Void result) {
								store.remove(m);
								ce.getButton().setEnabled(true);
								checkButtonsCmd.execute();
							}					
						});
					}
				});				
			}
		});
		btnDelete.setEnabled(false);

		SelectionListener<ButtonEvent> listener = new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(ButtonEvent ce) {
				HandsetAlarmSetup group;
				if (ce.getButton() == btnNew) {
					group = new HandsetAlarmSetup();
				} else /*btnClone*/{
					group = grid.getSelectionModel().getSelectedItem().get("t");
					group.setId(0);
					group.setName("Clone de " + group.getName());
				}
				ValueChangeEvent.fire(HandsetAlarmSetupGrid.this, group);
				setEnabled(false);
			}
		};
		btnNew.addSelectionListener(listener);
				
		ContentPanel cp = new ContentPanel();
		cp.setBodyBorder(true);
		cp.setFrame(true);
		cp.setHeaderVisible(false);
		cp.setButtonAlign(HorizontalAlignment.CENTER);
		cp.setLayout(new FitLayout());
		cp.add(grid);		
		
		Tools.adjustGridColumns(grid, cp);
		Tools.disallowHideColumns(grid);

		final ToolBar toolBar = new ToolBar();
		toolBar.setAlignment(HorizontalAlignment.CENTER);
		if (Multitone.user.getUserRights() == UserRights.ADMIN) {
			toolBar.add(btnNew);
			toolBar.add(btnDelete);		
		}
		cp.setBottomComponent(toolBar);

		initComponent(cp);
		
		checkButtonsCmd.execute();
		loader.execute();
	}
	
	@Override
	public void fireEvent(GwtEvent<?> event) {
		bus.fireEvent(event);
	}

	@Override
	public HandlerRegistration addValueChangeHandler(ValueChangeHandler<HandsetAlarmSetup> handler) {
		return bus.addHandler(ValueChangeEvent.getType(), handler);
	}

	public void editCancel() {
		setEnabled(true);
		loader.execute();
	}

	public void editCompleted() {
		setEnabled(true);
		loader.execute();
	}	
}