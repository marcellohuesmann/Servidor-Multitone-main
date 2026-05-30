package com.sh.multitone.client.surgery.agent;

import java.util.ArrayList;
import java.util.List;

import com.google.gwt.core.client.JavaScriptObject;
import com.google.gwt.core.client.JsArrayInteger;

public class SurgeryEvent extends JavaScriptObject {
	public static native SurgeryEvent parseJson(String json) /*-{
		var ret = JSON.parse(json);
		console.log(JSON.stringify(ret)); 
		return ret;
		
	}-*/;
	
	protected SurgeryEvent() {}
	/*
	{ 
	   "context":"",
	   "data":{},
	   "extra":""
	}
	*/
	public final List<Integer> getIntArrayData() {
		List<Integer> list = new ArrayList<Integer>();
		JsArrayInteger array = getData().cast();
		for (int i = 0; i < array.length(); i++) {
			list.add(array.get(i));
		}
		return list;
	}
	
	public final native String getContext() /*-{ return this.context; }-*/;
	public final native JavaScriptObject getData() /*-{ return this.data; }-*/;
	public final native String getStringData() /*-{ return this.data; }-*/;
	public final native int getIntData() /*-{ return this.data; }-*/;
	public final native Number getNumberData() /*-{ return this.data; }-*/;
	public final native String getExtra() /*-{ return this.extra; }-*/;
	
}
