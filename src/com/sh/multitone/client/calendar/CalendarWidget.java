package com.sh.multitone.client.calendar;

import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;

import com.google.gwt.core.client.JavaScriptObject;
import com.google.gwt.core.client.JsArray;
import com.google.gwt.core.client.JsArrayMixed;
import com.google.gwt.event.shared.HandlerManager;
import com.google.gwt.event.shared.HandlerRegistration;
import com.google.gwt.user.client.DOM;
import com.google.gwt.user.client.ui.FlowPanel;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.KeyValueModel;
import com.sh.multitone.shared.SurgeryRoomInfo;

public class CalendarWidget extends FlowPanel {

	private final String id = DOM.createUniqueId();

	private HandlerManager handlerManager = new HandlerManager(null);
	private JavaScriptObject cal;
	private List<KeyValueModel> rooms;
	private boolean setupMode;
	private boolean agentReadOnly;
	
	public enum BatchOperations { 
		ADD, 
		REMOVE, 
		COLOR, 
		TEXTCOLOR, 
		START, 
		END, 
		RESOURCES, 
		EXTENDED,
		EDITABLE,
		RESOURCE_EDITABLE,
		DURATION_EDITABLE,
		TITLE
	}
	
	public CalendarWidget(List<KeyValueModel> rooms, List<Event> events) {
		this.rooms = rooms;
		setStyleName("gwt-full-calendar");
		getElement().setId(id);
	}
	
	public boolean isSetupMode() { return setupMode; }
	public void setSetupMode(boolean setupMode) { this.setupMode = setupMode; }
	public boolean isAgentReadOnly() { return agentReadOnly; }
	public void setAgentReadOnly(boolean agentReadOnly) { this.agentReadOnly = agentReadOnly; }

	public HandlerRegistration addDropEventHandler(DroppedEventHandler handler) { return handlerManager.addHandler(DroppedEvent.TYPE, handler); }	
	public HandlerRegistration addPositionedEventHandler(PositionedEventHandler handler) { return handlerManager.addHandler(PositionedEvent.TYPE, handler); }
	public HandlerRegistration addResizedEventHandler(ResizedEventHandler handler) { return handlerManager.addHandler(ResizedEvent.TYPE, handler); }
	public HandlerRegistration addClickEventHandler(ClickedEventHandler handler) { return handlerManager.addHandler(ClickedEvent.TYPE, handler); }
	public HandlerRegistration addButtonClickEventHandler(ButtonClickedEventHandler handler) { return handlerManager.addHandler(ButtonClickedEvent.TYPE, handler); }
	public HandlerRegistration addDateChangedEventHandler(DateChangedEventHandler handler) { return handlerManager.addHandler(DateChangedEvent.TYPE, handler); }
	public HandlerRegistration addRenderedHandler(RenderedEventHandler handler) { return handlerManager.addHandler(RenderedEvent.TYPE, handler); }
	
	private void fireDropped(String oldId, String newId, String id, JavaScriptObject event, JavaScriptObject control) {
		handlerManager.fireEvent(new DroppedEvent(oldId, newId, (Event) event, control));
	}	
	private void firePositioned(JavaScriptObject event) {
		handlerManager.fireEvent(new PositionedEvent((Event) event));
	}
	private void fireResized(JavaScriptObject event) {
		handlerManager.fireEvent(new ResizedEvent((Event) event));
	}
	private void fireClicked(JavaScriptObject event) {
		handlerManager.fireEvent(new ClickedEvent((Event) event));
	}
	private void fireButtonClicked(String button) {
		handlerManager.fireEvent(new ButtonClickedEvent(button));
	}
	private void fireDateChanged(String date) {
		handlerManager.fireEvent(new DateChangedEvent(date));
	}
	private void fireRendered(JavaScriptObject event) {
		handlerManager.fireEvent(new RenderedEvent((Event) event));
	}
	private KeyValueModel getRoom(int id) {
		for (KeyValueModel kvm : rooms) {
			if (kvm.getKey() == id) {
				return kvm;
			}
		}
		return null;
	}
		
//	private String getResourceColor(int id, boolean background) {
//		KeyValueModel kvm = getRoom(id);
//		if (kvm == null) return null;
//		String color = kvm.get(background ? "backgroundColor" : "color");
//		if (color == null) return null;
//		return color;
//	}
		
