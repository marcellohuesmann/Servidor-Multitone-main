package com.sh.multitone.client.surgery;

import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.extjs.gxt.ui.client.GXT;
import com.extjs.gxt.ui.client.Style.ButtonScale;
import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.Style.Scroll;
import com.extjs.gxt.ui.client.core.XTemplate;
import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.event.BaseEvent;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.ComponentEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.MessageBoxEvent;
import com.extjs.gxt.ui.client.event.SelectionChangedEvent;
import com.extjs.gxt.ui.client.event.SelectionChangedListener;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.event.TabPanelEvent;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.util.IconHelper;
import com.extjs.gxt.ui.client.util.Margins;
import com.extjs.gxt.ui.client.util.Util;
import com.extjs.gxt.ui.client.widget.CheckBoxListView;
import com.extjs.gxt.ui.client.widget.Composite;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.Info;
import com.extjs.gxt.ui.client.widget.InfoConfig;
import com.extjs.gxt.ui.client.widget.Label;
import com.extjs.gxt.ui.client.widget.LayoutContainer;
import com.extjs.gxt.ui.client.widget.MessageBox;
import com.extjs.gxt.ui.client.widget.TabItem;
import com.extjs.gxt.ui.client.widget.TabPanel;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.form.AdapterField;
import com.extjs.gxt.ui.client.widget.form.CheckBox;
import com.extjs.gxt.ui.client.widget.form.ComboBox;
import com.extjs.gxt.ui.client.widget.form.Field;
import com.extjs.gxt.ui.client.widget.form.FieldSet;
import com.extjs.gxt.ui.client.widget.form.FormPanel;
import com.extjs.gxt.ui.client.widget.form.NumberField;
import com.extjs.gxt.ui.client.widget.form.TextArea;
import com.extjs.gxt.ui.client.widget.form.TextField;
import com.extjs.gxt.ui.client.widget.form.Validator;
import com.extjs.gxt.ui.client.widget.layout.CenterLayout;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.extjs.gxt.ui.client.widget.layout.FormData;
import com.extjs.gxt.ui.client.widget.layout.HBoxLayout;
import com.extjs.gxt.ui.client.widget.layout.HBoxLayout.HBoxLayoutAlign;
import com.extjs.gxt.ui.client.widget.layout.HBoxLayoutData;
import com.google.gwt.core.client.Scheduler;
import com.google.gwt.core.client.Scheduler.ScheduledCommand;
import com.google.gwt.core.shared.GWT;
import com.google.gwt.i18n.client.DateTimeFormat;
import com.google.gwt.user.client.Command;
import com.google.gwt.user.client.Timer;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.google.gwt.user.client.ui.AbstractImagePrototype;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.TextFieldMask;
import com.sh.multitone.client.Tools;
import com.sh.multitone.client.centrak.CentrakReaderPanel;
import com.sh.multitone.client.transport.TransportDialog;
import com.sh.multitone.shared.DateInterval;
import com.sh.multitone.shared.EventData;
import com.sh.multitone.shared.EventType.EventSources;
import com.sh.multitone.shared.KeyValueModel;
import com.sh.multitone.shared.Surgery;
import com.sh.multitone.shared.Surgery.SurgeryStates;
import com.sh.multitone.shared.SurgeryConfig;
import com.sh.multitone.shared.SurgeryMap;
import com.sh.multitone.shared.SurgeryMap.SurgeryMapStates;
import com.sh.multitone.shared.SurgeryStep;
import com.sh.multitone.shared.SurgeryStep.SurgerySteps;

public class SurgeryDialog extends Dialog {	
	private static final DateTimeFormat DTF_SOURCE = DateTimeFormat.getFormat("yyyy-MM-dd'T'HH:mm:ss");
	private static final DateTimeFormat DTF_FIELD = DateTimeFormat.getFormat("dd/MM/yyyy HH:mm:ss");
	private static final AbstractImagePrototype ICO_NOW = IconHelper.create("ext-gwt/images/default/tree/drop-yes.gif");
	private static final AbstractImagePrototype ICO_EDIT = IconHelper.create("ext-gwt/images/default/grid/hmenu-unlock.gif");
	private static final AbstractImagePrototype ICO_CANCEL = IconHelper.create("ext-gwt/themes/access/images/panel/tool-close.gif");
	private static final AbstractImagePrototype ICO_APPLY = IconHelper.create("ext-gwt/desktop/images/add.gif");
	private static final AbstractImagePrototype ICO_RESET = IconHelper.create("ext-gwt/desktop/images/delete.gif");	

