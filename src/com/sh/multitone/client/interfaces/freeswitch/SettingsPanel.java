package com.sh.multitone.client.interfaces.freeswitch;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.binding.FormBinding;
import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.form.CheckBox;
import com.extjs.gxt.ui.client.widget.form.ComboBox;
import com.extjs.gxt.ui.client.widget.form.FormPanel;
import com.extjs.gxt.ui.client.widget.form.SpinnerField;
import com.extjs.gxt.ui.client.widget.form.TextField;
import com.extjs.gxt.ui.client.widget.toolbar.ToolBar;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.KeyValueModel;

public class SettingsPanel extends ContentPanel {
	public SettingsPanel() {
		setHeaderVisible(false);
		
		final FormPanel form = new FormPanel();
		form.setLabelWidth(200);
		form.setFieldWidth(350);
		form.setBorders(false);
		form.setBodyBorder(false);
		form.setHeaderVisible(false);
		add(form);

		CheckBox chkEnabled = new CheckBox();
		chkEnabled.setFieldLabel("Habilitar ESL");
		chkEnabled.setName("freeswitch.esl");	
		chkEnabled.addStyleName("check-left");
		TextField<String> txtPath = Tools.createTextField("freeswitch.path", "Caminho", false, false);
		TextField<String> txtHost = Tools.createTextField("freeswitch.host", "Servidor", false, false);
		SpinnerField spnPort = Tools.createSpinnerField("freeswitch.port", "Porta", 1, 65535, false);
		TextField<String> txtPwd = Tools.createTextField("freeswitch.pwd", "Senha", false, true);
		SpinnerField spnTimeout = Tools.createSpinnerField("freeswitch.timeout", "Timeout", 1, 10, false);
		TextField<String> txtRaulandMscIp = Tools.createTextField("freeswitch.rauland.ip", "Endereço Rauland MSC", false, false);
		final TextField<String> txtDialplanRrt = Tools.createRegExpTextField("freeswitch.rrt.diaplan", "Expressão regular TRR", false);
		final ListStore<KeyValueModel> storeApps = new ListStore<KeyValueModel>();
		final ComboBox<KeyValueModel> cboApps = Tools.createComboBox("Aplicação TRR", null, false, storeApps);
		
		form.add(chkEnabled);
		form.add(txtPath);
		form.add(txtHost);
		form.add(spnPort);
		form.add(txtPwd);
		form.add(spnTimeout);
		form.add(txtRaulandMscIp);
		form.add(txtDialplanRrt);
		form.add(cboApps);
		
		final FormBinding binding = new FormBinding(form);		
		Button btnSave = new Button("Salvar configurações", new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(final ButtonEvent ce) {
				if (!form.isValid()) {
					return;
				}
				binding.getModel().set("freeswitch.rrt.app", cboApps.getValue().getKey());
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
		
		Multitone.svc.getSetupData(Arrays.asList("vp_apps"), new AsyncCallback<Map<String,List<? extends BaseModel>>>() {
			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Falha ao obter configurações", caught);
			}
			
			@SuppressWarnings("unchecked")
			@Override
			public void onSuccess(Map<String, List<? extends BaseModel>> result) {
				storeApps.add((List<? extends KeyValueModel>) result.get("vp_apps"));
				Multitone.svc.getSettings(new AsyncCallback<BaseModel>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Falha ao obter configurações", caught);
					}

					@Override
					public void onSuccess(BaseModel settings) {
						binding.autoBind();
						binding.bind(settings);
						cboApps.setValue(storeApps.findModel("id", (Integer) settings.get("freeswitch.rrt.app")));
						form.isValid();		
					}
				});
			}			
		});		
	}		
}