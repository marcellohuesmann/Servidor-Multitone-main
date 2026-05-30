package com.sh.multitone.client.interfaces.console;

import java.util.ArrayList;
import java.util.List;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.data.BaseTreeModel;
import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.data.ModelIconProvider;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.GridEvent;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.MenuEvent;
import com.extjs.gxt.ui.client.event.SelectionChangedEvent;
import com.extjs.gxt.ui.client.event.SelectionChangedListener;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.store.TreeStore;
import com.extjs.gxt.ui.client.util.IconHelper;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.form.CheckBox;
import com.extjs.gxt.ui.client.widget.form.FormPanel;
import com.extjs.gxt.ui.client.widget.form.SimpleComboBox;
import com.extjs.gxt.ui.client.widget.form.TextField;
import com.extjs.gxt.ui.client.widget.grid.CellEditor;
import com.extjs.gxt.ui.client.widget.grid.CheckBoxSelectionModel;
import com.extjs.gxt.ui.client.widget.grid.ColumnConfig;
import com.extjs.gxt.ui.client.widget.grid.ColumnData;
import com.extjs.gxt.ui.client.widget.grid.ColumnModel;
import com.extjs.gxt.ui.client.widget.grid.EditorGrid;
import com.extjs.gxt.ui.client.widget.grid.Grid;
import com.extjs.gxt.ui.client.widget.grid.GridCellRenderer;
import com.extjs.gxt.ui.client.widget.layout.FormData;
import com.extjs.gxt.ui.client.widget.menu.Menu;
import com.extjs.gxt.ui.client.widget.menu.MenuItem;
import com.extjs.gxt.ui.client.widget.treepanel.TreePanel;
import com.google.gwt.core.client.Scheduler;
import com.google.gwt.core.client.Scheduler.ScheduledCommand;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.google.gwt.user.client.ui.AbstractImagePrototype;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.Building.BedSetup;
import com.sh.multitone.shared.ConsoleButton;
import com.sh.multitone.shared.ConsoleInterface;

public class ConsoleInterfaceDialog extends Dialog {

	private class LocationTree extends Dialog {
		private ModelData selection;
		
		public LocationTree(BaseTreeModel locations, String type, int id) {
			
			final TreeStore<ModelData> store = new TreeStore<ModelData>();
			store.add(locations.getChildren(), true);
			TreePanel<ModelData> tree = new TreePanel<ModelData>(store);
			tree.setDisplayProperty("name");
			tree.setAutoExpand(true);
			tree.setIconProvider(new ModelIconProvider<ModelData>() {			
				@Override
				public AbstractImagePrototype getIcon(ModelData model) {
					String icon = BedSetup.fromType((String) model.get("type")).icon;
					if (icon == null) {
						return null;
					}
					return IconHelper.create(icon);
				}
			});
			tree.setHeight(500);
			
			tree.getSelectionModel().addSelectionChangedListener(new SelectionChangedListener<ModelData>() {
				@Override
				public void selectionChanged(SelectionChangedEvent<ModelData> se) {
					ModelData s = se.getSelectedItem();
					String type = s.get("type");
					if ("".equals(type) || "r".equals(type)) {
						selection = s;
					} else {
						selection = null;
					}
					getButtonById(Dialog.OK).setEnabled(selection != null);
				}
			});

			ModelData selected = type == null ? null : findModel(locations, type, id);
			if (selected != null) tree.getSelectionModel().select(selected, false);
			
			ContentPanel cp = new ContentPanel();
			cp.setHeaderVisible(false);
			cp.setBorders(false);
			cp.setBodyBorder(false);
			cp.add(tree);
			
			setHeadingHtml("Localidades");
			setButtons(Dialog.OKCANCEL);
			setButtonAlign(HorizontalAlignment.CENTER);
			setHideOnButtonClick(true);
			getButtonById(Dialog.OK).setEnabled(false);

			
			add(cp);
		}
		
		private ModelData findModel(BaseTreeModel locations, String type, int id) {
			for (ModelData building : locations.getChildren()) {
				String t = building.get("type");
				if (t == null) continue;
				if (type.equals(t)) {
					Integer i = building.get("id");
					if (i == null) continue;
					if (id == i) return building;
				} else if (building instanceof BaseTreeModel) {
					ModelData child = findModel((BaseTreeModel) building, type, id);
					if (child != null) return child;
				}
			}
			return null;
		}

		public ModelData getSelection() { return selection; }
	}
	