	private class SurgeryStepField extends Composite {
//		private TextField<String> txtDate = Tools.createTextField(null, null, true, false);
		private TextFieldMask txtDate = new TextFieldMask("99/99/9999 99:99:99");
		private Label milestone = new Label();
		private Button button1 = new Button();
		private Button button2 = new Button();
		private LayoutContainer container;
		private boolean editing;
		private Surgery surgery;
		private SurgerySteps step;
		private AsyncCallback<Surgery> callBack;
		private boolean enabled = true;		
		public SurgeryStepField(final Surgery surgery, final SurgeryStep step, final AsyncCallback<Surgery> callBack) {
			this.callBack = callBack;

			SelectionListener<ButtonEvent> selectionListener = new SelectionListener<ButtonEvent>() {
				@Override
				public void componentSelected(ButtonEvent ce) {
					if (editing) {
						if (button1 == ce.getButton()) {			
							confirmAndUpdate(button1.getTitle(), DTF_SOURCE.format(DTF_FIELD.parse(txtDate.getValue())));
						} else if (button2 == ce.getButton()) {
							update(SurgeryStepField.this.surgery, SurgeryStepField.this.surgery.getStep(SurgeryStepField.this.step));
						}
					} else {
						if (button1 == ce.getButton()) {
							editing = true;
							txtDate.setReadOnly(false);
							String date = SurgeryStepField.this.surgery.getStep(SurgeryStepField.this.step).getFinish().getDate();
							setValue(date);
						} else if (button2 == ce.getButton()) {
							if (txtDate.getValue() == null) {
								confirmAndUpdate(button2.getTitle(), "");
							} else {
								confirmAndUpdate(button2.getTitle(), null);
							}
						}
					}
					updateButtons(txtDate.isValid());
				}				
			};
			button1.addSelectionListener(selectionListener);
			button2.addSelectionListener(selectionListener);
						
			milestone.addStyleName("surgery-dialog-milestone notification");
			milestone.setWidth(80);
			
//			txtDate = Tools.createTextField(null, null, true, false);
			txtDate.setMessageTarget("tooltip");
//			txtDate.setEmptyText("dd/mm/aaaa hh:mm:ss");
			txtDate.setAutoValidate(true);
			txtDate.setValidator(new Validator() {				
				@Override
				public String validate(Field<?> field, String value) {
					String errorMessage = null;
					if (value == null) {
						errorMessage = null;
					} else {
						try {
							DTF_FIELD.parse(value);
							errorMessage = null;
						} catch (Exception e) {
							errorMessage = "Data/hora inválidos";
						}
					}
					updateButtons(errorMessage == null);
					return errorMessage;
				}
			});
			txtDate.setReadOnly(true);

			HBoxLayout layout = new HBoxLayout();
			layout.setHBoxLayoutAlign(HBoxLayoutAlign.MIDDLE);
			container = new LayoutContainer(layout);
			HBoxLayoutData data = new HBoxLayoutData();
			data.setFlex(1);
			container.add(new Label(step.getStep().desc + ":"), data);
			container.add(milestone);
			data = new HBoxLayoutData();
			data.setMargins(new Margins(0,2,0,2));
			container.add(txtDate, data);
			container.add(button1);
			container.add(button2);
			
			updateButtons(true);
			
			setEnabled(step.getMilestone().getExpected().isValid());
						
			addListener(Events.Render, new Listener<BaseEvent>() {
				@Override
				public void handleEvent(BaseEvent be) {
					update(surgery, step);
				}
			});
			
			initComponent(container);
		}
		
		private void update(Surgery surgery, final SurgeryStep step) {
			this.surgery = surgery;
			this.step = step.getStep();

			txtDate.removeStyleName("surgery-step-auto-filled");
			txtDate.setTitle("");
			txtDate.setEmptyText("dd/mm/aaaa hh:mm:ss");
			String html = Tools.getInterval(step.getMilestone().getExpected());
//			html = html.startsWith("?") ? "&nbsp;" : html;
			if (step.getFinish().isSet()) {
				if (step.getFinish().getType() != null) {
					html += "<mark>" + step.getFinish().getType().desc.substring(0,1) + "</mark>";
				} else {
					txtDate.addStyleName("surgery-step-auto-filled");
					txtDate.setTitle("Data definida em etapa posterior");
//					txtDate.setEmptyText(DTF_FIELD.format(DTF_SOURCE.parse(step.getFinish().getDate())));
				}
			}
			setValue(step.getFinish().getDate());
			
			milestone.setHtml(html);
			final String color;
			switch (step.getMilestone().getState()) {
			case ALARM:
				color = config.getCriticalDelayColor();
				break;
			case DELAY:
				color = config.getDelayColor();
				break;
			case IDLE:
				color = "#ffffff";
				break;
			case ON_TIME:
				color = config.getOnTimeColor();
				break;
			default:
				color = "#000000";
				break;			
			}
			if (!milestone.isRendered()) {
				Scheduler.get().scheduleDeferred(new ScheduledCommand() {					
					@Override
					public void execute() {
						milestone.getElement().getStyle().setColor(Tools.getContrastColor(color));
						milestone.getElement().getStyle().setBackgroundColor(color);
					}
				});
			} else {
				milestone.getElement().getStyle().setColor(Tools.getContrastColor(color));
				milestone.getElement().getStyle().setBackgroundColor(color);
			}
						
			txtDate.setReadOnly(true);
			editing = false;
			updateButtons(txtDate.isValid());
			setEnabled(enabled  && step.getMilestone().getExpected().isValid());
			
			container.layout();
		}
		
		private void updateButtons(boolean valid) {
			/*
			editing	date	null	b1		b2
			false	invalid	n/a		ERROR/D	ERROR/D
			false	valid	false	EDIT/E	RESET/E
			false	valid	true	EDIT/E	NOW/E
			true	invalid	n/a		APPLY/D	CANCEL/E
			true	valid	false	APPLY/E	CANCEL/E
			true	valid	true	APPLY/D	CANCEL/E
			 */
			if (editing) {
				button1.setIcon(ICO_APPLY);
				button1.setTitle("Salvar alterações");
				button2.setIcon(ICO_CANCEL);
				button2.setTitle("Cancelar alterações");
				if (valid) {
					if (txtDate.getValue() == null) {
						button1.setEnabled(false);
						button2.setEnabled(true);
					} else {
						button1.setEnabled(true);
						button2.setEnabled(true);
					}
				} else {
					button1.setEnabled(false);
					button2.setEnabled(true);
				}
			} else {
				if (valid) {
					if (txtDate.getValue() == null) {
						button1.setIcon(ICO_EDIT);
						button1.setTitle("Alterar data/hora");
						button2.setIcon(ICO_NOW);
						button2.setTitle("Confirmar etapa");

						button1.setEnabled(true);
						button2.setEnabled(true);
					} else {
						button1.setIcon(ICO_EDIT);
						button1.setTitle("Alterar data/hora");
						button2.setIcon(ICO_RESET);
						button2.setTitle("Remover confirmação de etapa");

						button1.setEnabled(true);
						button2.setEnabled(true);
					}
				} else {
					button1.setIcon(null);
					button2.setIcon(null);
					button1.setEnabled(false);
					button2.setEnabled(false);					
				}
			}
		}
		private void confirmAndUpdate(String title, final String date) {
			MessageBox.confirm(title, "Esta ação poderá alterar outras etapas do fluxo de trabalho.<br>"
					+ "Confirma a operação?", new Listener<MessageBoxEvent>() {				
				@Override
				public void handleEvent(MessageBoxEvent be) {
					if (!be.getButtonClicked().getItemId().equals(Dialog.YES)) return;
					// editing = false;
					setEnabled(false);
					Multitone.svc.updateSurgeryStep(surgery, 
							step, 
							new EventData(EventSources.WEB, Multitone.user.getLogin(), date), 
							callBack);
				}
			});
		}
				
