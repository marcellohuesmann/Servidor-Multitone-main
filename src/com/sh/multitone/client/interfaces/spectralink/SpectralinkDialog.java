package com.sh.multitone.client.interfaces.spectralink;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.binding.FormBinding;
import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.form.FormPanel;
import com.extjs.gxt.ui.client.widget.form.NumberField;
import com.extjs.gxt.ui.client.widget.form.SpinnerField;
import com.extjs.gxt.ui.client.widget.form.TextField;
import com.extjs.gxt.ui.client.widget.layout.FormData;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;

public class SpectralinkDialog extends Dialog {

	public SpectralinkDialog(final BaseModel settings) {

		final FormPanel form = new FormPanel();
		form.setLabelWidth(210);
		form.setHeaderVisible(false);

		final TextField<String> txtHost = Tools.createTextField("host", "Servidor", false, false);			
		form.add(txtHost, new FormData("100%"));

		final TextField<String> txtUser = Tools.createTextField("user", "Usuário", false, false);			
		form.add(txtUser, new FormData("100%"));

		final TextField<String> txtPassword = Tools.createTextField("password", "Senha", false, true);			
		form.add(txtPassword, new FormData("100%"));

		final SpinnerField spnMaxProcesses = Tools.createSpinnerField("max_processes", "Msgs. simultâneas", 1, 20, false);
		form.add(spnMaxProcesses, new FormData(40, -1));

		final NumberField txtResponseTimeout = Tools.createNumericField("response_timeout", "Resposta (ms)", false, 1000, 120000);
		form.add(txtResponseTimeout, new FormData(50, -1));

		final NumberField txtResendTimeout = Tools.createNumericField("resend_timeout", "Reenvio (ms)", false, 1000, 120000);
		form.add(txtResendTimeout, new FormData(50, -1));

		final NumberField txtOutOfRangeTimeout = Tools.createNumericField("out_of_range_timeout", "Reenvio fora de área (ms)", false, 1000, 120000);
		form.add(txtOutOfRangeTimeout, new FormData(50, -1));

		final NumberField txtDeleteDelay = Tools.createNumericField("delete_delay", "Exclusão (ms)", false, 1000, 120000);
		form.add(txtDeleteDelay, new FormData(50, -1));
		
		final NumberField txtTextCallTimeout = Tools.createNumericField("text_call_timeout", "Tempo limite serviço de texto (ms)", false, 0, 60000);
		form.add(txtTextCallTimeout, new FormData(50, -1));
		
		final NumberField txtMemberRequestTimeout = Tools.createNumericField("member_request_timeout", "Tempo limite chamada na fila (ms)", false, 15000, 600000);
		form.add(txtMemberRequestTimeout, new FormData(50, -1));

		final NumberField txtLoginHandsetPoll = Tools.createNumericField("login_handset_poll", "Consultar ramal com agente (s)", false, 0, 3600);
		form.add(txtLoginHandsetPoll, new FormData(50, -1));

		final NumberField txtLogoutHandsetPoll = Tools.createNumericField("logout_handset_poll", "Consultar ramal sem agente (s)", false, 0, 3600);
		form.add(txtLogoutHandsetPoll, new FormData(50, -1));

		final NumberField txtTaskDeleteHours = Tools.createNumericField("attach_task_delete_hours", "Tarefas concluídas a excluir (h)", false, 0, 730001);
		form.add(txtTaskDeleteHours, new FormData(50, -1));

		final NumberField txtDeleteValidityMinutes = Tools.createNumericField("delete_validity_minutes", "Tentativas de excluir tarefa (min)", false, 0, 1440);
		form.add(txtDeleteValidityMinutes, new FormData(50, -1));

		
		setButtons(Dialog.OKCANCEL);
		getButtonById(Dialog.OK).addSelectionListener(new SelectionListener<ButtonEvent>() {			
			@Override
			public void componentSelected(final ButtonEvent ce) {
				if (form.isValid()) {  
					ce.getButton().setEnabled(false);

					Multitone.svc.updateSpectralinkInterface(settings, new AsyncCallback<Void>() {								
						@Override
						public void onSuccess(Void result) {
							hide();									
						}

						@Override
						public void onFailure(Throwable caught) {
							Tools.handleException("Alterar interface Spectralink", caught);
							ce.getButton().setEnabled(true);
						}
					});

				}
			}
		});

		getButtonById(Dialog.CANCEL).addSelectionListener(new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(ButtonEvent ce) {
				hide();
			}
		});

		setHeadingText("Configurações Spectralink");
//		setWidth(350);
		setAutoWidth(true);
		setModal(true);
		setButtonAlign(HorizontalAlignment.CENTER);
		setHideOnButtonClick(false);		
		add(form);

		FormBinding binding = new FormBinding(form);
		binding.autoBind();
		binding.bind(settings);
		form.isValid();	
	}
}
