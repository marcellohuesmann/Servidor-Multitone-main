package com.sh.multitone.client.interfaces.rfid;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.binding.FormBinding;
import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.data.ListLoadResult;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.form.CheckBox;
import com.extjs.gxt.ui.client.widget.form.ComboBox;
import com.extjs.gxt.ui.client.widget.form.FormPanel;
import com.extjs.gxt.ui.client.widget.form.SpinnerField;
import com.extjs.gxt.ui.client.widget.layout.FormData;
import com.extjs.gxt.ui.client.widget.toolbar.ToolBar;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.EventType;
import com.sh.multitone.shared.KeyValueModel;

public class SettingsPanel extends ContentPanel {
	public SettingsPanel() {
		setHeaderVisible(false);
		
		final FormPanel form = new FormPanel();
		form.setBorders(false);
		form.setBodyBorder(false);
		form.setHeaderVisible(false);
		form.setLabelWidth(350);
		form.setFieldWidth(50);
		add(form);
		
		SpinnerField spnDoubleReadInterval = Tools.createSpinnerField("readers.doubleReadInterval", "Tempo (s) para ignorar dupla leitura (0=desabilitado)", 0, 30, false);		
		SpinnerField spnMaxPresenceTimeout = Tools.createSpinnerField("readers.maxPresenceTime", "Tempo máximo (m) para evento de saída (0=desabilitado)", 0, 1440, false); 					
		CheckBox chkGenerate = Tools.createCheckBox("readers.generateRaulandEvent", "Gerar evento Rauland na entrada");
		CheckBox chkCancel = Tools.createCheckBox("readers.cancelRaulandEvent", "Finalizar evento Rauland na saída");
		SpinnerField spnCallTimeout = Tools.createSpinnerField("readers.callTimeout", "Tempo limite para completar chamada SIP (s)", 1, 10, false);
		final ListStore<KeyValueModel> storeEvents = new ListStore<KeyValueModel>();
		final ComboBox<KeyValueModel> cboEvents = Tools.createComboBox("Evento Rauland", null, true, storeEvents);
		cboEvents.setEmptyText("Nenhum");
		form.add(spnDoubleReadInterval);
		form.add(spnMaxPresenceTimeout);
		form.add(cboEvents, new FormData(100, -1));
		form.add(chkGenerate);
		form.add(chkCancel);
		form.add(spnCallTimeout);

		final FormBinding binding = new FormBinding(form);
		Button btnSave = new Button("Salvar configurações", new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(final ButtonEvent ce) {
				if (!form.isValid()) {
					return;
				}
				ce.getButton().setEnabled(false);
				binding.getModel().set("readers.eventTypeId", cboEvents.getValue() == null ? null : cboEvents.getValue().getKey());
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
		Multitone.svc.getEventTypes(null, new AsyncCallback<ListLoadResult<EventType>>() {
			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Falha ao obter configuraçoes", caught);
			}

			@Override
			public void onSuccess(ListLoadResult<EventType> result) {
				
				for (EventType e : result.getData()) {
					if (e.getR5kDtmf() != null && !e.getR5kDtmf().isEmpty()) {
						storeEvents.add(new KeyValueModel(e.getIdEventType(), e.getEventType()));
					}
				}
				
				Multitone.svc.getSettings(new AsyncCallback<BaseModel>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Falha ao obter configurações", caught);
					}

					@Override
					public void onSuccess(BaseModel settings) {
						binding.autoBind();
						binding.bind(settings);
						cboEvents.setValue(storeEvents.findModel("id", (Integer) settings.get("readers.eventTypeId")));
						form.isValid();		
					}
				});
				
			}
		});		
	}		
}