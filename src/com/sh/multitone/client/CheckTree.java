package com.sh.multitone.client;

import java.util.ArrayList;
import java.util.List;

import com.extjs.gxt.ui.client.Style.Scroll;
import com.extjs.gxt.ui.client.Style.SelectionMode;
import com.extjs.gxt.ui.client.data.BaseTreeModel;
import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.data.ModelIconProvider;
import com.extjs.gxt.ui.client.event.ComponentEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.TreePanelEvent;
import com.extjs.gxt.ui.client.store.TreeStore;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.treepanel.TreePanel;
import com.extjs.gxt.ui.client.widget.treepanel.TreePanel.CheckCascade;
import com.extjs.gxt.ui.client.widget.treepanel.TreePanel.CheckNodes;
import com.google.gwt.core.client.Scheduler;
import com.google.gwt.core.client.Scheduler.ScheduledCommand;
import com.google.gwt.core.shared.GWT;

public class CheckTree extends ContentPanel {
	public interface CheckTreeListener {
		public void locationChanged(CheckTree checkTree);
	}
	
	protected TreePanel<ModelData> tree;
	protected List<ModelData> selection = new ArrayList<ModelData>();	
	protected boolean leafSelection = true;
	protected String field;
	
	public CheckTree(final TreeStore<ModelData> store, String cookie, String field, ModelIconProvider<ModelData> iconProvider, final CheckTreeListener checkTreeListener) {
		this.field = field;
		
		setHeaderVisible(false);
		setWidth(190);
		setHeight(200);
		setScrollMode(Scroll.AUTO);
		
		final String cookieName = cookie + "_" + Multitone.user.getIdUser();
		final List<Integer> idList = Tools.getIdListFromCookie(cookieName);

		for (ModelData m : store.getAllItems()) {
			if (store.getChildCount(m) == 0 && (idList.isEmpty() || idList.contains( (Integer) m.get("id")))) {
				selection.add(m);
			}
		}
		GWT.log("SELECTION: " + selection.size());

		tree = new TreePanel<ModelData>(store);
		tree.setAutoExpand(true);
		tree.setCheckable(true);
		tree.setCheckNodes(CheckNodes.BOTH);
		tree.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);
		if (iconProvider != null) tree.setIconProvider(iconProvider);
		tree.setDisplayProperty("name");
		tree.setAutoLoad(true);

		final Listener<TreePanelEvent<ModelData>> checkChangedListener = new Listener<TreePanelEvent<ModelData>>() {
			@Override
			public void handleEvent(TreePanelEvent<ModelData> be) {
				if (!isRendered()) {
					return;
				}

				Tools.saveCookie(cookieName, getSelection());

				final BaseTreeModel tf = (BaseTreeModel) be.getItem();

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
				
				if (checkTreeListener != null) checkTreeListener.locationChanged(CheckTree.this);				
			}				
		};			

		tree.addListener(Events.Render, new Listener<ComponentEvent>() {
			@Override
			public void handleEvent(ComponentEvent be) {
				if (idList.isEmpty()) {
					tree.setCheckStyle(CheckCascade.CHILDREN);
					for (int i = 0; i < store.getChildCount(); i++) {
						tree.setChecked(store.getChild(i), true);
					}
				} else {
					tree.setCheckStyle(CheckCascade.PARENTS);
					tree.setCheckedSelection(selection);
					tree.setCheckStyle(CheckCascade.CHILDREN);
				}
				tree.addListener(Events.CheckChange, checkChangedListener);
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

		if (checkTreeListener != null && !selection.isEmpty()) {
			checkTreeListener.locationChanged(CheckTree.this);
		}

		add(tree);	    	   
	}

	public CheckTree(final TreeStore<ModelData> store, String cookie, ModelIconProvider<ModelData> iconProvider, final CheckTreeListener checkTreeListener) {
		this(store, cookie, null, iconProvider, checkTreeListener);
	}
	
	public List<Integer> getSelection() {
		List<Integer> result = new ArrayList<Integer>();
		if (tree.isRendered()) {
			selection.clear();
			for (ModelData m : tree.getCheckedSelection()) {
				if (leafSelection) {
					if ( ((BaseTreeModel) m).isLeaf()) {
						selection.add(m);
					}
				} else {
					if ( tree.getStore().getParent(m) == null) continue;
					selection.add(m);					
				}
			}
		}
		for (ModelData m : selection) {
			result.add((Integer) m.get("id"));
		}
		return result;
	}
	
	public String getFilter() {
		if (field == null) return null;
		
		List<Integer> sel = getSelection();
		if (sel.size() == tree.getStore().getAllItems().size() - 1) {
			return "";
		} else if (sel.size() == 0) {
			return null;
		}
		return field + " IN " + Tools.getQueryList(sel);		
	}
	
	public String getSelectionString() {
		return null;
	}
}

