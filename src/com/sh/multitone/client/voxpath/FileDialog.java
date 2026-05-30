package com.sh.multitone.client.voxpath;

import java.util.ArrayList;
import java.util.List;

import com.extjs.gxt.ui.client.GXT;
import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.Style.SelectionMode;
import com.extjs.gxt.ui.client.data.BaseTreeModel;
import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.data.ModelIconProvider;
import com.extjs.gxt.ui.client.event.SelectionChangedEvent;
import com.extjs.gxt.ui.client.event.SelectionChangedListener;
import com.extjs.gxt.ui.client.store.TreeStore;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.extjs.gxt.ui.client.widget.treepanel.TreePanel;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.google.gwt.user.client.ui.AbstractImagePrototype;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;

public class FileDialog extends Dialog {
	private String selectedPath;
	
	public FileDialog(final String path, final boolean dirOnly) {
		selectedPath = path;
		if (selectedPath == null) selectedPath = "";
		
		setHeadingHtml("Selecionar " + (dirOnly ? "diretório" : "arquivo"));
		setButtonAlign(HorizontalAlignment.CENTER);
		setButtons(Dialog.OKCANCEL);
		setClosable(false);
		setResizable(false);
		setModal(true);
		setHideOnButtonClick(true);		
		getButtonById(Dialog.OK).setEnabled(false);
		
		final TreeStore<ModelData> store = new TreeStore<ModelData>();
		final TreePanel<ModelData> tree = new TreePanel<ModelData>(store);
		tree.setDisplayProperty("file");
		tree.setSize(400,400);
		tree.setIconProvider(new ModelIconProvider<ModelData>() {		
			@Override
			public AbstractImagePrototype getIcon(ModelData model) {
				if (tree.isLeaf(model)) {
					return dirOnly ? GXT.IMAGES.tree_folder_closed() : null;
				}
				return null;
			}
		});
		tree.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);
		tree.getSelectionModel().addSelectionChangedListener(new SelectionChangedListener<ModelData>() {			
			@Override
			public void selectionChanged(SelectionChangedEvent<ModelData> se) {
				Button b = getButtonById(Dialog.OK);
				if (se.getSelectedItem() == null) {
					b.setEnabled(false);
				} else if (dirOnly) {
					b.setEnabled(true);
				} else {
					b.setEnabled(tree.isLeaf(se.getSelectedItem()));
				}
				
				if (b.isEnabled()) selectedPath = getPath((BaseTreeModel) se.getSelectedItem());
			}
		});
		
		Multitone.voxpath.retrieveDirContents(path, dirOnly, new AsyncCallback<BaseTreeModel>() {			
			@Override
			public void onSuccess(BaseTreeModel result) {
				store.add(result.getChildren(), true);
				ModelData selection = findPath(result, path);
				if (selection != null) {
					tree.getSelectionModel().select(selection, false);
					tree.scrollIntoView(selection);
				}
			}
			
			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Falha ao obter sistema de arquivos remoto", caught);
			}
		});
		
		ContentPanel cp = new ContentPanel();
		cp.setLayout(new FitLayout());
		cp.setHeaderVisible(false);
		cp.setBodyBorder(false);
		cp.setBorders(false);
		cp.add(tree);
		
		add(cp);
		
	}
	
	private ModelData findPath(BaseTreeModel btm, String path) {
		for (ModelData m : btm.getChildren()) {
			BaseTreeModel child = (BaseTreeModel) m;
			if (path.equals(getPath(child))) return m;
			if (child.getChildCount() > 0) {
				ModelData mm = findPath(child, path);
				if (mm != null) return mm;
			}
		}
		return null;
	}
	
	private String getPath(BaseTreeModel m) {
		String path = "";
		List<String> list = new ArrayList<String>();
		list.add((String) m.get("file"));
		BaseTreeModel parent = m;
		while (null != (parent = (BaseTreeModel) parent.getParent())) {
			String f = (String) parent.get("file");
			if (f != null) list.add(f);
		}
		for (int i = list.size() - 1; i >= 0; i--) {
			path += list.get(i) + (i > 0 ? "/" : "");			
		}
		return path;
	}
	
	public String getPath() { return selectedPath; }

}
