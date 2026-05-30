package com.sh.multitone.client.admin;

import java.util.ArrayList;
import java.util.List;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.Style.Scroll;
import com.extjs.gxt.ui.client.Style.SelectionMode;
import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.data.ModelIconProvider;
import com.extjs.gxt.ui.client.event.BaseEvent;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.ComponentEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.event.TreePanelEvent;
import com.extjs.gxt.ui.client.store.TreeStore;
import com.extjs.gxt.ui.client.util.IconHelper;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.form.TextField;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.extjs.gxt.ui.client.widget.toolbar.ToolBar;
import com.extjs.gxt.ui.client.widget.treepanel.TreePanel;
import com.extjs.gxt.ui.client.widget.treepanel.TreePanel.CheckCascade;
import com.extjs.gxt.ui.client.widget.treepanel.TreePanel.CheckNodes;
import com.google.gwt.core.client.GWT;
import com.google.gwt.core.client.Scheduler;
import com.google.gwt.core.client.Scheduler.ScheduledCommand;
import com.google.gwt.user.client.ui.AbstractImagePrototype;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.TreeFolder;

public class CheckTreeDialog extends Dialog {


	private TreePanel<ModelData> tree;
	private List<ModelData> selection = new ArrayList<ModelData>();
	private TreeFolder treeFolder;
	private boolean allowEmpty;
	public CheckTreeDialog(String title, final TreeFolder treeFolder, final List<Integer> current, final boolean allowEmpty) {		
		this.treeFolder = treeFolder;
		this.allowEmpty = allowEmpty;
				
		final TreeStore<ModelData> store = new TreeStore<ModelData>();				

		tree = new TreePanel<ModelData>(store);
		tree.setAutoExpand(true);
		tree.setCheckable(true);
		tree.setCheckNodes(CheckNodes.BOTH);
		tree.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);
		tree.setIconProvider(new ModelIconProvider<ModelData>() {			
			@Override
			public AbstractImagePrototype getIcon(ModelData model) {
//				GWT.log((String) model.get("name") + ":" + store.getDepth(model));
				if (store.getChildCount(model) == 0) {
					return IconHelper.createPath(GWT.getHostPageBaseURL() + "bed.png");
				} else if (store.getParent(model) == null) {
					return IconHelper.createPath(GWT.getHostPageBaseURL() + "building.png");
				} else {
					return IconHelper.createPath(GWT.getHostPageBaseURL() + "wing.png");
				}
			}
		});
		tree.setDisplayProperty("name");
		tree.setAutoLoad(true);
		
		store.add(treeFolder.getChildren(), true);
		for (ModelData m : store.getAllItems()) {
			if ( ((TreeFolder) m).isLeaf() && (current == null || current.contains(m.get("id")))) {
				selection.add(m);
			}
		}

		tree.addListener(Events.Render, new Listener<ComponentEvent>() {
			@Override
			public void handleEvent(ComponentEvent be) {
//				GWT.log("Render");
				if (current == null) {
					tree.setCheckStyle(CheckCascade.CHILDREN);
					for (ModelData m : treeFolder.getChildren())
						tree.setChecked(m, true);
				} else {
					tree.setCheckStyle(CheckCascade.PARENTS);
					tree.setCheckedSelection(selection);
					tree.setCheckStyle(CheckCascade.CHILDREN);
				}
			}
		});

		Listener<TreePanelEvent<ModelData>> beforeListener = new Listener<TreePanelEvent<ModelData>>() {
			@Override
			public void handleEvent(TreePanelEvent<ModelData> be) {
				tree.setCheckStyle(CheckCascade.NONE);
			}				 
		};

		Listener<TreePanelEvent<ModelData>> afterListener = new Listener<TreePanelEvent<ModelData>>() {
			@Override
			public void handleEvent(TreePanelEvent<ModelData> be) {
				Scheduler.get().scheduleDeferred(new ScheduledCommand() {						
					@Override
					public void execute() {
						tree.setCheckStyle(CheckCascade.CHILDREN);
					}
				});
			}				 
		};

		tree.addListener(Events.BeforeCollapse, beforeListener);
		tree.addListener(Events.Collapse, afterListener);
		tree.addListener(Events.BeforeExpand, beforeListener);
		tree.addListener(Events.Expand, afterListener);

