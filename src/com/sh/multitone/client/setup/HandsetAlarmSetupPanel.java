package com.sh.multitone.client.setup;

import java.util.ArrayList;
import java.util.List;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.Style.LayoutRegion;
import com.extjs.gxt.ui.client.Style.Scroll;
import com.extjs.gxt.ui.client.data.ListLoadResult;
import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.event.BaseEvent;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.event.TabPanelEvent;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.widget.Composite;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.LayoutContainer;
import com.extjs.gxt.ui.client.widget.TabItem;
import com.extjs.gxt.ui.client.widget.TabPanel;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.form.AdapterField;
import com.extjs.gxt.ui.client.widget.form.CheckBox;
import com.extjs.gxt.ui.client.widget.form.ComboBox;
import com.extjs.gxt.ui.client.widget.form.FormPanel;
import com.extjs.gxt.ui.client.widget.form.NumberField;
import com.extjs.gxt.ui.client.widget.form.TextField;
import com.extjs.gxt.ui.client.widget.layout.AccordionLayout;
import com.extjs.gxt.ui.client.widget.layout.BorderLayout;
import com.extjs.gxt.ui.client.widget.layout.BorderLayoutData;
import com.extjs.gxt.ui.client.widget.layout.FormData;
import com.extjs.gxt.ui.client.widget.layout.HBoxLayout;
import com.google.gwt.event.logical.shared.HasValueChangeHandlers;
import com.google.gwt.event.logical.shared.ValueChangeEvent;
import com.google.gwt.event.logical.shared.ValueChangeHandler;
import com.google.gwt.event.shared.EventBus;
import com.google.gwt.event.shared.GwtEvent;
import com.google.gwt.event.shared.HandlerRegistration;
import com.google.gwt.event.shared.SimpleEventBus;
import com.google.gwt.i18n.client.NumberFormat;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.KvmSelectionDialog;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.TimeField;
import com.sh.multitone.client.Tools;
import com.sh.multitone.client.interfaces.MailAlarmForm;
import com.sh.multitone.client.interfaces.spectralink.HandsetSensorsDialog;
import com.sh.multitone.shared.Alarm.AlarmTypes;
import com.sh.multitone.shared.HandsetAlarmSetup;
import com.sh.multitone.shared.HandsetSensors;
import com.sh.multitone.shared.KeyValueModel;
import com.sh.multitone.shared.task.Action;
import com.sh.multitone.shared.task.HandsetMessageAction;
import com.sh.multitone.shared.task.HandsetTaskAction;
import com.sh.multitone.shared.task.Task.TaskSources;
import com.sh.multitone.shared.task.Task.TaskSteps;

public class HandsetAlarmSetupPanel extends ContentPanel implements HasValueChangeHandlers<HandsetAlarmSetup> {
	private EventBus bus = new SimpleEventBus();

	private class SensorConfigField extends Composite {
		private HandsetSensors config = null;
		private CheckBox enabled = Tools.createCheckBox(null, null);
		private Button setup = new Button("Configurar sensores");
		public SensorConfigField() {
			HBoxLayout layout = new HBoxLayout();
			LayoutContainer lc = new LayoutContainer(layout);
			lc.add(enabled);
			lc.add(setup);
			
			enabled.addListener(Events.Change, new Listener<BaseEvent>() {
				@Override
				public void handleEvent(BaseEvent be) {
					setup.setEnabled(enabled.getValue());
				}
			});
			setup.addSelectionListener(new SelectionListener<ButtonEvent>() {
				@Override
				public void componentSelected(ButtonEvent ce) {
					if (config == null) config = new HandsetSensors();
					final HandsetSensorsDialog d = new HandsetSensorsDialog(null, config);
					d.getButtonById(Dialog.OK).addSelectionListener(new SelectionListener<ButtonEvent>() {						
						@Override
						public void componentSelected(ButtonEvent ce) {
							config = d.getSensorsConfig();
						}
					});
					d.show();
				}
			});
			initComponent(lc);
		}
		
