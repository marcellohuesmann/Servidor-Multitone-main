package com.sh.multitone.server.mobile.model;

import com.sh.multitone.server.spectralink.Spectralink;

public class TaskRequest {
	static class Request {
		private int id;
		private String response;
		private int rejection;
		private int obstacle;
	}
	private Request task;
	public int getResponse() { 
		if ("ACCEPT".equals(task.response)) {
			return Spectralink.R_ACCEPT;
		} else if ("REJECT".equals(task.response)) {
			return Spectralink.R_REJECT;
		} else if ("START".equals(task.response)) {
			return Spectralink.R_START;
		} else if ("FINISH".equals(task.response)) {
			return Spectralink.R_FINISH;
		} else {
			return Spectralink.R_NONE;
		}
	}
	public int getRejection() { return task.rejection; }
	public int getObstacle() { return task.obstacle; }
	public int getTaskId() { return task.id; }
	public void finish() { task.response = "FINISH"; }	
}