	private String replaceResourceHtml(String html, int roomId, KeyValueModel predef, KeyValueModel agent, boolean nt) {
		String prefix = nt ? "$nt_" : "$nr_";
		String a = agentReadOnly ? "$agent" : "<a href=\"#\" onClick=\"updateRoomAgent(" + roomId + ", " + (nt?"0":"1") + "); return false;\">$agent</a>";
		if (agent != null) {
			a = a.replace("$agent", agent.getValue());
			html = html.replace(prefix + "name", a).replace(prefix + "extension", (String) agent.get("extension"));
			if (predef == null) {
				html = html.replace(prefix + "class", setupMode ? "" : "agent-unbound");
			} else if (predef.getKey().equals(agent.getKey())) {
				html = html.replace(prefix + "class", "");	
			} else {
				html = html.replace(prefix + "class", setupMode ? "" : "agent-mismatch");
			}
		} else if (predef == null) {
			a = a.replace("$agent", "N/D");
			html = html.replace(prefix + "name", a).replace(prefix + "extension", "");			
			html = html.replace(prefix + "class", setupMode ? "" : "agent-undefined");
		} else {
			a = a.replace("$agent", predef.getValue());
			html = html.replace(prefix + "name", a).replace(prefix + "extension", "");
			html = html.replace(prefix + "class", setupMode ? "" : "agent-logout");
		}

		return html;
	}

	private String getResourceHtml(int roomId) {
		KeyValueModel kvm = getRoom(roomId);
		if (kvm == null) return null;
		String html = 
				"<table class=\"resource-custom\">" + 
				"<tr>" + 
				"<td class=\"resource-room-name\" style=\"$room_style;\" rowspan=\"2\">$room_name</td>" + 
				"<td class=\"agent-nt resource-agent-name $nt_class\">$nt_name</td>";
		html += setupMode ? "" : "<td class=\"agent-nt resource-agent-extension $nt_class\">$nt_extension</td>";
		html += "</tr>";
		html += "<td class=\"resource-agent-name $nr_class\">$nr_name</td>";
		html += setupMode ? "" : "<td class=\"resource-agent-extension $nr_class\">$nr_extension</td>";
		html += "</tr>" +
				"</table>";
		
		String color = kvm.get("color");
		String background = kvm.get("backgroundColor");
		if (color == null || background == null) {
			html = html.replace("$room_style", "");
		} else {
			html = html.replace("$room_style", "color:" + color + ";background:" + background);
		}
		html = html.replace("$room_name", kvm.getValue());
		
		SurgeryRoomInfo sri = kvm.get("room_info");
		if (sri == null) {
			return null;
		} else {
			html = replaceResourceHtml(html, roomId, sri.getNt(), sri.getNtAgent(), true);
			html = replaceResourceHtml(html, roomId, sri.getNr(), sri.getNrAgent(), false);			
		}
		return html;
	}

	@Override 
	public void onAttach() {
		super.onAttach();
		
		if (rooms != null) {
			JsArray<JavaScriptObject> jsoResources = JavaScriptObject.createArray().cast();		
			for (KeyValueModel kvm : rooms) {
				jsoResources.push(getResource(kvm.getKey(), kvm.getValue()));
			}
			initCalendarForRooms(jsoResources);
		} 
	}
	
	private native JavaScriptObject getResource(int id, String title) /*-{
		return { id: id + '', title: title };
	}-*/; 
	
//	public native void changeButtonText(String buttonName, String newText, String className) /*-{
//		var calendarEl = $doc.getElementById(this.@com.sh.multitone.client.calendar.CalendarWidget::id);
//		var customButton = calendarEl.querySelector('.fc-' + buttonName + '-button');
//		if (customButton !== null && customButton !== undefined) {
//			customButton.textContent = newText;
//		}
//		customButton.classList.remove("surgery-warn");
//		customButton.classList.remove("surgery-ready");
//		if (className !== null) customButton.classList.add(className);
//	}-*/;
	
	public native void rerenderResources() /*-{
		var calendar = this.@com.sh.multitone.client.calendar.CalendarWidget::cal;
		calendar.rerenderResources();
	}-*/;

