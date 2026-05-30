package com.sh.multitone.server.actions;

import java.util.ArrayList;
import java.util.List;
import java.util.Timer;
import java.util.TimerTask;

import org.mozilla.javascript.Context;
import org.mozilla.javascript.ImporterTopLevel;
import org.mozilla.javascript.ScriptableObject;
import org.mozilla.javascript.tools.shell.Global;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.extjs.gxt.ui.client.data.ModelData;
import com.sh.multitone.server.SystemBootstrap;
import com.sh.multitone.server.daemons.EventsDaemon;
import com.sh.multitone.server.daemons.EventsDaemon.EventItem;
import com.sh.multitone.server.daemons.InterfacesDaemon;
import com.sh.multitone.server.daemons.TapDaemon;
import com.sh.multitone.server.daemons.TapDaemon.TapTask;
import com.sh.multitone.server.freeswitch.FreeSwitchController;
import com.sh.multitone.server.handset.HandsetTask;
import com.sh.multitone.server.handset.HandsetTaskManager;
import com.sh.multitone.server.handset.HandsetTaskUserObject.HandsetTaskEventListener;
import com.sh.multitone.server.handset.HandsetTaskUserObject.HandsetTaskNotification;
import com.sh.multitone.server.spectralink.Spectralink;
import com.sh.multitone.server.surgery.SurgicalCenterDaemon;
import com.sh.multitone.server.util.Config;
import com.sh.multitone.shared.EventType.EventSources;
import com.sh.multitone.shared.EventType;
import com.sh.multitone.shared.Surgery;
import com.sh.multitone.shared.task.Action;
import com.sh.multitone.shared.task.HandsetMessageAction;
import com.sh.multitone.shared.task.HandsetTaskAction;
import com.sh.multitone.shared.task.PagerTaskAction;
import com.sh.multitone.shared.task.Task;
import com.sh.multitone.shared.task.Task.ScriptTriggers;
import com.sh.multitone.shared.task.Task.StepModes;
import com.sh.multitone.shared.task.Task.TaskSteps;

public class TaskController implements HandsetTaskEventListener {
	private static final Logger LOG = LoggerFactory.getLogger(TaskController.class.getName());
	
	public class TaskStepChangeNotification {
		public final EventSources source;
		public final String data;
		public final TaskSteps newStep;
		public final TaskController tc;
		public TaskStepChangeNotification(EventSources source, String data, TaskSteps newStep, TaskController tc) {
			this.source = source;
			this.data = data;
			this.newStep = newStep;
			this.tc = tc;
		}
	}
	public interface TaskControllerListener {
		public void stepChange(TaskStepChangeNotification notification);
	}
	
	private Task task;
	private Object user;
	private TaskControllerListener listener;
	private List<HandsetTask> handsetTasks = new ArrayList<HandsetTask>();
	private List<TapTask> tapTasks = new ArrayList<TapTask>();
	private List<Integer> fsTasks = new ArrayList<Integer>();
	private Timer timer;
	
