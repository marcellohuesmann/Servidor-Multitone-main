package com.sh.multitone.server.handset;



public class HandsetTaskUserObject {	
	public static class HandsetTaskNotification {
		public final HandsetTask task;
		public final String address;
		public final int response;
		public HandsetTaskNotification(HandsetTask e, String address, int step, int response) {
			this.task = e;
			this.address = address;
			this.response = response;
		}
	}
	
	public interface HandsetTaskEventListener {
		public void response(HandsetTaskNotification notification);
	}	

	public final HandsetTaskEventListener listener;
	public HandsetTaskUserObject(HandsetTaskEventListener listener) {this.listener = listener;}
}
