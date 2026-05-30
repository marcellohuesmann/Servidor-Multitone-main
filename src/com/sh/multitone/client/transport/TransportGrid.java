package com.sh.multitone.client.transport;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.Style.SelectionMode;
import com.extjs.gxt.ui.client.core.XTemplate;
import com.extjs.gxt.ui.client.data.BaseListLoader;
import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.data.ListLoadResult;
import com.extjs.gxt.ui.client.data.ListLoader;
import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.data.RpcProxy;
import com.extjs.gxt.ui.client.event.ComponentEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.IconButtonEvent;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.MessageBoxEvent;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.util.Util;
import com.extjs.gxt.ui.client.widget.Composite;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.MessageBox;
import com.extjs.gxt.ui.client.widget.button.ToolButton;
import com.extjs.gxt.ui.client.widget.grid.ColumnConfig;
import com.extjs.gxt.ui.client.widget.grid.ColumnData;
import com.extjs.gxt.ui.client.widget.grid.ColumnModel;
import com.extjs.gxt.ui.client.widget.grid.Grid;
import com.extjs.gxt.ui.client.widget.grid.GridCellRenderer;
import com.extjs.gxt.ui.client.widget.grid.GridViewConfig;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.extjs.gxt.ui.client.widget.menu.Menu;
import com.google.gwt.core.client.GWT;
import com.google.gwt.user.client.History;
import com.google.gwt.user.client.Timer;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.PreventScrollingGridView;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.KeyValueModel;
import com.sh.multitone.shared.Preferences;
import com.sh.multitone.shared.TransportRequest;
import com.sh.multitone.shared.Preferences.UserTransportPreferences;
import com.sh.multitone.shared.User.UserRights;
import com.sh.multitone.shared.task.HandsetTaskAction.MemberStatus;

public class TransportGrid extends Composite {

	private class DialogDetails extends Dialog {
		private XTemplate tpl;  
		private int id;
		public DialogDetails(BaseModel model) {
			this.id = (Integer) model.get("id_event");
			setHeadingHtml("De: " + model.get("bed0") + "<br>Para: " + model.get("bed1"));
			setButtons("");
			setAutoWidth(true);
			setAutoHeight(true);
			tpl = XTemplate.create(getTemplate());
			update(model);
		}

		public void update(BaseModel model) {
			removeAll();
			addText(tpl.applyTemplate(Util.getJsObject(model, 5))); 
			layout();	
		}			

		public int getIdEvent() {
			return id;
		}

		private native String getTemplate() /*-{ 
	    return [
		    '<tpl for=".">',
			'<div class="monitem event">',
			    '<div class="montitle">',
				    '<span">Início:</span>',
				    '<span class="right">{event_date}</span>',    
			    '</div>',
			    '<div class="moninner">',
				    '<table>',
					    '<tpl for="rrt_event">',
					    	'<tr class="{[values.finished ? "finished" : "pending"]}">',
					    		'<th>Ramal</td>',
					    		'<th>{confirmed}/{min_members}</td>',
					    		'<th class="center">Aceite</td>',
					    		'<th class="center">Atendimento</td>',
					    		'<th class="center">Finalização</td>',
					    	'</tr>',
						    '<tpl for="members">',
							    '<tr class="{[xindex % 2 === 0 ? "even" : "odd"]} {state}">',
								    '<td>{address}</td>',
								    '<tpl if="signal == false">',
								    '<td><img class="bullet" src="bullet-offline.png"/></td>',
								    '</tpl>',
								    '<tpl if="signal == true">',
								    '<td><img class="bullet" src="bullet-{state}.png"/></td>',
								    '</tpl>',
								    '<tpl for="steps">',
								    	'<td class="center">{elapsed}</td>',
								    '</tpl>',
							    '</tr>',
						    '</tpl>',
					    '</tpl>',
				    '</table>',
			    '</div>',
			    '<div class="montitle">',
				    '<span>Tempo:</span>',
				    '<span class="right">{elapsed_t0}</span>',    
			    '</div>',
		    '</div>', 		
	    '</tpl>',
	    '<div class="x-clear"></div>'].join(""); 
	  }-*/;		
	}

	private ListLoader<ListLoadResult<BaseModel>> loader;
	private Timer tmrTimer = null;
	private DialogDetails dialogDetails;
	ListStore<BaseModel> store;
	private List<KeyValueModel> cancelReasons;
	private ListStore<KeyValueModel> storeLogins = new ListStore<KeyValueModel>();
	private Grid<BaseModel> grid;
	private boolean allowFinish;

