package com.sh.multitone.client.ws;

import java.util.ArrayList;
import java.util.List;

import com.google.gwt.core.client.JavaScriptObject;
import com.google.gwt.event.shared.HandlerManager;
import com.google.gwt.event.shared.HandlerRegistration;
import com.sh.multitone.client.ws.events.SocketCloseEvent;
import com.sh.multitone.client.ws.events.SocketCloseEventHandler;
import com.sh.multitone.client.ws.events.SocketErrorEvent;
import com.sh.multitone.client.ws.events.SocketErrorEventHandler;
import com.sh.multitone.client.ws.events.SocketEventHandlers;
import com.sh.multitone.client.ws.events.SocketMessageEvent;
import com.sh.multitone.client.ws.events.SocketMessageEventHandler;
import com.sh.multitone.client.ws.events.SocketOpenEvent;
import com.sh.multitone.client.ws.events.SocketOpenEventHandler;

public class GwtSocket {
	public enum SocketStates { CONNECTING, OPEN, CLOSING, CLOSED };
	
	protected JavaScriptObject ws;
	protected HandlerManager handlerManager = new HandlerManager(null);

	public GwtSocket(String address) {
		init(address);
	}
	
	public SocketStates getState() {
		try {
			return SocketStates.values()[getReadyState()];
		} catch (Exception e) {
			return null;
		}
	}
	
	public HandlerRegistration addSocketOpenHandler(SocketOpenEventHandler handler) { return handlerManager.addHandler(SocketOpenEvent.TYPE, handler); }
	public HandlerRegistration addSocketCloseHandler(SocketCloseEventHandler handler) { return handlerManager.addHandler(SocketCloseEvent.TYPE, handler); }
	public HandlerRegistration addSocketMessageHandler(SocketMessageEventHandler handler) { return handlerManager.addHandler(SocketMessageEvent.TYPE, handler); }
	public HandlerRegistration addSocketErrorHandler(SocketErrorEventHandler handler) { return handlerManager.addHandler(SocketErrorEvent.TYPE, handler); }
	public List<HandlerRegistration> addSocketHandlers(SocketEventHandlers handler) {
		List<HandlerRegistration> handlers = new ArrayList<HandlerRegistration>();
		handlers.add(addSocketCloseHandler(handler));
		handlers.add(addSocketErrorHandler(handler));
		handlers.add(addSocketMessageHandler(handler));
		handlers.add(addSocketOpenHandler(handler));
		return handlers;
	}
	
	protected void fireOnOpen() { handlerManager.fireEvent(new SocketOpenEvent()); }
	protected void fireOnClose(int code, String reason, boolean wasClean) { handlerManager.fireEvent(new SocketCloseEvent(code, reason, wasClean)); }
	protected void fireOnMessage(String message) { handlerManager.fireEvent(new SocketMessageEvent(message)); }
	protected void fireOnError(String error) { handlerManager.fireEvent(new SocketErrorEvent(error)); }
	
	private native int getReadyState() /*-{
		return this.@com.sh.multitone.client.ws.GwtSocket::ws.readyState;
	}-*/;
	
	public native void sendData(String data) /*-{
		this.@com.sh.multitone.client.ws.GwtSocket::ws.send(data);
	}-*/;
	
	public native void close() /*-{
		this.@com.sh.multitone.client.ws.GwtSocket::ws.close();
	}-*/;

	protected native void init(String address) /*-{
		var self = this;
		
		var gwtCallbacks = {
			fireOnOpen:			$entry(function() {
									self.@com.sh.multitone.client.ws.GwtSocket::fireOnOpen()();
								}),
			fireOnMessage:		$entry(function(e) {
									self.@com.sh.multitone.client.ws.GwtSocket::fireOnMessage(Ljava/lang/String;)(e.data);
								}),
			fireOnClose:		$entry(function(e) {
									self.@com.sh.multitone.client.ws.GwtSocket::fireOnClose(ILjava/lang/String;Z)(e.code, e.reason, e.wasClean);
								}),
			fireOnError:		$entry(function(e) {
									self.@com.sh.multitone.client.ws.GwtSocket::fireOnError(Ljava/lang/String;)(e);
								})
		};
				
		var ws = new WebSocket(address);
		ws.onopen = function(e) {
			gwtCallbacks.fireOnOpen();
		};				
        ws.onmessage = function (e) {
        	gwtCallbacks.fireOnMessage(e); 
		};
		ws.onclose = function(e) {
			gwtCallbacks.fireOnClose(e);
		};
		ws.onerror = function(e) {
			gwtCallbacks.fireOnError(e);
		};
		self.@com.sh.multitone.client.ws.GwtSocket::ws = ws; 
	}-*/;
}
