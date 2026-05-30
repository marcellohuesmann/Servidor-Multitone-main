package com.sh.multitone.client.surgery;

import java.util.Arrays;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.Style.Scroll;
import com.extjs.gxt.ui.client.binding.FieldBinding;
import com.extjs.gxt.ui.client.binding.FormBinding;
import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.FieldEvent;
import com.extjs.gxt.ui.client.event.IconButtonEvent;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.widget.ColorPalette;
import com.extjs.gxt.ui.client.widget.Composite;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.LayoutContainer;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.button.ToolButton;
import com.extjs.gxt.ui.client.widget.form.AdapterField;
import com.extjs.gxt.ui.client.widget.form.CheckBox;
import com.extjs.gxt.ui.client.widget.form.ComboBox;
import com.extjs.gxt.ui.client.widget.form.FieldSet;
import com.extjs.gxt.ui.client.widget.form.FormPanel;
import com.extjs.gxt.ui.client.widget.form.NumberField;
import com.extjs.gxt.ui.client.widget.form.TextField;
import com.extjs.gxt.ui.client.widget.layout.CenterLayout;
import com.extjs.gxt.ui.client.widget.layout.FormData;
import com.extjs.gxt.ui.client.widget.layout.FormLayout;
import com.extjs.gxt.ui.client.widget.layout.HBoxLayout;
import com.extjs.gxt.ui.client.widget.layout.HBoxLayout.HBoxLayoutAlign;
import com.extjs.gxt.ui.client.widget.layout.HBoxLayoutData;
import com.extjs.gxt.ui.client.widget.toolbar.ToolBar;
import com.google.gwt.user.client.Element;
import com.google.gwt.user.client.History;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.MainMenuPanel.MainMenuOptions;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.client.surgery.SurgeryMenu.SurgeryMenuOptions;
import com.sh.multitone.shared.KeyValueModel;
import com.sh.multitone.shared.SurgeryMap.SurgeryRoomStates;
import com.sh.multitone.shared.SurgeryNotification.NotificationTypes;
import com.sh.multitone.shared.SurgeryStep.SurgerySteps;