		private void rollback() {
		}
		
		@Override
		public void setEnabled(boolean enabled) {
			this.enabled = enabled;
			txtDate.setEnabled(enabled);
			button1.setEnabled(enabled);
			button2.setEnabled(enabled);
			if (enabled) updateButtons(txtDate.isValid());
		}
		
		public void setValue(String date) {
			if (editing) return;
			
			if (date == null || date.isEmpty()) {
				txtDate.setValue(null);
			} else {
				txtDate.setValue(DTF_FIELD.format(DTF_SOURCE.parse(date)));
			}
			GWT.log(step + ": [" + txtDate.getValue() + "]");
		}
	}
	
	private class SurgeryStepsPanel extends ContentPanel {
		private Map<SurgerySteps, SurgeryStepField> stepFields = new java.util.HashMap<SurgerySteps, SurgeryStepField>();
		private ComboBox<KeyValueModel> cboDelays; 
				
		public SurgeryStepsPanel(final Surgery surgery) {
			setHeaderVisible(false);
			setBorders(false);
			setBodyBorder(false);
			setLayout(new FitLayout());
						
			final AsyncCallback<Surgery> callBack = new AsyncCallback<Surgery>() {						
				@Override
				public void onSuccess(Surgery result) {
					update(result);
					updatedSurgery = result;
					InfoConfig config = new InfoConfig("Cirurgia " + surgery.getMvId(), 
							"<strong>Etapa da cirurgia definida com sucesso</strong>");
					config.display = 5000;
					config.height = 50;
					Info.display(config);	
					setEnabled(true);
				}				
				@Override
				public void onFailure(Throwable caught) {
					for (SurgeryStepField field : stepFields.values()) {						
						field.rollback();
					}
					setEnabled(true);
					Tools.handleException("Falha ao redefinir etapas da cirurgia", caught);
				}
			};
			
			FieldSet fset = new FieldSet();
			fset.addStyleName("surgery-delay");
			fset.setHeadingHtml("Motivo de atraso do paciente");
			fset.setAutoHeight(true);
			add(fset);
			final ListStore<KeyValueModel> delayStore = new ListStore<KeyValueModel>();
			cboDelays = Tools.createComboBox(null, null, true, delayStore);
			cboDelays.setWidth(450);
			fset.add(cboDelays);
						
			Multitone.svc.getSetupData(Arrays.asList("patient_delays"), new AsyncCallback<Map<String,List<? extends BaseModel>>>() {				
				@Override
				public void onSuccess(Map<String, List<? extends BaseModel>> result) {
					@SuppressWarnings("unchecked")
					List<KeyValueModel> delays = (List<KeyValueModel>) result.get("patient_delays");
					delays.add(0, new KeyValueModel(null, "[SEM ATRASO]"));
					delayStore.add(delays);
					
					cboDelays.setValue(delayStore.findModel("id", surgery.getPatientDelayId()));
					
					cboDelays.addSelectionChangedListener(new SelectionChangedListener<KeyValueModel>() {
						@Override
						public void selectionChanged(SelectionChangedEvent<KeyValueModel> se) {
							cboDelays.setEnabled(false);
							Multitone.svc.updatePatientDelay(surgery.getId(), cboDelays.getValue().getKey(), new AsyncCallback<Void>() {
								@Override
								public void onFailure(Throwable caught) {
									Tools.handleException("Falha ao atualizar motivo de atraso", caught);
									cboDelays.setEnabled(true);
								}

								@Override
								public void onSuccess(Void result) {
									cboDelays.setEnabled(true);
									InfoConfig config = new InfoConfig("Cirurgia " + surgery.getMvId(), 
											"<strong>Motivo de atraso de paciente atualizado</strong>");
									config.display = 5000;
									config.height = 50;
									Info.display(config);
									surgery.setPatientDelayId(cboDelays.getValue().getKey());
								}
							});
						}
					});					
				}
				
				@Override
				public void onFailure(Throwable caught) {
					Tools.handleException("Falha ao obter motivos de atraso", caught);
				}
			});
			
			for (int stage = 0; stage < 5; stage++) {
				FieldSet set = new FieldSet();
				set.addStyleName("surgery-steps");
				set.setHeadingHtml("Estágio " + (stage+1));
				set.setAutoHeight(true);
				add(set);
				for (SurgerySteps s : SurgerySteps.values()) {
					SurgeryStep step = surgery.getStep(s);
					if (s.stage == stage) {
						SurgeryStepField  stepField = new SurgeryStepField(surgery, step, callBack);
						stepFields.put(s, stepField);
						set.add(stepField);
					}
				}
			}
		}
		
		private void update(Surgery surgery) {
			for (SurgerySteps s : SurgerySteps.values()) {
				SurgeryStepField ssf = stepFields.get(s);
				SurgeryStep step = surgery.getStep(s);
				ssf.update(surgery, step);
			}
		}

		@Override
		public void setEnabled(boolean enabled) {
			for (SurgeryStepField field : stepFields.values()) {
				field.setEnabled(enabled);
			}
//			cboDelays.setEnabled(enabled);
		}
	}
	
	private class DateIntervalField extends Composite {
		private TextField<String> txtStart;
		private TextField<String> txtEnd;
		
