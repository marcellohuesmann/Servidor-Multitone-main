package com.sh.multitone.client.transport;

import java.util.Arrays;
import java.util.Map;

import com.extjs.gxt.ui.client.Style.ButtonScale;
import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.Style.LayoutRegion;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.ComponentEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.IconButtonEvent;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.MenuEvent;
import com.extjs.gxt.ui.client.event.MessageBoxEvent;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.event.TabPanelEvent;
import com.extjs.gxt.ui.client.util.IconHelper;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.LayoutContainer;
import com.extjs.gxt.ui.client.widget.MessageBox;
import com.extjs.gxt.ui.client.widget.TabItem;
import com.extjs.gxt.ui.client.widget.TabPanel;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.button.ToggleButton;
import com.extjs.gxt.ui.client.widget.button.ToolButton;
import com.extjs.gxt.ui.client.widget.layout.BorderLayout;
import com.extjs.gxt.ui.client.widget.layout.BorderLayoutData;
import com.extjs.gxt.ui.client.widget.menu.Menu;
import com.extjs.gxt.ui.client.widget.menu.MenuItem;
import com.extjs.gxt.ui.client.widget.toolbar.ToolBar;
import com.google.gwt.user.client.History;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.CodeDialog;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.client.setup.HandsetTaskDialog;
import com.sh.multitone.shared.TransportRequestData.TransportDataTypes;
import com.sh.multitone.shared.TransportSetup;
import com.sh.multitone.shared.User.UserRights;
import com.sh.multitone.shared.task.HandsetTaskAction;
import com.sh.multitone.shared.task.Task.TaskSources;
import com.sh.multitone.shared.task.Task.TaskSteps;

public class TransportPanel extends ContentPanel {
	private TransportGrid grid;
	
	public TransportPanel() {
		setBodyBorder(true);
		setFrame(true);
		setHeadingText("Transporte");
		setLayout(new BorderLayout());
		getHeader().addTool( new ToolButton("x-tool-close", new SelectionListener<IconButtonEvent>() {  
			@Override  
			public void componentSelected(IconButtonEvent ce) {
				History.newItem("");
			}  
		}));
						
		final ToolBar top = new ToolBar();
		top.setAlignment(HorizontalAlignment.CENTER);
		setTopComponent(top);

		final Button btnTransport = new Button("Novo transporte");
		btnTransport.setScale(ButtonScale.LARGE);
		btnTransport.addStyleName("button-large");
		btnTransport.addSelectionListener(new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(ButtonEvent ce) {
				final TransportDialog d = new TransportDialog(null, null, null, false);
				d.addListener(Events.Hide, new Listener<ComponentEvent>() {
					@Override
					public void handleEvent(ComponentEvent be) {
						if (d.getTransportRequest() == null) return;						
					}
				});
				d.show();
			}
		});

		grid = new TransportGrid();		
		BorderLayoutData centerData = new BorderLayoutData(LayoutRegion.CENTER);
		add(grid, centerData);
		
		final LayoutContainer container = new LayoutContainer(new BorderLayout());
		BorderLayoutData leftData = new BorderLayoutData(LayoutRegion.WEST);
		leftData.setSize(2/3.f);
		leftData.setMaxSize(2000);
		leftData.setSplit(true);
		final AgentsGrid agents = new AgentsGrid();
		container.add(agents, leftData);
		
		final TransportGraphTab graph = new TransportGraphTab();
		final TransportLogGridTab log = new TransportLogGridTab();

		final TabPanel rightTabs = new TabPanel();
		rightTabs.addListener(Events.BeforeSelect, new Listener<TabPanelEvent>() {
			@Override
			public void handleEvent(TabPanelEvent be) {
				if (be.getContainer().getSelectedItem() != null) {
					if (be.getContainer().getSelectedItem() instanceof TransportLogGridTab) {
						((TransportLogGridTab) be.getContainer().getSelectedItem()).setPaused(true);
					} else {
						((TransportGraphTab) be.getContainer().getSelectedItem()).setPaused(true);
					}
				}
				if (be.getItem() != null) {
					if (be.getItem() instanceof TransportLogGridTab) {
						((TransportLogGridTab) be.getItem()).setPaused(false);
					} else {
						be.getItem().layout();
						((TransportGraphTab) be.getItem()).setPaused(false);
					}
				}
			}			
		});
		rightTabs.add(graph);
		rightTabs.add(log);
		
		centerData = new BorderLayoutData(LayoutRegion.CENTER);
		container.add(rightTabs, centerData);
	
