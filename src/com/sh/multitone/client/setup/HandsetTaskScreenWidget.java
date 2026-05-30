package com.sh.multitone.client.setup;

import com.extjs.gxt.ui.client.Style.LayoutRegion;
import com.extjs.gxt.ui.client.event.BaseEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.util.Margins;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.LayoutContainer;
import com.extjs.gxt.ui.client.widget.form.FieldSet;
import com.extjs.gxt.ui.client.widget.layout.BorderLayout;
import com.extjs.gxt.ui.client.widget.layout.BorderLayoutData;
import com.extjs.gxt.ui.client.widget.layout.BoxLayout.BoxLayoutPack;
import com.extjs.gxt.ui.client.widget.layout.VBoxLayout;
import com.extjs.gxt.ui.client.widget.layout.VBoxLayout.VBoxLayoutAlign;
import com.google.gwt.core.client.Scheduler;
import com.google.gwt.core.shared.GWT;
import com.google.gwt.regexp.shared.MatchResult;
import com.google.gwt.regexp.shared.RegExp;
import com.google.gwt.user.client.Command;
import com.google.gwt.user.client.ui.AbsolutePanel;
import com.sh.multitone.client.setup.HandsetScreenWidget.ScreenEditListener;
import com.sh.multitone.shared.task.HandsetScreen;
import com.sh.multitone.shared.task.HandsetTaskAction;

public class HandsetTaskScreenWidget extends ContentPanel {
	private static final float CSS_ZOOM = 0.8f;
	private static final int WIDGET_HEIGHT = (int) (122 * CSS_ZOOM);
	private static final int WIDGET_WIDTH = (int) (132 * CSS_ZOOM);
	private ScreenEditListener listener;
	private HandsetTaskAction setup;
	AbsolutePanel appPanel = new AbsolutePanel();
	
	public HandsetTaskScreenWidget(HandsetTaskAction setup, final ScreenEditListener listener) {
		this.setup = setup;
		this.listener = listener;
		
		setHeaderVisible(false);
		setBorders(false);
		setLayout(new BorderLayout());
		
		FieldSet app = new FieldSet();
		app.setHeadingHtml("Interações");
		appPanel.setWidth("100%");
		appPanel.setHeight("100%");
		app.add(appPanel);
		BorderLayoutData centerData = new BorderLayoutData(LayoutRegion.CENTER);
		centerData.setMargins(new Margins(2,0,2,2));
		add(app, centerData);
		
		VBoxLayout layout = new VBoxLayout();
		layout.setVBoxLayoutAlign(VBoxLayoutAlign.STRETCH);
		layout.setPack(BoxLayoutPack.START);
		LayoutContainer container = new LayoutContainer(layout);
		
		FieldSet msgScreen = new FieldSet();
		
		msgScreen.setHeadingHtml("Tarefa já aceita");
		HandsetScreenWidget screen = new HandsetScreenWidget(setup.getDiscardedScreen(), listener);
		screen.addStyleName("apps");
		msgScreen.add(screen);
		container.add(msgScreen);
		
		msgScreen = new FieldSet();
		msgScreen.setHeadingHtml("Tarefa encerrada");
		screen = new HandsetScreenWidget(setup.getFinishedScreen(), listener);
		screen.addStyleName("apps");
		msgScreen.add(screen);
		container.add(msgScreen);
		
		BorderLayoutData rightData = new BorderLayoutData(LayoutRegion.EAST);
		rightData.setSize(WIDGET_HEIGHT + 60);
		rightData.setMargins(new Margins(2));
		add(container, rightData);
		
		Listener<BaseEvent> eventListener = new Listener<BaseEvent>() {
			@Override
			public void handleEvent(BaseEvent be) {
				Scheduler.get().scheduleDeferred(new Command() {					
					@Override
					public void execute() {
						render();
					}
				});
			}
		};
		addListener(Events.Render, eventListener);
		addListener(Events.Resize, eventListener);
	}
	
	public void render() {
		while (appPanel.getWidgetCount() > 0) appPanel.remove(0);
		Rect container = new Rect(appPanel.getOffsetWidth(), appPanel.getOffsetHeight());
		addApp(setup.getInitialScreen(), null, container, appPanel);
	}

