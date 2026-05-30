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

import com.extjs.gxt.ui.client.GXT;
import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.event.BaseEvent;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.ComponentEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.FieldEvent;
import com.extjs.gxt.ui.client.event.IconButtonEvent;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.MessageBoxEvent;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.util.IconHelper;
import com.extjs.gxt.ui.client.widget.Component;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.MessageBox;
import com.extjs.gxt.ui.client.widget.Status;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.button.ToolButton;
import com.extjs.gxt.ui.client.widget.form.DateField;
import com.extjs.gxt.ui.client.widget.form.TextField;
import com.extjs.gxt.ui.client.widget.toolbar.FillToolItem;
import com.extjs.gxt.ui.client.widget.toolbar.SeparatorToolItem;
import com.extjs.gxt.ui.client.widget.toolbar.ToolBar;
import com.google.gwt.core.client.JavaScriptObject;
import com.google.gwt.core.client.JsArrayMixed;
import com.google.gwt.core.client.JsArrayString;
import com.google.gwt.core.shared.GWT;
import com.google.gwt.i18n.client.DateTimeFormat;
import com.google.gwt.i18n.client.NumberFormat;
import com.google.gwt.user.client.History;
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
import com.sh.multitone.shared.KeyValueModel;
import com.sh.multitone.shared.Surgery;
import com.sh.multitone.shared.Surgery.SurgeryStates;
import com.sh.multitone.shared.SurgeryMap;
import com.sh.multitone.shared.SurgeryMap.SurgeryMapStates;
import com.sh.multitone.shared.SurgeryStep.SurgerySteps;
import com.sh.multitone.shared.User.UserRights;

public class SurgeryMapSetupPanel extends AbstractSurgeryMapPanel implements DroppedEventHandler, ResizedEventHandler, ClickedEventHandler { 

	private DateField dateField = new DateField();
	private Status messageStatus = new Status();
	private Status mapStatus = new Status();
	private Button gridButton = new Button();
	private Button synchButton = new Button();
	private Button stateButton = new Button();
	private Button autoButton = new Button();
	private Button resetButton = new Button();
	private Button testButton = new Button();
	private TextField<String> coordinator = Tools.createTextField(null, null, true, false);
	private Component[] componentsToEnable = { dateField, testButton, gridButton, synchButton, stateButton, autoButton, resetButton, coordinator };
  
	public SurgeryMapSetupPanel() {		
		setHeaderVisible(true);
		setHeadingText(MainMenuOptions.SURGERY.title + " - " + SurgeryMenuOptions.SETUP.title);
		getHeader().addTool( new ToolButton("x-tool-close", new SelectionListener<IconButtonEvent>() {  
			@Override  
			public void componentSelected(IconButtonEvent ce) {
				History.newItem(MainMenuOptions.SURGERY.historyToken);
			}  
		}));

		addListener(Events.Resize, new Listener<ComponentEvent>() {
			@Override
			public void handleEvent(ComponentEvent be) {
				if (cal != null) cal.resize();
			}
		});

		dateField.getPropertyEditor().setFormat(DateTimeFormat.getFormat("d 'de' MMMM 'de' yyyy"));
		dateField.setEditable(false);
		dateField.setFireChangeEventOnSetValue(true);
		dateField.setValue(new Date());
		dateField.addListener(Events.Change, new Listener<FieldEvent>() {
			@SuppressWarnings("deprecation")
			@Override
			public void handleEvent(FieldEvent be) {
				Date d = dateField.getValue();
				if (map != null && d.getTime() != map.getMapDate()) {
					loadSurgeryMap(d.getYear() + 1900, d.getMonth(), d.getDate());
				}
			}
		});
		
		testButton.setIcon(IconHelper.create("add.gif"));
		testButton.setTitle("Adicionar cirurgia teste");
		testButton.addSelectionListener(new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(ButtonEvent ce) {
				final TestSurgeryDialog d = new TestSurgeryDialog(map);
				d.addListener(Events.Hide, new Listener<BaseEvent>() {
					@SuppressWarnings("deprecation")
					@Override
					public void handleEvent(BaseEvent be) {
						if (d.getSurgery() == null) return;
						Date d = dateField.getValue();
						loadSurgeryMap(d.getYear() + 1900, d.getMonth(), d.getDate());					}
				});
				d.show();
			}
		});
		
