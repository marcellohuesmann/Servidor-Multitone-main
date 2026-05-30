package com.sh.multitone.client.surgery.agent;

import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.MessageBoxEvent;
import com.extjs.gxt.ui.client.widget.MessageBox;
import com.google.gwt.core.client.GWT;
import com.google.gwt.event.shared.HandlerRegistration;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.client.ws.GwtSocket;
import com.sh.multitone.client.ws.events.SocketCloseEvent;
import com.sh.multitone.client.ws.events.SocketCloseEventHandler;
import com.sh.multitone.client.ws.events.SocketErrorEvent;
import com.sh.multitone.client.ws.events.SocketErrorEventHandler;
import com.sh.multitone.shared.Session;
import com.sh.multitone.shared.SurgeryMap.SurgeryMapStates;

public class SurgeryAgent extends GwtSocket {
	
	public SurgeryAgent(String address) {
		super(address);
	}

	public HandlerRegistration addNotificationReceivedEventHandler(NotificationReceivedEventHandler handler) { return handlerManager.addHandler(NotificationReceivedEvent.TYPE, handler); }	
	public HandlerRegistration addNotificationRemovedEventHandler(NotificationRemovedEventHandler handler) { return handlerManager.addHandler(NotificationRemovedEvent.TYPE, handler); }
	public HandlerRegistration addMapChangedEventHandler(MapChangedEventHandler handler) { return handlerManager.addHandler(MapChangedEvent.TYPE, handler); }
	public HandlerRegistration addRoomStateChangedEventHandler(RoomStateChangedEventHandler handler) { return handlerManager.addHandler(RoomStateChangedEvent.TYPE, handler); }
	public HandlerRegistration addRoomInfoChangedEventHandler(RoomInfoChangedEventHandler handler) { return handlerManager.addHandler(RoomInfoChangedEvent.TYPE, handler); }
	public HandlerRegistration addSurgeriesChangedEventHandler(SurgeriesChangedEventHandler handler) { return handlerManager.addHandler(SurgeriesChangedEvent.TYPE, handler); }
	public HandlerRegistration addSurgeryRemovedEventHandler(SurgeryRemovedEventHandler handler) { return handlerManager.addHandler(SurgeryRemovedEvent.TYPE, handler); }
	public HandlerRegistration addMapStateChangedEventHandler(MapStateChangedEventHandler handler) { return handlerManager.addHandler(MapStateChangedEvent.TYPE, handler); }
	
	private native String getConfActionJson(String action, String value) /*-{
		return JSON.stringify({action: action, value: value});
	}-*/;

	private native String getConfActionJson(String action, String value, String extra) /*-{
	return JSON.stringify({action: action, value: value, extra: extra});
	}-*/;

	private native String getConfActionJson(String action, String value, String extra, String data) /*-{
		return JSON.stringify({action: action, value: value, extra: extra, data: data});
	}-*/;

	@Override
	protected void fireOnMessage(String message) {
//		super.fireOnMessage(message);		
		SurgeryEvent se = SurgeryEvent.parseJson(message);
		if (se.getContext().equals("session-refresh")) {
			Multitone.svc.getSession(new AsyncCallback<Session>() {				
				@Override
				public void onSuccess(Session result) {
				}
				@Override
				public void onFailure(Throwable caught) {
					Tools.handleException("Falha ao atualização de sessão", caught);
				}
			});
		} else if (se.getContext().equals("notification-new")) {
			handlerManager.fireEvent(new NotificationReceivedEvent(se.getIntData()));
		} else if (se.getContext().equals("notification-del")) {
			handlerManager.fireEvent(new NotificationRemovedEvent(se.getIntData()));
		} else if (se.getContext().equals("map-new")) {
			handlerManager.fireEvent(new MapChangedEvent(se.getIntData()));
		} else if (se.getContext().equals("room-state-changed")) {
			handlerManager.fireEvent(new RoomStateChangedEvent());
		} else if (se.getContext().equals("room-info-changed")) {
			handlerManager.fireEvent(new RoomInfoChangedEvent());
		} else if (se.getContext().equals("surgeries-changed")) {
			// FIXME: solved on server side
			if (se.getStringData().isEmpty()) {
				GWT.log("data is empty");
			} else {
				handlerManager.fireEvent(new SurgeriesChangedEvent(se.getStringData()));
			}
		} else if (se.getContext().equals("surgery-del")) {
			handlerManager.fireEvent(new SurgeryRemovedEvent(se.getIntData()));
		} else if (se.getContext().equals("map-state-changed")) {
			SurgeryMapStates state = SurgeryMapStates.fromId(se.getIntData());
			int userId = Integer.parseInt(se.getExtra());
			handlerManager.fireEvent(new MapStateChangedEvent(state, userId));
		}
	}

	private static SurgeryAgent agent = null;
	public static void destroyAgent() {
		if (agent != null) {
			agent.close();
			agent = null;
		}
	}
	
	public static SurgeryAgent createAgent() {
		destroyAgent();
				
		agent = new SurgeryAgent(GWT.getHostPageBaseURL().replace("http", "ws") + "websocket/surgery");
		final Listener<MessageBoxEvent> listener = new Listener<MessageBoxEvent>() {			
			@Override
			public void handleEvent(MessageBoxEvent be) {
				Multitone.logout();
			}
		};
		agent.addSocketErrorHandler(new SocketErrorEventHandler() {			
			@Override
			public void onError(SocketErrorEvent event) {
				MessageBox.alert("Falha na conexão com o servidor servidor", "Por favor realize um novo login <br><b>" + event.getError() + "<b>", listener);
			}			
		});
		agent.addSocketCloseHandler(new SocketCloseEventHandler() {			
			@Override
			public void onClose(SocketCloseEvent event) {
				if (event.getReason().isEmpty()) {
					return;
				}
				MessageBox.alert("Conexão encerrada", "Por favor realize um novo login <br><b>" + event.getReason() + "<b>", listener);
			}
		});
		return agent;
	}
}
