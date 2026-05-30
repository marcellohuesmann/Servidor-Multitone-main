package com.sh.multitone.client.voxpath;

import java.util.Arrays;
import java.util.List;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.Style.SelectionMode;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.FieldEvent;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.MessageBoxEvent;
import com.extjs.gxt.ui.client.event.SelectionChangedEvent;
import com.extjs.gxt.ui.client.event.SelectionChangedListener;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.store.Store;
import com.extjs.gxt.ui.client.store.StoreFilter;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.MessageBox;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.form.TextField;
import com.extjs.gxt.ui.client.widget.grid.ColumnConfig;
import com.extjs.gxt.ui.client.widget.grid.ColumnModel;
import com.extjs.gxt.ui.client.widget.grid.Grid;
import com.extjs.gxt.ui.client.widget.grid.GridSelectionModel;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.extjs.gxt.ui.client.widget.toolbar.ToolBar;
import com.google.gwt.dom.client.Element;
import com.google.gwt.event.logical.shared.HasValueChangeHandlers;
import com.google.gwt.event.logical.shared.ValueChangeEvent;
import com.google.gwt.event.logical.shared.ValueChangeHandler;
import com.google.gwt.event.shared.EventBus;
import com.google.gwt.event.shared.GwtEvent;
import com.google.gwt.event.shared.HandlerRegistration;
import com.google.gwt.event.shared.SimpleEventBus;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.KeyValueModel;
import com.sh.multitone.shared.voxpath.App;

public class VoxPathGrid extends ContentPanel implements HasValueChangeHandlers<KeyValueModel> {
	private EventBus bus = new SimpleEventBus();
	private Grid<KeyValueModel> grid;

	@SuppressWarnings("unused")
	public VoxPathGrid() {
		addStyleName("framed-whitebg");
		setHeadingHtml("Aplicações");
		setFrame(true);
		setLayout(new FitLayout());

		ColumnConfig id = new ColumnConfig("id", "ID", 30);
		ColumnConfig name = new ColumnConfig("value", "Aplicação", 150);

		ColumnModel cm = new ColumnModel(Arrays.asList(id, name));		
		final ListStore<KeyValueModel> store = new ListStore<KeyValueModel>();

		grid = new Grid<KeyValueModel>(store, cm);
		grid.setBorders(true);
		grid.setStripeRows(true);
		grid.setAutoExpandColumn("value");
		grid.getView().setForceFit(true);
		
		final GridSelectionModel<KeyValueModel> sm = grid.getSelectionModel();
		sm.setSelectionMode(SelectionMode.SINGLE);
		
		Multitone.voxpath.loadApplications(new AsyncCallback<List<KeyValueModel>>() {
			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Falha ao carregar aplicações", caught);
			}

			@Override
			public void onSuccess(List<KeyValueModel> result) {
				store.removeAll();
				store.add(result);
			}

		});

		final TextField<String> filter = new TextField<String>();
		filter.setWidth(250);
		filter.setAutoValidate(true);
		filter.addListener(Events.Valid, new Listener<FieldEvent>() {
			@Override
			public void handleEvent(FieldEvent be) {
				store.filter("value");
			}			
		});

		store.addFilter(new StoreFilter<KeyValueModel>() {			
			@Override
			public boolean select(Store<KeyValueModel> store, KeyValueModel parent, KeyValueModel item, String property) {
				String text = filter.getValue();
				if (text == null) return true;
				text = text.toLowerCase();
				return item.getValue().toLowerCase().contains(text);
			}
		});
		filter.setEmptyText("Localizar");

		ToolBar top = new ToolBar();
		top.setAlignment(HorizontalAlignment.CENTER);
		top.add(filter);

		final Button btnNew = new Button("Nova");
		final Button btnClone = new Button("Clonar");
		final Button btnDelete = new Button("Excluir");

