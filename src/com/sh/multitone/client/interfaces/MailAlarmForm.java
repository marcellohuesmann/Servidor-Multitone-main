package com.sh.multitone.client.interfaces;

import com.extjs.gxt.ui.client.Style.Scroll;
import com.extjs.gxt.ui.client.binding.FormBinding;
import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.event.BaseEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.FieldSetEvent;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.Html;
import com.extjs.gxt.ui.client.widget.form.FieldSet;
import com.extjs.gxt.ui.client.widget.form.FormPanel;
import com.extjs.gxt.ui.client.widget.form.FormPanel.LabelAlign;
import com.extjs.gxt.ui.client.widget.form.SpinnerField;
import com.extjs.gxt.ui.client.widget.form.TextArea;
import com.extjs.gxt.ui.client.widget.form.TextField;
import com.extjs.gxt.ui.client.widget.layout.FormData;
import com.extjs.gxt.ui.client.widget.layout.FormLayout;
import com.sh.multitone.client.Tools;

public class MailAlarmForm extends ContentPanel {
	private BaseModel settings;
	private String title, settingsPrefix;
	private boolean isConnection;
	
	private FormPanel form;

	FieldSet fieldSet;
	private TextField<String> txtTo, txtCc, txtBcc, txtSubject, txtSubjectRestore;
	private TextArea txtText, txtTextRestore;
	private SpinnerField spnRetries, spnRepeat;	
	
	public MailAlarmForm(BaseModel settings, String settingsPrefix, String title, String vars, boolean isConnection, boolean isRestorable) {
		
		this.settings = settings;		
		if (settingsPrefix == null) {
			settingsPrefix = "";
		} else {
			settingsPrefix += ".";
		}
		this.settingsPrefix = settingsPrefix;
		this.title = title;
		this.isConnection = isConnection;

		if (isConnection) {
			spnRetries = Tools.createSpinnerField(settingsPrefix + "retries", "Mínimo de erros de conexão para emitir alarme", 1, 15, false);
			spnRepeat = Tools.createSpinnerField(settingsPrefix + "repeat", "Repetição de alarme não normalizado (horas)", 0, 24, false);
			spnRetries.setWidth(40);
			spnRepeat.setWidth(40);
		}

		txtTo = Tools.createTextField(settingsPrefix + "to", "Para (delimitar endereços com vírgula)", false, false);
		txtCc = Tools.createTextField(settingsPrefix + "cc", "Com cópia", true, false);
		txtBcc = Tools.createTextField(settingsPrefix + "bcc", "Cópia oculta", true, false);
		txtSubject = Tools.createTextField(settingsPrefix + "subject", isRestorable ? "Assunto (alarme)" : "Assunto", false, false);		
		txtText = Tools.createTextArea(settingsPrefix + "text", isRestorable ? "HTML (alarme)" : "HTML", false);
		txtText.setHeight(50);
		
		if (isRestorable) {
			txtSubjectRestore = Tools.createTextField(settingsPrefix + "subject_restore", "Assunto (normalização)", true, false);
			txtTextRestore = Tools.createTextArea(settingsPrefix + "text_restore", "HTML (normalização)", false);
			txtTextRestore.setHeight(50);
		} 		

		fieldSet = new FieldSet();
		fieldSet.setHeadingHtml("Habilitar envio de email");
		fieldSet.setCheckboxToggle(true);
		fieldSet.add(txtTo, new FormData("100%"));		
		fieldSet.add(txtCc, new FormData("100%"));				
		fieldSet.add(txtBcc, new FormData("100%"));				
		fieldSet.add(txtSubject, new FormData("100%"));
		fieldSet.add(txtText, new FormData("100%"));
		if (isRestorable) {
			fieldSet.add(txtSubjectRestore, new FormData("100%"));
			fieldSet.add(txtTextRestore, new FormData("100%"));
		} 		
		fieldSet.add(new Html("Variáveis: <span class=\"code\">" + vars + "</span>"));
		
		FormLayout layout = new FormLayout(LabelAlign.TOP);
		fieldSet.setLayout(layout);		

		Listener<FieldSetEvent> listener = new Listener<FieldSetEvent>() {
			@Override
			public void handleEvent(FieldSetEvent be) {
				TextField<?>[] list = {txtTo, txtSubject, txtText, txtSubjectRestore, txtTextRestore};
				for (TextField<?> f : list) {
					if ( f == null ) continue;
					f.clearInvalid();
					f.setAllowBlank(!fieldSet.isExpanded());
				}
				form.isValid();
				MailAlarmForm.this.settings.set(MailAlarmForm.this.settingsPrefix + "enabled", fieldSet.isExpanded());
			}			
		};
		
		fieldSet.addListener(Events.Collapse, listener);
		fieldSet.addListener(Events.Expand, listener);
		
		buildContentPanel();
		
	}
	
		
	public void buildContentPanel() {
		setScrollMode(Scroll.AUTO);
		setBodyBorder(false);
		setBorders(false);
		
		if (title == null) {
			setHeaderVisible(false);
		} else { 
			setHeadingText(title);
		}
		form = new FormPanel();		
		form.setHeaderVisible(false);
		form.setBorders(false);
		form.setBodyBorder(false);
		form.setLabelWidth(300);
		form.setFieldWidth(50);
		
		if (isConnection) {
			form.add(spnRetries);			
			form.add(spnRepeat);
		}

		form.add(fieldSet);

		add(form);
		
		addListener(Events.Expand, new Listener<BaseEvent>() {
			@Override
			public void handleEvent(BaseEvent be) {
				layout(true);
			}
		});
		
		bind();
	}

	private void bind() {
		FormBinding binding = new FormBinding(form);
		
		binding.bind(settings);
		binding.autoBind();
		
		Boolean enabled = settings.get(settingsPrefix + "enabled");
		if (enabled != null && enabled) {
			fieldSet.expand();
		} else {
			fieldSet.collapse();
		}

		form.isValid();		
	}
	
	public boolean isValid() {
		return form == null ? true : (form.isRendered() ? form.isValid() : true);
	}

}