package com.sh.multitone.client.centrak;

import com.google.gwt.core.client.JavaScriptObject;

public class CentrakEvent extends JavaScriptObject {
	public static native CentrakEvent parseJson(String json) /*-{
		var ret = JSON.parse(json);
		console.log(JSON.stringify(ret)); 
		return ret;		
	}-*/;
	
	protected CentrakEvent() {}
	
	public final native String getContext() /*-{ return this.context; }-*/;
	public final native int getTag() /*-{ return this.tag; }-*/;
	public final native String getTagName() /*-{ return this.tagName; }-*/;
	public final native int getMonitor() /*-{ return this.monitor; }-*/;
	public final native String getMonitorName() /*-{ return this.monitorName; }-*/;
	public final native String getLocation() /*-{ return this.location; }-*/;
	
}
