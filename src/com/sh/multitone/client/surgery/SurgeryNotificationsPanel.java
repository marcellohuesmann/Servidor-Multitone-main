package com.sh.multitone.client.surgery;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.Style.Scroll;
import com.extjs.gxt.ui.client.core.Template;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.IconButtonEvent;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.util.IconHelper;
import com.extjs.gxt.ui.client.util.Margins;
import com.extjs.gxt.ui.client.util.Params;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.Label;
import com.extjs.gxt.ui.client.widget.LayoutContainer;
import com.extjs.gxt.ui.client.widget.WidgetComponent;
import com.extjs.gxt.ui.client.widget.button.ToggleButton;
import com.extjs.gxt.ui.client.widget.button.ToolButton;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.extjs.gxt.ui.client.widget.layout.FlowLayout;
import com.extjs.gxt.ui.client.widget.layout.VBoxLayoutData;
import com.extjs.gxt.ui.client.widget.tips.ToolTipConfig;
import com.extjs.gxt.ui.client.widget.toolbar.ToolBar;
import com.google.gwt.event.dom.client.ClickEvent;
import com.google.gwt.event.dom.client.ClickHandler;
import com.google.gwt.event.logical.shared.CloseEvent;
import com.google.gwt.event.logical.shared.CloseHandler;
import com.google.gwt.event.logical.shared.HasCloseHandlers;
import com.google.gwt.event.logical.shared.HasOpenHandlers;
import com.google.gwt.event.logical.shared.OpenEvent;
import com.google.gwt.event.logical.shared.OpenHandler;
import com.google.gwt.event.shared.EventBus;
import com.google.gwt.event.shared.GwtEvent;
import com.google.gwt.event.shared.HandlerRegistration;
import com.google.gwt.event.shared.SimpleEventBus;
import com.google.gwt.i18n.client.DateTimeFormat;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.Image;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.SurgeryConfig;
import com.sh.multitone.shared.SurgeryMilestone;
import com.sh.multitone.shared.SurgeryNotification;
import com.sh.multitone.shared.SurgeryStep;
import com.sh.multitone.shared.SurgeryStep.SurgerySteps;
public class SurgeryNotificationsPanel extends ContentPanel implements HasOpenHandlers<SurgeryNotification>, HasCloseHandlers<SurgeryNotification> {
	
	private class AlarmItem extends ContentPanel implements HasOpenHandlers<SurgeryNotification>, HasCloseHandlers<SurgeryNotification> {
		private EventBus bus = new SimpleEventBus();
		public AlarmItem(final SurgeryNotification notification) {
			this(notification, true);
		}
		public AlarmItem(final SurgeryNotification notification, boolean roomAsTitle) {
			
			if (notification.getType().closable) {
				getHeader().addTool( new ToolButton("x-tool-close", new SelectionListener<IconButtonEvent>() {  
					@Override  
					public void componentSelected(IconButtonEvent ce) {
						CloseEvent.fire(AlarmItem.this, notification);
					}  
				}));				
			}
			
			if (roomAsTitle) {
				setHeadingHtml(getRoomLabel(notification));
			} else {
				setHeadingHtml(notification.getType().desc);
			}
			addStyleName("framed-force-border");
			addStyleName("small-header");

			AlarmWidget w = new AlarmWidget(notification, roomAsTitle);
			w.addOpenHandler(new OpenHandler<SurgeryNotification>() {
				@Override
				public void onOpen(OpenEvent<SurgeryNotification> event) {
					OpenEvent.fire(AlarmItem.this, notification);
				}
			});
			add(w);		
		}
		
		@Override
		public void fireEvent(GwtEvent<?> event) {
			bus.fireEvent(event);
		}

		@Override
		public HandlerRegistration addOpenHandler(OpenHandler<SurgeryNotification> handler) {
			return bus.addHandler(OpenEvent.getType(), handler);
		}
		
		@Override
		public HandlerRegistration addCloseHandler(CloseHandler<SurgeryNotification> handler) {
			return bus.addHandler(CloseEvent.getType(), handler);
		}
	}

	private class AlarmWidget extends FlowPanel implements HasOpenHandlers<SurgeryNotification> {
		private EventBus bus = new SimpleEventBus();
		
		public AlarmWidget(final SurgeryNotification notification, boolean byRoom) {
			this(notification, byRoom, false);
		}
		
