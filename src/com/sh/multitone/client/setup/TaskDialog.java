package com.sh.multitone.client.setup;

import com.extjs.gxt.ui.client.widget.Dialog;
import com.sh.multitone.shared.task.Action;
import com.sh.multitone.shared.task.Task.TaskSteps;

public abstract class TaskDialog extends Dialog {
	protected boolean saved;
	protected TaskSteps step;
	protected Action copy;
	protected TaskDialog(Action action, TaskSteps step) { };
	protected TaskDialog(TaskSteps step) { this.step = step; }
	public boolean isSaved() { return saved; }
	public Action getAction() { return copy; }
}
