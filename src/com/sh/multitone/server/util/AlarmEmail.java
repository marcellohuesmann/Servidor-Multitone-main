package com.sh.multitone.server.util;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

import com.extjs.gxt.ui.client.data.BaseModel;
import com.sh.multitone.server.SystemBootstrap;
import com.sh.multitone.shared.Alarm.AlarmTypes;

public class AlarmEmail {
	public boolean enabled;
	public String to;
	public String cc;
	public String bcc;
	public String subject;
	public String subjectRestore;
	public String text;
	public String textRestore;
	public AlarmTypes type;

	public AlarmEmail(AlarmTypes type) {
		this.type = type;		
		String configKey = "alarm." + type.getKey();
		try {
			enabled = Boolean.parseBoolean(Config.get(configKey + ".enabled"));
			if (!enabled) return;
			to = Config.get(configKey + ".to");
			cc = Config.get(configKey + ".cc");
			bcc = Config.get(configKey + ".bcc");
			subject = Config.get(configKey + ".subject");
			subjectRestore = Config.get(configKey + ".subject_restore");
			try {
				text = "";
				for (String l : Files.readAllLines(Paths.get(SystemBootstrap.contextPath + type.getKey() + ".txt"), StandardCharsets.ISO_8859_1))
					text += l + "\n";
			} catch (IOException e) {
			}
			
			try {
				textRestore = "";
				for (String l : Files.readAllLines(Paths.get(SystemBootstrap.contextPath + type.getKey() + "_restore.txt"), StandardCharsets.ISO_8859_1))
					textRestore += l + "\n";
			} catch (IOException e) {
			}			
			
		} catch (Exception e) {
			enabled = false;
		}
	}
	
	public AlarmEmail(AlarmTypes type, BaseModel model) {
		this.type = type;
		try {
			enabled = model.get("enabled");
			if (!enabled) return;
			to = model.get("to");
			cc = model.get("cc");
			bcc = model.get("bcc");
			subject = model.get("subject");
			subjectRestore = model.get("subject_restore");
			text = model.get("text");
			textRestore = model.get("text_restore");
		} catch (Exception e) {
			enabled = false;
		}
	}
	
	public AlarmEmail(String configKey, AlarmTypes type) {
		this.type = type;		
		try {
			enabled = Boolean.parseBoolean(Config.get(configKey + ".enabled"));
			if (!enabled) return;
			to = Config.get(configKey + ".to");
			cc = Config.get(configKey + ".cc");
			bcc = Config.get(configKey + ".bcc");
			subject = Config.get(configKey + ".subject");
			subjectRestore = Config.get(configKey + ".subject_restore");
			text = Config.get(configKey + ".text");
			textRestore = Config.get(configKey + "text_restore");			
		} catch (Exception e) {
			enabled = false;
		}
	}

}