		public AlarmWidget(final SurgeryNotification notification, boolean byRoom, boolean hideType) {
			setStyleName("alarm-widget");
			if (hideType) addStyleName("no-type");
			
			Label line1 = new Label(byRoom ? notification.getType().desc : getRoomLabel(notification));
			line1.setStyleName("alarm-line-1");			
			Label line2 = new Label(getMilestoneLabel(notification));
			line2.setStyleName("alarm-line-2");
			Label line3 = new Label(getSurgeryLabel(notification));
			line3.setStyleName("alarm-line-3");
			Label line4 = new Label(notification.getCreateReason());
			line4.setStyleName("alarm-line-4");
			Label line5 = new Label(getDateCreatedLabel(notification));
			line5.setStyleName("alarm-line-5");
				
			ClickHandler handler = new ClickHandler() {				
				@Override
				public void onClick(ClickEvent event) {
					OpenEvent.fire(AlarmWidget.this, notification);
				}
			};
			Image icon = IconHelper.create("favicon-32x32.png", 32, 32).createImage();
			icon.addClickHandler(handler);
			
			FlowPanel left = new FlowPanel();
			left.setStyleName("alarm-widget-left");
			if (!hideType) {
				left.add(line1);
				left.add(line2);
			}
			left.add(line3);
			left.add(line4);
			left.add(line5);
			
			FlowPanel right = new FlowPanel();
			right.setStyleName("alarm-widget-right");
			right.add(icon);
//			right.add(user);
			
			add(right); // (fixed / variable technique)
			add(left);
		}
		
		@Override
		public void fireEvent(GwtEvent<?> event) {
			bus.fireEvent(event);
		}

		@Override
		public HandlerRegistration addOpenHandler(OpenHandler<SurgeryNotification> handler) {
			return bus.addHandler(OpenEvent.getType(), handler);
		}		
	}
	
