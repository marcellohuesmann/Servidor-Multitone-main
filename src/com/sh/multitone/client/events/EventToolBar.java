package com.sh.multitone.client.events;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.Style.IconAlign;
import com.extjs.gxt.ui.client.Style.SortDir;
import com.extjs.gxt.ui.client.core.Template;
import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.data.ModelIconProvider;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.FieldEvent;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.store.Store;
import com.extjs.gxt.ui.client.store.StoreFilter;
import com.extjs.gxt.ui.client.store.TreeStore;
import com.extjs.gxt.ui.client.util.IconHelper;
import com.extjs.gxt.ui.client.util.Util;
import com.extjs.gxt.ui.client.widget.Component;
import com.extjs.gxt.ui.client.widget.WidgetComponent;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.form.ComboBox;
import com.extjs.gxt.ui.client.widget.form.ComboBox.TriggerAction;
import com.extjs.gxt.ui.client.widget.menu.AdapterMenuItem;
import com.extjs.gxt.ui.client.widget.menu.Menu;
import com.extjs.gxt.ui.client.widget.toolbar.ToolBar;
import com.google.gwt.core.client.GWT;
import com.google.gwt.event.dom.client.ClickEvent;
import com.google.gwt.event.dom.client.ClickHandler;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.google.gwt.user.client.ui.AbstractImagePrototype;
import com.google.gwt.user.client.ui.Label;
import com.sh.multitone.client.CheckTree;
import com.sh.multitone.client.CheckTree.CheckTreeListener;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.EventType;
import com.sh.multitone.shared.KeyValueModel;
import com.sh.multitone.shared.SimulData;
import com.sh.multitone.shared.TreeFolder;
import com.sh.multitone.shared.User.UserRights;

public class EventToolBar extends ToolBar {
	private class LocationTree extends CheckTree {
		public LocationTree(final TreeStore<ModelData> store, final CheckTreeListener listener) {
			super(store, "gc_event_locations", new ModelIconProvider<ModelData>() {			
				@Override
				public AbstractImagePrototype getIcon(ModelData model) {
					if (store.getParent(model) == null) {
						return IconHelper.createPath(GWT.getHostPageBaseURL() + "building.png");
					} else {
						return IconHelper.createPath(GWT.getHostPageBaseURL() + "wing.png");
					}  
				}
			}, listener);
			leafSelection = false;
		}

		@Override
		public String getSelectionString() {			
			String result = "";
			int wings = 0;
			List<Integer> buildings = new ArrayList<Integer>();

			List<ModelData> sel;
			if (isRendered()) {
				sel = new ArrayList<ModelData>();				
				for (ModelData m : tree.getCheckedSelection()) {
					if ( tree.getStore().getParent(m) == null) continue;
					sel.add(m);					
				}
			} else {
				sel = selection;
			}

			for (ModelData m : sel) {
				TreeFolder w = (TreeFolder) m; 
				TreeFolder b = (TreeFolder) w.getParent();
				wings++;
				if (!buildings.contains((Integer) b.get("id"))) {
					buildings.add((Integer) b.get("id"));
				}
			}
			if (wings > 0) {
				if (wings < 3) {
					Iterator<ModelData> it = sel.iterator();
					while (it.hasNext()) {
						TreeFolder tf = (TreeFolder) it.next();
						result += /*tf.getParent().get("name") + "/" +*/ tf.getName();
						if (it.hasNext()) {
							result += ",";
						}
					}
				} else {
					result = wings + " alas em " + 
							(buildings.size() == 1 ? "1 unidade" : buildings.size() + " unidades");
				}
			}
			return result.isEmpty() ? "Selecione uma localidade" : result;
		}
	}

	private Button btnLocation;
	private ComboBox<ModelData> cboBeds;
	private ComboBox<EventType> cboEvents;
	private Button btnGenerate;
	private Button btnFinish;
	private Button btnSimulTap;
	private Button btnCancelTap;
	private SimulData data;
	private List<Integer> categoriesFilter;
	private List<Label> preferredEvents = new ArrayList<Label>();

