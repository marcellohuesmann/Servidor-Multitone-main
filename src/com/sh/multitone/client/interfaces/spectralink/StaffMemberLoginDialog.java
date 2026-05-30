package com.sh.multitone.client.interfaces.spectralink;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.FieldEvent;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.form.ComboBox;
import com.extjs.gxt.ui.client.widget.form.FormPanel;
import com.extjs.gxt.ui.client.widget.form.TextField;
import com.google.gwt.user.client.Command;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.HandsetRecord;
import com.sh.multitone.shared.KeyValueModel;
import com.sh.multitone.shared.StaffMember;

public class StaffMemberLoginDialog extends Dialog {
	public StaffMemberLoginDialog(final HandsetRecord handset) {
		final ListStore<KeyValueModel> staffStore = new ListStore<KeyValueModel>();
		final ComboBox<KeyValueModel> staffCombo = Tools.createComboBox("Agente", null, false, staffStore);
		staffCombo.setEditable(true);
		final TextField<String> loginData = Tools.createTextField(null, "Dados", true, false);
		final TextField<String> loginLabel = Tools.createTextField(null, "Rótulo", true, false);
		final FormPanel form = new FormPanel();
		form.setHeaderVisible(false);
		form.add(staffCombo);
		form.add(loginData);
		form.add(loginLabel);
				
		final Command checkButtons = new Command() {
			@Override
			public void execute() {
				getButtonById(Dialog.OK).setEnabled(staffCombo.getValue() != null);
			}
		};
		
		final Listener<FieldEvent> fieldListener = new Listener<FieldEvent>() {
			@Override
			public void handleEvent(FieldEvent be) {
				checkButtons.execute();
			}
		};		
		staffCombo.addListener(Events.Select, fieldListener);
		
		SelectionListener<ButtonEvent> listener = new SelectionListener<ButtonEvent>() {			
			@Override
			public void componentSelected(final ButtonEvent ce) {
				if (ce.getButton() != getButtonById(Dialog.OK)) {
					hide();
					return;
				}
				
				ce.getButton().setEnabled(false);
				StaffMember staff = new StaffMember();
				staff.setIdStaff(staffCombo.getValue().getKey());
				staff.setLoginData(loginData.getValue());
				staff.setDataLabel(loginLabel.getValue());
				Multitone.svc.agentLogin(handset.getAddress(), staff, new AsyncCallback<Void>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Falha ao logar agente", caught);
						ce.getButton().setEnabled(true);
					}

					@Override
					public void onSuccess(Void result) {
						hide();						
					}
				});
			}
		};
		
		setHeadingHtml("Login de agente");
		setButtons(Dialog.OKCANCEL);
		setButtonAlign(HorizontalAlignment.CENTER);
		setModal(true);
		getButtonById(Dialog.OK).addSelectionListener(listener);
		getButtonById(Dialog.CANCEL).addSelectionListener(listener);		
		add(form);
		
		checkButtons.execute();
		
		Multitone.svc.getSetupData(Arrays.asList("staff_members"), new AsyncCallback<Map<String,List<? extends BaseModel>>>() {			
			@Override
			public void onSuccess(Map<String, List<? extends BaseModel>> result) {
				@SuppressWarnings("unchecked")
				List<KeyValueModel> list = (List<KeyValueModel>) result.get("staff_members");
				staffStore.add(list);
			}
			
			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Falha ao obter dados de agentes", caught);
			}
		});
		
	}
}
