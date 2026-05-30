package com.sh.multitone.server.spectralink.textservice;

import org.mozilla.javascript.ScriptableObject;
import org.mozilla.javascript.annotations.JSFunction;

public class MenuQuery extends ScriptableObject {
	private static final long serialVersionUID = 1L;
	
	public MenuQuery() { }
	
	@JSFunction
	public void query(Menu menu) {}

	@Override
	public Object getDefaultValue(Class<?> typeHint) { return toString(); }
	
	@Override
	public String getClassName() { return "MenuQuery"; }
}