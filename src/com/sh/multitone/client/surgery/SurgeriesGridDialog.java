package com.sh.multitone.client.surgery;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.Style.SelectionMode;
import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.GridEvent;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.SelectionChangedEvent;
import com.extjs.gxt.ui.client.event.SelectionChangedListener;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.Info;
import com.extjs.gxt.ui.client.widget.InfoConfig;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.grid.ColumnConfig;
import com.extjs.gxt.ui.client.widget.grid.ColumnData;
import com.extjs.gxt.ui.client.widget.grid.ColumnModel;
import com.extjs.gxt.ui.client.widget.grid.Grid;
import com.extjs.gxt.ui.client.widget.grid.GridCellRenderer;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.google.gwt.core.client.GWT;
import com.google.gwt.i18n.client.DateTimeFormat;
import com.google.gwt.user.client.Window;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.DateInterval;
import com.sh.multitone.shared.Surgery;
import com.sh.multitone.shared.Surgery.SurgeryStates;
import com.sh.multitone.shared.SurgeryConfig;
import com.sh.multitone.shared.SurgeryMap;
import com.sh.multitone.shared.SurgeryMap.SurgeryMapStates;
import com.sh.multitone.shared.SurgeryStep.SurgerySteps;

public class SurgeriesGridDialog extends Dialog {
	
	private static final DateTimeFormat DTF_IN = DateTimeFormat.getFormat("yyyy-MM-dd'T'HH:mm:ss");
	private static final DateTimeFormat DTF_OUT = DateTimeFormat.getFormat("dd/MM/yyyy HH:mm:ss");
	
	private Surgery selected;
	
	public SurgeriesGridDialog(final SurgeryMap map, final SurgeryConfig sc, final boolean operation) {		
		final GridCellRenderer<ModelData> renderer = new GridCellRenderer<ModelData>() {
			@Override
			public Object render(ModelData model, String property, ColumnData config, int rowIndex, int colIndex, ListStore<ModelData> store, Grid<ModelData> grid) { 
				if (property.equals("date") || property.equals("schedule") || property.equals("patient")) {
					if (model.get(property) == null) return "";
					return DTF_OUT.format(DTF_IN.parse(model.get(property).toString()));
				} else if (property.equals("duration")) {
					long duration = (long) model.get("duration") / 1000;
					return Tools.formatElapsedTime(duration);
				} else if (property.equals("state")) {
					SurgeryStates state = (SurgeryStates) model.get("state");
					return state.desc;
				} else if (property.equals("pc_delta")) {
					Long pcDelta = (Long) model.get(property);
					if (pcDelta == null) return "N/A";
					String value = (pcDelta < 0 ? "-" : "") + Tools.formatElapsedTime(Math.abs(pcDelta/1000));
					if (pcDelta/1000 > sc.getSpMaxDelay()) {
						return "<span style=\"color: red;\">" + value + "</span>";
					} else {
						return value;
					}
				} else {
					return null;
				}  
			}
		}; 
		final List<ColumnConfig> columns = new ArrayList<ColumnConfig>();
		ColumnConfig config;
		columns.add(new ColumnConfig("mv", "Aviso", 50));
		columns.add(new ColumnConfig("room", "Sala", 50));
		columns.add(config = new ColumnConfig("date", "Data", 120));
		config.setRenderer(renderer);
		columns.add(config = new ColumnConfig("schedule", "Agendamento", 120));
		config.setRenderer(renderer);
		columns.add(config = new ColumnConfig("patient", "Entrada", 120));
		config.setRenderer(renderer);
		columns.add(config = new ColumnConfig("duration", "Duração", 60));
		config.setRenderer(renderer);
		columns.add(new ColumnConfig("surgeon", "Cirurgião", 300));
		columns.add(new ColumnConfig("surgery", "Cirurgia", 300));	
		columns.add(new ColumnConfig("state", "Estado", 150));		
		config = new ColumnConfig("pc_delta", "PC delta", 80);
		config.setAlignment(HorizontalAlignment.CENTER);
		config.setRenderer(renderer);
		columns.add(config);
		columns.add(new ColumnConfig("remarks", "Observações", 300));
		for (ColumnConfig cc : columns) cc.setRenderer(renderer);
		
		final ListStore<ModelData> store = new ListStore<ModelData>();				
		final ColumnModel cm = new ColumnModel(columns);
		final Grid<ModelData> grid = new Grid<ModelData>(store, cm);
		grid.getView().setEmptyText("Nenhuma cirurgia encontrada");
		grid.setStripeRows(true);
		grid.setAutoExpandColumn("surgery");
		grid.setAutoExpandMax(1920);
		final DateTimeFormat DTF = DateTimeFormat.getFormat("dd/MM/yyyy");
		setHeadingHtml("Cirurgias de " + DTF.format(new Date(map.getMapDate())));
		setModal(true);
		setHeight(Window.getClientHeight()-60);
		setWidth(Window.getClientWidth()-60);
		setLayout(new FitLayout());
		setButtonAlign(HorizontalAlignment.CENTER);
		setButtons("");
		add(grid);
		
		grid.addListener(Events.CellDoubleClick, new Listener<GridEvent<ModelData>>() {
			@Override
			public void handleEvent(GridEvent<ModelData> be) {
				ModelData m = grid.getSelectionModel().getSelectedItem();
				if (m == null) return;
				selected = m.get("s");				
				hide();
			}			
		});
		
		if (operation && !map.isEditing()) {
			final Button restore = new Button("Restaurar cirurgia");
			restore.setEnabled(false);
			restore.addSelectionListener(new SelectionListener<ButtonEvent>() {				
				@Override
				public void componentSelected(ButtonEvent ce) {
					restore.setEnabled(false);
					final ModelData model = grid.getSelectionModel().getSelectedItem();
					int surgeryId = (int) model.get("id");
					Multitone.svc.restoreSurgery(surgeryId, new AsyncCallback<Void>() {
						@Override
						public void onFailure(Throwable caught) {
							restore.setEnabled(true);
							Tools.handleException("Falha ao restaurar cirurgia", caught);
						}

						@Override
						public void onSuccess(Void result) {
							InfoConfig config = new InfoConfig("Cirurgia " + model.get("mv").toString(), 
									"<strong>Cirurgia restaurada com sucesso</strong>");
							config.display = 5000;
							config.height = 50;
							Info.display(config);	
							hide();
						}
					});
				}
			});
			grid.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);
			grid.getSelectionModel().addSelectionChangedListener(new SelectionChangedListener<ModelData>() {				
				@Override
				public void selectionChanged(SelectionChangedEvent<ModelData> se) {
					restore.setEnabled(false);
					ModelData model = grid.getSelectionModel().getSelectedItem();
					if (model == null) return;
					SurgeryStates state = (SurgeryStates) model.get("state");
					if (state != SurgeryStates.TRANSFERRED && state != SurgeryStates.CANCELED) return;
					restore.setEnabled(true);
				}
			});
			addButton(restore);
		}
		
