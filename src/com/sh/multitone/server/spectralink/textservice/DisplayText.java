package com.sh.multitone.server.spectralink.textservice;

import java.util.HashMap;
import java.util.Map;

import org.mozilla.javascript.ScriptableObject;
import org.mozilla.javascript.annotations.JSFunction;
import org.mozilla.javascript.annotations.JSGetter;
import org.mozilla.javascript.annotations.JSSetter;

import com.sh.multitone.server.spectralink.Spectralink;

public class DisplayText extends ScriptableObject {
	private static final long serialVersionUID = 1L;
	
	private Menu parent;
	private String text;
	private Map<String, ItemAction> actions = new HashMap<String, ItemAction>();

	public DisplayText() { }
	public DisplayText(Menu parent, String text) {
		this.parent = parent;
		this.text = text;
	}
	@JSFunction
	public void setAction(String key, ItemAction action) {actions.put(key, action);}
	@JSSetter
	public void setText(String text) { this.text = text; }
	@JSGetter
	public String getText() {return text;};
	@JSGetter
	public int getSetup() {
		int ss = Spectralink.TC;
		if (actions.containsKey("left")) {
			ss |= Spectralink.DLA | Spectralink.LAE;
		}
		if (actions.containsKey("right")) {
			ss |= Spectralink.DRA | Spectralink.RAE;
		}
		return ss;
	}
	@JSFunction
	public void key(String key) {
		ItemAction action = actions.get(key);
		if (action == null) return;
		action.execute(parent, null);
	}
	@Override
	public String getClassName() { return "DisplayText"; }
}