		SelectionListener<ButtonEvent> listener = new SelectionListener<ButtonEvent>() {			
			@Override
			public void componentSelected(final ButtonEvent ce) {
				if (ce.getButton() == btnNew) {
					KeyValueModel kvm = new KeyValueModel(0, "");
					ValueChangeEvent.fire(VoxPathGrid.this, kvm);
				} else if (ce.getButton() == btnDelete) {
					MessageBox.confirm("Excluir aplicação", "Confirma a exclusão da aplicação selecionada?", new Listener<MessageBoxEvent>() {
						@Override
						public void handleEvent(MessageBoxEvent be) {
							if (be.getButtonClicked() != be.getDialog().getButtonById(Dialog.YES)) return;
							ce.getButton().setEnabled(false);
							Multitone.voxpath.deleteApplication(sm.getSelectedItem().getKey(), new AsyncCallback<Void>() {
								@Override
								public void onFailure(Throwable caught) {
									Tools.handleException("Falha ao excluir aplicação", caught);
									ce.getButton().setEnabled(true);
								}

								@Override
								public void onSuccess(Void result) {
									store.remove(store.findModel("id", sm.getSelectedItem().getKey()));
								}
							});
						}
					});
				} else if (ce.getButton() == btnClone) {
					MessageBox.confirm("Clonar aplicação", "Clonar a aplicação selecionada?", new Listener<MessageBoxEvent>() {
						@Override
						public void handleEvent(MessageBoxEvent be) {
							if (be.getButtonClicked() != be.getDialog().getButtonById(Dialog.YES)) return;
							ce.getButton().setEnabled(false);
							Multitone.voxpath.cloneApplication(sm.getSelectedItem().getKey(), new AsyncCallback<KeyValueModel>() {
								@Override
								public void onFailure(Throwable caught) {
									Tools.handleException("Falha ao clonar aplicação", caught);
									ce.getButton().setEnabled(true);
								}

								@Override
								public void onSuccess(KeyValueModel result) {
									store.add(result);
									sm.select(result, false);
									Element r = grid.getView().getRow(result);
									int row = grid.getView().findRowIndex(r);
									grid.getView().ensureVisible(row, 0, false);
								}
							});
						}
					});
				}
			}
		};

		btnNew.addSelectionListener(listener);
		btnClone.addSelectionListener(listener);
		btnDelete.addSelectionListener(listener);
				
		ToolBar bottom = new ToolBar();
		bottom.setAlignment(HorizontalAlignment.CENTER);
		if (VoxPathPanel.allowCreate) bottom.add(btnNew);
		if (VoxPathPanel.allowCreate) bottom.add(btnClone);
		if (VoxPathPanel.allowDelete) bottom.add(btnDelete);
		btnClone.setEnabled(false);
		btnDelete.setEnabled(false);
				
		sm.addSelectionChangedListener(new SelectionChangedListener<KeyValueModel>() {			
			@Override
			public void selectionChanged(SelectionChangedEvent<KeyValueModel> se) {
				btnClone.setEnabled(se.getSelectedItem() != null);
				btnDelete.setEnabled(se.getSelectedItem() != null);				
				ValueChangeEvent.fire(VoxPathGrid.this, se.getSelectedItem());				
			}
		});
						
		if (VoxPathPanel.allowCreate || VoxPathPanel.allowDelete) setTopComponent(top);
		add(grid);
		setBottomComponent(bottom);

	}

	public void updateStore(App app) {
		KeyValueModel kvm = grid.getStore().findModel("id", app.getId());
		if (kvm == null) {
			kvm = new KeyValueModel(app.getId(), app.getName());
			grid.getStore().add(kvm);
			GridSelectionModel<KeyValueModel> sm = grid.getSelectionModel();
			sm.select(kvm, false);
			Element r = grid.getView().getRow(kvm);
			int row = grid.getView().findRowIndex(r);
			grid.getView().ensureVisible(row, 0, false);
		} else {
			kvm.setValue(app.getName());
			grid.getStore().update(kvm);
		}
	}

	@Override
	public void fireEvent(GwtEvent<?> event) {
		bus.fireEvent(event);
	}

	@Override
	public HandlerRegistration addValueChangeHandler(ValueChangeHandler<KeyValueModel> handler) {
		return bus.addHandler(ValueChangeEvent.getType(), handler);
	}
}
