package com.sh.multitone.client.calendar;

import com.google.gwt.core.client.JavaScriptObject;
import com.google.gwt.core.client.JsArrayMixed;
import com.google.gwt.core.client.JsArrayString;

public class Event extends JavaScriptObject {
	protected Event() { }
	
	public final native String getGroupId() /*-{
		return this.groupId;		
	}-*/;
	public final native void setGroupId(String groupId) /*-{
		this.setProp('groupId', groupId);
	}-*/;
	public final native String getId() /*-{
		return this.id;		
	}-*/;
	public final native void setId(String id) /*-{
		this.setProp('id', id);
	}-*/;
	public final native String getResourceId() /*-{		
		var resources = this.getResources();
		var resourceIds = resources.map(function(resource) { return resource.id });
		return resourceIds.length > 0 ? resourceIds[0] : null;
	}-*/;
	public final native void setMvId(int mvId) /*-{
		this.setExtendedProp("mvid", mvId);		
	}-*/;
	public final native int getMvId() /*-{
		return this.extendedProps['mvid'];		
	}-*/;
	public final native void setResourceId(String resourceId) /*-{
		this.setResources([resourceId]);
	}-*/;
	public final native String getTitle() /*-{
		return this.title;		
	}-*/;
	public final native void setTitle(String title) /*-{
		this.setProp('title', title);
	}-*/;
	public final native boolean getEditable() /*-{
		return this.editable;		
	}-*/;
	public final native void setEditable(boolean editable) /*-{
		this.setProp('editable', editable);
	}-*/;
	public final native boolean getStartEditable() /*-{
		return this.startEditable;		
	}-*/;
	public final native void setStartEditable(boolean startEditable) /*-{
		this.setProp('startEditable', startEditable);
	}-*/;
	public final native boolean getDurationEditable() /*-{
		return this.durationEditable;		
	}-*/;
	public final native void setDurationEditable(boolean durationEditable) /*-{
		this.setProp('durationEditable', durationEditable);
	}-*/;
	public final native boolean getResourceEditable() /*-{
		return this.resourceEditable;		
	}-*/;
	public final native void setResourceEditable(boolean editable) /*-{
		this.setProp('resourceEditable', editable);
	}-*/;
	public final native String getColor() /*-{		
		return this.backgroundColor;		
	}-*/;
	public final native void setColor(String color) /*-{
		this.setProp('color', color);
	}-*/;
	public final native String getTextColor() /*-{
		return this.textColor;		
	}-*/;
	public final native void setTextColor(String color) /*-{
		this.setProp('textColor', color);
	}-*/;
	public final native String getStart() /*-{
		var d = this.start;
		if (typeof d === 'string') return d;
		return d.getFullYear() + "-" +
		("0"+(d.getMonth()+1)).slice(-2) + "-" +			
		("0" + d.getDate()).slice(-2) + "T" +     		 
		("0" + d.getHours()).slice(-2) + ":" + 
		("0" + d.getMinutes()).slice(-2) + ":" +
		("0" + d.getSeconds()).slice(-2);
	}-*/;
//	public final native void setStart(String start) /*-{
//		this.setStart(start);
//	}-*/;	
	public final native String getEnd() /*-{
		var d = this.end;
		if (typeof d === 'string') return d;
		return d.getFullYear() + "-" +
		("0"+(d.getMonth()+1)).slice(-2) + "-" +			
		("0" + d.getDate()).slice(-2) + "T" +     		 
		("0" + d.getHours()).slice(-2) + ":" + 
		("0" + d.getMinutes()).slice(-2) + ":" +
		("0" + d.getSeconds()).slice(-2);
	}-*/;
//	public final native void setEnd(String end) /*-{
//		this.setEnd(end);
//	}-*/;		
	public final native void setDates(String start, String end) /*-{
		this.setDates(start, end);
	}-*/;
	public final native void setProp(String name, String value) /*-{
		this.setProp(name, value);
	}-*/;	
	public final native String getExtendedProp(String key) /*-{
		return this.extendedProps[key];		
	}-*/;
	public final native void setExtendedProp(String name, String value) /*-{
		this.setExtendedProp(name, value);
	}-*/;
	public final native void setExtendedProp(String name, JsArrayMixed value) /*-{
		this.setExtendedProp(name, value);		
	}-*/;
	public final native void setExtendedProp(String name, JavaScriptObject value) /*-{
		this.setExtendedProp(name, value);		
	}-*/;
	public final native void setConstraint(String start, String end, JsArrayString resourceIds) /*-{
		this.constraint['startTime'] = start;
		this.constraint['endTime'] = end;
		this.constraint['resourceIds'] = resourceIds;
	}-*/;	
	
	public final native void dump() /*-{
		console.log('id: ' + this.id);
		console.log('groupId: ' + this.groupId);
		console.log('start: ' + this.start);
		console.log('end: ' + this.end);
		console.log('extendedProps: ' + JSON.stringify(this.extendedProps));
	}-*/;

	public static native Event create() /*-{
		return {
			setProp: function(key, value) {
				this[key]=value;
			},
			setExtendedProp: function(key, value) {
				this.extendedProps[key]=value;
			},
			setDates: function(start, end) {
				this.start = start;
				this.end = end;
			},
			setStart: function(start) {
				this.start = start;
			},
			setEnd: function(end) {
				this.end = end;
			},
			setResourceId: function(id) {
				this.resourceId = id;
			},
			getResources: function() {
				return [{id: this.resourceId }];
			},
			getResourceId: function() {
				return this.resourceId;
			},			
			setResources: function(ar) {
				this.resourceId = ar[0];
			},
			setConstraint: function(start, end, resources) {
				this.constraint['startTime'] = start;
				this.constraint['endTime'] = end;
				this.constraint['resourceIds'] = resources;
			},
			id: '',
			resourceId: '',
			groupId: '',
			title: '',
			start: '',
			end: '',
//			editable: true,
//			startEditable: true,
//			durationEditable: true,
//			resourceEditable: true,
			color: '',
			rendering: '',
			extendedProps: { },
			constraint: { },
		}
	}-*/;
}
