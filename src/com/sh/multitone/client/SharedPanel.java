package com.sh.multitone.client;

import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import com.extjs.gxt.ui.client.Style.LayoutRegion;
import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.event.ComponentEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.util.Margins;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.ListView;
import com.extjs.gxt.ui.client.widget.Viewport;
import com.extjs.gxt.ui.client.widget.layout.BorderLayout;
import com.extjs.gxt.ui.client.widget.layout.BorderLayoutData;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.google.gwt.user.client.Command;
import com.google.gwt.user.client.Cookies;
import com.google.gwt.user.client.Timer;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.google.gwt.user.client.ui.Frame;
import com.sh.multitone.shared.User.UserRights;

public class SharedPanel extends Viewport {
	private final String COOKIE_NAME = "sp_" + Multitone.user.getIdUser() + "_width";

	private Timer timer;
	private BorderLayout vpLayout = new BorderLayout();
	
	private String url;
	private int fontWidthRatio = 5;
	private int fontMultiplier = 100;
	
	public SharedPanel() {
		addStyleName("custombg");
		setLayout(vpLayout);

		Multitone.svc.getConfig(Arrays.asList("sp.url", "sp.fontWidthRatio", "sp.fontMultiplier"), new AsyncCallback<Map<String,String>>() {
			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Falha ao obter configurações", caught);
			}

			@Override
			public void onSuccess(Map<String, String> result) {
				url = result.get("sp.url");
				try { fontWidthRatio = Integer.parseInt(result.get("sp.fontWidthRatio")); } catch (Exception e) { }
				try { fontMultiplier = Integer.parseInt(result.get("sp.fontMultiplier")); } catch (Exception e) { }
				render();
			}
		});
		
		addListener(Events.Detach, new Listener<ComponentEvent>() {
			@Override
			public void handleEvent(ComponentEvent be) {
				if (timer != null) {
					timer.cancel();
					timer = null;
				}
			}
		});
		
		setLayoutOnChange(true);
	}
	
	private void render() {		
		BorderLayoutData ld = new BorderLayoutData(LayoutRegion.CENTER);
		ld.setMargins(new Margins(0, 0, 0, 0));
		add(new Frame(url), ld);
		ld = new BorderLayoutData(LayoutRegion.EAST);
		ld.setMaxSize((int) (getWidth() * 2/3.));
		ld.setMargins(new Margins(0, 0, 0, 0));
		ld.setSplit(true);
		ld.setCollapsible(true);
		ld.setHideCollapseTool(true);
		String cookieValue = Cookies.getCookie(COOKIE_NAME);
		int oldWidth = 0;
		try { oldWidth = Integer.parseInt(cookieValue); } catch (Exception e) { }		
		ld.setSize(oldWidth <= 0 ? ld.getMinSize() : oldWidth);
		add(createMonitor(), ld);
		layout();					
	}
	
	private ContentPanel createMonitor() {
			
		final ContentPanel cp = new ContentPanel();
		cp.setHeadingHtml("Eventos Multitone");
		cp.setLayout(new FitLayout());

		final ListStore<ModelData> store = new ListStore<ModelData>();
		final ListView<ModelData> view = new ListView<ModelData>();
	    view.setTemplate(getTemplate(cp.getWidth(), fontWidthRatio, fontMultiplier));  
	    view.setStore(store);  
	    view.setItemSelector("div.menu-selection");
	    view.setBorders(false);

		cp.add(view);

		cp.addListener(Events.Resize, new Listener<ComponentEvent>() {
			@Override
			public void handleEvent(ComponentEvent be) {
				Tools.saveCookie(COOKIE_NAME, cp.getWidth() + "");
				view.setTemplate(getTemplate(cp.getWidth(), fontWidthRatio, fontMultiplier));
			}			
		});

		final Command getEvents = new Command() {	
			@Override
			public void execute() {
				Multitone.svc.getEventList(new AsyncCallback<List<BaseModel>>() {

					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Falha ao obter eventos", caught);
					}

					@Override
					public void onSuccess(List<BaseModel> result) {
						Iterator<BaseModel> it = result.iterator();
						while (it.hasNext()) {
							BaseModel model = it.next();
							if (!Multitone.user.getIdLocations().isEmpty() && !Multitone.user.getIdLocations().contains((Integer) model.get("bed.id_bed"))) {
								it.remove();
							} else if (Multitone.user.getUserRights() != UserRights.ADMIN && !Multitone.user.getIdEventTypes().contains((Integer) model.get("event_type.id_event_type"))) {
								it.remove();
							} 						
						}
						
						store.removeAll();
						store.add(result);
						
						if (result.isEmpty() && cp.isExpanded()) {
							vpLayout.collapse(LayoutRegion.EAST);
							vpLayout.hide(LayoutRegion.EAST);
						} else if (!result.isEmpty() && cp.isCollapsed()) {
							vpLayout.expand(LayoutRegion.EAST);	
							vpLayout.show(LayoutRegion.EAST);
						}
																	
						if (timer != null) timer.schedule(1000);
					}

				});  
			}
		};
		
		timer = new Timer() {			
			@Override
			public void run() {
				getEvents.execute();
			}
		};

		getEvents.execute();
		
		return cp;
	}
	
	private native String getTemplate(int maxWidth, int widthRatio, int multiplier) /*-{
	 var font1 = Math.floor(maxWidth * widthRatio / 100);
	 var font2 = Math.floor(font1 * multiplier / 100);
	 return ['<tpl for=".">', 
	 '<tpl for="bed">',
	 '<div class="shared-panel" style="background: {parent.event_type.background};">',
		 '<table>',
			 '<tr>',
			 '<td style="font-size: ' + font1 + 'px; color: {parent.event_type.color}" id="sp_location_{parent.id_event}" class="location" colspan="2">{wing}<br>{room}</td>',
			 '</tr>',
			 '<tr>',
			 '<td style="font-size: ' + font2 + 'px; color: {parent.event_type.color}" id="sp_event_{parent.id_event}" class="event">{parent.event_type.event_type}</td>',
			 '<td style="font-size: ' + font2 + 'px; color: {parent.event_type.color}" id="sp_time_{parent.id_event}" class="time">{parent.elapsed_t2}</td>',
			 '</tr>',
		 '</table>',
	 '</div>',
	 '</tpl>',
	 '</tpl>',  
	 '<div class="x-clear"></div>'].join(""); 		      
	}-*/;
	
}
