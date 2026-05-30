package com.sh.multitone.client.voxpath.editors;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.widget.Component;
import com.extjs.gxt.ui.client.widget.Container;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.LayoutContainer;
import com.extjs.gxt.ui.client.widget.TabItem;
import com.extjs.gxt.ui.client.widget.TabPanel;
import com.extjs.gxt.ui.client.widget.form.FormPanel;
import com.google.gwt.user.client.ui.Widget;
import com.sh.multitone.client.voxpath.VoxPathPanel;
import com.sh.multitone.shared.voxpath.AppState;

public abstract class AppStateDialog extends Dialog {
	
	protected boolean connectorsChanged;

	public AppStateDialog(AppState state) {
		setHeadingHtml(state.getType().desc + " - " + state.getName());
		setHideOnButtonClick(false);
		setButtonAlign(HorizontalAlignment.CENTER);
		setClosable(VoxPathPanel.readOnly);
		setButtons(VoxPathPanel.readOnly ? "" : Dialog.OKCANCEL);
		setResizable(false);
		setModal(true);
		
		SelectionListener<ButtonEvent> listener = new SelectionListener<ButtonEvent>() {			
			@Override
			public void componentSelected(ButtonEvent ce) {
				if (ce.getButton() == getButtonById(Dialog.CANCEL)) {
					hide();
				} else if (isValid()) {
					commit();
					hide();
				}
			}
		};
		if (!VoxPathPanel.readOnly) {
			getButtonById(Dialog.OK).addSelectionListener(listener);
			getButtonById(Dialog.CANCEL).addSelectionListener(listener);
		}
		
	}
	public abstract void commit();
	public abstract boolean isValid();
	public boolean hasConnectorsChanged() { return connectorsChanged; }
	
	public boolean validate(TabPanel tabPanel, Widget ... widgets) {
		Widget error = null;
		for (Widget w : widgets) {
			if (w instanceof FormPanel) {
				if (!((FormPanel) w).isValid()) {
					error = w;
					break;
				}
			} else if (w instanceof MessageWidget) {
				if (!((MessageWidget) w).isValid()) {
					error = w;
					break;
				}
			} else {
				return false;
			}
		}
		if (error == null) return true;
			
		for (TabItem item : tabPanel.getItems()) {
			if (findChild(item, error)) {
				tabPanel.setSelection(item);
				break;
			}
		}
		return false;
	}
	
	@SuppressWarnings("unchecked")
	private boolean findChild(Container<Component> container, Widget child) {
		for (Component c : container.getItems()) {
			if ( c == child) {
				return true;
			} else if (c instanceof LayoutContainer) {
				return findChild((Container<Component>) c, child);
			} 
		}
		return false;
	}
}