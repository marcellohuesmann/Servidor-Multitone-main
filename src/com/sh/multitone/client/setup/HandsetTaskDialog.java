package com.sh.multitone.client.setup;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.Style.LayoutRegion;
import com.extjs.gxt.ui.client.Style.Scroll;
import com.extjs.gxt.ui.client.data.BaseListLoadConfig;
import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.data.ListLoadResult;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.ComponentEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.SelectionChangedEvent;
import com.extjs.gxt.ui.client.event.SelectionChangedListener;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.util.Margins;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.LayoutContainer;
import com.extjs.gxt.ui.client.widget.MessageBox;
import com.extjs.gxt.ui.client.widget.TabItem;
import com.extjs.gxt.ui.client.widget.TabPanel;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.form.AdapterField;
import com.extjs.gxt.ui.client.widget.form.CheckBox;
import com.extjs.gxt.ui.client.widget.form.ComboBox;
import com.extjs.gxt.ui.client.widget.form.Field;
import com.extjs.gxt.ui.client.widget.form.FieldSet;
import com.extjs.gxt.ui.client.widget.form.FormPanel;
import com.extjs.gxt.ui.client.widget.form.SpinnerField;
import com.extjs.gxt.ui.client.widget.form.TextField;
import com.extjs.gxt.ui.client.widget.form.Validator;
import com.extjs.gxt.ui.client.widget.layout.AccordionLayout;
import com.extjs.gxt.ui.client.widget.layout.BorderLayout;
import com.extjs.gxt.ui.client.widget.layout.BorderLayoutData;
import com.extjs.gxt.ui.client.widget.layout.BoxLayout.BoxLayoutPack;
import com.extjs.gxt.ui.client.widget.layout.CenterLayout;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.extjs.gxt.ui.client.widget.layout.FormData;
import com.extjs.gxt.ui.client.widget.layout.VBoxLayout;
import com.extjs.gxt.ui.client.widget.layout.VBoxLayout.VBoxLayoutAlign;
import com.extjs.gxt.ui.client.widget.layout.VBoxLayoutData;
import com.google.gwt.core.client.GWT;
import com.google.gwt.core.client.Scheduler;
import com.google.gwt.user.client.Command;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.google.gwt.user.client.ui.FlexTable;
import com.sh.multitone.client.CodeDialog;
import com.sh.multitone.client.KvmSelectionDialog;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.TimeField;
import com.sh.multitone.client.Tools;
import com.sh.multitone.client.interfaces.MailAlarmForm;
import com.sh.multitone.client.setup.HandsetScreenWidget.ScreenEditListener;
import com.sh.multitone.client.setup.HandsetTestDialog.HandsetTestTypes;
import com.sh.multitone.shared.Alarm.AlarmTypes;
import com.sh.multitone.shared.KeyValueModel;
import com.sh.multitone.shared.StaffGroup;
import com.sh.multitone.shared.StaffGroup.StaffGroupTypes;
import com.sh.multitone.shared.User.UserRights;
import com.sh.multitone.shared.task.HandsetScreen;
import com.sh.multitone.shared.task.HandsetTaskAction;
import com.sh.multitone.shared.task.HandsetTaskAction.CallModes;
import com.sh.multitone.shared.task.HandsetTaskAction.ResponseModes;
import com.sh.multitone.shared.task.HandsetTaskAction.ScriptHooks;
import com.sh.multitone.shared.task.HandsetTaskSupervisor;
import com.sh.multitone.shared.task.HandsetTaskSupervisor.Checks;
import com.sh.multitone.shared.task.Task.TaskSources;
import com.sh.multitone.shared.task.Task.TaskSteps;