	public TaskController(Task task, Object user, TaskControllerListener listener) {
		this.task = task;
		this.user = user;
		this.listener = listener;
		
		if (task.getTimerInterval() > 0) {
			final TimerTask tt = new TimerTask() {				
				@Override
				public void run() {
					String code = task.getScript(ScriptTriggers.TIMER, TaskSteps.START);
					if (code == null) return;
					String name = String.format("[%s:%s]", task.getName(), "Timer");
					
					Context cx = Context.enter();
					try {
						// Set version to JavaScript1.2 so that we get object-literal style
						// printing instead of "[object Object]"
						cx.setLanguageVersion(Context.VERSION_1_2);

						// Initialize the standard objects (Object, Function, etc.)
						// This must be done before scripts can be executed.
						ScriptableObject scope = new ImporterTopLevel(cx); //cx.initStandardObjects();
						scope.defineFunctionProperties( new String[] {"defineClass"}, Global.class, ScriptableObject.DONTENUM);
						ScriptableObject.putConstProperty(scope, "SC", SurgicalCenterDaemon.getInstance());
						ScriptableObject.putConstProperty(scope, "IFACES", InterfacesDaemon.getInstance());
						ScriptableObject.putConstProperty(scope, "EVENTS", EventsDaemon.getInstance());
						ScriptableObject.putConstProperty(scope, "TC", TaskController.this);
						ScriptableObject.putConstProperty(scope, "LOG", LOG);
						ScriptableObject.putConstProperty(scope, "HTM", HandsetTaskManager.getInstance());
						ScriptableObject.putConstProperty(scope, "SL", Spectralink.getInstance());
						ScriptableObject.putConstProperty(scope, "TAP", TapDaemon.getInstance());
						ScriptableObject.putConstProperty(scope, "FS", FreeSwitchController.getInstance());
						
						LOG.trace("[{}]: {}", name, code);
						Object result = null;
						try {
							cx.evaluateString(scope, Config.get("script.global"), "GLOBALS", 1, null);
							result = cx.evaluateString(scope, code, name, 1, null);
							LOG.trace("[{}] returned: {}", name, result);
						} catch (Exception e) {
							LOG.error("[" + result + "]", e);
						}
					} catch (Exception e) {
						LOG.error(name, e);
					} finally {
						Context.exit();
					}
				}
			};			
			timer = new Timer("Timer:" + (user == null ? task.getName() : user.toString()));
			timer.scheduleAtFixedRate(tt, task.getTimerInterval() * 1000, task.getTimerInterval() * 1000);			
		}
	}
	
	public Task getTask() { return task; }
	
	public void stepChange(EventSources source, String data, TaskSteps newStep) {
		listener.stepChange(new TaskStepChangeNotification(source, data, newStep, this));
	}

	private void processAfterScript(TaskSteps step) {
		String code = task.getScript(ScriptTriggers.AFTER, step);
		if (code == null) return;
		String name = String.format("[%s:%s]", task.getName(), step);
		
		Context cx = Context.enter();
		try {
			// Set version to JavaScript1.2 so that we get object-literal style
			// printing instead of "[object Object]"
			cx.setLanguageVersion(Context.VERSION_1_2);

			// Initialize the standard objects (Object, Function, etc.)
			// This must be done before scripts can be executed.
			ScriptableObject scope = new ImporterTopLevel(cx); //cx.initStandardObjects();
			scope.defineFunctionProperties( new String[] {"defineClass"}, Global.class, ScriptableObject.DONTENUM);
			ScriptableObject.putConstProperty(scope, "SC", SurgicalCenterDaemon.getInstance());
			ScriptableObject.putConstProperty(scope, "IFACES", InterfacesDaemon.getInstance());
			ScriptableObject.putConstProperty(scope, "EVENTS", EventsDaemon.getInstance());
			ScriptableObject.putConstProperty(scope, "TC", this);
			ScriptableObject.putConstProperty(scope, "LOG", LOG);
			ScriptableObject.putConstProperty(scope, "HTM", HandsetTaskManager.getInstance());
			ScriptableObject.putConstProperty(scope, "SL", Spectralink.getInstance());
			ScriptableObject.putConstProperty(scope, "TAP", TapDaemon.getInstance());
			ScriptableObject.putConstProperty(scope, "FS", FreeSwitchController.getInstance());
			
			LOG.trace("[{}]: {}", name, code);
			Object result = null;
			try {
				cx.evaluateString(scope, Config.get("script.global"), "GLOBALS", 1, null);
				result = cx.evaluateString(scope, code, name, 1, null);
				LOG.info("[{}] returned: {}", name, result);
			} catch (Exception e) {
				LOG.error("[" + result + "]", e);
			}
		} catch (Exception e) {
			LOG.error(name, e);
		} finally {
			Context.exit();
		}
	}

