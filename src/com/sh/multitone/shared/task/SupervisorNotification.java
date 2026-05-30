package com.sh.multitone.shared.task;

import java.io.Serializable;

import com.extjs.gxt.ui.client.data.BaseModel;
import com.sh.multitone.shared.task.HandsetTaskSupervisor.Checks;

public class SupervisorNotification implements Serializable {
	private static final long serialVersionUID = 1L;
	private HandsetScreen handsetScreen;
	private BaseModel email;
	public SupervisorNotification() { }
	public SupervisorNotification(Checks sp) {
		handsetScreen = new HandsetScreen(sp.desc, 1);
		
		email = new BaseModel();
		email.set("enabled", false);
		email.set("to", null);
		email.set("cc", null);
		email.set("bcc", null);
		email.set("subject", null);
		email.set("subject_restore", null);
		email.set("text", null);
		email.set("text_restore", null);
	}
	public HandsetScreen getScreen() { return handsetScreen; }
	public BaseModel getEmail() { return email; }
}