		public DateIntervalField(DateInterval interval) {
			txtStart = Tools.createTextField(null, "Início", false, false);
			txtEnd = Tools.createTextField(null, "Término", false, false);
			if (interval != null) {
				txtStart.setValue(DTF_FIELD.format(DTF_SOURCE.parse(interval.getStartDate())));
				txtEnd.setValue(DTF_FIELD.format(DTF_SOURCE.parse(interval.getEndDate())));
			}
			txtStart.setWidth(120);
			txtEnd.setWidth(120);
			txtStart.setEmptyText("dd/mm/aaaa hh:mm:ss");
			txtEnd.setEmptyText("dd/mm/aaaa hh:mm:ss");
			txtStart.setAutoValidate(true);
			txtEnd.setAutoValidate(true);
			final Validator validator = new Validator() {				
				@Override
				public String validate(Field<?> field, String value) {
					if (okButton != null) okButton.setEnabled(false);
					try {
						Date start, end;
						if (field == txtStart) {
							start = DTF_FIELD.parse(value);
							end = DTF_FIELD.parse(txtEnd.getValue());
						} else {
							start = DTF_FIELD.parse(txtStart.getValue());
							end = DTF_FIELD.parse(value);
						}
						
						if (start.getTime() > end.getTime()) {
							return "Data de término é menor que a inicial";
						} else if (end.getTime() - start.getTime() < config.getMinDurationMinutes()*60*1000) {
							return "Cirurgia com tempo inferior a " + config.getMinDurationMinutes() +"'";
						}
						
						final TextField<String> toCheck = field == txtStart ? txtEnd : txtStart;
						Scheduler.get().scheduleDeferred(new Command() {							
							@Override
							public void execute() {
								toCheck.validate();
							}
						});
						if (okButton != null) okButton.setEnabled(true);
						return null;
					} catch (Exception e) {
						return e.getMessage();
					}
				}
			};
			txtStart.setValidator(validator);
			txtEnd.setValidator(validator);
			Label arrow = new Label("➡");
			arrow.addStyleName("surgery-dialog-arrow");
			LayoutContainer container = new LayoutContainer();
			HBoxLayout layout = new HBoxLayout();
			HBoxLayoutData data = new HBoxLayoutData();
			data.setFlex(1);
			layout.setHBoxLayoutAlign(HBoxLayoutAlign.MIDDLE);
			container.setLayout(layout);
			container.add(txtStart);			
			container.add(arrow, data);
			container.add(txtEnd);
			
			initComponent(container);
		}
		
		public boolean isValid() {
			return txtStart.isValid() && txtEnd.isValid();
		}
		
		public void setStartValue(String date) {
			txtStart.setValue(DTF_FIELD.format(DTF_SOURCE.parse(date)));
		}
		
		public String getStartValue() {
			return DTF_SOURCE.format(DTF_FIELD.parse(txtStart.getValue()));
		}

		public void setEndValue(String date) {
			txtEnd.setValue(DTF_FIELD.format(DTF_SOURCE.parse(date)));
		}

		public String getEndValue() {
			return DTF_SOURCE.format(DTF_FIELD.parse(txtEnd.getValue()));
		}

		public void setReadOnly(boolean readOnly) {
			txtStart.setReadOnly(readOnly);
			txtEnd.setReadOnly(readOnly);
		}
		
	}

	private class TransportTab extends TabItem {
		private static final int TRANSPORT_POLL = 2000;
		private Timer timer = null;
		private Command poll = null;
		
		public TransportTab(final Surgery surgery, final boolean operation) {
			setText("Transporte");
			setLayout(new CenterLayout());
			addListener(Events.Detach, new Listener<BaseEvent>() {
				@Override
				public void handleEvent(BaseEvent be) {
					if (timer == null) return;
					timer.cancel();
					timer = null;							
				}				
			});
			
			final TextField<String> id = Tools.createTextField(null, "Nº Atendimento", true, false);
			id.setReadOnly(true);
			final TextField<String> request = Tools.createTextField(null, "Solicitação", true, false);
			request.setReadOnly(true);
			final TextField<String> allocate = Tools.createTextField(null, "Distribuição", true, false);
			allocate.setReadOnly(true);
			final TextField<String> accept = Tools.createTextField(null, "Aceite", true, false);
			request.setReadOnly(true);
			final TextField<String> start = Tools.createTextField(null, "Início", true, false);
			request.setReadOnly(true);
			final TextField<String> finish = Tools.createTextField(null, "Término", true, false);
			request.setReadOnly(true);
			final Label status = new Label(" ");
			status.addStyleName("surgery-transport-status");
			
			final FormPanel form = new FormPanel();
			form.addStyleName("surgery-transport");
			form.setLabelWidth(120);
			form.setFieldWidth(200);
			form.setHeaderVisible(false);
			form.setBorders(false);
			form.setBodyBorder(false);
			form.getButtonBar().setAlignment(HorizontalAlignment.CENTER);
			form.add(id);
			form.add(request);
			form.add(allocate);
			form.add(accept);
			form.add(start);
			form.add(finish);
			form.add(status);
			
			final Map<String, TextField<String>> fields = new HashMap<String, TextField<String>>();
			fields.put("t0_date", request);
			fields.put("t1_date", allocate);
			fields.put("t2_date", accept);
			fields.put("t3_date", start);
			fields.put("t4_date", finish);
			
			final Button btn = new Button();
			btn.setVisible(false);
			btn.setScale(ButtonScale.LARGE);
			btn.addSelectionListener(new SelectionListener<ButtonEvent>() {
				@Override
				public void componentSelected(ButtonEvent ce) {
					final TransportDialog d = new TransportDialog(null, surgery.getId(), null, false);
					d.addListener(Events.Hide, new Listener<ComponentEvent>() {
						@Override
						public void handleEvent(ComponentEvent be) {
							Integer newTransportId = d.getNewTransportId();
							if (newTransportId == null) return;
							
							Multitone.svc.surgeryTransportRequested(surgery.getId(), newTransportId, new AsyncCallback<Void>() {
								@Override
								public void onFailure(Throwable caught) {
									Tools.handleException("Falha ao definir etapa de transporte", caught);
								}

								@Override
								public void onSuccess(Void result) {
									MessageBox.info("Solicitação de transporte", "Solicitação de transporte realizada com sucesso", null);
									SurgeryDialog.this.hide();
								}
								
							});
						}
					});					
					d.show();
				}
			});
			if (operation) form.addButton(btn);
			
			poll = new Command() {
				private void setEnabled(boolean enabled) {
					for (Field<?> f : form.getFields()) {
						f.setEnabled(enabled);
					}
				}
				@Override
				public void execute() {
					Multitone.svc.getSurgeryTransport(surgery.getId(), new AsyncCallback<ModelData>() {
						
						@Override
						public void onSuccess(ModelData result) {
							boolean allowNewTransport = true;
							if (result == null) {
								setEnabled(false);
								form.clear();
								status.setHtml("Nenhum transporte associado");
							} else {
								setEnabled(true);
								for (int i = 0; i < 5; i++) {
									id.setValue((String) result.get("id_patient"));
									String prop = "t" + i + "_date";
									fields.get(prop).setValue((String) result.get(prop));
								}
								if (finish.getValue() == null) {
									status.setHtml("Transporte pendente");
									allowNewTransport = false;
								} else if (result.get("cancel_reason") == null) {
									status.setHtml("Transporte finalizado");
								} else {
									status.setHtml("Cancelado: " + result.get("cancel_reason"));
									allowNewTransport = true;
								}
							}
							if (surgery.getBedId() == 0 ||
									surgery.getState() != SurgeryStates.CONFIGURED ||
									map.isEditing() ||
									map.getState() != SurgeryMapStates.RUNNING ||
									!allowNewTransport) {
								btn.setText("Não é possível solicitar transporte");
								btn.setEnabled(false);
							} else {
								btn.setText("Solicitar transporte");
								btn.setEnabled(true);
							}
							btn.setVisible(true);
							if (timer != null) timer.schedule(TRANSPORT_POLL);
						}
						
						@Override
						public void onFailure(Throwable caught) {
							Tools.handleException("Falha ao obter dados de transporte", caught);
						}
					});										
				}				
			};
			
			timer = new Timer() {
				@Override
				public void run() {
					poll.execute();
				}
			};
			
			add(form);
		}
				