	public native void render() /*-{
		var calendar = this.@com.sh.multitone.client.calendar.CalendarWidget::cal;
		calendar.render();
	}-*/;
		
	public native void gotoDate(String date) /*-{
		var calendar = this.@com.sh.multitone.client.calendar.CalendarWidget::cal;
		calendar.gotoDate(date);
	}-*/;
	
	public native void resize() /*-{
		var calendar = this.@com.sh.multitone.client.calendar.CalendarWidget::cal;
		if (calendar === undefined) return;
		var calendarEl = $doc.getElementById(this.@com.sh.multitone.client.calendar.CalendarWidget::id);
		calendar.setOption('height', calendarEl.offsetHeight);
		calendar.render();
	}-*/;
	
	private native JavaScriptObject getBatchItem(String operation, JavaScriptObject event, String extra1, String extra2) /*-{		
		if (operation === 'COLOR' || operation === 'TEXTCOLOR') {
			return { operation: operation, event: event, color:  extra1 }
		} else if (operation === 'START' || operation === 'END') {
			return { operation: operation, event: event, date: extra1 }
		} else if (operation === 'RESOURCES') {
			return { operation: operation, event: event, resourceId: extra1 }
		} else if (operation === 'EXTENDED') {
			return { operation: operation, event: event, key: extra1, value: extra2 }
		} else if (operation == 'TITLE') {
			return { operation: operation, event: event, title: extra1 }
		} else {
			return { operation: operation, event: event }
		}		
	}-*/;
	private native JavaScriptObject getBatchItem(String operation, JavaScriptObject event, boolean editable) /*-{		
		return { operation: operation, event: event, editable: editable }
	}-*/;

	private native JavaScriptObject getBatchItemJso(String operation, Event event, String key, JavaScriptObject value) /*-{
		return { operation: operation, event: event, key: key, value: value}
	}-*/;

	
	public native void removeEvent(String id) /*-{
		var calendar = this.@com.sh.multitone.client.calendar.CalendarWidget::cal;
		var event = calendar.getEventById(id);
		if (event != null) event.remove();
	}-*/;
	
	public native void removeAll() /*-{
		var calendar = this.@com.sh.multitone.client.calendar.CalendarWidget::cal;
		var events = calendar.getEvents();
		calendar.batchRendering(function() {
			events.forEach(function(e) {
				e.remove();
			});
		});	
	}-*/;

	public native JavaScriptObject processBatch(JsArrayMixed batch) /*-{
		var calendar = this.@com.sh.multitone.client.calendar.CalendarWidget::cal;
		calendar.batchRendering(function() {
			batch.forEach(function(item) {
				try {
					switch (item.operation) {
					case 'REMOVE':
 						item.event.remove();
						break;
					case 'ADD':
						calendar.addEvent(item.event);
						break;
					case 'COLOR':
						item.event.setProp('color', item.color);
						break;
					case 'TEXTCOLOR':				
						item.event.setProp('textColor', item.color);
						break;
					case 'TITLE':
						item.event.setProp('title', item.title);
						break;
					case 'START':		
						item.event.setStart(item.date);
						break;
					case 'END':				
						item.event.setEnd(item.date);
						break;
					case 'RESOURCES':
						item.event.setResources([item.resourceId]);
						break;
					case 'EXTENDED':
						item.event.setExtendedProp(item.key, item.value);
						break;
					case 'EDITABLE':
						item.event.setProp('editable', item.editable);
						break;
					case 'RESOURCE_EDITABLE':
						item.event.setProp('resourceEditable', item.editable);
						break;
					case 'DURATION_EDITABLE':
						item.event.setProp('durationEditable', item.editable);
						break;
					}
				} catch (e) {
					console.error(ex);
				}
			});
		});
	}-*/;

	public native boolean isReadOnly() /*-{
		var calendar = this.@com.sh.multitone.client.calendar.CalendarWidget::cal;
		return !calendar.getOption("editable");
	}-*/;
	
	public native void setReadonly(boolean readOnly) /*-{
		var calendar = this.@com.sh.multitone.client.calendar.CalendarWidget::cal;
		calendar.setOption("editable", !readOnly);
		calendar.setOption("eventResourceEditable", !readOnly);
	}-*/;

