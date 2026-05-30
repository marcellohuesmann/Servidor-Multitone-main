package com.sh.multitone.client.voxpath;

import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.grid.CellEditor;

public class FileTextField extends TextFieldWithButton<String> {
	private boolean absolutePath;
	public FileTextField(final Button btn, final boolean dirOnly) {
		super(btn);
		btn.setWidth(40);
		btn.addSelectionListener(new SelectionListener<ButtonEvent>() {			
			@Override
			public void componentSelected(ButtonEvent ce) {
				final String appPath = VoxPathEditor.getMsgPath();
				String value = getValue();
				if (!dirOnly && !absolutePath) {
					if (value != null && !value.startsWith("/")) {
						value = appPath + value;
					}
				}
				final FileDialog d = new FileDialog(value, dirOnly);
				d.getButtonById(Dialog.OK).addSelectionListener(new SelectionListener<ButtonEvent>() {
					@Override
					public void componentSelected(ButtonEvent ce) {
						if (dirOnly) {
							setValue(d.getPath());
						} else {
							String path = d.getPath();
							if (!absolutePath && path.startsWith(appPath)) {
								path = path.substring(appPath.length());
							}
							setValue(path);
						}
						if (getParent() instanceof CellEditor) {
							CellEditor editor = (CellEditor) getParent();
							editor.completeEdit();
						}								
					}
				});
				d.show();
			}
		});
	}
	
	public void setAbsolutePath(boolean absolutePath) { this.absolutePath = absolutePath; }
	
}
