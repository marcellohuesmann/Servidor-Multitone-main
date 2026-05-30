package com.sh.multitone.client.setup;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.ComponentEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.FieldEvent;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.MessageBox;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.form.AdapterField;
import com.extjs.gxt.ui.client.widget.form.ComboBox;
import com.extjs.gxt.ui.client.widget.form.FieldSet;
import com.extjs.gxt.ui.client.widget.form.FormPanel;
import com.extjs.gxt.ui.client.widget.form.Radio;
import com.extjs.gxt.ui.client.widget.form.RadioGroup;
import com.extjs.gxt.ui.client.widget.form.TextField;
import com.extjs.gxt.ui.client.widget.layout.FormData;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.CodeDialog;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.TimeField;
import com.sh.multitone.client.Tools;
import com.sh.multitone.client.setup.HandsetScreenWidget.ScreenEditListener;
import com.sh.multitone.client.setup.HandsetTestDialog.HandsetTestTypes;
import com.sh.multitone.shared.HandsetAlarmSetup;
import com.sh.multitone.shared.KeyValueModel;
import com.sh.multitone.shared.User.UserRights;
import com.sh.multitone.shared.task.HandsetMessageAction;
import com.sh.multitone.shared.task.HandsetMessageAction.SmsAlertTypes;
import com.sh.multitone.shared.task.Task.TaskSources;
import com.sh.multitone.shared.task.Task.TaskSteps;

public class HandsetMessageDialog extends TaskDialog {

	public HandsetMessageDialog(final HandsetMessageAction action, TaskSteps step, final TaskSources taskSource) {
		super(step);
		setHeadingText("Mensagem para ramais móveis");
		setModal(true);
		setAutoWidth(true);
		setHideOnButtonClick(false);

		if (Multitone.user.getUserRights() == UserRights.ADMIN) {
			setButtons(Dialog.OKCANCEL);
		} else {
			setButtons(Dialog.CLOSE);
		}
		setButtonAlign(HorizontalAlignment.CENTER);		

		final RadioGroup messageTypes = new RadioGroup();
		messageTypes.setFieldLabel("Tipo de mensagem");
		final Radio smsRadio = new Radio();
		smsRadio.setBoxLabel("Texto");
		messageTypes.add(smsRadio);
		final Radio msfRadio = new Radio();
		msfRadio.setBoxLabel("Avançado");
		messageTypes.add(msfRadio);

		final ListStore<KeyValueModel> alertStore = new ListStore<KeyValueModel>();
		for (SmsAlertTypes a : SmsAlertTypes.values()) {
			alertStore.add(new KeyValueModel(a.id, a.desc));
		}
		final ComboBox<KeyValueModel> cboAlert = Tools.createComboBox("Alerta", null, false, alertStore);
		
		final ListStore<KeyValueModel> groupStore = new ListStore<KeyValueModel>();

		final TextField<String> txtName = Tools.createTextField(null, "Nome", false, false);

		final TextField<String> txtFormat = Tools.createTextField(null, "Formato", false, false);		

		final ComboBox<KeyValueModel> cboGroup = Tools.createComboBox("Grupo", null, false, groupStore);

		final Button scriptButton = new Button("Script");
		scriptButton.addSelectionListener(new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(ButtonEvent ce) {
				String code = action.getScript();
				if (code == null) code = "";
				final CodeDialog d = new CodeDialog("Script de seleção de grupo", code);
				d.getButtonById(Dialog.OK).addSelectionListener(new SelectionListener<ButtonEvent>() {
					@Override
					public void componentSelected(ButtonEvent ce) {
						action.setScript(d.getValue());
					}
				});
				d.show();
			}
		});
		AdapterField af = new AdapterField(scriptButton);
		af.setFieldLabel("Seleção de grupo");

		final TimeField txtValidity = Tools.createTimeField(null, "Validade da mensagem", false);

		final FormPanel form = new FormPanel();

		final ScreenEditListener listener = new ScreenEditListener() {			
			@Override
			public void requestTest(final HandsetScreenWidget sw) {
				if (!form.isValid()) {
					MessageBox.info("Teste de mensagem", "Verifique as definições de grupo", null);
					return;
				}

				final HandsetTestDialog d = new HandsetTestDialog(HandsetTestTypes.EVENT);
				d.show();
				d.addListener(Events.Hide, new Listener<ComponentEvent>() {
					@Override
					public void handleEvent(ComponentEvent be) {
						if (!d.isOk()) return;

						Multitone.svc.testMsf(HandsetTestDialog.simulBed,
								HandsetTestDialog.simulEventType,
								HandsetTestDialog.simulHandset, 
								txtFormat.getValue(),
								sw.getScreen(), new AsyncCallback<String>() {
							@Override
							public void onFailure(Throwable caught) {
								Tools.handleException("Teste de mensagem", caught);
							}

							@Override
							public void onSuccess(String result) {
								MessageBox.info("Teste de mensagem", result, null);
							}
						});
					}
				});
			}
		};

		final FieldSet msfFieldset = new FieldSet();
		msfFieldset.addStyleName("msf");
		msfFieldset.setHeadingHtml("Mensagem avançada");
		HandsetScreenWidget hsw = new HandsetScreenWidget(action.getScreen(), listener);
		hsw.setCheckboxVisible(false);
		msfFieldset.add(hsw);

		messageTypes.addListener(Events.Change, new Listener<FieldEvent>() {
			@Override
			public void handleEvent(FieldEvent be) {
				action.setSms(smsRadio.getValue());
				cboAlert.setEnabled(!msfRadio.getValue());
				msfFieldset.setEnabled(msfRadio.getValue());
			}
		});