		public void activate() {
			if (timer != null) timer.cancel();
			poll.execute();
		}
		
		public void deactivate() {
			if (timer != null) timer.cancel();
		}		
	}
	
	private Button removeButton = null;
	private Button okButton = null;
	private Button saveButton = null;
	private boolean changed = false;
	private boolean removed = false;
	private SurgeryConfig config = null;
	private Surgery updatedSurgery = null;
	private Surgery surgery = null;
	private SurgeryStepsPanel ssp;
	private CentrakReaderPanel crp;
	private ContentPanel reportPanel;
	private TextField<String> txtSurgeon;
	private DateIntervalField scheduleInterval;
	private DateIntervalField currentInterval; 
	private ComboBox<KeyValueModel> cboSurgery;
	private SurgeryMap map;
	private boolean operation;

	public SurgeryDialog(final SurgeryConfig config, final Surgery surgery, SurgeryMap map, final boolean operation) {
		this.surgery = surgery;
		this.config = config;
		this.map = map;
		this.operation = operation;
		
		setHeadingHtml("Detalhes da cirurgia: " + surgery.getMvId() + " - " + config.getRoomLabelById(surgery.getBedId()));
		setHideOnButtonClick(false);
		setModal(true);
		setWidth(480);
		setHeight(operation && map.isEditing() ? 660 : 630);
		setButtonAlign(HorizontalAlignment.CENTER);
		setLayout(new FitLayout());
		
		final NumberField txtMvId = Tools.createNumericField(null, "Aviso Nº", false, 0, Integer.MAX_VALUE);
		txtMvId.setReadOnly(true);
		txtMvId.setValue(surgery.getMvId());
		final ComboBox<KeyValueModel> cboRoom = Tools.createComboBox("Sala", null, false, config.getRooms());
		cboRoom.setEmptyText("N/A");
		KeyValueModel room = Tools.findModel(config.getRooms(), "id", surgery.getBedId());
		cboRoom.setValue(room);
		final TextField<String> txtRoom = Tools.createTextField(null, "Sala", false, false);
		txtRoom.setValue(room.getValue());
		final TextField<String> txtPatient = Tools.createTextField(null, "Paciente", false, false);
		txtPatient.setReadOnly(true);
		txtPatient.setValue(surgery.getPatient());
		txtSurgeon = Tools.createTextField(null, "Prestador", false, false);
		txtSurgeon.setReadOnly(true);
		txtSurgeon.setValue(surgery.getSurgeon());
		final NumberField txtSurgeries = Tools.createNumericField(null, "Qtd. cirurgias hoje", false, 0, Integer.MAX_VALUE);
		txtSurgeries.setReadOnly(true);
		txtSurgeries.setValue(surgery.getSurgeries());
		final NumberField txtCount = Tools.createNumericField(null, "Aviso Nº", false, 1, 50);		
		txtCount.setReadOnly(true);
		txtCount.setValue(surgery.getSurgeries());
		final ListStore<KeyValueModel> surgeriesStore = new ListStore<KeyValueModel>();
		cboSurgery = Tools.createComboBox("Cirurgias", null, false, surgeriesStore);
		if (surgery.getReport().get("surgeries") instanceof List<?>) {
			List<ModelData> surgeries = surgery.getReport().get("surgeries");
			for (ModelData model : surgeries) {
				KeyValueModel kvm = new KeyValueModel();
				kvm.setProperties(model.getProperties());
				kvm.setValue((String) model.get("surgery"));
				surgeriesStore.add(kvm);
			}
		} 
		cboSurgery.setValue(surgeriesStore.findModel("id", surgery.getSurgeryId()));

		scheduleInterval = new DateIntervalField(surgery.getScheduleInterval());
		scheduleInterval.setReadOnly(true);
		final AdapterField afSchedule = new AdapterField(scheduleInterval);
		afSchedule.setFieldLabel("Data agendada");
		final DateIntervalField setupInterval = new DateIntervalField(surgery.getSetupInterval());
		final AdapterField afSetup = new AdapterField(setupInterval);
		afSetup.setFieldLabel("Data configurada");
		currentInterval = new DateIntervalField(surgery.getCurrentInterval());
		currentInterval.setReadOnly(true);
		final AdapterField afCurrent = new AdapterField(currentInterval);
		afCurrent.setFieldLabel("Data atual");		
		final ListStore<KeyValueModel> tagStore = new ListStore<KeyValueModel>();
		tagStore.add(config.getTags());
		final CheckBoxListView<KeyValueModel> view = new CheckBoxListView<KeyValueModel>();
		view.setStore(tagStore);
		String spacing = GXT.isIE && !GXT.isStrict ? "0" : "3";
	    view.setTemplate(XTemplate.create(
			"<tpl for=\".\">"
			+ "<div class='x-view-item x-view-item-check'>"
			+ "<table cellspacing='" + spacing + "' cellpadding=0>"
			+ "<tr>"
			+ "<td><input class=\"x-view-item-checkbox\" type=\"checkbox\" /></td>"
			+ "<td style='width:65px;'><span class='surgery-tag tag-{id}'>{value}</span></td>"
			+ "<td><span class='surgery-tag-desc'>{description}</span></td>"
			+ "</tr>"
			+ "</table>"
			+ "</div>"
			+ "</tpl>"));
		view.setHeight(110);
		AdapterField af4 = new AdapterField(view);
		af4.setFieldLabel("Marcações");
		final TextArea txtRemarks = Tools.createTextArea(null, "Observações", true);
		txtRemarks.setValue(surgery.getRemarks());
		txtRemarks.setHeight(110);
		final CheckBox verified = Tools.createCheckBox(null, "Cirurgia validada");
		verified.setValue(surgery.getState() == SurgeryStates.CONFIGURED);
		final CheckBox surgeonPanel = Tools.createCheckBox(null, "Painel médicos");
		surgeonPanel.setValue(surgery.isSurgeonPanelReady());
		final CheckBox priorityCleaning = Tools.createCheckBox(null, "Prioridade no giro");
		priorityCleaning.setValue(surgery.isPriorityCleaning());
		final FormPanel form = new FormPanel();
		form.addStyleName("surgery-dialog-form");
		form.setHeaderVisible(false);
		form.setLabelWidth(120);		
		form.add(txtMvId, new FormData(80, -1));
		if ("TASY".equals(config.getMode())) {
			form.add(txtRoom, new FormData(80, -1));
		} else {
			form.add(cboRoom, new FormData(80, -1));
		}
		form.add(txtPatient, new FormData("100%"));
		form.add(txtSurgeon, new FormData("100%"));
		form.add(txtSurgeries, new FormData(20, -1));		
		form.add(cboSurgery, new FormData("100%"));
		form.add(afSchedule, new FormData("100%"));
		form.add(afSetup, new FormData("100%"));
		form.add(afCurrent, new FormData("100%"));
		form.add(af4, new FormData("100%"));
		form.add(txtRemarks, new FormData("100%"));
//		form.add(verified);

		TabItem tabConfig = new TabItem("Configurações");
		tabConfig.setBorders(false);
		tabConfig.setLayout(new FitLayout());
		tabConfig.add(form);

		reportPanel = new ContentPanel();
		reportPanel.setBorders(false);
		reportPanel.setBodyBorder(false);
		reportPanel.setHeaderVisible(false);
		reportPanel.setLayout(new FitLayout());
		XTemplate tpl = XTemplate.create(getReportTemplate(operation, "TASY".equals(config.getMode())));
		reportPanel.addText(tpl.applyTemplate(Util.getJsObject(surgery.getReport(), 6))); 
		
		TabItem tabDetails = new TabItem("Detalhes");
		tabDetails.setScrollMode(Scroll.AUTO);
		tabDetails.setBorders(false);
		tabDetails.add(reportPanel);
		
		TabItem tabSteps = new TabItem("Etapas");
		ssp = new SurgeryStepsPanel(surgery);
		tabSteps.add(ssp);		
		
		final TransportTab tabTransport = new TransportTab(surgery, operation);		
		
		final TabItem tabTag = new TabItem("Tag");
		tabTag.setLayout(new FitLayout());
		tabTag.add(crp = new CentrakReaderPanel(surgery));
		
		TabPanel tabs = new TabPanel();
		tabs.addListener(Events.Select, new Listener<TabPanelEvent>() {
			@Override
			public void handleEvent(TabPanelEvent be) {
				if (be.getItem() == tabTransport) {
					tabTransport.activate();
				} else {
					tabTransport.deactivate();
				}				
				crp.setActive(be.getItem() == tabTag);
			}
		});
		
		tabs.setBodyBorder(false);
		tabs.add(tabConfig);
		tabs.add(tabDetails);
		if (map.getState() != SurgeryMapStates.EDITING && map.getState() != SurgeryMapStates.READY) tabs.add(tabTransport);
		if (map.getState() != SurgeryMapStates.EDITING && map.getState() != SurgeryMapStates.READY) tabs.add(tabTag);
		tabs.add(tabSteps);
		if (map.getState() == SurgeryMapStates.RUNNING) tabs.setSelection(tabSteps);
		add(tabs);
		
		for (Integer tag : surgery.getTags()) {
			KeyValueModel model = tagStore.findModel("id", tag); 
			if (model == null) continue;
			view.setChecked(model, true);
		}
		
		cboRoom.addSelectionChangedListener(new SelectionChangedListener<KeyValueModel>() {			
			@Override
			public void selectionChanged(SelectionChangedEvent<KeyValueModel> se) {
				if (cboRoom.getValue().getKey() == 0) {
					verified.setEnabled(false);
					verified.setValue(false);
					setupInterval.setStartValue(scheduleInterval.getStartValue());
					setupInterval.setEndValue(scheduleInterval.getEndValue());
				} else {
					verified.setEnabled(true);					
				}
			}
		});
		verified.setEnabled(cboRoom.getValue().getKey() != 0);
		
		SelectionListener<ButtonEvent> listener = new SelectionListener<ButtonEvent>() {			
			@Override
			public void componentSelected(ButtonEvent ce) {
				if (removeButton == ce.getButton()) {
					final RemoveSurgeryDialog d = new RemoveSurgeryDialog(surgery);
					d.addListener(Events.Hide, new Listener<BaseEvent>() {
						@Override
						public void handleEvent(BaseEvent be) {
							if (d.isRemoved()) {
								removed = true;
								SurgeryDialog.this.hide();
							}
						}
					});
					d.show();
					return;
				} else if (saveButton == ce.getButton()) {
					surgery.setSurgeryId(cboSurgery.getValue().getKey());
					surgery.setSurgery(cboSurgery.getValue().getValue());
					surgery.getTags().clear();
					for (KeyValueModel m : view.getChecked()) {
						surgery.getTags().add(m.getKey());
					}
					surgery.setRemarks(txtRemarks.getValue());
					surgery.setSurgeonPanelReady(surgeonPanel.getValue());
					surgery.setPriorityCleaning(priorityCleaning.getValue());
					saveButton.setEnabled(false);
					Multitone.svc.saveSurgery(surgery, new AsyncCallback<Void>() {
						@Override
						public void onFailure(Throwable caught) {
							saveButton.setEnabled(true);
							Tools.handleException("Falha ao salvar cirurgia", caught);
						}

						@Override
						public void onSuccess(Void result) {
							saveButton.setEnabled(true);
							hide();							
							InfoConfig config = new InfoConfig("Cirurgia " + surgery.getMvId(), 
									"<strong>Detalhes da cirurgia salvos com sucesso</strong>");
							config.display = 5000;
							config.height = 60;
							Info.display(config);	
						}
						
					});
					return;
				} else if (okButton != ce.getButton()) {
					hide();
					return;
				}
				
				if (!form.isValid()) {
					return;
				} else if (!setupInterval.isValid()) {
					return;
				}
				
				surgery.setSurgeryId(cboSurgery.getValue().getKey());
				surgery.setSurgery(cboSurgery.getValue().getValue());
				surgery.getTags().clear();
				for (KeyValueModel m : view.getChecked()) {
					surgery.getTags().add(m.getKey());
				}
				surgery.setRemarks(txtRemarks.getValue());
				surgery.setSurgeonPanelReady(surgeonPanel.getValue());
				surgery.setPriorityCleaning(priorityCleaning.getValue());
				surgery.setBedId(cboRoom.getValue() == null ? 0 : cboRoom.getValue().getKey());
				surgery.setSetupInterval(new DateInterval(setupInterval.getStartValue(), setupInterval.getEndValue()));
				surgery.setCurrentInterval(new DateInterval(currentInterval.getStartValue(), currentInterval.getEndValue()));
				if (surgery.getState() != SurgeryStates.EXECUTED) {
					surgery.setState(verified.getValue() ? SurgeryStates.CONFIGURED : SurgeryStates.PENDING);
				}
				changed = true;
				
				hide();
			}
		};		
		switch (map.getState()) {
		case EDITING:
			setButtons(Dialog.OKCANCEL);
			okButton = getButtonById(Dialog.OK);
			okButton.setEnabled(form.isValid());
			okButton.addSelectionListener(listener);
			getButtonById(Dialog.CANCEL).addSelectionListener(listener);
			form.add(verified);
			form.add(surgeonPanel);
			form.add(priorityCleaning);
			form.setReadOnly(false);
			ssp.setEnabled(false);
			if (map.isEditing()) {
				if (surgery.isLocked()) {
					form.setReadOnly(true);
					txtRemarks.setReadOnly(false);
					setupInterval.setReadOnly(true);
				}
				if (surgery.getState() == SurgeryStates.EXECUTED) {
					form.setReadOnly(true);
					setupInterval.setReadOnly(true);
					currentInterval.setReadOnly(false);
					view.setEnabled(false);
				}
			} else {
				form.remove(afCurrent);
			}
			break;
		case RUNNING:
			setButtons(Dialog.CLOSE);
			getButtonById(Dialog.CLOSE).addSelectionListener(listener);
			form.setReadOnly(true);
			setupInterval.setReadOnly(true);
			cboSurgery.setReadOnly(false);
			txtRemarks.setReadOnly(false);			
			view.setEnabled(true);
			form.add(surgeonPanel);
			surgeonPanel.setReadOnly(false);
			form.add(priorityCleaning);
			priorityCleaning.setReadOnly(false);
			saveButton = new Button("Salvar");
			saveButton.addSelectionListener(listener);
			addButton(saveButton);			
			if (operation && (surgery.getState() == SurgeryStates.PENDING || 
					surgery.getState() == SurgeryStates.CONFIGURED ||
					surgery.getState() == SurgeryStates.EXECUTED)) {
				removeButton = new Button("Remover");
				removeButton.addSelectionListener(listener);
				addButton(removeButton);
			}		
			ssp.setEnabled(!map.isEditing() & operation);			
			break;
		case EXECUTED:
		case READY:
		default:
			setButtons(Dialog.CLOSE);
			getButtonById(Dialog.CLOSE).addSelectionListener(listener);
			form.setReadOnly(true);
			setupInterval.setReadOnly(true);
			view.setEnabled(false);
			ssp.setEnabled(false);
		}		
		txtRoom.setReadOnly(true);
		txtMvId.setReadOnly(true);
		txtPatient.setReadOnly(true);
		txtSurgeon.setReadOnly(true);
		txtSurgeries.setReadOnly(true);
	}
	
