package com.sh.multitone.client.admin;

import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.Label;
import com.extjs.gxt.ui.client.widget.LayoutContainer;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.form.FormPanel;
import com.extjs.gxt.ui.client.widget.form.FormPanel.LabelAlign;
import com.sh.multitone.client.CodeDialog;

public class ScriptsForm extends SettingsForm {
	private FormPanel form;
	public ScriptsForm(final BaseModel settings) {
		super(settings);
		
		LayoutContainer lc = new LayoutContainer();
		initComponent(lc);
		
		form = new FormPanel();
		form.setBorders(false);
		form.setBodyBorder(false);
		form.setHeaderVisible(false);
		Label title = new Label("Scripts");
		title.setStyleName("settings-title");
		form.add(title);
		form.setFieldWidth(300);
		form.setLabelAlign(LabelAlign.TOP);
		lc.add(form);

		final Button scriptButton = new Button("Script global", new SelectionListener<ButtonEvent>() {			
			@Override
			public void componentSelected(ButtonEvent ce) {
				final CodeDialog d = new CodeDialog("Script global", (String) settings.get("script.global"));
				d.getButtonById(Dialog.OK).addSelectionListener(new SelectionListener<ButtonEvent>() {					
					@Override
					public void componentSelected(ButtonEvent ce) {
						settings.set("script.global", d.getValue());
					}
				});
				d.show();			
			}
		});
		
		form.add(scriptButton);	
	}
		

	@Override
	public boolean isValid() {
		if (!isRendered())
			return true;

		return form.isValid();
	}
}