package com.sh.multitone.client.admin;

import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.widget.Composite;

public abstract class SettingsForm extends Composite {
	public SettingsForm(BaseModel settings) {
	}
	
	public abstract boolean isValid();
}