	private class AlarmGroup extends ContentPanel implements HasOpenHandlers<SurgeryNotification>, HasCloseHandlers<SurgeryNotification>  {
		private EventBus bus = new SimpleEventBus();
		public AlarmGroup(final List<SurgeryNotification> notifications, final boolean groupByRoom) {
			for (SurgeryNotification n : notifications) {
				if (n.getType().closable) {
					getHeader().addTool( new ToolButton("x-tool-close", new SelectionListener<IconButtonEvent>() {  
						@Override  
						public void componentSelected(IconButtonEvent ce) {
							for (SurgeryNotification n : notifications) {
								if (n.getType().closable) CloseEvent.fire(AlarmGroup.this, n);
							}
						}  
					}));				
					break;
				}
			}
			
			final SurgeryNotification notification = notifications.get(0);
			
			addStyleName("framed-force-border");
			addStyleName("small-header");

			String title = groupByRoom ? getRoomLabel(notification) : notification.getType().desc;
			if (notifications.size() == 1) {
				setHeadingHtml(title);
			} else {
				setHeadingHtml(title + " - " + notifications.size() + " alertas");
			}
			
			AlarmWidget widget = new AlarmWidget(notification, groupByRoom);
			widget.addOpenHandler(new OpenHandler<SurgeryNotification>() {
				@Override
				public void onOpen(OpenEvent<SurgeryNotification> event) {
					OpenEvent.fire(AlarmGroup.this, notification);
				}
			});
			add(widget);

			final ToolBar bar = new ToolBar();			
			int max = 3;
			int count = 0;
			for (final SurgeryNotification n : notifications) {
				if (n == notification)
					continue;								

				count++;

				if (count > max) {
					/*
					int remaining = notifications.size() - max - 1;
					com.google.gwt.user.client.ui.Label more = new com.google.gwt.user.client.ui.Label("<<" + remaining);
					more.setStyleName("alarm-more");
//					more.getElement().getStyle().setBackgroundColor(Tools.getAlarmColor(a.getPriority()));
//					more.getElement().getStyle().setColor(Tools.getContrastColor(Tools.getAlarmColor(a.getPriority()));				
					more.addClickHandler(new ClickHandler() {						
						@Override
						public void onClick(ClickEvent event) {
							MoreAlarmsDialog d = new MoreAlarmsDialog(notifications, btnRooms.isPressed());
							d.addOpenHandler(new OpenHandler<SurgeryNotification>() {
								@Override
								public void onOpen(OpenEvent<SurgeryNotification> event) {
									OpenEvent.fire(AlarmGroup.this, event.getTarget());
								}
							});
							d.show();
						}
					});
					bar.add(new WidgetComponent(more));
					*/
					break;
				} else {
					Image img = IconHelper.create("favicon-32x32.png", 32, 32).createImage();
					img.setStyleName("alarm-queue");
					img.addClickHandler(new ClickHandler() {				
						@Override
						public void onClick(ClickEvent event) {
							OpenEvent.fire(AlarmGroup.this, n);
						}
					});
				
					Params params = new Params();
					params.set("line1", groupByRoom ? n.getType().desc : getRoomLabel(n));
					params.set("line2", getMilestoneLabel(n)); 
					params.set("line3", getSurgeryLabel(n));
					params.set("line4", n.getCreateReason());
					params.set("line5", getDateCreatedLabel(n));
					ToolTipConfig config = new ToolTipConfig();				
					config.setTemplate(new Template(getTemplate()));
					config.setParams(params);
					
					FlowPanel p = new FlowPanel();
//					p.getElement().setInnerHTML(a.getLogicalDevice().getName());
					p.setStyleName("bar-label");
										
					LayoutContainer lc = new LayoutContainer(new FlowLayout());
					lc.addStyleName("icon-outer");
					
					lc.add(img);
					lc.add(p);
					
					lc.setToolTip(config);
					bar.add(lc);				
				}
				
			}
			
			if (count > 0) {
				setBottomComponent(bar);
				
				com.google.gwt.user.client.ui.Label more = new com.google.gwt.user.client.ui.Label(">>");
				more.setStyleName("alarm-more");
//				more.getElement().getStyle().setBackgroundColor(Tools.getAlarmColor(a.getPriority()));
//				more.getElement().getStyle().setColor(Tools.getContrastColor(Tools.getAlarmColor(a.getPriority()));				
				more.addClickHandler(new ClickHandler() {						
					@Override
					public void onClick(ClickEvent event) {
						MoreAlarmsDialog d = new MoreAlarmsDialog(notifications, btnRooms.isPressed());
						d.addOpenHandler(new OpenHandler<SurgeryNotification>() {
							@Override
							public void onOpen(OpenEvent<SurgeryNotification> event) {
								OpenEvent.fire(AlarmGroup.this, event.getTarget());
							}
						});
						d.show();
					}
				});
				bar.add(new WidgetComponent(more));
			}
		}
		
		private native String getTemplate() /*-{
		    var html = [ 
		    '<div class="alarm-widget as-tooltip">',
		    '<div class="alarm-widget-right">',
		    '{icon}',
		    '</div>', 
		    '<div class="alarm-widget-left">',
		    '<label class="alarm-line-1">{line1}</label>',
		    '<label class="alarm-line-2">{line2}</label>',
		    '<label class="alarm-line-3">{line3}</label>',
		    '<label class="alarm-line-4">{line4}</label>',
		    '<label class="alarm-line-5">{line5}</label>',
		    '</div>', 
		    '</div>' 
		    ]; 
			return html.join("");
			}-*/; 
		
		@Override
		public void fireEvent(GwtEvent<?> event) {
			bus.fireEvent(event);	
		}

		@Override
		public HandlerRegistration addOpenHandler(OpenHandler<SurgeryNotification> handler) {
			return bus.addHandler(OpenEvent.getType(), handler);
		}
		
		@Override
		public HandlerRegistration addCloseHandler(CloseHandler<SurgeryNotification> handler) {
			return bus.addHandler(CloseEvent.getType(), handler);
		}				
	}
	
