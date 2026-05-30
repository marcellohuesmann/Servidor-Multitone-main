package com.sh.multitone.client.surgery;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.Style.SortDir;
import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.data.SortInfo;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.GridEvent;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.Html;
import com.extjs.gxt.ui.client.widget.grid.ColumnConfig;
import com.extjs.gxt.ui.client.widget.grid.ColumnData;
import com.extjs.gxt.ui.client.widget.grid.ColumnModel;
import com.extjs.gxt.ui.client.widget.grid.Grid;
import com.extjs.gxt.ui.client.widget.grid.GridCellRenderer;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.extjs.gxt.ui.client.widget.toolbar.ToolBar;
import com.google.gwt.core.shared.GWT;
import com.sh.multitone.client.PreventScrollingGridView;
import com.sh.multitone.client.Tools;

public class CompanionMonitorGrid extends ContentPanel {
	private Grid<ModelData> grid;
	private final String GS_NAME = "COMPANION_MONITOR_GRID";
	private SortInfo sortInfo;
	
	public CompanionMonitorGrid() {
		setHeaderVisible(false);
		setLayout(new FitLayout());		
		
		final Map<Integer, String> cssMap = new HashMap<Integer, String>();
		cssMap.put(0, "unknown");
		cssMap.put(1, "entrance");
		cssMap.put(2, "start");
		cssMap.put(3, "end");
		cssMap.put(4, "ar");
		cssMap.put(5, "exit");
		
		final GridCellRenderer<ModelData> renderer = new GridCellRenderer<ModelData>() {			
			@Override
			public Object render(ModelData model, String property, ColumnData config, int rowIndex, int colIndex, ListStore<ModelData> store, Grid<ModelData> grid) {
				if (property.equals("room")) {
					config.css = "single-line-centered";
					return model.get(property);
				} else if (property.equals("time0")) {
					config.css = "single-line-centered";
					return model.get(property);
				} else if (property.equals("state")) {
					Integer index = model.get(property);
					String className = "cp-" + cssMap.get(index);
					return "<span class=\"bullet " + className + "\"></span>";
				} else if (property.equals("nurse")) {
					config.style += "vertical-align: middle; font-size: 1.1em;";
					return model.get(property);
				} else if (property.equals("extension")) {
					config.style += "vertical-align: middle; font-size: 1.1em;";
					return model.get(property);
				} else if (property.equals("patient")) {
					config.style += "vertical-align: middle; font-size: 1.1em;";
					return model.get(property);
				} else if (property.equals("surgeon")) {
					config.style += "vertical-align: middle; font-size: 1.1em;";
					return model.get(property);
				} else if (property.equals("his_id")) {
					config.style += "vertical-align: middle; font-size: 1.1em;";
					return model.get(property);
				} else if (property.equals("his_room")) {
					config.style += "vertical-align: middle; font-size: 1.1em;";
					return model.get(property);
				} else {
					config.style += "vertical-align: middle; font-size: 1.1em;";
					String value = model.get(property);
					return "??:??".equals(value) ? "" : value;
				}
			}
		};
		
		ColumnConfig config = null;
		List<ColumnConfig> columns = new ArrayList<ColumnConfig>();		
		columns.add(config = new ColumnConfig("room", "Sala", 70));
		config.setAlignment(HorizontalAlignment.CENTER);
		columns.add(config = new ColumnConfig("time0", "Horário", 50));
		config.setAlignment(HorizontalAlignment.CENTER);
		columns.add(config = new ColumnConfig("state", "Status", 50));
		config.setAlignment(HorizontalAlignment.CENTER);						
		columns.add(new ColumnConfig("nurse", "Enfermeira", 250));			
		columns.add(config = new ColumnConfig("extension", "Ramal", 50));
		config.setAlignment(HorizontalAlignment.CENTER);
		columns.add(config = new ColumnConfig("his_id", "Atendimento", 80));
		config.setAlignment(HorizontalAlignment.CENTER);
		columns.add(new ColumnConfig("patient", "Paciente", 150));
		columns.add(config = new ColumnConfig("his_room", "Leito", 120));
		config.setAlignment(HorizontalAlignment.CENTER);
		columns.add(new ColumnConfig("surgeon", "Cirurgião", 200));
		columns.add(config = new ColumnConfig("pcc", "Paciente CC", 100));
		config.setAlignment(HorizontalAlignment.CENTER);
		columns.add(config = new ColumnConfig("ic", "Início Cirurgia", 100));
		config.setAlignment(HorizontalAlignment.CENTER);
		columns.add(config = new ColumnConfig("fc", "Fim de Cirurgia", 100));
		config.setAlignment(HorizontalAlignment.CENTER);
		columns.add(config = new ColumnConfig("pra", "Paciente RA", 100));
		config.setAlignment(HorizontalAlignment.CENTER);
		columns.add(config = new ColumnConfig("scc", "Saída CC", 100));
		config.setAlignment(HorizontalAlignment.CENTER);

		for (ColumnConfig c : columns) {
			c.setRenderer(renderer);
//			c.setSortable(false);
		}		
		final ColumnModel cm = new ColumnModel(columns);
		final ListStore<ModelData> store = new ListStore<ModelData>();
		grid = new Grid<ModelData>(store, cm);
		grid.addStyleName("surgery-monitor-grid");
		grid.setView(new PreventScrollingGridView());
		grid.disableTextSelection(false);
		grid.getView().setEmptyText("Não há dados a exibir");
//		grid.getView().setForceFit(true);
		grid.setBorders(true);
		grid.setStripeRows(true);
		grid.setColumnLines(true);
		grid.setAutoExpandMax(1920);
		grid.setColumnReordering(true);
		
		grid.addListener(Events.SortChange, new Listener<GridEvent<ModelData>>() {
			@Override
			public void handleEvent(GridEvent<ModelData> be) {
				sortInfo = be.getSortInfo();
			}			
		});
		
		sortInfo = Tools.applyDefaultGridPreset(GS_NAME, grid, null);

//		ColumnConfig lastVisible = null;
//		for (int i = 0; i < cm.getColumnCount(); i++) {
//			ColumnConfig c = cm.getColumn(i);
//			if (!c.isHidden()) lastVisible = c;
//		}
//	
//		if (lastVisible != null) {
//			grid.setAutoExpandColumn(lastVisible.getDataIndex());
//		}
		grid.setAutoExpandColumn("surgeon");

		add(grid);
		
		String legend = "<div class=\"legend\">" +
				"<div class=\"legend-item\"><span class=\"bullet cp-entrance\"></span><span class=\"label\">Paciente entrada CC</span></div>" +
				"<div class=\"legend-item\"><span class=\"bullet cp-start\"></span><span class=\"label\">Início cirurgia</span></div>" +
				"<div class=\"legend-item\"><span class=\"bullet cp-end\"></span><span class=\"label\">Fim cirurgia</div></span>" +
				"<div class=\"legend-item\"><span class=\"bullet cp-ar\"></span><span class=\"label\">Paciente na RA</span></div>" +
				"<div class=\"legend-item\"><span class=\"bullet cp-exit\"></span><span class=\"label\">Saída CC</span></div>" +
				"</div>";
		ToolBar bar = new ToolBar();
		bar.addStyleName("surgery-monitor-grid");
		bar.add(new Html(legend));
		setBottomComponent(bar);
		
	}

	public void update(List<ModelData> data) {
		grid.getStore().removeAll();
		for (ModelData model : data) {
			GWT.log(model.get("nurse")+"");
			GWT.log(model.get("extension")+"");
			if (!"??:??".equals(model.get("scc"))) {
				model.set("state", 5);
			} else if (!"??:??".equals(model.get("pra"))) {
				model.set("state", 4);
			} else if (!"??:??".equals(model.get("fc"))) {
				model.set("state", 3);
			} else if (!"??:??".equals(model.get("ic"))) {
				model.set("state", 2);
			} else if (!"??:??".equals(model.get("pcc"))) {
				model.set("state", 1);
			} else {
				model.set("state", 0);
			}			
		}
		grid.getStore().add(data);
		
		if (sortInfo == null) {
			sortInfo = new SortInfo("room", SortDir.ASC);
		}
		grid.getStore().sort(sortInfo.getSortField(), sortInfo.getSortDir());
	}
	
	public void updateUserPreferences() {
		Tools.updateDefaultGridPreset(GS_NAME, grid, sortInfo, null);
	}
	
}
