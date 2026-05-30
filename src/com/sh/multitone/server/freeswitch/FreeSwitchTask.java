package com.sh.multitone.server.freeswitch;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.sh.multitone.server.freeswitch.EslPool.EslApi;
import com.sh.multitone.server.freeswitch.EslPool.EslResult;

public class FreeSwitchTask {
	private static final Logger LOG = LoggerFactory.getLogger(FreeSwitchTask.class.getName());
	
	public enum TaskStates { PENDING, RUNNING, FINISHED, FAILED; }
	
	private int id;
	private String application;
	private List<String> args = new ArrayList<String>();
	private TaskStates state;
	private long stateTime;
	private int retries;
	private int retryTimeout;
	private String lastError;
	
	public FreeSwitchTask(int id, int retries, int retryTimeout, String app, String ... args) {
		this.id = id;
		this.application = app;
		this.args.addAll(Arrays.asList(args));
		this.retries = retries;
		this.retryTimeout = retryTimeout;
		this.state = TaskStates.PENDING;
		this.stateTime = 0;
		this.lastError = "";
	}
	
	public int getId() { return id; }	
	public String getApplication() { return application; }	
	public List<String> getArgs() { return args; }	
	public int getRetries() { return retries; }	
	public int getRetryTimeout() { return retryTimeout; }	
	public TaskStates getState() { return state; }
	public long getStateTime() { return stateTime; }	
	public String getLastError() { return lastError; }
	
	public boolean isPending() {
		return state == TaskStates.PENDING && (stateTime == 0 || (System.currentTimeMillis() - stateTime) > retryTimeout * 1000);
	}

	public boolean run() {
		try {
			String cmdline = application + " " + id;
			for (String a : args) {
				cmdline += " " + a;
			}
			EslResult res = EslPool.execute(new EslApi("jsrun", cmdline));
			state = res.isSuccess() ? TaskStates.RUNNING : TaskStates.FAILED;
			stateTime = System.currentTimeMillis();
			return state == TaskStates.RUNNING;
		} catch (Exception e) {
			LOG.error("run", e);
			return false;
		}
	}
	
	public void setLastError(String lastError) {
		this.lastError = lastError;
		if (retries != -1) {
			if (--retries == 0) {
				state = TaskStates.FAILED;
			} else {
				state = TaskStates.PENDING;
				stateTime = System.currentTimeMillis();
			}
		} else {
			state = TaskStates.PENDING;
			stateTime = System.currentTimeMillis();
		}
	}
}
