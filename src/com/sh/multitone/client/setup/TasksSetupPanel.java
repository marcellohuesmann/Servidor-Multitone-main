package com.sh.multitone.client.setup;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.Style.LayoutRegion;
import com.extjs.gxt.ui.client.Style.Scroll;
import com.extjs.gxt.ui.client.event.BaseEvent;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.FieldEvent;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.MenuEvent;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.Label;
import com.extjs.gxt.ui.client.widget.LayoutContainer;
import com.extjs.gxt.ui.client.widget.TabItem;
import com.extjs.gxt.ui.client.widget.TabPanel;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.form.AdapterField;
import com.extjs.gxt.ui.client.widget.form.CheckBox;
import com.extjs.gxt.ui.client.widget.form.ComboBox;
import com.extjs.gxt.ui.client.widget.form.FormPanel;
import com.extjs.gxt.ui.client.widget.form.NumberField;
import com.extjs.gxt.ui.client.widget.form.TextArea;
import com.extjs.gxt.ui.client.widget.form.TextField;
import com.extjs.gxt.ui.client.widget.layout.BorderLayout;
import com.extjs.gxt.ui.client.widget.layout.BorderLayoutData;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.extjs.gxt.ui.client.widget.layout.FormData;
import com.extjs.gxt.ui.client.widget.layout.HBoxLayout;
import com.extjs.gxt.ui.client.widget.layout.HBoxLayout.HBoxLayoutAlign;
import com.extjs.gxt.ui.client.widget.layout.HBoxLayoutData;
import com.extjs.gxt.ui.client.widget.menu.Menu;
import com.extjs.gxt.ui.client.widget.menu.MenuItem;
import com.google.gwt.core.client.GWT;
import com.google.gwt.event.logical.shared.CloseEvent;
import com.google.gwt.event.logical.shared.CloseHandler;
import com.google.gwt.event.logical.shared.HasValueChangeHandlers;
import com.google.gwt.event.logical.shared.ValueChangeEvent;
import com.google.gwt.event.logical.shared.ValueChangeHandler;
import com.google.gwt.event.shared.EventBus;
import com.google.gwt.event.shared.GwtEvent;
import com.google.gwt.event.shared.HandlerRegistration;
import com.google.gwt.event.shared.SimpleEventBus;
import com.google.gwt.user.client.Command;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.CodeDialog;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.KeyValueModel;
import com.sh.multitone.shared.task.Action;
import com.sh.multitone.shared.task.Action.ActionTypes;
import com.sh.multitone.shared.task.HandsetMessageAction;
import com.sh.multitone.shared.task.HandsetTaskAction;
import com.sh.multitone.shared.task.PagerTaskAction;
import com.sh.multitone.shared.task.Task;
import com.sh.multitone.shared.task.Task.RaulandCancelModes;
import com.sh.multitone.shared.task.Task.ScriptTriggers;
import com.sh.multitone.shared.task.Task.StepModes;
import com.sh.multitone.shared.task.Task.TaskSources;
import com.sh.multitone.shared.task.Task.TaskSteps;

public class TasksSetupPanel extends ContentPanel implements HasValueChangeHandlers<Task> {
	private class StepControlField extends LayoutContainer {
		private final TaskSteps step;
		private String script;
		private ComboBox<KeyValueModel> cbo;
		private Button btn;
		
		public StepControlField(final TaskSteps step) {
			this.step = step;
			final ListStore<KeyValueModel> store = new ListStore<KeyValueModel>();
			for (StepModes sm : StepModes.values()) {
				store.add(new KeyValueModel(sm.id, sm.desc));
			}
			
			cbo = Tools.createComboBox(null, null, false, store);
			btn = new Button("Script", new SelectionListener<ButtonEvent>() {				
				@Override
				public void componentSelected(ButtonEvent ce) {					
					final CodeDialog d = new CodeDialog("Controle de etapa", script);
					d.getButtonById(Dialog.OK).addSelectionListener(new SelectionListener<ButtonEvent>() {
						@Override
						public void componentSelected(ButtonEvent ce) {
							script = d.getValue();
						}
					});
					d.show();
				}
			});
			
			cbo.addListener(Events.Select, new Listener<BaseEvent>() {
				@Override
				public void handleEvent(BaseEvent be) {
					StepModes sm = StepModes.fromId(cbo.getValue().getKey());
					btn.setEnabled(sm == StepModes.SCRIPT);
				}
			});
			
			HBoxLayout layout = new HBoxLayout();
			setLayout(layout);
			add(cbo);
			HBoxLayoutData data = new HBoxLayoutData(0,0,0,5);
			add(btn, data);
		}
		
		public String getScript() { return script; }
		public StepModes getMode() { return StepModes.fromId(cbo.getValue().getKey()); }