		gridButton.setIcon(IconHelper.create("ext-gwt/desktop/images/grid.png"));
		gridButton.setTitle("Lista de cirurgias");
		gridButton.addSelectionListener(new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(ButtonEvent ce) {
				final SurgeriesGridDialog d = new SurgeriesGridDialog(map, config, false);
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
		messageStatus.setWidth(100);
		messageStatus.addStyleName("surgery-map-status");
		
		mapStatus.setWidth(100);
		mapStatus.addStyleName("surgery-map-status");
		mapStatus.setBox(true);
		
		synchButton.setIcon(GXT.IMAGES.paging_toolbar_refresh());
		synchButton.setTitle("Sincronizar cirurgias");
		synchButton.addSelectionListener(new SelectionListener<ButtonEvent>() {					
			@Override
			public void componentSelected(ButtonEvent ce) {
				synchronizeMap();
			}
		});
		
		resetButton.setText("Reiniciar");
//		resetButton.setVisible(Multitone.user.getLogin().equals("saumar"));
		resetButton.addSelectionListener(new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(ButtonEvent ce) {
				MessageBox.confirm("Reiniciar", "Esta operação excluirá todas as cirurgias salvas e importará novamente as cirurgias do agendamento MV. Confirma a operação?", new Listener<MessageBoxEvent>() {
					@Override
					public void handleEvent(MessageBoxEvent be) {
						if (!be.getButtonClicked().getItemId().equals(Dialog.YES)) return;
						
						cal.removeAll();
						final SurgeryMap m = map;
						map = null;
						updateStore(false);
						updateStatus();
						enableComponents(false);
						final MessageBox wait = MessageBox.wait("Carregando Mapa de Cirurgias", "Por favor aguarde...", null);
						
						Multitone.svc.resetSurgeryMap(m, new AsyncCallback<SurgeryMap>() {
							@Override
							public void onFailure(Throwable caught) {
								wait.close();
								updateStatus();
								Tools.handleException("Falha ao reiniciar Mapa de Cirurgias", caught);
							}

							@Override
							public void onSuccess(SurgeryMap result) {
								wait.close();
								map = result;
								try {
									updateStore(false);								
									List<Event> events = createCalendarSetup(map);				
									renderCalendar(events);
								} catch (Exception e) {
									showMapCorruptedMessage("reiniciar", e);
								} finally {
									updateStatus();
								}
							}
						});						
					}
				});
			}
		});
		
		autoButton.setText("Auto");
//		autoButton.setVisible(Multitone.user.getLogin().equals("saumar"));
		autoButton.addSelectionListener(new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(ButtonEvent ce) {
				MessageBox.confirm("Distribuição automática", "Confirma a operação?", new Listener<MessageBoxEvent>() {
					@Override
					public void handleEvent(MessageBoxEvent be) {
						if (!be.getButtonClicked().getItemId().equals(Dialog.YES)) return;
						cal.removeAll();
						for (Surgery s : map.getSurgeries()) {
							s.setBedId(0);
							s.setState(SurgeryStates.CONFIGURED);
						}
						List<Event> events = createCalendarSetup(map);
						distributeEvents(events);
						for (Event e : events) {
							getSurgeryFromEvent(e).setBedId(Integer.parseInt(e.getResourceId()));
						}
						renderCalendar(events);
						saveSurgeryMap();
					}
				});
			}
		});
		
