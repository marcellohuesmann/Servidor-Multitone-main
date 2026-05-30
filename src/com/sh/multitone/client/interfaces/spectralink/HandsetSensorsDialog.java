package com.sh.multitone.client.interfaces.spectralink;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.event.BaseEvent;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.Info;
import com.extjs.gxt.ui.client.widget.InfoConfig;
import com.extjs.gxt.ui.client.widget.MessageBox;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.form.ComboBox;
import com.extjs.gxt.ui.client.widget.form.FormPanel;
import com.extjs.gxt.ui.client.widget.form.NumberField;
import com.extjs.gxt.ui.client.widget.layout.FormData;
import com.google.gwt.core.client.Scheduler;
import com.google.gwt.user.client.Command;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.HandsetSensors;
import com.sh.multitone.shared.KeyValueModel;

public class HandsetSensorsDialog extends Dialog {
	private HandsetSensors config = null;
	
	public HandsetSensorsDialog(final String address, final HandsetSensors config) {
		final ListStore<KeyValueModel> motionStore = new ListStore<KeyValueModel>();
		for (int i = (address == null ? 1 : 0); i <= 7; i++) {
			motionStore.add(new KeyValueModel(i, i == 0 ? "Desabilitado" : i + ""));
		}
		final ComboBox<KeyValueModel> motion = Tools.createComboBox("Movimento", null, false, motionStore);
		
		final ListStore<KeyValueModel> inclinationStore = new ListStore<KeyValueModel>();
		String[] values = {"Desabilitado", "25°", "32°", "40°", "50°", "57°", "65°", "75°"};
		for (int i = (address == null ? 1 : 0); i <= 7; i++) {
			inclinationStore.add(new KeyValueModel(i, values[i]));
		}
		final ComboBox<KeyValueModel> inclination = Tools.createComboBox("Inclinação", null, false, inclinationStore);
		
		final NumberField preAlarm = Tools.createNumericField(null, "Pré-alarme (s)", false, 0, 60);
		final NumberField threshold = Tools.createNumericField(null, "Tolerância (s)", false, 0, 120);
		final NumberField notificationInterval = Tools.createNumericField(null, "Notificação (s)", false, 0, 255);
		
		final Command readCommand = new Command() {			
			@Override
			public void execute() {
				final MessageBox wait = MessageBox.wait("Lendo configurações dos sensores", "Por favor aguarde...", null);
				Multitone.svc.readHandsetSensors(address, new AsyncCallback<HandsetSensors>() {
					@Override
					public void onFailure(Throwable caught) {
						wait.close();
						Tools.handleException("Falha ao ler configurações", caught);
					}

					@Override
					public void onSuccess(HandsetSensors result) {
						wait.close();
						motion.setValue(motionStore.findModel("id", result.getMotion()));
						inclination.setValue(inclinationStore.findModel("id", result.getInclination()));
						preAlarm.setValue(result.getPreAlarm());
						threshold.setValue(result.getThreshold());
						notificationInterval.setValue(result.getNotificationInterval());
						
						InfoConfig config = new InfoConfig("Ramal " + address, 
								"<strong>Leitura realizada com sucesso</strong>");
						config.display = 5000;
						config.height = 50;
						Info.display(config);	
					}
				});
			}
		};
		
		final Command writeCommand = new Command() {			
			@Override
			public void execute() {
				HandsetSensors config = new HandsetSensors();
				config.setInclination(inclination.getValue().getKey());
				config.setMotion(motion.getValue().getKey());
				config.setNotificationInterval(notificationInterval.getValue().intValue());
				config.setPreAlarm(preAlarm.getValue().intValue());
				config.setThreshold(threshold.getValue().intValue());
				final MessageBox wait = MessageBox.wait("Gravando configurações dos sensores", "Por favor aguarde...", null);
				Multitone.svc.writeHandsetSensors(address, config, new AsyncCallback<Void>() {
					@Override
					public void onFailure(Throwable caught) {
						wait.close();
						Tools.handleException("Falha ao gravar configurações", caught);
					}

					@Override
					public void onSuccess(Void result) {
						wait.close();
						
						InfoConfig config = new InfoConfig("Ramal " + address, 
								"<strong>Gravação realizada com sucesso</strong>");
						config.display = 5000;
						config.height = 50;
						Info.display(config);	
					}
				});				
			}
		};
						
		final FormPanel form = new FormPanel();
		form.setHeaderVisible(false);
		form.setBorders(false);
		form.setBodyBorder(false);
		form.setLabelWidth(120);
		form.setFieldWidth(100);
		form.add(motion);
		form.add(inclination);
		form.add(preAlarm, new FormData(40, -1));
		form.add(threshold, new FormData(40, -1));
		form.add(notificationInterval, new FormData(40, -1));
		
		final Button readButton = new Button("Ler");
		final Button writeButton = new Button("Gravar");
		final SelectionListener<ButtonEvent> listener = new SelectionListener<ButtonEvent>() {			
			@Override
			public void componentSelected(ButtonEvent ce) {
				if (ce.getButton() == readButton) {
					readCommand.execute();
				} else if (ce.getButton() == writeButton) {
					if (!form.isValid()) return;
					writeCommand.execute();
				} else if (ce.getButton() == getButtonById(Dialog.OK)) {
					HandsetSensorsDialog.this.config = new HandsetSensors();
					HandsetSensorsDialog.this.config.setInclination(inclination.getValue().getKey());
					HandsetSensorsDialog.this.config.setMotion(motion.getValue().getKey());
					HandsetSensorsDialog.this.config.setNotificationInterval(notificationInterval.getValue().intValue());
					HandsetSensorsDialog.this.config.setPreAlarm(preAlarm.getValue().intValue());
					HandsetSensorsDialog.this.config.setThreshold(threshold.getValue().intValue());
					hide();
				} else {
					hide();
				}
			}
		};
		readButton.addSelectionListener(listener);
		writeButton.addSelectionListener(listener);
		
		setAutoHeight(true);
		setAutoWidth(true);
		setModal(true);
		add(form);
		setButtonAlign(HorizontalAlignment.CENTER);		
		setHideOnButtonClick(false);
		if (address == null) {
			setHeadingHtml("Configurar sensores");
			setButtons(Dialog.OKCANCEL);
			getButtonById(Dialog.OK).addSelectionListener(listener);
			getButtonById(Dialog.CANCEL).addSelectionListener(listener);
			if (config != null) {
				motion.setValue(motionStore.findModel("id", config.getMotion()));
				inclination.setValue(inclinationStore.findModel("id", config.getInclination()));
				preAlarm.setValue(config.getPreAlarm());
				threshold.setValue(config.getThreshold());
				notificationInterval.setValue(config.getNotificationInterval());
			}
		} else {
			setHeadingHtml("Configurar sensores - ramal " + address);
			setButtons("");
			addButton(readButton);
			addButton(writeButton);

			addListener(Events.Show, new Listener<BaseEvent>() {
				@Override
				public void handleEvent(BaseEvent be) {
					Scheduler.get().scheduleDeferred(new Command() {					
						@Override
						public void execute() {
							readCommand.execute();		
						}
					});
				}
			});		
		}
		
	}
	
	public HandsetSensors getSensorsConfig() { return config; }
}
