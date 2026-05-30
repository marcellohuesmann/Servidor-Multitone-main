package com.sh.multitone.client.events;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.Style.LayoutRegion;
import com.extjs.gxt.ui.client.Style.SelectionMode;
import com.extjs.gxt.ui.client.core.XTemplate;
import com.extjs.gxt.ui.client.data.BaseListLoader;
import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.data.FilterConfig;
import com.extjs.gxt.ui.client.data.ListLoadResult;
import com.extjs.gxt.ui.client.data.ListLoader;
import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.data.RpcProxy;
import com.extjs.gxt.ui.client.data.SortInfo;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.ComponentEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.GridEvent;
import com.extjs.gxt.ui.client.event.IconButtonEvent;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.SelectionChangedEvent;
import com.extjs.gxt.ui.client.event.SelectionChangedListener;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.event.TabPanelEvent;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.util.Margins;
import com.extjs.gxt.ui.client.util.Util;
import com.extjs.gxt.ui.client.widget.Composite;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.Label;
import com.extjs.gxt.ui.client.widget.LayoutContainer;
import com.extjs.gxt.ui.client.widget.TabPanel;
import com.extjs.gxt.ui.client.widget.button.ToggleButton;
import com.extjs.gxt.ui.client.widget.button.ToolButton;
import com.extjs.gxt.ui.client.widget.grid.ColumnConfig;
import com.extjs.gxt.ui.client.widget.grid.ColumnData;
import com.extjs.gxt.ui.client.widget.grid.ColumnModel;
import com.extjs.gxt.ui.client.widget.grid.Grid;
import com.extjs.gxt.ui.client.widget.grid.GridCellRenderer;
import com.extjs.gxt.ui.client.widget.grid.GridViewConfig;
import com.extjs.gxt.ui.client.widget.grid.filters.BooleanFilter;
import com.extjs.gxt.ui.client.widget.grid.filters.Filter;
import com.extjs.gxt.ui.client.widget.grid.filters.GridFilters;
import com.extjs.gxt.ui.client.widget.grid.filters.ListFilter;
import com.extjs.gxt.ui.client.widget.grid.filters.NumericFilter;
import com.extjs.gxt.ui.client.widget.grid.filters.StringFilter;
import com.extjs.gxt.ui.client.widget.layout.BorderLayout;
import com.extjs.gxt.ui.client.widget.layout.BorderLayoutData;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.extjs.gxt.ui.client.widget.toolbar.SeparatorToolItem;
import com.extjs.gxt.ui.client.widget.toolbar.ToolBar;
import com.google.gwt.core.client.GWT;
import com.google.gwt.user.client.History;
import com.google.gwt.user.client.Timer;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.DateFilterEx;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.PreventScrollingGridView;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.GridColumns;
import com.sh.multitone.shared.GridSettings;
import com.sh.multitone.shared.KeyValueModel;
import com.sh.multitone.shared.Preferences;
import com.sh.multitone.shared.User.UserRights;
import com.sh.multitone.shared.task.HandsetTaskAction.MemberStatus;

public class EventMonitorGrid extends Composite {
	private static final int REFRESH_TIMEOUT = 1000;
	private final String GS_NAME = "EVENT_MONITOR_GRID";
	
	public interface FilterNotification {
		public void filter(List<Integer> filters);
	}
	private class FilterBar extends ToolBar {
		private List<Integer> filters = new ArrayList<Integer>();
		private List<ToggleButton> buttons = new ArrayList<ToggleButton>();
		private FilterNotification listener;
		public FilterBar(FilterNotification listener) {
			super();
			this.listener = listener;
			add(new Label("&nbsp;"));
			setAlignment(HorizontalAlignment.CENTER);
		}

