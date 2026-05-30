package com.sh.multitone.server.util;

import com.sh.multitone.shared.Alarm.AlarmTypes;

public class AlarmConnectionEmail extends AlarmEmail {
	public int retries;
	public int repeat;
	public long lastSentEmail = 0;
	public AlarmConnectionEmail(AlarmTypes type) {
		super(type);
//		if (!enabled)
//			return;
		String configKey = "alarm." + type.getKey();
		try {
			retries = Integer.parseInt(Config.get(configKey + ".retries"));
			repeat = Integer.parseInt(Config.get(configKey + ".repeat")) * 1000 * 60 * 60;
		} catch (Exception e) {
			enabled = false;
		}
	}

}