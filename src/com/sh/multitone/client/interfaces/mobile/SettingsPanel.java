package com.sh.multitone.client.interfaces.mobile;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.binding.FormBinding;
import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.form.FieldSet;
import com.extjs.gxt.ui.client.widget.form.FormPanel;
import com.extjs.gxt.ui.client.widget.form.TextField;
import com.extjs.gxt.ui.client.widget.layout.FormData;
import com.extjs.gxt.ui.client.widget.layout.FormLayout;
import com.extjs.gxt.ui.client.widget.toolbar.ToolBar;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.CodeDialog;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;

public class SettingsPanel extends ContentPanel {
	private BaseModel settings;

	public SettingsPanel() {
		setHeaderVisible(false);
		
		final FormPanel form = new FormPanel();
		form.setBorders(false);
		form.setBodyBorder(false);
		form.setHeaderVisible(false);
		
		FieldSet fset = createFieldSet(form);
		fset.setHeadingHtml("Autenticação");
		TextField<String> authentication = Tools.createTextField("mobile.password", "Autenticação", false, true);
		fset.add(authentication, new FormData(120,-1));
		form.add(fset);

		fset = createFieldSet(form);
		fset.setHeadingHtml("Scripts");		
		fset.add(createScriptButton("Login", "mobile.script.login"));			
		fset.add(createScriptButton("Pausa", "mobile.script.pause"));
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
				SettingsPanel.this.settings = settings;
				binding.autoBind();
				binding.bind(settings);
				form.isValid();		
			}
		});
	}

	private Button createScriptButton(final String label, final String key) {
		Button scriptButton = new Button(label, new SelectionListener<ButtonEvent>() {			
			@Override
			public void componentSelected(ButtonEvent ce) {
				final CodeDialog d = new CodeDialog(label, (String) settings.get(key));
				d.getButtonById(Dialog.OK).addSelectionListener(new SelectionListener<ButtonEvent>() {					
					@Override
					public void componentSelected(ButtonEvent ce) {
						settings.set(key, d.getValue());
					}
				});
				d.show();			
			}
		});
		return scriptButton;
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