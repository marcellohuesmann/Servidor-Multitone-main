package com.sh.multitone.server.daemons;

import java.util.Calendar;
import java.util.Date;
import java.util.Timer;
import java.util.TimerTask;

public class DailyRunnerDaemon {
	private final Runnable dailyTask;
	private final String runThreadName;
	private int hour;
	private Timer timer;

	public DailyRunnerDaemon(int hour, Runnable dailyTask, String runThreadName) 	{
		this.dailyTask = dailyTask;
		this.hour = hour;
		this.runThreadName = runThreadName;
	}

	public int getHour() {return hour;}
	public void setHour(int hour) {this.hour = hour;}
	
	public void start() {
		startTimer();
	}

	public void stop() {
		if (timer != null) {
			timer.cancel();
			timer.purge();
		}
	}
	
	private void startTimer() {
		timer = new Timer(runThreadName, true); 
		timer.schedule(new TimerTask()
		{
			@Override
			public void run()
			{
				dailyTask.run();
				startTimer();
			}
		}, getNextRunTime());
	}


	private Date getNextRunTime() {
		Calendar startTime = Calendar.getInstance();
		Calendar now = Calendar.getInstance();
		startTime.set(Calendar.HOUR_OF_DAY, hour);
		startTime.set(Calendar.MINUTE, 0);
		startTime.set(Calendar.SECOND, 0);
		startTime.set(Calendar.MILLISECOND, 0);

		if(startTime.before(now) || startTime.equals(now))
		{
			startTime.add(Calendar.DATE, 1);
		}

		return startTime.getTime();
	}
}