		public void setFilters(final List<KeyValueModel> categories) {
			for (final KeyValueModel kv : categories) {
				final ToggleButton tb = new ToggleButton(kv.getValue());
				tb.addSelectionListener(new SelectionListener<ButtonEvent>() {					
					@Override
					public void componentSelected(ButtonEvent ce) {
						if (tb.isPressed()) {
							if (!filters.contains(kv.getKey())) filters.add(kv.getKey());
						} else {
							filters.remove(kv.getKey());
						}
						listener.filter(filters);

						ToggleButton pressed = null;
						int count = 0;
						for (ToggleButton b : buttons) {
							b.setAllowDepress(true);
							if (b.isPressed()) {
								pressed = b;
								count++;
							}
						}
						if (count == 1) {
							for (ToggleButton b : buttons) {
								b.setAllowDepress(false);
							}
							pressed.setAllowDepress(false);
						}							
					}
				});
				tb.toggle(true);
				if (categories.size() == 1) {
					tb.setAllowDepress(false);
				}
				add(tb);
				buttons.add(tb);
				if (categories.indexOf(kv) < categories.size() - 1) {
					SeparatorToolItem sti = new SeparatorToolItem();
					add(sti);
				}
				filters.add(kv.getKey());
			}
			if (bar != null) {
				bar.filterCategories(filters);
			}						
			add(new Label("&nbsp;"));
			layout();
		}
		public List<Integer> getFilters() {return filters;}
	}

	private class DialogDetails extends Dialog {
		private XTemplate tpl;  
		private int id;
		private String taskName;
		public DialogDetails(BaseModel model, String taskName) {
			this.id = (Integer) model.get("id_event");
			this.taskName = taskName;
			setHeadingHtml(model.get("event_type.event_type") + " ⇨ " + taskName +  
					"<br>" + model.get("location"));
			setButtons("");
			setAutoWidth(true);
			setAutoHeight(true);
			tpl = XTemplate.create(getTemplate("\'" + taskName + "\'"));
			update(model);
		}

		public void update(BaseModel model) {
			removeAll();
			addText(tpl.applyTemplate(Util.getJsObject(model, 6))); 
			layout();	
		}			

		public int getIdEvent() {
			return id;
		}

		public boolean matches(int id, String taskName) {
			return this.id == id && this.taskName.equals(taskName);
		}		

		private native String getTemplate(String name) /*-{ 
	    return [
		    '<tpl for="bed">',
			'<div class="monitem event" style="border-color: {parent.event_type.background}">',
			    '<div class="montitle" style="background: {parent.event_type.background}">',
				    '<span style="color:{parent.event_type.color}">Início:</span>',
				    '<span class="right" style="color:{parent.event_type.color}">{parent.event_date}</span>',    
			    '</div>',
			    '<div class="moninner">',
				    '<table>',
					    '<tpl for="parent.handset_tasks">',
					    '<tpl if="name==' + name + '">',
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
					    '</tpl>',
				    '</table>',
			    '</div>',
			    '<div class="montitle" style="background: {parent.event_type.background}">',
			    	'<tpl if="parent.tap_active">',
				    	'<span class="tap" style="color:{parent.event_type.color}">★</span>',
			    	'</tpl>',
				    '<span style="color:{parent.event_type.color}">Tempo:</span>',
				    '<span class="right" style="color:{parent.event_type.color}">{parent.elapsed_t2}</span>',    
			    '</div>',
		    '</div>', 		
	    '</tpl>',
	    '<div class="x-clear"></div>'].join(""); 
	  }-*/;
	}

	private ListLoader<ListLoadResult<BaseModel>> loader;
	private Timer tmrTimer = null;
	private EventToolBar bar;
	private FilterBar filterBar;
	private DialogDetails dialogDetails;
	private ListStore<BaseModel> store;
	private List<KeyValueModel> cancelReasons;
	private List<KeyValueModel> categories;
	private EventLogGridTab log;
	private EventGraphTab graph;
	private TabPanel rightTabs;
	private SortInfo sortInfo;
	
