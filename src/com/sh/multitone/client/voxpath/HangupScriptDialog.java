package com.sh.multitone.client.voxpath;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.event.ComponentEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.google.gwt.core.client.Scheduler;
import com.google.gwt.core.client.Scheduler.ScheduledCommand;

import edu.ycp.cs.dh.acegwt.client.ace.AceEditor;
import edu.ycp.cs.dh.acegwt.client.ace.AceEditorMode;
import edu.ycp.cs.dh.acegwt.client.ace.AceEditorTheme;

public class HangupScriptDialog extends Dialog {
	private AceEditor ace;
	
	public HangupScriptDialog(String code) {
		setHeadingHtml("Script de encerramento");
		setModal(true);
		setResizable(true);
		setMaximizable(true);
		setClosable(false);
		setHideOnButtonClick(true);
		setButtonAlign(HorizontalAlignment.CENTER);
		setButtons(Dialog.OKCANCEL);
		setLayout(new FitLayout());
		setSize(640, 480);

		ace = new AceEditor();
		ace.startEditor();
		ace.setWidth("100%");
		ace.setHeight("100%");
		ace.setMode(AceEditorMode.JAVASCRIPT);
		ace.setTheme(AceEditorTheme.TWILIGHT);
		if (code != null) ace.setText(code);

		ContentPanel cp = new ContentPanel();
		cp.setHeaderVisible(false);
		cp.setBorders(false);
		cp.setBodyBorder(false);
		cp.add(ace);
		
		add(cp);
		
		cp.addListener(Events.Resize, new Listener<ComponentEvent>() {
			@Override
			public void handleEvent(ComponentEvent be) {
				Scheduler.get().scheduleDeferred(new ScheduledCommand() {					
					@Override
					public void execute() {
						ace.onResize();
					}
				});
			}
		});
	}
	
	public void setValue(String text) { ace.setText(text); }
	public String getValue() { return ace.getText(); }
}