	public TransportGrid() {
		final boolean requestOnly = Multitone.user.getUserRights() == UserRights.TRANSPORT_REQ;

		tmrTimer = new Timer() {							
			@Override
			public void run() {
				loader.load();
			}
		};

		RpcProxy<List<BaseModel>> proxy = new RpcProxy<List<BaseModel>>() {  
			@Override
			protected void load(Object loadConfig, final AsyncCallback<List<BaseModel>> callback) {
				Multitone.svc.getTransportList(new AsyncCallback<List<BaseModel>>() {

					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Falha ao obter eventos", caught);
						callback.onFailure(caught);
					}

					@Override
					public void onSuccess(List<BaseModel> result) {
						boolean hideDialog = true;

						for (BaseModel model : result) {							
							if (dialogDetails != null && dialogDetails.getIdEvent() == (Integer) model.get("id_event")) {
								hideDialog = false;
								dialogDetails.update(model);
							}

							List<BaseModel> members = model.get("rrt_event.members");
							if (members == null) {
								model.set("members_count", 0);
							} else {
								int accepted = 0;
								int started = 0;
								int finished = 0;
								int team = 0;
								List<String> agents = new ArrayList<String>();
								for (BaseModel member : members) {
									MemberStatus s = MemberStatus.valueOf(member.get("state").toString().toUpperCase());

									switch (s) {
									case CONFIRMED:
										team++;
										accepted++;
										agents.add(getMemberDisplay(member));
										break;
									case STARTED:
										team++;
										accepted++;
										started++;
										agents.add(getMemberDisplay(member));
										break;
									case FINISHED:
										team++;
										accepted++;
										started++;
										finished++;
										agents.add(getMemberDisplay(member));
										break;
									default:
										break;									
									}
								}
								model.set("agents", agents.toString().replaceAll("\\[|\\]", ""));
								model.set("members_count", members.size());
								model.set("team", team);
								model.set("accepted", accepted);
								model.set("started", started);
								model.set("finished", finished);								
							}							
						}

						if (dialogDetails != null && hideDialog) {
							dialogDetails.hide();
						}

//						ListStore<BaseModel> store = new ListStore<BaseModel>();
//						store.add(result);
//						store.sort("priority", SortDir.DESC);
						callback.onSuccess(result);
						if (tmrTimer != null) tmrTimer.schedule(1000);
					}

					private String getMemberDisplay(BaseModel member) {
						KeyValueModel login = storeLogins.findModel("id", member.get("login"));
						String a = member.get("address"); 
						String h = member.get("handset");
						return a + "-" + (login == null ? h : login.getValue());
					}

				});  
			}  
		};  

		loader = new BaseListLoader<ListLoadResult<BaseModel>>(proxy);  

		GridCellRenderer<BaseModel> renderer = new GridCellRenderer<BaseModel>() {
			@Override
			public Object render(BaseModel model, String property,
					ColumnData config, int rowIndex, int colIndex,
					ListStore<BaseModel> store, Grid<BaseModel> grid) {
				boolean pending = model.get("t1_event_source") == null;

				if (property.equals("patient_id")) {
					if (requestOnly == false) {
						if (!pending && (Integer) model.get("members_count") > 0) {
							return "<a class=\"transport-patient-id\" href=\"#\" onclick=\"showTransportDetails(" + model.get("id_event") + "); return false;\">" +
									((model.get("id_surgery") == null) ? "" : "<mark title=\"Centro cirúrgico\">CC</mark>") +									
									model.get("patient_id") + 
									"</a>";
						}
					}
				} else if (property.equals("t0_event_source")) {					
					String source = model.get("t0_event_source");
					String data = model.get("t0_event_data");
					if (source == null) {
						return null;
					} else if (data == null) {
						return source;
					} else {
						return source + " (" + data + ")";
					}		
				} else if (property.equals("bed")) {
					return model.get("bed.wing") + " - " + model.get("bed.room") + "-" + model.get("bed.bed");
				} else if (property.equals("buttons")) {
					String html = "<div class=\"transport-buttons\">";
					if (hasPermission(UserTransportPreferences.CANCEL_TRANSPORT)) {
						html += "<a href=\"#\" onclick=\"cancelTransport(" + model.get("id_event") + "); return false;\">" + getImage("delete.png", "Cancelar transporte")+ "</a>";
					}
					if (!pending) {				
						if (allowFinish) {
							html += "<a href=\"#\" onclick=\"finishTransport(" + model.get("id_event") + "); return false;\">" + getImage("event-finish.png", "Finalizar transporte")+ "</a>";							
						}
						html += "<a href=\"#\" onclick=\"reconfigureTransport(" + model.get("id_event") + "); return false;\">" + getImage("edit.png", "Alterar transporte")+ "</a>";
					}
					if (!requestOnly && pending) {
						html += "<a href=\"#\" onclick=\"allocateTransport(" + model.get("id_event") + "); return false;\">" + getImage("edit.png", "Distribuir transporte")+ "</a>";
					}
					html += "</div>";
					return html;
				} else if ((Integer) model.get("members_count") > 0) {
					if (property.equals("team")) {
						return model.get("agents") + " [" + model.get("team") + "/" + model.get("members_count") + "]";
					} else if (property.equals("accepted")) {
						return getBullet((Integer) model.get("accepted"), (Integer) model.get("rrt_event.min_members"));
					} else if (property.equals("started")) {
						return getBullet((Integer) model.get("started"), (Integer) model.get("rrt_event.min_members"));
					} else if (property.equals("finished")) {
						return getBullet((Integer) model.get("finished"), (Integer) model.get("rrt_event.min_members"));
					} 
				} else {
					if (property.equals("team") && model.get("last_error") != null) {
						return "<span style=\"color:red; font-weigh: bold;\">" + model.get("last_error") + "</span>";
					}
				}
				return null;
			}
		};

