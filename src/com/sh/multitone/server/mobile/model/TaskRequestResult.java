package com.sh.multitone.server.mobile.model;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.sh.multitone.server.mobile.MobileHandset;
import com.sh.multitone.server.mobile.MobileTaskManager;
import com.sh.multitone.shared.StaffGroup;
import com.sh.multitone.shared.StaffMember;

@SuppressWarnings("unused")
public class TaskRequestResult {
	private static final MobileTaskManager MTM = MobileTaskManager.getInstance();
	
	static class Result {
		private int id;
		private String result;
		String message;
		private List<Task> tasks = new ArrayList<>();
		
		public Result(String address, int id, String message) {
			this.id = id;
			this.result = message == null ? "SUCCESS" : "ERROR";
			this.message = message;
			tasks.addAll(MTM.getTaskCurrentStep(address));
		}
		
	}

	private Result task;

	public TaskRequestResult(String address, int id, String message) {
		task = new Result(address, id, message);
	}
	
}
