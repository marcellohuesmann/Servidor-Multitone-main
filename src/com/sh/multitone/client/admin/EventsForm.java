package com.sh.multitone.client.admin;

import com.extjs.gxt.ui.client.binding.FormBinding;
import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.widget.Label;
import com.extjs.gxt.ui.client.widget.form.CheckBox;
import com.extjs.gxt.ui.client.widget.form.FormPanel;
import com.extjs.gxt.ui.client.widget.form.FormPanel.LabelAlign;
import com.sh.multitone.client.Tools;

public class EventsForm extends SettingsForm {
	private FormPanel form;
	
	public EventsForm(final BaseModel settings) {
		super(settings);
				
		form = new FormPanel();
		form.setBorders(false);
		form.setBodyBorder(false);
		Label title = new Label("Eventos");
		title.setStyleName("settings-title");
		form.add(title);
		form.setHeaderVisible(false);
		form.setLabelWidth(100);
		form.setLabelAlign(LabelAlign.TOP);
		form.setFieldWidth(300);

		final CheckBox showBottomPanel = Tools.createCheckBox("events.showBottomPanel", "Exibir agentes e histórico");
		final CheckBox showAlarms = Tools.createCheckBox("events.showAlarms", "Exibir alarmes");
		final CheckBox replaceSameCategory = Tools.createCheckBox("events.replaceSameCategory", "Substituir eventos com mesma categoria");
		final CheckBox waitCleaningPreCleaningOnTimeout = Tools.createCheckBox("events.waitCleaningPreCleaningOnTimeout", "Timeout em [Aguardando limpeza] >> [PH]");
		final CheckBox enableEventChain = Tools.createCheckBox("events.enableEventChain", "Habilitar encadeamento de eventos de serviço");
		
		form.add(showBottomPanel);
		form.add(showAlarms);
		form.add(replaceSameCategory);
		form.add(waitCleaningPreCleaningOnTimeout);
		form.add(enableEventChain);
		
		FormBinding binding = new FormBinding(form);
		binding.autoBind();
		binding.bind(settings);
		form.isValid();		
		
		initComponent(form);
	}

	@Override
	public boolean isValid() {
		if (!isRendered()) return true;
		return form.isValid();
	}
}