	public native void scrollTop() /*-{
		var calendarEl = $doc.getElementById(this.@com.sh.multitone.client.calendar.CalendarWidget::id);
		var scroller = calendarEl.querySelector('.fc-scroller');
		scroller.scrollTop = 0;
	}-*/;
	
	public native void scrollToTime(String time) /*-{
		var calendar = this.@com.sh.multitone.client.calendar.CalendarWidget::cal;
		calendar.scrollToTime(time);
	}-*/;
	
	public void batchSetTitle(JsArrayMixed batch, Event event, String title) {
		batch.push(getBatchItem(BatchOperations.TITLE.name(), event, title, null));
	}
	public void batchSetEditable(JsArrayMixed batch, Event event, boolean editable) {
		batch.push(getBatchItem(BatchOperations.EDITABLE.name(), event, editable));
	}
	public void batchSetResourceEditable(JsArrayMixed batch, Event event, boolean editable) {
		batch.push(getBatchItem(BatchOperations.RESOURCE_EDITABLE.name(), event, editable));
	}
	public void batchSetDurationEditable(JsArrayMixed batch, Event event, boolean editable) {
		batch.push(getBatchItem(BatchOperations.DURATION_EDITABLE.name(), event, editable));
	}
	public void batchSetStart(JsArrayMixed batch, Event event, String start) {
		batch.push(getBatchItem(BatchOperations.START.name(), event, start, null));
	}
	public void batchSetEnd(JsArrayMixed batch, Event event, String end) {
		batch.push(getBatchItem(BatchOperations.END.name(), event, end, null));
	}
	public void batchSetResource(JsArrayMixed batch, Event event, String resourceId) {
		batch.push(getBatchItem(BatchOperations.RESOURCES.name(), event, resourceId, null));
	}
	public void batchSetExtendedProp(JsArrayMixed batch, Event event, String key, String value) {
		batch.push(getBatchItem(BatchOperations.EXTENDED.name(), event, key, value));
	}
	public native void batchSetExtendedProp(JsArrayMixed batch, Event event, String key, JsArrayMixed value) /*-{
		batch.push( { operation: 'EXTENDED', event: event, key: key, value: value } );
	}-*/;
	public void batchSetExtendedProp(JsArrayMixed batch, Event event, String key, JavaScriptObject value) {
		batch.push(getBatchItemJso(BatchOperations.EXTENDED.name(), event, key, value));	
	}
	public void batchAddEvents(JsArrayMixed batch, List<Event> events) {
		for (Event e : events) {
			batch.push(getBatchItem(BatchOperations.ADD.name(), e, null, null));
		}
	}	
	public void batchRemoveEvents(JsArrayMixed batch, List<Event> events) {
		for (Event e : events) {
			batch.push(getBatchItem(BatchOperations.REMOVE.name(), e, null, null));
		}
	}	
	public void batchApplyMarks(JsArrayMixed batch, Map<Event, String> marks) {
		Iterator<Entry<Event, String>> it = marks.entrySet().iterator();
		while (it.hasNext()) {
			Entry<Event, String> entry = it.next();
			JavaScriptObject event = entry.getKey();
			batch.push(getBatchItem(BatchOperations.COLOR.name(), event, entry.getValue(), null));			
			batch.push(getBatchItem(BatchOperations.TEXTCOLOR.name(), event, Tools.getContrastColor(entry.getValue()), null));
		}
	}
		
	public native JavaScriptObject addEvent(Event event) /*-{
		var calendar = this.@com.sh.multitone.client.calendar.CalendarWidget::cal;
		return calendar.addEvent(event);
	}-*/;
	
	public native JsArray<Event> getEvents() /*-{
		var calendar = this.@com.sh.multitone.client.calendar.CalendarWidget::cal;
		return calendar.getEvents();
	}-*/;

	public native Event getEventById(String id) /*-{
		var calendar = this.@com.sh.multitone.client.calendar.CalendarWidget::cal;
		var event = calendar.getEventById(id);
//		if (event == null) {
//			console.log("NOT FOUND: " + id);
//		} else {
//			console.log("FOUND: " + event.id + "'" + event.title + "'");
//		}
		return event;
	}-*/;

	public native void revertDrop(JavaScriptObject dragAndDropInfo) /*-{
		dragAndDropInfo.revert();
	}-*/;
	
