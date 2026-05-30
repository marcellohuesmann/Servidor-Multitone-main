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
import com.sh.multitone.shared.voxpath.RecordMessage;

public class RecordMessageDialog extends AppStateDialog {

	private RecordMessage state;
	
	private TextField<String> file;
	private StopDigitsField stopDigits;
	private SpinnerField maxSil;
	private SpinnerField maxRec;
	private CheckWidget beep;
	private CheckWidget append;
	private MessageWidget msg;

	private FormPanel form;

	private TabPanel tabPanel;
	
	public RecordMessageDialog(RecordMessage state) {
		super(state);
		this.state = state;
		
		file = Tools.createTextField(null, "Arquivo de gravação", false, false);
		stopDigits = new StopDigitsField();
		maxSil = Tools.createSpinnerField(null, "Tempo máx. de silêncio (s)", 0, 99, false);
		maxRec = Tools.createSpinnerField(null, "Tempo máx. de gravação (s)", 0, 360, false);
		beep = new CheckWidget("Bipe antes da gravação");
		append = new CheckWidget("Acrescentar áudio a arquivos pré-existentes");
		
		form = new FormPanel();		
		form.setHeaderVisible(false);
		form.setBodyBorder(false);
		form.setBorders(false);
		form.setLabelWidth(170);
		form.setFieldWidth(170);
		form.add(file);
		form.add(stopDigits);
		FormData formData = new FormData(60, -1);
		form.add(maxSil, formData);
		form.add(maxRec, formData);
		form.add(beep);
		form.add(append);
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
		setSize(380, 250);
		
		file.setValue(state.getFile());
		stopDigits.setValue(state.getStopDigits());
		maxSil.setValue(state.getMaxSilence());
		maxRec.setValue(state.getMaxTime());
		beep.setValue(state.isPreRecordBeep());
		append.setValue(state.isAppendAudio());		
	}

	@Override
	public void commit() {
		state.setFile(file.getValue());
		state.setStopDigits(stopDigits.getValue());
		state.setMaxSilence(maxSil.getValue().intValue());
		state.setMaxTime(maxRec.getValue().intValue());
		state.setPreRecordBeep(beep.getValue());
		state.setAppendAudio(append.getValue());
		
		msg.commit();		
	}

	@Override
	public boolean isValid() {
		return validate(tabPanel, form, msg);
	}

}
