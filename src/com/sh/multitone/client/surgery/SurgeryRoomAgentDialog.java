package com.sh.multitone.client.surgery;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.form.ComboBox;
import com.extjs.gxt.ui.client.widget.form.FormPanel;
import com.extjs.gxt.ui.client.widget.form.FormPanel.LabelAlign;
import com.extjs.gxt.ui.client.widget.layout.FormData;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.KeyValueModel;
import com.sh.multitone.shared.SurgeryMap;
import com.sh.multitone.shared.SurgeryRoomInfo;

public class SurgeryRoomAgentDialog extends Dialog {
	private KeyValueModel selection = null;
	
	public SurgeryRoomAgentDialog(final SurgeryMap map, final int roomId, final boolean nr) {
		final SurgeryRoomInfo sri = map.getRoomInfo().get(roomId);
		
		setHeadingHtml((nr?"Enfermeiro responsável":"Técnico de sala") + " - " + sri.getRoom().getValue());
		setModal(true);
		setButtons(Dialog.OKCANCEL);
		setHideOnButtonClick(false);
		
		final ListStore<KeyValueModel> store = new ListStore<KeyValueModel>();
		final ComboBox<KeyValueModel> cbo = Tools.createComboBox("Definir novo agente", null, false, store);
		cbo.setEditable(true);
		final FormPanel form = new FormPanel();
		form.setHeaderVisible(false);
		form.setBodyBorder(false);
		form.setLabelAlign(LabelAlign.TOP);
		form.add(cbo, new FormData("100%"));
		add(form);
		
		SelectionListener<ButtonEvent> listener = new SelectionListener<ButtonEvent>() {			
			@Override
			public void componentSelected(ButtonEvent ce) {
				if (ce.getSource() == getButtonById(Dialog.CANCEL)) {
					hide();
					return;
				}
				if (!form.isValid()) return;
				Integer agentId = cbo.getValue() == null ? null : cbo.getValue().getKey();
				Multitone.svc.updateSurgeryRoomAgent(map.getId(), sri.getRoom().getKey(), nr, agentId, new AsyncCallback<Void>() {

					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Falha ao atualizar agente", caught);
					}

					@Override
					public void onSuccess(Void result) {
						selection = cbo.getValue(); 
						hide();
					}
				});
			}
		};
		
		getButtonById(Dialog.OK).addSelectionListener(listener);
		getButtonById(Dialog.CANCEL).addSelectionListener(listener);
		
		final String setupData = (nr?"nr":"nt")+"_staff_members";
		Multitone.svc.getSetupData(Arrays.asList(setupData), new AsyncCallback<Map<String,List<? extends BaseModel>>>() {
			@SuppressWarnings("unchecked")
			@Override
			public void onSuccess(Map<String, List<? extends BaseModel>> result) {
				store.add((List<? extends KeyValueModel>) result.get(setupData));
				store.insert(new KeyValueModel(null, "[Sem associação de agente]"), 0);
				if (nr) {
					cbo.setValue(store.findModel("id", sri.getNr() == null ? null : sri.getNr().getKey()));
				} else if (!nr) {
					cbo.setValue(store.findModel("id", sri.getNt() == null ? null : sri.getNt().getKey()));
				}
				form.isValid();
			}

			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Eventos: dados de configuração", caught);
			}
		});		
	}
	
	public KeyValueModel getSelection() { return selection; }
}
