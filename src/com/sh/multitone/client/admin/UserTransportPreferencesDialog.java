package com.sh.multitone.client.admin;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.widget.CheckBoxListView;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.sh.multitone.shared.Preferences;
import com.sh.multitone.shared.Preferences.UserTransportPreferences;

public class UserTransportPreferencesDialog extends Dialog {
	private CheckBoxListView<ModelData> view = new CheckBoxListView<ModelData>();
	
	
	private Preferences preferences;
	public UserTransportPreferencesDialog(Preferences preferences) {
		this.preferences = preferences;
		view.setStore(getStore(preferences));  
		view.setDisplayProperty("desc");
		view.setWidth(200);
		view.setHeight(200);
		
		for (ModelData m : view.getStore().getModels()) {
			if ("true".equals(m.get("value"))) {
				view.setChecked(m,  true);
			}
		}
		
		add(view);
		
		setHeadingHtml("Permissões de transporte");
		setModal(true);
		setButtonAlign(HorizontalAlignment.CENTER);
		setButtons(Dialog.OKCANCEL);
		setHideOnButtonClick(true);
		setAutoWidth(true);
		setAutoHeight(true);		
	}
	
	public void updatePreferences() {
		for (UserTransportPreferences p : UserTransportPreferences.values()) {
			String key = p.name().toLowerCase();
			preferences.setProperty(Preferences.TRANSPORT_PERMISSIONS, key, "false");
			for (ModelData m : view.getChecked()) {
				preferences.setProperty(Preferences.TRANSPORT_PERMISSIONS, (String) m.get("key"), "true");
			}
		}
	}
	
	private ListStore<ModelData> getStore(Preferences preferences) {
		ListStore<ModelData> store = new ListStore<ModelData>();
		for (UserTransportPreferences p : UserTransportPreferences.values()) {
			String key = p.name().toLowerCase();
			ModelData m = new BaseModel();
			m.set("key", key);
			m.set("desc", p.desc);
			String value = preferences.getProperty(Preferences.TRANSPORT_PERMISSIONS, key);
			m.set("value", value == null ? "true" : value);
			store.add(m);
		}
		return store;
	}
}
