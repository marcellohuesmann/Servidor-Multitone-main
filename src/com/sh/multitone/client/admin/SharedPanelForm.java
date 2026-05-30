package com.sh.multitone.client.admin;

import com.extjs.gxt.ui.client.binding.FormBinding;
import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.widget.Label;
import com.extjs.gxt.ui.client.widget.LayoutContainer;
import com.extjs.gxt.ui.client.widget.form.FormPanel;
import com.extjs.gxt.ui.client.widget.form.FormPanel.LabelAlign;
import com.extjs.gxt.ui.client.widget.form.NumberField;
import com.extjs.gxt.ui.client.widget.form.TextField;
import com.sh.multitone.client.Tools;

public class SharedPanelForm extends SettingsForm {
	private FormPanel form;
	public SharedPanelForm(final BaseModel settings) {
		super(settings);
		
		LayoutContainer lc = new LayoutContainer();
		initComponent(lc);
		
		form = new FormPanel();
		form.setBorders(false);
		form.setBodyBorder(false);
		form.setHeaderVisible(false);
		Label title = new Label("Painel de eventos compartilhado");
		title.setStyleName("settings-title");
		form.add(title);
		form.setFieldWidth(300);
		form.setLabelAlign(LabelAlign.TOP);
		lc.add(form);

		final TextField<String> txtUrl = new TextField<String>();
		txtUrl.setName("sp.url");
		txtUrl.setAllowBlank(true);
		txtUrl.setFieldLabel("URL para exibição do painel de eventos compartilhado");
		txtUrl.setRegex("(http|https):\\/\\/(\\w+:{0,1}\\w*@)?(\\S+)(:[0-9]+)?(\\/|\\/([\\w#!:.?+=&%@!\\-\\/]))?");
		txtUrl.getMessages().setRegexText("URL inválida");
		form.add(txtUrl);
	
		final NumberField txtFont = Tools.createNumericField("sp.fontWidthRatio", "Tamanho da fonte da localidade como percentual da largura da área", true, 1, 100);
		form.add(txtFont);

		final NumberField txtFont2 = Tools.createNumericField("sp.fontMultiplier", "Percentual do tamanho da fonte de evento e tempo em relação à fonte da localidade", true, 1, 100);
		form.add(txtFont2);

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