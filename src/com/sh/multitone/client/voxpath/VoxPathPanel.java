package com.sh.multitone.client.voxpath;

import com.extjs.gxt.ui.client.Style.LayoutRegion;
import com.extjs.gxt.ui.client.util.Margins;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.layout.BorderLayout;
import com.extjs.gxt.ui.client.widget.layout.BorderLayoutData;
import com.google.gwt.event.logical.shared.ValueChangeEvent;
import com.google.gwt.event.logical.shared.ValueChangeHandler;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.KeyValueModel;
import com.sh.multitone.shared.voxpath.App;

public class VoxPathPanel extends ContentPanel {
	
	public static final boolean allowUpdate = true;
	public static final boolean allowCreate = true;
	public static final boolean allowDelete = true;
	@SuppressWarnings("unused")
	public static final boolean readOnly = !allowUpdate && !allowCreate;
	
	public VoxPathPanel() {
		setHeaderVisible(false);
		setLayout(new BorderLayout());

		setBodyBorder(false);
		setBorders(false);
		setFrame(true);
		addStyleName("framed-whitebg");
		
		BorderLayoutData west = new BorderLayoutData(LayoutRegion.WEST);
		west.setCollapsible(true);
		west.setMinSize(300);
		west.setSize(300);
		west.setSplit(true);
		west.setMargins(new Margins(0, 5, 0, 0));
		
		final VoxPathGrid grid = new VoxPathGrid();
		add(grid, west);
		
		final VoxPathEditor editor = new VoxPathEditor();
		add(editor, new BorderLayoutData(LayoutRegion.CENTER));
		
		grid.addValueChangeHandler(new ValueChangeHandler<KeyValueModel>() {			
			@Override
			public void onValueChange(ValueChangeEvent<KeyValueModel> event) {
				KeyValueModel kvm = event.getValue();
				if (kvm == null) {
					editor.load(null);
					return;
				} else if (kvm.getKey() == 0) {
					App app = new App();
					app.setVersion(App.CURRENT_VERSION);
					editor.load(app);
					return;
				}
				Multitone.voxpath.loadApplication(event.getValue().getKey(), new AsyncCallback<App>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Falha ao carregar aplicação", caught);
					}

					@Override
					public void onSuccess(App result) {
						editor.load(result);
					}
				});
			}
		});
		
		editor.addValueChangeHandler(new ValueChangeHandler<App>() {
			@Override
			public void onValueChange(ValueChangeEvent<App> event) {
				App app = event.getValue();
				grid.updateStore(app);
			}
		});
	}
}