	public void processTask(TaskSteps step) {
		try {
			EventItem event = (EventItem) user;
			LOG.debug("Processing [{}@{}]", task.getName(), step);
			for (Action a : task.getActions(step)) {
				switch (a.getType()) {
				case EMAIL:
					break;
				case FS_CALL:
					break;
				case PAGER:
					if (SystemBootstrap.settings.isTapTransmitter()) {
						tapTasks.add(TapDaemon.getInstance().addEvent(
								(EventItem) user, (PagerTaskAction) a, task, step != TaskSteps.FINISH));
					}
					break;
				case RAULAND_EVENT:
					break;
				case SL_SMS:
					if (SystemBootstrap.settings.hasHandset()) {
						HandsetMessageAction hma = (HandsetMessageAction) a;
						HandsetTaskManager.getInstance().addMessage(hma, user);
					}
					break;
				case SL_TASK:
					if (SystemBootstrap.settings.hasHandset()) {
						HandsetTaskAction handsetTaskAction = (HandsetTaskAction) a;
				
						handsetTaskAction.setPriority(event.getEventType().getPriority());
						if (SystemBootstrap.settings.isSurgicalCenter()) {
							Surgery surgery = SurgicalCenterDaemon.getInstance().getSurgeryByBedId(event.getBed().getIdBed());
							if (surgery != null && surgery.isPriorityCleaning()) {
								handsetTaskAction.setPriority(EventType.MAX_PRIORITY);
							}
						}
						// FIXME
						handsetTasks.add(HandsetTaskManager.getInstance().addEvent(event, handsetTaskAction, this));
					}
					break;
				case SL_TEXTCALL:
					break;
				default:
					break;				
				}
			}
			if (step == TaskSteps.CREATE && event.isRestored()) {
				LOG.info("RESTORE: NOT CALLING processAfterScript(TaskSteps.CREATE)");
			} else {
				processAfterScript(step);
			}
		} catch (Exception e) {
			LOG.error("processTask", e);
		}
	}
	
	public void finishTask() {
		try {
			if (timer != null) {
				timer.cancel();
			}
			for (HandsetTask h : handsetTasks) {
				HandsetTaskManager.getInstance().removeEvent(h.getId());
			}
			for (TapTask t : tapTasks) {
				TapDaemon.getInstance().removeEvent(t.id);
			}
			for (int taskId : fsTasks) {
				FreeSwitchController.getInstance().removeTask(taskId);
			}
		} catch (Exception e) {
			LOG.error("finishTask", e);
		}
	}
	
	@Override
	public void response(HandsetTaskNotification notification) {				
		TaskSteps current = null;
		switch (notification.response) {
		case Spectralink.R_ACCEPT:
			current = TaskSteps.ACCEPT;
			break;
		case Spectralink.R_START:
			current = TaskSteps.START;
			break;
		case Spectralink.R_FINISH:
			current = TaskSteps.FINISH;
			break;
		default:
			return;
		}
		
		LOG.info("[{}:{}:{}:{}] HANDSET RESPONSE",
				current,
				notification.task.getSetup().getName(),
				notification.address,
				notification.response);
		
		if (task.getStepMode(current) == StepModes.ANY) {
			listener.stepChange(new TaskStepChangeNotification(EventSources.SL, notification.address, current, this));
		} else if (task.getStepMode(current) == StepModes.ALL) {
			HandsetTask ht = getPendingHandsetTask(current);
			if (ht == null) {
				listener.stepChange(new TaskStepChangeNotification(EventSources.SL, notification.address, current, this));
			} else {
				LOG.info("[{}:{}:{}:{}] THERE ARE PENDING TASKS [{}]",
						current,
						notification.task.getSetup().getName(),
						notification.address,
						notification.response,
						ht.getSetup().getName());
			}
		} else {
			TaskSteps next = getStepFromScript(current);
			if (next == TaskSteps.CREATE) {
				return;
			}
			listener.stepChange(new TaskStepChangeNotification(EventSources.SL, notification.address, next, this));
		}
	}
	
