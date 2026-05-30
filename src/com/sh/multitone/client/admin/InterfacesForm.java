package com.sh.multitone.client.admin;

import com.extjs.gxt.ui.client.binding.FormBinding;
import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.widget.Label;
import com.extjs.gxt.ui.client.widget.form.FormPanel;
import com.extjs.gxt.ui.client.widget.form.SpinnerField;
import com.google.gwt.i18n.client.NumberFormat;

public class InterfacesForm extends SettingsForm {
	private static final String MAX_MSG = "O valor máximo para o campo é ";
	private static final String MIN_MSG = "O valor mínimo para o campo é ";
	private FormPanel form;
	public InterfacesForm(final BaseModel settings) {
		super(settings);
				
		form = new FormPanel();
		form.setLabelWidth(200);
		form.setFieldWidth(80);
		form.setBorders(false);
		form.setBodyBorder(false);
		form.setHeaderVisible(false);
		Label title = new Label("Interfaces");
		title.setStyleName("settings-title");
		form.add(title);
		initComponent(form);
			
		SpinnerField spnReconnectInterval = new SpinnerField();
		spnReconnectInterval.setIncrement(1);
		spnReconnectInterval.getPropertyEditor().setType(Integer.class);
		spnReconnectInterval.getPropertyEditor().setFormat(NumberFormat.getDecimalFormat());
		spnReconnectInterval.setMinValue(0);
		spnReconnectInterval.setMaxValue(30);
		spnReconnectInterval.getMessages().setMinText(MIN_MSG + 0);
		spnReconnectInterval.getMessages().setMaxText(MAX_MSG + 30);
		spnReconnectInterval.setName("interfaces.reconnectInterval");
		spnReconnectInterval.setAllowBlank(false);
		spnReconnectInterval.setFieldLabel("Intervalo entre reconexões (segundos)");
		form.add(spnReconnectInterval);
		
		SpinnerField spnHeartbeatInterval = new SpinnerField();
		spnHeartbeatInterval.setIncrement(1);
		spnHeartbeatInterval.getPropertyEditor().setType(Integer.class);
		spnHeartbeatInterval.getPropertyEditor().setFormat(NumberFormat.getDecimalFormat());
		spnHeartbeatInterval.setMinValue(0);
		spnHeartbeatInterval.setMaxValue(600);
		spnHeartbeatInterval.getMessages().setMinText(MIN_MSG + 0);
		spnHeartbeatInterval.getMessages().setMaxText(MAX_MSG + 600);
		spnHeartbeatInterval.setName("interfaces.heartBeatInterval");
		spnHeartbeatInterval.setAllowBlank(false);
		spnHeartbeatInterval.setFieldLabel("Intervalo entre heartbeats (segundos). 0=desabilitado");
		form.add(spnHeartbeatInterval);

		SpinnerField spnHeartbeatTimeout = new SpinnerField();
		spnHeartbeatTimeout.setIncrement(1);
		spnHeartbeatTimeout.getPropertyEditor().setType(Integer.class);
		spnHeartbeatTimeout.getPropertyEditor().setFormat(NumberFormat.getDecimalFormat());
		spnHeartbeatTimeout.setMinValue(1);
		spnHeartbeatTimeout.setMaxValue(30);
		spnHeartbeatTimeout.getMessages().setMinText(MIN_MSG + 1);
		spnHeartbeatTimeout.getMessages().setMaxText(MAX_MSG + 30);
		spnHeartbeatTimeout.setName("interfaces.heartBeatTimeout");
		spnHeartbeatTimeout.setAllowBlank(false);
		spnHeartbeatTimeout.setFieldLabel("Tempo máximo para resposta de heartbeat (segundos)");
		form.add(spnHeartbeatTimeout);
		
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