	public EventToolBar() {		

		setAlignment(HorizontalAlignment.CENTER);	

		btnLocation = new Button("Selecione uma localidade");
		btnLocation.setIcon(IconHelper.create("wing.png"));
		btnLocation.setIconAlign(IconAlign.LEFT);
		btnLocation.setWidth(200);
		add(btnLocation);

		final ListStore<ModelData> storeBeds = new ListStore<ModelData>();
		cboBeds = new ComboBox<ModelData>();
		cboBeds.setStore(storeBeds);
		cboBeds.setDisplayField("name");
		cboBeds.setTriggerAction(TriggerAction.ALL);
		cboBeds.setForceSelection(true);
		//		cboBeds.setEditable(false);
		cboBeds.setAutoValidate(true);
		cboBeds.setEmptyText("Selecione um leito");
		add(cboBeds);

		final ListStore<EventType> storeEvents = new ListStore<EventType>();
		cboEvents = new ComboBox<EventType>();
		cboEvents.setStore(storeEvents);
		cboEvents.setDisplayField("event_type");
		cboEvents.setTriggerAction(TriggerAction.ALL);
		cboEvents.setForceSelection(true);
		cboEvents.setEditable(false);
		cboEvents.setEmptyText("Selecione um evento");
		add(cboEvents);

		btnGenerate = new Button("", new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(ButtonEvent ce) {
				btnGenerate.setEnabled(false);
				Multitone.svc.generateEvent(getBedId(), cboEvents.getValue().getIdEventType(), new AsyncCallback<Void>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Gerar evento", caught);
						btnGenerate.setEnabled(true);
					}

					@Override
					public void onSuccess(Void result) {
						btnGenerate.setEnabled(true);
					}
				});
			}
		});
		btnGenerate.setIcon(IconHelper.create("event-generate.png"));
		btnGenerate.setTitle("Gerar evento");
		add(btnGenerate);

		btnFinish = new Button("", new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(ButtonEvent ce) {
				btnFinish.setEnabled(false);
				Multitone.svc.finishEvent(getBedId(), cboEvents.getValue().getIdEventType(), new AsyncCallback<Void>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Finalizar evento", caught);
						btnFinish.setEnabled(true);
					}

					@Override
					public void onSuccess(Void result) {
						btnFinish.setEnabled(true);
					}
				});
			}
		});
		btnFinish.setIcon(IconHelper.create("event-finish.png"));
		btnFinish.setTitle("Finalizar evento");
		add(btnFinish);


		btnSimulTap = new Button("", new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(ButtonEvent ce) {
				btnSimulTap.setEnabled(false);
				Multitone.svc.simulTapEvent(getBedId(), cboEvents.getValue().getIdRauland(), false, new AsyncCallback<Void>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Gerar evento Rauland", caught);
						btnSimulTap.setEnabled(true);
					}

					@Override
					public void onSuccess(Void result) {
						btnSimulTap.setEnabled(true);
					}
				});
			}
		});
		btnSimulTap.setIcon(IconHelper.create("rauland-generate.png"));
		btnSimulTap.setTitle("Gerar evento Rauland");
		btnCancelTap = new Button("", new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(ButtonEvent ce) {
				btnCancelTap.setEnabled(false);
				Multitone.svc.simulTapEvent(getBedId(), cboEvents.getValue().getIdRauland(), true, new AsyncCallback<Void>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Cancelar evento Rauland", caught);
						btnCancelTap.setEnabled(true);
					}

					@Override
					public void onSuccess(Void result) {
						btnCancelTap.setEnabled(true);
					}
				});
			}
		});
		btnCancelTap.setIcon(IconHelper.create("rauland-cancel.png"));
		btnCancelTap.setTitle("Cancelar evento Rauland");
		if (Multitone.session.isRauland() && (Multitone.user.getUserRights() == UserRights.ADMIN || Multitone.user.getUserRights() == UserRights.GESTOR)) {
			add(btnSimulTap);
			add(btnCancelTap);
		}		

		Listener<FieldEvent> listener = new Listener<FieldEvent>() {
			@Override
			public void handleEvent(FieldEvent be) {
				checkButtons();
			}
		};

		cboEvents.addListener(Events.Select, listener);
		cboEvents.addListener(Events.Blur, listener);
		cboBeds.addListener(Events.Select, listener);
		cboBeds.addListener(Events.Blur, listener);

		setEnabled(false);

		Multitone.svc.getSimulData(new AsyncCallback<SimulData>() {
			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Simular eventos - dados de configuração", caught);
			}

			@Override
			public void onSuccess(final SimulData result) {
				data = result;
				storeEvents.add(result.events);
				storeEvents.sort("event_type", SortDir.ASC);				
				storeEvents.addFilter(new StoreFilter<EventType>() {					
					@Override
					public boolean select(Store<EventType> store, EventType parent, EventType item, String property) {	
						if (!property.equals("id_event_category") || categoriesFilter == null)
							return true;
						return categoriesFilter.contains(item.getIdEventCategory());							
					}
				});

				List<Integer> catFilter = new ArrayList<Integer>();
				for (KeyValueModel kv : result.categoryFilters) {
					catFilter.add(kv.getKey());
				}
				filterCategories(catFilter);

				final Menu menu = new Menu();
				TreeStore<ModelData> store = new TreeStore<ModelData>();
				for (int i = 0; i < result.beds.getChildCount(); i++) {
					TreeFolder tf = (TreeFolder) result.beds.getChild(i);
					store.add(tf,false);
					for (int x = 0; x < tf.getChildCount(); x++) {
						TreeFolder leaf = (TreeFolder) tf.getChild(x); 
						store.add(tf, leaf, false);
					}
				}
				final LocationTree ct = new LocationTree(store, new CheckTreeListener() {					
					@Override
					public void locationChanged(CheckTree checkTree) {
						btnLocation.setHtml(checkTree.getSelectionString());
						cboBeds.setValue(null);
						List<Integer> wings = checkTree.getSelection();
						storeBeds.removeAll();
						for (int i = 0; i < result.beds.getChildCount(); i++) {
							TreeFolder building = (TreeFolder) result.beds.getChild(i);
							for (int x = 0; x < building.getChildCount(); x++) {
								TreeFolder wing = (TreeFolder) building.getChild(x);
								if (!wings.contains((Integer) wing.get("id"))) {
									continue;
								}
								storeBeds.add(wing.getChildren());
							}
						}
						checkButtons();
					}
				});
				AdapterMenuItem ami = new AdapterMenuItem(ct);
				ami.setNeedsIndent(false);
				menu.add(ami);				
				btnLocation.setMenu(menu);

				setEnabled(true);
				checkButtons();			
			}
		});		
	}

	private native String getTemplate() /*-{
	    return [
	    '<span class="mon-btn" style="background: {background}; color: {color}">{event_type}</span>'
	    ].join("");
  	}-*/;
	
	public void filterCategories(List<Integer> filter) {
		if (categoriesFilter == null) {
			categoriesFilter = new ArrayList<Integer>();
		} else {
			categoriesFilter.clear();
		}
		categoriesFilter.addAll(filter);
		cboEvents.getStore().applyFilters("id_event_category");
		cboEvents.setValue(null);
		cboEvents.setStore(cboEvents.getStore());

		boolean cont = true;
		while (cont) {
			cont = false;
			for (int i = 0; i < getItemCount(); i++) {
				Component c = getItem(i);
				if (c instanceof WidgetComponent) {
					remove(c);
					cont = true;
					break;
				}
			}
		}
		preferredEvents.clear();		
		Template tpl = new Template(getTemplate());
		for (final EventType e : cboEvents.getStore().getModels()) {
			if (e.getPreferred()) {
				final Label l = new Label(e.getEventType());
				tpl.overwrite(l.getElement(), Util.getJsObject(e));
				add(new WidgetComponent(l));
				l.addClickHandler(new ClickHandler() {					
					@Override
					public void onClick(ClickEvent arg0) {
						if (l.getStyleName().contains("disabled")) {
							return;
						}
						cboEvents.setValue(e);
						checkButtons();
						l.removeStyleName("enabled");
						l.addStyleName("disabled");
						Multitone.svc.generateEvent(getBedId(), e.getIdEventType(), new AsyncCallback<Void>() {
							@Override
							public void onFailure(Throwable caught) {
								Tools.handleException("Gerar evento", caught);
								l.removeStyleName("disabled");
								l.addStyleName("enabled");
							}

							@Override
							public void onSuccess(Void result) {
								l.removeStyleName("disabled");
								l.addStyleName("enabled");
							}
						});
					}
				});
				preferredEvents.add(l);
			}					
		}		
		setEnabled(true);
		checkButtons();
	}

	private Integer getBedId() {
		ModelData m = cboBeds.getValue();
		return m == null ? null : (Integer) m.get("id");
	}

	private void checkButtons() {
		Integer bedId = getBedId();
		btnGenerate.setEnabled(bedId != null && cboEvents.getValue() != null);
		btnFinish.setEnabled(bedId != null && cboEvents.getValue() != null);
		btnSimulTap.setEnabled(bedId != null && cboEvents.getValue() != null && cboEvents.getValue().getIdRauland() != null);
		btnCancelTap.setEnabled(btnSimulTap.isEnabled());
		for (Label l : preferredEvents) {
			l.removeStyleName("disabled");
			l.removeStyleName("enabled");
			l.addStyleName(bedId == null ? "disabled" : "enabled");
		}
	}

	public void setSelection(int bedId, int eventTypeId) {
		ModelData bed = cboBeds.getStore().findModel("id", bedId);
		if (bed != null) {
			cboBeds.setValue(bed);
		}
		EventType event = cboEvents.getStore().findModel("id_event_type", eventTypeId);
		if (event != null) {
			cboEvents.setValue(event);
		}
		checkButtons();
	}
}
