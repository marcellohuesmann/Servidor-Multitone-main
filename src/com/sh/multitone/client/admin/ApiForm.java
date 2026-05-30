package com.sh.multitone.client.admin;

import com.extjs.gxt.ui.client.binding.FieldBinding;
import com.extjs.gxt.ui.client.binding.FormBinding;
import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.widget.Label;
import com.extjs.gxt.ui.client.widget.form.ComboBox.TriggerAction;
import com.extjs.gxt.ui.client.widget.form.Field;
import com.extjs.gxt.ui.client.widget.form.FormPanel;
import com.extjs.gxt.ui.client.widget.form.FormPanel.LabelAlign;
import com.extjs.gxt.ui.client.widget.form.SimpleComboBox;
import com.extjs.gxt.ui.client.widget.form.TextField;
import com.extjs.gxt.ui.client.widget.form.Validator;
import com.sh.multitone.client.Tools;

public class ApiForm extends SettingsForm {
	private FormPanel form;
	
	@SuppressWarnings("rawtypes")
	private class CustomFieldBinding extends FieldBinding {

	  protected SimpleComboBox combo;

	  public CustomFieldBinding(SimpleComboBox field, String property) {
	    super(field, property);
	    this.combo = field;
	  }

	  @Override
	  protected Object onConvertFieldValue(Object value) {
		  return combo.getSelectedIndex() == 0 ? "true" : "false";
	  }

	  @Override
	  protected Object onConvertModelValue(Object value) {
		  return "true".equals(value) ? 
				  combo.getStore().getAt(0) :
					  combo.getStore().getAt(1);
	  }
	}
	
	public ApiForm(final BaseModel settings) {
		super(settings);
				
		form = new FormPanel();
		form.setBorders(false);
		form.setBodyBorder(false);
//		form.setHeadingHtml("HTTP API");
		Label title = new Label("HTTP API");
		title.setStyleName("settings-title");
		form.add(title);
		form.setHeaderVisible(false);
		form.setLabelWidth(100);
		form.setLabelAlign(LabelAlign.TOP);
		form.setFieldWidth(300);
		SimpleComboBox<String> modes = new SimpleComboBox<String>();
		modes.setFieldLabel("Modo de operação");
		modes.add("Alternar entre Evento e Finalização");
		modes.add("Evento (*0)/Atendimento (*1)/Finalização (*2)");
		modes.setForceSelection(true);
		modes.setEditable(false);
		modes.setAllowBlank(false);
		modes.setTriggerAction(TriggerAction.ALL);
		form.add(modes);

		final TextField<String> txtWhiteList = Tools.createRegExpTextField("api.whiteList", "Endereços permitidos (expressão regular)", false);
		form.add(txtWhiteList);
		
		final TextField<String> txtEventReport = Tools.createTextField("api.eventUrl", "URL para encaminhamento de eventos (em branco = desabilitado)", true, false);
		txtEventReport.setValidator(new Validator() {			
			@Override
			public String validate(Field<?> field, String value) {
				if (value == null) return null;
				if (Tools.isValidUrl(value)) return null;
				return "Não é uma URL válida";
			}
		});		
		form.add(txtEventReport);
		
		FormBinding binding = new FormBinding(form);
		binding.autoBind();
		binding.bind(settings);
		binding.addFieldBinding(new CustomFieldBinding(modes, "api.toggleEvent"));
		form.isValid();		
		
		initComponent(form);
	}

	@Override
	public boolean isValid() {
		if (!isRendered())
			return true;

		return form.isValid();
	}
}