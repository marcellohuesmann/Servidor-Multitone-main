package com.sh.multitone.client.surgery;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.FieldEvent;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.MessageBoxEvent;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.MessageBox;
import com.extjs.gxt.ui.client.widget.form.FormPanel;
import com.extjs.gxt.ui.client.widget.form.FormPanel.LabelAlign;
import com.extjs.gxt.ui.client.widget.form.Radio;
import com.extjs.gxt.ui.client.widget.form.RadioGroup;
import com.extjs.gxt.ui.client.widget.form.TextArea;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.Surgery;

public class RemoveSurgeryDialog extends Dialog {
	private boolean removed;
	public RemoveSurgeryDialog(final Surgery surgery) {
		setHeadingHtml("Remover cirurgia");
		setButtons(Dialog.OKCANCEL);
		setHideOnButtonClick(false);
		setModal(true);
		setAutoHeight(true);
		setAutoWidth(true);
		setButtonAlign(HorizontalAlignment.CENTER);
		
		final Radio cancel = new Radio();
		cancel.setBoxLabel("Cancelamento");
		final Radio transfer = new Radio();
		transfer.setBoxLabel("Transferência");		
		final RadioGroup removeReason = new RadioGroup();
		removeReason.setFieldLabel("Motivo");
		removeReason.add(cancel);
		removeReason.add(transfer);
		removeReason.addListener(Events.Change, new Listener<FieldEvent>() {
			@Override
			public void handleEvent(FieldEvent be) {
				getButtonById(Dialog.OK).setEnabled(removeReason.getValue() != null);
			}			
		});
		
		final TextArea remarks = Tools.createTextArea(null, "Observações", true);
		
		final FormPanel form = new FormPanel();
		form.setLabelAlign(LabelAlign.TOP);
		form.setHeaderVisible(false);
		form.setLabelWidth(80);
		form.add(removeReason);
		form.add(remarks);
		
		add(form);
		
		SelectionListener<ButtonEvent> listener = new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(ButtonEvent ce) {
				if (getButtonById(Dialog.OK) != ce.getButton()) {
					hide();
					return;
				}
				if (!form.isValid()) return;
				
				MessageBox.confirm("Remover cirurgia", "Confirma a remoção da cirurgia " + surgery.getMvId() + "?", new Listener<MessageBoxEvent>() {					
					@Override
					public void handleEvent(MessageBoxEvent be) {
						if (!be.getButtonClicked().getItemId().equals(Dialog.YES)) return;
						Multitone.svc.removeSurgery(surgery, cancel.getValue(), remarks.getValue(), new AsyncCallback<Void>() {
							@Override
							public void onFailure(Throwable caught) {
								Tools.handleException("Falha ao remover a cirurgia", caught);
							}
							@Override
							public void onSuccess(Void result) {
								removed = true;
								RemoveSurgeryDialog.this.hide();
							}
						});
					}
				});
			}
		};
		
		getButtonById(Dialog.OK).setEnabled(false);
		getButtonById(Dialog.OK).addSelectionListener(listener);
		getButtonById(Dialog.CANCEL).addSelectionListener(listener);		
	}
	public boolean isRemoved() { return removed; }
}
