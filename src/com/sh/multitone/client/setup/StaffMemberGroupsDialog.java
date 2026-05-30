package com.sh.multitone.client.setup;

import java.util.ArrayList;
import java.util.List;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.form.DualListField;
import com.extjs.gxt.ui.client.widget.form.DualListField.Mode;
import com.extjs.gxt.ui.client.widget.form.ListField;
import com.extjs.gxt.ui.client.widget.layout.FormData;
import com.extjs.gxt.ui.client.widget.layout.FormLayout;
import com.google.gwt.user.client.Window;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.KeyValueModel;

public class StaffMemberGroupsDialog extends Dialog {
	public StaffMemberGroupsDialog(final int staffGroupId) {
		setHeadingHtml("Adicionar/remover membros do grupo	");
		setButtons(Dialog.OKCANCEL);
		setButtonAlign(HorizontalAlignment.CENTER);
		setModal(true);
		setSize(Window.getClientWidth() - 180, Window.getClientHeight() - 180);
		final DualListField<KeyValueModel> lists = new DualListField<KeyValueModel>();  
	    lists.setMode(Mode.INSERT);  
	    lists.setFieldLabel("value");  
	  
	    ListField<KeyValueModel> from = lists.getFromList();  
	    from.setDisplayField("value");  
	    final ListStore<KeyValueModel> fromStore = new ListStore<KeyValueModel>();  
	    from.setStore(fromStore);  
	    ListField<KeyValueModel> to = lists.getToList();  
	    to.setDisplayField("value");  
	    final ListStore<KeyValueModel> toStore = new ListStore<KeyValueModel>();  
	    to.setStore(toStore);
	    
	    Multitone.svc.getGroupMembersData(staffGroupId, new AsyncCallback<ModelData>() {
			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Falha ao obter lista de membros", caught);
			}

			@SuppressWarnings("unchecked")
			@Override
			public void onSuccess(ModelData result) {
				fromStore.add((List<KeyValueModel>) result.get("all"));
				toStore.add((List<KeyValueModel>) result.get("members"));
				for (KeyValueModel kv : toStore.getModels()) {
					fromStore.remove(fromStore.findModel("id", kv.getKey()));
				}
			}
		});
	    
	    SelectionListener<ButtonEvent> listener = new SelectionListener<ButtonEvent>() {		
			@Override
			public void componentSelected(final ButtonEvent ce) {
				if (ce.getButton() == getButtonById(Dialog.CANCEL)) {
					hide();
					return;
				}
				
				ce.getButton().setEnabled(false);
				
				List<Integer> list = new ArrayList<Integer>();
				for (KeyValueModel kvm : toStore.getModels()) list.add(kvm.getKey());
				Multitone.svc.updateGroupMembers(staffGroupId, list, new AsyncCallback<Void>() {

					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Falha ao atualizar lista de membros", caught);
						ce.getButton().setEnabled(true);
					}

					@Override
					public void onSuccess(Void arg0) {
						hide();						
					}
				});
			}
		};
		
	    getButtonById(Dialog.OK).addSelectionListener(listener);
	    getButtonById(Dialog.CANCEL).addSelectionListener(listener);
	    
	    FormLayout layout = new FormLayout();
	    layout.setHideLabels(true);
	    setLayout(layout);
	    add(lists, new FormData("100% -1"));
	}
}
