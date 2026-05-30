package com.sh.multitone.client.interfaces.mv;

import java.util.Arrays;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.binding.FormBinding;
import com.extjs.gxt.ui.client.binding.SimpleComboBoxFieldBinding;
import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.form.CheckBox;
import com.extjs.gxt.ui.client.widget.form.FormPanel;
import com.extjs.gxt.ui.client.widget.form.NumberField;
import com.extjs.gxt.ui.client.widget.form.SimpleComboBox;
import com.extjs.gxt.ui.client.widget.form.TextField;
import com.extjs.gxt.ui.client.widget.toolbar.ToolBar;
import com.google.gwt.core.client.GWT;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.TimeField;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.MvIntegration.IntegrationTypes;

public class SettingsPanel extends ContentPanel {
	public SettingsPanel() {
		setHeaderVisible(false);
		
		final FormPanel form = new FormPanel();
		form.setBorders(false);
		form.setBodyBorder(false);
		form.setHeaderVisible(false);
		form.setLabelWidth(230);
		form.setFieldWidth(300);

		final CheckBox chkEnabled = Tools.createCheckBox("mv.enabled", "Habilitar integração via WEB Services");

		TextField<String> txtWebServiceMultitone = new TextField<String>();
		txtWebServiceMultitone.setReadOnly(true);
		txtWebServiceMultitone.setFieldLabel("Webservice Multitone");
		txtWebServiceMultitone.setValue(GWT.getModuleBaseURL() + "mv?wsdl");

		TextField<String> txtWebService = Tools.createTextField("mv.ws", "Webservice MV", false, false);		
		TextField<String> txtClientID = Tools.createTextField("mv.identificacaoCliente", "Identificação", false, false);
		TextField<String> txtSource = Tools.createTextField("mv.sistemaOrigem", "Origem", false, false);
		NumberField txtSourceID = Tools.createNumericField("mv.empresaOrigem", "ID Origem", false, 1, 65535);		
		TextField<String> txtDest = Tools.createTextField("mv.sistemaDestino", "Destino", false, false);
		NumberField txtDestID = Tools.createNumericField("mv.empresaDestino", "ID Destino", false, 1, 65535);		
		TextField<String> txtUser = Tools.createTextField("mv.usuario", "Usuário", false, false);		
		TextField<String> txtPassword = Tools.createTextField("mv.senha", "Senha", false, true);		
		final SimpleComboBox<String> cboType = Tools.createComboBox("Tipo de integração", "mv.type", false);
		cboType.add(Arrays.asList(IntegrationTypes.MV.name(), IntegrationTypes.UNIDAC.name()));
		final CheckBox chkIgnoreErrors = Tools.createCheckBox("mv.ignoreErrors", "Não reportar erros para integração");
		final CheckBox chkAutoEmptyOnError = Tools.createCheckBox("mv.autoEmptyOnError", "Leitos não cadastrados PH >>> Vago");
		final CheckBox chkAutoEmpty = Tools.createCheckBox("mv.autoEmpty", "Leitos cadastrados PH >>> Vago");
		TimeField txtMaxDelta = Tools.createTimeField("mv.maxDeltaSecs", "Delta máximo entre horários", false);
		
		CheckBox chkDatabase = Tools.createCheckBox("mv.dbenabled", "Habilitar integração via banco de dados");
		TextField<String> txtDbServer = Tools.createTextField("mv.dbserver", "Servidor de banco de dados", false, false);
		TextField<String> txtDbUser = Tools.createTextField("mv.dbuser", "Usuário do banco de dados", false, false);		
		TextField<String> txtDbPassword = Tools.createTextField("mv.dbpwd", "Senha do banco de dados", false, true);		
		TextField<String> txtDbName = Tools.createTextField("mv.dbname", "Nome do banco de dados", false, false);
		
		form.add(chkEnabled);
		form.add(txtWebServiceMultitone);
		form.add(txtWebService);
		form.add(txtClientID);
		form.add(txtSource);
		form.add(txtSourceID);
		form.add(txtDest);
		form.add(txtDestID);
		form.add(txtUser);
		form.add(txtPassword);
		form.add(cboType);
		form.add(txtMaxDelta);
		form.add(chkIgnoreErrors);
		form.add(chkAutoEmpty);
		form.add(chkAutoEmptyOnError);
		form.add(chkDatabase);
		form.add(txtDbServer);
		form.add(txtDbUser);
		form.add(txtDbPassword);
		form.add(txtDbName);
		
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
				binding.addFieldBinding(new SimpleComboBoxFieldBinding(cboType, "mv.type"));
				binding.autoBind();
				binding.bind(settings);
				form.isValid();		
			}
		});
	}		
}