package com.sh.multitone.client.setup;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.Style.SelectionMode;
import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.SelectionChangedEvent;
import com.extjs.gxt.ui.client.event.SelectionChangedListener;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.store.TreeStore;
import com.extjs.gxt.ui.client.util.IconHelper;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.extjs.gxt.ui.client.widget.treepanel.TreePanel;
import com.google.gwt.core.client.GWT;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.TreeFolder;

public class ReadersTreeDialog extends Dialog {

	private Integer readerId = null;
	private String reader = null;

	public ReadersTreeDialog(TreeFolder readers, final Integer selectedId) {

		ContentPanel cp = new ContentPanel();
		cp.setLayout(new FitLayout());
		cp.setHeaderVisible(false);

		final TreeStore<ModelData> store = new TreeStore<ModelData>();				

		final TreePanel<ModelData> tree = new TreePanel<ModelData>(store);
		tree.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);
		tree.getStyle().setNodeCloseIcon(IconHelper.createPath(GWT.getHostPageBaseURL() + "connect.png"));
		tree.getStyle().setNodeOpenIcon(IconHelper.createPath(GWT.getHostPageBaseURL() + "connect.png"));
		tree.getStyle().setLeafIcon(IconHelper.createPath(GWT.getHostPageBaseURL() + "rfid.png"));
		tree.setDisplayProperty("name");

		final Button btnDeselect = new Button("Desselecionar", new SelectionListener<ButtonEvent>() {			
			@Override
			public void componentSelected(ButtonEvent ce) {
				tree.getSelectionModel().deselectAll();
			}
		});
		btnDeselect.setEnabled(false);

		tree.getSelectionModel().addSelectionChangedListener(new SelectionChangedListener<ModelData>() {			
			@Override
			public void selectionChanged(SelectionChangedEvent<ModelData> se) {
				TreeFolder folder = (TreeFolder) tree.getSelectionModel().getSelectedItem();
				if (folder == null || !folder.isLeaf()) {
					readerId = null;
					reader = null;
					btnDeselect.setEnabled(false);
				} else {
					readerId = folder.get("id");
					reader = folder.getParent().get("name") + "/" + folder.get("name");
					btnDeselect.setEnabled(true);
				}
			}
		});

		cp.add(tree);	    	   

		if (readers != null) {
			readersLoaded(store, readers, tree, selectedId);
		} else {
			Multitone.svc.getReaders(new AsyncCallback<TreeFolder>() {

				@Override
				public void onSuccess(TreeFolder result) {
					readersLoaded(store, result, tree, selectedId);
				}

				@Override
				public void onFailure(Throwable caught) {
					Tools.handleException("Leitores", caught);
				}
			});
		}

		add(cp);
		setHeadingText("Selecione um leitor");
		setLayout(new FitLayout());
		setButtons(Dialog.OKCANCEL);
		if (readers == null) {
			addButton(btnDeselect);
			setWidth(300);
		} else {
			setWidth(200);
		}
		setHeight(300);
		setModal(true);
		btnDeselect.clearState();
		setHideOnButtonClick(true);
		getButtonBar().setAlignment(HorizontalAlignment.CENTER);

	}

	private void readersLoaded(TreeStore<ModelData> store, TreeFolder readers, TreePanel<ModelData> tree, Object selectedId) {
		store.add(readers.getChildren(), true);
		tree.expandAll();
		for (int i = 0; i < readers.getChildCount(); i++) {
			TreeFolder parent = (TreeFolder) readers.getChildren().get(i);
			for (int x = 0; x < parent.getChildCount(); x++) {
				TreeFolder leaf = (TreeFolder) parent.getChildren().get(x);
				if (leaf.get("id") == selectedId) {
					tree.getSelectionModel().select(leaf, false);
					tree.scrollIntoView(leaf);
					return;
				}
			}
		}
		
	}

	public Integer getReaderId() {
		return readerId;
	}

	public String getReader() {
		return reader;
	}
}