		FormData shortFieldData = new FormData();
		shortFieldData.setWidth(45);

		form.setPadding(5);
		form.setLabelWidth(140);
		form.setHeaderVisible(false);
		form.add(txtName);
		form.add(messageTypes);
		form.add(cboAlert);
		form.add(cboGroup);
		form.add(af);
		form.add(txtFormat);
		form.add(txtValidity, shortFieldData);
		form.add(msfFieldset);

		add(form);

		SelectionListener<ButtonEvent> selListener = new SelectionListener<ButtonEvent>() {			
			@Override
			public void componentSelected(final ButtonEvent ce) {
				if (!ce.getButton().equals(getButtonById(Dialog.OK))) {
					hide();
					return;
				}

				if (!form.isValid()) return;
				
				action.setName(txtName.getValue());
				action.setFormat(txtFormat.getValue());
				if (!cboGroup.isReadOnly()) action.setGroupId(cboGroup.getValue().getKey());
				action.setSms(smsRadio.getValue());
				action.setAlertType(SmsAlertTypes.fromId(cboAlert.getValue().getKey()));
				action.setMessageValidity(txtValidity.getSeconds());
				saved = true;
				copy = action; // FIXME: NO-OP here...
				hide();
			}
		};

		if (Multitone.user.getUserRights() == UserRights.ADMIN) {
			getButtonById(Dialog.OK).addSelectionListener(selListener);
			getButtonById(Dialog.CANCEL).addSelectionListener(selListener);
		} else {
			getButtonById(Dialog.CLOSE).addSelectionListener(selListener);
			form.setEnabled(false);
		}

		Multitone.svc.getSetupData(Arrays.asList("codes_staff_groups"), new AsyncCallback<Map<String,List<? extends BaseModel>>>() {
			@SuppressWarnings("unchecked")
			@Override
			public void onSuccess(Map<String, List<? extends BaseModel>> result) {
				groupStore.add( (List<KeyValueModel>) result.get("codes_staff_groups") );
				cboAlert.setValue(alertStore.findModel("id", action.getAlertType().id));
				smsRadio.setValue(action.isSms());				
				msfRadio.setValue(!action.isSms());		
				txtName.setValue(action.getName());
				txtFormat.setValue(action.getFormat());
				txtValidity.setSeconds(action.getMessageValidity());
				cboGroup.setValue(groupStore.findModel("id", action.getGroupId()));
				txtValidity.setSeconds(action.getMessageValidity());

				if (taskSource == TaskSources.HANDSET_SENSOR) {
					txtName.setReadOnly(true);
					messageTypes.setReadOnly(true);
					if (txtName.getValue().equals(HandsetAlarmSetup.MD_ALARM_MSG)) {
						txtFormat.setAllowBlank(true);
						txtFormat.setReadOnly(true);
						scriptButton.setEnabled(false);				
						cboGroup.setAllowBlank(true);
						cboGroup.setReadOnly(true);
						cboGroup.validate(true);
						txtValidity.setReadOnly(true);
					} else if (txtName.getValue().equals(HandsetAlarmSetup.MD_ACTIVE_MSG)) {
						messageTypes.setReadOnly(false);
						cboGroup.setAllowBlank(true);
						cboGroup.setReadOnly(true);
						cboGroup.validate(true);
						scriptButton.setEnabled(false);
						txtFormat.setTitle("$a\tRamal\n"
								+ "$m\tAgente\n"
								+ "$t\tTexto");
					} else if (txtName.getValue().equals(HandsetAlarmSetup.MD_INACTIVE_MSG)) {
						messageTypes.setReadOnly(false);
						cboGroup.setAllowBlank(true);
						cboGroup.setReadOnly(true);
						cboGroup.validate(true);
						scriptButton.setEnabled(false);
						txtFormat.setTitle("$a\tRamal\n"
								+ "$m\tAgente\n"
								+ "$t\tTexto");
					} else if (txtName.getValue().equals(HandsetAlarmSetup.MD_FAILED_MSG)) {
						messageTypes.setReadOnly(false);
						cboGroup.setAllowBlank(true);
						cboGroup.setReadOnly(true);
						cboGroup.validate(true);
						scriptButton.setEnabled(false);
						txtFormat.setTitle("$e\tMensagem\n"
								+ "$a\tRamal\n"
								+ "$m\tAgente\n"
								+ "$t\tTexto");
					} else {
						txtFormat.setTitle("$a\tRamal\n"
								+ "$m\tAgente\n"
								+ "$Xa\tAntena X (0-4)\n"
								+ "$Xs\tSinal X (0-4)\n"
								+ "$l\tAntena/Sinal (lista)\n"
								+ "$t\tTexto");
					}
				} else if (taskSource == TaskSources.HANDSET_ALARM) {
					txtName.setReadOnly(true);
					txtFormat.setTitle("$e\tAlarme/Restauração\n"
							+ "$a\tRamal\n"
							+ "$m\tAgente\n"
							+ "$t\tTexto");
				} else {
					txtFormat.setTitle("$e\tEvento\n"
							+ "$u\tUnidade\n"
							+ "$w\tAla\n"
							+ "$r\tQuarto\n"
							+ "$rb\tQuarto[:Leito]\n"
							+ "$b\tLeito\n"
							+ "$i\tNº Atendimento\n"
							+ "$n\tPaciente\n"
							+ "$d\tNascimento\n"
							+ "$t\tTexto");
				}

				form.clearDirtyFields();
				form.isValid(true);
				
			}

			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Mensagem para ramais móveis - dados de configuração", caught);
			}
		});
	}
	
}