	private HandsetTask getPendingHandsetTask(TaskSteps step) {
		for (HandsetTask ht : handsetTasks) {
			switch (step) {
			case ACCEPT:
				if (ht.confirmed() < ht.getSetup().getMinMembers()) return ht;
				break;
			case FINISH:
				if (!ht.checkDone()) return ht;
				break;
			case START:
				if (ht.started() < ht.getSetup().getMinMembers()) return ht;
				break;
			default:
				break;			
			}
		}
		return null;
	}
	
	private TaskSteps getStepFromScript(TaskSteps current) {
		String code = task.getScript(ScriptTriggers.BEFORE, current);
		String name = String.format("[%s:%s]", task.getName(), current);
		TaskSteps step = TaskSteps.CREATE; // this is an invalid step
		
		if (code == null || code.trim().isEmpty()) return current;
		
		Context cx = Context.enter();
		try {
			// Set version to JavaScript1.2 so that we get object-literal style
			// printing instead of "[object Object]"
			cx.setLanguageVersion(Context.VERSION_1_2);

			// Initialize the standard objects (Object, Function, etc.)
			// This must be done before scripts can be executed.
			ScriptableObject scope = new ImporterTopLevel(cx); //cx.initStandardObjects();
			scope.defineFunctionProperties( new String[] {"defineClass"}, Global.class, ScriptableObject.DONTENUM);
			ScriptableObject.putConstProperty(scope, "SC", SurgicalCenterDaemon.getInstance());
			ScriptableObject.putConstProperty(scope, "IFACES", InterfacesDaemon.getInstance());
			ScriptableObject.putConstProperty(scope, "EVENTS", EventsDaemon.getInstance());
			ScriptableObject.putConstProperty(scope, "TC", this);
			ScriptableObject.putConstProperty(scope, "LOG", LOG);
			ScriptableObject.putConstProperty(scope, "HTM", HandsetTaskManager.getInstance());
			ScriptableObject.putConstProperty(scope, "SL", Spectralink.getInstance());
			ScriptableObject.putConstProperty(scope, "TAP", TapDaemon.getInstance());
			ScriptableObject.putConstProperty(scope, "FS", FreeSwitchController.getInstance());
			
			LOG.trace("[{}]: {}", name, code);
			Object result = null;
			try {
				cx.evaluateString(scope, Config.get("script.global"), "GLOBALS", 1, null);
				result = cx.evaluateString(scope, code, name, 1, null);
				LOG.info("[{}] returned: {}", name, result);
				step = TaskSteps.valueOf((String) result);
//				if (result == null) {
//					step = null;
//				} else {
//					step = TaskSteps.valueOf((String) result);
//				}
			} catch (Exception e) {
				LOG.error("[" + result + "]", e);
			}
		} catch (Exception e) {
			LOG.error(name, e);
		} finally {
			Context.exit();
		}
		
		return step;
	}

	public boolean validateTask() {
		TaskSteps result = getStepFromScript(TaskSteps.CREATE);
		return result == null || result == TaskSteps.CREATE;
	}
	
	public boolean checkDone() { return getPendingHandsetTask(TaskSteps.FINISH) == null; }

	public Object getUser() { return user; }
	
	public List<HandsetTask> getHandsetTasks() { return handsetTasks; }
	
	public List<ModelData> getHandsetTaskModels() {
		List<ModelData> models = new ArrayList<ModelData>();
		for (HandsetTask h : handsetTasks) {
			models.add(h.toModel());
		}
		return models.isEmpty() ? null : models;
	}
	
	public void addFreeSwitchTask(int retries, int timeout, String application, String ... args) 	{
		fsTasks.add(FreeSwitchController.getInstance().addTask(retries, timeout, application, args)); 
	}
	
}