	public EventMonitorGrid(final boolean showBottomPanel, final boolean showAlarms) {				
		tmrTimer = new Timer() {							
			@Override
			public void run() {
				loader.load();
			}
		};

		RpcProxy<List<BaseModel>> proxy = new RpcProxy<List<BaseModel>>() {  
			@Override
			protected void load(Object loadConfig, final AsyncCallback<List<BaseModel>> callback) {
				Multitone.svc.getEventList(new AsyncCallback<List<BaseModel>>() {

					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Falha ao obter eventos", caught);
						callback.onFailure(caught);
					}

					@Override
					public void onSuccess(List<BaseModel> result) {
						boolean hideDialog = true;

						Iterator<BaseModel> it = result.iterator();
						while (it.hasNext()) {
							BaseModel model = it.next();
							if (!Multitone.user.getIdLocations().isEmpty() && !Multitone.user.getIdLocations().contains((Integer) model.get("bed.id_bed"))) {
								it.remove();
							} else if (!filterBar.getFilters().contains((Integer) model.get("event_type.id_event_category"))) {
								it.remove();
							} else if (!Multitone.user.getIdEventTypes().isEmpty() && !Multitone.user.getIdEventTypes().contains((Integer) model.get("event_type.id_event_type"))) {
								it.remove();
							} else if (Multitone.user.getUserRights() == UserRights.ANALISTA && !model.get("t0_event_data").equals(Multitone.user.getLogin())) {
								it.remove();
							}							
						}
						for (BaseModel model : result) {														
							String teamNames = "";
							String acceptedBullets = "";
							String startedBullets = "";
							String finishedBullets = "";							

							List<ModelData> tasks = model.get("handset_tasks");
							if (tasks != null) {
								for (ModelData task : tasks) {
									if (dialogDetails != null && dialogDetails.matches((Integer) model.get("id_event"), (String) task.get("name"))) {
										hideDialog = false;
										dialogDetails.update(model);
									}
									
									boolean isLast = tasks.indexOf(task) == tasks.size() - 1; 
									String newLine = isLast ? "" : "<br>";
									List<ModelData> members = task.get("members");

									String a = "<a href=\"#\" onclick=\"showEventDetails(" + model.get("id_event") + ",'" + task.get("name")+ "'); return false;\">" + task.get("name") + " (" + members.size() + ")" + "</a>";
									teamNames += a + newLine;

									if (members != null) {
										int accepted = 0;
										int started = 0;
										int finished = 0;
										for (ModelData member : members) {
											MemberStatus s = MemberStatus.valueOf(member.get("state").toString().toUpperCase());
											switch (s) {
											case CONFIRMED:
												accepted++;
												break;
											case STARTED:
												accepted++;
												started++;										
												break;
											case FINISHED:
												accepted++;
												started++;
												finished++;
												break;
											case REJECTED:
												break;
											default:
												break;									
											}
										}
										acceptedBullets += getBullet(accepted, (Integer) task.get("min_members")) + newLine;
										startedBullets += getBullet(started, (Integer) task.get("min_members")) + newLine;
										finishedBullets += getBullet(finished, (Integer) task.get("min_finish")) + newLine;									
									}							
								}
							}

							model.set("team", teamNames);
							model.set("accepted", acceptedBullets);
							model.set("started", startedBullets);
							model.set("finished", finishedBullets);
						}
//						ListStore<BaseModel> sortStore = new ListStore<BaseModel>();
//						sortStore.add(result);
//						sortStore.sort("bed", SortDir.ASC);

						if (dialogDetails != null && hideDialog) {
							dialogDetails.hide();
						}

						callback.onSuccess(result);
						if (sortInfo != null) {
							store.sort(sortInfo.getSortField(), sortInfo.getSortDir());
						}

//						callback.onSuccess(sortStore.getModels());
						if (tmrTimer != null) tmrTimer.schedule(REFRESH_TIMEOUT);
					}

				});  
			}  
		};  

		loader = new BaseListLoader<ListLoadResult<BaseModel>>(proxy);
		loader.setRemoteSort(false);
//		loader.setSortDir(SortDir.ASC);
//		loader.setSortField("bed");