		List<ColumnConfig> configs = new ArrayList<ColumnConfig>();
		ColumnConfig column = new ColumnConfig("patient_id", "Nº Atend.", 90);
		column.setRenderer(renderer);
		configs.add(column);		
		column = new ColumnConfig("priority", "P", 15);
		column.setAlignment(HorizontalAlignment.CENTER);
		column.setToolTip("Prioridade");
		configs.add(column);		
		column = new ColumnConfig("requester_name", "Solicitante", 100);
		configs.add(column);		
		column = new ColumnConfig("patient_name", "Paciente", 100);
		configs.add(column);		
		column = new ColumnConfig("patient_social_name", "Paciente", 100);
		configs.add(column);		
		column = new ColumnConfig("event_date", "Data", 140);
		column.setAlignment(HorizontalAlignment.CENTER);
		configs.add(column);
		column = new ColumnConfig("bed0", "Origem", 110);
		column.setAlignment(HorizontalAlignment.CENTER);
		configs.add(column);
		column = new ColumnConfig("bed1", "Destino", 110);
		column.setAlignment(HorizontalAlignment.CENTER);
		configs.add(column);
		column = new ColumnConfig("type", "Tipo", 80);
		column.setAlignment(HorizontalAlignment.CENTER);
		configs.add(column);
		column = new ColumnConfig("reason", "Motivo", 80);
		column.setAlignment(HorizontalAlignment.CENTER);
		configs.add(column);
		column = new ColumnConfig("precaution", "Precaução", 80);
		column.setAlignment(HorizontalAlignment.CENTER);
		configs.add(column);
		column = new ColumnConfig("t0_event_source", "Usuário", 100);
		column.setRenderer(renderer);
		column.setAlignment(HorizontalAlignment.CENTER);
		configs.add(column);
		column = new ColumnConfig("elapsed_t0", "TT", 80);
		column.setToolTip("Tempo total");
		column.setAlignment(HorizontalAlignment.CENTER);
		configs.add(column);
		column = new ColumnConfig("elapsed_t1", "TF", 80);
		column.setToolTip("Tempo de fila");
		column.setAlignment(HorizontalAlignment.CENTER);
		configs.add(column);
		column = new ColumnConfig("elapsed_t2", "TA", 80);
		column.setToolTip("Tempo de aceite");
		column.setAlignment(HorizontalAlignment.CENTER);
		configs.add(column);
		column = new ColumnConfig("elapsed_t3", "TI", 80);
		column.setToolTip("Tempo de início");
		column.setAlignment(HorizontalAlignment.CENTER);
		configs.add(column);		
		column = new ColumnConfig("elapsed_t4", "TE", 80);
		column.setToolTip("Tempo de execução");
		column.setAlignment(HorizontalAlignment.CENTER);
		configs.add(column);		
		column = new ColumnConfig("team", "Equipe", 150);
		column.setHeaderHtml(getImage("staff.png", ""));
		column.setToolTip("Equipe");
		column.setAlignment(HorizontalAlignment.CENTER);
		configs.add(column);
		column = new ColumnConfig("accepted", "Aceite", 40);
		column.setHeaderHtml(getImage("staff-accept.png", ""));
		column.setToolTip("Aceite");
		column.setAlignment(HorizontalAlignment.CENTER);
		configs.add(column);
		column = new ColumnConfig("started", "Atendimento", 40);
		column.setHeaderHtml(getImage("staff-working.png", ""));
		column.setToolTip("Atendimento");
		column.setAlignment(HorizontalAlignment.CENTER);
		configs.add(column);
		column = new ColumnConfig("finished", "Finalização", 40);
		column.setHeaderHtml(getImage("staff-finished.png", ""));
		column.setToolTip("Finalização");
		column.setAlignment(HorizontalAlignment.CENTER);
		configs.add(column);
		if (requestOnly == false) {
			column = new ColumnConfig("buttons", "", 100);
			column.setAlignment(HorizontalAlignment.CENTER);
			configs.add(column);
		}
		
