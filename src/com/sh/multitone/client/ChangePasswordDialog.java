package com.sh.multitone.client;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.Label;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.form.FormPanel;
import com.extjs.gxt.ui.client.widget.form.TextField;
import com.google.gwt.user.client.Timer;
import com.google.gwt.user.client.rpc.AsyncCallback;

public class ChangePasswordDialog extends Dialog {
	private boolean changed = false;
	
	public ChangePasswordDialog() {
		setHeadingText("Alterar senha");
		setModal(true);
		FormPanel panel = new FormPanel();
		panel.setHeaderVisible(false);
		panel.setFieldWidth(170);
		final TextField<String> old = new TextField<String>();
		old.setFieldLabel("Senha atual");
		old.setPassword(true);
		old.setAllowBlank(false);
		panel.add(old);
		final TextField<String> newPwd = new TextField<String>();
		newPwd.setPassword(true);
		newPwd.setAllowBlank(false);
		newPwd.setFieldLabel("Nova senha");
		panel.add(newPwd);
		final TextField<String> newPwd2 = new TextField<String>();
		newPwd2.setPassword(true);
		newPwd2.setAllowBlank(false);
		newPwd2.setFieldLabel("Confirmação");		
		panel.add(newPwd2);
		final Label msg = new Label();
		msg.setStyleAttribute("color", "red");
		msg.setStyleAttribute("font-weight", "bold");
		panel.add(msg);

		final Timer tmr = new Timer() {			
			@Override
			public void run() {
				msg.setHtml("");
			}
		};
		
		add(panel);
		
		Button btnChange = new Button("Alterar", new SelectionListener<ButtonEvent>() {		
			@Override
			public void componentSelected(final ButtonEvent ce) {
				if (!old.isValid() || !newPwd.isValid() || !newPwd2.isValid())
					return;
				if (!newPwd.getValue().equals(newPwd2.getValue())) {
					msg.setHtml("Senha e confirmação não são iguais.");
					tmr.schedule(5000);
					return;
				}

				tmr.cancel();
				msg.setHtml("");
				
				ce.getButton().setEnabled(false);
				String md5Old = Tools.md5(old.getValue());
				String md5New = Tools.md5(newPwd.getValue());
				Multitone.svc.changePwd(md5Old, md5New, new AsyncCallback<Void>() {
					
					@Override
					public void onSuccess(Void result) {
						changed = true;
						hide(null);
					}
					
					@Override
					public void onFailure(Throwable caught) {
						String m = Tools.handleExceptionSilent("Alterar senha", caught);
						if (m != null) {
							msg.setHtml(m);
							tmr.schedule(5000);
						}
						ce.getButton().setEnabled(true);
					}
				});
			}
		});
		Button btnCancel = new Button("Cancelar", new SelectionListener<ButtonEvent>() {		
			@Override
			public void componentSelected(ButtonEvent ce) {
				hide(null);
			}
		});
		
		setButtonAlign(HorizontalAlignment.CENTER);
		setButtons("");
		addButton(btnChange);
		addButton(btnCancel);
	}
	
	public boolean getChanged() {
		return changed;
	}
	
}