	public ConsoleInterfaceDialog(final ConsoleInterface iface, List<String> ports) {
				
		final TextField<String> txtName = Tools.createTextField(null, "Console", false, false);
		final TextField<String> txtAddress = Tools.createTextField(null, "Endereço console", false, false);
		final TextField<String> txtWebAddress = Tools.createTextField(null, "Servidor WEB", true, false);
		final TextField<String> txtSipAddress = Tools.createTextField(null, "Servidor SIP", true, false);
		final TextField<String> txtSipUser = Tools.createTextField(null, "Usuário", false, false);
		final TextField<String> txtSipPwd = Tools.createTextField(null, "Senha", false, true);
		final TextField<String> txtEventFormat = Tools.createTextField(null, "Formato evento", false, false);
		final SimpleComboBox<Integer> cboVolume = Tools.createIntegerComboBox("Volume", null, false);
		
		for (int i = 0; i <= 15; i++) {
			cboVolume.add(i);
		}
		final CheckBox chkAutoSetup = Tools.createCheckBox(null, "Configuração automática");
		
		final ListStore<ModelData> store = new ListStore<ModelData>();
		final BaseTreeModel locations = new BaseTreeModel();
		
		Multitone.svc.getBedSetupR5Ext(new AsyncCallback<BaseTreeModel>() {
			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Falha ao carregar as localidades", caught);
			}

			@Override
			public void onSuccess(BaseTreeModel result) {
				locations.setChildren(result.getChildren());
				
				for (ConsoleButton b : iface.getButtons()) {
					BaseModel m = new BaseModel();
					m.set("label", b.getLabel());
					m.set("button", b);
					store.add(m);
				}
			}
		});
		
		List<ColumnConfig> columns = new ArrayList<ColumnConfig>();

		final CheckBoxSelectionModel<ModelData> sm = new CheckBoxSelectionModel<ModelData>();
		columns.add(sm.getColumn());

		GridCellRenderer<ModelData> renderer = new GridCellRenderer<ModelData>() {			
			@Override
			public Object render(ModelData model, String property, ColumnData config,
					int rowIndex, int colIndex, ListStore<ModelData> store,
					Grid<ModelData> grid) {
				
				ConsoleButton button = model.get("button");
				if (property.equals("button")) {
					return store.getModels().indexOf(model) + 1;
				} else if (property.equals("label")) {
					return button.getLabel();
				} else if (property.equals("location")) {
					return button.getLocation(locations);
				}
				return null;
			}
		};
		
		ColumnConfig config = new ColumnConfig("button", "Botão", 50);
		config.setRenderer(renderer);
		columns.add(config);

		config = new ColumnConfig("label", "Rótulo", 80);		
		config.setEditor(new CellEditor(Tools.createTextField(null, null, false, false)));
		config.setRenderer(renderer);
		columns.add(config);

		config = new ColumnConfig("location", "Localidade", 150);
		config.setRenderer(renderer);			
		columns.add(config);
		
		for (ColumnConfig c : columns) c.setSortable(false);
		
		final ColumnModel cm = new ColumnModel(columns);
				
		final EditorGrid<ModelData> grid = new EditorGrid<ModelData>(store, cm);
		grid.disableTextSelection(false);
		grid.getView().setForceFit(true);
		grid.getView().setEmptyText("Não há dados a exibir");
		grid.setBorders(true);
		grid.setStripeRows(true);
		grid.setColumnLines(true);
		grid.setAutoExpandColumn("location");
		grid.setHeight(250);
		grid.setSelectionModel(sm);
		grid.addPlugin(sm);
				
		Tools.disallowHideColumns(grid);		
		
		grid.addListener(Events.CellDoubleClick, new Listener<GridEvent<ModelData>>() {
			@Override
			public void handleEvent(final GridEvent<ModelData> be) {
				if (!"location".equals(cm.getColumn(be.getColIndex()).getId())) {
					return;
				}
				final ConsoleButton button = be.getModel().get("button");
				String type = null;
				int id = 0;
				if (button.getBedId() != 0) {
					type = "";
					id = button.getBedId();
				} else if (button.getRoomId() != 0) {
					type = "r";
					id = button.getRoomId();
				}
				final LocationTree d = new LocationTree(locations, type, id);
				d.getButtonById(Dialog.OK).addSelectionListener(new SelectionListener<ButtonEvent>() {
					@Override
					public void componentSelected(ButtonEvent ce) {
						button.setModel(d.getSelection());
						store.update(be.getModel());
					}
				});
				d.show();
			}
		});
		
