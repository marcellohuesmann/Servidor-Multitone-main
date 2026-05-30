package com.sh.multitone.client.surgery;

import java.util.ArrayList;
import java.util.List;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.core.Template;
import com.extjs.gxt.ui.client.core.XTemplate;
import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.util.Util;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.grid.ColumnConfig;
import com.extjs.gxt.ui.client.widget.grid.ColumnData;
import com.extjs.gxt.ui.client.widget.grid.ColumnModel;
import com.extjs.gxt.ui.client.widget.grid.Grid;
import com.extjs.gxt.ui.client.widget.grid.GridCellRenderer;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.sh.multitone.client.PreventScrollingGridView;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.KeyValueModel;
import com.sh.multitone.shared.SurgeryConfig;
import com.sh.multitone.shared.SurgeryMap.SurgeryRoomStates;
import com.sh.multitone.shared.SurgeryRoomInfo;

public class SurgeryMonitorGrid extends ContentPanel {
	private Grid<ModelData> grid;
	private final String GS_NAME = "SURGERY_MONITOR_GRID";
	private final String PROP_NAME = "SURGERY_PANEL";
	public SurgeryMonitorGrid() {
		setHeaderVisible(false);
		setLayout(new FitLayout());		
		
		final Template scheduleTpl = new Template(getScheduleTemplate());
		final Template surgeryTpl = new Template(getSurgeryTemplate());
		final Template stateTpl = new Template(getStateTemplate());
		final Template staffTpl = new Template(getStaffTemplate());
		final XTemplate tasksTpl = XTemplate.create(getTasksTemplate());
		final GridCellRenderer<ModelData> renderer = new GridCellRenderer<ModelData>() {
			private void processAgentModel(ModelData model, KeyValueModel predef, KeyValueModel agent, String prefix) {
				if (agent != null) {
					model.set(prefix + "_agent", agent.getValue());
					model.set(prefix + "_extension", (String) agent.get("extension"));
					if (predef == null) {
						model.set(prefix + "_class", "agent-unbound");
					} else if (predef.getKey().equals(agent.getKey())) {
						model.set(prefix + "_class", "");	
					} else {
						model.set(prefix + "_class", "agent-mismatch");
					}
				} else if (predef == null) {
					model.set(prefix + "_agent", "&nbsp;");
					model.set(prefix + "_extension", "&nbsp;");
					model.set(prefix + "_class", "agent-undefined");
				} else {
					model.set(prefix + "_agent", predef.getValue());
					model.set(prefix + "_extension", "&nbsp;");
					model.set(prefix + "_class", "agent-logout");
				}
			}
			
			@Override
			public Object render(ModelData model, String property, ColumnData config, int rowIndex, int colIndex, ListStore<ModelData> store, Grid<ModelData> grid) {
				if (property.equals("room")) {
					SurgeryConfig sc = SurgeryMonitorPanel.getConfig();
					SurgeryRoomStates state = (SurgeryRoomStates) model.get("room_state");
					String color = sc.getRoomStateColor(state);
					config.style = "text-align: center; vertical-align: middle; font-size: 1.1em; background: " + color + "; color: " + Tools.getContrastColor(color);
					return model.get(property);
				} else if (property.equals("schedule")) {
					return scheduleTpl.applyTemplate(Util.getJsObject(model, 6));
				} else if (property.equals("state")) {
					return stateTpl.applyTemplate(Util.getJsObject(model, 6));
				} else if (property.equals("surgery")) {
					return surgeryTpl.applyTemplate(Util.getJsObject(model, 6));	
				} else if (property.equals("surgeon")) {
					config.style += "vertical-align: middle; font-size: 1.1em;";
					return model.get(property);
				} else if (property.equals("staff")) {
					SurgeryRoomInfo sri = (SurgeryRoomInfo) model.get("staff");
					processAgentModel(model, sri == null ? null : sri.getNr(), sri == null ? null : sri.getNrAgent(), "nr");
					processAgentModel(model, sri == null ? null : sri.getNt(), sri == null ? null : sri.getNtAgent(), "nt");
					return staffTpl.applyTemplate(Util.getJsObject(model, 6));
				} else if (property.equals("tasks")) {
					@SuppressWarnings("unchecked")
					List<ModelData> tasks =(List<ModelData>) model.get("tasks");
					if (tasks == null) return "";
					for (ModelData t : tasks) {
						int confirmed = (int) t.get("confirmed");
						int started = (int) t.get("started");
						if (started > 0) {
							t.set("task_state", "task-started");
						} else if (confirmed > 0) {
							t.set("task_state", "task-confirmed");
						} else {
							t.set("task_state", "task-pending");
						}
						t.set("task_elapsed", Tools.formatElapsedTime((long) t.get("elapsed")));
					}
					return tasksTpl.applyTemplate(Util.getJsObject(model, 6));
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
		columns.add(config = new ColumnConfig("state", "Estado", 50));
		config.setAlignment(HorizontalAlignment.CENTER);				
		columns.add(new ColumnConfig("surgery", "Cirurgia / Prestador", 350));
		columns.add(new ColumnConfig("staff", "Técnico de sala / Enfermeiro responsável", 350));
		columns.add(new ColumnConfig("tasks", "Tarefas", 250));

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
	}

	public void update(List<ModelData> data) {
		grid.getStore().removeAll();
		grid.getStore().add(data);
	}
	
	public void updateUserPreferences() {
		Tools.updateDefaultGridPreset(GS_NAME, grid, null, null);
	}
	
	private native String getScheduleTemplate() /*-{
	    var html = [ 
	    '<table class="two-lines">',
	    '<tr class="first"><td>{time0}</td></tr>',
	    '<tr class="second"><td>{time1}</td></tr>',
	    '</table>' 
	    ]; 
		return html.join("");
	}-*/; 

	private native String getSurgeryTemplate() /*-{
	    var html = [ 
	    '<table class="two-lines">',
	    '<tr class="first"><td>{surgery}</td></tr>',
	    '<tr class="second"><td>{surgeon}</td></tr>',
	    '</table>' 
	    ]; 
		return html.join("");
	}-*/; 
	
	private native String getStateTemplate() /*-{
	    var html = [ 
	    '<table class="two-lines state">',
	    '<tr class="first"><td>{surgery_state}</td></tr>',
	    '<tr class="second"><td>{surgery_state_time}</td></tr>',
	    '</table>' 
	    ]; 
		return html.join("");
	}-*/; 

	private native String getStaffTemplate() /*-{
	    var html = [ 
	    '<table class="two-lines staff">',
	    '<tr class="first"><td class="resource-agent-name {nt_class}">{nt_agent}</td><td class="resource-agent-extension {nt_class}">{nt_extension}</td></tr>',
	    '<tr class="second"><td class="resource-agent-name {nr_class}">{nr_agent}</td><td class="resource-agent-extension {nr_class">{nr_extension}</td></tr>',
	    '</table>' 
	    ]; 
		return html.join("");
	}-*/;
	
	private native String getTasksTemplate() /*-{
	    var html = [
	    '<tpl for="tasks">',
	    '<tpl for=".">', 
	    '<table class="two-lines tasks {task_state}">',
	    '<tr class="first"><td class="task-name"><a script="href=\"#\" onClick=\"taskDetails(\'{id}\'); return false;\">{name}</a></td></tr>',
	    '<tr class="second"><td class="task-elapsed">{task_elapsed}',
	    '<tpl if="alarm==true">',
	    '<mark>&#10071;</mark>',
	    '</tpl>',
	    '<tpl if="priority==10">',
	    '<mark>&nbsp;P&nbsp;</mark>',
	    '</tpl>',
	    '</td></tr>',
	    '</table>', 
	    '</tpl>',
	    '</tpl>'
	    ]; 
		return html.join("");
	}-*/;	
}
