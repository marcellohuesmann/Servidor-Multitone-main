package com.sh.multitone.client;

import java.util.ArrayList;
import java.util.List;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.widget.CheckBoxListView;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.sh.multitone.shared.KeyValueModel;

public class KvmSelectionDialog extends Dialog {
	private CheckBoxListView<KeyValueModel> view = new CheckBoxListView<KeyValueModel>();
	
	public KvmSelectionDialog(String title, ListStore<KeyValueModel> store, List<Integer> selection) {
		view.setStore(store);  
		view.setDisplayProperty("value");
		view.setWidth(200);
		view.setHeight(200);
		if (selection != null) {
			for (Integer i : selection) {
				view.setChecked(store.findModel("id", i), true);
			}
		} 
		
		add(view);
		
		setHeadingHtml(title);
		setModal(true);
		setButtonAlign(HorizontalAlignment.CENTER);
		setButtons(Dialog.OKCANCEL);
		setHideOnButtonClick(true);
		setAutoWidth(true);
		setAutoHeight(true);		
	}
	
	public List<Integer> getSelection() {
		List<Integer> selection = new ArrayList<Integer>();
		for (KeyValueModel kvm : view.getChecked()) {
			selection.add(kvm.getKey());
		}
		return selection;
	}
}