public class HandsetTaskDialog extends TaskDialog {
	private class AdapterButtonField extends AdapterField {
		private ListStore<KeyValueModel> store = new ListStore<KeyValueModel>();
		public AdapterButtonField(final Button button, final String label, String table, final List<Integer> selection) {
			super(button);
			setData("selection", selection);
			button.setText("Selecionados: " + (selection == null ? 0 : selection.size()));
			setFieldLabel(label);
			button.addSelectionListener(new SelectionListener<ButtonEvent>() {			
				@Override
				public void componentSelected(ButtonEvent ce) {
					final KvmSelectionDialog d = new KvmSelectionDialog(label, store, selection);
					d.getButtonById(Dialog.OK).addSelectionListener(new SelectionListener<ButtonEvent>() {
						@Override
						public void componentSelected(ButtonEvent ce) {
							setData("selection", d.getSelection());
							button.setText("Selecionados: " + d.getSelection().size());					
						}
					});
					d.show();
				}
			});
		}
		public void setData(List<KeyValueModel> data) { store.add(data); }
		@SuppressWarnings("unchecked")
		public List<Integer> getSelection() { return (List<Integer>) getData("selection"); }
	}

	private AdapterButtonField afObstacles;
	private AdapterButtonField afRejections;
	
	public HandsetTaskDialog(final HandsetTaskAction action, final TaskSteps step, final TaskSources taskSource) {
		super(step);
		setHeadingText("Tarefa de ramais móveis");
		setModal(true);
		setLayout(new FitLayout());
		setWidth(560);
		setHeight(610);
		setHideOnButtonClick(false);

		if (Multitone.user.getUserRights() == UserRights.ADMIN) {
			setButtons(Dialog.OKCANCEL);
		} else {
			setButtons(Dialog.CLOSE);
		}
		setButtonAlign(HorizontalAlignment.CENTER);		

		final ListStore<KeyValueModel> callModesStore = new ListStore<KeyValueModel>();
		for (CallModes cm : CallModes.values()) {
			callModesStore.add(new KeyValueModel(cm.ordinal(), cm.desc));
		}
		final ComboBox<KeyValueModel> cboCallModes = Tools.createComboBox("Chamada", null, false, callModesStore);

		final ListStore<KeyValueModel> mandatoryGroupsStore = new ListStore<KeyValueModel>();
		final ListStore<KeyValueModel> groupsStore = new ListStore<KeyValueModel>();

		final TextField<String> txtName = Tools.createTextField(null, "Nome", false, false);
		final TextField<String> txtFormat = Tools.createTextField(null, "Formato", false, false);

		final ListStore<KeyValueModel> responsesStore = new ListStore<KeyValueModel>();
		for (ResponseModes rm : ResponseModes.values()) {
			responsesStore.add(new KeyValueModel(rm.ordinal(), rm.desc));
		}
		final ComboBox<KeyValueModel> cboResponses = Tools.createComboBox("Respostas", null, false, responsesStore);

		final ComboBox<KeyValueModel> cboGroup = Tools.createComboBox("Grupo", null, false, mandatoryGroupsStore);
		final SpinnerField spnMinMembers = Tools.createSpinnerField(null, "Aceite mínimo", 1, 99, false);		

		final ListStore<KeyValueModel> storeStaffGroups = new ListStore<KeyValueModel>();

		final SpinnerField spnMinFinish = Tools.createSpinnerField(null, "Finalização mínima", 1, 99, false);		
		spnMinFinish.setValidator(new Validator() {			
			@Override
			public String validate(Field<?> field, String value) {
				return spnMinFinish.getValue().intValue() > spnMinMembers.getValue().intValue() ?
						"O valor excede o mínimo de membros da equipe" : null;

			}
		});
		final ComboBox<KeyValueModel> cboSupervisorGroup = Tools.createComboBox("Grupo", null, true, groupsStore);

		final TimeField txtResetRejectedSecs = Tools.createTimeField(null, "Reenvio ao rejeitar", false);

		final TimeField txtMaxAccept = Tools.createTimeField(null, "Limite aceite", false);

		final TimeField txtMaxStart = Tools.createTimeField(null, "Limite início", false);

		final TimeField txtMaxFinish = Tools.createTimeField(null, "Limite finalização", false);

		final TimeField txtMinFinish = Tools.createTimeField(null, "Finalização após", false);

		final TimeField txtStartDelaySecs = Tools.createTimeField(null, "Envio de início", false);

		final TimeField txtFinishDelaySecs = Tools.createTimeField(null, "Envio de término", false);

		final CheckBox chkAllowCancelAccept = Tools.createCheckBox(null, "Cancelar aceite");
		
		final FormPanel form = new FormPanel();

		FormData shortFieldData = new FormData();
		shortFieldData.setWidth(45);

		form.setPadding(5);
		form.setLabelWidth(140);
		form.setHeaderVisible(false);
		form.add(txtName);
		form.add(cboCallModes);
		form.add(cboGroup);
		form.add(txtStartDelaySecs, shortFieldData);
		form.add(txtFinishDelaySecs, shortFieldData);
		form.add(txtResetRejectedSecs, shortFieldData);
		form.add(spnMinMembers, shortFieldData);
		form.add(spnMinFinish, shortFieldData);

		if (Multitone.session.isMobile()) {
			form.add(chkAllowCancelAccept);
			chkAllowCancelAccept.setValue(action.isCancelAccept());
			form.add(afObstacles = new AdapterButtonField(new Button(), "Obstáculos", "obstacles", action.getObstacles()));
			form.add(afRejections = new AdapterButtonField(new Button(), "Rejeições", "rejections", action.getRejections()));
			Multitone.svc.getSetupData(Arrays.asList("obstacles", "rejections"), new AsyncCallback<Map<String,List<? extends BaseModel>>>() {				
				@SuppressWarnings("unchecked")
				@Override
				public void onSuccess(Map<String, List<? extends BaseModel>> result) {					
					afObstacles.setData((List<KeyValueModel>) result.get("obstacles"));
					afRejections.setData((List<KeyValueModel>) result.get("rejections"));					
				}
				
				@Override
				public void onFailure(Throwable caught) {
					Tools.handleException("Falha ao obter dados de configuração", caught);
				}
			});
		}
		
		final TabItem generalTab = new TabItem("Parâmetros");
		generalTab.setLayout(new CenterLayout());	
		generalTab.setBorders(false);
		generalTab.add(form);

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

		final TabItem rrtTab = new TabItem("Interações");
		rrtTab.setLayout(new BorderLayout());	
		rrtTab.setBorders(false);

		final FormPanel form2 = new FormPanel();
		form2.setHeaderVisible(false);
		form2.setBodyBorder(false);
		form2.setLabelWidth(140);
		form2.add(txtFormat);
		form2.add(cboResponses);
		LayoutContainer centerContainer = new LayoutContainer(new CenterLayout());
		centerContainer.add(form2);
		BorderLayoutData topData = new BorderLayoutData(LayoutRegion.NORTH);
		topData.setSize(60);
		rrtTab.add(centerContainer, topData);

		final HandsetTaskScreenWidget taskWidget = new HandsetTaskScreenWidget(action, listener);
		rrtTab.add(taskWidget, new BorderLayoutData(LayoutRegion.CENTER));
		cboResponses.addSelectionChangedListener(new SelectionChangedListener<KeyValueModel>() {			
			@Override
			public void selectionChanged(SelectionChangedEvent<KeyValueModel> se) {
				ResponseModes responseMode = ResponseModes.values()[cboResponses.getValue().getKey()];
				if (action.getResponseModes() != responseMode) {
					action.setResponseModes(responseMode);
					taskWidget.render();
				}
			}
		});


		final FormPanel form3 = new FormPanel();
		form3.setHeaderVisible(false);
		form3.setLabelWidth(140);
		form3.setBodyBorder(false);
		form3.add(cboSupervisorGroup);
		form3.add(txtMaxAccept, shortFieldData);
		form3.add(txtMaxStart, shortFieldData);
		form3.add(txtMaxFinish, shortFieldData);
		form3.add(txtMinFinish, shortFieldData);
		centerContainer = new LayoutContainer(new CenterLayout());
		centerContainer.add(form3);
		topData = new BorderLayoutData(LayoutRegion.NORTH);
		topData.setSize(140);

		Map<String, HandsetScreen> setups = new LinkedHashMap<String, HandsetScreen>();
		HandsetTaskSupervisor sup = action.getSupervisor();
		setups.put("Rejeição total", sup.getNotification(Checks.TOTAL_REJECTION).getScreen());
		setups.put("Atraso para aceite", sup.getNotification(Checks.ACCEPT_DELAY).getScreen());
		setups.put("Atraso para início", sup.getNotification(Checks.START_DELAY).getScreen());
		setups.put("Atraso para finalização", sup.getNotification(Checks.FINISH_DELAY).getScreen());
		setups.put("Finalização incorreta", sup.getNotification(Checks.FINISH_TOO_EARLY).getScreen());
		setups.put("Nenhum agente logado", sup.getNotification(Checks.NO_AGENT).getScreen());
		if (step == null) {
			setups.put("Atraso no transporte", sup.getNotification(Checks.TRANSPORT_DELAY).getScreen());	
		}
		FlexTable table = new FlexTable();
		int i = 0;
		for (String key : setups.keySet()) {
			FieldSet fset = new FieldSet();
			fset.addStyleName("msf");
			fset.setHeadingHtml(key);
			fset.add(new HandsetScreenWidget(setups.get(key), listener));
			table.setWidget(i / 3, i % 3, fset);
			i++;
		}

		final TabItem supervisorTab = new TabItem("Supervisão");
		supervisorTab.setLayout(new BorderLayout());	
		supervisorTab.setBorders(false);
		supervisorTab.add(centerContainer, topData);
		LayoutContainer tableContainer = new LayoutContainer(new FitLayout());
		tableContainer.add(table);
		tableContainer.setScrollMode(Scroll.AUTO);
		supervisorTab.add(tableContainer, new BorderLayoutData(LayoutRegion.CENTER));

		final MailAlarmForm emailAcceptTimeout = new MailAlarmForm(sup.getNotification(Checks.ACCEPT_DELAY).getEmail(), null, "Atraso para aceite", AlarmTypes.ACCEPT_TIMEOUT.getVars().toString(), false, false); 		
		final MailAlarmForm emailStartTimeout = new MailAlarmForm(sup.getNotification(Checks.START_DELAY).getEmail(), null, "Atraso para início", AlarmTypes.START_TIMEOUT.getVars().toString(), false, false); 
		final MailAlarmForm emailFinishTimeout = new MailAlarmForm(sup.getNotification(Checks.FINISH_DELAY).getEmail(), null, "Atraso para finalização", AlarmTypes.FINISH_TIMEOUT.getVars().toString(), false, false); 
		final MailAlarmForm emailFinishEarly = new MailAlarmForm(sup.getNotification(Checks.FINISH_TOO_EARLY).getEmail(), null, "Finalização incorreta", AlarmTypes.FINISH_EARLY.getVars().toString(), false, false);
		final MailAlarmForm emailTotalRejection = new MailAlarmForm(sup.getNotification(Checks.TOTAL_REJECTION).getEmail(), null, "Rejeição total", AlarmTypes.TOTAL_REJECTION.getVars().toString(), false, false);
		final MailAlarmForm emailNoAgent = new MailAlarmForm(sup.getNotification(Checks.NO_AGENT).getEmail(), null, "Nenhum agente logado", AlarmTypes.NO_AGENT.getVars().toString(), false, false);

		final TabItem emailsTab = new TabItem("E-mail");
		emailsTab.setLayout(new AccordionLayout());	
		emailsTab.setBorders(false);
		emailsTab.add(emailAcceptTimeout);
		emailsTab.add(emailStartTimeout);
		emailsTab.add(emailFinishTimeout);
		emailsTab.add(emailFinishEarly);
		emailsTab.add(emailTotalRejection);
		emailsTab.add(emailNoAgent);
		if (step == null) {
			final MailAlarmForm emailTransportDelay = new MailAlarmForm(sup.getNotification(Checks.TRANSPORT_DELAY).getEmail(), null, "Atraso no transporte", AlarmTypes.TRANSPORT_TIMEOUT.getVars().toString(), false, false);
			emailsTab.add(emailTransportDelay);	
		}

		VBoxLayout buttonsLayout = new VBoxLayout();
		buttonsLayout.setPack(BoxLayoutPack.CENTER);
		buttonsLayout.setVBoxLayoutAlign(VBoxLayoutAlign.STRETCH);

		LayoutContainer buttonsContainer = new LayoutContainer(buttonsLayout);		
		for (final ScriptHooks s : ScriptHooks.values()) {
			Button scriptButton = new Button(s.desc);
			scriptButton.addSelectionListener(new SelectionListener<ButtonEvent>() {
				@Override
				public void componentSelected(ButtonEvent ce) {
					String code = action.getScripts().get(s.name());
					if (code == null) code = "";
					final CodeDialog d = new CodeDialog("Script: " + s.desc, code);
					d.getButtonById(Dialog.OK).addSelectionListener(new SelectionListener<ButtonEvent>() {
						@Override
						public void componentSelected(ButtonEvent ce) {
							action.getScripts().put(s.name(), d.getValue());
						}
					});
					d.show();
				}
			});
			VBoxLayoutData buttonData = new VBoxLayoutData();
			buttonData.setMargins(new Margins(10));
			buttonData.setFlex(1);			
			buttonsContainer.add(scriptButton, buttonData);
		}
		final TabItem scriptsTab = new TabItem("Scripts");
		scriptsTab.setLayout(new FitLayout());
		scriptsTab.add(buttonsContainer);


		final TabPanel tabs = new TabPanel();
		tabs.setBorders(false);
		tabs.setBodyBorder(false);
		tabs.setBorderStyle(false);
		tabs.setTabScroll(true);		

		tabs.add(generalTab);
		tabs.add(rrtTab);
		tabs.add(supervisorTab);
		tabs.add(emailsTab);
		tabs.add(scriptsTab);

		ContentPanel cp = new ContentPanel();
		cp.setLayout(new FitLayout());
		cp.setHeaderVisible(false);
		cp.setBorders(false);				
		cp.add(tabs);

		add(cp);

		SelectionListener<ButtonEvent> selListener = new SelectionListener<ButtonEvent>() {			
			@Override
			public void componentSelected(final ButtonEvent ce) {
				if (!ce.getButton().equals(getButtonById(Dialog.OK))) {
					hide();
					return;
				}

				for (TabItem item : tabs.getItems()) tabs.setSelection(item);

				TabItem errorTab = null;
				if (!form.isValid()) {
					errorTab = generalTab;
				} else if (!form2.isValid()) {
					errorTab = rrtTab;
				} else if (!form3.isValid()) {
					errorTab = supervisorTab;
				} else {
					MailAlarmForm[] forms = {emailAcceptTimeout,
							emailFinishEarly,
							emailFinishTimeout,
							emailStartTimeout,
							emailTotalRejection};							
					for (MailAlarmForm f : forms) {
						if (!f.isValid()) {
							f.setExpanded(true);
							errorTab = emailsTab;
							break;
						}
					}
				}

				if (errorTab != null) {
					final TabItem e = errorTab;
					Scheduler.get().scheduleDeferred(new Command() {						
						@Override
						public void execute() {
							tabs.setSelection(e);
						}
					});
					return;
				}
				
				action.setName(txtName.getValue());
				action.setFormat(txtFormat.getValue());
				action.setGroupId(cboGroup.getValue().getKey());
				action.setResponseModes(ResponseModes.values()[cboResponses.getValue().getKey()]);
				action.setStartDelaySecs(txtStartDelaySecs.getSeconds());
				action.setFinishDelaySecs(txtFinishDelaySecs.getSeconds());
				action.setCallMode(CallModes.values()[cboCallModes.getValue().getKey()]);
				action.setMinMembers(spnMinMembers.getValue().intValue());
				action.setMinFinish(spnMinFinish.getValue().intValue());
				action.setResetRejectedSecs(txtResetRejectedSecs.getSeconds());
				action.setCancelAccept(chkAllowCancelAccept.getValue());
				if (Multitone.session.isMobile()) {
					action.setRejections(afRejections.getSelection());
					action.setObstacles(afObstacles.getSelection());
				}
				action.getSupervisor().setSupervisorGroupId(cboSupervisorGroup.getValue().getKey());
				action.getSupervisor().setMaxAccept(txtMaxAccept.getSeconds());
				action.getSupervisor().setMaxStart(txtMaxStart.getSeconds());
				action.getSupervisor().setMaxFinish(txtMaxFinish.getSeconds());
				action.getSupervisor().setMinFinish(txtMinFinish.getSeconds());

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
			form2.setEnabled(false);
			form3.setEnabled(false);
		}

		Multitone.svc.getStaffGroups(new BaseListLoadConfig(), new AsyncCallback<ListLoadResult<StaffGroup>>() {
			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Tarefas de ramais móveis - dados de configuração", caught);
			}

			@Override
			public void onSuccess(ListLoadResult<StaffGroup> result) {
				groupsStore.add(new KeyValueModel(0, "Desabilitado"));
				for (StaffGroup sg : result.getData()) {
					if (sg.getIdStaffGroupType() != StaffGroupTypes.TRANSPORT.ordinal()) {
						groupsStore.add(new KeyValueModel(sg.getIdStaffGroup(), sg.getStaffGroup()));
					}
					if (taskSource != TaskSources.TRANSPORT && sg.getIdStaffGroupType() != StaffGroupTypes.TRANSPORT.ordinal()) {
						mandatoryGroupsStore.add(new KeyValueModel(sg.getIdStaffGroup(), sg.getStaffGroup()));
					} else if (taskSource == TaskSources.TRANSPORT && sg.getIdStaffGroupType() == StaffGroupTypes.TRANSPORT.ordinal()) {
						mandatoryGroupsStore.add(new KeyValueModel(sg.getIdStaffGroup(), sg.getStaffGroup()));
					} 
				}
				groupsStore.add(storeStaffGroups.getModels());
				mandatoryGroupsStore.add(storeStaffGroups.getModels());
				
				spnMinMembers.setValue(action.getMinMembers());
				spnMinFinish.setValue(action.getMinFinish());

				cboCallModes.setValue(callModesStore.findModel("id", action.getCallMode().ordinal()));
				txtFormat.setValue(action.getFormat());
				cboResponses.setValue(responsesStore.findModel("id", action.getResponseModes().ordinal()));
				cboGroup.setValue(mandatoryGroupsStore.findModel("id", action.getGroupId()));
				txtResetRejectedSecs.setSeconds(action.getResetRejectedSecs());
				txtStartDelaySecs.setSeconds(action.getStartDelaySecs());
				txtFinishDelaySecs.setSeconds(action.getFinishDelaySecs());
				cboSupervisorGroup.setValue(groupsStore.findModel("id", action.getSupervisor().getSupervisorGroupId()));	
				txtMaxAccept.setSeconds(action.getSupervisor().getMaxAccept());
				txtMaxStart.setSeconds(action.getSupervisor().getMaxStart());
				txtMaxFinish.setSeconds(action.getSupervisor().getMaxFinish());
				txtMinFinish.setSeconds(action.getSupervisor().getMinFinish());
				
				switch (taskSource) {
				case EVENT:
					txtName.setValue(action.getName());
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
					break;
				case HANDSET_ALARM:
					txtName.setValue(action.getName());
					txtName.setReadOnly(true);
					txtFormat.setTitle("$e\tAlarme/Restauração\n"
							+ "$a\tRamal\n"
							+ "$m\tAgente\n"
							+ "$t\tTexto");
					cboResponses.setReadOnly(true);
					break;
				case HANDSET_SENSOR:
					txtName.setValue(action.getName());
					txtName.setReadOnly(true);
					txtFormat.setTitle("$a\tRamal\n"
							+ "$m\tAgente\n"
							+ "$Xa\tAntena X (0-4)\n"
							+ "$Xs\tSinal X (0-4)\n"
							+ "$l\tAntena/Sinal (lista)\n"
							+ "$t\tTexto");
					cboResponses.setReadOnly(true);
					break;
				case TRANSPORT:
					txtName.setValue("Transporte");
					txtName.setReadOnly(true);
					txtFormat.setTitle("$i\tID\n"
							+ "$n\tPaciente\n"
							+ "$d\tNascimento\n"
							+ "$r\tMotivo\n"
							+ "$p\tPrioridade\n"
							+ "$y\tTipo\n"
							+ "$o\tObservação\n"
							+ "$u0\tUnidade O\n"
							+ "$w0\tAla O\n"
							+ "$r0\tQuarto O\n"
							+ "$rb0\tQuarto[:Leito] O\n"
							+ "$b0\tLeito O\n"
							+ "$u1\tUnidade D\n"
							+ "$w1\tAla D\n"
							+ "$r1\tQuarto D\n"
							+ "$rb1\tQuarto[:Leito] D\n"
							+ "$b1\tLeito D\n"
							+ "$t\tTexto");
					//cboResponses.setReadOnly(true);
					break;
				default:
					break;
				}
				
			}
		});		
	}
	
}