		GridCellRenderer<BaseModel> renderer = new GridCellRenderer<BaseModel>() {
			@Override
			public Object render(BaseModel model, String property,
					ColumnData config, int rowIndex, int colIndex,
					ListStore<BaseModel> store, Grid<BaseModel> grid) {
				if (showAlarms) {
					config.style += "vertical-align:middle;";					
				} else {
					config.style += "background-color:" + model.get("event_type.background") + 
							";color:" + model.get("event_type.color") + ";";
				}
				if (property.equals("event")) {
					return model.get("event_type.event_type");
//					return (Integer) model.get("members_count") > 0 ?
//							"<a style='background-color:" + model.get("event_type.background") + ";color:" + model.get("event_type.color") + "' href=\"#\" onclick=\"showEventDetails(" + model.get("id_event") + "); return false;\">" + model.get("event_type.event_type") + "</a>" :
//								model.get("event_type.event_type");
//					return (Integer) model.get("members_count") > 0 ?
//							"<a href=\"#\" onclick=\"showEventDetails(" + model.get("id_event") + "); return false;\">" + model.get("event_type.event_type") + "</a>" :
//								model.get("event_type.event_type");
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
					return model.get("location");
				} else if (property.equals("tap_active")) {
					return ((Boolean) model.get(property)) ? getImage("rauland-active.png", "") : "";
				} else if (property.equals("delete")) {
					return "<a href=\"#\" onclick=\"cancelEvent(" + model.get("id_event") + "); return false;\">" + getImage("delete.png", "Cancelar evento")+ "</a>";
//				} else if ((Integer) model.get("members_count") > 0) {
//					if (property.equals("team")) {
//						return model.get("team") + "/" + model.get("members_count");
//					} else if (property.equals("accepted")) {
//						return getBullet((Integer) model.get("accepted"), (Integer) model.get("rrt_event.min_members"));
//					} else if (property.equals("started")) {
//						return getBullet((Integer) model.get("started"), (Integer) model.get("rrt_event.min_members"));
//					} else if (property.equals("finished")) {
//						return getBullet((Integer) model.get("finished"), (Integer) model.get("rrt_event.min_members"));
//					} 
				}
				return null;					
			}
		};

		List<ColumnConfig> configs = new ArrayList<ColumnConfig>();
		ColumnConfig column = new ColumnConfig("event", "Evento", 150);
		configs.add(column);
		if (Multitone.session.isMv()) {
			column = new ColumnConfig("id_mv", "Nº atend.", 80);
			column.setHidden(true);
			configs.add(column);
			column = new ColumnConfig("mv_status", "Estado", 80);
			column.setAlignment(HorizontalAlignment.CENTER);
			column.setHidden(true);
			configs.add(column);
			column = new ColumnConfig("operations", "Operações", 150);
			column.setHidden(true);
			configs.add(column);
		}
		column = new ColumnConfig("event_date", "Data", 150);
		column.setAlignment(HorizontalAlignment.CENTER);
		configs.add(column);
		column = new ColumnConfig("elapsed_t0", "TT", 80);
		column.setToolTip("Tempo total");
		column.setAlignment(HorizontalAlignment.CENTER);
		configs.add(column);
		column = new ColumnConfig("elapsed_t1", "TA", 80);
		column.setToolTip("Tempo de aceite");
		column.setAlignment(HorizontalAlignment.CENTER);
		configs.add(column);
		column = new ColumnConfig("elapsed_t2", "TI", 80);
		column.setToolTip("Tempo de início");
		column.setAlignment(HorizontalAlignment.CENTER);
		configs.add(column);		
		column = new ColumnConfig("elapsed_t3", "TE", 80);
		column.setToolTip("Tempo de execução");
		column.setAlignment(HorizontalAlignment.CENTER);
		configs.add(column);		

