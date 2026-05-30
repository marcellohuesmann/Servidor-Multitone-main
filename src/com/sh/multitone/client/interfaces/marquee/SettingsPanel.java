package com.sh.multitone.client.interfaces.marquee;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.binding.FormBinding;
import com.extjs.gxt.ui.client.binding.SimpleComboBoxFieldBinding;
import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.form.ComboBox;
import com.extjs.gxt.ui.client.widget.form.FormPanel;
import com.extjs.gxt.ui.client.widget.form.SimpleComboBox;
import com.extjs.gxt.ui.client.widget.form.TextField;
import com.extjs.gxt.ui.client.widget.layout.FormData;
import com.extjs.gxt.ui.client.widget.toolbar.ToolBar;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.KeyValueModel;
import com.sh.multitone.shared.MarqueeInterface;
import com.sh.multitone.shared.MarqueeInterface.MarqueeDisplays;

public class SettingsPanel extends ContentPanel {	
	public SettingsPanel() {
		setHeaderVisible(false);
				
		final TextField<Number> txtConnectTimeout = Tools.createNumericField("marquee.connect_timeout", "Tempo de máximo de conexão (s)", false, 1, 30);
		final TextField<Number> txtResponseTimeout = Tools.createNumericField("marquee.response_timeout", "Tempo máximo de resposta (s)", false, 1, 5);
		final TextField<Number> txtRefreshInterval = Tools.createNumericField("marquee.refresh_interval", "Tempo de atualização (s)", false, 0, 60);
		final SimpleComboBox<Integer> marqueeSpeeds = Tools.createIntegerComboBox("Velocidade", "marquee.speed", false);
		for (int i = 1; i <= MarqueeInterface.MARQUEE_SPEED_MAX; i++) marqueeSpeeds.add(i);
		final ListStore<KeyValueModel> store = new ListStore<KeyValueModel>();
		for (MarqueeDisplays md : MarqueeDisplays.values()) {
			store.add(new KeyValueModel(md.ordinal(), md.desc));
		}
		final ComboBox<KeyValueModel> firstTransition = Tools.createComboBox("1ª transição", null, false, store);
		final ComboBox<KeyValueModel> transition = Tools.createComboBox("Demais transições", null, false, store);
		final SimpleComboBox<Integer> marqueeDelays = Tools.createIntegerComboBox("Nº de pausas entre eventos", "marquee.delay", false);
		for (int i = 0; i <= 5; i++) marqueeDelays.add(i);
		
		final FormPanel form = new FormPanel();
		form.setBorders(false);
		form.setBodyBorder(false);
		form.setHeaderVisible(false);
		form.setLabelWidth(200);
		
		form.add(txtConnectTimeout, new FormData(50, -1));
		form.add(txtResponseTimeout, new FormData(50, -1));
		form.add(txtRefreshInterval, new FormData(50, -1));
		form.add(marqueeSpeeds, new FormData(50, -1));
		form.add(marqueeDelays, new FormData(50, -1));
		form.add(firstTransition, new FormData(100, -1));
		form.add(transition, new FormData(100, -1));
		

		final FormBinding binding = new FormBinding(form);

		Button btnSave = new Button("Salvar configurações", new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(final ButtonEvent ce) {
				if (!form.isValid()) {
					return;
				}
				
				binding.getModel().set("marquee.first_transition", MarqueeDisplays.values()[firstTransition.getValue().getKey()].name());
				binding.getModel().set("marquee.transition", MarqueeDisplays.values()[transition.getValue().getKey()].name());
								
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
				binding.addFieldBinding(new SimpleComboBoxFieldBinding(marqueeSpeeds, "marquee.speed"));
				binding.addFieldBinding(new SimpleComboBoxFieldBinding(marqueeDelays, "marquee.delay"));
				firstTransition.setValue(getTransition((String) settings.get("marquee.first_transition"), store));
				transition.setValue(getTransition((String) settings.get("marquee.transition"), store));
				form.isValid();		
			}
		});

	}

	private KeyValueModel getTransition(String name, ListStore<KeyValueModel> store) {
		try {
			MarqueeDisplays md = MarqueeDisplays.valueOf(name);
			return store.findModel("id", md.ordinal());
		} catch (Exception e) {
			return null;
		}
	}
}