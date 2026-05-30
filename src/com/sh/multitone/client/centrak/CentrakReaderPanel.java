package com.sh.multitone.client.centrak;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.Style.LayoutRegion;
import com.extjs.gxt.ui.client.data.BaseListLoader;
import com.extjs.gxt.ui.client.data.ListLoadResult;
import com.extjs.gxt.ui.client.data.ListLoader;
import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.data.RpcProxy;
import com.extjs.gxt.ui.client.event.BaseEvent;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.FieldEvent;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.MessageBoxEvent;
import com.extjs.gxt.ui.client.event.SelectionChangedEvent;
import com.extjs.gxt.ui.client.event.SelectionChangedListener;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.Info;
import com.extjs.gxt.ui.client.widget.Label;
import com.extjs.gxt.ui.client.widget.LayoutContainer;
import com.extjs.gxt.ui.client.widget.MessageBox;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.button.ToggleButton;
import com.extjs.gxt.ui.client.widget.form.ComboBox;
import com.extjs.gxt.ui.client.widget.form.FormPanel;
import com.extjs.gxt.ui.client.widget.form.TextField;
import com.extjs.gxt.ui.client.widget.grid.CheckColumnConfig;
import com.extjs.gxt.ui.client.widget.grid.ColumnConfig;
import com.extjs.gxt.ui.client.widget.grid.ColumnModel;
import com.extjs.gxt.ui.client.widget.grid.Grid;
import com.extjs.gxt.ui.client.widget.grid.RowNumberer;
import com.extjs.gxt.ui.client.widget.layout.BorderLayout;
import com.extjs.gxt.ui.client.widget.layout.BorderLayoutData;
import com.extjs.gxt.ui.client.widget.layout.CenterLayout;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.extjs.gxt.ui.client.widget.layout.FormData;
import com.extjs.gxt.ui.client.widget.toolbar.ToolBar;
import com.google.gwt.core.client.GWT;
import com.google.gwt.event.dom.client.KeyCodes;
import com.google.gwt.regexp.shared.MatchResult;
import com.google.gwt.regexp.shared.RegExp;
import com.google.gwt.user.client.Timer;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.PreventScrollingGridView;
import com.sh.multitone.client.Tools;
import com.sh.multitone.client.ws.GwtSocket;
import com.sh.multitone.shared.Asset;
import com.sh.multitone.shared.CentrakMonitor.MonitorTypes;
import com.sh.multitone.shared.KeyValueModel;
import com.sh.multitone.shared.StaffMember;
import com.sh.multitone.shared.Surgery;

public class CentrakReaderPanel extends ContentPanel {
	
	private static final String PROP_KEY = "CENTRAK_GUI";
	private static final String BTN_START = "Iniciar leitura";
	private static final String BTN_CANCEL = "Cancelar leitura";
	private static final String BTN_SAVE = "Associar tag";
	private static final String BTN_REMOVE = "Desassociar tag";
	private static final int REFRESH_TIME = 2000;
	private Surgery surgery;
	private StaffMember agent;
	private Asset asset;
	private Timer timer;
	private Timer timerLog;
	private String propName;
	private int tagId;
	private int tag;
	private String location;
	private Button setButton;
	private Button saveButton;
	private ListStore<KeyValueModel> storeMonitors = new ListStore<KeyValueModel>();
	private TextField<String> tagField;
	private TextField<String> locationField;
	private ComboBox<KeyValueModel> readerCombo; 
	private GwtSocket socket;
	private int timeout;
	private CentrakEvent lastRead;
	private int hours = 2;
	private ListLoader<ListLoadResult<ModelData>> loader;
	