		public void setTask(Task task) {
			if (task == null) {
				cbo.setValue(cbo.getStore().findModel("id", StepModes.ALL.id));
				btn.setEnabled(false);
				script = null;
			} else {
				cbo.setValue(cbo.getStore().findModel("id", task.getStepMode(step).id));
				script = task.getScript(ScriptTriggers.BEFORE, step);
				StepModes sm = StepModes.fromId(cbo.getValue().getKey());
				btn.setEnabled(sm == StepModes.SCRIPT);
			}
			if (step == TaskSteps.CREATE) cbo.setEnabled(false);
		}
	}
	
	private class TimerControlField extends LayoutContainer {
		private String script;
		private NumberField interval;
		private Button btn;
		
		public TimerControlField() {			
			interval = Tools.createNumericField(null, null, false, 0, Integer.MAX_VALUE);
			btn = new Button("Script", new SelectionListener<ButtonEvent>() {				
				@Override
				public void componentSelected(ButtonEvent ce) {					
					final CodeDialog d = new CodeDialog("Controle de etapa", script);
					d.getButtonById(Dialog.OK).addSelectionListener(new SelectionListener<ButtonEvent>() {
						@Override
						public void componentSelected(ButtonEvent ce) {
							script = d.getValue();
						}
					});
					d.show();
				}
			});			
			interval.addListener(Events.Valid, new Listener<BaseEvent>() {
				@Override
				public void handleEvent(BaseEvent be) {
					try { 
						btn.setEnabled(interval.getValue().intValue() != 0);
					} catch (Exception e) {
						btn.setEnabled(false);
					}
				}
			});
			interval.setWidth(35);			
			HBoxLayout layout = new HBoxLayout();
			layout.setHBoxLayoutAlign(HBoxLayoutAlign.MIDDLE);
			setLayout(layout);
			add(new Label("Segs. (0=inativo):"));
			add(interval);
			HBoxLayoutData data = new HBoxLayoutData(0,0,0,5);
			add(btn, data);
		}
		
		public String getScript() { return script; }
		public int getInterval() { return interval.getValue().intValue(); }

		public void setTask(Task task) {
			if (task == null) {
				script = null;
				interval.setValue(0);
			} else {
				interval.setValue(task.getTimerInterval());
				script = task.getScript(ScriptTriggers.TIMER, TaskSteps.START);				
				btn.setEnabled(task.getTimerInterval() != 0);
			}
		}
	}
	
	private class StepTab extends TabItem {
		private TaskSteps step;
		private Task task;
		private ContentPanel actions = new ContentPanel(); 
		private CloseHandler<Action> deleteHandler;
		private ValueChangeHandler<Action> editHandler;
		public StepTab(final Task task, final TaskSteps step) {
			this.step = step;
			
			setLayout(new FitLayout());
			setText(step.desc);
			
			deleteHandler = new CloseHandler<Action>() {
				@Override
				public void onClose(CloseEvent<Action> event) {
					StepTab.this.task.getActions(step).remove(event.getTarget());
					setTask(StepTab.this.task);
				}			
			};
			
			editHandler = new ValueChangeHandler<Action>() {
				@Override
				public void onValueChange(ValueChangeEvent<Action> event) {
					showEditor(event.getValue());
				}
			};
			
			actions.addStyleName("framed-whitebg");
			actions.setFrame(true);
			actions.setHeaderVisible(false);
			actions.setBorders(false);
			actions.setScrollMode(Scroll.AUTO);
			add(actions);
			
//			addListener(Events.Select, new Listener<TabPanelEvent>() {
//				@Override
//				public void handleEvent(TabPanelEvent be) {
//					actions.layout(true);
//				}				
//			});
		}
		
		public void setTask(Task task) {
			this.task = task;
			actions.removeAll();
			if (task != null) {
				for (Action a : task.getActions(step)) {
					ActionWidget aw = new ActionWidget(a);
					aw.addCloseHandler(deleteHandler);
					aw.addValueChangeHandler(editHandler);
					actions.add(aw);			
				}
			}
			actions.layout();
		}

		public TaskSteps getStep() { return step; }
	}
	
	private EventBus bus = new SimpleEventBus();

	private TextField<String> name = Tools.createTextField(null, "Nome", false, false);
	private TextArea remarks = Tools.createTextArea(null, "Observações", true);
	private ComboBox<KeyValueModel> raulandModes;
	private Button createScript;
	private List<StepControlField> stepControl = new ArrayList<StepControlField>();
	private CheckBox allowDuplicates = Tools.createCheckBox(null, "Múltiplas tarefas"); 
	private FormPanel form = new FormPanel();
	private TabPanel steps = new TabPanel();
	private Task task;
	private Map<TaskSteps, String> scriptMap = new HashMap<Task.TaskSteps, String>();
	private Command allowDuplicatesCommand;
	private TimerControlField timerControl;
	
