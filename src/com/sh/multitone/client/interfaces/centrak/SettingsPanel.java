package com.sh.multitone.client.interfaces.centrak;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.binding.FormBinding;
import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.form.FormPanel;
import com.extjs.gxt.ui.client.widget.form.SpinnerField;
import com.extjs.gxt.ui.client.widget.layout.FormData;
import com.extjs.gxt.ui.client.widget.toolbar.ToolBar;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;

public class SettingsPanel extends ContentPanel {
	public SettingsPanel() {
		setHeaderVisible(false);
		
		final FormPanel form = new FormPanel();
		form.setLabelWidth(80);
		form.setBorders(false);
		form.setBodyBorder(false);
		form.setHeaderVisible(false);
		add(form);

		SpinnerField spnPort = Tools.createSpinnerField("centrak.port", "Porta UDP", 1, 65535, false);
		form.add(spnPort, new FormData(60,-1));
				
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
}