		tree.addListener(Events.CheckChange, new Listener<TreePanelEvent<ModelData>>() {
			@Override
			public void handleEvent(TreePanelEvent<ModelData> be) {
				if (!isRendered()) {
					return;
				}

				final TreeFolder tf = (TreeFolder) be.getItem();

				if (tf.getParent() != null && tree.isChecked(tf) && !tree.isChecked(tf.getParent())) {
					Scheduler.get().scheduleDeferred(new ScheduledCommand() {								
						@Override
						public void execute() {
							tree.setCheckStyle(CheckCascade.NONE);
							tree.setChecked(tf.getParent(), true);
							tree.setCheckStyle(CheckCascade.CHILDREN);
						}
					});
				} else if (tf.getParent() != null && !tree.isChecked(tf) && tree.isChecked(tf.getParent())) {
					int c = 0;
					for (ModelData m : tf.getParent().getChildren()) {
						if (tree.isChecked(m)) {
							c++;
						}
					}
					if (c == 0) {
						Scheduler.get().scheduleDeferred(new ScheduledCommand() {								
							@Override
							public void execute() {
								tree.setCheckStyle(CheckCascade.NONE);
								tree.setChecked(tf.getParent(), false);
								tree.setCheckStyle(CheckCascade.CHILDREN);
							}
						});
					}
				}
				
				getButtonById(Dialog.OK).setEnabled(allowEmpty || !tree.getCheckedSelection().isEmpty());
			}				
		});

		setHeadingHtml(title);
		setModal(true);
		setWidth(300);
		setHeight(500);
		setButtons(Dialog.OKCANCEL);
		setHideOnButtonClick(false);
//		setClosable(false);
		setButtonAlign(HorizontalAlignment.CENTER);
		setLayout(new FitLayout());
		ContentPanel cp = new ContentPanel();
		cp.setHeaderVisible(false);
		cp.setScrollMode(Scroll.AUTO);
		cp.add(tree);
		getButtonById(Dialog.OK).setEnabled(allowEmpty || current == null || !current.isEmpty());
		
		final TextField<String> treeFilter = Tools.createTextField(null, null, true, false);
		treeFilter.setEmptyText("Localizar");
		treeFilter.addListener(Events.Valid, new Listener<BaseEvent>() {
			@Override
			public void handleEvent(BaseEvent be) {
				if (treeFilter.getValue() == null) return;
				for (ModelData m : store.getAllItems()) {
					TreeFolder tf = (TreeFolder) m;
					if (!tf.isLeaf()) continue;
					GWT.log(tf.get("name") + "");
					if (tf.get("name").toString().toLowerCase().contains(treeFilter.getValue().toLowerCase())) {
						tree.getSelectionModel().select(m, false);
						tree.scrollIntoView(m);
						break;
					}
				}
			}
		});
		
		ToolBar top = new ToolBar();
		top.setAlignment(HorizontalAlignment.CENTER);
		top.add(treeFilter);
		cp.setTopComponent(top);		
		
		final Button btnUncheck = new Button("&#9744;");
		final Button btnCheck = new Button("&#9745;");
		btnUncheck.setTitle("Desmarcar todos");
		btnUncheck.setWidth(30);
		btnCheck.setTitle("Marcar todos");
		btnCheck.setWidth(30);
		SelectionListener<ButtonEvent> listener = new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(ButtonEvent ce) {
				if (ce.getButton() == getButtonById(Dialog.OK) || 
						ce.getButton() == getButtonById(Dialog.CANCEL)) {
					hide();
					return;
				}
				for (ModelData m : tree.getStore().getAllItems()) {
					tree.setChecked(m, ce.getButton() == btnCheck);
				}
			}
		};
		btnUncheck.addSelectionListener(listener);
		btnCheck.addSelectionListener(listener);
		getButtonById(Dialog.OK).addSelectionListener(listener);
		getButtonById(Dialog.CANCEL).addSelectionListener(listener);
		getButtonBar().insert(btnUncheck, 0);
		getButtonBar().insert(btnCheck, 0);
		add(cp);	    	   				
	}
	
	public List<Integer>getSelection() {
		List<Integer> result = new ArrayList<Integer>();
		if (isRendered()) {
			selection.clear();
			for (ModelData m : tree.getCheckedSelection()) {
				if ( ((TreeFolder) m).isLeaf()) {
					if (tree.isChecked(m)) selection.add(m);
				}
			}
		}

		if (Tools.getLeafCount(treeFolder) == selection.size() && allowEmpty) return null;
		
		for (ModelData m : selection) {
			result.add((Integer) m.get("id"));
		}
		return result;
	}
	
	public String getSelectionAsString() {
		List<Integer> list = getSelection();
		if (list == null) return null;
		return list.toString().replaceAll("\\[|\\]", "");
	}

}
