package com.sh.multitone.shared;

import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

import com.extjs.gxt.ui.client.data.BaseModel;
import com.sh.multitone.shared.task.HandsetTaskAction;
import com.sh.multitone.shared.task.Task;
import com.sh.multitone.shared.task.Task.TaskSteps;

public class TransportSetup implements Serializable {

	private static final long serialVersionUID = 1L;
	
	public static final int MAX_PRIORITY = 20;

	public BaseModel alarm = new BaseModel();
	public HandsetTaskAction ta = new HandsetTaskAction();
	public Map<TaskSteps,String> scripts = new HashMap<Task.TaskSteps, String>();
	public int prioritySeconds;
	public TransportSetup() { }

}