		stateButton.setWidth(100);
		stateButton.addSelectionListener(new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(ButtonEvent ce) {
				changeMapState();
			}
		});
		
		coordinator.setWidth(250);
		coordinator.addStyleName("surgery-coordinator");
		coordinator.setTitle("Coordenador de plantão");
		coordinator.setEmptyText("Nenhum coordenador definido");
		coordinator.addListener(Events.Change, new Listener<BaseEvent>() {
			@Override
			public void handleEvent(BaseEvent be) {
				if (map != null) {
					map.setCoordinator(coordinator.getValue());
					if (coordinator.isValid()) {
						saveSurgeryMap();
					}
				}
			}
		});

		ToolBar top = new ToolBar();
		top.add(dateField);
		top.add(new SeparatorToolItem());
		if (Multitone.user.getUserRights() == UserRights.ADMIN && (Multitone.user.getLogin().equals("admin") || Multitone.user.getLogin().equals("saumar"))) {
			top.add(testButton);
			top.add(new SeparatorToolItem());
		}
		top.add(gridButton);
		top.add(new SeparatorToolItem());
		top.add(synchButton);
		top.add(new SeparatorToolItem());
		top.add(resetButton);
		top.add(new SeparatorToolItem());
		top.add(autoButton);
		top.add(new SeparatorToolItem());
		top.add(search);
		top.add(clear);
		top.add(new SeparatorToolItem());
		top.add(coordinator);
		top.add(new SeparatorToolItem());
		top.add(messageStatus);
		top.add(new FillToolItem());		
		top.add(stateButton);
		top.add(new SeparatorToolItem());
		top.add(mapStatus);
		
		setTopComponent(top);
						
		enableComponents(false);
	}
	
	private void showMapCorruptedMessage(String action, Exception e) {
		String error = (e.getMessage() == null || e.getMessage().isEmpty()) ? "(Mensagem de erro não disponível)" :
			"(" + e.getMessage() + ")";
		MessageBox.alert("Erro ao " + action + " mapa de cirurgias", 
				"Uma ou mais cirurgias possuem dados corrompidos.<br>" +
				"Por favor reinicie este mapa de cirurgias.<br>" +
				error,
				null);	
	}

	private void enableComponents(boolean enable) {
		for (Component c : componentsToEnable) {
			if (c == null) {
				continue;
			}
			if (c instanceof Button) {
				Button b = (Button) c;				
				b.setEnabled(enable);
			} else {
				c.setEnabled(enable);
			}
		}
	}
	
	@SuppressWarnings("deprecation")
	@Override
	protected void surgeryConfigReceived() {
		cal.setSetupMode(true);

		add(cal);
		layout();
		cal.render();
		
		cal.addDropEventHandler(SurgeryMapSetupPanel.this);
		cal.addResizedEventHandler(SurgeryMapSetupPanel.this);
		cal.addClickEventHandler(SurgeryMapSetupPanel.this);
		
		Date d = new Date();
		loadSurgeryMap(d.getYear() + 1900, d.getMonth(), d.getDate());
	}

	@Override
	protected void marksApplied() {
		updateStatus();		
	}	
	
	private void loadSurgeryMap(int y, int m, int d) {
		NumberFormat fmt = NumberFormat.getFormat("00");
		cal.removeAll();		
		cal.gotoDate(y + "-" + fmt.format(m+1) + "-" + fmt.format(d));
		map = null;
		mergeRoomInfo();
		
		updateStore(false);
		updateStatus();
		enableComponents(false);
		final MessageBox wait = MessageBox.wait("Carregando Mapa de Cirurgias", "Por favor aguarde...", null);
		Multitone.svc.getSurgeryMap(y, m, d, new AsyncCallback<SurgeryMap>() {
			@Override
			public void onFailure(Throwable caught) {
				wait.close();
				updateStatus();
				Tools.handleException("Falha ao obter Mapa de Cirurgias", caught);
			}

			@Override
			public void onSuccess(SurgeryMap result) {
				wait.close();
				map = result;
				try {
					mergeRoomInfo();
					updateStore(false);
					List<Event> events = createCalendarSetup(map);				
					renderCalendar(events);
				} catch (Exception e) {
					showMapCorruptedMessage("carregar", e);
				} finally {
					updateStatus();
				}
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
			e.setConstraint(s.getSetupInterval().getStartDate(), s.getSetupInterval().getEndDate(), resources);
			
			if ("TASY".equals(config.getMode())) {
				e.setResourceEditable(false);
			}

			switch (map.getState()) {
			case EDITING:
			case READY:
//				e.setStart(s.getSetupInterval().getStartDate());
//				e.setEnd(s.getSetupInterval().getEndDate());
				e.setDates(s.getSetupInterval().getStartDate(), s.getSetupInterval().getEndDate());
				e.setExtendedProp("org-title", "Horário agendado");
				e.setExtendedProp("start-org", s.getScheduleInterval().getStartDate());
				e.setExtendedProp("end-org", s.getScheduleInterval().getEndDate());
				break;
			case EXECUTED:
			case RUNNING:
//				e.setStart(s.getCurrentInterval().getStartDate());
//				e.setEnd(s.getCurrentInterval().getEndDate());
				e.setDates(s.getCurrentInterval().getStartDate(), s.getCurrentInterval().getEndDate());
				e.setExtendedProp("org-title", "Horário configurado");
				e.setExtendedProp("start-org", s.getSetupInterval().getStartDate());
				e.setExtendedProp("end-org", s.getSetupInterval().getEndDate());
				break;
			default:
				break;			
			}
			e.setTitle(s.getSurgery());
			e.setExtendedProp("surgeon", s.getSurgeon());
			e.setExtendedProp("patient", s.getPatient());
			e.setExtendedProp("startDelay", s.getDelay() + "");
			e.setExtendedProp("endDelay", s.getFinalDelay() + "");
			e.setExtendedProp("searchResult", "0");
			if (s.getSurgeries() > 1) {
				e.setExtendedProp("surgeries", s.getSurgeries() + "");
			}
			e.setExtendedProp("step", (String) null);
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
		}
		return events;
	}
	
	private void synchronizeMap() {		
		cal.removeAll();
		final SurgeryMap thisMap = map;
		map = null;
		updateStore(false);
		updateStatus();
		enableComponents(false);
		final MessageBox wait = MessageBox.wait("Carregando Mapa de Cirurgias", "Por favor aguarde...", null);
		Multitone.svc.synchronizeMap(thisMap, new AsyncCallback<SurgeryMap>() {
			@Override
			public void onFailure(Throwable caught) {
				wait.close();
				updateStatus();
				Tools.handleException("Falha ao sincronizar Mapa de Cirurgias", caught);
			}

			@Override
			public void onSuccess(SurgeryMap result) {
				wait.close();
				map = result;
				try {
					updateStore(false);
					List<Event> events = createCalendarSetup(result);		
					renderCalendar(events);
					displayToast("Mapa sincronizado com sucesso!");
				} catch (Exception e) {
					showMapCorruptedMessage("sincronizar", e);
				} finally {
					updateStatus();
				}
			}
		});		
	}

	private void distributeEvents(List<Event> events) {
		for (Event e : events) {
			if (e.getResourceId().equals("0")) {
				e.setResourceId(getAvailableRoom(e, events));
			}
		}
	}
			
	private String getAvailableRoom(Event e, List<Event> events) {
		
		for (KeyValueModel kvm : config.getRooms()) {
			if (kvm.getKey() == 0) continue;
			String resourceId = kvm.getKey() + "";			
			List<Event> roomEvents = getEvents(resourceId, events);
			if (roomEvents.isEmpty()) {
				GWT.log("ROOM EMPTY");
				return resourceId;
			}
		}

		GWT.log("ALL ROOMS FILLED");

		Surgery s1 = getSurgeryFromEvent(e);
		
		for (KeyValueModel kvm : config.getRooms()) {
			if (kvm.getKey() == 0) continue;
			String resourceId = kvm.getKey() + "";
			List<Event> roomEvents = getEvents(resourceId, events);
			boolean overlaps = false;
			for (Event check : roomEvents) {
				Surgery s2 = getSurgeryFromEvent(check);
				if (overlaps(s1, s2)) {
					overlaps = true;
					break;
				}
			}
			if (!overlaps) return resourceId;
		}
		
		GWT.log("ALL ROOMS OVERLAPS");
		
		Map<String, Integer> countMap = new HashMap<String, Integer>();
		for (KeyValueModel kvm : config.getRooms()) {
			if (kvm.getKey() == 0) continue;
			String resourceId = kvm.getKey() + "";
			List<Event> roomEvents = getEvents(resourceId, events);
			countMap.put(resourceId, roomEvents.size());
		}
		Entry<String, Integer> sel = null;
		Iterator<Entry<String, Integer>> it = countMap.entrySet().iterator();
		while (it.hasNext()) {
			Entry<String, Integer> entry = it.next();
			if (sel == null || entry.getValue().compareTo(sel.getValue()) > 0) {
				sel = entry;
			}
		}
		return sel.getKey() + "";
	}	   
		
	private void saveSurgeryMap() {
//		for (Surgery s : map.getSurgeries()) {
//			Event e = cal.getEventById(s.getMvId() + "");
//			s.setBedId(Integer.parseInt(e.getResourceId()));			
//			s.setSetupInterval(new DateInterval(e.getStart(), e.getEnd()));
//			s.setState(s.getBedId() == 0 ? SurgeryStates.PENDING : s.getState());
//		}
		final MessageBox wait = MessageBox.wait("Salvando Mapa de Cirurgias", "Por favor aguarde...", null);
		Multitone.svc.saveSurgeryMap(map, new AsyncCallback<Void>() {
			@Override
			public void onFailure(Throwable caught) {
				wait.close();
				if (caught.getMessage() != null && caught.getMessage().startsWith("Aviso")) {
					MessageBox.alert("Falha ao salvar mapa", caught.getMessage() + "<br>O mapa será recarregado", new Listener<MessageBoxEvent>() {					
						@Override
						public void handleEvent(MessageBoxEvent be) {
							Window.Location.reload();
						}
					});
				} else {
					Tools.handleException("Falha ao salvar mapa", caught);
				}
			}
			@Override
			public void onSuccess(Void result) {
				wait.close();
				displayToast("Mapa salvo com sucesso!");
			}
		});
	}
	   			
	private void updateStatus() {
		coordinator.setValue(map == null ? null : map.getCoordinator());
		
		for (SurgeryMapStates s : SurgeryMapStates.values()) {
			mapStatus.removeStyleName(s.name().toLowerCase());
		}

		if (map == null) {
			messageStatus.setText("Nenhum mapa carregado");
			mapStatus.setText("");
			stateButton.setVisible(false);
			enableComponents(false);
			search.setEnabled(false);
			dateField.setEnabled(true);
			testButton.setEnabled(false);
		} else {
			search.setEnabled(true);
			int total = 0;
			int ready = 0;
			int noRoom = 0;
			int processed = 0;
			int ontime = 0;
			for (Surgery s : map.getSurgeries()) {
				if (s.getOriginalMapId() != 0) continue;
				total++;
				if (s.getState() == SurgeryStates.CONFIGURED){
					ready++;
				} else if (s.getBedId() == 0) {
					noRoom++;
				}
				if (s.getStep(SurgerySteps.PATIENT_ARRIVAL).getFinish().isSet()) {
					processed++;
					Date d0 = DTF_IN.parse(s.getScheduleInterval().getStartDate());
					Date d1 = DTF_IN.parse(s.getStep(SurgerySteps.PATIENT_ARRIVAL).getFinish().getDate());
					long startDelay = d1.getTime() - d0.getTime();
					if (startDelay/1000 < config.getSpMaxDelay()) ontime++; 
				}
			}
			String htmlStatus = "Cirurgias:&nbsp;" + total + "&nbsp;Validadas:&nbsp;" + ready + "&nbsp;Sem sala:&nbsp;" + noRoom;
			if (processed != 0) {
				float pc = (float) ontime / processed * 100.f;
				String toolTip = "Pontualidade cirúrgica: " + ontime + "/" + processed; 
				String className = pc >= config.getSpTargetPercent() ? "sp-inrange" : "sp-outofrange"; 
				htmlStatus += "&nbsp;<span title=\"" + toolTip + "\" class=\"" + className + "\">PC:&nbsp;" + 
				NumberFormat.getFormat("0.00").format(pc) + "%</span>";
			}
			messageStatus.setHtml(htmlStatus);
			
			mapStatus.setText(map.getState().desc);
			mapStatus.addStyleName(map.getState().name().toLowerCase());
			switch (map.getState()) {
			case EDITING:
				enableComponents(true);
				stateButton.setText("Ativar");
				stateButton.setData("toState", SurgeryMapStates.READY);
				stateButton.setVisible(true);
				stateButton.setEnabled(!map.getSurgeries().isEmpty() &&
						 (ready + noRoom) == map.getSurgeries().size());
				cal.setReadonly(false);
				break;
			case EXECUTED:
				enableComponents(false);
				dateField.setEnabled(true);
				gridButton.setEnabled(true);
				stateButton.setVisible(false);
				cal.setReadonly(true);
				break;
			case RUNNING:
				enableComponents(false);				
				dateField.setEnabled(true);
				gridButton.setEnabled(true);
				stateButton.setText("Alterar");
				stateButton.setData("toState", null);
				stateButton.setEnabled(false);
				cal.setReadonly(true);
				break;
			case READY:
				enableComponents(false);
				dateField.setEnabled(true);
				gridButton.setEnabled(true);
				stateButton.setText("Alterar");
				stateButton.setData("toState", SurgeryMapStates.EDITING);
				stateButton.setEnabled(true);
				stateButton.setVisible(true);
				cal.setReadonly(true);
				break;
			default:
				break;			
			}
			
			testButton.setEnabled(!cal.isReadOnly());
			synchButton.setEnabled(!cal.isReadOnly());
		}
	}
	
	private void changeMapState() {
		final SurgeryMapStates toState = (SurgeryMapStates) stateButton.getData("toState");
		
		MessageBox.confirm("Alterar o estado do Mapa de Cirurgias", "Confirma a operação?", new Listener<MessageBoxEvent>() {				
			@Override
			public void handleEvent(MessageBoxEvent be) {
				if (!be.getButtonClicked().getItemId().equals(Dialog.YES)) return;
				
				Multitone.svc.setSurgeryMapState(map, toState, new AsyncCallback<SurgeryMapStates>() {
					@Override
					public void onFailure(Throwable caught) {
						MessageBox msg = Tools.handleException("Falha ao alterar o estado do Mapa de Cirurgias", caught); 
						if (msg != null) { 
							msg.addCallback(new Listener<MessageBoxEvent>() {
								@Override
								public void handleEvent(MessageBoxEvent be) {
									Window.Location.reload();
								}
							});
						}
					}

					@Override
					public void onSuccess(SurgeryMapStates result) {
						map.setState(result);
						updateStatus();
					}
				});				
			}
		});
	}
	

	@Override
	public void onEventDrop(final DroppedEvent event) {
		Event dropped = event.getEvent();

		Surgery surgery = getSurgeryFromEvent(dropped);
		surgery.setBedId(Integer.parseInt(dropped.getResourceId()));
		surgery.getSetupInterval().setStartDate(dropped.getStart());
		surgery.getSetupInterval().setEndDate(dropped.getEnd());
		surgery.getCurrentInterval().setStartDate(dropped.getStart());
		surgery.getCurrentInterval().setEndDate(dropped.getEnd());
		
		Map<Event, String> marks = new HashMap<Event, String>();
		if (event.getNewResourceId() != null) {
			if (event.getNewResourceId().equals("0")) {
				Event e = event.getEvent();
				surgery.getSetupInterval().setStartDate(surgery.getScheduleInterval().getStartDate());
				surgery.getSetupInterval().setEndDate(surgery.getScheduleInterval().getEndDate());
				surgery.getCurrentInterval().setStartDate(surgery.getScheduleInterval().getStartDate());
				surgery.getCurrentInterval().setEndDate(surgery.getScheduleInterval().getEndDate());
				JsArrayMixed batch = JsArrayMixed.createArray().cast();
				cal.batchSetStart(batch, e, surgery.getSetupInterval().getStartDate());
				cal.batchSetEnd(batch, e, surgery.getSetupInterval().getEndDate());
				cal.processBatch(batch);
			}
			checkOverlappedEvents(Integer.parseInt(event.getNewResourceId()));
			checkOverlappedEvents(Integer.parseInt(event.getOldResourceId()));			
			marks.putAll(markOverlapped(event.getNewResourceId()));
			marks.putAll(markOverlapped(event.getOldResourceId()));			
		} else {
			checkOverlappedEvents(Integer.parseInt(dropped.getResourceId()));
			marks.putAll(markOverlapped(dropped.getResourceId()));
		}
		applyMarks(marks);		
		
		saveSurgeryMap();
		
	}
	
	@Override
	public void onResized(ResizedEvent event) {
		Event resized = event.getEvent();
		
		Surgery surgery = getSurgeryFromEvent(resized);
		surgery.getSetupInterval().setStartDate(resized.getStart());
		surgery.getSetupInterval().setEndDate(resized.getEnd());		
		surgery.getCurrentInterval().setStartDate(resized.getStart());
		surgery.getCurrentInterval().setEndDate(resized.getEnd());		
		checkOverlappedEvents(surgery.getBedId());
		
		applyMarks(markOverlapped(resized.getResourceId()));
		
		saveSurgeryMap();
	}
	
	private void checkOverlappedEvents(int resourceId) {
		List<Surgery> surgeries = map.getSurgeriesFromBedId(resourceId);
		Collections.sort(surgeries, new Comparator<Surgery>() {
			@Override
			public int compare(Surgery o1, Surgery o2) {
				return o1.getStart().compareTo(o2.getStart());
			}
		});
		
		if (0 == resourceId) {
			for (Surgery s : surgeries) {
				s.setState(SurgeryStates.PENDING);
			}
			return;
		}
				
		for (int i = 0; i < surgeries.size() - 1; i++) {
			Surgery s1 = surgeries.get(i);
			Surgery s2 = surgeries.get(i+1);
			if (overlaps(s1,s2)) {
				if (!config.isAllowCollapsedSurgeries()) {
					s1.setState(SurgeryStates.PENDING);
					s2.setState(SurgeryStates.PENDING);
				}
			}
		}		
	}

	@Override
	public void onClick(final ClickedEvent event) {
		final Event clicked = event.getEvent();		
		final Surgery surgery = getSurgeryFromEvent(clicked);
		openSurgeryDialog(surgery);
	}
	
	public void openSurgeryDialog(final Surgery surgery) {
		final Event clicked = cal.getEventById(surgery.getMvId() + "");
		final int beforeEditResourceId = surgery.getBedId(); 		
		final SurgeryDialog d = new SurgeryDialog(config, surgery, map, false);
		ModelData model  = search.getStore().findModel("mv", surgery.getMvId());
		search.setValue(model);

		d.addListener(Events.Hide, new Listener<ComponentEvent>() {
			@Override
			public void handleEvent(ComponentEvent be) {
				search.setValue(null);
				if (!d.hasChanged()) return;
				
				checkOverlappedEvents(surgery.getBedId());

				surgery.getCurrentInterval().setStartDate(surgery.getSetupInterval().getStartDate());
				surgery.getCurrentInterval().setEndDate(surgery.getSetupInterval().getEndDate());		

				JsArrayMixed tags = JavaScriptObject.createArray().cast();
				for (Integer t : surgery.getTags()) {
					KeyValueModel m = Tools.findModel(config.getTags(), "id", t);
					tags.push(createTag(m.getKey(), m.getValue(), (String) m.get("description")));
				}
				
				JsArrayMixed batch = JavaScriptObject.createArray().cast();
				cal.batchSetResource(batch, clicked, surgery.getBedId() + "");
				cal.batchSetExtendedProp(batch, clicked, "tags", tags);
				cal.batchSetExtendedProp(batch, clicked, "surgery", surgery.getSurgery());
				cal.batchSetStart(batch, clicked, surgery.getSetupInterval().getStartDate());
				cal.batchSetEnd(batch, clicked, surgery.getSetupInterval().getEndDate());
				cal.processBatch(batch);
								
				Map<Event, String> marks = markOverlapped(surgery.getBedId() + "");
				if (surgery.getBedId() != beforeEditResourceId) {
					checkOverlappedEvents(beforeEditResourceId);
					marks.putAll(markOverlapped(beforeEditResourceId + ""));
				}				
				applyMarks(marks);
				
				saveSurgeryMap();						
			}			
		});
		d.show();

	}
}
