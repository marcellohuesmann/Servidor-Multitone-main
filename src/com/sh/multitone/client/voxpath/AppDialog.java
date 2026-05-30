package com.sh.multitone.client.voxpath;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.FieldEvent;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.widget.Composite;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.LayoutContainer;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.form.AdapterField;
import com.extjs.gxt.ui.client.widget.form.CheckBox;
import com.extjs.gxt.ui.client.widget.form.FormPanel;
import com.extjs.gxt.ui.client.widget.form.TextField;
import com.extjs.gxt.ui.client.widget.layout.HBoxLayout;
import com.extjs.gxt.ui.client.widget.layout.HBoxLayout.HBoxLayoutAlign;
import com.extjs.gxt.ui.client.widget.layout.HBoxLayoutData;
import com.google.gwt.user.client.Command;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.voxpath.App;

public class AppDialog extends Dialog {
	private TextField<String> txtName;
	private FileTextField txtFolder;
	private HangupScript script;

	private class HangupScript extends Composite {
		private CheckBox chkScript;
		private String script = "";
		
		public HangupScript(final App app) {
			chkScript = Tools.createCheckBox(null, "Script de encerramento");
			chkScript.setAutoValidate(true);
			chkScript.setReadOnly(VoxPathPanel.readOnly);
			chkScript.addStyleName("button-text-field");
			final Button btnScript = new Button("Editar");
			
			chkScript.addListener(Events.Change, new Listener<FieldEvent>() {
				@Override
				public void handleEvent(FieldEvent be) {
					btnScript.setEnabled(chkScript.getValue());
				}
			});
			chkScript.setValue(app.isHangupScriptEnabled());
			script = app.getHangupScript();
			
			btnScript.setEnabled(chkScript.getValue());
			btnScript.addSelectionListener(new SelectionListener<ButtonEvent>() {				
				@Override
				public void componentSelected(ButtonEvent ce) {
					final HangupScriptDialog d = new HangupScriptDialog(script);
					d.getButtonById(Dialog.OK).addSelectionListener(new SelectionListener<ButtonEvent>() {
						@Override
						public void componentSelected(ButtonEvent ce) {
							script = d.getValue();
						}
					});
					d.show();
				}
			});
			
			HBoxLayout layout = new HBoxLayout();
			layout.setAdjustForFlexRemainder(true);
			layout.setHBoxLayoutAlign(HBoxLayoutAlign.MIDDLE);
			LayoutContainer lc = new LayoutContainer(layout);
			HBoxLayoutData chkData = new HBoxLayoutData(0,2,0,0);			
			lc.add(chkScript, chkData);
			
			HBoxLayoutData buttonData = new HBoxLayoutData(0,0,0,0);
			buttonData.setFlex(1);
			lc.add(btnScript, buttonData);
			
			initComponent(lc);		
		}
		
		public void addListener(Listener<FieldEvent> listener) {
			chkScript.addListener(Events.Change, listener);
		}
		
		public boolean getValue() { return chkScript.getValue(); }
		public String getText() { return script; }
	}
	
	public AppDialog(final App app) {
		setHeadingHtml("Propriedades da aplicação");
		setButtonAlign(HorizontalAlignment.CENTER);
		setButtons(VoxPathPanel.readOnly ? "" : Dialog.OKCANCEL);
		setClosable(VoxPathPanel.readOnly);
		setModal(true);
		setHideOnButtonClick(true);
		setWidth(450);
		
		txtName = Tools.createTextField(null, "Nome da aplicação", false, false);
		txtName.setValue(app.getName());				

		txtFolder = new FileTextField(new Button("..."), true);
		txtFolder.setFieldLabel("Caminho das mensagens");
		txtFolder.setValue(app.getMessagePath());

		script = new HangupScript(app);
		final AdapterField af2 = new AdapterField(script);
		af2.setFieldLabel("Script de encerramento");		
		
		final FormPanel form = new FormPanel();
		form.setBorders(false);
		form.setHeaderVisible(false);
		form.setLabelWidth(160);
		form.setFieldWidth(250);
		form.add(txtName);
		form.add(txtFolder);
		form.add(af2);
		form.setReadOnly(VoxPathPanel.readOnly);
		
		final Command checkValid = new Command() {			
			@Override
			public void execute() {
				boolean valid = txtName.getValue() != null;
				if (!VoxPathPanel.readOnly) getButtonById(Dialog.OK).setEnabled(valid);
			}
		};

		Listener<FieldEvent> listener = new Listener<FieldEvent>() {			
			@Override
			public void handleEvent(FieldEvent be) {
				checkValid.execute();
			}
		};
		
		txtName.setAutoValidate(true);
		txtName.addListener(Events.Valid, listener);
		txtName.addListener(Events.Invalid, listener);
		txtFolder.addListener(Events.Valid, listener);
		txtFolder.addListener(Events.Invalid, listener);
		script.addListener(listener);
		
		add(form);
	}
	
	public String getAppName() { return txtName.getValue(); }
	public String getPath() { return txtFolder.getValue(); }
	public boolean isHangupScriptEnabled() { return script.getValue(); }
	public String getHangupScript() { return script.getText(); }
	
}
