package com.sh.multitone.client.interfaces.rauland.tap;

import java.util.ArrayList;
import java.util.List;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.form.CheckBox;
import com.extjs.gxt.ui.client.widget.form.FieldSet;
import com.extjs.gxt.ui.client.widget.form.FormPanel;
import com.extjs.gxt.ui.client.widget.form.TextField;
import com.extjs.gxt.ui.client.widget.layout.FormData;
import com.extjs.gxt.ui.client.widget.layout.FormLayout;
import com.google.gwt.core.client.Scheduler;
import com.google.gwt.core.client.Scheduler.ScheduledCommand;
import com.google.gwt.core.shared.GWT;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.client.interfaces.TransportFieldset;
import com.sh.multitone.shared.InterfaceBase;
import com.sh.multitone.shared.TapPagingTerminalInterface;

public class TapInterfaceDialog extends Dialog {
	private static final String[] flags = {"No Checksum", "No Rcv Timeout", "No Login", "Force Login", "Idle Login"};
	public TapInterfaceDialog(final InterfaceBase iface, List<String> ports) {
		
		FormData formData = new FormData();
		formData.setWidth(100);
		final FormPanel form = new FormPanel();
		form.setLabelWidth(80);
		form.setHeaderVisible(false);
		
		final TextField<String> txtInterface = new TextField<String>();
		txtInterface.setFieldLabel("Interface");
		txtInterface.setAllowBlank(false);
		form.add(txtInterface, formData);
		
		final TextField<String> txtPager = new TextField<String>();
		txtPager.setRegex("\\d+");
		txtPager.getMessages().setRegexText("Endereço do pager deve ser numérico");		
		txtPager.setMaxLength(20);
		txtPager.setMinLength(1);
		txtPager.setAllowBlank(false);
		txtPager.setFieldLabel("Pager");
		form.add(txtPager, formData);

		FieldSet fieldSetFlags = new FieldSet();
		fieldSetFlags.setHeadingHtml("Flags");
		fieldSetFlags.setLayout(new FormLayout());
		
		final List<CheckBox> listFlags = new ArrayList<CheckBox>();
		for (int i = 0; i < flags.length; i++) {
			CheckBox cb = new CheckBox();
			cb.setFieldLabel(flags[i]);
			listFlags.add(cb);
			fieldSetFlags.add(cb, formData);
		}
		form.add(fieldSetFlags);		
				
		final TextField<String> txtPrefix = new TextField<String>();
		txtPrefix.setRegex("\\d{1,6}");
		txtPrefix.getMessages().setRegexText("Prefixo deve ser numérico com até 6 caracteres");		
		txtPrefix.setMaxLength(6);
		txtPrefix.setMinLength(0);
		txtPrefix.setAllowBlank(true);
		txtPrefix.setFieldLabel("Prefixo");
		form.add(txtPrefix, formData);

		final TransportFieldset transportFieldset = new TransportFieldset(iface, ports);
		form.add(transportFieldset);
		
		txtInterface.setValue(iface.getInterface());

		if (iface.getInterface() == null)
			setHeadingHtml("Nova conexão");
		else {
			setHeadingHtml("Alterar conexão");

			TapPagingTerminalInterface pt = (TapPagingTerminalInterface) iface;
			txtPager.setValue(pt.getPager());
			for (int i = 0; i < flags.length; i++) {
				int flag = 1 << i;
				if ( flag == (pt.getFlags() & flag)) {
					GWT.log("flags: " + pt.getFlags() + " flag:" + flag);
					listFlags.get(i).setValue(true);
				}
			}
		}
					
		setButtons(Dialog.OKCANCEL);

		getButtonById(Dialog.OK).addSelectionListener(new SelectionListener<ButtonEvent>() {			
			@Override
			public void componentSelected(final ButtonEvent ce) {
				if (txtInterface.isValid() && txtPager.isValid() && transportFieldset.isValid()) {						
					TapPagingTerminalInterface pt = (TapPagingTerminalInterface) iface;
					pt.setInterface(txtInterface.getValue());
					pt.setPager(txtPager.getValue());
					pt.setSettings(transportFieldset.getSettings());
					int flags = 0;
					for (int i = 0; i < listFlags.size(); i++)
						flags += listFlags.get(i).getValue() ? 1 << i : 0;
					pt.setFlags(flags);
					
					if (getHeadingHtml().startsWith("Alterar")) {
						Multitone.svc.updateTapPagingTerminalInterface(pt, new AsyncCallback<Void>() {								
							@Override
							public void onSuccess(Void result) {
								hide();									
							}
							
							@Override
							public void onFailure(Throwable caught) {
								Tools.handleException("Alterar conexão", caught);
								ce.getButton().setEnabled(true);
							}
						});
					} else {
						Multitone.svc.createTapPagingTerminalInterface(pt, new AsyncCallback<Void>() {								
							@Override
							public void onSuccess(Void result) {
								hide();
							}
							
							@Override
							public void onFailure(Throwable caught) {
								Tools.handleException("Criar conexão", caught);
							}
						});
					}
					
				}
			}
		});
		
		getButtonById(Dialog.CANCEL).addSelectionListener(new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(ButtonEvent ce) {
				hide();
			}
		});
				
		setWidth(250);
		setModal(true);
		setButtonAlign(HorizontalAlignment.CENTER);
		setHideOnButtonClick(false);		
		add(form);
		
		Scheduler.get().scheduleDeferred(new ScheduledCommand() {			
			@Override
			public void execute() {
				form.isValid();	
			}
		});
	}
}
