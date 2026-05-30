package com.sh.multitone.client.surgery;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;

import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.event.BaseEvent;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.SelectionChangedEvent;
import com.extjs.gxt.ui.client.event.SelectionChangedListener;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.store.Store;
import com.extjs.gxt.ui.client.store.StoreEvent;
import com.extjs.gxt.ui.client.util.IconHelper;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.Info;
import com.extjs.gxt.ui.client.widget.InfoConfig;
import com.extjs.gxt.ui.client.widget.MessageBox;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.form.ComboBox;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.google.gwt.core.client.JavaScriptObject;
import com.google.gwt.core.client.JsArray;
import com.google.gwt.core.client.JsArrayMixed;
import com.google.gwt.core.client.JsArrayString;
import com.google.gwt.core.shared.GWT;
import com.google.gwt.i18n.client.DateTimeFormat;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.client.calendar.CalendarWidget;
import com.sh.multitone.client.calendar.Event;
import com.sh.multitone.shared.DateInterval;
import com.sh.multitone.shared.KeyValueModel;
import com.sh.multitone.shared.Surgery;
import com.sh.multitone.shared.Surgery.SurgeryStates;
import com.sh.multitone.shared.SurgeryConfig;
import com.sh.multitone.shared.SurgeryMap;
import com.sh.multitone.shared.SurgeryMap.SurgeryMapStates;
import com.sh.multitone.shared.SurgeryMilestone.SurgeryMilestoneStates;
import com.sh.multitone.shared.SurgeryRoomInfo;

public abstract class AbstractSurgeryMapPanel extends ContentPanel { 

	protected static final DateTimeFormat DTF_IN = DateTimeFormat.getFormat("yyyy-MM-dd'T'HH:mm:ss");
	protected static final DateTimeFormat DTF_OUT = DateTimeFormat.getFormat("HH:mm");

	protected SurgeryConfig config;
	protected SurgeryMap map;
	protected CalendarWidget cal;
	protected ListStore<ModelData> store;
	protected Button clear;
	protected ComboBox<ModelData> search = createSearchCombo();
	
