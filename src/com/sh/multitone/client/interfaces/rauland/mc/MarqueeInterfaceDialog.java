package com.sh.multitone.client.interfaces.rauland.mc;

import java.util.List;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.form.FormPanel;
import com.extjs.gxt.ui.client.widget.form.TextField;
import com.extjs.gxt.ui.client.widget.layout.FormData;
import com.google.gwt.core.client.Scheduler;
import com.google.gwt.core.client.Scheduler.ScheduledCommand;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.client.interfaces.TransportFieldset;
import com.sh.multitone.shared.InterfaceBase;
import com.sh.multitone.shared.MarqueeControllerInterface;

public class MarqueeInterfaceDialog extends Dialog {
	public MarqueeInterfaceDialog(final InterfaceBase iface, List<String> ports) {
		
		FormData formData = new FormData();
		formData.setWidth(100);
		final FormPanel form = new FormPanel();
		form.setLabelWidth(80);
		form.setHeaderVisible(false);
		
		final TextField<String> txtInterface = new TextField<String>();
		txtInterface.setFieldLabel("Interface");
		txtInterface.setAllowBlank(false);
		form.add(txtInterface, formData);
			
		final TransportFieldset transportFieldset = new TransportFieldset(iface, ports);
		form.add(transportFieldset);
		
		txtInterface.setValue(iface.getInterface());

		if (iface.getInterface() == null)
			setHeadingHtml("Nova conexão");
		else {
			setHeadingHtml("Alterar conexão");
		}
					
		setButtons(Dialog.OKCANCEL);

		getButtonById(Dialog.OK).addSelectionListener(new SelectionListener<ButtonEvent>() {			
			@Override
			public void componentSelected(final ButtonEvent ce) {
				if (txtInterface.isValid() && transportFieldset.isValid()) {						
					MarqueeControllerInterface mc = (MarqueeControllerInterface) iface;
					mc.setInterface(txtInterface.getValue());
					mc.setSettings(transportFieldset.getSettings());
					if (getHeadingHtml().startsWith("Alterar")) {
						Multitone.svc.updateMarqueeControllerInterface(mc, new AsyncCallback<Void>() {								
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
						Multitone.svc.createMarqueeControllerInterface(mc, new AsyncCallback<Void>() {								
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
