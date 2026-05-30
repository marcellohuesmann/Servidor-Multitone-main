package com.sh.multitone.client.admin;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import com.extjs.gxt.ui.client.binding.Converter;
import com.extjs.gxt.ui.client.binding.FieldBinding;
import com.extjs.gxt.ui.client.binding.FormBinding;
import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.widget.Label;
import com.extjs.gxt.ui.client.widget.form.CheckBox;
import com.extjs.gxt.ui.client.widget.form.ComboBox;
import com.extjs.gxt.ui.client.widget.form.FormPanel;
import com.extjs.gxt.ui.client.widget.form.FormPanel.LabelAlign;
import com.extjs.gxt.ui.client.widget.layout.FormData;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.TimeField;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.KeyValueModel;

public class TransportForm extends SettingsForm {
	private FormPanel form;
	private BaseModel settings;
	private ComboBox<KeyValueModel> autoAllocateGroupId;
	
	public TransportForm(final BaseModel settings) {
		super(settings);
		this.settings = settings;
		
		form = new FormPanel();
		form.setBorders(false);
		form.setBodyBorder(false);
		Label title = new Label("Transporte");
		title.setStyleName("settings-title");
		form.add(title);
		form.setHeaderVisible(false);
		form.setLabelWidth(100);
		form.setLabelAlign(LabelAlign.TOP);
		form.setFieldWidth(300);

		final CheckBox requireHisId = Tools.createCheckBox("transport.requireHisId", "Solicitar nº atendimento");
		final CheckBox priorityFromReason = Tools.createCheckBox("transport.priorityFromReason", "Usar prioridade / motivo de transporte");
		final CheckBox allowChangePriority = Tools.createCheckBox("transport.allowChangePriority", "Permitir alterar a prioridade");
		final CheckBox allowAgentSelect= Tools.createCheckBox("transport.allowAgentSelect", "Permitir selecionar transportadores individualmente");
		final CheckBox allowSchedule = Tools.createCheckBox("transport.allowSchedule", "Permitir agendar transporte");
		final CheckBox agentsFromType = Tools.createCheckBox("transport.agentsFromType", "Usar número de agentes / tipo de transporte");
		final CheckBox allowChangeAgents = Tools.createCheckBox("transport.allowChangeAgents", "Permitir alterar número de transportadores");
		final CheckBox allowFinish = Tools.createCheckBox("transport.allowFinish", "Permitir finalizar transporte");
		final TimeField prioritySeconds = Tools.createTimeField("transport.prioritySeconds", "Tempo máximo em espera para priorizar transporte", false);
		final ListStore<KeyValueModel> groupStore = new ListStore<KeyValueModel>();
		final CheckBox autoAllocateGroupEnabled = Tools.createCheckBox("transport.autoAllocateEnabled", "Habilitar alocação automática");
		final CheckBox multiAgentPriorityOn1stAccept = Tools.createCheckBox("transport.multiAgentPriorityOn1stAccept", "Priorizar transporte com múltiplos agentes no primeiro aceite");
		autoAllocateGroupId = Tools.createComboBox("Grupo para alocação automática", "transport.autoAllocateGroupId", false, groupStore);
		form.add(requireHisId);
		form.add(priorityFromReason);
		form.add(allowChangePriority);
		form.add(agentsFromType);
		form.add(allowChangeAgents);
		form.add(allowAgentSelect);
		form.add(allowFinish);
		form.add(allowSchedule);
		form.add(prioritySeconds, new FormData(60, -1));
		form.add(autoAllocateGroupEnabled);
		form.add(autoAllocateGroupId);
		form.add(multiAgentPriorityOn1stAccept);
		
		Multitone.svc.getSetupData(Arrays.asList("transport_groups"), new AsyncCallback<Map<String,List<? extends BaseModel>>>() {
			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Falha ao obter configurações", caught);				
			}

			@SuppressWarnings("unchecked")
			@Override
			public void onSuccess(Map<String, List<? extends BaseModel>> result) {
				groupStore.add(new KeyValueModel(0, "Desabilitado"));
				groupStore.add((List<? extends KeyValueModel>) result.get("transport_groups"));
				
				final FormBinding binding = new FormBinding(form);
				binding.autoBind();
				binding.removeFieldBinding(binding.getBinding(autoAllocateGroupId));
				binding.bind(settings);
				FieldBinding fb = new FieldBinding(prioritySeconds, "transport.prioritySeconds");
				fb.setConverter(new Converter() {
					@Override
					public Object convertModelValue(Object value) {
						int seconds = (int) value;
						return Tools.formatElapsedTime((long) seconds);
					}
					@Override
					public Object convertFieldValue(Object value) {
						return prioritySeconds.getSeconds();
					}			
				});
				binding.addFieldBinding(fb);

				autoAllocateGroupId.setValue(groupStore.findModel("id", (int) settings.get(autoAllocateGroupId.getName())));
				if (autoAllocateGroupId.getValue() == null) autoAllocateGroupId.setValue(groupStore.getAt(0));
				form.isValid();
				
			}
		});
		
		initComponent(form);
	}

	@Override
	public boolean isValid() {
		if (!isRendered()) return true;
		settings.set(autoAllocateGroupId.getName(), autoAllocateGroupId.getValue().getKey());
		return form.isValid();
	}
}