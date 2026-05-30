package com.sh.multitone.client.interfaces.rauland.rtls;

import java.util.Iterator;
import java.util.List;

import com.extjs.gxt.ui.client.Style.SelectionMode;
import com.extjs.gxt.ui.client.data.BaseListLoader;
import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.data.ListLoadResult;
import com.extjs.gxt.ui.client.data.ListLoader;
import com.extjs.gxt.ui.client.data.RpcProxy;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.widget.Composite;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.ListView;
import com.extjs.gxt.ui.client.widget.ListViewSelectionModel;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.google.gwt.user.client.Timer;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;

public class EventsPanel extends Composite {
	private ListLoader<ListLoadResult<BaseModel>> loader;
	Timer tmrTimer;
	private ListView<BaseModel> view;
	public EventsPanel() {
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

		RpcProxy<List<BaseModel>> proxy = new RpcProxy<List<BaseModel>>() {  
			@Override
			protected void load(Object loadConfig, final AsyncCallback<List<BaseModel>> callback) {
				Multitone.svc.getEventList(new AsyncCallback<List<BaseModel>>() {

					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Atendimentos", caught);
						callback.onFailure(caught);
					}

					@Override
					public void onSuccess(List<BaseModel> result) {
						callback.onSuccess(result);
						tmrTimer.schedule(1000);
						Iterator<BaseModel> it = result.iterator();
						while (it.hasNext()) {
							BaseModel m = it.next();
							if (m.get("reader") == null) it.remove();
						}
						if (result.isEmpty())
							view.el().setInnerHtml("Não foi detectado nenhum evento");
					}
				});  
			}  
		};  

		loader = new BaseListLoader<ListLoadResult<BaseModel>>(proxy);  
		final ListStore<BaseModel> store = new ListStore<BaseModel>(loader);  
		
		view = new ListView<BaseModel>();
		view.setTemplate(getTemplate());
		view.getTemplate().setMaxDepth(10);
		view.setBorders(false);  
		view.setStore(store);  
		view.setItemSelector("div.monitem");
		view.addStyleName("view-events");

		cp.add(view);
		
		ListViewSelectionModel<BaseModel> selModel = new ListViewSelectionModel<BaseModel>();
		selModel.setSelectionMode(SelectionMode.SINGLE);
		view.setSelectionModel(selModel);
		loader.load();		
		initComponent(cp);			
	}
	
	private native String getTemplate() /*-{ 
    return [
    '<tpl for=".">',
    '<tpl for="bed">',
		'<div class="monitem attendance" style="border-color: {parent.event_type.background}">',
		    '<div class="montitle" style="background: {parent.event_type.background}">',
			    '<span style="color:{parent.event_type.color}">{wing}-{room}:{bed}</span>',
			    '<span class="right" style="color:{parent.event_type.color}">{parent.elapsed_t2}</span>',    
		    '</div>',
		    '<div class="moninner">',
			    '<table>',
				    '<tpl for="parent.attendances">',
				    '<tpl for="card">',
				    '<tpl if="badge == null">',	
				    '<tr class="{[xindex % 2 === 0 ? "even" : "odd"]}">',
					    '<td>{card}</td>',
					    '<td>{staff_member}</td>',
					    '<td class="right">{elapsed_time}</td>',
				    '</tr>',
				    '</tpl>',
				    '<tpl if="badge != null">',
				    '<tpl for="badge">',
				    '<tr class="{[xindex % 2 === 0 ? "even" : "odd"]}">',
					    '<td>{badge}</td>',
					    '<td>{badge_name}</td>',
					    '<td class="right">{parent.elapsed_time}</td>',
				    '</tr>',
				    '</tpl>',
				    '</tpl>',
				    '</tpl>',
				    '</tpl>',
			    '</table>',
		    '</div>',
		    '<div class="montitle" style="background: {parent.event_type.background}">',
		    	'<tpl if="parent.tap_active">',
		    	'<span class="tap" style="color:{parent.event_type.color}">★</span>',
		    	'</tpl>',
			    '<span style="color:{parent.event_type.color}">{parent.event_type.event_type}</span>',
			    '<span class="right" style="color:{parent.event_type.color}">{parent.elapsed_t1}</span>',    
		    '</div>',
	    '</div>', 		
    '</tpl>',
    '</tpl>',
    '<div class="x-clear"></div>'].join(""); 
  }-*/;

}