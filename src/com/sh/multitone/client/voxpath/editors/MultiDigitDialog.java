package com.sh.multitone.client.voxpath.editors;

import com.extjs.gxt.ui.client.widget.TabItem;
import com.extjs.gxt.ui.client.widget.TabPanel;
import com.extjs.gxt.ui.client.widget.form.ComboBox.TriggerAction;
import com.extjs.gxt.ui.client.widget.form.FormPanel;
import com.extjs.gxt.ui.client.widget.form.SimpleComboBox;
import com.extjs.gxt.ui.client.widget.form.SpinnerField;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.extjs.gxt.ui.client.widget.layout.FormData;
import com.sh.multitone.client.Tools;
import com.sh.multitone.client.voxpath.VoxPathPanel;
import com.sh.multitone.shared.voxpath.MultiDigit;
import com.sh.multitone.shared.voxpath.VoiceMenu.EchoTypes;

public class MultiDigitDialog extends AppStateDialog {

	private MultiDigit state;
	private SpinnerField digits;
	private SpinnerField timeout;
	private SimpleComboBox<String> echo;
	private StopDigitsField stopDigits;
	private MessageWidget msg;
	private FormPanel form;
	private TabPanel tabPanel;
	
	public MultiDigitDialog(MultiDigit state) {
		super(state);
		this.state = state;
				
		digits = Tools.createSpinnerField(null, "Dígitos", 1, 99, false);
		timeout = Tools.createSpinnerField(null, "Espera", 0, 99, false);
		stopDigits = new StopDigitsField();
		echo = new SimpleComboBox<String>();
		echo.setFieldLabel("Eco");
		echo.setTriggerAction(TriggerAction.ALL);
		echo.setEditable(false);
		echo.setAllowBlank(false);
		echo.setForceSelection(true);
		echo.setMessageTarget("tooltip");
		for (EchoTypes et : EchoTypes.values()) {
			echo.add(et.toString());
		}
		
		form = new FormPanel();
		form.setHeaderVisible(false);
		form.setBodyBorder(false);
		form.setBorders(false);
		form.setLabelWidth(150);
		form.setFieldWidth(100);
		FormData formData = new FormData(40, -1);
		form.add(digits, formData);
		form.add(timeout, formData);
		form.add(stopDigits);
		formData = new FormData(75, -1);
		form.add(echo, formData);		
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
		setHeight(225);
		
		digits.setValue(state.getDigits());
		timeout.setValue(state.getTimeout());
		stopDigits.setValue(state.getStopDigits());
		echo.setSimpleValue(state.getEchoType().toString());	
	}

	@Override
	public void commit() {
		state.setDigits(digits.getValue().intValue());
		state.setTimeout(timeout.getValue().intValue());
		state.setStopDigits(stopDigits.getValue() == null ? "" : stopDigits.getValue());
		state.setEchoType(EchoTypes.values()[echo.getSelectedIndex()]);
		msg.commit();		
	}

	@Override
	public boolean isValid() {
		return validate(tabPanel, form, msg);
	}

}