	public boolean hasChanged() { return changed; }

	public Surgery getUpdatedSurgery() { return updatedSurgery; }
	
	public boolean isRemoved() { return removed; }	
	
	private native String getReportTemplate(boolean showLink, boolean isTasy) /*-{
		return [
'<tpl for=".">',		
'<div class="surgery-detail">',
  '<div class="surgery-detail-header">',
    isTasy ? '' : '<span class="surgical-suit-detail">Centro Cirúrgico: {surgical_suit_id}</span>',
    showLink ? '<a href="#" onclick="updateSurgeryReport(); return false;" class="surgery-update">Atualizar</a>' : '',
    '<table class="patient">',
      '<tr><td>Paciente:</td><td>{patient}</td></tr>',
      '<tr><td>Atendimento:</td><td>{id_his}</td></tr>',
      '<tr><td>Data de nascimento:</td><td>{birthdate}</td></tr>',
      '<tr><td>Idade:</td><td>{age} anos</td></tr>',
      '<tr><td>Leito:</td><td>{room}</td></tr>',
    '</table>',
  '</div>',
  '<div class="surgeries">',
    '<table>',
      '<tr><td class="sd-label ct">Cirurgias</td></tr>',
      '<tpl for="surgeries">',
        '<tr><td class="surgery">{surgery}</td></tr>',
        '<tr><td class="doctors">',
            '<ul>',
              '<tpl for="doctors">',
              '<tpl if="main==\'S\'">',
                '<li class="main">',
                  '<span>{name}</span>',
                  '<span class="fr">{role}</span>',
                '</li>',
              '</tpl>',
              '<tpl if="main!=\'S\'">',
                '<li>',
                  '<span>{name}</span>',
                  '<span class="fr">{role}</span>',
                '</li>',
              '</tpl>',
              '</tpl>',
            '</ul>',
          '</td>',
        '</tr>',
      '</tpl>',
    '</table>',
  '</div>',
  '<table class="sd-lists">',
    '<tr>',
      '<td class="sd-label">Plano:</td>',
      '<td><ul><li>{health_plan}</li></ul></td>',
    '</tr>',
    '<tr>',
      '<td class="sd-label">Anestesia:</td>',
      '<td><ul><li>{anesthesia}</li></ul></td>',
    '</tr>',
    '<tr>',
      '<td class="sd-label">Caixas:</td>',
      '<td>',
        '<ul>',
          '<tpl for="boxes">',
            '<li>{box}</li>',
          '</tpl>',
        '</ul>',
      '</td>',
    '</tr>',
    '<tr>',
      '<td class="sd-label">Equipamento:</td>',
      '<td>',
        '<ul>',
          '<tpl for="equipment">',
            '<li>{equipment}</li>',
          '</tpl>',
        '</ul>',
      '</td>',
    '</tr>',
    '<tr>',
      '<td class="sd-label">Imagem:</td>',
      '<td>',
        '<ul>',
          '<tpl for="image">',
            '<li>{image}</li>',
          '</tpl>',
        '</ul>',
      '</td>',
    '</tr>',
    '<tr>',
      '<td class="sd-label">Alergia:</td>',
      '<td>',
        '<ul>',
          '<tpl for="alergies">',
            '<li>{alergy}</li>',
            '<li class="alergy-remarks">{remarks}</li>',
          '</tpl>',
        '</ul>',
      '</td>',
    '</tr>',
  '</table>',
'</div>',
'</tpl>'].join("");
	}-*/;