		Multitone.svc.getSurgeries(map.getId(), new AsyncCallback<List<Surgery>>() {			
			@Override
			public void onSuccess(List<Surgery> result) {
				DateTimeFormat DTF_IN = DateTimeFormat.getFormat("yyyy-MM-dd'T'HH:mm:ss");
				
				List<Integer> ot = new ArrayList<Integer>();
				int processed = 0;
				int ok = 0;
				for (Surgery surgery : result) {
					BaseModel model = new BaseModel();
					model.set("s", surgery);
					model.set("id", surgery.getId());
					model.set("mv", surgery.getMvId());
					model.set("room", sc.getRoomLabelById(surgery.getBedId()));
					DateInterval interval = operation ? surgery.getCurrentInterval() : surgery.getSetupInterval();
					model.set("date", interval.getStartDate());
					if (surgery.getStep(SurgerySteps.PATIENT_ARRIVAL).getFinish().isSet()) {
						model.set("patient", surgery.getStep(SurgerySteps.PATIENT_ARRIVAL).getFinish().getDate());
					} else {
						model.set("patient", null);
					}
					model.set("schedule", surgery.getScheduleInterval().getStartDate());
					model.set("duration", DTF_IN.parse(interval.getEndDate()).getTime() - DTF_IN.parse(interval.getStartDate()).getTime());
					model.set("surgeon", surgery.getSurgeon());
					model.set("surgery", surgery.getSurgery());
					model.set("state", surgery.getState());
					model.set("remarks", surgery.getRemarks());
					Long pcDelta = null;
					if (surgery.getOriginalMapId() == 0) {
						if (map.getState() == SurgeryMapStates.EXECUTED) {
							if (surgery.getStep(SurgerySteps.PATIENT_ARRIVAL).getFinish().isSet()) {
								Date d0 = DTF_IN.parse(surgery.getScheduleInterval().getStartDate());
								Date d1 = DTF_IN.parse(surgery.getStep(SurgerySteps.PATIENT_ARRIVAL).getFinish().getDate());
								pcDelta = d1.getTime() - d0.getTime();
							}
						} else if (map.getState() == SurgeryMapStates.RUNNING) {
							if (surgery.getState() == SurgeryStates.EXECUTED) {
								Date d0 = DTF_IN.parse(surgery.getScheduleInterval().getStartDate());
								Date d1 = DTF_IN.parse(surgery.getStep(SurgerySteps.PATIENT_ARRIVAL).getFinish().getDate());
								pcDelta = d1.getTime() - d0.getTime();
							} else {
								surgery = map.getSurgeryFromId(surgery.getId());
								if (surgery != null && surgery.getState() == SurgeryStates.CONFIGURED) {
									Date d0 = DTF_IN.parse(surgery.getScheduleInterval().getStartDate());
									Date d1;
									if (surgery.getStep(SurgerySteps.PATIENT_ARRIVAL).getFinish().isSet()) {
										d1 = DTF_IN.parse(surgery.getStep(SurgerySteps.PATIENT_ARRIVAL).getFinish().getDate());
										pcDelta = d1.getTime() - d0.getTime();
									} else {
										d1 = new Date();
										long startDelay = d1.getTime() - d0.getTime();
										if (startDelay > 0) {
											pcDelta = startDelay;
										}
									}
								}
							}
						}
	//					if (surgery.getMvId() == 311504) {
	//						GWT.log(map.getState().toString());
	//						GWT.log(surgery.getState().toString());
	//						GWT.log(surgery.getSetupInterval().getStartDate());
	//						GWT.log(surgery.getCurrentInterval().getStartDate());
	//						GWT.log("pcd=" + pcDelta);
	//					}						
					}	
					if (pcDelta != null) { 
						processed++;
						if (pcDelta/1000 < sc.getSpMaxDelay()) {
							ot.add(surgery.getMvId());
							ok++;
						}
					}
					model.set("pc_delta", pcDelta);
					store.add(model);
				}	
				GWT.log(ok + "/" + processed);
				Collections.sort(ot);
				GWT.log(ot.toString());
			}
			
			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Falha ao obter cirurgias", caught);
			}
		});
	}

	public Surgery getSelected() { return selected; }
}
