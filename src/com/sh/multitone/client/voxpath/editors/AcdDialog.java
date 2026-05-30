package com.sh.multitone.client.voxpath.editors;

import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.widget.TabItem;
import com.extjs.gxt.ui.client.widget.TabPanel;
import com.extjs.gxt.ui.client.widget.form.ComboBox;
import com.extjs.gxt.ui.client.widget.form.ComboBox.TriggerAction;
import com.extjs.gxt.ui.client.widget.form.FormPanel;
import com.extjs.gxt.ui.client.widget.form.SimpleComboBox;
import com.extjs.gxt.ui.client.widget.form.SpinnerField;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.extjs.gxt.ui.client.widget.layout.FormData;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.client.voxpath.VoxPathPanel;
import com.sh.multitone.shared.KeyValueModel;
import com.sh.multitone.shared.voxpath.Acd;
import com.sh.multitone.shared.voxpath.AcdStateConfig;

public class AcdDialog extends AppStateDialog {

	private Acd state;
	private MessageWidget msg;
	private ComboBox<KeyValueModel> queue;
	private CheckWidget autoAnswer;
	private CheckWidget eavesDrop;
	private SpinnerField legTimeout;
	private SimpleComboBox<String> announce;
	private FormPanel form;
	private TabPanel tabPanel;
	
	public AcdDialog(final Acd state) {
		super(state);
		this.state = state;
		
		final ListStore<KeyValueModel> storeQueues = new ListStore<KeyValueModel>();
		queue = new ComboBox<KeyValueModel>();
		queue.setFieldLabel("Fila de espera");
		queue.setDisplayField("value");
		queue.setStore(storeQueues);
		queue.setTriggerAction(TriggerAction.ALL);
		queue.setEditable(false);
		queue.setForceSelection(true);
		queue.setAllowBlank(false);
		queue.setMessageTarget("tooltip");
		
		autoAnswer = new CheckWidget("Atendimento automático");
		eavesDrop = new CheckWidget("Permitir intercalação");
		legTimeout = Tools.createSpinnerField(null, "Tempo de ring (s)", 0, 360, false);
		
		announce = new SimpleComboBox<String>();
		announce.setFieldLabel("Script de anúncios");
		announce.setTriggerAction(TriggerAction.ALL);
		announce.setEditable(false);
		announce.setForceSelection(true);
		announce.setAllowBlank(false);
		announce.setMessageTarget("tooltip");
		
		form = new FormPanel();
		form.setLabelWidth(115);
		form.setFieldWidth(215);
		form.setHeaderVisible(false);
		form.setBodyBorder(false);
		form.setBorders(false);
		form.add(queue);
		form.add(autoAnswer);
		form.add(eavesDrop);
		form.add(legTimeout, new FormData(50, -1));
		form.add(announce);
		form.setReadOnly(VoxPathPanel.readOnly);
		
		TabItem optionsTab = new TabItem("Opções");
		optionsTab.add(form);
		
		tabPanel = new TabPanel();
		tabPanel.setBodyBorder(false);
		tabPanel.setBorders(false);
		tabPanel.add(optionsTab);
		
		add(tabPanel);
		
		setLayout(new FitLayout());
		setSize(370, 225);
		
		Multitone.voxpath.getAcdStateConfig(new AsyncCallback<AcdStateConfig>() {		
			@Override
			public void onSuccess(AcdStateConfig result) {
				storeQueues.add(result.queues);				
				announce.add("Sem anúncios");
				announce.add(result.announceScripts);
				TabItem msgTab = new TabItem("Espera");
				msgTab.add(msg = new MessageWidget(state.getWaitList(), result.localSteams));
				tabPanel.add(msgTab);
				
				queue.setValue(storeQueues.findModel("id", state.getQueueIdId()));
				announce.setSimpleValue( state.getAnnounceScript() == null ? "Sem anúncios" : state.getAnnounceScript());
				autoAnswer.setValue(state.isAutoAnswer());
				eavesDrop.setValue(state.isEavesDrop());
				legTimeout.setValue(state.getLegTimeout());
			}
			
			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Falha ao obter configurações de fila", caught);
			}
		});
	}

	@Override
	public void commit() {
		state.setQueueIdId(queue.getValue().getKey());
		state.setAnnounceScript(announce.getSelectedIndex() == 0 ? null : announce.getSimpleValue());
		state.setAutoAnswer(autoAnswer.getValue());
		state.setEavesDrop(eavesDrop.getValue());
		state.setLegTimeout(legTimeout.getValue().intValue());
		
		msg.commit();
	}

	@Override
	public boolean isValid() {
		return validate(tabPanel, form, msg);
	}

}
