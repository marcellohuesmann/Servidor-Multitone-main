package com.sh.multitone.client;

import com.extjs.gxt.ui.client.widget.Html;
import com.google.gwt.user.client.DOM;
import com.google.gwt.user.client.Timer;
import com.google.gwt.user.client.Window;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.google.gwt.user.client.ui.Button;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.FormPanel;
import com.google.gwt.user.client.ui.FormPanel.SubmitEvent;
import com.google.gwt.user.client.ui.FormPanel.SubmitHandler;
import com.google.gwt.user.client.ui.HTML;
import com.google.gwt.user.client.ui.HTMLPanel;
import com.google.gwt.user.client.ui.Image;
import com.google.gwt.user.client.ui.PasswordTextBox;
import com.google.gwt.user.client.ui.SubmitButton;
import com.google.gwt.user.client.ui.TextBox;
import com.sh.multitone.shared.User;

public class LoginPanel extends FlowPanel {

	private static final PasswordTextBox txtSenha = PasswordTextBox.wrap(DOM.getElementById("login_password"));
	private static final TextBox txtEmail = TextBox.wrap(DOM.getElementById("login_username"));
	private static final Button btnSubmit = SubmitButton.wrap(DOM.getElementById("login_submit"));
	private HTML msg;
	private Timer tmr;
	private static LoginPanel instance = null;
	public static LoginPanel getInstance() {
		if (instance == null)
			instance = new LoginPanel();
		return instance;
	}
	private LoginPanel() {
		setStyleName("loginOuter");				
		FlowPanel p = new FlowPanel();
		p.setStyleName("login");
		add(p);
		
		p.add(new Image("logo/" + Multitone.getLogo()));
		
		Html title = new Html(Multitone.getWindowTitle());
		title.setStyleName("title");
		p.add(title);

		HTMLPanel loginBox = new HTMLPanel(
				"<ul>" + 
				"<li>" + 
				"<label>Usuário:</label>" + 
				"<div id=\"campoEmail\"></div>" + 
				"</li>" + 
				"<li>" + 
				"<label>Senha:</label>" + 
				"<div id=\"campoSenha\"></div>" + 
				"</li>" + 
				"<li>" + 
				"<div class=\"guardaBotoesForm\">" + 
				"<div id=\"msgErro\"></div>" +
				"<div id=\"btnSubmit\"></div>" +
				"</div>" + 
				"</li>" + 
				"</ul>");
		loginBox.setStyleName("loginBox");
		final FormPanel form = new FormPanel();
		form.add(loginBox);
		p.add(form);
		
		msg = new HTML();
		msg.setStyleName("mensagem");
		loginBox.add(msg, "msgErro");
		
		txtEmail.setMaxLength(100);
		txtEmail.setStyleName("inputTexto");
		loginBox.add(txtEmail, "campoEmail");
		
		txtSenha.setMaxLength(100);
		txtSenha.setStyleName("inputTexto");
		loginBox.add(txtSenha, "campoSenha");

		btnSubmit.setStyleName("login-button");
		btnSubmit.setText("Entrar");
		loginBox.add(btnSubmit, "btnSubmit");
		
		// uses form's submit handler
		form.addSubmitHandler(new SubmitHandler() {				
			@Override
			public void onSubmit(SubmitEvent event) {
				login();
				event.cancel();
			}
		});
		
		tmr = new Timer() {						
			@Override
			public void run() {
				msg.setText("");
			}
		};
		
		Timer fix = new Timer() {
			
			@Override
			public void run() {
				txtEmail.setFocus(true);
			}
		};
		fix.schedule(200);
	}

	private void login() {
	
		if (!btnSubmit.isEnabled())
			return;

		btnSubmit.setEnabled(false);
		
		msg.setText("");
		tmr.cancel();
		
		String email = txtEmail.getText();
		String md5Pwd = Tools.md5(txtSenha.getText());
		Multitone.svc.login(email, md5Pwd, new AsyncCallback<User>() {
			
			@Override
			public void onSuccess(User result) {
				if (result != null) {
					txtEmail.setText("");
					txtSenha.setText("");
					Window.Location.reload();
				}
				else {
					showError("Usuário inexistente ou senha incorreta");
				}
				btnSubmit.setEnabled(true);
			}

			@Override
			public void onFailure(Throwable caught) {
				showError(Tools.handleExceptionSilent("Login", caught));
				btnSubmit.setEnabled(true);
			}
		});					
	}

	private void showError(String message) {
		if (message == null)
			return;
		msg.setText(message);
		tmr.schedule(5000);		
	}
	public void setEmail(String email) {
		txtEmail.setText(email);
		txtSenha.setFocus(true);
	}
	
}