@SuppressWarnings("deprecation")
public class SurgerySettingsPanel extends ContentPanel {
	private class ColorPicker extends Composite {
		private final TextField<String> colorTextBox;
		private final ColorPalette palette = new ColorPalette();
		public ColorPicker(String name) {
			colorTextBox = Tools.createTextField(name, null, false, false);
			colorTextBox.addStyleName("picker-textbox");
			colorTextBox.setReadOnly(true);
			colorTextBox.addListener(Events.Valid, new Listener<FieldEvent>() {
				@Override
				public void handleEvent(FieldEvent be) {
					try { palette.setValue(colorTextBox.getValue()); } catch (Exception e) { }
					Element el = (Element) colorTextBox.getElement().getFirstChild();
					el.getStyle().setBackgroundColor(colorTextBox.getValue());
					el.getStyle().setColor(Tools.getContrastColor(colorTextBox.getValue()));
				}				
			});
			final Button colorButton = new Button("Selecionar");
			colorButton.addSelectionListener(new SelectionListener<ButtonEvent>() {
				@Override
				public void componentSelected(ButtonEvent ce) {
					ContentPanel p = new ContentPanel();
					p.add(palette);
					p.setHeaderVisible(false);
					Dialog d = new Dialog();
					d.setLayout(new CenterLayout());
					d.setSize(200, 200);
					d.setButtons(Dialog.OKCANCEL);
					d.getButtonBar().setAlignment(HorizontalAlignment.CENTER);
					d.setHeadingText("Selecione a cor do estado");
					d.add(p);
					d.setHideOnButtonClick(true);
					d.setModal(true);					
					d.show();					
					d.alignTo(colorButton.getElement(), "br", new int[] {-d.getWidth(), 0});
					d.getButtonById(Dialog.OK).addSelectionListener(new SelectionListener<ButtonEvent>() {
						@Override
						public void componentSelected(ButtonEvent ce) {
							colorTextBox.setValue("#" + palette.getValue());
						}
					});
				}
			});
			
			
			HBoxLayout layout = new HBoxLayout();
			layout.setHBoxLayoutAlign(HBoxLayoutAlign.MIDDLE);
			LayoutContainer container = new LayoutContainer(layout);
			HBoxLayoutData data = new HBoxLayoutData();
			data.setFlex(1);
			container.add(colorTextBox, data);
			container.add(colorButton);
			
			initComponent(container);			
		}
	}
	private class PickerData {
		final String desc;
		ColorPicker picker;
		public PickerData(String desc) { this.desc = desc; }		
	}
	public SurgerySettingsPanel() {
		setHeaderVisible(true);
		setHeadingText(MainMenuOptions.SURGERY.title + " - " + SurgeryMenuOptions.SETTINGS.title);
		getHeader().addTool( new ToolButton("x-tool-close", new SelectionListener<IconButtonEvent>() {  
			@Override  
			public void componentSelected(IconButtonEvent ce) {
				History.newItem(MainMenuOptions.SURGERY.historyToken);
			}  
		}));

		setScrollMode(Scroll.AUTO);
		final FormPanel form = new FormPanel();
		form.setBorders(false);
		form.setBodyBorder(false);
		form.setHeaderVisible(false);
		form.setLabelWidth(320);
		form.setFieldWidth(140);

		//TODO:	add("surgery.surgicalSuitId", Integer.class, "1");
		FieldSet fset = createFieldSet(form);
		fset.setHeadingHtml("Grupos");
		final ListStore<KeyValueModel> storeGroups = new ListStore<KeyValueModel>();
		final ComboBox<KeyValueModel> cboNrGroup = Tools.createComboBox("Enfermeiro responsável", null, false, storeGroups);
		final ComboBox<KeyValueModel> cboNtGroup = Tools.createComboBox("Técnico de sala", null, false, storeGroups);
		fset.add(cboNrGroup);
		fset.add(cboNtGroup);
		form.add(fset);
		
		fset = createFieldSet(form);
		fset.setHeadingHtml("Eventos de giro");
		final ListStore<KeyValueModel> storeEventTypes = new ListStore<KeyValueModel>();
		final ComboBox<KeyValueModel> cboCleaningEvent = Tools.createComboBox("Limpeza", null, false, storeEventTypes);
		final ComboBox<KeyValueModel> cboPharmacyEvent = Tools.createComboBox("Farmácia", null, false, storeEventTypes);
		fset.add(cboCleaningEvent);
		fset.add(cboPharmacyEvent);
		form.add(fset);

		fset = createFieldSet(form);		
		fset.setHeadingHtml("Geral");
		NumberField minDuration = Tools.createNumericField("surgery.minimumDurationMinutes", "Duração mínima das cirurgias (min)", false, 5, 120);				
		fset.add(minDuration, new FormData(40,-1));
		NumberField minGap = Tools.createNumericField("surgery.minimumGapMinutes", "Intervalo mínimo entre cirurgias (min)", false, 5, 120);				
		fset.add(minGap, new FormData(40,-1));
		NumberField nextSurgeryMinutes = Tools.createNumericField("surgery.nextSurgeryStartMinutes", "Tempo para ativar o controle da próxima cirurgia (min)", false, 5, 120);				
		fset.add(nextSurgeryMinutes, new FormData(40,-1));
		NumberField stage2PreSurgeryMinutes = Tools.createNumericField("surgery.stage2PreSurgeryMinutes", "Tempo pré-cirurgia para eventos de equipe (min)", false, 0, 120);				
		fset.add(stage2PreSurgeryMinutes, new FormData(40,-1));
		NumberField maintenanceSeconds = Tools.createNumericField("surgery.maintenanceSeconds", "Tempo inicial para manutenção do mapa (seg)", false, 60, Integer.MAX_VALUE);				
		fset.add(maintenanceSeconds, new FormData(40,-1));
		NumberField maintenanceLimitSeconds = Tools.createNumericField("surgery.maintenanceLimitSeconds", "Tempo máximo para manutenção do mapa (seg)", false, 60, Integer.MAX_VALUE);				
		fset.add(maintenanceLimitSeconds, new FormData(40,-1));
		NumberField maxSurgeryRemoveCount = Tools.createNumericField("surgery.maxSurgeryRemoveCount", "Ausências consecutivas no agendamento MV para remoção da cirurgia", false, 0, 60);				
		fset.add(maxSurgeryRemoveCount, new FormData(40,-1));
		TextField<String> arLocationRegExp = Tools.createRegExpTextField("surgery.arLocationRegExp", "Localidades RA", false);				
		fset.add(arLocationRegExp, new FormData(80,-1));
		TextField<String> preLocationRegExp = Tools.createRegExpTextField("surgery.preLocationRegExp", "Localidades Pré-CC", false);				
		fset.add(preLocationRegExp, new FormData(80,-1));
		NumberField spMaxDelay = Tools.createNumericField("surgery.spMaxDelay", "Máximo de atraso para pontualidade cirúrgica (s)", false, 0, 3600);				
		fset.add(spMaxDelay, new FormData(40,-1));
		NumberField spTargetPercent = Tools.createNumericField("surgery.spTargetPercent", "Meta de pontualidade cirúrgica (%)", false, 1, 100);				
		fset.add(spTargetPercent, new FormData(40,-1));
		NumberField cpRetainTime = Tools.createNumericField("surgery.cpRetainTime", "Tempo após término da cirurgia para exibição no painel do acompanhante (min)", false, 0, 1200);				
		fset.add(cpRetainTime, new FormData(40,-1));
		CheckBox allowCollapsedSurgeries = Tools.createCheckBox("surgery.allowCollapsedSurgeries", "Permitir configuração de cirurgias colapsadas");
		fset.add(allowCollapsedSurgeries);
		CheckBox tagEnabled = Tools.createCheckBox("surgery.tagEnabled", "Utilizar tags para RTLS");
		fset.add(tagEnabled);
		
		form.add(fset);

		fset = createFieldSet(form);
		fset.setHeadingHtml("Web Service DASA");
		TextField<String> surgeryWsUrl = Tools.createTextField("surgery.mv.ws", "URL", false, false);				
		fset.add(surgeryWsUrl, new FormData(500,-1));
		TextField<String> surgeryWsKey = Tools.createTextField("surgery.mv.key", "Chave API", false, false);				
		fset.add(surgeryWsKey, new FormData(300,-1));
		TextField<String> surgeryWsUsername = Tools.createTextField("surgery.mv.username", "Usuário", false, false);				
		fset.add(surgeryWsUsername, new FormData(200,-1));
		TextField<String> surgeryWsPassword = Tools.createTextField("surgery.mv.password", "Senha", false, true);				
		fset.add(surgeryWsPassword, new FormData(200,-1));
		TextField<String> surgeryWsHospital = Tools.createTextField("surgery.mv.hospital", "Hospital", false, false);				
		fset.add(surgeryWsHospital, new FormData(200,-1));
		TextField<String> surgeryWsHisUser = Tools.createTextField("surgery.mv.hisuser", "Usuário HIS", false, false);				
		fset.add(surgeryWsHisUser, new FormData(200,-1));
		CheckBox surgeryWsStrictSsl = Tools.createCheckBox("surgery.mv.strictSsl", "Validar certificado SSL");
		fset.add(surgeryWsStrictSsl);		
		form.add(fset);
		
		fset = createFieldSet(form);
		fset.setHeadingHtml("Controle de etapas");
		fset.addStyleName("surgery-steps");
		for (SurgerySteps s : SurgerySteps.values()) {
			TextField<String> milestone = Tools.createTextField("surgery.milestone." + s.name().toLowerCase(), s.desc, true, false);
			fset.add(milestone, new FormData(100,-1));
		}
		form.add(fset);
		
		final Map<String, PickerData> props = new LinkedHashMap<String, PickerData>();
		props.put("surgery.color.pendingColor", new PickerData("Pendente de validação"));
		props.put("surgery.color.overlappedColor", new PickerData("Sobreposição de intervalos"));
		props.put("surgery.color.savedColor", new PickerData("Cirurgia validada"));
		props.put("surgery.color.onTime", new PickerData("Dentro do prazo"));
		props.put("surgery.color.delay", new PickerData("Atraso"));
		props.put("surgery.color.criticalDelay", new PickerData("Atraso crítico"));
		props.put("surgery.color.earlyFinished", new PickerData("Finalização antecipada"));
		props.put("surgery.color.finished", new PickerData("Realizada"));
		for (NotificationTypes nt : NotificationTypes.values()) {
			props.put("surgery.notification." + nt.name().toLowerCase(), new PickerData(nt.desc));
		}		
		for (SurgeryRoomStates sr : SurgeryRoomStates.values()) {
			props.put("surgery.room." + sr.name().toLowerCase(), new PickerData(sr.desc));
		}		
		Iterator<Entry<String, PickerData>> it = props.entrySet().iterator();
		String lastKey = null;
		fset = null;
		while (it.hasNext()) {
			Entry<String, PickerData> e = it.next();
			String key = e.getKey();
			if (!key.substring(0, key.lastIndexOf('.')).equals(lastKey)) {				
				lastKey = key.substring(0, key.lastIndexOf('.'));
				fset = createFieldSet(form);
				if (key.startsWith("surgery.color")) {
					fset.setHeadingHtml("Cirurgia");
				} else if (key.startsWith("surgery.notification")) {
					fset.setHeadingHtml("Notificações");
				} else if (key.startsWith("surgery.room")) {
					fset.setHeadingHtml("Estado da sala");
				}
				form.add(fset);
			}
			e.getValue().picker = new ColorPicker(key);			
			final AdapterField af = new AdapterField(e.getValue().picker);
			af.setFieldLabel(e.getValue().desc);
			fset.add(af);
		}
		
		final FormBinding binding = new FormBinding(form);
		Button btnSave = new Button("Salvar configurações", new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(final ButtonEvent ce) {
				if (!form.isValid()) {
					return;
				}
				Iterator<Entry<String, PickerData>> it = props.entrySet().iterator();
				while (it.hasNext()) {
					Entry<String, PickerData> e = it.next();
					binding.getModel().set(e.getKey(), e.getValue().picker.colorTextBox.getValue());
				}		
				binding.getModel().set("surgery.ntGroupId", cboNtGroup.getValue().getKey());
				binding.getModel().set("surgery.nrGroupId", cboNrGroup.getValue().getKey());
				binding.getModel().set("surgery.cleaningEventId", cboCleaningEvent.getValue().getKey());
				binding.getModel().set("surgery.pharmacyEventId", cboPharmacyEvent.getValue().getKey());
				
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
		
		Multitone.svc.getSetupData(Arrays.asList("staff_groups","event_types"), new AsyncCallback<Map<String,List<? extends BaseModel>>>() {
			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Falha ao obter configurações", caught);				
			}

			@SuppressWarnings("unchecked")
			@Override
			public void onSuccess(Map<String, List<? extends BaseModel>> result) {
				storeGroups.add((List<? extends KeyValueModel>) result.get("staff_groups"));				
				storeEventTypes.add((List<? extends KeyValueModel>) result.get("event_types"));				

				Multitone.svc.getSettings(new AsyncCallback<BaseModel>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Falha ao obter configurações", caught);
					}

					@Override
					public void onSuccess(BaseModel settings) {
						Iterator<Entry<String, PickerData>> it = props.entrySet().iterator();
						while (it.hasNext()) {
							Entry<String, PickerData> e = it.next();
							binding.addFieldBinding(new FieldBinding(e.getValue().picker.colorTextBox, e.getKey()));
						}				
						binding.autoBind();
						binding.bind(settings);
						cboNrGroup.setValue(storeGroups.findModel("id", (Integer) settings.get("surgery.nrGroupId")));
						cboNtGroup.setValue(storeGroups.findModel("id", (Integer) settings.get("surgery.ntGroupId")));

						cboCleaningEvent.setValue(storeEventTypes.findModel("id", (Integer) settings.get("surgery.cleaningEventId")));
						cboPharmacyEvent.setValue(storeEventTypes.findModel("id", (Integer) settings.get("surgery.pharmacyEventId")));
						
						form.isValid();		
					}
				});
			
			}
		});
		
	}
	private FieldSet createFieldSet(FormPanel form) {
		FieldSet fset = new FieldSet();
		FormLayout layout = new FormLayout();
		layout.setLabelWidth(form.getLabelWidth());
		layout.setDefaultWidth(form.getFieldWidth());
		fset.setLayout(layout);
		return fset;
	}		
}