	private class MoreAlarmsDialog extends Dialog implements HasOpenHandlers<SurgeryNotification>, HasCloseHandlers<SurgeryNotification> {
		private EventBus bus = new SimpleEventBus();
		public MoreAlarmsDialog(final List<SurgeryNotification> notifications, boolean byRoom) {
			final SurgeryNotificationsPanel surgeryNotificationsPanel = SurgeryNotificationsPanel.this;
			SurgeryNotification ref = notifications.get(0);
			String title = byRoom ? getRoomLabel(ref) : ref.getType().desc; 
			setHeadingHtml(title + " - " + notifications.size() + " alertas");
			setPagePosition(surgeryNotificationsPanel.getAbsoluteLeft() + surgeryNotificationsPanel.getOffsetWidth(), surgeryNotificationsPanel.getAbsoluteTop());
			setHeight(surgeryNotificationsPanel.getOffsetHeight());
			setModal(true);
			setAutoHide(true);
			setButtons("");
			setResizable(false);
			setScrollMode(Scroll.AUTO);		
			
			final OpenHandler<SurgeryNotification> handler = new OpenHandler<SurgeryNotification>() {
				@Override
				public void onOpen(OpenEvent<SurgeryNotification> event) {
					OpenEvent.fire(MoreAlarmsDialog.this, event.getTarget());
					hide();
				}
			};
			VBoxLayoutData data = new VBoxLayoutData();
			data.setFlex(1);
			data.setMargins(new Margins(5));

			for (SurgeryNotification a : notifications) {
				AlarmItem w = new AlarmItem(a, byRoom);
				w.addOpenHandler(handler);
				add(w, data);
			}
		}
		
		@Override
		public void fireEvent(GwtEvent<?> event) {
			bus.fireEvent(event);
		}

		@Override
		public HandlerRegistration addOpenHandler(OpenHandler<SurgeryNotification> handler) {
			return bus.addHandler(OpenEvent.getType(), handler);
		}

		@Override
		public HandlerRegistration addCloseHandler(CloseHandler<SurgeryNotification> handler) {
			return bus.addHandler(CloseEvent.getType(), handler);
		}						
	}	
	
	private EventBus bus = new SimpleEventBus();
	private ContentPanel notificationsPanel;
	private ToggleButton btnRooms;
	private ToggleButton btnType;
	private ToggleButton btnList;
	private SurgeryConfig config;
	private List<SurgeryNotification> notifications;
	public SurgeryNotificationsPanel(final SurgeryConfig config) {
		this.config = config;
		setHeadingHtml("Notificações");
		addStyleName("notification");
		setLayout(new FitLayout());
		ToolBar bar = new ToolBar();		
		btnRooms = new ToggleButton("Sala");
		btnRooms.setToggleGroup("bar");
		btnRooms.setAllowDepress(false);
		btnRooms.setWidth(65);
		btnRooms.addStyleName("notification");
		btnType = new ToggleButton("Tipo");			
		btnType.setToggleGroup("bar");
		btnType.setAllowDepress(false);
		btnType.setWidth(65);
		btnType.addStyleName("notification");
		btnList = new ToggleButton("Lista");			
		btnList.setToggleGroup("bar");
		btnList.setAllowDepress(false);
		btnList.setWidth(65);
		btnList.addStyleName("notification");
		setTopComponent(bar);
		bar.setAlignment(HorizontalAlignment.CENTER);
		bar.add(btnRooms);
		bar.add(btnType);
		bar.add(btnList);		
		bar.setSpacing(5);

		notificationsPanel = new ContentPanel();
		notificationsPanel.setHeaderVisible(false);
		notificationsPanel.setScrollMode(Scroll.AUTO);
		notificationsPanel.setBodyBorder(false);
		notificationsPanel.getHeader().addStyleName("notifications");

		SelectionListener<ButtonEvent> listener = new SelectionListener<ButtonEvent>() {			
			@Override
			public void componentSelected(ButtonEvent ce) {
				showNotifications();
			}
		};
		btnList.addSelectionListener(listener);
		btnType.addSelectionListener(listener);
		btnRooms.addSelectionListener(listener);

		add(notificationsPanel);
		btnType.toggle(true);
	}
	