		final BorderLayoutData southData = new BorderLayoutData(LayoutRegion.SOUTH);
		southData.setSize(200);
		southData.setSplit(true);
		add(container, southData);
	
		final ToggleButton toggleBottom = new ToggleButton();
		toggleBottom.setScale(ButtonScale.LARGE);		
		toggleBottom.setIcon(IconHelper.createPath("toggle-bottom.png",32, 32));
		toggleBottom.toggle(true);
		top.add(toggleBottom);
		top.add(btnTransport);
											
		if (Multitone.user.getUserRights() == UserRights.ADMIN) {
			final Button btnTransportTypes = new Button("Tipos");
			final Button btnTransportReasons = new Button("Motivos");
			final Button btnTransportPrecautions = new Button("Precauções");
			btnTransportTypes.setScale(ButtonScale.LARGE);
			btnTransportTypes.addStyleName("button-large");
			btnTransportTypes.setData("type", TransportDataTypes.TRANSPORT_TYPES);
			btnTransportReasons.setScale(ButtonScale.LARGE);
			btnTransportReasons.addStyleName("button-large");
			btnTransportReasons.setData("type", TransportDataTypes.TRANSPORT_REASONS);
			btnTransportPrecautions.setScale(ButtonScale.LARGE);
			btnTransportPrecautions.addStyleName("button-large");
			btnTransportPrecautions.setData("type", TransportDataTypes.TRANSPORT_PRECAUTIONS);
			
			SelectionListener<ButtonEvent> listener = new SelectionListener<ButtonEvent>() {
				@Override
				public void componentSelected(ButtonEvent ce) {
					TransportDataTypes type = ce.getButton().getData("type");
					final TransportDataDialog d = new TransportDataDialog(type);
					d.show();
				}
			};
			
			btnTransportTypes.addSelectionListener(listener);
			btnTransportReasons.addSelectionListener(listener);
			btnTransportPrecautions.addSelectionListener(listener);
			
			final Button btnTaskAction = new Button("Chamada", new SelectionListener<ButtonEvent>() {				
				@Override
				public void componentSelected(final ButtonEvent be) {
					be.getButton().setEnabled(false);
					Multitone.svc.getTransportSetup(new AsyncCallback<TransportSetup>() {
						@Override
						public void onFailure(Throwable caught) {
							Tools.handleException("Chamada de transportes", caught);
							be.getButton().setEnabled(true);							
						}

						@Override
						public void onSuccess(final TransportSetup result) {
							final HandsetTaskDialog d = new HandsetTaskDialog(result.ta, null, TaskSources.TRANSPORT);
							d.addListener(Events.Hide, new Listener<ComponentEvent>() {
								@Override
								public void handleEvent(ComponentEvent ce) {
									be.getButton().setEnabled(true);
									if (!d.isSaved()) return;
									result.ta = (HandsetTaskAction) d.getAction();
									Multitone.svc.saveTransportSetup(result, new AsyncCallback<Void>() {										
										@Override
										public void onSuccess(Void result) {
										}
										
										@Override
										public void onFailure(Throwable caught) {
											Tools.handleException("Falha ao salvar configurações", caught);
										}
									});
								}
							});
							d.show();							
						}
					});					
				}
			});
			btnTaskAction.setScale(ButtonScale.LARGE);
			btnTaskAction.addStyleName("button-large");
			
			final Menu scriptMenu = new Menu();
			SelectionListener<MenuEvent> scriptListener = new SelectionListener<MenuEvent>() {			
				@Override
				public void componentSelected(MenuEvent ce) {
					final TaskSteps step = (TaskSteps) ce.getItem().getData("step");
					
					Multitone.svc.getTransportSetup(new AsyncCallback<TransportSetup>() {
						@Override
						public void onFailure(Throwable caught) {
							Tools.handleException("Scripts de transportes", caught);
						}

						@Override
						public void onSuccess(final TransportSetup result) {
							final CodeDialog d = new CodeDialog("Script de " + step.desc, result.scripts.get(step));
							d.getButtonById(Dialog.OK).addSelectionListener(new SelectionListener<ButtonEvent>() {					
								@Override
								public void componentSelected(ButtonEvent ce) {
									result.scripts.put(step, d.getValue());
									Multitone.svc.saveTransportSetup(result, new AsyncCallback<Void>() {										
										@Override
										public void onSuccess(Void result) {
										}
										
										@Override
										public void onFailure(Throwable caught) {
											Tools.handleException("Falha ao salvar configurações", caught);
										}
									});
								}
							});
							d.show();							
						}						
					});					
				}
			};
			
			Button btnScripts = new Button("Scripts");
			btnScripts.setScale(ButtonScale.LARGE);
			btnScripts.addStyleName("button-large");
			for (TaskSteps t : TaskSteps.values()) {
				switch (t) {
				case CREATE:
				case FINISH:
					MenuItem item = new MenuItem(t.desc);
					item.setData("step", t);
					item.addSelectionListener(scriptListener);
					scriptMenu.add(item);					
					break;
				default:
					break;				
				}
			}
			btnScripts.setMenu(scriptMenu);
			
			top.add(btnTaskAction);
			top.add(btnScripts);
			top.add(btnTransportTypes);
			top.add(btnTransportReasons);
			top.add(btnTransportPrecautions);
		}
		
