package com.sh.multitone.client.setup;

import com.extjs.gxt.ui.client.Style.LayoutRegion;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.layout.BorderLayout;
import com.extjs.gxt.ui.client.widget.layout.BorderLayoutData;
import com.google.gwt.event.logical.shared.ValueChangeEvent;
import com.google.gwt.event.logical.shared.ValueChangeHandler;
import com.sh.multitone.shared.task.Task;

public class TasksPanel extends ContentPanel {
	public TasksPanel() {
		setHeaderVisible(false);
		setLayout(new BorderLayout());
		setBorders(false);
		setBodyBorder(false);
		setFrame(true);
		
		BorderLayoutData left = new BorderLayoutData(LayoutRegion.WEST);
		left.setSplit(true);
		left.setSize(300);
		final TasksGrid grid = new TasksGrid();
		add(grid, left);
		
		final TasksSetupPanel panel = new TasksSetupPanel();
		BorderLayoutData center = new BorderLayoutData(LayoutRegion.CENTER);
		center.setSplit(true);
		add(panel, center);
		
		grid.addValueChangeHandler(new ValueChangeHandler<Task>() {			
			@Override
			public void onValueChange(ValueChangeEvent<Task> event) {
				panel.setTask(event.getValue());
			}
		});
		
		panel.addValueChangeHandler(new ValueChangeHandler<Task>() {
			@Override
			public void onValueChange(ValueChangeEvent<Task> event) {
				if (event.getValue() == null) {
					grid.editCancel();
				} else {
					grid.editCompleted();
				}
			}
		});
	}
}
