package com.sh.multitone.client.interfaces.centrak;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.Style.SelectionMode;
import com.extjs.gxt.ui.client.Style.SortDir;
import com.extjs.gxt.ui.client.data.BaseListLoader;
import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.data.ListLoadResult;
import com.extjs.gxt.ui.client.data.ListLoader;
import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.data.RpcProxy;
import com.extjs.gxt.ui.client.event.SelectionChangedEvent;
import com.extjs.gxt.ui.client.event.SelectionChangedListener;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.widget.Composite;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.Label;
import com.extjs.gxt.ui.client.widget.ListView;
import com.extjs.gxt.ui.client.widget.ListViewSelectionModel;
import com.extjs.gxt.ui.client.widget.button.ToggleButton;
import com.extjs.gxt.ui.client.widget.form.TextField;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.extjs.gxt.ui.client.widget.toolbar.ToolBar;
import com.google.gwt.user.client.Timer;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.CentrakMonitor;
import com.sh.multitone.shared.CentrakTag;
import com.sh.multitone.shared.CentrakTag.TagTypes;

public class EventsPanel extends Composite {
	private class FilterBar extends ToolBar {
		List<ToggleButton> buttons = new ArrayList<ToggleButton>();
		TextField<String> search = Tools.createTextField(null, null, true, false);
		public FilterBar() {
			super();

			add(new Label("&nbsp;"));
			setAlignment(HorizontalAlignment.CENTER);			
			ToggleButton first = new ToggleButton("Sem associação");
//			first.toggle(true);
			add(first);
			buttons.add(first);
			for (final TagTypes tt : TagTypes.values()) {
				final ToggleButton tb = new ToggleButton(tt.desc);
				tb.setData("type", tt);
				tb.toggle(true);
				add(tb);
				buttons.add(tb);
			}
			
			add(new Label("&nbsp;"));
			search.setEmptyText("Busca");
			add(search);
			layout();
		}
		
		private boolean isFiltered(TagTypes type, ModelData m) {
			for (ToggleButton tb : buttons) {
				if (tb.getData("type") == type) {
					if (!tb.isPressed()) return false;
				}
			}
			if (search.getValue() == null) return true;
			
			String query = search.getValue().trim().toLowerCase();
			String tagNum = m.get("tag") + "";
			if (tagNum.contains(query)) return true;
			String monitorNum = m.get("monitor") + "";
			if (monitorNum.contains(query)) return true;			
			CentrakTag tag = m.get("centrak_tag");
			if (tag != null && tag.getData().toLowerCase().contains(query)) return true;
			CentrakMonitor monitor = m.get("centrak_monitor");
			if (monitor != null && monitor.getData().toLowerCase().contains(query)) return true;
			if (monitor != null && monitor.getCentrakMonitor().toLowerCase().contains(query)) return true;
			return false;
		}
	}
	
