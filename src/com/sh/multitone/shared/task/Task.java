package com.sh.multitone.shared.task;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.data.ModelData;

public class Task implements Serializable {
	private static final long serialVersionUID = 1L;
	
	public enum TaskSources { EVENT, TRANSPORT, HANDSET_SENSOR, HANDSET_ALARM }
	
	public enum TaskSteps {
		CREATE(1, "Criação"),
		ACCEPT(2, "Aceite"),
		START(3, "Início"),
		FINISH(4, "Término");
		public final int id;
		public final String desc;
		TaskSteps(int id, String desc) { this.id = id; this.desc = desc; }
		public static TaskSteps fromId(int id) {
			for (TaskSteps s : TaskSteps.values()) {
				if (s.id == id) return s;
			}
			return null;
		}
	}
	
	public enum StepModes {
		ALL(1, "Todas sub-tarefas"),
		ANY(2, "1ª sub-tarefa"),
		SCRIPT(3, "Controlado por script");
		public final int id;
		public final String desc;
		StepModes(int id, String desc) { this.id = id; this.desc = desc; }
		public static StepModes fromId(int id) {
			for (StepModes s : StepModes.values()) {
				if (s.id == id) return s;
			}
			return null;
		}
	}
	
	public enum RaulandCancelModes {
		FINISH_TASK("Finalizar tarefa no cancelamento"), CANCEL_IGNORE("Ignorar cancelamento"), WAIT_CANCEL("Aguardar cancelamento");
		public final String desc;
		RaulandCancelModes(String desc) { this.desc = desc; }
	}
	
	public enum ScriptTriggers { BEFORE, AFTER, TIMER }
	
	private int id;
	private String name;
	private String remarks;	
	private RaulandCancelModes raulandMode = RaulandCancelModes.FINISH_TASK;	
	private boolean allowDuplicates;
	private int timerInterval;

	private Map<TaskSteps,List<Action>> actions = new LinkedHashMap<TaskSteps,List<Action>>();
	private Map<TaskSteps,StepModes> steps = new LinkedHashMap<TaskSteps, StepModes>();
	private Map<ScriptTriggers, Map<TaskSteps,String>> scriptMap = new LinkedHashMap<ScriptTriggers, Map<TaskSteps, String>>();
	
	public Task() {
		for (ScriptTriggers t : ScriptTriggers.values()) {
			scriptMap.put(t, new LinkedHashMap<TaskSteps, String>());
		}
		scriptMap.get(ScriptTriggers.AFTER).put(TaskSteps.CREATE, null);
		scriptMap.get(ScriptTriggers.AFTER).put(TaskSteps.ACCEPT, null);
		scriptMap.get(ScriptTriggers.AFTER).put(TaskSteps.START, null);
		scriptMap.get(ScriptTriggers.AFTER).put(TaskSteps.FINISH, null);
		
		scriptMap.get(ScriptTriggers.BEFORE).put(TaskSteps.CREATE, null);
		scriptMap.get(ScriptTriggers.BEFORE).put(TaskSteps.ACCEPT, null);
		scriptMap.get(ScriptTriggers.BEFORE).put(TaskSteps.START, null);
		scriptMap.get(ScriptTriggers.BEFORE).put(TaskSteps.FINISH, null);
		
		scriptMap.get(ScriptTriggers.TIMER).put(TaskSteps.START, null);		
		
		actions.put(TaskSteps.CREATE, new ArrayList<Action>());
		actions.put(TaskSteps.ACCEPT, new ArrayList<Action>());
		actions.put(TaskSteps.START, new ArrayList<Action>());
		actions.put(TaskSteps.FINISH, new ArrayList<Action>());
		
		steps.put(TaskSteps.CREATE, StepModes.SCRIPT);
		steps.put(TaskSteps.ACCEPT, StepModes.ALL);
		steps.put(TaskSteps.START, StepModes.ALL);
		steps.put(TaskSteps.FINISH, StepModes.ALL);
	}
	
	public List<Action> getActions(TaskSteps s) { return actions.get(s); }
	public StepModes getStepMode(TaskSteps s) { return steps.get(s); }
	public void setStepMode(TaskSteps s, StepModes mode) { steps.put(s, mode); }
	public String getScript(ScriptTriggers trigger, TaskSteps s) {
		Map<TaskSteps, String> map = scriptMap.get(trigger);
		return map == null ? null : map.get(s);
	}
	public void setScript(ScriptTriggers trigger, TaskSteps s, String script) {
		Map<TaskSteps, String> map = scriptMap.get(trigger);
		if (map == null) {
			map = new LinkedHashMap<Task.TaskSteps, String>();
			scriptMap.put(trigger, map);
		}
		map.put(s, script);
	}
	
	public int getId() { return id; }
	public void setId(int id) { this.id = id; }
	public String getName() { return name; }
	public void setName(String name) { this.name = name; }
	public String getRemarks() { return remarks; }
	public void setRemarks(String remarks) { this.remarks = remarks; }
	public RaulandCancelModes getRaulandMode() { return raulandMode; }
	public void setRaulandMode(RaulandCancelModes raulandMode) { this.raulandMode = raulandMode; }
	public void setScriptMap(Map<ScriptTriggers, Map<TaskSteps, String>> scriptMap) { 
		if (scriptMap == null) { 
			scriptMap = new LinkedHashMap<ScriptTriggers, Map<TaskSteps, String>>();;
			for (ScriptTriggers t : ScriptTriggers.values()) {
				scriptMap.put(t, new LinkedHashMap<TaskSteps, String>());
			}
		}
		this.scriptMap = scriptMap;
				
	}
	public Map<ScriptTriggers, Map<TaskSteps, String>> getScriptMap() { return scriptMap; }
	public int getTimerInterval() { return timerInterval; } 
	public void setTimerInterval(int timerInterval) { this.timerInterval = timerInterval; }

	public ModelData toModel() {
		BaseModel m = new BaseModel();
		m.set("id_task", id);
		m.set("task", name);
		m.set("remarks", remarks);
		m.set("t", this);
		return m;
	}
	
	@Override 
	public String toString() {
		return id + ":" + name;
	}

	public void setAllowDuplicates(boolean allowDuplicates) { this.allowDuplicates = allowDuplicates; }
	public boolean isAllowDuplicates() { return allowDuplicates; }


}
