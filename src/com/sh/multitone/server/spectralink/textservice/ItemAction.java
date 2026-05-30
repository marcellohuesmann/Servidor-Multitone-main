package com.sh.multitone.server.spectralink.textservice;

import org.mozilla.javascript.ScriptableObject;
import org.mozilla.javascript.annotations.JSFunction;

public class ItemAction extends ScriptableObject {
	private static final long serialVersionUID = 1L;
	public ItemAction() { }
	@JSFunction
	public void execute(Menu menu, ActionItem item) {}

	@Override
	public String getClassName() { return "ItemAction"; }
}