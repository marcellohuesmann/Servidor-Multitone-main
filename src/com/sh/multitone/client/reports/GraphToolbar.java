package com.sh.multitone.client.reports;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.data.BaseTreeModel;
import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.data.ModelIconProvider;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.ComponentEvent;
import com.extjs.gxt.ui.client.event.KeyListener;
import com.extjs.gxt.ui.client.event.MenuEvent;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.store.TreeStore;
import com.extjs.gxt.ui.client.util.IconHelper;
import com.extjs.gxt.ui.client.widget.MessageBox;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.form.DateField;
import com.extjs.gxt.ui.client.widget.menu.AdapterMenuItem;
import com.extjs.gxt.ui.client.widget.menu.Menu;
import com.extjs.gxt.ui.client.widget.menu.MenuItem;
import com.extjs.gxt.ui.client.widget.menu.SeparatorMenuItem;
import com.extjs.gxt.ui.client.widget.toolbar.LabelToolItem;
import com.extjs.gxt.ui.client.widget.toolbar.ToolBar;
import com.google.gwt.core.client.GWT;
import com.google.gwt.event.dom.client.KeyCodes;
import com.google.gwt.i18n.client.DateTimeFormat;
import com.google.gwt.i18n.client.LocaleInfo;
import com.google.gwt.i18n.client.constants.DateTimeConstants;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.google.gwt.user.client.ui.AbstractImagePrototype;
import com.google.gwt.user.client.ui.Widget;
import com.google.gwt.user.datepicker.client.CalendarUtil;
import com.sh.multitone.client.CheckTree;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.client.CheckTree.CheckTreeListener;
import com.sh.multitone.shared.ExportSettings;
import com.sh.multitone.shared.ExportSettings.ExportFormat;
import com.sh.multitone.shared.ExportSettings.ExportTypes;
import com.sh.multitone.shared.FilterData;
import com.sh.multitone.shared.GraphFilter;
import com.sh.multitone.shared.KeyValueModel;

@SuppressWarnings("deprecation")
public class GraphToolbar extends ToolBar {	

	private class LocationTree extends CheckTree {
		public LocationTree(final TreeStore<ModelData> store) {
			super(store, "gc_graph_tb_bed", new ModelIconProvider<ModelData>() {			
				@Override
				public AbstractImagePrototype getIcon(ModelData model) {
					if (store.getChildCount(model) == 0) {
						return IconHelper.createPath(GWT.getHostPageBaseURL() + "bed.png");
					} else if (store.getParent(model) == null) {
						return IconHelper.createPath(GWT.getHostPageBaseURL() + "building.png");
					} else {
						return IconHelper.createPath(GWT.getHostPageBaseURL() + "wing.png");
					}
				}
			}, null);
		}			

		@Override
		public String getFilter() {
			int wings = 0;
			List<Integer> parents = new ArrayList<Integer>();
			List<Integer> children = new ArrayList<Integer>();
			for (int r = 0; r < tree.getStore().getChildCount(); r++) {
				BaseTreeModel building = (BaseTreeModel) tree.getStore().getChild(r);
				wings += building.getChildCount();
				for (int i = 0; i < building.getChildCount(); i++) {
					BaseTreeModel parent = (BaseTreeModel) building.getChildren().get(i);
					List<Integer> tempChildren = new ArrayList<Integer>();
					for (int x = 0; x < parent.getChildCount(); x++) {
						BaseTreeModel leaf = (BaseTreeModel) parent.getChildren().get(x);
						if (selection.contains(leaf)) {
							tempChildren.add((Integer) leaf.get("id"));
						}
					}
					if (tempChildren.size() > 0) {
						if (tempChildren.size() != parent.getChildCount()) {
							children.addAll(tempChildren);
						} else {
							parents.add((Integer)parent.get("id"));
						}
					}
				}
			}

			String parentField = "id_wing";
			String childField = "id_bed";
			if (parents.isEmpty() && children.isEmpty()) {
				return null;
			} else if (parents.size() == wings) {
				return "";
			} else if (parents.isEmpty() && !children.isEmpty()) {
				return childField + " IN " + Tools.getQueryList(children);
			} else if (children.isEmpty() && !parents.isEmpty()) {
				return parentField + " IN " + Tools.getQueryList(parents);
			} else {
				return "(" + parentField + " IN " + Tools.getQueryList(parents) + " OR " + childField + " IN " + Tools.getQueryList(children) + ")";
			}
		}
	}

