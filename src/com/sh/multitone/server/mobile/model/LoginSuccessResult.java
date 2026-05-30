package com.sh.multitone.server.mobile.model;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.sh.multitone.server.mobile.MobileHandset;
import com.sh.multitone.server.mobile.MobileTaskManager;
import com.sh.multitone.shared.StaffGroup;
import com.sh.multitone.shared.StaffMember;

@SuppressWarnings("unused")
public class LoginSuccessResult {
	private static final MobileTaskManager MTM = MobileTaskManager.getInstance();
	
	static class Result {
		private String result = "SUCCESS";
		private long serverTime = System.currentTimeMillis();
		private String role = "OPER";
		private Agent agent = new Agent();
		private List<Task> tasks = new ArrayList<>();
		
		public Result(MobileHandset handset) {
			StaffMember staffMember = handset.getStaffMember();
			agent.setId(staffMember.getIdStaff());
			agent.setName(staffMember.getStaff());
			for (StaffGroup sg : staffMember.getStaffGroups()) {
				agent.getGroups().add(new Group(sg));
			}
			agent.getPause().setCurrent(staffMember.getPauseLimit() == null ? 0 : staffMember.getPauseLimit());
			agent.getPause().setLast(0); 
			
			tasks.addAll(MTM.getTaskCurrentStep(handset.getAddress()));
		}
		
	}

	private Result login;
	private Result serverLogin;
	private transient boolean server;
	public LoginSuccessResult(MobileHandset handset, boolean server) {
		this.server = server;
		if (server) {
			serverLogin = new Result(handset);
		} else {
			login = new Result(handset);
		}
	}
	
	public void addPause(int minute) { 
		if (server) {
			serverLogin.agent.getPause().getMinutes().add(minute);
		} else {
			login.agent.getPause().getMinutes().add(minute);
		}
	};
	
}