		public void setSensorsConfig(HandsetSensors config) {
			this.config = config;
			enabled.setValue(config != null);
			setup.setEnabled(enabled.getValue());
 		}
		
		public HandsetSensors getSensorsConfig() { return enabled.getValue() ? config : null; }
	}
	private HandsetAlarmSetup has;
	private FormPanel form = new FormPanel();
	private TextField<String> name = Tools.createTextField(null, "Nome", false, false);
	private TimeField resend = Tools.createTimeField(null, "Reenvio de alarmes", false);
	private SensorConfigField scf = new SensorConfigField();
	private NumberField minSignal = Tools.createNumericField(null, "Sinal mínimo homem caído (%)", false, 0, 100);
	private TabPanel tabs = new TabPanel();
	private ContentPanel actions = new ContentPanel();

	private TabItem emailTab;

	private ComboBox<KeyValueModel> batteryAlarm;
	private ComboBox<KeyValueModel> signalAlarm;

	public HandsetAlarmSetupPanel() {
		final ListStore<KeyValueModel> storeBatteryAlarm = new ListStore<KeyValueModel>();
		storeBatteryAlarm.add(new KeyValueModel(0, "Desabilitado"));
		for (int i = 2; i <= 7; i++) {
			storeBatteryAlarm.add(new KeyValueModel(i, "< " + i + "/7 (" + NumberFormat.getFormat("##.##%").format(i/7.) + ")"));
		}

		final ListStore<KeyValueModel> storeSignalAlarm = new ListStore<KeyValueModel>();
		storeSignalAlarm.add(new KeyValueModel(0, "Desabilitado"));
		storeSignalAlarm.add(new KeyValueModel(1, "1 erro"));
		for (int i = 2; i <= 60; i++) {
			storeSignalAlarm.add(new KeyValueModel(i, i + " erros"));
		}

		batteryAlarm = Tools.createComboBox("Bateria", null, false, storeBatteryAlarm);
		signalAlarm = Tools.createComboBox("Sinal", null, false, storeSignalAlarm);

		form.setHeaderVisible(false);
		form.setLabelWidth(200);	
		form.add(name);
		form.add(resend, new FormData(50, -1));
		form.add(batteryAlarm);
		form.add(signalAlarm);
		AdapterField af = new AdapterField(scf);
		af.setFieldLabel("Sensores homem caído");
		form.add(af);
		form.add(resend, new FormData(50, -1));
		form.add(minSignal, new FormData(40, -1));

		Button btnCoverage = new Button("Configurar cobertura", new SelectionListener<ButtonEvent>() {			
			@Override
			public void componentSelected(ButtonEvent ce) {
				Multitone.svc.getBaseStations(null, new AsyncCallback<ListLoadResult<ModelData>>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Falha ao obter estações base", caught);
					}

					@Override
					public void onSuccess(ListLoadResult<ModelData> result) {
						List<KeyValueModel> baseStations = new ArrayList<KeyValueModel>();
						for (ModelData model : result.getData()) {
							KeyValueModel kvm = new KeyValueModel((Integer) model.get("rpn"), (String) model.get("base_station"));
							baseStations.add(kvm);
						}
						final ListStore<KeyValueModel> store = new ListStore<KeyValueModel>();
						store.add(baseStations);
						final KvmSelectionDialog d = new KvmSelectionDialog("Cobertura para alarmes de sensores", store, has.getRpnList());
						d.getButtonById(Dialog.OK).addSelectionListener(new SelectionListener<ButtonEvent>() {
							@Override
							public void componentSelected(ButtonEvent ce) {
								has.getRpnList().clear();
								has.getRpnList().addAll(d.getSelection());
							}
						});
						d.show();
					}
				});
			}
		});
		AdapterField af2 = new AdapterField(btnCoverage);
		af2.setFieldLabel("Cobertura homem caído");
		form.add(af2);

		setHeaderVisible(false);
		setBodyBorder(false);
		setBorders(false);
		setFrame(true);		
		setLayout(new BorderLayout());

		final Button saveButton = new Button("Salvar");
		final Button cancelButton = new Button("Cancelar");
		getButtonBar().setAlignment(HorizontalAlignment.CENTER);
		addButton(saveButton);
		addButton(cancelButton);

		SelectionListener<ButtonEvent> buttonListener = new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(final ButtonEvent ce) {
				if (ce.getSource() == cancelButton) {
					ValueChangeEvent.fire(HandsetAlarmSetupPanel.this, null);
					setHandsetAlarmSetup(null);
				} else {
					has.setName(name.getValue());
					has.setBatteryLevel(batteryAlarm.getValue().getKey());
					has.setSignalErrors(signalAlarm.getValue().getKey());
					has.setResend(resend.getSeconds());
					has.setMinManDownSignal(minSignal.getValue().intValue());
					has.setSensorsConfig(scf.getSensorsConfig());
					ce.getButton().setEnabled(false);
					Multitone.svc.saveHandsetAlarmSetup(has, new AsyncCallback<Integer>() {						
						@Override
						public void onSuccess(Integer result) {
							if (has.getId() == 0) has.setId(result);							
							ValueChangeEvent.fire(HandsetAlarmSetupPanel.this, has);
							setHandsetAlarmSetup(null);
							ce.getButton().setEnabled(true);
						}

						@Override
						public void onFailure(Throwable caught) {
							Tools.handleException("Falha ao salvar perfil de alarme", caught);
							ce.getButton().setEnabled(true);
						}
					});					
				}
			}
		};

		saveButton.addSelectionListener(buttonListener);
		cancelButton.addSelectionListener(buttonListener);

		BorderLayoutData top = new BorderLayoutData(LayoutRegion.NORTH);
		top.setMinSize(0);
		top.setSize(190);		
		add(form, top);

		TabItem actionsTab = new TabItem("Ações");
		actionsTab.addListener(Events.Select, new Listener<TabPanelEvent>() {
			@Override
			public void handleEvent(TabPanelEvent be) {
				actions.layout(true);
			}				
		});
		actions.addStyleName("framed-whitebg");
		actions.setFrame(true);
		actions.setHeaderVisible(false);
		actions.setBorders(false);
		actions.setBodyBorder(false);
		actions.setScrollMode(Scroll.AUTO);
		actionsTab.add(actions);

		tabs.add(actionsTab);

		emailTab = new TabItem("E-mail");
		emailTab.setLayout(new AccordionLayout());	
		emailTab.setBorders(false);
		emailTab.addListener(Events.Select, new Listener<BaseEvent>() {
			@Override
			public void handleEvent(BaseEvent be) {
				emailTab.layout();
			}
		});	

		tabs.add(emailTab);

		add(tabs, new BorderLayoutData(LayoutRegion.CENTER));

		setHandsetAlarmSetup(null);

	}

	public void setHandsetAlarmSetup(HandsetAlarmSetup has) {
		this.has = has;
		form.clear();
		actions.removeAll();
		emailTab.removeAll();
		tabs.setSelection(tabs.getItem(0));
		if (has == null) {
			setEnabled(false);
		} else {
			setEnabled(true);
			scf.setSensorsConfig(has.getSensorsConfig());
			name.setValue(has.getName());			
			batteryAlarm.setValue(batteryAlarm.getStore().findModel("id", has.getBatteryLevel()));
			signalAlarm.setValue(signalAlarm.getStore().findModel("id", has.getSignalErrors()));
			resend.setSeconds(has.getResend());
			minSignal.setValue(has.getMinManDownSignal());
			Action[] as = {
					has.getMdActive(),
					has.getMdInactive(),
					has.getMdFailed(),
					has.getMdMsg(),					
					has.getMdTask(), 
					has.getMdAck(), 
					has.getMdRestore(), 
					has.getSignalMsg(), 
					has.getBatteryMsg() };
			for (Action a : as) {
				ActionWidget aw = new ActionWidget(a);
				aw.addValueChangeHandler(new ValueChangeHandler<Action>() {					
					@Override
					public void onValueChange(ValueChangeEvent<Action> event) {
						showEditor(event.getValue());
					}
				});
				aw.setAllowDelete(false);
				actions.add(aw);	
			}
			actions.layout(true);
			final MailAlarmForm emailBattery = new MailAlarmForm(has.getBatteryEmail(), null, "Bateria", AlarmTypes.HANDSET_BATTERY.getVars().toString(), false, true);
			emailTab.add(emailBattery);
			final MailAlarmForm emailSignal = new MailAlarmForm(has.getSignalEmail(), null, "Sinal", AlarmTypes.HANDSET_SIGNAL.getVars().toString(), false, true);
			emailTab.add(emailSignal);
			// FIXME: New AlarmTypes enum
			// FIXME: no MD email for now
//			final MailAlarmForm mdEmail = new MailAlarmForm(has.getMdEmail(), null, "Homem caído", AlarmTypes.HANDSET_SIGNAL.getVars().toString(), false, true);
//			emailTab.add(mdEmail);
		}
	}

	private void showEditor(final Action action) {
		final TaskSteps step = null;		

		final TaskDialog d;
		switch (action.getType()) {
		case SL_SMS:
			if (action.getName().equals(HandsetAlarmSetup.MD_ALARM_MSG)) {
				d = new HandsetMessageDialog((HandsetMessageAction) action, step, TaskSources.HANDSET_SENSOR);
			} else if (action.getName().equals(HandsetAlarmSetup.MD_ACTIVE_MSG)) {
				d = new HandsetMessageDialog((HandsetMessageAction) action, step, TaskSources.HANDSET_SENSOR);
			} else if (action.getName().equals(HandsetAlarmSetup.MD_INACTIVE_MSG)) {
				d = new HandsetMessageDialog((HandsetMessageAction) action, step, TaskSources.HANDSET_SENSOR);
			} else if (action.getName().equals(HandsetAlarmSetup.MD_FAILED_MSG)) {
				d = new HandsetMessageDialog((HandsetMessageAction) action, step, TaskSources.HANDSET_SENSOR);
			} else if (action.getName().equals(HandsetAlarmSetup.MD_ACK_MSG)) {
				d = new HandsetMessageDialog((HandsetMessageAction) action, step, TaskSources.HANDSET_SENSOR);
			} else if (action.getName().equals(HandsetAlarmSetup.MD_RESTORE_MSG)) {
				d = new HandsetMessageDialog((HandsetMessageAction) action, step, TaskSources.HANDSET_SENSOR);
			} else {
				d = new HandsetMessageDialog((HandsetMessageAction) action, step, TaskSources.HANDSET_ALARM);
			}
			break;
		case SL_TASK:
			d = new HandsetTaskDialog((HandsetTaskAction) action, step, TaskSources.HANDSET_SENSOR);
			break;
		default:
			d = null;
			break;		
		}

		if (d == null) return;

		d.addListener(Events.Hide, new Listener<BaseEvent>() {
			@Override
			public void handleEvent(BaseEvent be) {
				if (!d.isSaved()) return;
				setHandsetAlarmSetup(has);
			}
		});		
		d.show();
	}

	@Override
	public void fireEvent(GwtEvent<?> event) {
		bus.fireEvent(event);
	}

	@Override
	public HandlerRegistration addValueChangeHandler(ValueChangeHandler<HandsetAlarmSetup> handler) {
		return bus.addHandler(ValueChangeEvent.getType(), handler);
	}	

}