		column = new ColumnConfig("t0_event_source", "Origem", 100);
		column.setRenderer(renderer);
		column.setAlignment(HorizontalAlignment.CENTER);
		configs.add(column);
		column = new ColumnConfig("bed", "Leito", 200);
		column.setAlignment(HorizontalAlignment.CENTER);
		configs.add(column);
		if (Multitone.session.isRauland()) {
			column = new ColumnConfig("tap_active", "Chamada Rauland ativa", 50);
			column.setHeaderHtml(getImage("rauland-code.png", ""));
			column.setToolTip("Chamada Rauland ativa");
			column.setAlignment(HorizontalAlignment.CENTER);
			configs.add(column);
		}
		if (Multitone.session.hasHandset()) {
			column = new ColumnConfig("team", "Equipe", 150);
			column.setHeaderHtml(getImage("staff.png", ""));
			column.setToolTip("Equipe");
			column.setAlignment(HorizontalAlignment.CENTER);
			configs.add(column);
			column = new ColumnConfig("accepted", "Aceite", 50);
			column.setHeaderHtml(getImage("staff-accept.png", ""));
			column.setToolTip("Aceite");
			column.setAlignment(HorizontalAlignment.CENTER);
			configs.add(column);
			column = new ColumnConfig("started", "Atendimento", 50);
			column.setHeaderHtml(getImage("staff-working.png", ""));
			column.setToolTip("Atendimento");
			column.setAlignment(HorizontalAlignment.CENTER);
			configs.add(column);
			column = new ColumnConfig("finished", "Finalização", 50);
			column.setHeaderHtml(getImage("staff-finished.png", ""));
			column.setToolTip("Finalização");
			column.setAlignment(HorizontalAlignment.CENTER);
			configs.add(column);
		}
		if (!Multitone.user.getUserRights().equals(UserRights.AUXILIAR)) {
			column = new ColumnConfig("delete", "", 40);
			column.setAlignment(HorizontalAlignment.CENTER);
			configs.add(column);
		}
		for (ColumnConfig cc : configs) {
			cc.setRenderer(renderer);
//			cc.setSortable(false);
//			cc.setMenuDisabled(true);
		}
		store = new ListStore<BaseModel>(loader);
		ColumnModel cm = new ColumnModel(configs);
		final Grid<BaseModel> grid = new Grid<BaseModel>(store, cm);
		grid.setView(new PreventScrollingGridView());
		grid.disableTextSelection(false);
		grid.getView().setEmptyText("Não há dados a exibir");
		grid.getView().setForceFit(true);
		grid.setBorders(true);
		grid.setStripeRows(true);
		grid.setColumnLines(true);
		grid.setAutoExpandMax(1920);
		grid.setAutoExpandColumn("event");		
		grid.addStyleName("event-grid");
		grid.setColumnReordering(true);
		grid.addListener(Events.SortChange, new Listener<GridEvent<ModelData>>() {
			@Override
			public void handleEvent(GridEvent<ModelData> be) {
				sortInfo = be.getSortInfo();
				if (be.getSortInfo() == null) {
					GWT.log("null sortinfo");
				} else {
					GWT.log(be.getSortInfo().getSortField() + " " + be.getSortInfo().getSortDir());	
				}				
			}			
		});
		final ContentPanel cp = new ContentPanel();			
		cp.setBodyBorder(true);
		cp.setFrame(true);
		cp.setHeadingText("Eventos");
		cp.setLayout(new FitLayout());
		cp.add(grid);
		cp.getHeader().addTool( new ToolButton("x-tool-save", new SelectionListener<IconButtonEvent>() {  
			@Override  
			public void componentSelected(final IconButtonEvent ce) {
				GridSettings gs = Multitone.user.getPreferences().getGridSettings(GS_NAME, Preferences.DEFAULT_PRESET); 
				gs.getColumns().clear();
				ColumnModel cm = grid.getColumnModel();
				for (int i = 0; i < cm.getColumnCount(); i++) {
					ColumnConfig c = cm.getColumn(i);
					GridColumns gc = new GridColumns();
					gc.setId(c.getDataIndex());
					gc.setHidden(c.isHidden());
					gc.setIndex(i);
					gs.getColumns().add(gc);
				}				
				if (sortInfo != null) {
					gs.getSortInfo().setSortDir(sortInfo.getSortDir());
					gs.getSortInfo().setSortField(sortInfo.getSortField());
				} else {
					gs.getSortInfo().setSortField(null);
				}
//				if (filters != null) gs.setFilterConfigs(filters.buildQuery(filters.getFilterData()));
				ce.getIconButton().setEnabled(false);
				Multitone.svc.updatePreferences(Multitone.user.getPreferences(), new AsyncCallback<Void>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Falha ao salvar preferências do usuário", caught);
						ce.getIconButton().setEnabled(true);
					}
					@Override
					public void onSuccess(Void result) {
						ce.getIconButton().setEnabled(true);
					}
				});
			}  
		}));
		cp.getHeader().addTool( new ToolButton("x-tool-close", new SelectionListener<IconButtonEvent>() {  
			@Override  
			public void componentSelected(IconButtonEvent ce) {
				History.newItem("");
			}  
		}));


		if (Multitone.user.getUserRights() == UserRights.ADMIN 
				|| Multitone.user.getUserRights() == UserRights.SUPERVISOR
				|| Multitone.user.getUserRights() == UserRights.ANALISTA
				|| Multitone.user.getUserRights() == UserRights.GESTOR) {
			bar = new EventToolBar();
			cp.setTopComponent(bar);
		}
		
		filterBar = new FilterBar(new FilterNotification() {			
			@Override
			public void filter(List<Integer> filters) {
				store.removeAll();
				if (dialogDetails != null) {
					dialogDetails.hide();
				}
				if (bar != null) {
					bar.filterCategories(filters);
				}				
				if (log != null) log.filterCategories(filters);
				if (graph != null) graph.setEventTypeFilters(filters.isEmpty() ? "" : filters.toString().replaceAll("\\[|\\]", ""));
			}
		}); 
		cp.setBottomComponent(filterBar);

		grid.getSelectionModel().addSelectionChangedListener(new SelectionChangedListener<BaseModel>() {			
			@Override
			public void selectionChanged(SelectionChangedEvent<BaseModel> se) {
				if (bar == null) {
					return;
				}
				ModelData m = se.getSelectedItem();
				if (m == null) {
					return;
				}
				int eventTypeId = (Integer) m.get("event_type.id_event_type");
				int bedId = m.get("bed.id_bed");
				bar.setSelection(bedId, eventTypeId);
			}
		});

		grid.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);	

		grid.getView().setViewConfig(new GridViewConfig() {
			@Override
			public String getRowStyle(ModelData model, int rowIndex, ListStore<ModelData> ds) {
				if (!showAlarms || null == model.get("rrt_event")) return "";
				boolean acceptAlarm = (boolean) model.get("rrt_event.accept_alarm");
				boolean finishAlarm = (boolean) model.get("rrt_event.finish_alarm");
				if (finishAlarm) {
					return "event-finish-alarm";	
				} else if (acceptAlarm) {
					return "event-accept-alarm";
				} else {
					return "";
				}				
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
				if (dialogDetails != null)  dialogDetails.hide();				
				tmrTimer.cancel();
				tmrTimer = null;							
			}			
		});

		BorderLayoutData center = new BorderLayoutData(LayoutRegion.CENTER);
		center.setSize(0.7f);
		center.setMaxSize(2000);
		center.setSplit(true);

		LayoutContainer container = new LayoutContainer(new BorderLayout());
		container.setLayout(new BorderLayout());		
		container.add(cp, center);
		

		if (showBottomPanel) {
			log = new EventLogGridTab();
			graph = new EventGraphTab();

			LayoutContainer bottomContainer = new LayoutContainer(new BorderLayout());

			if (Multitone.session.hasHandset()) {
				BorderLayoutData left = new BorderLayoutData(LayoutRegion.WEST);
				left.setSize(600);
				left.setMaxSize(2000);
				left.setSplit(true);
				
				final AgentsGrid agents = new AgentsGrid();
				
				bottomContainer.add(agents, left);
			}
			
			rightTabs = new TabPanel();
			rightTabs.setLayoutData(new FitLayout());
			
			rightTabs.add(graph);
			rightTabs.add(log);
			
			BorderLayoutData right = new BorderLayoutData(LayoutRegion.CENTER);
			right.setSize(Multitone.session.hasHandset() ? 0.5f : 1f);
			bottomContainer.add(rightTabs, right);
			
			BorderLayoutData bottom = new BorderLayoutData(LayoutRegion.SOUTH);
			bottom.setMinSize(30);
			bottom.setSplit(true);
			bottom.setMargins(new Margins(5, 0, 0, 0));

			container.add(bottomContainer, bottom);		
		}	
		
		initComponent(container);				
		
		Multitone.svc.getSetupData(Arrays.asList("cancel_reasons","event_categories"), new AsyncCallback<Map<String,List<? extends BaseModel>>>() {			

			@SuppressWarnings("unchecked")
			@Override
			public void onSuccess(Map<String, List<? extends BaseModel>> result) {
				applyDefaultPreset(grid, new GridFilters());
				cancelReasons = (List<KeyValueModel>) result.get("cancel_reasons");
				categories = (List<KeyValueModel>) result.get("event_categories");
				filterBar.setFilters(categories);
				filterBar.setVisible(categories.size() > 1);
				if (rightTabs != null) {
					log.filterCategories(filterBar.getFilters());
					graph.setEventTypeFilters(filterBar.getFilters().isEmpty() ? "" : filterBar.getFilters().toString().replaceAll("\\[|\\]", ""));
					rightTabs.addListener(Events.BeforeSelect, new Listener<TabPanelEvent>() {
						@Override
						public void handleEvent(TabPanelEvent be) {
							if (be.getContainer().getSelectedItem() != null) {
								if (be.getContainer().getSelectedItem() instanceof EventLogGridTab) {
									((EventLogGridTab) be.getContainer().getSelectedItem()).setPaused(true);
								} else {
									((EventGraphTab) be.getContainer().getSelectedItem()).setPaused(true);
								}
							}
							if (be.getItem() != null) {
								be.getItem().layout();
								if (be.getItem() instanceof EventLogGridTab) {
									((EventLogGridTab) be.getItem()).setPaused(false);
								} else {
									((EventGraphTab) be.getItem()).setPaused(false);
								}
							}
						}			
					});
					
					rightTabs.setSelection(rightTabs.getItem(0));
				}
								
				cp.layout();
				loader.load();
			}

			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Eventos: dados de configuração", caught);
			}
		});		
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
		img