	private class EventTree extends CheckTree {
		public EventTree(TreeStore<ModelData> store) {
			super(store, "gc_graph_tb_event", null, null);
		}

		@Override
		public String getFilter() {
			List<Integer> parents = new ArrayList<Integer>();
			List<Integer> children = new ArrayList<Integer>();
			GWT.log(tree.getStore().getChildCount() + "");
			for (int i = 0; i < tree.getStore().getChildCount(); i++) {
				BaseTreeModel parent = (BaseTreeModel) tree.getStore().getChild(i);
				List<Integer> tempChildren = new ArrayList<Integer>();
				for (int x = 0; x < parent.getChildCount(); x++) {
					BaseTreeModel leaf = (BaseTreeModel) parent.getChildren().get(x);
					if (selection.contains(leaf)) {
						tempChildren.add((Integer)leaf.get("id"));
					}
				}

				if (tempChildren.size() > 0) {
					if (tempChildren.size() != parent.getChildCount()) {
						children.addAll(tempChildren);
					} else {
						parents.add((Integer)parent.get("id"));
					}
				}
			}

			String parentField = "id_event_category";
			String childField = "id_event_type";
			if (parents.isEmpty() && children.isEmpty()) {
				return null;
			} else if (parents.size() == tree.getStore().getChildCount()) {
				return "";
			} else if (parents.isEmpty() && !children.isEmpty()) {
				return childField + " IN " + Tools.getQueryList(children);
			} else if (children.isEmpty() && !parents.isEmpty()) {
				return parentField + " IN " + Tools.getQueryList(parents);
			} else {
				return "(" + parentField + " IN " + Tools.getQueryList(parents) + " OR " + childField + " IN " + Tools.getQueryList(children) + ")";
			}
		}		
	}

	private LocationTree locationTree;
	private EventTree eventTree;
	private CheckTree sectorTree0;
	private CheckTree sectorTree1;
	private CheckTree groupTree;
	private CheckTree agentTree;
	private CheckTree shiftTree;
	private static Date d0 = null;
	private static Date d1 = null;
	private ExportSettings settings = new ExportSettings();

	public interface GraphPanelInterface {
		void draw();
		void print(Button b);
		void export(Button b, ExportSettings settings);
	}

	private DateField dt0 = new DateField();
	private DateField dt1 = new DateField();

