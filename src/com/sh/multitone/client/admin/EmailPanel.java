package com.sh.multitone.client.admin;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.binding.FormBinding;
import com.extjs.gxt.ui.client.binding.SimpleComboBoxFieldBinding;
import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.LayoutContainer;
import com.extjs.gxt.ui.client.widget.MessageBox;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.form.ComboBox.TriggerAction;
import com.extjs.gxt.ui.client.widget.form.FieldSet;
import com.extjs.gxt.ui.client.widget.form.FormPanel;
import com.extjs.gxt.ui.client.widget.form.NumberField;
import com.extjs.gxt.ui.client.widget.form.NumberPropertyEditor;
import com.extjs.gxt.ui.client.widget.form.SimpleComboBox;
import com.extjs.gxt.ui.client.widget.form.TextArea;
import com.extjs.gxt.ui.client.widget.form.TextField;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.extjs.gxt.ui.client.widget.layout.FlowData;
import com.extjs.gxt.ui.client.widget.layout.FormLayout;
import com.extjs.gxt.ui.client.widget.toolbar.ToolBar;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.MailSettings.MailSecurity;

public class EmailPanel extends ContentPanel {
	private FormPanel form;
	public EmailPanel() {
		setHeaderVisible(false);
		setLayout(new FitLayout());
		
		LayoutContainer lc = new LayoutContainer();
		add(lc);

		form = new FormPanel();
		form.setBorders(false);
		form.setBodyBorder(false);
		form.setHeaderVisible(false);
		form.setLabelWidth(100);		
		lc.add(form);

		TextField<String> txtServer = new TextField<String>();
		txtServer.setName("email.server");
		txtServer.setAllowBlank(false);
		txtServer.setFieldLabel("Servidor SMTP");
		form.add(txtServer);
		
		NumberField txtPort = new NumberField();
		txtPort.setName("email.port");
		txtPort.setPropertyEditor(new NumberPropertyEditor(Integer.class));
		txtPort.setMinValue(1);
		txtPort.setMaxValue(65535);
		txtPort.getMessages().setMinText("O valor mínimo para o campo é 0");		
		txtPort.getMessages().setMaxText("O valor máximo para o campo é 65535");
		txtPort.setAllowBlank(false);
		txtPort.setFieldLabel("Porta");
		form.add(txtPort);
		
		final SimpleComboBox<String> cboSecurity = new SimpleComboBox<String>();
		cboSecurity.setName("email.security");
		cboSecurity.setFieldLabel("Segurança");
		cboSecurity.setAllowBlank(false);
		cboSecurity.setEditable(false);
		cboSecurity.setTriggerAction(TriggerAction.ALL);
		cboSecurity.setForceSelection(true);
		for (MailSecurity s : MailSecurity.values())
			cboSecurity.add(s.name());
		form.add(cboSecurity);

		TextField<String> txtUser = new TextField<String>();
		txtUser.setName("email.user");
		txtUser.setAllowBlank(false);
		txtUser.setFieldLabel("Usuário");
		form.add(txtUser);
		
		TextField<String> txtPassword = new TextField<String>();
		txtPassword.setName("email.password");
		txtPassword.setAllowBlank(false);
		txtPassword.setPassword(true);
		txtPassword.setFieldLabel("Senha");
		form.add(txtPassword);
		
		TextField<String> txtFrom = new TextField<String>();
		txtFrom.setName("email.from");
		txtFrom.setAllowBlank(false);
		txtFrom.setFieldLabel("Email");
		form.add(txtFrom);
		
		FieldSet fieldSetTest = new FieldSet();
		FormLayout layout = new FormLayout();
		fieldSetTest.setLayout(layout);
		fieldSetTest.setHeadingHtml("Teste");
		lc.add(fieldSetTest, new FlowData(10));
		
		final TextField<String> txtTo = new TextField<String>();
		txtTo.setFieldLabel("Para");
		txtTo.setAllowBlank(false);
		fieldSetTest.add(txtTo);
		
		final TextField<String> txtCc = new TextField<String>();
		txtCc.setFieldLabel("Com cópia");
		fieldSetTest.add(txtCc);
				
		final TextField<String> txtBcc = new TextField<String>();
		txtBcc.setFieldLabel("Cópia oculta");
		fieldSetTest.add(txtBcc);
		
		final TextField<String> txtSubject = new TextField<String>();
		txtSubject.setFieldLabel("Assunto");
		fieldSetTest.add(txtSubject);

		final TextArea txtTest = new TextArea();
		txtTest.setAllowBlank(false);
		txtTest.setFieldLabel("HTML");
		fieldSetTest.add(txtTest);
		
		final FormBinding binding = new FormBinding(form);
		final Button btnTest = new Button("Enviar", new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(final ButtonEvent ce) {
				if (!form.isValid() || !txtTo.isValid() || !txtTest.isValid())
					return;
				
				ce.getButton().setEnabled(false);
				
				BaseModel test = new BaseModel();
				test.set("to", txtTo.getValue());
				test.set("cc", txtCc.getValue());
				test.set("bcc", txtBcc.getValue());
				test.set("subject", txtSubject.getValue());
				test.set("text", txtTest.getValue());
				
				Multitone.svc.testEmail((BaseModel) binding.getModel(), test, new AsyncCallback<Void>() {					
					@Override
					public void onSuccess(Void result) {
						MessageBox.info("Teste de email", "Email enviado com sucesso", null);
						ce.getButton().setEnabled(true);
					}
					
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Teste de email", caught);
						ce.getButton().setEnabled(true);
					}
				});
			}			
		});
		fieldSetTest.add(btnTest);
		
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
		
		Multitone.svc.getSettings(new AsyncCallback<BaseModel>() {
			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Falha ao obter configurações", caught);
			}

			@Override
			public void onSuccess(BaseModel settings) {
				binding.addFieldBinding(new SimpleComboBoxFieldBinding(cboSecurity, "email.security"));
				binding.autoBind();
				binding.bind(settings);
				form.isValid();		
			}
		});		
		
		form.isValid();
		
	}

}