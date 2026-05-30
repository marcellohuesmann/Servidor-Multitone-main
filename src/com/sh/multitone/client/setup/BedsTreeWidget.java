package com.sh.multitone.client.setup;

import java.util.List;

import com.extjs.gxt.ui.client.Style.Scroll;
import com.extjs.gxt.ui.client.Style.SelectionMode;
import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.data.ModelIconProvider;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.FieldEvent;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.SelectionChangedEvent;
import com.extjs.gxt.ui.client.event.SelectionChangedListener;
import com.extjs.gxt.ui.client.store.Store;
import com.extjs.gxt.ui.client.store.StoreFilter;
import com.extjs.gxt.ui.client.store.TreeStore;
import com.extjs.gxt.ui.client.util.IconHelper;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.form.TextField;
import com.extjs.gxt.ui.client.widget.treepanel.TreePanel;
import com.google.gwt.core.client.GWT;
import com.google.gwt.user.client.ui.AbstractImagePrototype;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.TreeFolder;

public class BedsTreeWidget extends ContentPanel {

	public interface BedSelectionListener {
		void bedSelected(int id, String bed);
	}
	
	private Integer bedId = null;
	private String bed = null;
	private TreePanel<ModelData> tree;
	private TreeFolder beds;
	
	public BedsTreeWidget(final TreeFolder beds, final Integer selectedId, final BedSelectionListener listener) {
		this.beds = beds;
		
		setHeaderVisible(false);

		final TreeStore<ModelData> store = new TreeStore<ModelData>();				

		tree = new TreePanel<ModelData>(store);
		tree.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);
		tree.setDisplayProperty("name");
		tree.setAutoExpand(true);
		tree.setIconProvider(new ModelIconProvider<ModelData>() {			
			@Override
			public AbstractImagePrototype getIcon(ModelData model) {
				if (store.getChildCount(model) == 0) {
					return IconHelper.createPath(GWT.getHostPageBaseURL() + "bed.png");
				} else if (store.getParent(model) == null) {
					return IconHelper.createPath(GWT.getHostPageBaseURL() + "building.png");
				} else {
					return IconHelper.createPath(GWT.getHostPageBaseURL() + "wing.png");
				}
			}
		});
		
		tree.getSelectionModel().addSelectionChangedListener(new SelectionChangedListener<ModelData>() {			
			@Override
			public void selectionChanged(SelectionChangedEvent<ModelData> se) {
				TreeFolder folder = (TreeFolder) tree.getSelectionModel().getSelectedItem();
				if (folder == null || !folder.isLeaf()) {
					bedId = null;
					bed = null;
				} else {
					bedId = folder.get("id");
					bed = folder.get("wing") + "-" + folder.get("name");
					listener.bedSelected(bedId, bed);
				}
			}
		});
		final TextField<String> filter = Tools.createTextField(null, null, true, false);
		filter.setEmptyText("Localizar");
		filter.setAutoWidth(true);
		filter.addStyleName("dropdown-filter");
		filter.setAutoValidate(true);
				
		final List<ModelData> all = store.getAllItems();
		Listener<FieldEvent> filterChanged = new Listener<FieldEvent>() {
			@Override
			public void handleEvent(FieldEvent be) {
				String match = filter.getValue();
				if (match == null || match.isEmpty()) return;
				for (ModelData a : all) {
					String s = a.get("name").toString().toLowerCase();
					if (s.contains(match.toLowerCase())) {
						tree.scrollIntoView(a);
						tree.getSelectionModel().setFiresEvents(false);
//						tree.getSelectionModel().select(a, false);
//						tree.getSelectionModel().deselect(a);
						tree.getSelectionModel().setFiresEvents(true);
						break;
					}
				}
			}
		}; 
		
		filter.addListener(Events.Valid, filterChanged);
		filter.addListener(Events.Invalid, filterChanged);				
		
		store.addFilter(new StoreFilter<ModelData>() {			
			@Override
			public boolean select(Store<ModelData> s, ModelData parent, ModelData item, String property) {
				String match = filter.getValue();
				if (match == null || match.isEmpty()) return true;
				match = match.toLowerCase();
				ModelData building = null;
				ModelData wing = null;
				ModelData bed = null;
				if (store.getChildCount(item) == 0) {
					bed = item;
					wing = store.getParent(item).get(property);
					building = store.getParent(wing);
					GWT.log("BED");
					GWT.log(building.get("name").toString() + " | " + wing.get("name").toString() + " " + bed.get("name").toString());
				} else if (store.getParent(item) == null) {
					GWT.log("BUILDING");
					building = item;
					GWT.log(building.get("name").toString());
				} else {
					GWT.log("WING");
					building = store.getParent(item);
					wing = item;
					GWT.log(building.get("name").toString() + " | " + wing.get("name").toString());
				}
				
				return (building != null && building.get("name").toString().toLowerCase().contains(match)) ||
						(wing != null && wing.get("name").toString().toLowerCase().contains(match)) ||
						(bed != null && bed.get("name").toString().toLowerCase().contains(match));
			}
		});
				
		setTopComponent(filter);
		add(tree);	    	   
	
		store.add(beds.getChildren(), true);
//		tree.expandAll();

//		setLayout(new FitLayout());
//		setWidth(190);
		setHeight(200);
		setScrollMode(Scroll.AUTO);

		setBedId(selectedId);	
	}

	public void setBedId(Integer selectedId) {
		for (int i = 0; i < beds.getChildCount(); i++) {
			TreeFolder building = (TreeFolder) beds.getChildren().get(i);
			for (int x = 0; x < building.getChildCount(); x++) {
				TreeFolder wing = (TreeFolder) building.getChildren().get(x);
				for (int y = 0; y < wing.getChildCount(); y++) {
					TreeFolder leaf = (TreeFolder) wing.getChildren().get(y);
					if (leaf.get("id") == selectedId) {
						tree.getSelectionModel().select(leaf, false);
						tree.scrollIntoView(leaf);
						break;
					}
				}
			}
		}
	}
		
	public Integer getBedId() {
		return bedId;
	}

	public String getBed() {
		return bed;
	}
}