	public GraphToolbar(final GraphPanelInterface listener, final ExportTypes exportType) {
		settings.export = exportType;

		setAlignment(HorizontalAlignment.CENTER);

		final Button btnEvents = new Button("Eventos");
		btnEvents.setWidth(200);
		switch (exportType) {
		case CLEANING_AVG:
		case TRANSPORTS_VOLUME:
		case TRANSPORTS_DAILY:
		case TRANSPORTS_STATUS:
		case TRANSPORTS_HANDSETS:
		case TRANSPORTS_AGENTS:
		case TRANSPORTS_PERFORMANCE:
		case TRANSPORTS_AVG_DURATION:
		case TRANSPORTS_SECTOR_HOUR:
		case TRANSPORTS_TOTAL_HOUR:
		case TRANSPORTS_TOTAL_MONTH:
			break;
		default:
			add(btnEvents);
		}

		final Button btnBeds = new Button("Leitos");
		btnBeds.setWidth(200);
		switch (exportType) {
		case TRANSPORTS_VOLUME:
		case TRANSPORTS_DAILY:
		case TRANSPORTS_STATUS:
		case TRANSPORTS_HANDSETS:
		case TRANSPORTS_AGENTS:
		case TRANSPORTS_PERFORMANCE:
		case TRANSPORTS_AVG_DURATION:
		case TRANSPORTS_SECTOR_HOUR:
		case TRANSPORTS_TOTAL_HOUR:
		case TRANSPORTS_TOTAL_MONTH:
			break;
		default:
			add(btnBeds);
		}

		final Button btnSectors0 = new Button("Origem");
//		btnSectors0.setWidth(200);
		final Button btnSectors1 = new Button("Destino");
//		btnSectors1.setWidth(200);
		final Button btnGroups = new Button("Grupos");
//		btnHandsets.setWidth(200);
		final Button btnAgents = new Button("Agentes");
//		btnAgents.setWidth(200);
		final Button btnShifts = new Button("Plantão");
//		btnShifts.setWidth(200);
		switch (exportType) {
		case TRANSPORTS_VOLUME:
		case TRANSPORTS_DAILY:
		case TRANSPORTS_STATUS:
		case TRANSPORTS_HANDSETS:
		case TRANSPORTS_AGENTS:
		case TRANSPORTS_PERFORMANCE:
		case TRANSPORTS_AVG_DURATION:
		case TRANSPORTS_SECTOR_HOUR:
		case TRANSPORTS_TOTAL_HOUR:
		case TRANSPORTS_TOTAL_MONTH:
			add(btnGroups);
			add(btnAgents);
			add(btnShifts);
			add(btnSectors0);
			add(btnSectors1);
			break;
		default:
			break;
		}

		Button btnMenu = new Button("Filtro rápido");
		if (exportType != ExportTypes.TRANSPORTS_TOTAL_MONTH) add(btnMenu);
		Menu menu = new Menu();
		btnMenu.setMenu(menu);

		if (exportType != ExportTypes.TRANSPORTS_TOTAL_MONTH)  add(new LabelToolItem("Data inicial:"));
		dt0.setWidth(90);
		dt0.setAllowBlank(false);
		dt0.getPropertyEditor().setFormat(DateTimeFormat.getFormat("dd/MM/y"));		
		if (exportType != ExportTypes.TRANSPORTS_TOTAL_MONTH)  add(dt0);

		if (exportType != ExportTypes.TRANSPORTS_TOTAL_MONTH)  add(new LabelToolItem("Data final:"));
		dt1.setWidth(90);
		dt1.setAllowBlank(false);
		dt1.getPropertyEditor().setFormat(DateTimeFormat.getFormat("dd/MM/y"));
		if (exportType != ExportTypes.TRANSPORTS_TOTAL_MONTH)  add(dt1);		

		Button btnLoad = new Button("Atualizar",new SelectionListener<ButtonEvent>() {			
			@Override
			public void componentSelected(ButtonEvent ce) {
				load(listener);
			}
		});		
		add(btnLoad);
		final Button btnPrint = new Button(exportType != ExportTypes.CLEANING_AVG ? "Imprimir" : "Gerar PDF");
		btnPrint.addSelectionListener(new SelectionListener<ButtonEvent>() {			
			@Override
			public void componentSelected(ButtonEvent ce) {
				listener.print(btnPrint);
			}
		});		
		add(btnPrint);

		final Button btnExport = new Button("Exportar");
		Menu exportMenu = new Menu();
		for (final ExportFormat format : ExportFormat.values()) {
			final MenuItem m = new MenuItem(format.toString());
			exportMenu.add(m);
			m.addSelectionListener(new SelectionListener<MenuEvent>() {
				@Override
				public void componentSelected(MenuEvent ce) {
					GraphFilter gf = getFilter();
					if (gf == null) {
						return;
					}
					settings.format = format;
					settings.d0 = gf.d0;
					settings.d1 = gf.d1;
					settings.bedFilter = gf.bedFilter;
					settings.eventTypeFilter = gf.eventTypeFilter;
					settings.sectorsFilter0 = gf.sectorsFilter0;
					settings.sectorsFilter1 = gf.sectorsFilter1;
					settings.groupFilter = gf.groupFilter;
					settings.agentFilter = gf.agentFilter;
					settings.shiftFilter = gf.shiftFilter;

					listener.export(btnExport, settings);
				}
			});
		}
		btnExport.setMenu(exportMenu);
		add(btnExport);

		DateTimeFormat fmtMenu = DateTimeFormat.getFormat("MMMM/yyyy");

		for (int d = 0; d < 2; d++) {
			final Date day = new Date();
			CalendarUtil.addDaysToDate(day, -d);

			MenuItem mi = new MenuItem(( d == 0 ? "Hoje" : "Ontem"), new SelectionListener<MenuEvent>() {
				@Override
				public void componentSelected(MenuEvent ce) {
					dt0.setValue(day);
					dt1.setValue(day);

					load(listener);
				}
			});
			menu.add(mi);

		}

		for (int w = 0; w < 2; w++) {
			final Date week = new Date();
			DateTimeConstants constants = LocaleInfo.getCurrentLocale().getDateTimeConstants();
			int firstDay = Integer.parseInt(constants.firstDayOfTheWeek()) - 1;
			int offset = firstDay - week.getDay();
			week.setDate(week.getDate() + offset);
			CalendarUtil.addDaysToDate(week, -w * 7);

			MenuItem mi = new MenuItem(( w == 0 ? "Esta semana" : "Semana passada"), new SelectionListener<MenuEvent>() {
				@Override
				public void componentSelected(MenuEvent ce) {
					dt0.setValue(week);
					Date d1 = new Date();
					d1.setTime(week.getTime());
					CalendarUtil.addDaysToDate(d1, 6);
					dt1.setValue(d1);

					load(listener);
				}
			});
			menu.add(mi);

		}

		menu.add(new SeparatorMenuItem());

		for (int m = 0; m < 12; m++) {
			final Date months = new Date();
			CalendarUtil.setToFirstDayOfMonth(months);
			CalendarUtil.addMonthsToDate(months, -m);

			MenuItem mi = new MenuItem(fmtMenu.format(months), new SelectionListener<MenuEvent>() {
				@Override
				public void componentSelected(MenuEvent ce) {
					dt0.setValue(months);

					Date d1 = new Date(dt0.getValue().getTime());
					CalendarUtil.addMonthsToDate(d1, 1);
					CalendarUtil.addDaysToDate(d1, -1);
					dt1.setValue(d1);

					load(listener);
				}
			});
			menu.add(mi);
		}

		if (d0 == null || d1 == null) {
			Date d = new Date();
			CalendarUtil.setToFirstDayOfMonth(d);
			dt0.setValue(d);

			Date d1 = new Date(dt0.getValue().getTime());
			CalendarUtil.addMonthsToDate(d1, 1);
			CalendarUtil.addDaysToDate(d1, -1);
			dt1.setValue(d1);
		} else {
			dt0.setValue(d0);
			dt1.setValue(d1);			
		}

		KeyListener keyListener = new KeyListener() {
			@Override  
			public void componentKeyPress(ComponentEvent event) {
				if (event.getKeyCode() == KeyCodes.KEY_ENTER)
					load(listener);
			}
		};		
		dt0.addKeyListener(keyListener);
		dt1.addKeyListener(keyListener);

		Multitone.svc.getFilterData(new AsyncCallback<FilterData>() {			
			@Override
			public void onSuccess(FilterData result) {
				TreeStore<ModelData> eventStore = new TreeStore<ModelData>();
				eventStore.add(result.eventTypes.getChildren(), true);
				eventTree = new EventTree(eventStore);
				btnEvents.setMenu(getMenuAdapter(eventTree));

				TreeStore<ModelData> locationStore = new TreeStore<ModelData>();
				locationStore.add(result.beds.getChildren(), true);
				locationTree = new LocationTree(locationStore);
				btnBeds.setMenu(getMenuAdapter(locationTree));

				TreeStore<ModelData> sectorStore = getStoreFromList("Setores", result.sectors);				
				sectorTree0 = new CheckTree(sectorStore, "gc_graph_tb_sectors0", "id_sector0", null, getCheckTreeListener(btnSectors0));
				btnSectors0.setMenu(getMenuAdapter(sectorTree0));

				sectorTree1 = new CheckTree(sectorStore, "gc_graph_tb_sectors1", "id_sector1", null, getCheckTreeListener(btnSectors1));
				btnSectors1.setMenu(getMenuAdapter(sectorTree1));

				groupTree = new CheckTree(getStoreFromList("Grupos", result.transportGroups), "gc_graph_tb_transport_groups", "id_staff_group", null, getCheckTreeListener(btnGroups));
				btnGroups.setMenu(getMenuAdapter(groupTree));

				agentTree = new CheckTree(getStoreFromList("Agentes", result.logins), "gc_graph_tb_agents", "id_staff_member", null, getCheckTreeListener(btnAgents));
				btnAgents.setMenu(getMenuAdapter(agentTree));

				List<KeyValueModel> shifts = Arrays.asList(new KeyValueModel(0, "Diurno"), new KeyValueModel(1, "Noturno"));
				shiftTree = new CheckTree(getStoreFromList("Plantão", shifts), "gc_graph_tb_shifts", "shift", null, getCheckTreeListener(btnShifts));
				btnShifts.setMenu(getMenuAdapter(shiftTree));

				load(listener);				
			}

			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Gráfico - dados de configuração", caught);
			}
		});			
	}

	private CheckTreeListener getCheckTreeListener(final Button button) {
		final String text = button.getHtml();
		CheckTreeListener listener = new CheckTreeListener() {					
			@Override
			public void locationChanged(CheckTree checkTree) {
				if (checkTree.getFilter() == null) {
					button.setText(text);
					button.addStyleName("filter-error");
				} else if (checkTree.getFilter().isEmpty()) {
					button.setText(text);
					button.removeStyleName("cell-error");
				} else {
					button.setHtml("<b><i>" + text + "</i></b>");	
					button.removeStyleName("filter-error");
				}				
			}
		};	
		return listener;
	}
	private Menu getMenuAdapter(Widget widget) {
		Menu menu = new Menu();
		AdapterMenuItem ami = new AdapterMenuItem(widget);
		ami.setNeedsIndent(false);
		menu.add(ami);				
		return menu;
	}

	private TreeStore<ModelData> getStoreFromList(String label, List<KeyValueModel> list) {
		List<ModelData> models = new ArrayList<ModelData>();
		for (KeyValueModel kv : list) {
			BaseTreeModel m = new BaseTreeModel();
			m.set("id", kv.getKey());
			m.set("name", kv.getValue());
			models.add(m);
		}
		BaseTreeModel root = new BaseTreeModel();
		root.set("id", null);
		root.set("name", label);
		root.setChildren(models);
		TreeStore<ModelData> store = new TreeStore<ModelData>();
		store.add(root, true);

		return store;
	}
	private void load(GraphPanelInterface loader) {
		if (dt0.isVisible()) {
			if (!dt0.isValid()) {
				MessageBox.info("Gráfico", "Data inicial não é válida", null);
				return;
			} else if (!dt1.isValid()) {
				MessageBox.info("Gráfico", "Data final não é vaĺida", null);
				return;
			} else if (dt0.getValue().getTime() > dt1.getValue().getTime()) {
				MessageBox.info("Gráfico", "Data final deve ser maior ou igual à data inicial", null);
				return;
			}
			d0 = dt0.getValue();
			d1 = dt1.getValue();
		}
		loader.draw();
	}

	public String getSelectionText() {
		return  
				DateTimeFormat.getFormat("dd/MM/y").format(dt0.getValue()) + " a " + 
				DateTimeFormat.getFormat("dd/MM/y").format(dt1.getValue());		
	}

	public GraphFilter getFilter() {
		GraphFilter gf = new GraphFilter();
		gf.d0 = dt0.getValue();
		gf.d1 = dt1.getValue();		
		gf.bedFilter= locationTree.getFilter();
		gf.eventTypeFilter = eventTree.getFilter();
		gf.sectorsFilter0 = sectorTree0.getFilter();
		gf.sectorsFilter1 = sectorTree1.getFilter();
		gf.groupFilter = groupTree.getFilter();
		gf.agentFilter = agentTree.getFilter();
		gf.shiftFilter = shiftTree.getFilter();

		if (gf.bedFilter == null) {
			MessageBox.info("Filtros", "Selecione ao menos um leito", null);
			return null;
		} else if (gf.eventTypeFilter == null) {
			MessageBox.info("Filtros", "Selecione ao menos um evento", null);
			return null;
		} else if (gf.sectorsFilter0 == null) {
			MessageBox.info("Filtros", "Selecione ao menos um setor de origem", null);
			return null;
		} else if (gf.sectorsFilter1 == null) {
			MessageBox.info("Filtros", "Selecione ao menos um setor de destino", null);
			return null;
		} else if (gf.groupFilter == null) {
			MessageBox.info("Filtros", "Selecione ao menos um grupo", null);
			return null;
		} else if (gf.agentFilter == null) {
			MessageBox.info("Filtros", "Selecione ao menos um agente", null);
			return null;
		} else if (gf.agentFilter == null) {
			MessageBox.info("Filtros", "Selecione ao menos um agente", null);
			return null;
		} else if (gf.shiftFilter == null) {
			MessageBox.info("Filtros", "Selecione ao menos um plantão", null);
			return null;
		}
		GWT.log("bf: "+ gf.bedFilter);
		GWT.log("ef: "+ gf.eventTypeFilter);
		GWT.log("sf0: "+ gf.sectorsFilter0);
		GWT.log("sf1: "+ gf.sectorsFilter1);
		GWT.log("hf: "+ gf.groupFilter);
		GWT.log("af: "+ gf.agentFilter);
		GWT.log("sf: "+ gf.shiftFilter);
		return gf;
	}	
}
