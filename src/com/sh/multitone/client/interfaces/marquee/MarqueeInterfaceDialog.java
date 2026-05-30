package com.sh.multitone.client.interfaces.marquee;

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
import com.sh.multitone.shared.MarqueeInterface;

public class MarqueeInterfaceDialog extends Dialog {

	public MarqueeInterfaceDialog(final MarqueeInterface iface, List<String> ports) {
				
		final TextField<String> txtName = Tools.createTextField(null, "Nome", false, false);
		final TextField<String> txtAddress = Tools.createTextField(null, "Endereço", false, false);
		final TextField<Number> txtPort = Tools.createNumericField(null, "Porta", false, 0, 65535);
		final TextField<String> txtFormat = Tools.createTextField(null, "Formato", false, false);
		txtFormat.setTitle("$h\tHH:MM\n"
				+ "$e\tEvento\n"
				+ "$u\tUnidade\n"
				+ "$w\tAla\n"
				+ "$r\tQuarto\n"
				+ "$rb\tQuarto[:Leito]\n"
				+ "$b\tLeito");
		final TextField<String> txtEmptyText = Tools.createTextField(null, "Sem eventos - exibir", true, false);
		txtEmptyText.setEmptyText("Nome");
			
		FormData formData = new FormData();
		formData.setAnchorSpec("100%");
		final FormPanel form = new FormPanel();
		form.setLabelWidth(150);
		form.setHeaderVisible(false);		
		
		form.add(txtName, formData);
		form.add(txtAddress, formData);
		form.add(txtPort, formData);
		form.add(txtFormat, formData);
		form.add(txtEmptyText, formData);
		
		txtName.setValue(iface.getName());
		txtAddress.setValue(iface.getAddress());
		txtPort.setValue(iface.getPort());
		txtFormat.setValue(iface.getFormat());
		txtEmptyText.setValue(iface.getEmptyText());
		if (iface.getName() == null)
			setHeadingHtml("Novo painel");
		else {
			setHeadingHtml("Alterar painel");
		}					
		setButtons(Dialog.OKCANCEL);

		getButtonById(Dialog.OK).addSelectionListener(new SelectionListener<ButtonEvent>() {			
			@Override
			public void componentSelected(final ButtonEvent ce) {
				if (form.isValid()) {						
					iface.setName(txtName.getValue());
					iface.setAddress(txtAddress.getValue());
					iface.setPort((Integer) txtPort.getValue());
					iface.setFormat(txtFormat.getValue());
					iface.setEmptyText(txtEmptyText.getValue());
					if (getHeadingHtml().startsWith("Alterar")) {
						Multitone.svc.updateMarqueeInterface(iface, new AsyncCallback<Void>() {								
							@Override
							public void onSuccess(Void result) {
								hide();									
							}
							
							@Override
							public void onFailure(Throwable caught) {
								Tools.handleException("Alterar painel", caught);
								ce.getButton().setEnabled(true);
							}
						});
					} else {
						Multitone.svc.createMarqueeInterface(iface, new AsyncCallback<Void>() {								
							@Override
							public void onSuccess(Void result) {
								hide();
							}
							
							@Override
							public void onFailure(Throwable caught) {
								Tools.handleException("Criar painel", caught);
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
				
		setWidth(350);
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