		toggleBottom.addSelectionListener(new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(ButtonEvent ce) {
				agents.setPaused(!toggleBottom.isPressed());
				TabItem item = rightTabs.getSelectedItem();
				if (item instanceof TransportGraphTab) {
					((TransportGraphTab) item).setPaused(!toggleBottom.isPressed());
				} else if (item instanceof TransportLogGridTab) {
					((TransportLogGridTab) item).setPaused(!toggleBottom.isPressed());
				}
				if (toggleBottom.isPressed()) {
					add(container);
					layout();
				} else {
					remove(container);
					layout();
				}
			}
		});
		
		final ToggleButton toggleAuto = new ToggleButton("Auto");
		toggleAuto.setScale(ButtonScale.LARGE);
		toggleAuto.addStyleName("button-large");
		toggleAuto.setVisible(false);
		top.add(toggleAuto);

		switch (Multitone.user.getUserRights()) {
		case ADMIN:
		case GESTOR:
		case SUPERVISOR:
		case TRANSPORT:
			Multitone.svc.getConfig(Arrays.asList("transport.autoAllocateGroupId", "transport.autoAllocateEnabled"), new AsyncCallback<Map<String, String>>() {
				@Override
				public void onFailure(Throwable caught) {
					Tools.handleException("Falha ao obter configurações", caught);
				}

				@Override
				public void onSuccess(Map<String, String> result) {
					if ("0".equals(result.get("transport.autoAllocateGroupId"))) {
						top.remove(toggleAuto);
						return;
					}
					
					toggleAuto.toggle(Boolean.parseBoolean(result.get("transport.autoAllocateEnabled")));
					toggleAuto.setToolTip(toggleAuto.isPressed() ? "Distribuição automática habilitada" : "Distribuição automática desabilitada");
					toggleAuto.setVisible(true);

					toggleAuto.addListener(Events.Select, new Listener<ButtonEvent>() {
						@Override
						public void handleEvent(final ButtonEvent be) {
							MessageBox.confirm(toggleAuto.isPressed() ? "Habilitar distribuição automática" : "Desabilitar distribuição automática", "Confirma a operação?", new Listener<MessageBoxEvent>() {								
								@Override
								public void handleEvent(MessageBoxEvent mbe) {
									if (!mbe.getButtonClicked().getItemId().equals(Dialog.YES)) {
										toggleAuto.toggle(!toggleAuto.isPressed());
										return;
									}
									be.getButton().setEnabled(false);
									Multitone.svc.setConfig("transport.autoAllocateEnabled", (toggleAuto.isPressed() ? "true" : "false"), new AsyncCallback<Void>() {
										@Override
										public void onFailure(Throwable caught) {
											Tools.handleException("Falha ao definir distribuição automática", caught);
											be.getButton().setEnabled(true);
											be.cancelBubble();
										}

										@Override
										public void onSuccess(Void result) {
											be.getButton().setEnabled(true);
											toggleAuto.setToolTip(toggleAuto.isPressed() ? "Distribuição automática habilitada" : "Distribuição automática desabilitada");
										}										
									});
								}
							});
						}
					});
				}
			});
			break;
		default:
			top.remove(toggleAuto);
			return;
		}

	}
	
	public void cancelTransport(int id) { grid.cancelTransport(id); }

	public void finishTransport(int id) { grid.finishTransport(id); }

	public void showTransportDetails(int id) { grid.showTransportDetails(id); }
	
	public void allocateTransport(int id) { grid.modifyTransport(id, false); }

	public void reconfigureTransport(int id) { grid.modifyTransport(id, true); }	
}
