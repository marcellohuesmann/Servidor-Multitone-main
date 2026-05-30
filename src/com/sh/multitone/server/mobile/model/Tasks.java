package com.sh.multitone.server.mobile.model;

import java.util.ArrayList;
import java.util.List;

import com.sh.multitone.server.mobile.MobileTaskManager;

public class Tasks {
	private static final MobileTaskManager MTM = MobileTaskManager.getInstance();
	
	private List<Task> tasks = new ArrayList<>();
	public Tasks(String address) {
		tasks.addAll(MTM.getTaskCurrentStep(address));
	}
}