	public Surgery getSurgery() { return updatedSurgery == null ? surgery : updatedSurgery; }
	public void updateSurgery(Surgery surgery) { 
		ssp.update(surgery); 
		scheduleInterval.txtStart.setValue(DTF_FIELD.format(DTF_SOURCE.parse(surgery.getScheduleInterval().getStartDate())));
		scheduleInterval.txtEnd.setValue(DTF_FIELD.format(DTF_SOURCE.parse(surgery.getScheduleInterval().getEndDate())));
		currentInterval.txtStart.setValue(DTF_FIELD.format(DTF_SOURCE.parse(surgery.getCurrentInterval().getStartDate())));
		currentInterval.txtEnd.setValue(DTF_FIELD.format(DTF_SOURCE.parse(surgery.getCurrentInterval().getEndDate())));
		getSurgery().setTag(surgery.getTag());
		getSurgery().setTagId(surgery.getTagId());		
		crp.update(surgery);
	}
	public void refreshSurgery() {
		final MessageBox wait = MessageBox.wait("Atualizando dados da cirurgia", "Por favor aguarde...", null);
		Multitone.svc.refreshSurgeryData(surgery.getId(), new AsyncCallback<Surgery>() {
			@Override
			public void onFailure(Throwable caught) {
				wait.close();
				Tools.handleException("Falha ao atualizar dados da cirurgia", caught);
			}

			@Override
			public void onSuccess(Surgery result) {
				wait.close();
				scheduleInterval.txtStart.setValue(DTF_FIELD.format(DTF_SOURCE.parse(result.getScheduleInterval().getStartDate())));
				scheduleInterval.txtEnd.setValue(DTF_FIELD.format(DTF_SOURCE.parse(result.getScheduleInterval().getEndDate())));
				currentInterval.txtStart.setValue(DTF_FIELD.format(DTF_SOURCE.parse(result.getCurrentInterval().getStartDate())));
				currentInterval.txtEnd.setValue(DTF_FIELD.format(DTF_SOURCE.parse(result.getCurrentInterval().getEndDate())));
				txtSurgeon.setValue(result.getSurgeon());
				cboSurgery.setValue(cboSurgery.getStore().findModel("id", result.getSurgeryId()));
				reportPanel.removeAll();
				XTemplate tpl = XTemplate.create(getReportTemplate(true, "TASY".equals(config.getMode())));
				reportPanel.addText(tpl.applyTemplate(Util.getJsObject(result.getReport(), 6)));
				reportPanel.layout();
				InfoConfig config = new InfoConfig("Cirurgia " + result.getMvId(), 
						"<strong>Dados da cirurgia atualizados com sucesso</strong>");
				config.display = 5000;
				config.height = 50;
				Info.display(config);
				
				getSurgery().setScheduleInterval(result.getScheduleInterval());
				getSurgery().setSurgeonId(result.getSurgeonId());
				getSurgery().setSurgeon(result.getSurgeon());
				getSurgery().setReport(result.getReport());
			}
		});
	}
}