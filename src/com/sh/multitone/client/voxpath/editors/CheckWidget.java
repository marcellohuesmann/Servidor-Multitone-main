package com.sh.multitone.client.voxpath.editors;

import com.extjs.gxt.ui.client.widget.Composite;
import com.extjs.gxt.ui.client.widget.Label;
import com.extjs.gxt.ui.client.widget.LayoutContainer;
import com.extjs.gxt.ui.client.widget.form.CheckBox;
import com.extjs.gxt.ui.client.widget.layout.HBoxLayout;
import com.extjs.gxt.ui.client.widget.layout.HBoxLayout.HBoxLayoutAlign;
import com.sh.multitone.client.Tools;
import com.sh.multitone.client.voxpath.VoxPathPanel;

public class CheckWidget extends Composite {
	private CheckBox checkField;
	
	public CheckWidget(String label) {
		HBoxLayout checkLayout = new HBoxLayout();
		checkLayout.setAdjustForFlexRemainder(true);
		checkLayout.setHBoxLayoutAlign(HBoxLayoutAlign.MIDDLE);
		LayoutContainer check = new LayoutContainer(checkLayout);
		checkField =  Tools.createCheckBox(null, null);
		checkField.setReadOnly(VoxPathPanel.readOnly);
		check.add(checkField);
		check.add(new Label(label));
		initComponent(check);		
	}
	
	public void setValue(boolean value) { checkField.setValue(value); }
	public boolean getValue() { return checkField.getValue(); }
	
}