	private void showNotifications() {
		Collections.sort(notifications, new Comparator<SurgeryNotification>() {
			@Override
			public int compare(SurgeryNotification o1, SurgeryNotification o2) {
				if (btnType.isPressed()) {
					int c = o1.getDateCreated().compareTo(o2.getDateCreated());
					if (c == 0) {
						String r1 = getRoomLabel(o1);
						String r2 = getRoomLabel(o2);
						if (r1 != null && r2 != null) {
							c = r1.compareTo(r2);
						}
					}
					return c;
				} else {
					int c = getRoomLabel(o1).compareTo(getRoomLabel(o2));
					if (c == 0) {
						c = o1.getDateCreated().compareTo(o2.getDateCreated());
					}
					return c;
				}
			}
		});

		final OpenHandler<SurgeryNotification> openHandler = new OpenHandler<SurgeryNotification>() {
			@Override
			public void onOpen(OpenEvent<SurgeryNotification> event) {
				OpenEvent.fire(SurgeryNotificationsPanel.this, event.getTarget());
			}
		};

		final CloseHandler<SurgeryNotification> closeHandler = new CloseHandler<SurgeryNotification>() {
			@Override
			public void onClose(CloseEvent<SurgeryNotification> event) {
				CloseEvent.fire(SurgeryNotificationsPanel.this, event.getTarget());
			}
		};

		VBoxLayoutData data = new VBoxLayoutData();
		data.setFlex(1);
		data.setMaxWidth(250);
		data.setMargins(new Margins(5));

		notificationsPanel.removeAll();

		if (btnList.isPressed()) {
			for (SurgeryNotification n : notifications) {
				AlarmItem w = new AlarmItem(n);
				w.addOpenHandler(openHandler);
				w.addCloseHandler(closeHandler);
				notificationsPanel.add(w, data);
			}
		} else {
			Map<String, List<SurgeryNotification>> groups = new LinkedHashMap<String, List<SurgeryNotification>>();
			for (SurgeryNotification n : notifications) {
				String key;
				if (btnType.isPressed()) {
					key = n.getType().desc;	
				} else { // btnRoom
					if (n.getSurgery() == null) continue;
					key = getRoomLabel(n);
				}
				
				List<SurgeryNotification> list = groups.get(key);
				if (list == null) {
					list = new ArrayList<SurgeryNotification>();
					groups.put(key, list);
				}
				list.add(n);
			}

			for (List<SurgeryNotification> list : groups.values()) {
				AlarmGroup w = new AlarmGroup(list, btnRooms.isPressed());
				notificationsPanel.add(w, data);
				w.addOpenHandler(openHandler);
				w.addCloseHandler(closeHandler);
			}
		}
				
		notificationsPanel.layout();
		
		updateAlarmCount();

	}

	private String getSurgeryLabel(SurgeryNotification notification) {
		if (notification.getSurgery() == null) {
			return "";
		} else {
			return notification.getSurgery().getMvId() + " " + Tools.getInterval(notification.getSurgery().getSetupInterval());
		}
	}

	private String getMilestoneLabel(SurgeryNotification notification) {
		SurgerySteps s = notification.getStep();
		if (s == null) return "";
		if (notification.getSurgery() == null) return s.desc;
		SurgeryStep step = notification.getSurgery().getStep(s);
		SurgeryMilestone milestone = step.getMilestone();		
		return s.desc + " - " + Tools.getInterval(milestone.getExpected());
	}

	private String getRoomLabel(SurgeryNotification notification) {
		if (notification.getSurgery() == null) return "N/A";
		return config.getRoomLabelById(notification.getSurgery().getBedId());
	}
	
	private String getDateCreatedLabel(SurgeryNotification notification) {
		DateTimeFormat DTF_IN = DateTimeFormat.getFormat("yyyy-MM-dd'T'HH:mm:ss");
		DateTimeFormat DTF_OUT = DateTimeFormat.getFormat("dd/MM/yyyy HH:mm:ss");
		return DTF_OUT.format(DTF_IN.parse(notification.getDateCreated()));
	}

	private void updateAlarmCount() {
		if (notifications.isEmpty()) {	
			setHeadingHtml("Notificações");
		} else {
			setHeadingHtml("Notificações <mark class=\"notification orange\">" + notifications.size() + "</mark>");
		}
	}

	public void addNotifications(List<SurgeryNotification> notifications) {
		this.notifications = notifications;
		showNotifications();
	}

	public void removeNotification(int notificationId) {
		Iterator<SurgeryNotification> it = notifications.iterator();
		while (it.hasNext()) {
			if (it.next().getId() == notificationId) {
				it.remove();
				break;
			}
		}
		showNotifications();
	}

	@Override
	public void fireEvent(GwtEvent<?> event) {
		bus.fireEvent(event);
	}

	@Override
	public HandlerRegistration addOpenHandler(OpenHandler<SurgeryNotification> handler) {
		return bus.addHandler(OpenEvent.getType(), handler);
	}

	@Override
	public HandlerRegistration addCloseHandler(CloseHandler<SurgeryNotification> handler) {
		return bus.addHandler(CloseEvent.getType(), handler);	
	}
}