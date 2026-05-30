package com.sh.multitone.client.voxpath.editors;

import com.extjs.gxt.ui.client.widget.TabItem;
import com.extjs.gxt.ui.client.widget.TabPanel;
import com.extjs.gxt.ui.client.widget.form.FormPanel;
import com.extjs.gxt.ui.client.widget.form.SpinnerField;
import com.extjs.gxt.ui.client.widget.form.TextField;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.extjs.gxt.ui.client.widget.layout.FormData;
import com.sh.multitone.client.Tools;
import com.sh.multitone.client.voxpath.VoxPathPanel;
import com.sh.multitone.shared.voxpath.Transfer;

public class TransferDialog extends AppStateDialog {

	private Transfer state;
	private MessageWidget msg;
	private TextField<String> destination;
	private CheckWidget dialplan;
	private SpinnerField timeout;
	private FormPanel form;
	private TabPanel tabPanel;
	
	public TransferDialog(final Transfer state) {
		super(state);
		this.state = state;
		
		destination = Tools.createTextField(null, "Destino", false, false);		
		dialplan = new CheckWidget("Delegar a transferência para o sistema");
		timeout = Tools.createSpinnerField(null, "Espera (s)", 0, 360, false);
				
		form = new FormPanel();
		form.setHeaderVisible(false);
		form.setBodyBorder(false);
		form.setBorders(false);
		form.add(destination);
		form.add(timeout, new FormData(50, -1));
		form.add(dialplan);
		form.setReadOnly(VoxPathPanel.readOnly);
		
		TabItem optionsTab = new TabItem("Opções");
		optionsTab.add(form);

		TabItem msgTab = new TabItem("Msg");
		msgTab.add(msg = new MessageWidget(state.getMsg()));

		tabPanel = new TabPanel();
		tabPanel.setBodyBorder(false);
		tabPanel.setBorders(false);
		tabPanel.add(optionsTab);
		tabPanel.add(msgTab);

		add(tabPanel);
		
		setLayout(new FitLayout());
		setSize(370, 225);
		
		destination.setValue(state.getDestination());
		timeout.setValue(state.getTimeout());
		dialplan.setValue(state.isUseDialplan());
	}

	@Override
	public void commit() {
		if (state.isUseDialplan() != dialplan.getValue()) {
			if (dialplan.getValue()) {
				state.getConnections().clear();
			} else {
				state.getConnections().put("N", "");
				state.getConnections().put("I", "");
				state.getConnections().put("A", "");
				state.getConnections().put("O", "");
				state.getConnections().put("E", "");
			}
			connectorsChanged = true;
		}		
		state.setDestination(destination.getValue());
		state.setTimeout(timeout.getValue().intValue());
		state.setUseDiaplan(dialplan.getValue());
		msg.commit();
	}

	@Override
	public boolean isValid() {
		return validate(tabPanel, form, msg);
	}

}
