package com.sh.multitone.client.surgery;

import java.util.ArrayList;
import java.util.List;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.data.ModelData;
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
import com.sh.multitone.client.PreventScrollingGridView;
import com.sh.multitone.client.Tools;

public class SurgeonsMonitorGrid extends ContentPanel {
	private Grid<ModelData> grid;
	private final String GS_NAME = "SURGEONS_MONITOR_GRID";

	public SurgeonsMonitorGrid() {
		setHeaderVisible(false);
		setLayout(new FitLayout());		
		
		final GridCellRenderer<ModelData> renderer = new GridCellRenderer<ModelData>() {			
			@Override
			public Object render(ModelData model, String property, ColumnData config, int rowIndex, int colIndex, ListStore<ModelData> store, Grid<ModelData> grid) {
				if (property.equals("room")) {
					config.css = "single-line-centered";
					return model.get(property);
				} else if (property.equals("schedule")) {
					config.css = "single-line-centered";
					return model.get("time0");
				} else if (property.equals("state")) {
					String className;
					if (Boolean.TRUE.equals(model.get("patient"))) {
						className = "patient";
					} else if (Boolean.TRUE.equals(model.get("transport"))) {
						className = "transport";
					} else if (Boolean.TRUE.equals(model.get("ar"))) {
						className = "ar";
					} else if (Boolean.TRUE.equals(model.get("pre"))) {
						className = "pre";
					} else {
						className = "free";
					}
					return "<span class=\"bullet " + className + "\"></span>";
				} else if (property.equals("surgery")) {
					config.style += "vertical-align: middle; font-size: 1.1em;";
					return model.get("surgery");
				} else if (property.equals("surgeon")) {
					config.style += "vertical-align: middle; font-size: 1.1em;";
					return model.get(property);
				} else if (property.equals("anesthetist")) {
					config.style += "vertical-align: middle; font-size: 1.1em;";
					return model.get(property);
				} 
				return null;
			}
		};
		
		ColumnConfig config = null;
		List<ColumnConfig> columns = new ArrayList<ColumnConfig>();		
		columns.add(config = new ColumnConfig("room", "Sala", 70));
		config.setAlignment(HorizontalAlignment.CENTER);
		columns.add(config = new ColumnConfig("schedule", "Horário", 50));
		config.setAlignment(HorizontalAlignment.CENTER);
		columns.add(config = new ColumnConfig("state", "Status", 50));
		config.setAlignment(HorizontalAlignment.CENTER);						
		columns.add(new ColumnConfig("surgeon", "Cirurgião", 350));
		columns.add(new ColumnConfig("anesthetist", "Anestesista", 350));			
		columns.add(new ColumnConfig("surgery", "Cirurgia", 350));

		for (ColumnConfig c : columns) {
			c.setRenderer(renderer);
			c.setSortable(false);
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
		
		Tools.applyDefaultGridPreset(GS_NAME, grid, null);

		ColumnConfig lastVisible = null;
		for (int i = 0; i < cm.getColumnCount(); i++) {
			ColumnConfig c = cm.getColumn(i);
			if (!c.isHidden()) lastVisible = c;
		}
	
		if (lastVisible != null) {
			grid.setAutoExpandColumn(lastVisible.getDataIndex());
		}		

		add(grid);

		String legend = "<div class=\"legend\">" +
				"<div class=\"legend-item\"><span class=\"bullet free\"></span><span class=\"label\">Sala reservada</span></div>" +
				"<div class=\"legend-item\"><span class=\"bullet transport\"></span><span class=\"label\">Paciente em transporte</span></div>" +
				"<div class=\"legend-item\"><span class=\"bullet ar\"></span><span class=\"label\">Paciente aguardando RA</div></span>" +
				"<div class=\"legend-item\"><span class=\"bullet patient\"></span><span class=\"label\">Paciente em Sala</span></div>" +
				"</div>";
		ToolBar bar = new ToolBar();
		bar.addStyleName("surgery-monitor-grid");
		bar.add(new Html(legend));
		setBottomComponent(bar);		
	}

	public void update(List<ModelData> data) {
		grid.getStore().removeAll();
		grid.getStore().add(data);
	}
	
	public void updateUserPreferences() {
		Tools.updateDefaultGridPreset(GS_NAME, grid, null, null);
	}
	
}