	private ListLoader<ListLoadResult<BaseModel>> loader;
	Timer tmrTimer;
	private ListView<BaseModel> view;
	public EventsPanel(final boolean enableCheckout) {
		ContentPanel cp = new ContentPanel() {
			@Override
			public void onUnload() {
				tmrTimer.cancel();
				tmrTimer = null;
				super.onUnload();
			}
		};
		cp.setBodyBorder(true);
		cp.setFrame(true);
		cp.setHeaderVisible(false);
		cp.setLayout(new FitLayout());

		tmrTimer = new Timer() {							
			@Override
			public void run() {
				loader.load();
			}
		};

		final FilterBar filterBar = new FilterBar();
		
		RpcProxy<List<ModelData>> proxy = new RpcProxy<List<ModelData>>() {  
			@Override
			protected void load(Object loadConfig, final AsyncCallback<List<ModelData>> callback) {
				Multitone.svc.getActiveCentrakTags(new AsyncCallback<List<ModelData>>() {

					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Tags ativas", caught);
						callback.onFailure(caught);
					}

					@Override
					public void onSuccess(List<ModelData> result) {
						tmrTimer.schedule(1000);
						ListStore<ModelData> store = new ListStore<ModelData>();
						Iterator<ModelData> it = result.iterator();
						while (it.hasNext()) {
							ModelData m = it.next();
							CentrakTag tag = m.get("centrak_tag");
							
							CentrakMonitor monitor = m.get("centrak_monitor");
							String header = m.get("tag") + "@";
							header += monitor == null ? m.get("monitor") : monitor.getCentrakMonitor();
							String tagData = tag == null ? "Sem associação" : tag.getData();
							String monData = monitor == null ? "Sem localidade" : monitor.getData();

							m.set("css-class", "tag-none");
							if (tag != null) {
								if (tag.getStaffMemberId() != 0) {
									m.set("css-class", "tag-staff");
								} else if (tag.getAssetId() != 0) {
									m.set("css-class", "tag-asset");
								} else if (tag.getSurgeryId() != 0) {
									m.set("css-class", "tag-patient");
								}
							}
							
							m.set("header", header);
							m.set("tagData", tagData);
							m.set("monitorData", monData);
							
							if (tag == null && !filterBar.isFiltered(null, m)) {
								continue;
							} else if (tag != null) {
								if (tag.getStaffMemberId() != 0 && !filterBar.isFiltered(TagTypes.STAFF, m)) continue;
								if (tag.getAssetId() != 0 && !filterBar.isFiltered(TagTypes.ASSET, m)) continue;
								if (tag.getSurgeryId() != 0 && !filterBar.isFiltered(TagTypes.PATIENT, m)) continue;
							}
							
							store.add(m);
						}
						store.sort("epoch", SortDir.DESC);						
						if (result.isEmpty()) {
							view.el().setInnerHtml("Não foi detectado nenhuma tag ativa");
						}
						callback.onSuccess(store.getModels());
					}
				});  
			}  
		};  

		loader = new BaseListLoader<ListLoadResult<BaseModel>>(proxy);  
		final ListStore<BaseModel> store = new ListStore<BaseModel>(loader);  
		
		view = new ListView<BaseModel>();
		view.setTemplate(getTemplate());
		view.setBorders(false);  
		view.setStore(store);  
		view.setItemSelector("div.monitem");
		view.addStyleName("view-events");

		cp.add(view);
		cp.setTopComponent(filterBar);
		ListViewSelectionModel<BaseModel> selModel = new ListViewSelectionModel<BaseModel>();
		selModel.setSelectionMode(SelectionMode.SINGLE);
		selModel.addSelectionChangedListener(new SelectionChangedListener<BaseModel>() {			
			@Override
			public void selectionChanged(SelectionChangedEvent<BaseModel> se) {
				ModelData m = se.getSelectedItem();
				if (m == null) return;
				CentrakTag tag = m.get("centrak_tag");
				if (tag == null) return;				
				TagHistoryDialog d = new TagHistoryDialog(enableCheckout, tag);
				d.show();
			}
		});
		view.setSelectionModel(selModel);
		loader.load();		
		initComponent(cp);			
	}
	
	private native String getTemplate() /*-{ 
    return [
    '<tpl for=".">',
 		'<div class="monitem attendance centrak {css-class}">',
		    '<div class="montitle">',
			    '<span>{header}</span>',
			    '<span class="right">{elapsed}</span>',    
		    '</div>',
		    '<div class="moninner">',
			    '<table>',
				    '<tr class="even">', '<td>{tagData}</td>', '</tr>',
				    '<tr class="odd">', '<td>{monitorData}</td>', '</tr>',
			    '</table>',
			    '<div class="monbottom">',
				    '<span>{last_read}</span>',
				    '<tpl if="lbi==true">', 
				    '<span class="right"><image src="battery2.png" alt="Bateria baixa"/></span>',
				    '</tpl>',    
			    '</div>',
		    '</div>',
	    '</div>', 		
    '</tpl>',
    '<div class="x-clear"></div>'].join(""); 
  }-*/;
}