//		.append("<span class=\"vcenter-helper\"></span>")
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

	private void applyDefaultPreset(Grid<BaseModel> grid, GridFilters filters) {
		if (filters == null) return;
		
		GridSettings gs = Multitone.user.getPreferences().getGridSettings(GS_NAME, Preferences.DEFAULT_PRESET);
		if (gs == null) return;
		
		ColumnModel cm = grid.getColumnModel();
		for (GridColumns c : gs.getColumns()) {
			ColumnConfig cc = cm.getColumnById(c.getId());
			if (cc == null) continue;
			cc.setHidden(c.isHidden());
			int oldIndex = cm.getIndexById(c.getId());
			try {
				if (oldIndex != c.getIndex()) cm.moveColumn(oldIndex, c.getIndex());
			} catch (Exception e) {
				GWT.log("Error trying to move columns from " + oldIndex + " to " + c.getIndex() + ". Total: " + cm.getColumnCount());
			}
		}
		grid.getView().refresh(true);
		
		if (gs.getSortInfo().getSortField() != null) {
			sortInfo = new SortInfo(gs.getSortInfo().getSortField(), gs.getSortInfo().getSortDir());
		}
		
		filters.clearFilters();		
		Map<String, List<FilterConfig>> map = gs.getFilterConfigsMap();
		for (String field : map.keySet()) {
			Filter filter = filters.getFilter(field);
			if (filter == null) continue;

			if (filter instanceof NumericFilter) {
				filter.setValue(map.get(field));
			} else if (filter instanceof BooleanFilter) {
				filter.setValue(map.get(field).get(0).getValue());
			} else if (filter instanceof StringFilter) {
				filter.setValue(map.get(field).get(0).getValue());
			} else if (filter instanceof DateFilterEx) {
				filter.setValue(map.get(field));
			} else if (filter instanceof ListFilter) {
				if (((ListFilter) filter).getStore().getModels().get(0) instanceof KeyValueModel) {
					filter.setValue(map.get(field));
				} else {
					List<ModelData> models = new ArrayList<ModelData>();
					@SuppressWarnings("unchecked")
					List<String> values = (List<String>) map.get(field).get(0).getValue();
					for (String v : values) {
						ModelData m = ((ListFilter) filter).getStore().findModel("value", v);
						if (m != null) models.add(m);
						if (m != null) GWT.log(m.getProperties().toString());
						models.add(m);
					}
					filter.setValue(models)	;
				}
			}
		}
	}				
	
	public void showEventDetails(int id, String taskName) {
		if (dialogDetails != null) dialogDetails.hide();
		BaseModel model = store.findModel("id_event", id);
		if (model == null) return;
		dialogDetails = new DialogDetails(model, taskName);
		dialogDetails.addListener(Events.Hide, new Listener<ComponentEvent>() {
			@Override
			public void handleEvent(ComponentEvent be) {
				dialogDetails = null;
			}
		});
		dialogDetails.show();
	}

	public void cancelEvent(int id) {
		BaseModel model = store.findModel("id_event", id);
		if (model != null) {
			CancelEventDialog d = new CancelEventDialog(model, cancelReasons);
			d.show();
		}
	}

}