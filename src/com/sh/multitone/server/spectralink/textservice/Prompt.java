package com.sh.multitone.server.spectralink.textservice;

import org.mozilla.javascript.ScriptableObject;
import org.mozilla.javascript.annotations.JSFunction;
import org.mozilla.javascript.annotations.JSGetter;
import org.mozilla.javascript.annotations.JSSetter;

public class Prompt extends ScriptableObject { 
	private static final long serialVersionUID = 1L;
	
	private String prompt;
	private String mode;
	
	public Prompt() { }
	public Prompt(String prompt, String mode) {
		this.prompt = prompt;
		this.mode = mode;
	}
	
	@JSGetter
	public String getPrompt() { return prompt; }
	@JSSetter
	public void setPrompt(String prompt) { this.prompt = prompt; }
	@JSGetter
	public String getMode() { return mode; }
	@JSSetter
	public void setMode(String mode) { this.mode = mode; }
	@JSFunction
	public void text(String text) {} // To be overriden

	@Override
	public Object getDefaultValue(Class<?> typeHint) { return toString(); }

	@Override
	public String getClassName() { return "Prompt"; }
}