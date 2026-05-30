package com.sh.multitone.client.surgery;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.form.FormPanel;
import com.extjs.gxt.ui.client.widget.form.NumberField;
import com.extjs.gxt.ui.client.widget.form.TextField;
import com.extjs.gxt.ui.client.widget.layout.FormData;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.Surgery;
import com.sh.multitone.shared.SurgeryMap;

public class TestSurgeryDialog extends Dialog {
	private Surgery newSurgery;
	
	public TestSurgeryDialog(final SurgeryMap map) {
		setHeadingHtml("Adicionar cirurgia teste");
		setAutoWidth(true);
		setModal(true);
		setButtonAlign(HorizontalAlignment.CENTER);
		setButtons(Dialog.OKCANCEL);
		setHideOnButtonClick(false);
		
		final NumberField mvId = Tools.createNumericField(null, "Aviso", false, 1, 999999);
		final TextField<String> patient = Tools.createTextField(null, "Paciente", false, false);
		final TextField<String> surgery = Tools.createTextField(null, "Cirurgia", false, false);
		final TextField<String> surgeon = Tools.createTextField(null, "Cirurgião", false, false);
		final FormPanel form = new FormPanel();
//		form.setFieldWidth(180);
		form.setHeaderVisible(false);
		form.add(mvId, new FormData(80,-1));
		form.add(patient);
		form.add(surgery);
		form.add(surgeon);
		
		SelectionListener<ButtonEvent> listener = new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(final ButtonEvent ce) {
				if (ce.getButton() == getButtonById(Dialog.CANCEL)) {
					hide();
					return;
				}
				
				if (!form.isValid()) return;
				
				ce.getButton().setEnabled(false);
				
				Surgery s = new Surgery();
				s.setMvId(mvId.getValue().intValue());
				s.setPatient(patient.getValue());
				s.setSurgery(surgery.getValue());
				s.setSurgeon(surgeon.getValue());
				Multitone.svc.addTestSurgery(map, s, new AsyncCallback<Surgery>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Falha ao adicionar cirurgia teste", caught);
						ce.getButton().setEnabled(true);
					}

					@Override
					public void onSuccess(Surgery result) {
						newSurgery = result;
						hide();
					}
				});
			}
		};
		
		getButtonById(Dialog.OK).addSelectionListener(listener);
		getButtonById(Dialog.CANCEL).addSelectionListener(listener);
		
		add(form);
	}
	
	public Surgery getSurgery() { return newSurgery; }
	
}
