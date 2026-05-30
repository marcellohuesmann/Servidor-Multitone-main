package com.sh.multitone.client;

import java.util.HashMap;
import java.util.Map;

import com.google.gwt.core.client.GWT;

public class TokenInfo {
	private String token;
	private Map<String,String> args = new HashMap<String,String>();
	public TokenInfo(String url) {
		if (url == null)
			url = "";
		
		int pos = url.indexOf('?');
		if (pos == -1) {
			token = url;
			return;
		}

		try {
			token = url.substring(0, pos);
			
			String arguments = url.substring(pos+1);
			if (arguments.isEmpty())
				return;
			
			String[] keyValues = arguments.split("&");
			for (int i = 0; i < keyValues.length; i++) {
				String[] kv = keyValues[i].split("=");
				String k = kv[0];
				String v = kv[1];
				args.put(k, v);
			}			
		} catch (Exception e) {
			GWT.log(e.toString());
		}
		
	}
	public String getToken() {
		return token;
	}
	
	public Map<String,String> getArgs() {
		return args;
	}
}