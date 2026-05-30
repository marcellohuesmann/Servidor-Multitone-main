package com.sh.multitone.server.util;

import org.apache.commons.lang3.time.StopWatch;

public class ElapsedChecker {
	private StopWatch watch = new StopWatch();
	private long timeout = 0;
	public ElapsedChecker(long timeout) { this.timeout = timeout; }
	public boolean isTimeout() { return watch.isSuspended() ? false : watch.isStopped() || watch.getTime() >= timeout; }
	public void pause() { 
		if (watch.isStopped()) watch.start();
		watch.suspend();
	}
	
	public void restart() { watch.reset(); watch.start(); }
}