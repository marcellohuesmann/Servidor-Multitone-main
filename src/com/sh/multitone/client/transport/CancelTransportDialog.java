package com.sh.multitone.client.transport;

import java.util.ArrayList;
import java.util.List;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.google.gwt.event.dom.client.ChangeEvent;
import com.google.gwt.event.dom.client.ChangeHandler;
import com.google.gwt.event.dom.client.ClickEvent;
import com.google.gwt.event.dom.client.ClickHandler;
import com.google.gwt.event.dom.client.KeyPressEvent;
import com.google.gwt.event.dom.client.KeyPressHandler;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.google.gwt.user.client.ui.FlexTable;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.Label;
import com.google.gwt.user.client.ui.PasswordTextBox;
import com.google.gwt.user.client.ui.RadioButton;
import com.google.gwt.user.client.ui.TextArea;
import com.google.gwt.user.client.ui.VerticalPanel;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.KeyValueModel;

public class CancelTransportDialog extends Dialog {
	private TextArea area;
	private List<RadioButton> options = new ArrayList<RadioButton>();
	private PasswordTextBox txtPwd;
	private String reason;
	
	public CancelTransportDialog(final BaseModel model, List<KeyValueModel> cancelReasons) {
		addStyleName("dialog-cancel");
		setHeadingHtml("Aviso de cancelamento");
		setButtons(Dialog.OKCANCEL);
		setButtonAlign(HorizontalAlignment.CENTER);
		setModal(true);
		setAutoWidth(true);
		setAutoHeight(true);
		setDeferHeight(true);
		
		FlexTable header = new FlexTable();
		header.setStyleName("cancel-header");
		header.setHTML(0, 0, "<b>Atendimento:</b>");
		header.setHTML(0, 1, (String) model.get("patient_id"));
		header.setHTML(1, 0, "<b>Paciente:</b>");
		header.setHTML(1, 1, (String) model.get("patient_name"));
		header.setHTML(2, 0, "<b>Origem:</b>");
		header.setHTML(2, 1, (String) model.get("bed0"));
		header.setHTML(3, 0, "<b>Destino:</b>");
		header.setHTML(3, 1, (String) model.get("bed1"));
		
		final VerticalPanel panel = new VerticalPanel();
		panel.setStyleName("cancel-reason");
		panel.add(new Label("Motivo do cancelamento"));
		
		final ClickHandler handler = new ClickHandler() {			
			@Override
			public void onClick(ClickEvent event) {
				if (event.getSource() == options.get(options.size() - 1)) {
					area.setEnabled(true);
				} else {
					area.setEnabled(false);
					area.setText("");
				}
				validate();
			}
		};
		
		for (KeyValueModel kv : cancelReasons) {
			RadioButton r = new RadioButton("reasons", kv.getValue());
			r.addClickHandler(handler);
			panel.add(r);
			options.add(r);
		}
		RadioButton r = new RadioButton("reasons", "Outro:");
		r.addClickHandler(handler);
		panel.add(r);
		options.add(r);
						
		ChangeHandler changeHandler = new ChangeHandler() {			
			@Override
			public void onChange(ChangeEvent event) {
				validate();
			}
		};
		area = new TextArea();
		area.removeStyleName("gwt-TextArea");
		area.getElement().getStyle().setProperty("margin", "0 auto");
		area.getElement().setAttribute("placeholder", "Descreva");
		area.getElement().setAttribute("maxlength", "255");
		area.addChangeHandler(changeHandler);
		area.setVisibleLines(3);
				
		FlowPanel oc = new FlowPanel();
		oc.setStyleName("outer-center");
		FlowPanel ic = new FlowPanel();
		ic.setStyleName("inner-center");		
		FlowPanel pwd = new FlowPanel();
		pwd.setStyleName("cancel-pwd");
		pwd.add(new Label("Senha:"));		
		txtPwd = new PasswordTextBox();
		txtPwd.addChangeHandler(changeHandler);
		pwd.add(txtPwd);
		oc.add(ic);
		ic.add(pwd);
		
		add(header);
		add(panel);
		add(area);
		add(oc);
				
		SelectionListener<ButtonEvent> listener = new SelectionListener<ButtonEvent>() {
			
			@Override
			public void componentSelected(final ButtonEvent ce) {
				if (ce.getButton().equals(getButtonById(Dialog.CANCEL))) {
					hide();
					return;
				}
				ce.getButton().setEnabled(false);
				Multitone.svc.cancelTransport((Integer) model.get("id_event"), reason, Tools.md5(txtPwd.getValue()), new AsyncCallback<Void>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Cancelar evento", caught);
						ce.getButton().setEnabled(true);
					}

					@Override
					public void onSuccess(Void result) {
						hide();
					}
				});
			}
		};
		
		KeyPressHandler keyPressHandler = new KeyPressHandler() {			
			@Override
			public void onKeyPress(KeyPressEvent event) {
				validate();
			}
		};
		
		area.addKeyPressHandler(keyPressHandler);
		txtPwd.addKeyPressHandler(keyPressHandler);		
		area.setEnabled(false);
		getButtonById(Dialog.OK).setEnabled(false);
		getButtonById(Dialog.OK).addSelectionListener(listener);
		getButtonById(Dialog.CANCEL).addSelectionListener(listener);		
	}
	
	private void validate() {
		boolean valid = false;
		String reason = null;
		while (true) {
			for (RadioButton r : options) {
				if (r.getValue()) {
					if (r == options.get(options.size() - 1)) {
						if (!area.getText().trim().isEmpty()) {
							valid = true;
							reason = area.getText().trim();
						}
					} else {
						valid = true;
						reason = r.getText();
					}
					break;
				}
			}
			if (valid == false)
				break;
			
			if (txtPwd.getText().isEmpty()) {
				valid = false;
				break;
			}
			
			valid = true;
			break;
		}
		this.reason = valid ? reason : null; 
		getButtonById(Dialog.OK).setEnabled(valid);		
	}
}