	private native void initCalendarForRooms(JsArray<JavaScriptObject> resources) /*-{
		var self = this;
		
		var gwtCallBacks = {
			fireDropped:		$entry(function(info) {
									var oldId = info.oldResource === null ? null : info.oldResource.id;
									var newId = info.newResource === null ? null : info.newResource.id;
									var event = info.event;
									var id = event.id;
									self.@com.sh.multitone.client.calendar.CalendarWidget::fireDropped(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Lcom/google/gwt/core/client/JavaScriptObject;Lcom/google/gwt/core/client/JavaScriptObject;)(oldId, newId, id, event, info);
								}),
			firePositioned:		$entry(function(info) {
									self.@com.sh.multitone.client.calendar.CalendarWidget::firePositioned(Lcom/google/gwt/core/client/JavaScriptObject;)(info.event);
								}),
			fireResized:		$entry(function(info) {
									self.@com.sh.multitone.client.calendar.CalendarWidget::fireResized(Lcom/google/gwt/core/client/JavaScriptObject;)(info.event);
								}),
			fireClicked:		$entry(function(info) {
									self.@com.sh.multitone.client.calendar.CalendarWidget::fireClicked(Lcom/google/gwt/core/client/JavaScriptObject;)(info.event);
								}),
			fireButtonClicked:	$entry(function(info) {
									self.@com.sh.multitone.client.calendar.CalendarWidget::fireButtonClicked(Ljava/lang/String;)(info);
								}),																							
			fireDateChanged:	$entry(function(info) {
									self.@com.sh.multitone.client.calendar.CalendarWidget::fireDateChanged(Ljava/lang/String;)(info);
								}),
			fireRendered:		$entry(function(info) {
									self.@com.sh.multitone.client.calendar.CalendarWidget::fireRendered(Lcom/google/gwt/core/client/JavaScriptObject;)(info);
								})																															
		}
				
		var calendarEl = $doc.getElementById(this.@com.sh.multitone.client.calendar.CalendarWidget::id);
		
		var calendar = new $wnd.FullCalendar.Calendar(calendarEl, {
			schedulerLicenseKey: 'GPL-My-Project-Is-Open-Source',
			displayEventTime: true,
			displayEventEnd: true,
			locale: 'pt-br',
			nowIndicator: true,
			height: calendarEl.offsetHeight,
			plugins: [ 'interaction', 'resourceTimeline' ],
			defaultView: 'resourceTimelineSingle',
			minTime: "00:00:00",
			resources: resources,
			resourceLabelText: 'Salas',
			resourceOrder: 'title',
			resourceAreaWidth: '186px',
			views: {
				resourceTimelineSingle: {
					type: 'resourceTimeline',
					duration: { days: 1 },
					slotDuration: '00:15:00',
					snapDuration: '00:05:00',
				}
			},
			header: false,
			eventDrop: function(info) {
				gwtCallBacks.fireDropped(info);
    		},
    		eventPositioned: function(info) {
    			gwtCallBacks.firePositioned(info);
    		},
    		eventResize: function(info) {
				gwtCallBacks.fireResized(info);
    		},
    		eventClick: function(info) {
    			gwtCallBacks.fireClicked(info);
  			},
			resourceRender: function(info) {
				var id = parseInt(info.resource.id);
				if (id != 0) {
					var html = self.@com.sh.multitone.client.calendar.CalendarWidget::getResourceHtml(I)(id);
					if (null != html) {
						info.el.firstChild.innerHTML = html;
					}
				}
			},
    		eventRender: function(info) {
    			gwtCallBacks.fireRendered(info);    			
    			try {   
    				info.el.classList.remove("search-result");
    				if (info.event.extendedProps.hasOwnProperty('searchResult')) {
    					if ('1' === info.event.extendedProps.searchResult) {
    						info.el.classList.add("search-result");
    					}
    				}
    				
    				if (info.event.id.endsWith('C')) {
		    			var newParent = $doc.createElement('div');
		    			newParent.className = 'custom-cal-event cleaning';
						var oldParent = info.el;
						
						while (oldParent.childNodes.length > 0) {
						    newParent.appendChild(oldParent.childNodes[0]);
						}
						
						{
							var el = newParent.querySelector('.fc-time');
		    				el.parentElement.className += " custom-time last";
		    				var args = el.textContent.split("-");
		    				if (args.length == 2) {
		    					el.textContent = args[1].trim();
		    				}
//		    				el = newParent.querySelector('.fc-title-wrap');
//		    				el.className += " custom-title";
						}
	    				
						var span = $doc.createElement('span');
						span.className = 'fc-title fc-sticky';
						span.innerHTML = '&nbsp;';					
	    				var spanParent = $doc.createElement('span');
	    				spanParent.className = 'fc-title-wrap';
	    				spanParent.appendChild(span);
						var el = newParent.querySelector('.fc-title-wrap');
						newParent.insertBefore(spanParent, el.nextSibling);
																	
						if (typeof info.event.extendedProps['step'] !== 'undefined' && info.event.extendedProps.step !== null) {						
							var mark = $doc.createElement('span');
							mark.className = "notification";
							mark.innerHTML = info.event.extendedProps.step.initials;
							mark.title = info.event.extendedProps.step.desc;
							newParent.appendChild(mark);
						}
						
						info.el.appendChild(newParent);
    				} else {
		    			var newParent = $doc.createElement('div');
		    			newParent.className = 'custom-cal-event';
						var oldParent = info.el;
						
						while (oldParent.childNodes.length > 0) {
						    newParent.appendChild(oldParent.childNodes[0]);
						}
						
						var span = $doc.createElement('span');
						span.className = 'fc-title fc-sticky';
						// span.textContent = info.event.extendedProps.surgeon;					
						if (info.event.extendedProps.hasOwnProperty('surgeries')) {
							var surgeries = info.event.extendedProps.surgeries;
							if (parseInt(surgeries) > 1) {
								var badge = $doc.createElement('span');
								badge.className = 'surgeries-badge';
								badge.textContent = surgeries;
								badge.title = 'Nº de cirurgias';
								span.appendChild(badge);
							}
						}				
						var textNode = $doc.createTextNode(info.event.extendedProps.surgeon);
						span.appendChild(textNode);						
	    				var spanParent = $doc.createElement('span');
	    				spanParent.className = 'fc-title-wrap';
	    				spanParent.appendChild(span);
						var el = newParent.querySelector('.fc-title-wrap');
						newParent.insertBefore(spanParent, el.nextSibling);
						
						var orgStart = Date.parse(info.event.extendedProps['start-org']);
						var orgEnd = Date.parse(info.event.extendedProps['end-org']);
						var orgTitle = info.event.extendedProps['org-title'];
						var format = {
								hour12: false,
								omitZeroMinute: true,
								hour: 'numeric',
								minute: 'numeric',
								meridiem: 'short'
						};
						var timeOrg = $wnd.FullCalendar.formatRange(orgStart, orgEnd, format);
						var timeCur = $wnd.FullCalendar.formatRange(info.event.start, info.event.end, format);
						if (timeOrg !== timeCur) {
							span = $doc.createElement('span');
							span.textContent = timeOrg;
							span.className = 'fc-time-org';
							span.title = orgTitle;
							el = newParent.querySelector('.fc-time-wrap');
							el.appendChild(span);
						}
						
						var tags = info.event.extendedProps['tags'];
						var proc = [];
						if (Array.isArray(tags)) {
							var dups = {};						
							for (var i = 0; i < tags.length; i++) {
								if (dups[tags[i].id]) continue;
								span = $doc.createElement('span');
								span.className = 'surgery-tag tag-' + tags[i].id;
								span.innerHTML = tags[i].tag
								span.title = tags[i].desc;
								el = newParent.querySelector('.fc-time-wrap');
								el.appendChild(span);
								dups[tags[i].id] = true; 
							}
						}					
						
						if (typeof info.event.extendedProps['step'] !== 'undefined' && info.event.extendedProps.step !== null) {						
							var mark = $doc.createElement('span');
							mark.className = "notification";
							mark.innerHTML = info.event.extendedProps.step.initials;
							mark.title = info.event.extendedProps.step.desc;
							newParent.appendChild(mark);
						}
						
						info.el.appendChild(newParent);
    				}
    				 		    	    										
    			} catch (e) {
    				console.error(e);
    			}
    		}
		});
		
		this.@com.sh.multitone.client.calendar.CalendarWidget::cal = calendar;		
	}-*/;
}

