package com.sh.multitone.client.surgery;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;

import com.extjs.gxt.ui.client.Style.LayoutRegion;
import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.event.BaseEvent;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.ComponentEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.IconButtonEvent;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.MessageBoxEvent;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.util.IconHelper;
import com.extjs.gxt.ui.client.util.Margins;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.MessageBox;
import com.extjs.gxt.ui.client.widget.Status;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.button.ToolButton;
import com.extjs.gxt.ui.client.widget.form.TextField;
import com.extjs.gxt.ui.client.widget.layout.BorderLayout;
import com.extjs.gxt.ui.client.widget.layout.BorderLayoutData;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.extjs.gxt.ui.client.widget.toolbar.FillToolItem;
import com.extjs.gxt.ui.client.widget.toolbar.SeparatorToolItem;
import com.extjs.gxt.ui.client.widget.toolbar.ToolBar;
import com.google.gwt.core.client.JavaScriptObject;
import com.google.gwt.core.client.JsArrayMixed;
import com.google.gwt.core.client.JsArrayString;
import com.google.gwt.event.logical.shared.CloseEvent;
import com.google.gwt.event.logical.shared.CloseHandler;
import com.google.gwt.event.logical.shared.OpenEvent;
import com.google.gwt.event.logical.shared.OpenHandler;
import com.google.gwt.event.shared.HandlerRegistration;
import com.google.gwt.i18n.client.DateTimeFormat;
import com.google.gwt.i18n.client.NumberFormat;
import com.google.gwt.user.client.History;
import com.google.gwt.user.client.Timer;
import com.google.gwt.user.client.Window;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.MainMenuPanel.MainMenuOptions;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.client.calendar.ClickedEvent;
import com.sh.multitone.client.calendar.ClickedEventHandler;
import com.sh.multitone.client.calendar.DroppedEvent;
import com.sh.multitone.client.calendar.DroppedEventHandler;
import com.sh.multitone.client.calendar.Event;
import com.sh.multitone.client.calendar.ResizedEvent;
import com.sh.multitone.client.calendar.ResizedEventHandler;
import com.sh.multitone.client.surgery.SurgeryMenu.SurgeryMenuOptions;
import com.sh.multitone.client.surgery.agent.MapChangedEvent;
import com.sh.multitone.client.surgery.agent.MapChangedEventHandler;
import com.sh.multitone.client.surgery.agent.MapStateChangedEvent;
import com.sh.multitone.client.surgery.agent.MapStateChangedEventHandler;
import com.sh.multitone.client.surgery.agent.NotificationReceivedEvent;
import com.sh.multitone.client.surgery.agent.NotificationReceivedEventHandler;
import com.sh.multitone.client.surgery.agent.NotificationRemovedEvent;
import com.sh.multitone.client.surgery.agent.NotificationRemovedEventHandler;
import com.sh.multitone.client.surgery.agent.RoomInfoChangedEvent;
import com.sh.multitone.client.surgery.agent.RoomInfoChangedEventHandler;
import com.sh.multitone.client.surgery.agent.RoomStateChangedEvent;
import com.sh.multitone.client.surgery.agent.RoomStateChangedEventHandler;
import com.sh.multitone.client.surgery.agent.SurgeriesChangedEvent;
import com.sh.multitone.client.surgery.agent.SurgeriesChangedEventHandler;
import com.sh.multitone.client.surgery.agent.SurgeryAgent;
import com.sh.multitone.client.surgery.agent.SurgeryRemovedEvent;
import com.sh.multitone.client.surgery.agent.SurgeryRemovedEventHandler;
import com.sh.multitone.shared.DateInterval;
import com.sh.multitone.shared.KeyValueModel;
import com.sh.multitone.shared.Surgery;
import com.sh.multitone.shared.Surgery.SurgeryStates;
import com.sh.multitone.shared.SurgeryMap;
import com.sh.multitone.shared.SurgeryMap.SurgeryMapStates;
import com.sh.multitone.shared.SurgeryMap.SurgeryRoomStates;
import com.sh.multitone.shared.SurgeryMilestone.SurgeryMilestoneStates;
import com.sh.multitone.shared.SurgeryNotification;
import com.sh.multitone.shared.SurgeryRoomInfo;
import com.sh.multitone.shared.SurgeryStep;
import com.sh.multitone.shared.SurgeryStep.SurgerySteps;
import com.sh.multitone.shared.User.UserRights;


