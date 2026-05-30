package com.sh.multitone.client;

import com.extjs.gxt.ui.client.widget.form.TextField;
import com.google.gwt.regexp.shared.MatchResult;
import com.google.gwt.regexp.shared.RegExp;

public class TimeField extends TextField<String> {
	private final static String PATTERN = "^:?((\\d{1,2})\\:)?(\\d+)$";
	
	public TimeField() {
		setAutoValidate(true);
		setRegex(PATTERN);
		setTitle("MM:SS ou segundos");
		getMessages().setRegexText(getTitle());
	}
	
	public void setSeconds(int seconds) {
		setValue(Tools.formatElapsedTime((long) seconds));
	}
	
	public int getSeconds() {
		RegExp rx = RegExp.compile(PATTERN);
		MatchResult matcher = rx.exec(getValue());
		if (matcher == null || matcher.getGroupCount() != 4) return 0;
		int m = 0;
		int s = 0;
		try { m = Integer.parseInt(matcher.getGroup(2)); } catch (Exception e) { }
		try { s = Integer.parseInt(matcher.getGroup(3)); } catch (Exception e) { }
		return m*60 + s;		
	}
}
