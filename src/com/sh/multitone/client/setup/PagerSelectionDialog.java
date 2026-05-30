package com.sh.multitone.client.setup;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.widget.CheckBoxListView;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.KeyValueModel;

public class PagerSelectionDialog extends Dialog {
	private CheckBoxListView<KeyValueModel> view = new CheckBoxListView<KeyValueModel>();
	
	public PagerSelectionDialog(final List<Integer> selection) {
		final ListStore<KeyValueModel> pagerStore = new ListStore<KeyValueModel>();
		view.setStore(pagerStore);  
		view.setDisplayProperty("value");
		view.setWidth(200);
		view.setHeight(400);		
		add(view);
		
		setHeadingHtml("Pagers");
		setModal(true);
		setButtonAlign(HorizontalAlignment.CENTER);
		setButtons(Dialog.OKCANCEL);
		setHideOnButtonClick(true);
		setAutoWidth(true);
		setAutoHeight(true);		
		
		Multitone.svc.getSetupData(Arrays.asList("pagers"), new AsyncCallback<Map<String,List<? extends BaseModel>>>() {			
			@Override
			public void onSuccess(Map<String, List<? extends BaseModel>> result) {				
				@SuppressWarnings("unchecked")
				List<KeyValueModel> pagers =  (List<KeyValueModel>) result.get("pagers");
				pagerStore.add(pagers);
				if (selection != null) {
					for (Integer i : selection) {  
						view.setChecked(pagerStore.findModel("id", i), true);
					}
				}
				
			}
			
			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Falha ao obter lista de pagers", caught);
			}
		});
	}
	
	public List<Integer> getSelection() {
		List<Integer> selection = new ArrayList<Integer>();
		for (KeyValueModel kvm : view.getChecked())
			selection.add(kvm.getKey());
		return selection;
	}
}