public class SurgeryMapControlPanel extends AbstractSurgeryMapPanel implements 
	OpenHandler<SurgeryNotification>, CloseHandler<SurgeryNotification>, 
	ClickedEventHandler, DroppedEventHandler, ResizedEventHandler,	
	NotificationReceivedEventHandler, NotificationRemovedEventHandler, 
	MapChangedEventHandler, RoomStateChangedEventHandler, RoomInfoChangedEventHandler,
	SurgeriesChangedEventHandler, SurgeryRemovedEventHandler, 
	MapStateChangedEventHandler {  
	
//	private static boolean CLEANING = true;
//	private static boolean FIXED_MARK = false;
	
	private SurgeryNotificationsPanel notificationsPanel;
	private SurgeryAgent agent;
	private List<HandlerRegistration> registrations = new ArrayList<HandlerRegistration>();
	private TextField<String> dateField;
	private Button gridButton;
	private Status messageStatus;
	private Status mapStatus;
	private Status timerStatus;
	private Button timerButton;
	private Button stateButton;
	private Button cancelButton;
	private Button testButton;
	private Timer timer;
	private long maintenanceTimeout;
	private long maintenanceLimit;
	private TextField<String> coordinator;
	private SurgeryDialog currentDialog;
	
	public SurgeryMapControlPanel() {
		setHeaderVisible(true);
		setHeadingText(MainMenuOptions.SURGERY.title + " - " + SurgeryMenuOptions.OPERATION.title);
		getHeader().addTool( new ToolButton("x-tool-close", new SelectionListener<IconButtonEvent>() {  
			@Override  
			public void componentSelected(IconButtonEvent ce) {
				History.newItem(MainMenuOptions.SURGERY.historyToken);
			}  
		}));

		BorderLayout layout = new BorderLayout();		
		setLayout(layout);		
				
		addListener(Events.Resize, new Listener<ComponentEvent>() {
			@Override
			public void handleEvent(ComponentEvent be) {
				if (cal != null) cal.resize();
			}
		});

		addListener(Events.Detach, new Listener<BaseEvent>() {
			@Override
			public void handleEvent(BaseEvent be) {
				for (HandlerRegistration r : registrations) {
					r.removeHandler();
				}
				SurgeryAgent.destroyAgent();
			}
		});
				
	}
	
	private void cancelAndExitEditMode() {
		Multitone.svc.exitEditMode(null, new AsyncCallback<Void>() {
			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Falha ao salvar alterações do mapa", caught);
			}

			@Override
			public void onSuccess(Void caught) {
				Window.Location.reload();
			}
		});
	}
	
	private void enterEditMode() {
		Multitone.svc.enterEditMode(map, new AsyncCallback<Void>() {
			@Override
			public void onFailure(Throwable caught) {
				stateButton.setEnabled(true);
				Tools.handleException("Falha ao ativar alteração de mapa", caught);
			}

			@Override
			public void onSuccess(Void result) {
				MessageBox.info("O mapa está em modo de alteração", "As cirurgias em andamento não poderão ser alteradas. "
						+ "Os eventos do fluxo de trabalho não serão atualizados até a conclusão das alterações.", 
						new Listener<MessageBoxEvent>() {
							@Override
							public void handleEvent(MessageBoxEvent be) {
								cal.removeAll();
								JsArrayMixed batch = JavaScriptObject.createArray().cast();
								List<Event> events = createCalendarSetup(map);
								for (Event e : events) {
									Surgery surgery = getSurgeryFromEvent(e);
									if (surgery.isLocked()) {
										e.setEditable(false);
										e.setResourceEditable(false);
										e.setDurationEditable(false);
									}
									if ("TASY".equals(config.getMode())) {
										e.setResourceEditable(false);
									}
								}
								cal.batchAddEvents(batch, events);
								cal.processBatch(batch);
								cal.setReadonly(false);
								stateButton.setEnabled(true);				
								applyMarks(markOverlapped());
							}
						});
			}
		});			
	}
	
	private void saveAndExitEditMode() {
		for (Surgery s : map.getSurgeries()) {
			Event e = cal.getEventById(s.getMvId() + "");
			e.dump();
			s.setBedId(Integer.parseInt(e.getResourceId()));			
			s.setSetupInterval(new DateInterval(e.getStart(), e.getEnd()));
			s.setState(s.getBedId() == 0 ? SurgeryStates.PENDING : s.getState());
		}
		stateButton.setEnabled(false);
		Multitone.svc.exitEditMode(map, new AsyncCallback<Void>() {
			@Override
			public void onFailure(Throwable caught) {
				stateButton.setEnabled(true);
				if (caught.getMessage() != null && caught.getMessage().startsWith("Aviso")) {
					MessageBox.alert("Falha ao salvar alterações do mapa", caught.getMessage() + "<br>O mapa sairá do modo de edição para ser recarregado.", new Listener<MessageBoxEvent>() {					
						@Override
						public void handleEvent(MessageBoxEvent be) {
							cancelAndExitEditMode();
						}
					});
				} else {
					Tools.handleException("Falha ao salvar alterações do mapa", caught);
				}
			}

			@Override
			public void onSuccess(Void caught) {
				Window.Location.reload();
			}
		});
	}

	private void updateStatus() {		
		if (map != null) {
		}
				
		for (SurgeryMapStates s : SurgeryMapStates.values()) {
			mapStatus.removeStyleName(s.name().toLowerCase());
		}

		if (map == null) {
			Date mapDate = new Date();
			dateField.setValue(DateTimeFormat.getFormat("d 'de' MMMM 'de' yyyy").format(mapDate));
			coordinator.setValue(null);
			messageStatus.setText("");
			mapStatus.setText("Aguardando");
			stateButton.setVisible(false);
			gridButton.setVisible(false);
			testButton.setVisible(false);
		} else {
			Date mapDate = new Date(map.getMapDate());
			dateField.setValue(DateTimeFormat.getFormat("d 'de' MMMM 'de' yyyy").format(mapDate));
			coordinator.setValue(map.getCoordinator());
			gridButton.setVisible(true);
			testButton.setVisible(true);	
			int total = 0;
			int ready = 0;
			int pending = 0;
			int pendingMv = 0;
			int processed = 0;
			int ontime = 0;
			for (Surgery s : map.getSurgeries()) {
				if (s.getOriginalMapId() != 0) continue;
				
				total++;
				if (s.getState() == SurgeryStates.EXECUTED){
					ready++;
				} else if (s.getState() == SurgeryStates.PENDING) {
					if (s.getBedId() == 0) {
						pendingMv++;
					} else {
						pending++;
					}
				}
				
				if (s.getState() == SurgeryStates.EXECUTED) {
					processed++;
					Date d0 = DTF_IN.parse(s.getScheduleInterval().getStartDate());
					Date d1 = DTF_IN.parse(s.getStep(SurgerySteps.PATIENT_ARRIVAL).getFinish().getDate());
					long startDelay = d1.getTime() - d0.getTime();
					if (startDelay/1000 < config.getSpMaxDelay()) {
						ontime++; 
					}
				} else if (s.getState() == SurgeryStates.CONFIGURED) {
					Date d0 = DTF_IN.parse(s.getScheduleInterval().getStartDate());
					Date d1;
					if (s.getStep(SurgerySteps.PATIENT_ARRIVAL).getFinish().isSet()) {
						d1 = DTF_IN.parse(s.getStep(SurgerySteps.PATIENT_ARRIVAL).getFinish().getDate());
						long startDelay = d1.getTime() - d0.getTime();
						processed++;
						if (startDelay/1000 < config.getSpMaxDelay()) {
							ontime++; 
						}
					} else {
						d1 = new Date();
						long startDelay = d1.getTime() - d0.getTime();
						if (startDelay > 0) {
							processed++;
							if (startDelay/1000 < config.getSpMaxDelay()) {
								ontime++; 
							}
						}
					}
				}
			}
			
			if (map.getState() == SurgeryMapStates.RUNNING) {
				String htmlStatus = "Cirurgias:&nbsp;" + total + "&nbsp;Executadas:&nbsp;" + ready + "&nbsp;Novas:&nbsp;" + pendingMv;
				if (processed != 0) {
					float pc = (float) ontime / processed * 100.f;
					String toolTip = "Pontualidade cirúrgica: " + ontime + "/" + processed; 
					String className = pc >= config.getSpTargetPercent() ? "sp-inrange" : "sp-outofrange"; 
					htmlStatus += "&nbsp;<span title=\"" + toolTip + "\" class=\"" + className + "\">PC:&nbsp;" + 
					NumberFormat.getFormat("0.00").format(pc) + "%</span>";
				}				
				messageStatus.setHtml(htmlStatus);
			} else if (map.getState() == SurgeryMapStates.EDITING) {
				messageStatus.setText("Cirurgias: " + total + 
						" Executadas: " + ready +
						" Novas: " + pendingMv +
						" Configurando: " + pending);
			}
			
			mapStatus.setText(map.getState().desc);
			mapStatus.addStyleName(map.getState().name().toLowerCase());
			switch (map.getState()) {
			case EDITING:
				cancelButton.setVisible(map.getEditUserId() == Multitone.user.getIdUser());
				stateButton.setVisible(map.getEditUserId() == Multitone.user.getIdUser());
				stateButton.setIcon(IconHelper.create("accept.png"));
				stateButton.setTitle("Ativar");
				stateButton.setEnabled(pending == 0);
				testButton.setEnabled(false);
				if (map.getEditUserId() == Multitone.user.getIdUser() && !timer.isRunning()) {
					timerButton.setVisible(true);
					timerStatus.setVisible(true);
					timerStatus.addStyleName("map-maintenance-timer");
					long now = new Date().getTime(); 
					maintenanceTimeout = now + config.getMaintenanceSeconds() * 1000;
					maintenanceLimit = now + config.getMaintenanceLimitSeconds() * 1000;
					timer.scheduleRepeating(500);
					coordinator.setReadOnly(false);
				}
				break;
			case RUNNING:
				cancelButton.setVisible(false);
				stateButton.setVisible(true);
				stateButton.setIcon(IconHelper.create("calendar-edit.png"));
				stateButton.setTitle("Alterar");
				stateButton.setEnabled(true);
				testButton.setEnabled(true);
				break;
			case READY:
			default:
				cancelButton.setVisible(false);
				stateButton.setVisible(false);
				stateButton.setText("Alterar");
				stateButton.setData("toState", SurgeryMapStates.EDITING);
				stateButton.setEnabled(false);
				testButton.setEnabled(false);
				break;			
			}
			
			if (map.getState() == SurgeryMapStates.EDITING) {
				setEnabled(map.getEditUserId() == Multitone.user.getIdUser());						
			} else {
				setEnabled(true);
			}
		}
	}
	
	@Override
	protected void surgeryConfigReceived() {
		notificationsPanel = new SurgeryNotificationsPanel(config);
		notificationsPanel.addOpenHandler(this);
		notificationsPanel.addCloseHandler(this);
		
		BorderLayoutData leftData = new BorderLayoutData(LayoutRegion.WEST);
		leftData.setMargins(new Margins(5, 0, 5, 5));
		leftData.setSize(300);
		leftData.setCollapsible(true);
		
		add(notificationsPanel, leftData);

		BorderLayoutData centerData = new BorderLayoutData(LayoutRegion.CENTER);
		centerData.setMargins(new Margins(5));

		dateField = new TextField<String>();
		dateField.setReadOnly(true);
		
		testButton = new Button();
		testButton.setIcon(IconHelper.create("add.gif"));
		testButton.setTitle("Adicionar cirurgia teste");
		testButton.addSelectionListener(new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(ButtonEvent ce) {
				final TestSurgeryDialog d = new TestSurgeryDialog(map);
				d.show();
			}
		});
		
		gridButton = new Button();
		gridButton.setIcon(IconHelper.create("ext-gwt/desktop/images/grid.png"));
		gridButton.setTitle("Lista de cirurgias");
		gridButton.addSelectionListener(new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(ButtonEvent ce) {
				final SurgeriesGridDialog d = new SurgeriesGridDialog(map, config, true);
				d.show();
				d.addListener(Events.Hide, new Listener<BaseEvent>() {
					@Override
					public void handleEvent(BaseEvent be) {
						if (d.getSelected() != null) {
							openSurgeryDialog(d.getSelected());
						}
					}
				});
			}
		});
		
		messageStatus = new Status();
		messageStatus.setWidth(100);
		messageStatus.addStyleName("surgery-map-status");
		
		mapStatus = new Status();
		mapStatus.setWidth(100);
		mapStatus.addStyleName("surgery-map-status");
		mapStatus.setBox(true);
		
		cancelButton = new Button();
		cancelButton.setVisible(false);
		cancelButton.setIcon(IconHelper.create("delete.gif"));
		cancelButton.setTitle("Cancelar");
		cancelButton.addSelectionListener(new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(ButtonEvent ce) {
				MessageBox.confirm("Cancelar alterações", "Cancelar as alterações realizadas?", new Listener<MessageBoxEvent>() {
					@Override
					public void handleEvent(MessageBoxEvent be) {
						if (be.getButtonClicked().getItemId().equals(Dialog.YES)) {
							cancelAndExitEditMode();
						}
					}
				});
			}
		});			
		
		stateButton = new Button();
		stateButton.setVisible(false);
		stateButton.addSelectionListener(new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(ButtonEvent ce) {
				if (map.getState() == SurgeryMapStates.EDITING) {
					MessageBox.confirm("Ativar alterações", "Ativar as alterações realizadas?", new Listener<MessageBoxEvent>() {
						@Override
						public void handleEvent(MessageBoxEvent be) {
							if (be.getButtonClicked().getItemId().equals(Dialog.YES)) {
								saveAndExitEditMode();
							}
						}
					});
				} else if (map.getState() == SurgeryMapStates.RUNNING) {
					enterEditMode();
				}
			}
		});
		
		timer = new Timer() {			
			@Override
			public void run() {
				long now = new Date().getTime();
				long elapsed = (maintenanceTimeout - now) / 1000;
				if (elapsed <=0) {
					cancelAndExitEditMode();
				} else {
					timerStatus.setText(Tools.formatElapsedTime(elapsed));
				}
			}
		};
		
		timerStatus = new Status();
		timerStatus.setVisible(false);
		timerStatus.setWidth(50);
		timerStatus.setBox(true);
		
		timerButton = new Button("+1 min");
		timerButton.setVisible(false);
		timerButton.addSelectionListener(new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(ButtonEvent ce) {
				maintenanceTimeout = Math.min(maintenanceTimeout + 60000, maintenanceLimit);
			}
		});
		
		coordinator = Tools.createTextField(null, null, true, false);
		coordinator.setTitle("Coordenador de plantão");
		coordinator.setEmptyText("Nenhum coordenador definido");
		coordinator.setReadOnly(true);
		coordinator.setWidth(250);
		coordinator.addStyleName("surgery-coordinator");
		coordinator.addListener(Events.Change, new Listener<BaseEvent>() {
			@Override
			public void handleEvent(BaseEvent be) {
				if (map != null) map.setCoordinator(coordinator.getValue());
			}
		});

		ToolBar top = new ToolBar();
		top.add(dateField);
		if (Multitone.user.getUserRights() == UserRights.ADMIN && (Multitone.user.getLogin().equals("admin") || Multitone.user.getLogin().equals("saumar"))) {
			top.add(new SeparatorToolItem());
			top.add(testButton);
		}
		top.add(new SeparatorToolItem());
		top.add(gridButton);
		top.add(new SeparatorToolItem());
		top.add(search);
		top.add(clear);
		top.add(new SeparatorToolItem());
		top.add(coordinator);
		top.add(new SeparatorToolItem());
		top.add(messageStatus);
		top.add(new FillToolItem());
		top.add(cancelButton);
		top.add(stateButton);
		top.add(new SeparatorToolItem());
		top.add(timerButton);
		top.add(timerStatus);
		top.add(new SeparatorToolItem());
		top.add(mapStatus);
						
		ContentPanel cp = new ContentPanel();
		cp.setHeaderVisible(false);
		cp.setLayout(new FitLayout());
		cp.setBodyBorder(false);
		cp.setBorders(false);
		cp.add(cal);
		cp.setTopComponent(top);
		
		add(cp, centerData);
		layout();
		cal.render();
		
		agent = SurgeryAgent.createAgent();
		registrations.add(agent.addNotificationReceivedEventHandler(this));
		registrations.add(agent.addNotificationRemovedEventHandler(this));
		registrations.add(agent.addMapChangedEventHandler(this));
		registrations.add(agent.addRoomStateChangedEventHandler(this));
		registrations.add(agent.addRoomInfoChangedEventHandler(this));
		registrations.add(agent.addSurgeriesChangedEventHandler(this));
		registrations.add(agent.addSurgeryRemovedEventHandler(this));
		registrations.add(agent.addMapStateChangedEventHandler(this));
		
		cal.addClickEventHandler(this);
		cal.addResizedEventHandler(this);
		cal.addDropEventHandler(this);
		
		loadNotifications();
		onRoomStateChanged(null);
		updateStatus();
	}

	@Override
	protected void marksApplied() {
		updateStatus();
	}

	@Override
	public void onNotificationReceived(NotificationReceivedEvent event) {
		loadNotifications();
	}

	@Override
	public void onNotificationRemoved(NotificationRemovedEvent event) {
		notificationsPanel.removeNotification(event.getNotificationId());
	}

	@Override
	public void onMapChanged(MapChangedEvent event) {
		loadSurgeryMap(event.getMapId());
	}
	
	private void loadNotifications() {		
		Multitone.svc.getSurgeryNotifications(new AsyncCallback<List<SurgeryNotification>>() {
			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Falha ao obter notificações", caught);
			}
			@Override
			public void onSuccess(List<SurgeryNotification> result) {
				notificationsPanel.addNotifications(result);
			}
		});		
	}
	
	private void loadSurgeryMap(int id) {
		cal.removeAll();
		map = null;
		updateStore(true);
		Multitone.svc.getCurrentSurgeryMap(id, new AsyncCallback<SurgeryMap>() {
			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Falha ao obter Mapa de Cirurgias", caught);
			}

			@Override
			public void onSuccess(SurgeryMap result) {
				if (result == null) return;
				map = result;
				mergeRoomInfo();
				updateStore(true);

				DateTimeFormat dtfIso = DateTimeFormat.getFormat("yyyy-MM-dd'T'HH:mm:ss");				
				cal.gotoDate(dtfIso.format(new Date(map.getMapDate())));
				
				DateTimeFormat dtf = DateTimeFormat.getFormat("yyyy-MM-dd");
				Date now = new Date();
				if (map.getMapDate() == dtf.parse(dtf.format(now)).getTime()) {
					DateTimeFormat dtfTime = DateTimeFormat.getFormat("HH:mm");
					cal.scrollToTime(dtfTime.format(now));
				}
				List<Event> events = createCalendarSetup(map);
				renderCalendar(events);
								
				updateStatus();
			}
		});	
	}

	private List<Event> createCalendarSetup(SurgeryMap map) {		
		JsArrayString resources = JavaScriptObject.createArray().cast();
		for (KeyValueModel kvm : config.getRooms()) {
			resources.push(kvm.getKey() + "");
		}
						
		List<Event> events = new ArrayList<Event>();
		for (Surgery s : map.getSurgeries()) {
			Event e = Event.create();
			e.setMvId(s.getMvId());
			e.setId(s.getMvId() + "");
			e.setGroupId(e.getId());
			e.setResourceId(s.getBedId() + "");
//			e.setConstraint(s.getSetupInterval().getStartDate(), s.getSetupInterval().getEndDate(), resources);
			switch (s.getState()) {
			case EXECUTED:
//				e.setStart(s.getCurrentInterval().getStartDate());
//				e.setEnd(s.getCurrentInterval().getEndDate());
				e.setDates(s.getCurrentInterval().getStartDate(), s.getCurrentInterval().getEndDate());
//				e.setExtendedProp("org-title", "Horário configurado");
//				e.setExtendedProp("start-org", s.getSetupInterval().getStartDate());
//				e.setExtendedProp("end-org", s.getSetupInterval().getEndDate());
				e.setExtendedProp("org-title", "Horário agendado");
				e.setExtendedProp("start-org", s.getScheduleInterval().getStartDate());
				e.setExtendedProp("end-org", s.getScheduleInterval().getEndDate());
				e.setExtendedProp("step", (String) null);
				break;
			case PENDING:
//				e.setStart(s.getSetupInterval().getStartDate());
//				e.setEnd(s.getSetupInterval().getEndDate());
				e.setDates(s.getSetupInterval().getStartDate(), s.getSetupInterval().getEndDate());
				e.setExtendedProp("org-title", "Horário agendado");
				e.setExtendedProp("start-org", s.getScheduleInterval().getStartDate());
				e.setExtendedProp("end-org", s.getScheduleInterval().getEndDate());
				e.setExtendedProp("step", (String) null);
				break;
			case CONFIGURED:
				if (s.getDelayState() == SurgeryMilestoneStates.IDLE) {
//					e.setStart(s.getSetupInterval().getStartDate());
//					e.setEnd(s.getSetupInterval().getEndDate());
					e.setDates(s.getSetupInterval().getStartDate(), s.getSetupInterval().getEndDate());
//					e.setExtendedProp("org-title", "Horário configurado");
//					e.setExtendedProp("start-org", s.getSetupInterval().getStartDate());
//					e.setExtendedProp("end-org", s.getSetupInterval().getEndDate());
					e.setExtendedProp("org-title", "Horário agendado");
					e.setExtendedProp("start-org", s.getScheduleInterval().getStartDate());
					e.setExtendedProp("end-org", s.getScheduleInterval().getEndDate());
					e.setExtendedProp("step", (String) null);
				} else {
					// SURGERY IS CONTROLLED: IF LOCKED OR NOT EDITING, SHOW THE CURRENT INTERVAL 
					if (s.isLocked() || !map.isEditing()) {
//						e.setStart(s.getCurrentInterval().getStartDate());
//						e.setEnd(s.getCurrentInterval().getEndDate());
						e.setDates(s.getCurrentInterval().getStartDate(), s.getCurrentInterval().getEndDate());
					} else {
//						e.setStart(s.getSetupInterval().getStartDate());
//						e.setEnd(s.getSetupInterval().getEndDate());
						e.setDates(s.getSetupInterval().getStartDate(), s.getSetupInterval().getEndDate());
					}
					e.setExtendedProp("org-title", "Horário agendado");
					e.setExtendedProp("start-org", s.getScheduleInterval().getStartDate());
					e.setExtendedProp("end-org", s.getScheduleInterval().getEndDate());
//					e.setExtendedProp("org-title", "Horário configurado");
//					e.setExtendedProp("start-org", s.getSetupInterval().getStartDate());
//					e.setExtendedProp("end-org", s.getSetupInterval().getEndDate());
				}
				break;
			case CANCELED:
			case TRANSFERRED:
			default:
				break;
			}
			e.setTitle(s.getSurgery());
			e.setExtendedProp("surgeon", s.getSurgeon());
			e.setExtendedProp("patient", s.getPatient());
			e.setExtendedProp("startDelay", s.getDelay() + "");
			e.setExtendedProp("endDelay", s.getFinalDelay() + "");
			e.setExtendedProp("searchResult", "0");
			e.setExtendedProp("surgeries", s.getSurgeries() + "");
			
			JsArrayMixed tags = JavaScriptObject.createArray().cast();
			for (Integer t : s.getTags()) {
				KeyValueModel m = Tools.findModel(config.getTags(), "id", t);
				tags.push(createTag(m.getKey(), m.getValue(), (String) m.get("description")));
			}
			e.setExtendedProp("tags", tags);
			String color = getCurrentColor(s);
			e.setColor(color);
			e.setTextColor(Tools.getContrastColor(color));
			events.add(e);
			
			SurgeryStep step = s.getCurrentStep();
			SurgerySteps ss = step == null ? null : step.getStep();
			if (s.isLocked() && !map.isEditing()) {
				events.add(createRoomPrepareCalEvent(s));
				if (ss != null && ss.stage != 4 && s.getDelayState() != SurgeryMilestoneStates.IDLE) {
					e.setExtendedProp("step", createPendingStep(ss.initials, ss.desc));
				} else {
					e.setExtendedProp("step", (String) null);
				}				
			} else if (s.getState() == SurgeryStates.CONFIGURED && s.getDelayState() != SurgeryMilestoneStates.IDLE) {
				if (ss == null) {
					e.setExtendedProp("step", (String) null);
				} else {
					e.setExtendedProp("step", createPendingStep(ss.initials, ss.desc));
				}
			}
		}
		return events;
	}
	
	private Event createRoomPrepareCalEvent(Surgery s) {
		Event e = Event.create();
		e.setMvId(s.getMvId());
		e.setId(s.getMvId() + "C");
		e.setGroupId(e.getId());
		e.setResourceId(s.getBedId() + "");
		DateInterval cleaning = s.getCleaningInterval();
//		e.setStart(cleaning.getStartDate());
//		e.setEnd(cleaning.getEndDate());
		e.setDates(cleaning.getStartDate(), cleaning.getEndDate());
		
		SurgeryStep step = s.getCurrentStep();
		SurgerySteps ss = step == null ? null : step.getStep();
		
		if (ss != null && ss.stage == 4) {
			e.setExtendedProp("step", createPendingStep(ss.initials, ss.desc));
			e.setTitle("");
		} else {
			e.setExtendedProp("step", (String) null);
			e.setTitle("GIRO");
		}
				
		e.setExtendedProp("searchResult", "0");
		String color = getCurrentColor(s);
		e.setColor(color);
		e.setTextColor(Tools.getContrastColor(color));
		return e;
	}
	
	private void openSurgeryDialog(final Surgery surgeryInfo) {
		final Surgery surgery = map.getSurgeryFromId(surgeryInfo.getId()); 
		final Event event = cal.getEventById(surgery.getMvId() + "");
		final SurgeryDialog d = new SurgeryDialog(config, surgery, map, true);
		final int beforeEditResourceId = surgery.getBedId();
				
		ModelData model  = search.getStore().findModel("mv", surgery.getMvId());
		search.setValue(model);
		
		d.addListener(Events.Hide, new Listener<ComponentEvent>() {
			@Override
			public void handleEvent(ComponentEvent be) {
				currentDialog = null;
				
				search.setValue(null);
				
				JsArrayMixed batch = JavaScriptObject.createArray().cast();

				if (d.getUpdatedSurgery() != null) {
					return;
				} else if (d.isRemoved()) {
					return;
				} else if (!d.hasChanged()) {
					return;
				} 
				
				if (map.isEditing()) {
					JsArrayMixed tags = JavaScriptObject.createArray().cast();
					for (Integer t : surgery.getTags()) {
						KeyValueModel m = Tools.findModel(config.getTags(), "id", t);
						tags.push(createTag(m.getKey(), m.getValue(), (String) m.get("description")));
					}				
					cal.batchSetResource(batch, event, surgery.getBedId() + "");
					cal.batchSetExtendedProp(batch, event, "tags", tags);
					cal.batchSetExtendedProp(batch, event, "surgery", surgery.getSurgery());	
					
					SurgeryStep step = surgery.getCurrentStep();
					SurgerySteps ss = step == null ? null : step.getStep();

					if (surgery.isLocked()) {						
						if (ss != null && ss.stage != 4) {
							cal.batchSetExtendedProp(batch, event, "step", createPendingStep(ss.initials, ss.desc));
						} else {
							cal.batchSetExtendedProp(batch, event, "step", (String) null);
						}
					}

					cal.batchSetStart(batch, event, surgery.getSetupInterval().getStartDate());
					cal.batchSetEnd(batch, event, surgery.getSetupInterval().getEndDate());
				}
				
				cal.processBatch(batch);
				
				Map<Event, String> marks = markOverlapped(surgery.getBedId() + "");
				if (surgery.getBedId() != beforeEditResourceId) {
					marks.putAll(markOverlapped(beforeEditResourceId + ""));
				}				
				applyMarks(marks);				
			}			
		});
		d.show();
		currentDialog = d;
	}
	
	private void replaceSurgery(Surgery changed) {
		Surgery current = map.getSurgeryFromMvId(changed.getMvId());
		map.getSurgeries().remove(current);
		map.getSurgeries().add(changed);
		updateStore(true);
	}
	
	@Override
	public void onClick(ClickedEvent event) {
		final Event clicked = event.getEvent();
		final Surgery surgery = getSurgeryFromEvent(clicked);
		openSurgeryDialog(surgery);
//		if (!surgery.isLocked()) {
//		}
//		final Event ecurrent = cal.getEventById(surgery.getMvId() + "");
//		final Event ecleaning  = cal.getEventById(surgery.getMvId() + "C");
//		final TestDialog d = new TestDialog(new DateInterval(ecurrent.getStart(), ecurrent.getEnd()),
//				new DateInterval(ecleaning.getStart(), ecleaning.getEnd()));
//		d.addListener(Events.Hide, new Listener<BaseEvent>() {
//			@Override
//			public void handleEvent(BaseEvent be) {
//				String s = d.getSelection();
//				if ( s== null) return;				
//				if ("CURRENT".equals(s)) {
//					DateInterval i = d.getCurrentInterval();
//					ecurrent.setDates(i.getStartDate(), i.getEndDate());
//					ecurrent.setColor("pink");
//				} else if ("CLEANING".equals(s)) {
//					DateInterval i = d.getCleaningInterval();
//					ecleaning.setDates(i.getStartDate(), i.getEndDate());
//					ecleaning.setColor("gray");
//				} else if ("BOTH".equals("s")) {
//					DateInterval i = d.getCurrentInterval();
//					ecurrent.setDates(i.getStartDate(), i.getEndDate());
//					ecurrent.setColor("pink");
//					i = d.getCleaningInterval();
//					ecleaning.setDates(i.getStartDate(), i.getEndDate());
//					ecleaning.setColor("gray");
//				}				
//			}
//		});
//		d.show();
	}

	@Override
	public void onOpen(final OpenEvent<SurgeryNotification> event) {
		openSurgeryDialog(event.getTarget().getSurgery());
	}

	@Override
	public void onClose(CloseEvent<SurgeryNotification> event) {
		Multitone.svc.removeSurgeryNotification(event.getTarget().getId(), new AsyncCallback<Void>() {
			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Falha ao remover notificação", caught);
			}
			@Override
			public void onSuccess(Void result) {
			}
		});
	}

	@Override
	public void onRoomInfoChanged(RoomInfoChangedEvent event) {
		Multitone.svc.getSurgeryRoomInfo(new AsyncCallback<Map<Integer,SurgeryRoomInfo>>() {
			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Falha ao atualizar o estado das salas", caught);
			}
			@Override
			public void onSuccess(Map<Integer, SurgeryRoomInfo> result) {
				Iterator<Entry<Integer, SurgeryRoomInfo>> it = result.entrySet().iterator();
				while (it.hasNext()) {
					Entry<Integer, SurgeryRoomInfo> e = it.next();
					KeyValueModel room = config.getRoomById(e.getKey());
					room.set("room_info", e.getValue());
				}
				cal.rerenderResources();
			}
		});
	}
	
	@Override
	public void onRoomStateChanged(RoomStateChangedEvent event) {
		Multitone.svc.getSurgeryRoomStates(new AsyncCallback<Map<Integer,SurgeryRoomStates>>() {
			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Falha ao atualizar o estado das salas", caught);
			}
			@Override
			public void onSuccess(Map<Integer, SurgeryRoomStates> result) {
				Iterator<Entry<Integer, SurgeryRoomStates>> it = result.entrySet().iterator();
				while (it.hasNext()) {
					Entry<Integer, SurgeryRoomStates> e = it.next();
					KeyValueModel room = config.getRoomById(e.getKey());
					String roomStateColor = config.getRoomStateColor(e.getValue());
					room.set("backgroundColor", roomStateColor);
					room.set("color", Tools.getContrastColor(roomStateColor));
				}
				cal.rerenderResources();
			}
		});
	}

	@Override
	public void onSurgeriesChanged(SurgeriesChangedEvent event) {
		Multitone.svc.getSurgeries(event.getSurgeriesIds(), new AsyncCallback<List<Surgery>>() {
			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Falha ao atualizar o estado das cirurgias", caught);
			}

			@Override
			public void onSuccess(List<Surgery> result) {
				List<Integer> resourcesChanged = new ArrayList<Integer>();
				JsArrayMixed batch = JavaScriptObject.createArray().cast();
				for (Surgery changed : result) {
					if (currentDialog != null && currentDialog.getSurgery().getId() == changed.getId()) {
						currentDialog.updateSurgery(changed);
					}
					replaceSurgery(changed);
										
					Event event = cal.getEventById(changed.getMvId() + "");
					DateInterval current = changed.getCurrentInterval();
					cal.batchSetTitle(batch, event, changed.getSurgery());
					cal.batchSetStart(batch, event, current.getStartDate());
					cal.batchSetEnd(batch, event, current.getEndDate());
					cal.batchSetResource(batch, event, changed.getBedId() + "");
					cal.batchSetExtendedProp(batch, event, "surgeon", changed.getSurgeon());
					cal.batchSetExtendedProp(batch, event, "surgeries", changed.getSurgeries() + "");
					JsArrayMixed tags = JavaScriptObject.createArray().cast();
					for (Integer t : changed.getTags()) {
						KeyValueModel m = Tools.findModel(config.getTags(), "id", t);
						tags.push(createTag(m.getKey(), m.getValue(), (String) m.get("description")));
					}
					cal.batchSetExtendedProp(batch, event, "tags", tags);
					
					SurgeryStep step = changed.getCurrentStep();
					SurgerySteps ss = step == null ? null : step.getStep();
					
					if (ss != null && ss.stage != 4 && changed.getDelayState() != SurgeryMilestoneStates.IDLE) {
						cal.batchSetExtendedProp(batch, event, "step", createPendingStep(ss.initials, ss.desc));
					} else {
						cal.batchSetExtendedProp(batch, event, "step", (String) null);
					}									
					
					event = cal.getEventById(changed.getMvId() + "C");
					if (event != null) {
						if (changed.getState() == SurgeryStates.EXECUTED || !changed.isLocked()) {
							cal.batchRemoveEvents(batch, Arrays.asList(event));
						} else {
							DateInterval cleaning = changed.getCleaningInterval();
							cal.batchSetStart(batch, event, cleaning.getStartDate());
							cal.batchSetEnd(batch, event, cleaning.getEndDate());
							SurgeryStep cleaningStep = changed.getCurrentStep();
							SurgerySteps cleaningSteps = cleaningStep == null ? null : cleaningStep.getStep();
							
							
							if (cleaningSteps != null && cleaningSteps.stage == 4) {
								cal.batchSetExtendedProp(batch, event, "step", createPendingStep(cleaningSteps.initials, cleaningSteps.desc));
								cal.batchSetTitle(batch, event, "");
							} else {
								cal.batchSetExtendedProp(batch, event, "step", (String) null);
								cal.batchSetTitle(batch, event, "GIRO");
							}						
						}
					} else if (changed.isLocked()) {
						event = createRoomPrepareCalEvent(changed);
						cal.batchAddEvents(batch, Arrays.asList(event));
					}
					
					if (!resourcesChanged.contains(changed.getBedId())) {
						resourcesChanged.add(changed.getBedId());
					}					
				}
				cal.processBatch(batch);
//				for (Surgery changed : result) {
//					cal.getEventById(changed.getMvId() + "");
//					cal.getEventById(changed.getMvId() + "C");
//				}
				
				Map<Event, String> marks = new HashMap<Event, String>();
				for (int changed : resourcesChanged) {
					marks.putAll(markOverlapped(changed + ""));
				}
				applyMarks(marks);
			}
		});
	}

	@Override
	public void onSurgeryRemoved(SurgeryRemovedEvent event) {
		Surgery removed = map.getSurgeryFromId(event.getSurgeryId());
		map.getSurgeries().remove(removed);
		cal.removeEvent(removed.getMvId() + "");
		cal.removeEvent(removed.getMvId() + "C");
		applyMarks(markOverlapped(removed.getBedId() + ""));
		updateStore(true);
	}

	@Override
	public void onMapStateChanged(MapStateChangedEvent event) {
		map.setState(event.getMapState());
		map.setEditUserId(event.getUserId());
		updateStatus();
	}

	@Override
	public void onEventDrop(DroppedEvent event) {
		Surgery surgery = getSurgeryFromEvent(event.getEvent());
		if (surgery.isLocked() || (surgery.getState() == SurgeryStates.EXECUTED && event.getNewResourceId() != null)) {			
			cal.revertDrop(event.getDragAndDropControl());
			MessageBox.info("Alteração de sala", "Não é permitido alterar a sala de uma cirurgia em andamento ou realizada", null);
		} else {
			if (event.getNewResourceId() != null) {
				surgery.setBedId(Integer.parseInt(event.getNewResourceId()));
			}
			if (surgery.getState() == SurgeryStates.EXECUTED) {
				surgery.getCurrentInterval().setStartDate(event.getEvent().getStart());
				surgery.getCurrentInterval().setEndDate(event.getEvent().getEnd());
			} else {
				surgery.getSetupInterval().setStartDate(event.getEvent().getStart());
				surgery.getSetupInterval().setEndDate(event.getEvent().getEnd());
				if (surgery.getBedId() == 0) {
					surgery.setState(SurgeryStates.PENDING);
				}
			}
			applyMarks(markOverlapped());
		}
	}

	@Override
	public void onResized(ResizedEvent event) {
		Surgery surgery = getSurgeryFromEvent(event.getEvent());
		if (surgery.getState() == SurgeryStates.EXECUTED) {
			surgery.getCurrentInterval().setStartDate(event.getEvent().getStart());
			surgery.getCurrentInterval().setEndDate(event.getEvent().getEnd());
		} else {
			surgery.getSetupInterval().setStartDate(event.getEvent().getStart());
			surgery.getSetupInterval().setEndDate(event.getEvent().getEnd());
		}
		applyMarks(markOverlapped());
	}

	public void updateSurgeryReport() {
		if (currentDialog == null) return;
		MessageBox.confirm("Atualizar cirurgia", "Atualizar dados da cirurgia?", new Listener<MessageBoxEvent>() {			
			@Override
			public void handleEvent(MessageBoxEvent be) {
				if (!be.getButtonClicked().getItemId().equals(Dialog.YES)) return;
				currentDialog.refreshSurgery();
			}
		});
	}

}
