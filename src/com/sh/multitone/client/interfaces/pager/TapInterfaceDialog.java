package com.sh.multitone.client.interfaces.pager;

import java.util.List;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.form.FormPanel;
import com.extjs.gxt.ui.client.widget.form.SpinnerField;
import com.extjs.gxt.ui.client.widget.form.TextField;
import com.extjs.gxt.ui.client.widget.layout.FormData;
import com.google.gwt.core.client.Scheduler;
import com.google.gwt.core.client.Scheduler.ScheduledCommand;
import com.google.gwt.i18n.client.NumberFormat;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.client.interfaces.TransportFieldset;
import com.sh.multitone.shared.InterfaceBase;
import com.sh.multitone.shared.TapRemoteEntryInterface;

public class TapInterfaceDialog extends Dialog {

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
			
		final SpinnerField spnTtl = new SpinnerField();
		spnTtl.setFieldLabel("TTL");
		spnTtl.setMinValue(1);
		spnTtl.setMaxValue(5);
		spnTtl.setEditable(false);
		spnTtl.setAllowBlank(false);
		spnTtl.setPropertyEditorType(Integer.class);
		spnTtl.setFormat(NumberFormat.getFormat("#"));
		form.add(spnTtl, formData);
		
		final SpinnerField spnLength = new SpinnerField();
		spnLength.setFieldLabel("Tamanho endereço");
		spnLength.setMinValue(3);
		spnLength.setMaxValue(10);
		spnLength.setEditable(false);
		spnLength.setAllowBlank(false);
		spnLength.setPropertyEditorType(Integer.class);
		spnLength.setFormat(NumberFormat.getFormat("#"));
		form.add(spnLength, formData);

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

		setHeadingHtml("Alterar conexão");
		
		TapRemoteEntryInterface re = (TapRemoteEntryInterface) iface;
		spnTtl.setValue(re.getTtl());
		spnLength.setValue(re.getLength());
		txtPrefix.setValue(re.getPrefix());
		
		setButtons(Dialog.OKCANCEL);
		getButtonById(Dialog.OK).addSelectionListener(new SelectionListener<ButtonEvent>() {			
			@Override
			public void componentSelected(final ButtonEvent ce) {
				if (txtInterface.isValid() && spnTtl.isValid() && txtPrefix.isValid() && spnLength.isValid() && transportFieldset.isValid()) {
					final TapRemoteEntryInterface re = (TapRemoteEntryInterface) iface;
					re.setInterface(txtInterface.getValue());
					re.setTtl((Integer) spnTtl.getValue());
					re.setLength((Integer) spnLength.getValue());
					re.setPrefix(txtPrefix.getValue() == null ? "" : txtPrefix.getValue());
					re.setSettings(transportFieldset.getSettings());
					
					ce.getButton().setEnabled(false);
					
					Multitone.svc.updateTapRemoteEntryInterface(re, new AsyncCallback<Void>() {								
						@Override
						public void onSuccess(Void result) {
//							Multitone.lengthChanged(re.getLength() - re.getPrefix().length());
							hide();									
						}
						
						@Override
						public void onFailure(Throwable caught) {
							Tools.handleException("Alterar interface TAP", caught);
							ce.getButton().setEnabled(true);
						}
					});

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
