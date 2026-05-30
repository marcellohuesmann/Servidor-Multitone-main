package com.sh.multitone.client.interfaces.tasy;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.binding.FormBinding;
import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.form.FormPanel;
import com.extjs.gxt.ui.client.widget.form.NumberField;
import com.extjs.gxt.ui.client.widget.form.TextArea;
import com.extjs.gxt.ui.client.widget.form.TextField;
import com.extjs.gxt.ui.client.widget.layout.FormData;
import com.extjs.gxt.ui.client.widget.toolbar.ToolBar;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;

public class SettingsPanel extends ContentPanel {
	public SettingsPanel() {
		setHeaderVisible(false);
		
		final FormPanel form = new FormPanel();
		form.setBorders(false);
		form.setBodyBorder(false);
		form.setHeaderVisible(false);
		form.setLabelWidth(230);
		form.setFieldWidth(300);

		TextField<String> txtBootstrapServer = Tools.createTextField("tasy.kafkaBootstrapServer", "Bootstrap server", false, false);		
		TextField<String> txtUsername = Tools.createTextField("tasy.ConfluentUsername", "Usuário", false, false);
		TextField<String> txtPassword = Tools.createTextField("tasy.ConfluentPassword", "Senha", false, true);
		TextField<String> txtPatientMovementTopic = Tools.createTextField("tasy.kafkaPatientMovementTopic", "Tópico movimentação paciente", false, false);
		TextField<String> txtPatientTopic = Tools.createTextField("tasy.kafkaPatientTopic", "Tópico paciente", false, false);
		TextField<String> txtGroupId= Tools.createTextField("tasy.kafkaGroupId", "ID Grupo", false, false);
		NumberField txtLocationId = Tools.createNumericField("tasy.locationId", "Cód. estabelecimento", false, 1, 65535);		
		NumberField txtDeleteInterval = Tools.createNumericField("tasy.unusedPatientDeleteInterval", "Excluir dados não associados (h)", false, 1, 65535);		
		TextArea txtConsumerConfig = new TextArea();
		txtConsumerConfig.setAllowBlank(false);
		txtConsumerConfig.setFieldLabel("Configurações Kafka");
		txtConsumerConfig.setName("tasy.kafkaConsumerConfig");
		txtConsumerConfig.setMessageTarget("tooltip");
		txtConsumerConfig.addStyleName("kafka-consumer-config");
		txtConsumerConfig.setHeight(320);
		form.add(txtBootstrapServer);
		form.add(txtUsername);
		form.add(txtPassword);
		form.add(txtGroupId);
		form.add(txtPatientMovementTopic);
		form.add(txtPatientTopic);
		form.add(txtLocationId, new FormData(40, -1));
		form.add(txtDeleteInterval, new FormData(40, -1));
		form.add(txtConsumerConfig, new FormData("100%"));
		
		final FormBinding binding = new FormBinding(form);
		Button btnSave = new Button("Salvar configurações", new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(final ButtonEvent ce) {
				if (!form.isValid()) {
					return;
				}
				ce.getButton().setEnabled(false);
				Multitone.svc.setSettings((BaseModel) binding.getModel(), new AsyncCallback<Void>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Falha ao salvar configurações", caught);
						ce.getButton().setEnabled(true);
					}

					@Override
					public void onSuccess(Void arg0) {
						ce.getButton().setEnabled(true);						
					}
				});
			}
		});
		ToolBar bar = new ToolBar();
		bar.setAlignment(HorizontalAlignment.CENTER);
		bar.add(btnSave);
		setBottomComponent(bar);

		add(form);
		
		Multitone.svc.getSettings(new AsyncCallback<BaseModel>() {
			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Falha ao obter configurações", caught);
			}

			@Override
			public void onSuccess(BaseModel settings) {
				binding.autoBind();
				binding.bind(settings);
				form.isValid();		
			}
		});
	}		
}