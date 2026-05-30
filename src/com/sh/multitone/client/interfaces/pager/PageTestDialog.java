package com.sh.multitone.client.interfaces.pager;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.MessageBox;
import com.extjs.gxt.ui.client.widget.form.FormPanel;
import com.extjs.gxt.ui.client.widget.form.TextField;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;

public class PageTestDialog extends Dialog {
	public PageTestDialog() {
		final TextField<String> txtPager = new TextField<String>();
		txtPager.setFieldLabel("Pager");
		txtPager.setAllowBlank(false);
		
		final TextField<String> txtMessage = new TextField<String>();
		txtMessage.setFieldLabel("Mensagem");
		txtMessage.setAllowBlank(false);
		
		final FormPanel form = new FormPanel();
		form.setFieldWidth(200);
		form.setLabelWidth(80);
		form.setHeaderVisible(false);
		form.add(txtPager);
		form.add(txtMessage);
		
		add(form);
		
		SelectionListener<ButtonEvent> listener = new SelectionListener<ButtonEvent>() {
			
			@Override
			public void componentSelected(final ButtonEvent ce) {
				if (ce.getButton().equals(getButtonById(Dialog.OK))) {
					if (!form.isValid())
						return;
					
					ce.getButton().setEnabled(false);
					Multitone.svc.tapTest(txtPager.getValue(), txtMessage.getValue(), new AsyncCallback<Void>() {
						
						@Override
						public void onSuccess(Void result) {
							MessageBox.info("Teste de transmissão TAP", "Sucesso", null);
							ce.getButton().setEnabled(true);
						}
						
						@Override
						public void onFailure(Throwable caught) {
							Tools.handleException("Teste TAP", caught);
							ce.getButton().setEnabled(true);
						}
					});
				} else {
					hide();
				}				
			}
		};
		setHeadingHtml("Teste de transmissão TAP");
		setModal(true);
		setButtonAlign(HorizontalAlignment.CENTER);
		setButtons(Dialog.OKCANCEL);
		setHideOnButtonClick(false);
		setAutoWidth(true);
		setAutoHeight(true);
		getButtonById(Dialog.OK).addSelectionListener(listener);
		getButtonById(Dialog.CANCEL).addSelectionListener(listener);
	}
}
