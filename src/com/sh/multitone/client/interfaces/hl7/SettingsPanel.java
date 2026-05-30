package com.sh.multitone.client.interfaces.hl7;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.binding.FormBinding;
import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.form.CheckBox;
import com.extjs.gxt.ui.client.widget.form.FieldSet;
import com.extjs.gxt.ui.client.widget.form.FormPanel;
import com.extjs.gxt.ui.client.widget.form.SpinnerField;
import com.extjs.gxt.ui.client.widget.form.TextField;
import com.extjs.gxt.ui.client.widget.layout.FormData;
import com.extjs.gxt.ui.client.widget.layout.FormLayout;
import com.extjs.gxt.ui.client.widget.toolbar.ToolBar;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;

public class SettingsPanel extends ContentPanel {
	public SettingsPanel() {
		setHeaderVisible(false);
		
		final FormPanel form = new FormPanel();
		form.setLabelWidth(200);
		form.setFieldWidth(350);
		form.setBorders(false);
		form.setBodyBorder(false);
		form.setHeaderVisible(false);
		
		FieldSet fset = createFieldSet(form);
		fset.setHeadingHtml("Servidor");
		SpinnerField spnPort = Tools.createSpinnerField("hl7.serverPort", "Porta TCP/IP", 1, 65535, false);
		fset.add(spnPort, new FormData(60,-1));
		CheckBox adtEnable = Tools.createCheckBox("hl7.adt.enabled", "Habilitar ADT");
		fset.add(adtEnable, new FormData(60,-1));
		TextField<String> roomId = Tools.createTextField("hl7.adt.roomId", "ID Leito", false, false);
		fset.add(roomId, new FormData(60,-1));
		TextField<String> roomName = Tools.createTextField("hl7.adt.roomName", "Rótulo Leito", false, false);
		fset.add(roomName, new FormData(60,-1));		
		form.add(fset);

		fset = createFieldSet(form);
		fset.setHeadingHtml("Cliente");
		CheckBox forwardEnable = Tools.createCheckBox("hl7.forward.enabled", "Encaminhar eventos");
		fset.add(forwardEnable);
		TextField<String> forwardServerName = Tools.createTextField("hl7.forward.serverName", "Nome do servidor", false, false);				
		fset.add(forwardServerName, new FormData(200,-1));
		SpinnerField spnForwardServerPort = Tools.createSpinnerField("hl7.forward.serverPort", "Porta TCP/IP", 1, 65535, false);
		fset.add(spnForwardServerPort, new FormData(60,-1));
		CheckBox forwardTls = Tools.createCheckBox("hl7.forward.useTls", "Habilitar TLS");
		fset.add(forwardTls);
		TextField<String> forwardFacility = Tools.createTextField("hl7.forward.facility", "Instalação", false, false);				
		fset.add(forwardFacility, new FormData(100,-1));
		SpinnerField spnAckTimeout= Tools.createSpinnerField("hl7.forward.ackTimeoutMs", "ACK timeout (ms)", 0, 30000, false);
		fset.add(spnAckTimeout, new FormData(60,-1));
		form.add(fset);
				
		final FormBinding binding = new FormBinding(form);
		Button btnSave = new Button("Salvar configurações", new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(final ButtonEvent ce) {
				if (!form.isValid()) {
					return;
				}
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
		
		Multitone.svc.getSettings(new AsyncCallback<BaseModel>() {
			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Falha ao obter configurações", caught);
			}

			@Override
			public void onSuccess(BaseModel settings) {
				binding.autoBind();
				binding.bind(settings);
				form.isValid();		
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