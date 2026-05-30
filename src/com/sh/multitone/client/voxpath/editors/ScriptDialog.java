package com.sh.multitone.client.voxpath.editors;

import java.util.LinkedHashMap;
import java.util.Map;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.event.ComponentEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.Label;
import com.extjs.gxt.ui.client.widget.form.SpinnerField;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.extjs.gxt.ui.client.widget.toolbar.ToolBar;
import com.google.gwt.core.client.Scheduler;
import com.google.gwt.core.client.Scheduler.ScheduledCommand;
import com.sh.multitone.client.Tools;
import com.sh.multitone.client.voxpath.VoxPathPanel;
import com.sh.multitone.shared.voxpath.Script;

import edu.ycp.cs.dh.acegwt.client.ace.AceEditor;
import edu.ycp.cs.dh.acegwt.client.ace.AceEditorMode;
import edu.ycp.cs.dh.acegwt.client.ace.AceEditorTheme;

public class ScriptDialog extends AppStateDialog {
	private Script state;
	private SpinnerField connections;
	private AceEditor script;
	
	public ScriptDialog(Script state) {
		super(state);
		this.state = state;
		
		connections = Tools.createSpinnerField(null, null, 0, 10, false);
		connections.setReadOnly(VoxPathPanel.readOnly);
		connections.setWidth(40);
		ToolBar top = new ToolBar();
		top.setAlignment(HorizontalAlignment.CENTER);
		top.add(new Label("Conexões:"));
		top.add(connections);
		
		script = new AceEditor();
		script.startEditor();
		script.setReadOnly(VoxPathPanel.readOnly);
		script.setWidth("100%");
		script.setHeight("100%");
		script.setMode(AceEditorMode.JAVASCRIPT);
		script.setTheme(AceEditorTheme.TWILIGHT);

		ContentPanel cp = new ContentPanel();
		cp.setHeaderVisible(false);
		cp.setBorders(false);
		cp.setBodyBorder(false);
		cp.setTopComponent(top);
		cp.add(script);
		
		setLayout(new FitLayout());
		setSize(640, 480);
		setResizable(true);
		setMaximizable(true);
		add(cp);
		
		cp.addListener(Events.Resize, new Listener<ComponentEvent>() {
			@Override
			public void handleEvent(ComponentEvent be) {
				Scheduler.get().scheduleDeferred(new ScheduledCommand() {					
					@Override
					public void execute() {
						script.onResize();
					}
				});
			}
		});
		
		script.setText(state.getCode() == null ? "" : state.getCode());
		connections.setValue(state.getConnections().size());
	}

	@Override
	public void commit() {
		Map<String,String> oldMap = state.getConnections();				
		Map<String,String> newMap = new LinkedHashMap<String,String>();
		for (int i = 0; i < connections.getValue().intValue(); i++) {
			String key = (i+1) + "";
			newMap.put(key, oldMap.containsKey(key) ? oldMap.get(key) : "");
		}
		if (!oldMap.equals(newMap)) {
			state.getConnections().clear();
			state.getConnections().putAll(newMap);
			connectorsChanged = true;
		}
		state.setCode(script.getText());
	}

	@Override
	public boolean isValid() {
		return connections.isValid();
	}

}