	private static final boolean LOG = false;
	public AbstractSurgeryMapPanel() {
		setHeaderVisible(false);
		setFrame(false);
		setLayout(new FitLayout());
								
		Multitone.svc.getSurgeryConfig(new AsyncCallback<SurgeryConfig>() {
			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Falha ao obter configurações", caught);
			}

			@Override
			public void onSuccess(SurgeryConfig result) {
				config = result;
				
				if (config.getRooms().isEmpty()) {
					MessageBox.info("Falha ao obter configurações", "Não existem salas configuradas para este Centro Cirúrgico", null);
					return;
				}
				config.getRooms().add(0, new KeyValueModel(0, "AGENDA"));
				
				JsArrayString resourceIds = JavaScriptObject.createArray().cast();				
				for (KeyValueModel kvm : config.getRooms()) {
					resourceIds.push(kvm.getKey() + "");
				}
				
				cal = new CalendarWidget(config.getRooms(), new ArrayList<Event>());						
				
				surgeryConfigReceived();
			}
		});	
	}

	protected abstract void surgeryConfigReceived();
	protected abstract void marksApplied();	
	
	protected void mergeRoomInfo() {
		if (config == null) return;
		if (map == null) {
			for (KeyValueModel room : config.getRooms()) {
				room.set("room_info", null);
			}
		} else {
			Iterator<Entry<Integer, SurgeryRoomInfo>> it = map.getRoomInfo().entrySet().iterator();
			KeyValueModel room = null;
			while (it.hasNext()) {
				Entry<Integer, SurgeryRoomInfo> e = it.next();
				if (null == (room = config.getRoomById(e.getKey()))) continue;
				room.set("room_info", e.getValue());
			}
		}
		if (cal.isSetupMode()) {
			cal.setAgentReadOnly(map == null ? false : map.getState() != SurgeryMapStates.EDITING);
		}
		cal.rerenderResources();
	}
	
	protected void renderCalendar(List<Event> events) {		
		JsArrayMixed batch = JavaScriptObject.createArray().cast();
		cal.batchAddEvents(batch, events);
		cal.processBatch(batch);
		applyMarks(markOverlapped());
//		cal.scrollTop();
	}
		
	protected List<Event> getEvents(String room, List<Event> events) {
		List<Event> list = new ArrayList<Event>();
		for (Event e : events) {
			if (e.getResourceId().equals(room)) {
				list.add(e);
			}
		}
		Collections.sort(list, new Comparator<Event>() {
			@Override
			public int compare(Event o1, Event o2) {
				return o1.getStart().compareTo(o2.getStart());
			}
		});
		return list;
	}	
			
	protected void displayToast(String text) {
		InfoConfig config = new InfoConfig("Mapa de Cirurgias", 
				"<strong>" + text + "</strong>");
		config.display = 5000;
		config.height = 50;
		Info.display(config);		
	}
	
	protected List<Event> getEvents(String room) {
		List<Event> list = new ArrayList<Event>();
		JsArray<Event> events = cal.getEvents();
		
		for (int i = 0; i < events.length(); i++) {
			Event e = events.get(i);
			if (e.getResourceId().equals(room)) {
				list.add(e);
			}
		}
		
		Collections.sort(list, new Comparator<Event>() {
			@Override
			public int compare(Event o1, Event o2) {
				return o1.getStart().compareTo(o2.getStart());
			}
			
		});
		
		return list;
	}	
   
	protected void applyMarks(Map<Event, String> marks) {		
		JsArrayMixed batch = JavaScriptObject.createArray().cast();
		cal.batchApplyMarks(batch, marks);
		cal.processBatch(batch);
		marksApplied();
	}
	
	protected boolean overlaps(Surgery a, Surgery b) {
		if (a == b) return false;
		if (a.getId() == b.getId()) return false;
		if (b.getDelayState() != SurgeryMilestoneStates.IDLE) return false;
		try {
			DateTimeFormat dtf = DateTimeFormat.getFormat("yyyy-MM-dd'T'HH:mm:ss");
			Date a0 = dtf.parse(a.getStart());
			Date a1 = dtf.parse(a.getEnd());
			Date b0 = dtf.parse(b.getStart());
			Date b1 = dtf.parse(b.getEnd());
			boolean o = (a0.getTime() >= b0.getTime() && a0.getTime() <= b1.getTime()) || 
						(b0.getTime() >= a0.getTime() && b0.getTime() <= (a1.getTime()));  
			DateTimeFormat d = DateTimeFormat.getFormat("HH:mm:ss");
			log(a.getMvId() + " " + d.format(a0) + "-" + d.format(a1) + 
					(o ? " OVERLAPS " : " DOES NOT OVERLAPS ")  +
					b.getMvId() + " " + d.format(b0) + "-" + d.format(b1));
			if (!o) {
				int gapMilliseconds = config.getMinGapMinutes() * 60 * 1000;
				if (a.getState() != SurgeryStates.EXECUTED) {															
					if (a0.getTime() < b0.getTime()) {
						if (b0.getTime() - a1.getTime() < gapMilliseconds) {
							log("DOES NOT OVERLAP BUT NO ROOM FOR CLEANING");
							return true;
						}
					} else {
						if (a0.getTime() - b1.getTime() < gapMilliseconds) {
							log("DOES NOT OVERLAP BUT NO ROOM FOR CLEANING");
							return true;
						}
					}
				}
			}
			return o;
		} catch (Exception e) {
			log(e.getMessage());
			return false;
		}
	}
	
	protected String getCurrentColor(Surgery s) {
		if (s.getState() == SurgeryStates.PENDING) {
			return config.getPendingColor();
		} else if (s.getState() == SurgeryStates.EXECUTED) {
			return config.getFinishedColor();
		} else {
			switch (s.getDelayState()) {
			case IDLE:
				return config.getSavedColor();
			case ON_TIME:
				return config.getOnTimeColor();
			case DELAY:
				return config.getDelayColor();
			case ALARM:
				return config.getCriticalDelayColor();
			default:
				return "#FFFFFF";
			}
		}
	}
	
	protected Map<Event,String> markOverlapped() {
		Map<Event,String> map = new HashMap<Event,String>();
		for (KeyValueModel r : config.getRooms()) {
			map.putAll(markOverlapped(r.getKey() + ""));			
		}
		return map;
	}
		
	protected Map<Event,String> markOverlapped(String resourceId) {
		Map<Event,String> colorMap = new HashMap<Event,String>();

		List<Event> list = getEvents(resourceId);

		if (resourceId.equals("0")) {
			for (Event e : list) {
				colorMap.put(e, config.getPendingColor());
			}
			return colorMap;
		}
		
		for (Event e : list) {
			Surgery s = getSurgeryFromEvent(e);
			switch (s.getState()) {
			case EXECUTED:
				colorMap.put(e, config.getFinishedColor());
				break;
			case PENDING:
				colorMap.put(e, config.getPendingColor());
				break;
			case CONFIGURED:
				switch (s.getDelayState()) {
				case IDLE:
					colorMap.put(e, config.getSavedColor());
					break;					
				case ON_TIME:
					colorMap.put(e, config.getOnTimeColor());
					break;
				case DELAY:
					colorMap.put(e, config.getDelayColor());
					break;
				case ALARM:
					colorMap.put(e, config.getCriticalDelayColor());
					break;
				default:
					colorMap.put(e, "#FFFFFF");
					break;				
				}
				break;
			case CANCELED:
			case TRANSFERRED:
			default:
				colorMap.put(e, "#FFFFFF");
				break;
			}
		}
		
		for (int i = 0; i < list.size() - 1; i++) {
			Event e1 = list.get(i);
			Event e2 = list.get(i+1);
			Surgery s1 = getSurgeryFromEvent(e1);
			Surgery s2 = getSurgeryFromEvent(e2);
			if (overlaps(s1,s2)) {
				if (s1.getState() != SurgeryStates.EXECUTED && s1.getDelayState() == SurgeryMilestoneStates.IDLE) {
					colorMap.put(e1, config.getOverlappedColor());
				}
				if (s2.getState() != SurgeryStates.EXECUTED && s2.getDelayState() == SurgeryMilestoneStates.IDLE) {
					colorMap.put(e2, config.getOverlappedColor());
				}
			}
		}		
		return colorMap;
	}

	protected Surgery getSurgeryFromEvent(Event e) {
		return map.getSurgeryFromMvId(e.getMvId());
	}
	
	protected native JavaScriptObject createPendingStep(String initials, String desc) /*-{
		return { initials: initials, desc: desc }
	}-*/;

	protected native JavaScriptObject createTag(int id, String tag, String desc) /*-{
		return { id: id, tag: tag, desc: desc };
	}-*/;
	
	private void log(String text) {
		if (LOG) GWT.log(text);
	}

	public void updateStore(boolean operation) {
		store.removeAll();
		if (map == null) return;
		for (Surgery surgery : map.getSurgeries()) {
			GWT.log("Processing: " + surgery.getMvId());
			BaseModel model = new BaseModel();
			model.set("mv", surgery.getMvId());
			model.set("room", config.getRoomLabelById(surgery.getBedId()));
			DateInterval interval = operation ? surgery.getCurrentInterval() : surgery.getSetupInterval();
			model.set("interval", DTF_OUT.format(DTF_IN.parse(interval.getStartDate())) + "-" + 
								DTF_OUT.format(DTF_IN.parse(interval.getEndDate())));
			model.set("surgeon", surgery.getSurgeon());
			model.set("surgery", surgery.getSurgery());
			model.set("patient", surgery.getPatient());
			store.add(model);
		}		
	}	

	protected ComboBox<ModelData> createSearchCombo() {
		clear = new Button();
		clear.setIcon(IconHelper.create("ext-gwt/themes/access/images/panel/tool-close.gif"));
		clear.setTitle("Limpar filtro");
//		clear.setEnabled(false);
		
		store = new ListStore<ModelData>() {
			@Override
			protected boolean isFiltered(ModelData item, String property) {
				String mv = item.get("mv").toString();
				String patient = item.get("patient").toString().toUpperCase();
				String surgery = item.get("surgery").toString().toUpperCase();
				String surgeon = item.get("surgeon").toString().toUpperCase();
				String search = filterBeginsWith.toUpperCase().toUpperCase();
				return !(mv.contains(search) ||
						patient.contains(search) ||
						surgery.contains(search) ||
						surgeon.contains(search));
			}
		};

		final ComboBox<ModelData> combo = new ComboBox<ModelData>();
		combo.setAutoValidate(true);
		combo.setTitle("Procurar cirurgia");
		combo.setEmptyText("Aviso, paciente, cirurgia ou cirurgião");
		combo.setItemSelector("div.surgery-result");  
		combo.setTemplate(getSurgeryTemplate());  
		combo.setStore(store);  		
		combo.setHideTrigger(true);
		combo.setMinChars(1);
		combo.setMessageTarget("tooltip");
		combo.setDisplayField("mv");
		combo.setWidth(300);
		
		combo.addSelectionChangedListener(new SelectionChangedListener<ModelData>() {
			@Override
			public void selectionChanged(SelectionChangedEvent<ModelData> se) {
				List<Integer> selection = new ArrayList<Integer>();
				if (combo.getValue() == null) {
//					clear.setEnabled(false);
				} else {
//					clear.setEnabled(true);
					selection.add((int) combo.getValue().get("mv"));
				}
				searchFinished(selection);
			}
		});
		
		combo.getStore().addListener(Store.Filter, new Listener<StoreEvent<ModelData>>() {
			@Override
			public void handleEvent(StoreEvent<ModelData> be) {
				List<Integer> list = new ArrayList<Integer>();
				for (ModelData m : be.getStore().getModels()) {
					list.add((int) m.get("mv"));
				}					
				searchFinished(list);
			}
		});
		
		clear.addSelectionListener(new SelectionListener<ButtonEvent>() {			
			@Override
			public void componentSelected(ButtonEvent ce) {
				combo.setValue(null);
				searchFinished(new ArrayList<Integer>());
			}
		});
		
		return combo;
	}
	
	private void searchFinished(List<Integer> selection) {
		cal.removeStyleName("search-results");
		if (!selection.isEmpty()) {
			cal.addStyleName("search-results");
			JsArrayMixed batch = JavaScriptObject.createArray().cast();
			for (int i = 0; i < cal.getEvents().length(); i++) {
				int id = 0;
				Event e = cal.getEvents().get(i);
				try { id = Integer.parseInt(e.getId()); } catch (Exception ex) { }			
				String found = selection.contains(id) ? "1" : "0";
				if (!e.getExtendedProp("searchResult").equals(found)) {
					cal.batchSetExtendedProp(batch, e, "searchResult", found);
				}				
			}
			cal.processBatch(batch);
		}
	}

	public native static String getSurgeryTemplate() /*-{ 
	 return ['<tpl for=".">', 
	 '<div class="surgery-result">',
	 	'<table>',
	 	'<tr class="sr-1st"><td class="sr-room">{room}</td><td class="sr-mv">{mv}</td><td class="sr-interval">{interval}</td></tr>',
	 	'<tr class="sr-2nd"><td colspan="3">{patient}</td></tr>',
	 	'<tr class="sr-3rd"><td colspan="3">{surgery}</td></tr>',
	 	'<tr class="sr-4th"><td colspan="3">{surgeon}</td></tr>',
	 	'</table>',
	 '</div>',
	 '</tpl>', 
	 '<div class="x-clear"></div>'].join(""); 		      
	}-*/;

	public void updateRoomAgent(final int roomId, final boolean nr) {
		final SurgeryRoomAgentDialog d = new SurgeryRoomAgentDialog(map, roomId, nr);
		d.addListener(Events.Hide, new Listener<BaseEvent>() {
			@Override
			public void handleEvent(BaseEvent be) {
				KeyValueModel selection = d.getSelection();
				if (selection != null) {
					SurgeryRoomInfo sri = map.getRoomInfo().get(roomId);
					if (nr) {
						sri.setNr(selection.getKey() == null ? null : selection);
					} else {
						sri.setNt(selection.getKey() == null ? null : selection);
					}
					cal.rerenderResources();
				}
			}
		});
		d.show();
	}		
}
