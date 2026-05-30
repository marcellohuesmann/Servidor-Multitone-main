package com.sh.multitone.client.voxpath.editors;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.Style.Orientation;
import com.extjs.gxt.ui.client.Style.VerticalAlignment;
import com.extjs.gxt.ui.client.widget.LayoutContainer;
import com.extjs.gxt.ui.client.widget.TabItem;
import com.extjs.gxt.ui.client.widget.TabPanel;
import com.extjs.gxt.ui.client.widget.button.ToggleButton;
import com.extjs.gxt.ui.client.widget.form.ComboBox.TriggerAction;
import com.extjs.gxt.ui.client.widget.form.FormPanel;
import com.extjs.gxt.ui.client.widget.form.SimpleComboBox;
import com.extjs.gxt.ui.client.widget.form.SpinnerField;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.extjs.gxt.ui.client.widget.layout.FormData;
import com.extjs.gxt.ui.client.widget.layout.RowData;
import com.extjs.gxt.ui.client.widget.layout.RowLayout;
import com.extjs.gxt.ui.client.widget.layout.TableData;
import com.extjs.gxt.ui.client.widget.layout.TableLayout;
import com.sh.multitone.client.Tools;
import com.sh.multitone.client.voxpath.VoxPathPanel;
import com.sh.multitone.shared.voxpath.VoiceMenu;
import com.sh.multitone.shared.voxpath.VoiceMenu.EchoTypes;

public class VoiceMenuDialog extends AppStateDialog {

	private VoiceMenu state;
	private String exitLabels = "123A456B789C*0#D";
	private SpinnerField retries;
	private SpinnerField timeout;
	private CheckWidget timeoutExit;
	private SimpleComboBox<String> echo;
	private MessageWidget msg;
	private MessageWidget msgTimeout;
	private MessageWidget msgError;
	private Map<String, ToggleButton> buttons = new HashMap<String, ToggleButton>();
	private FormPanel form;
	private TabPanel tabPanel;
	
	public VoiceMenuDialog(VoiceMenu state) {
		super(state);
		this.state = state;
				
		retries = Tools.createSpinnerField(null, "Tentativas", 1, 10, false);
		timeout = Tools.createSpinnerField(null, "Espera", 0, 10, false);
		timeoutExit = new CheckWidget("Sair se exceder tempo");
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
		form.setLabelWidth(60);
		FormData formData = new FormData(40, -1);
		form.add(retries, formData);
		form.add(timeout, formData);
		form.add(timeoutExit);
		formData = new FormData(75, -1);
		form.add(echo, formData);		
		form.setReadOnly(VoxPathPanel.readOnly);
		
		TableLayout tableLayout = new TableLayout(4);
		tableLayout.setWidth("100%");
		tableLayout.setHeight("100%");
		LayoutContainer keypad = new LayoutContainer(tableLayout);
		for (int i = 0; i < exitLabels.length(); i+=4) {
			for (int d = i; d < i+4; d++) {
				String digit = exitLabels.substring(d, d+1);
				ToggleButton b = new ToggleButton(digit);
				b.setSize(25, 25);
				b.toggle(state.getConnections().containsKey(digit));
				b.setEnabled(!VoxPathPanel.readOnly);
				TableData data = new TableData(HorizontalAlignment.CENTER, VerticalAlignment.MIDDLE);
				keypad.add(b, data);
				buttons.put(digit, b);				
			}
		}

		TabItem optionsTab = new TabItem("Opções");
		optionsTab.setLayout(new RowLayout(Orientation.HORIZONTAL));
		RowData data = new RowData(.6, 1);
		optionsTab.add(form, data);
		data = new RowData(.4, 1);
		optionsTab.add(keypad, data);

		TabItem msgTab = new TabItem("Msg");
		msgTab.add(msg = new MessageWidget(state.getMsg()));
		
		TabItem msgErrorTab = new TabItem("Msg erro");
		msgErrorTab.add(msgError = new MessageWidget(state.getMsgError()));

		TabItem msgTimeoutTab = new TabItem("Msg tempo excedido");
		msgTimeoutTab.add(msgTimeout = new MessageWidget(state.getMsgTimeout()));
	
		tabPanel = new TabPanel();
		tabPanel.setBodyBorder(false);
		tabPanel.setBorders(false);
		tabPanel.add(optionsTab);
		tabPanel.add(msgTab);
		tabPanel.add(msgErrorTab);
		tabPanel.add(msgTimeoutTab);
		
		add(tabPanel);
		setLayout(new FitLayout());
		setHeight(225);
		
		retries.setValue(state.getRetries());
		timeout.setValue(state.getTimeout());
		timeoutExit.setValue(state.isExitOnTimeout());
		echo.setSimpleValue(state.getEchoType().toString());	
	}

	@Override
	public void commit() {
		state.setRetries(retries.getValue().intValue());
		state.setTimeout(timeout.getValue().intValue());
		state.setExitOnTimeout(timeoutExit.getValue());
		state.setEchoType(EchoTypes.values()[echo.getSelectedIndex()]);
		msg.commit();
		msgError.commit();
		msgTimeout.commit();
		
		Map<String,String> oldMap = state.getConnections();				
		Map<String,String> newMap = new LinkedHashMap<String,String>();
		for (char ch : exitLabels.toCharArray()) {
			if (Character.isDigit(ch)) {
				String key = String.valueOf(ch);
				if (buttons.get(key).isPressed())
					newMap.put(key, oldMap.containsKey(key) ? oldMap.get(key) : "");
			}
		}
		for (char ch : exitLabels.toCharArray()) {
			if (!Character.isDigit(ch)) {
				String key = String.valueOf(ch);
				if (buttons.get(key).isPressed())
					newMap.put(key, oldMap.containsKey(key) ? oldMap.get(key) : "");
			}
		}
		if (!oldMap.equals(newMap)) {
			state.getConnections().clear();
			state.getConnections().putAll(newMap);
			connectorsChanged = true;
		}
	}

	@Override
	public boolean isValid() {
		return validate(tabPanel, form, msg, msgError, msgTimeout);
	}

}
