package com.sh.multitone.server.mobile.model;

@SuppressWarnings("unused")
public class PauseRequestResult {
	static class Result {
		private String result;
		private String message;
		private Long current;
		private Long last;
	}
	private Result pause = new Result();
	public PauseRequestResult(String message, Long current, Long last) {
		pause.result = message == null ? "SUCCESS" : "ERROR";
		pause.message = message;
		pause.current = current == null ? 0 : current;
		pause.last = last == null ? 0 : last;
	}
}