	public CentrakReaderPanel(int tagId, int tag, final String propName) {
		this.propName = propName;
		this.tagId = tagId;
		this.tag = tag;
		
		setHeaderVisible(false);
		setLayout(new BorderLayout());
		addListener(Events.Detach, new Listener<BaseEvent>() {
			@Override
			public void handleEvent(BaseEvent be) {
				disconnect();
				if (timerLog != null) timerLog.cancel();
				timerLog = null;
			}
		});
		
		Multitone.svc.getTagAssociationMonitors(Arrays.asList(MonitorTypes.DIM_CHECKIN.id, MonitorTypes.READER_CHECKIN.id), new AsyncCallback<List<KeyValueModel>>() {
			
			@Override
			public void onSuccess(List<KeyValueModel> result) {
				readerCombo = Tools.createComboBox("Leitor", null, false, result);
				Integer monitorId = null;
				try { monitorId = Integer.parseInt(Multitone.user.getPreferences().getProperty(PROP_KEY, propName)); } catch (Exception e) { }
				readerCombo.setValue(readerCombo.getStore().findModel("id", monitorId));
				readerCombo.addSelectionChangedListener(new SelectionChangedListener<KeyValueModel>() {					
					@Override
					public void selectionChanged(SelectionChangedEvent<KeyValueModel> se) {
						Multitone.user.getPreferences().setProperty(PROP_KEY, propName, readerCombo.getValue().getKey() + "");
						Multitone.svc.updatePreferences(Multitone.user.getPreferences(), new AsyncCallback<Void>() {							
							@Override
							public void onSuccess(Void result) {
								Info.display("Propriedades do usuário", "Leitor preferencial salvo com sucesso");
								redraw();
							}
							
							@Override
							public void onFailure(Throwable caught) {
								Tools.handleException("Falha ao atualizar: " + PROP_KEY + "/" + propName, caught);
							}
						});
					}
				});
				redraw();
			}
			
			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Falha ao obter monitores Centrak", caught);
			}		
		});
	}
	
	public CentrakReaderPanel(Surgery surgery) {
		this(surgery.getTagId(), surgery.getTag(), "SURGERY_DIALOG");
		this.surgery = surgery;
	}
	
	public CentrakReaderPanel(StaffMember agent) {
		this(agent.getTagId(), agent.getTag(), "STAFF_MEMBER_DIALOG");
		this.agent = agent;
	}
	
	public CentrakReaderPanel(Asset asset) {
		this(asset.getTagId(), asset.getTag(), "ASSET_DIALOG");
		this.asset = asset;
	}
	
	public void redraw() {
		disconnect();
		
		removeAll();
		
		FormPanel form = new FormPanel();
		form.setWidth("100%");
		form.setHeaderVisible(false);
		form.setBorders(false);
		form.setBodyBorder(false);
		
		LayoutContainer lc = new LayoutContainer(new CenterLayout());
		lc.add(form);
		
		BorderLayoutData northData = new BorderLayoutData(LayoutRegion.NORTH);
		northData.setSize(120);
		add(lc, northData);
		
		BorderLayoutData centerData = new BorderLayoutData(LayoutRegion.CENTER);
		add(createGrid(), centerData);
		
		MonitorTypes cmt = null;

		if (tag == 0) {
			tagField = Tools.createTextField(null, "Tag", false, false);
			tagField.getMessages().setRegexText("Número de tag incorreto");
			if (readerCombo.getValue() != null) {
				cmt = MonitorTypes.fromId((int) readerCombo.getValue().get("id_centrak_monitor_type"));
				if (cmt == MonitorTypes.DIM_CHECKIN) {
					tagField.setRegex("^\\d+$");
				} else {
					tagField.setRegex("^[A-Za-z]\\d+$|^\\d+$|^\\d+[A-Za-z]\\d+$");
					tagField.addListener(Events.KeyUp, new Listener<FieldEvent>() {
						@Override
						public void handleEvent(FieldEvent be) {
							GWT.log(be.getKeyCode() + "");
							if (be.getKeyCode() != KeyCodes.KEY_ENTER) return; 
							if (tagField.getValue() == null) return;
							RegExp regExp = RegExp.compile("^[A-Za-z](\\d+)$|^(\\d+)$|^\\d+[A-Za-z](\\d+)$");
							MatchResult matcher = regExp.exec(tagField.getValue());
							if (matcher == null) return;
							String value = null;
							for (int i = 1; i <=3; i++) {
								value = matcher.getGroup(1);
								if (value != null) break;
							}
							tagField.setValue(Integer.parseInt(value) + "");
						}
					});
				}
			}
			tagField.addStyleName("centrak-tag-association");
			setButton = new Button(BTN_START);
			saveButton = new Button(BTN_SAVE);
			saveButton.setEnabled(false);
			form.add(readerCombo, new FormData("100%"));
			form.add(tagField, new FormData("100%"));
			form.add(setButton, new FormData("100%"));
			form.add(saveButton, new FormData("100%"));

			if (readerCombo.getValue() == null) {
				tagField.setEmptyText("Defina um leitor");
				setButton.setEnabled(false);
			} else {				
				tagField.addListener(Events.Valid, new Listener<FieldEvent>() {
					@Override
					public void handleEvent(FieldEvent be) {
						saveButton.setEnabled(true);
					}
				});
				tagField.addListener(Events.Invalid, new Listener<FieldEvent>() {
					@Override
					public void handleEvent(FieldEvent be) {
						saveButton.setEnabled(false);
					}
				});
				setButton.addSelectionListener(new SelectionListener<ButtonEvent>() {					
					@Override
					public void componentSelected(ButtonEvent ce) {
						if (BTN_START.equals(setButton.getHtml())) {
							setButton.setText(BTN_CANCEL);
							lastRead = null;
							tagField.clear();
							connect(true);
						} else {
							setButton.setText(BTN_START);
							disconnect();		
							tagField.clear();
							tagField.setEmptyText("");
						}
					}
				});
				
				if (cmt == MonitorTypes.READER_CHECKIN) {
					setButton.setVisible(false);
					lastRead = null;
					tagField.clear();
					connect(true);
					tagField.focus();
				}
				
				final int monitor = (int) readerCombo.getValue().get("monitor");
				saveButton.addSelectionListener(new SelectionListener<ButtonEvent>() {
					@Override
					public void componentSelected(ButtonEvent ce) {		
						if (surgery != null) {
							Multitone.svc.updateSurgeryTag(surgery, Integer.parseInt(tagField.getValue()), monitor, false, new AsyncCallback<Integer>() {
								@Override
								public void onFailure(Throwable caught) {
									String message = caught.getMessage();
									if (message != null && message.startsWith("E:")) {
										MessageBox.confirm("Falha ao associar tag", message.substring(2) + ".<br>Forçar associação da tag?", new Listener<MessageBoxEvent>() {
											@Override
											public void handleEvent(MessageBoxEvent be) {
												if (!be.getButtonClicked().getItemId().equals(Dialog.YES)) return;
												
												Multitone.svc.updateSurgeryTag(surgery, Integer.parseInt(tagField.getValue()), monitor, true, new AsyncCallback<Integer>() {
													@Override
													public void onFailure(Throwable caught) {
														Tools.handleException("Falha ao associar tag", caught);
													}

													@Override
													public void onSuccess(Integer result) {
														tagId = result;
														tag = Integer.parseInt(tagField.getValue());
														redraw();
													}
												});
											}
										});
									} else {
										Tools.handleException("Falha ao associar tag", caught);
									}
								}

								@Override
								public void onSuccess(Integer result) {
									tagId = result;
									tag = Integer.parseInt(tagField.getValue());
									redraw();
								}
							});							
						} else if (agent != null) {
							Multitone.svc.updateStaffMemberTag(agent, Integer.parseInt(tagField.getValue()), monitor, false, new AsyncCallback<StaffMember>() {
								@Override
								public void onFailure(Throwable caught) {
									String message = caught.getMessage();
									if (message != null && message.startsWith("E:")) {
										MessageBox.confirm("Falha ao associar tag", message.substring(2) + ".<br>Forçar associação da tag?", new Listener<MessageBoxEvent>() {
											@Override
											public void handleEvent(MessageBoxEvent be) {
												if (!be.getButtonClicked().getItemId().equals(Dialog.YES)) return;
												
												Multitone.svc.updateStaffMemberTag(agent, Integer.parseInt(tagField.getValue()), monitor, true, new AsyncCallback<StaffMember>() {
													@Override
													public void onFailure(Throwable caught) {
														Tools.handleException("Falha ao associar tag", caught);
													}

													@Override
													public void onSuccess(StaffMember result) {
														tagId = result.getTagId();
														tag = Integer.parseInt(tagField.getValue());
														redraw();
													}
												});
											}
										});
									} else {
										Tools.handleException("Falha ao associar tag", caught);
									}
								}

								@Override
								public void onSuccess(StaffMember result) {
									tagId = result.getTagId();
									tag = Integer.parseInt(tagField.getValue());
									redraw();
								}
							});							
						} else if (asset != null) {
							Multitone.svc.updateAssetTag(asset, Integer.parseInt(tagField.getValue()), monitor, false, new AsyncCallback<Asset>() {
								@Override
								public void onFailure(Throwable caught) {
									String message = caught.getMessage();
									if (message != null && message.startsWith("E:")) {
										MessageBox.confirm("Falha ao associar tag", message.substring(2) + ".<br>Forçar associação da tag?", new Listener<MessageBoxEvent>() {
											@Override
											public void handleEvent(MessageBoxEvent be) {
												if (!be.getButtonClicked().getItemId().equals(Dialog.YES)) return;
												
												Multitone.svc.updateAssetTag(asset, Integer.parseInt(tagField.getValue()), monitor, true, new AsyncCallback<Asset>() {
													@Override
													public void onFailure(Throwable caught) {
														Tools.handleException("Falha ao associar tag", caught);
													}

													@Override
													public void onSuccess(Asset result) {
														tagId = result.getTagId();
														tag = Integer.parseInt(tagField.getValue());
														redraw();
													}
												});
											}
										});
									} else {
										Tools.handleException("Falha ao associar tag", caught);
									}
								}

								@Override
								public void onSuccess(Asset result) {
									tagId = result.getTagId();
									tag = Integer.parseInt(tagField.getValue());
									redraw();
								}
							});											
						}
					}
				});
			}
		} else {
			tagField = Tools.createTextField(null, "Tag", false, false);
			tagField.setReadOnly(true);
			tagField.addStyleName("centrak-tag-association");
			tagField.setValue(tag + "");
			locationField = Tools.createTextField(null, "Local", true, false);
			locationField.setReadOnly(true);
			locationField.addStyleName("centrak-tag-association");
			setButton = new Button(BTN_REMOVE);
			setButton.addSelectionListener(new SelectionListener<ButtonEvent>() {
				@Override
				public void componentSelected(ButtonEvent ce) {
					if (surgery != null) {
						MessageBox.confirm("Desassociar tag", "Desassociar a tag " + tagField.getValue() + " deste paciente?", new Listener<MessageBoxEvent>() {					
							@Override
							public void handleEvent(MessageBoxEvent be) {
								if (!be.getButtonClicked().getItemId().equals(Dialog.YES)) return;
								setButton.setEnabled(false);
								Multitone.svc.removeSurgeryTag(surgery, Integer.parseInt(tagField.getValue()), new AsyncCallback<Void>() {								
									@Override
									public void onSuccess(Void result) {
										setButton.setEnabled(true);
										tag = 0;
										redraw();
									}
									
									@Override
									public void onFailure(Throwable caught) {
										Tools.handleException("Falha ao desassociar tag", caught);
										setButton.setEnabled(true);
									}
								});
							}
						});
					} else if (agent != null) {
						MessageBox.confirm("Desassociar tag", "Desassociar a tag " + tagField.getValue() + " deste agente?", new Listener<MessageBoxEvent>() {					
							@Override
							public void handleEvent(MessageBoxEvent be) {
								if (!be.getButtonClicked().getItemId().equals(Dialog.YES)) return;
								setButton.setEnabled(false);
								Multitone.svc.removeStaffMemberTag(agent.getIdStaff(), Integer.parseInt(tagField.getValue()), new AsyncCallback<Void>() {								
									@Override
									public void onSuccess(Void result) {
										setButton.setEnabled(true);
										tag = 0;
										redraw();
									}
									
									@Override
									public void onFailure(Throwable caught) {
										Tools.handleException("Falha ao desassociar tag", caught);
										setButton.setEnabled(true);
									}
								});
							}
						});
					} else if (asset != null) {
						MessageBox.confirm("Desassociar tag", "Desassociar a tag " + tagField.getValue() + " deste equipamento?", new Listener<MessageBoxEvent>() {					
							@Override
							public void handleEvent(MessageBoxEvent be) {
								if (!be.getButtonClicked().getItemId().equals(Dialog.YES)) return;
								setButton.setEnabled(false);
								Multitone.svc.removeAssetTag(asset.getAssetId(), Integer.parseInt(tagField.getValue()), new AsyncCallback<Void>() {								
									@Override
									public void onSuccess(Void result) {
										setButton.setEnabled(true);
										tag = 0;
										redraw();
									}
									
									@Override
									public void onFailure(Throwable caught) {
										Tools.handleException("Falha ao desassociar tag", caught);
										setButton.setEnabled(true);
									}
								});
							}
						});
					}
				}
			});
			form.add(tagField, new FormData("100%"));
			form.add(locationField, new FormData("100%"));
			form.add(setButton, new FormData("100%"));
			connect(false);
		}
		layout();			
	}
	
	private void connect(final boolean read) {
		disconnect();
		
		if (socket != null) socket.close();
		socket = new GwtSocket(GWT.getHostPageBaseURL().replace("http", "ws") + "websocket/centrak") {
			@Override
			protected void fireOnOpen() {
				if (read) {
					socket.sendData(getBindMonitorJson((int) readerCombo.getValue().get("monitor")));
					if (setButton.isVisible()) {
						tagField.setEmptyText(timeout + "");
						timeout = 15;
						timer = new Timer() {						
							@Override
							public void run() {
								timeout--;
								tagField.setEmptyText(timeout + "");
								if (timeout <= 0) {
									disconnect();
									redraw();
								}
							}
						};
						timer.scheduleRepeating(1000);
					}
				} else {
					socket.sendData(getBindTagJson(Integer.parseInt(tagField.getValue())));
				}
			}
			
			@Override
			protected void fireOnClose(int code, String reason, boolean wasClean) {
			};
			
			@Override
			protected void fireOnMessage(String message) {
				lastRead = CentrakEvent.parseJson(message);
				if ("tag-location".equals(lastRead.getContext())) {
					if (read) {
						if (lastRead.getMonitor() == (int) readerCombo.getValue().get("monitor")) {
							tagField.setValue(lastRead.getTag() + "");
							disconnect();
							setButton.setHtml(BTN_START);
						} else {
							lastRead = null;
						}
					} else if (tagField.getValue() != null && lastRead.getTag() == Integer.parseInt(tagField.getValue())) {
						if (locationField != null) locationField.setValue(lastRead.getLocation());
					}
				}
			}
		};
	}	
	
	private ContentPanel createGrid() {
		final int surgeryId = surgery == null ? 0 : surgery.getId();
		final int staffId = agent == null ? 0 : agent.getIdStaff();
		final int assetId = asset == null ? 0 : asset.getAssetId();
		
		RpcProxy<ListLoadResult<ModelData>> proxy = new RpcProxy<ListLoadResult<ModelData>>() {
			@Override
			public void load(Object loadConfig, final AsyncCallback<ListLoadResult<ModelData>> callback) {
				Multitone.svc.getCentrakTrackingData(surgeryId, staffId, assetId, hours, new AsyncCallback<ListLoadResult<ModelData>>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Histórico - Tags", caught);
						callback.onFailure(caught);
					}

					@Override
					public void onSuccess(ListLoadResult<ModelData> result) {
						callback.onSuccess(result);
						if (timerLog != null) timerLog.schedule(REFRESH_TIME);
					}
				});
			}
		};
		
		loader = new BaseListLoader<ListLoadResult<ModelData>>(proxy);
		loader.setRemoteSort(false);

		final ListStore<ModelData> store = new ListStore<ModelData>(loader);
		List<ColumnConfig> configs = new ArrayList<ColumnConfig>();
		
		RowNumberer rows = new RowNumberer();
		configs.add(rows);
		
		ColumnConfig  column = new ColumnConfig("d0", "Data", 120);
		column.setSortable(false);
		configs.add(column);
		
		column = new ColumnConfig("tag", "Tag", 60);
		column.setSortable(false);
		configs.add(column);

		column = new ColumnConfig("location", "Localização", 120);
		column.setSortable(false);
		configs.add(column);
		
		column = new ColumnConfig("duration", "Tempo", 60);
		column.setSortable(false);
		configs.add(column);
				
		column = new CheckColumnConfig("checkout", "Checkout", 60);
		column.setAlignment(HorizontalAlignment.CENTER);
		configs.add(column);

		ColumnModel cm = new ColumnModel(configs);

		Grid<ModelData> grid = new Grid<ModelData>(store, cm);
		grid.addPlugin(rows);
		grid.disableTextSelection(false);
		grid.setView(new PreventScrollingGridView());
		grid.getView().setEmptyText("Não há dados a exibir");
		grid.setBorders(true);
		grid.setStripeRows(true);
		grid.setColumnLines(true);
		grid.setAutoExpandMax(1920);
		grid.setAutoExpandColumn("location");		
		Tools.disallowHideColumns(grid);		
		
		ContentPanel cp = new ContentPanel();
		cp.add(grid);
		cp.setHeaderVisible(false);
		cp.setBodyBorder(true);
		cp.setFrame(true);
		cp.setLayout(new FitLayout());
		cp.add(grid);
		
		final ToolBar top = new ToolBar();
		top.setAlignment(HorizontalAlignment.CENTER);
		top.add(new Label("Exibir registros das últimas:"));
		int[] hours = {2,4,6,8,12,24};
		SelectionListener<ButtonEvent> listener = new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(ButtonEvent ce) {
				CentrakReaderPanel.this.hours = ce.getButton().getData("hour");
				loader.load();
			}
		};
		
		for (Integer i : hours){
			ToggleButton b = new ToggleButton(i + "hs", listener);
			b.setToggleGroup("default");
			b.setAllowDepress(false);
			if (CentrakReaderPanel.this.hours == i) {
				b.toggle(true);
			}
			b.setData("hour", i);
			top.add(b);
		}			
		
		if (surgery != null) {
			this.hours = 0;
		} else {
			cp.setTopComponent(top);
		}
		
		loader.load();
		
		return cp;
	}
	
	private void disconnect() {
		if (timer != null) timer.cancel();
		if (socket != null) socket.close();
		timer = null;
		socket = null;
	}
	
	public void setActive(boolean active) {
		if (active == false) {
			if (timerLog != null) timerLog.cancel();
			timerLog = null;
			disconnect();
		} else {
			timerLog = new Timer() {			
				@Override
				public void run() {
					loader.load();
				}
			};
			
			loader.load();
		}
	}
	
	public void update(Surgery surgery) {
		if (tag != surgery.getTag()) {
			tagId = surgery.getTagId();
			tag = surgery.getTag();
			redraw();
		}
	}
	
	private native String getBindMonitorJson(int monitor) /*-{
		return JSON.stringify({action: 'bind-monitor', monitor: monitor});
	}-*/;
	
	private native String getBindTagJson(int tag) /*-{
		return JSON.stringify({action: 'bind-tag', tag: tag});
	}-*/;
	
}