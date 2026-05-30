package com.sh.multitone.client.voxpath.editors;

import java.util.List;

import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.widget.form.ComboBox;
import com.extjs.gxt.ui.client.widget.form.ComboBox.TriggerAction;
import com.extjs.gxt.ui.client.widget.form.FormPanel;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.client.voxpath.VoxPathPanel;
import com.sh.multitone.shared.KeyValueModel;
import com.sh.multitone.shared.voxpath.TimeCheck;
import com.sh.multitone.shared.voxpath.TimeTable;

public class TimeCheckDialog extends AppStateDialog {
	private TimeCheck state;
	private ComboBox<KeyValueModel> timeKey;
	private CheckWidget extraMsg;
	private FormPanel form;
	
	public TimeCheckDialog(final TimeCheck state) {		
		super(state);
		this.state = state;
		
		final ListStore<KeyValueModel> store = new ListStore<KeyValueModel>();

		timeKey = new ComboBox<KeyValueModel>();
		timeKey.setFieldLabel("Chave da tabela de horários");
		timeKey.setStore(store);
		timeKey.setDisplayField("value");
		timeKey.setAllowBlank(false);
		timeKey.setTriggerAction(TriggerAction.ALL);
		timeKey.setEditable(false);
		timeKey.setForceSelection(true);
		timeKey.setMessageTarget("tooltip");
		
		extraMsg = new CheckWidget("Reproduzir mensagem extraordinária");
		
		form = new FormPanel();
		form.setLabelWidth(180);
		form.setFieldWidth(150);
		form.setHeaderVisible(false);
		form.setBodyBorder(false);
		form.setBorders(false);
		form.add(timeKey);
		form.add(extraMsg);
		form.setReadOnly(VoxPathPanel.readOnly);
				
		Multitone.voxpath.retrieveTimeTables(new AsyncCallback<List<TimeTable>>() {			
			@Override
			public void onSuccess(List<TimeTable> result) {
				for (TimeTable tt : result) {
					KeyValueModel kvm = new KeyValueModel(tt.idTimeTable, tt.key); 
					store.add(kvm);
					if (state.getTimeCheckId() == kvm.getKey()) {
						timeKey.setValue(kvm);
					}
				}
				extraMsg.setValue(state.isPlayExtraMessage());
			}
			
			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Falha ao obter tabela de horários", caught);
			}
		});
		
		setWidth(380);
		add(form);
		
	}

	@Override
	public void commit() {
		state.setTimeCheckId(timeKey.getValue().getKey());
		state.setPlayExtraMessage(extraMsg.getValue());
	}

	@Override
	public boolean isValid() {
		return form.isValid();
	}

}