	private class Rect {
		int x,y;
		int width = 0;
		int height = 0;
//		Rect(Rect other) {
//			this.x = other.x;
//			this.y = other.y;
//			this.width = other.width;
//			this.height = other.height;
//			dump();
//		}
//		Rect(int x, int y, int width, int height) {
//			this.x = x;
//			this.y = y;
//			this.width = width;
//			this.height = height;
//			dump();
//		}		
		Rect(int width, int height) { this.width = width; this.height = height; dump();}
		void dump() {
//			GWT.log("(" + x + "," + y + ")-(" + right() + "," + bottom() + ")");
		}
		int right() { return x + width; }
		int bottom() { return y + height; }
		int center() { return x + width / 2; }
		int middle() { return y + height / 2; }
		
		void setRight(int right) { this.x = right - width; }
		void setBottom(int bottom) { this.y = bottom - height; }
		void setCenter(int center) { this.x = center - width / 2; }
		void setMiddle(int middle) { this.y = middle - width / 2; }
		public void offsetX(int ho) { x += ho; }
		public void offsetY(int vo) { y += vo; }
	}

	private void addApp(HandsetScreen handsetScreen, HandsetScreen parent, Rect ref, AbsolutePanel container) {
		HandsetScreenWidget wm = new HandsetScreenWidget(handsetScreen, listener);
		wm.addStyleName("apps");
		if (parent == null) {
			ref = addScreen(wm, new Rect(container.getOffsetWidth(), container.getOffsetHeight()), "tc=tc", container);
		} else {
			if (parent.getResponses() == HandsetScreen.R_ACCEPT + HandsetScreen.R_REJECT) {
				if (parent.getScreen(HandsetScreen.R_ACCEPT) == handsetScreen) {
					ref = addScreen(wm, ref, "tc=b5l-5", container);
				} else {
					ref = addScreen(wm, ref, "tc=b5r5", container);
				}
			} else {
				ref = addScreen(wm, ref, "tc=b5c", container);
			}
		}
		int[] masks = { HandsetScreen.R_ACCEPT, HandsetScreen.R_REJECT, HandsetScreen.R_START, HandsetScreen.R_FINISH };
		for (int mask : masks) { 
			HandsetScreen s = handsetScreen.getScreen(mask);
			if (s == null) continue;
			addApp(s, handsetScreen, ref, container);
		}
		
	}
	
	private Rect addScreen(HandsetScreenWidget widget, Rect ref, String pos, AbsolutePanel container) {
		Rect r = new Rect(WIDGET_WIDTH,WIDGET_HEIGHT);
		
		RegExp rx = RegExp.compile("^([tmb])([\\+\\-]?\\d+)?([lcr])([\\+\\-]?\\d+)?\\=([tmb])([\\+\\-]?\\d+)?([lcr])([\\+\\-]?\\d+)?$");
		MatchResult match = rx.exec(pos);
	
		if (match != null && match.getGroupCount() == 9) {
			int vo0 = 0;
			int ho0 = 0;
			int vo1 = 0;
			int ho1 = 0;
			String v0 = match.getGroup(1);
			try { vo0 = Integer.parseInt(match.getGroup(2)); } catch (Exception e) { }
			String h0 = match.getGroup(3);
			try { ho0 = Integer.parseInt(match.getGroup(4)); } catch (Exception e) { }
			String v1 = match.getGroup(5);
			try { vo1 = Integer.parseInt(match.getGroup(6)); } catch (Exception e) { }
			String h1 = match.getGroup(7);
			try { ho1 = Integer.parseInt(match.getGroup(8)); } catch (Exception e) { }
	
			if ("t".equals(v0)) {
				r.y = getPoint(ref, v1); 
			} else if ("m".equals(v0)) {
				r.setMiddle(getPoint(ref, v1));
			} else if ("b".equals(v0)) {
				r.setBottom(getPoint(ref, v1));
			}
			if ("l".equals(h0)) {
				r.x = getPoint(ref, h1);
			} else if ("c".equals(h0)) {
				r.setCenter(getPoint(ref, h1));
			} else if ("r".equals(h0)) {
				r.setRight(getPoint(ref, h1));
			}
			r.offsetX(-ho0);
			r.offsetY(-vo0);
			r.offsetX(ho1);
			r.offsetY(vo1);			
		} else {
			GWT.log(pos);			
		}
			
		container.add(widget, r.x, r.y);
		
		return r;
	}
	
	private int getPoint(Rect r, String pos) {
		if ("t".equals(pos)) {
			return r.y;
		} else if ("m".equals(pos)) {
			return r.middle();
		} else if ("b".equals(pos)) {
			return r.bottom();
		} else if ("l".equals(pos)) {
			return r.x;
		} else if ("c".equals(pos)) {
			return r.center();
		} else if ("r".equals(pos)) {
			return r.right();
		}
		return 0;
		
	}
}
