package com.sh.multitone.client.admin;

import com.extjs.gxt.ui.client.binding.FormBinding;
import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.widget.Label;
import com.extjs.gxt.ui.client.widget.LayoutContainer;
import com.extjs.gxt.ui.client.widget.form.FormPanel;
import com.extjs.gxt.ui.client.widget.form.FormPanel.LabelAlign;
import com.extjs.gxt.ui.client.widget.form.TextField;

public class DefaultLocationForm extends SettingsForm {
	private FormPanel form;
	public DefaultLocationForm(final BaseModel settings) {
		super(settings);
		
		LayoutContainer lc = new LayoutContainer();
		initComponent(lc);
		
		form = new FormPanel();
		form.setBorders(false);
		form.setBodyBorder(false);
		form.setHeaderVisible(false);
		Label title = new Label("Formato da localidade");
		title.setStyleName("settings-title");
		form.add(title);
		form.setFieldWidth(300);
		form.setLabelAlign(LabelAlign.TOP);
		lc.add(form);

		final TextField<String> txtFormat = new TextField<String>();
		txtFormat.setName("location.default");
		txtFormat.setAllowBlank(false);
		txtFormat.setFieldLabel("Rótulo padrão da localidade");
		txtFormat.setTitle("$u\tUnidade\n"
				+ "$w\tAla\n"
				+ "$r\tQuarto\n"
				+ "$rb\tQuarto[:Leito]\n"
				+ "$b\tLeito");
		form.add(txtFormat);
	
		FormBinding binding = new FormBinding(form);
		binding.autoBind();
		binding.bind(settings);
		form.isValid();		
	}
		

	@Override
	public boolean isValid() {
		if (!isRendered())
			return true;

		return form.isValid();
	}
}