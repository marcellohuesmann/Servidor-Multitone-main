package com.sh.multitone.server.mobile.model;

import java.util.Map;

import com.sh.multitone.server.daemons.EventsDaemon.EventItem;
import com.sh.multitone.shared.task.HandsetTaskAction.ResponseModes;
import com.sh.multitone.shared.task.Task.TaskSteps;

@SuppressWarnings("unused")
public class Task {
	public enum TaskTypes { EVENT, TRANSPORT }
	private int id;
	private TaskTypes type;
	private String name;
	private String location;
	private int priority;
	private TaskSteps step;
	private long stepTime;
	private String icon;
	private String sound;
	private Map<Integer, String> rejections;
	private Map<Integer, String> obstacles;
	private Long notificationTime;
	private Event event;
	private Transport transport;
	private boolean allowCancelAccept;
	private ResponseModes responseModes;
	public void setId(int id) { this.id = id; }
	public void setName(String name) { this.name = name; }
	public void setLocation(String location) { this.location = location; }
	public void setPriority(int priority) { this.priority = priority; }
	public void setStep(TaskSteps step) { this.step = step; }
	public void setStepTime(long stepTime) { this.stepTime = stepTime; }
	public long getStepTime() {return stepTime; }
	public void setIcon(String icon) { this.icon = icon; }
	public void setSound(String sound) { this.sound = sound; }
	public void setRejections(Map<Integer, String> rejections) { this.rejections = rejections; }
	public void setObstacles(Map<Integer, String> obstacles) { this.obstacles = obstacles; }
	public void setNotificationTime(long notificationTime) { this.notificationTime = notificationTime; }
	public void setEvent(EventItem event) { this.event = new Event(event); type = TaskTypes.EVENT; }
	public void setTransport(com.sh.multitone.server.daemons.TransportsDaemon.Transport transport) { this.transport = new Transport(transport); type = TaskTypes.TRANSPORT;}
	public void setAllowCancelAccept(boolean allowCancelAccept) { this.allowCancelAccept = allowCancelAccept; }
	public void setResponseModes(ResponseModes responseModes) { this.responseModes = responseModes; }
}