		grid.addListener(Events.AfterEdit, new Listener<GridEvent<ModelData>>() {
			@Override
			public void handleEvent(GridEvent<ModelData> be) {
				store.commitChanges();
				ConsoleButton button = be.getModel().get("button");
				button.setLabel((String) be.getModel().get("label"));
			}			
		});
		
		MenuItem item = new MenuItem("Excluir");
		item.addSelectionListener(new SelectionListener<MenuEvent>(){
			@Override
			public void componentSelected(MenuEvent ce) {
				for (ModelData m : sm.getSelection()) {
					ConsoleButton button = m.get("button");
					button.clear();
					store.update(m);
					sm.deselectAll();
				}
			}			
		});
		Menu menu = new Menu();
		menu.add(item);		
		grid.setContextMenu(menu);
		
		FormData formData = new FormData();
		formData.setAnchorSpec("100%");
		final FormPanel form = new FormPanel();
		form.setLabelWidth(150);
		form.setHeaderVisible(false);		
		
		form.add(txtName, formData);
		form.add(txtAddress, formData);
		form.add(txtWebAddress, formData);
		form.add(txtSipAddress, formData);
		form.add(txtSipUser, formData);
		form.add(txtSipPwd, formData);
		form.add(txtEventFormat, formData);
		form.add(cboVolume, formData);
		form.add(chkAutoSetup);		
//		form.add(grid);
		
		txtName.setValue(iface.getName());
		txtAddress.setValue(iface.getAddress());
		txtWebAddress.setValue(iface.getWebAddress());
		txtSipAddress.setValue(iface.getSipAddress());
		txtSipUser.setValue(iface.getSipUser());
		txtSipPwd.setValue(iface.getSipPassword());
		txtEventFormat.setValue(iface.getEventFormat());
		txtEventFormat.setTitle("$e\tEvento\n"
				+ "$u\tUnidade\n"
				+ "$w\tAla\n"
				+ "$r\tQuarto\n"
				+ "$rb\tQuarto[:Leito]\n"
				+ "$b\tLeito");
		cboVolume.setSimpleValue(iface.getVolume());
		chkAutoSetup.setValue(iface.isAutoSetup());
		if (iface.getName() == null)
			setHeadingHtml("Novo console");
		else {
			setHeadingHtml("Alterar console");
		}					
		setButtons(Dialog.OKCANCEL);

		getButtonById(Dialog.OK).addSelectionListener(new SelectionListener<ButtonEvent>() {			
			@Override
			public void componentSelected(final ButtonEvent ce) {
				if (form.isValid()) {						
					iface.setName(txtName.getValue());
					iface.setAddress(txtAddress.getValue());
					iface.setWebAddress(txtWebAddress.getValue());
					iface.setSipAddress(txtSipAddress.getValue());
					iface.setSipUser(txtSipUser.getValue());
					iface.setSipPassword(txtSipPwd.getValue());
					iface.setEventFormat(txtEventFormat.getValue());
					iface.setVolume(cboVolume.getSimpleValue());
					iface.setAutoSetup(chkAutoSetup.getValue());
					if (getHeadingHtml().startsWith("Alterar")) {
						Multitone.svc.updateConsoleInterface(iface, new AsyncCallback<Void>() {								
							@Override
							public void onSuccess(Void result) {
								hide();									
							}
							
							@Override
							public void onFailure(Throwable caught) {
								Tools.handleException("Alterar console", caught);
								ce.getButton().setEnabled(true);
							}
						});
					} else {
						Multitone.svc.createConsoleInterface(iface, new AsyncCallback<Void>() {								
							@Override
							public void onSuccess(Void result) {
								hide();
							}
							
							@Override
							public void onFailure(Throwable caught) {
								Tools.handleException("Criar console", caught);
							}
						});
					}					
				}
			}
		});
		
		getButtonById(Dialog.CANCEL).addSelectionListener(new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(ButtonEvent ce) {
				hide();
			}
		});
				
		setWidth(350);
		setModal(true);
		setButtonAlign(HorizontalAlignment.CENTER);
		setHideOnButtonClick(false);		
		add(form);
		
		Scheduler.get().scheduleDeferred(new ScheduledCommand() {			
			@Override
			public void execute() {
				form.isValid();	
			}
		});
	}
}