	public TasksSetupPanel() {
		
		final Menu menu = new Menu();
		SelectionListener<MenuEvent> listener = new SelectionListener<MenuEvent>() {			
			@Override
			public void componentSelected(MenuEvent ce) {
				ActionTypes type = ce.getItem().getData("type");
				Action a = null;
				switch (type) {
				case EMAIL:
					break;
				case FS_CALL:
					break;
				case PAGER:
					a = new PagerTaskAction();
					break;
				case RAULAND_EVENT:
					break;
				case SL_SMS:
					a = new HandsetMessageAction();
					break;
				case SL_TASK:
					a = new HandsetTaskAction();
					break;
				case SL_TEXTCALL:
					break;
				default:
					break;				
				}
				
				if (a == null) return;
				
				showEditor(a);
			}
		};
		
		final Button btnNew = new Button("Nova ação");
		for (ActionTypes t : ActionTypes.values()) {
			if (!t.isAllowed()) continue;
			MenuItem item = new MenuItem(t.desc);
			item.setData("type", t);
			item.addSelectionListener(listener);
			menu.add(item);
		}
		btnNew.setMenu(menu);
		
		final ListStore<KeyValueModel> raulandModesStore = new ListStore<KeyValueModel>();
		for (RaulandCancelModes rm : RaulandCancelModes.values()) {
			raulandModesStore.add(new KeyValueModel(rm.ordinal(), rm.desc));
		}
		raulandModes = Tools.createComboBox("Modo Rauland", null, false, raulandModesStore);

		allowDuplicatesCommand = new Command() {			
			@Override
			public void execute() {
				if (allowDuplicates.getValue()) {
					raulandModes.setValue(raulandModesStore.findModel("id", RaulandCancelModes.CANCEL_IGNORE.ordinal()));
					raulandModes.setEnabled(false);
				} else {
					raulandModes.setEnabled(true);
				}
			}
		};
		
		allowDuplicates.addListener(Events.Change, new Listener<FieldEvent>() {
			@Override
			public void handleEvent(FieldEvent be) {
				allowDuplicatesCommand.execute();
			}			
		});
		final Menu scriptMenu = new Menu();
		SelectionListener<MenuEvent> scriptListener = new SelectionListener<MenuEvent>() {			
			@Override
			public void componentSelected(MenuEvent ce) {
				final TaskSteps step = (TaskSteps) ce.getItem().getData("step");
				final CodeDialog d = new CodeDialog("Script de " + step.desc, scriptMap.get(step));
				d.getButtonById(Dialog.OK).addSelectionListener(new SelectionListener<ButtonEvent>() {					
					@Override
					public void componentSelected(ButtonEvent ce) {
						scriptMap.put(step, d.getValue());
					}
				});
				d.show();
			}
		};
		
		createScript = new Button("Script");
		for (TaskSteps t : TaskSteps.values()) {
			MenuItem item = new MenuItem(t.desc);
			item.setData("step", t);
			item.addSelectionListener(scriptListener);
			scriptMenu.add(item);
		}
		createScript.setMenu(scriptMenu);
		
		form.setHeaderVisible(false);
		form.setLabelWidth(100);
		form.add(name);
		remarks.setHeight(50);
		form.add(remarks, new FormData("100%"));
		form.add(raulandModes);
		form.add(allowDuplicates);
		AdapterField af = new AdapterField(createScript);
		af.setFieldLabel("Scripts");
		form.add(af);
		timerControl = new TimerControlField();		
		af = new AdapterField(timerControl);
		af.setFieldLabel("Timer");
		form.add(af);
		for (final TaskSteps t : TaskSteps.values()) {
			// if ( t == TaskSteps.CREATE ) continue;
			StepControlField sc = new StepControlField(t);
			stepControl.add(sc);
			af = new AdapterField(sc);
			af.setFieldLabel(t.desc);
			form.add(af);
		}
				
		form.setButtonAlign(HorizontalAlignment.LEFT);
		form.addButton(btnNew);
				
		setHeaderVisible(false);
		setBodyBorder(false);
		setBorders(false);
		setFrame(true);		
		setLayout(new BorderLayout());
		
		final Button saveButton = new Button("Salvar");
		final Button cancelButton = new Button("Cancelar");
		getButtonBar().setAlignment(HorizontalAlignment.CENTER);
		addButton(saveButton);
		addButton(cancelButton);
		
		SelectionListener<ButtonEvent> buttonListener = new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(final ButtonEvent ce) {
				if (ce.getSource() == cancelButton) {
					ValueChangeEvent.fire(TasksSetupPanel.this, null);
					setTask(null);
				} else {
					task.setName(name.getValue());
					task.setRemarks(remarks.getValue());
					task.setRaulandMode(RaulandCancelModes.values()[raulandModes.getValue().getKey()]);
					task.setAllowDuplicates(allowDuplicates.getValue());
					task.getScriptMap().get(ScriptTriggers.AFTER).clear();
					for (TaskSteps t : TaskSteps.values()) {
						task.getScriptMap().get(ScriptTriggers.AFTER).put(t, scriptMap.get(t));
					}
					for (StepControlField f : stepControl) {
						task.setStepMode(f.step, f.getMode());
						task.setScript(ScriptTriggers.BEFORE, f.step, f.getScript());
					}
					task.setTimerInterval(timerControl.getInterval());
					task.setScript(ScriptTriggers.TIMER, TaskSteps.START, timerControl.getScript());
					GWT.log(timerControl.interval.getValue().toString());
					GWT.log(timerControl.getInterval()+ "");

					ce.getButton().setEnabled(false);
					Multitone.svc.saveTask(task, new AsyncCallback<Integer>() {						
						@Override
						public void onSuccess(Integer result) {
							if (task.getId() == 0) task.setId(result);							
							ValueChangeEvent.fire(TasksSetupPanel.this, task);
							setTask(null);
							ce.getButton().setEnabled(true);
						}
						
						@Override
						public void onFailure(Throwable caught) {
							Tools.handleException("Falha ao salvar grupo de ações", caught);
							ce.getButton().setEnabled(true);
						}
					});					
				}
			}
		};
		