		for (ColumnConfig cc : configs) {
			cc.setRenderer(renderer);
			cc.setSortable(false);
			cc.setMenuDisabled(true);
		}

		store = new ListStore<BaseModel>(loader);
		ColumnModel cm = new ColumnModel(configs);
		grid = new Grid<BaseModel>(store, cm);
		grid.disableTextSelection(false);
		grid.setView(new PreventScrollingGridView());
		grid.getView().setEmptyText("Não há dados a exibir");
		grid.getView().setAutoFill(true);
		grid.setBorders(true);
		grid.setStripeRows(true);
		grid.setColumnLines(true);
		grid.setAutoExpandMax(1920);
		grid.setAutoExpandColumn("team");		
		grid.addStyleName("event-grid");
		grid.setContextMenu(new Menu());
		final ContentPanel cp = new ContentPanel();			
		cp.setBodyBorder(true);
		cp.setFrame(true);
		cp.setHeadingText("Transportes");
		cp.setLayout(new FitLayout());
		cp.add(grid);
		cp.getHeader().addTool( new ToolButton("x-tool-close", new SelectionListener<IconButtonEvent>() {  
			@Override  
			public void componentSelected(IconButtonEvent ce) {
				History.newItem("");
			}  
		}));
		cp.setHeaderVisible(false);