		saveButton.addSelectionListener(buttonListener);
		cancelButton.addSelectionListener(buttonListener);
		
		BorderLayoutData top = new BorderLayoutData(LayoutRegion.NORTH);
		top.setMinSize(0);
		top.setSize(335);
		add(form, top);
						
		for (TaskSteps s : TaskSteps.values()) {
			StepTab item = new StepTab(task, s);
			steps.add(item);
		}
		add(steps, new BorderLayoutData(LayoutRegion.CENTER));
				
		setTask(null);
		
	}
	
	public void setTask(Task task) {
		this.task = task;
		form.clear();
		for (TabItem item : steps.getItems()) {
			((StepTab) item).setTask(null);
		}
		steps.setTabIndex(0);
		for (StepControlField scf : stepControl) {
			scf.setTask(null);
		}
		timerControl.setTask(null);
		if (task == null) {
			setEnabled(false);
		} else {
			setEnabled(true);
			name.setValue(task.getName());
			remarks.setValue(task.getRemarks());			
			raulandModes.setValue(raulandModes.getStore().findModel("id", task.getRaulandMode().ordinal()));
			allowDuplicates.setValue(task.isAllowDuplicates());
			allowDuplicatesCommand.execute();			
			timerControl.setTask(task);
			GWT.log(task.getTimerInterval() + "");
			for (TaskSteps t : TaskSteps.values()) {
				scriptMap.put(t, task.getScript(ScriptTriggers.AFTER, t));
			}
			for (StepControlField s : stepControl) {
				s.setTask(task);
			}
			for (TabItem item : steps.getItems()) {
				((StepTab) item).setTask(task);
			}
		}
	}
	
	private void showEditor(final Action action) {
		final TaskSteps step = ((StepTab) steps.getSelectedItem()).getStep();		

		final TaskDialog d;
		switch (action.getType()) {
		case EMAIL:
			d = null;
			break;
		case FS_CALL:
			d = null;
			break;
		case PAGER:
			d = new PagerTaskDialog((PagerTaskAction) action, step);
			break;
		case RAULAND_EVENT:
			d = null;
			break;
		case SL_SMS:
			d = new HandsetMessageDialog((HandsetMessageAction) action, step, TaskSources.EVENT);
			break;
		case SL_TASK:
			d = new HandsetTaskDialog((HandsetTaskAction) action, step, TaskSources.EVENT);
			break;
		case SL_TEXTCALL:
			d = null;
			break;
		default:
			d = null;
			break;		
		}
		
		if (d == null) return;
		
		d.addListener(Events.Hide, new Listener<BaseEvent>() {
			@Override
			public void handleEvent(BaseEvent be) {
				if (!d.isSaved()) return;
				if (task.getActions(step).contains(action)) {
					task.getActions(step).remove(action);
					task.getActions(step).add(d.getAction());
				} else {
					task.getActions(step).add(d.getAction());
				}
				setTask(task);
			}
		});		
		d.show();
	}

	@Override
	public void fireEvent(GwtEvent<?> event) {
		bus.fireEvent(event);
	}

	@Override
	public HandlerRegistration addValueChangeHandler(ValueChangeHandler<Task> handler) {
		return bus.addHandler(ValueChangeEvent.getType(), handler);
	}	

}