		grid.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);

		grid.getView().setViewConfig(new GridViewConfig() {
			@Override
			public String getRowStyle(ModelData model, int rowIndex, ListStore<ModelData> ds) {
				boolean pending = model.get("t1_event_source") == null;
				if (pending) return "transport-pending";
				
				boolean acceptAlarm = (boolean) model.get("rrt_event.accept_alarm");
				boolean startAlarm = (boolean) model.get("rrt_event.start_alarm");
				boolean finishAlarm = (boolean) model.get("rrt_event.finish_alarm");
				if (finishAlarm) {
					return "transport-finish-alarm";
				} else if (startAlarm) {
					return "transport-start-alarm";
				} else if (acceptAlarm) {
					return "transport-accept-alarm";
				} else {
					return "";
				}								
			}
		});
		
		Multitone.svc.getConfig(Arrays.asList("transport.allowFinish","transport.requireHisId"), new AsyncCallback<Map<String,String>>() {			
			@Override
			public void onSuccess(Map<String, String> result) {
				allowFinish = Boolean.parseBoolean(result.get("transport.allowFinish")) && hasPermission(UserTransportPreferences.FINISH_TRANSPORT);
//				boolean requireHisId = Boolean.parseBoolean(result.get("transport.requireHisId"));				
//				grid.getColumnModel().getColumnById("patient_id").setHidden(!requireHisId);
				
				Multitone.svc.getSetupData(Arrays.asList("staff_members", "cancel_reasons"), new AsyncCallback<Map<String,List<? extends BaseModel>>>() {			
					@SuppressWarnings("unchecked")
					@Override
					public void onSuccess(Map<String, List<? extends BaseModel>> result) {
						cancelReasons = (List<KeyValueModel>) result.get("cancel_reasons");
						storeLogins.add((List<KeyValueModel>) result.get("staff_members"));
						cp.layout();
						loader.load();		
					}

					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Eventos: dados de configuração", caught);
					}
				});		
			}
			
			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Eventos: dados de configuração", caught);
			}
		});

		addListener(Events.Render, new Listener<ComponentEvent>() {
			@Override
			public void handleEvent(ComponentEvent be) {
				grid.getView().setForceFit(false);
			}			
		});

		addListener(Events.Detach, new Listener<ComponentEvent>() {
			@Override
			public void handleEvent(ComponentEvent be) {
				tmrTimer.cancel();
				tmrTimer = null;
			}			
		});

		initComponent(cp);
	}

	private boolean hasPermission(UserTransportPreferences key) {
		if (Multitone.user.getUserRights() == UserRights.ADMIN) return true;
		String value = Multitone.user.getPreferences().getProperty(Preferences.TRANSPORT_PERMISSIONS, key.name().toLowerCase());
		return value == null || "true".equals(value);
	}

	private String getBullet(int count, int max) {
		String text = "";
		String bullet = "";

		if (count == 0) {
			text = "Sem resposta (" + count + "/" + max + ")";
			bullet = "bullet-rejected.png";
		} else if (count < max) {
			text = "Resposta parcial (" + count + "/" + max + ")";
			bullet = "bullet-unknown.png";
		} else {
			text = "Resposta completa (" + count + "/" + max + ")";
			bullet = "bullet-finished.png";
		}		
		return getImage(bullet, text);
	}

	private String getImage(String file, String text) {
		String imgClass = "grid-monitor" + (file.equals("delete.png") ? " img-button" : "");
		StringBuffer img = new StringBuffer();
		img.append("<span class=\"vcenter-helper\"></span>")
		.append("<img class=\"" + imgClass + "\" src=\"")
		.append(GWT.getHostPageBaseURL())
		.append(file)
		.append("\" alt=\"")
		.append(text)
		.append("\" title=\"")
		.append(text)
		.append("\" />");

		return img.toString();
	}

	public void showTransportDetails(int id) {
		if (dialogDetails != null)
			dialogDetails.hide();
		BaseModel model = store.findModel("id_event", id);
		if (model == null)
			return;
		dialogDetails = new DialogDetails(model);
		dialogDetails.addListener(Events.Hide, new Listener<ComponentEvent>() {
			@Override
			public void handleEvent(ComponentEvent be) {
				dialogDetails = null;
			}
		});
		dialogDetails.show();
	}

	public void cancelTransport(int id) {
		BaseModel model = store.findModel("id_event", id);
		if (model != null) {
			CancelTransportDialog d = new CancelTransportDialog(model, cancelReasons);
			d.show();
		}
	}

	public void finishTransport(final int id) {
		BaseModel model = store.findModel("id_event", id);
		if (model == null) return;
		MessageBox.confirm("Finalizar transporte", 
				"Atendimento: " + model.get("patient_id") + "<br>Paciente: " + model.get("patient_name"),
				new Listener<MessageBoxEvent>() {
			@Override
			public void handleEvent(MessageBoxEvent be) {
				if (be.getDialog().getButtonById(Dialog.YES) != be.getButtonClicked()) {
					return;
				}

				Multitone.svc.cancelTransport(id, null, null, new AsyncCallback<Void>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Falha ao finalizar transporte", caught);
					}

					@Override
					public void onSuccess(Void arg0) {
					}
				});
			}					
		});
	}

	public void modifyTransport(final int id, boolean reconfigure) {		
		BaseModel model = store.findModel("id_event", id);
		if (model == null) return;
		TransportRequest tr = new TransportRequest();
		tr.setBedId0((Integer) model.get("bed0_id"));
		tr.setBedId1((Integer) model.get("bed1_id"));
		tr.setPatientBirthDate((String) model.get("patient_birthdate"));
		tr.setPatientId((String) model.get("patient_id"));
		tr.setPatientName((String) model.get("patient_name"));
		tr.setPatientSocialName((String) model.get("patient_social_name"));
		tr.setRemark((String) model.get("remark"));
		tr.setRequesterName((String) model.get("requester_name"));
		tr.setTransportReasonId((Integer) model.get("reason_id"));
		tr.setTransportTypeId((Integer) model.get("type_id"));
		tr.setPriority((int) model.get("priority"));
		tr.setPrecaution((String) model.get("precaution"));
		tr.setSurgeryId((Integer) model.get("id_surgery"));
		if (model.get("num_agents") != null) tr.setNumTransporters((int) model.get("num_agents"));
		
		final TransportDialog d = new TransportDialog(id, null, tr, reconfigure);
		d.addListener(Events.Hide, new Listener<ComponentEvent>() {
			@Override
			public void handleEvent(ComponentEvent be) {
				if (d.getTransportRequest() == null) return;						
			}
		});
		d.show();
	}

	public void reconfigureTransport(int id) {
		modifyTransport(id, true);
	}

	public void allocateTransport(int id) {
		modifyTransport(id, false);		
	}
}