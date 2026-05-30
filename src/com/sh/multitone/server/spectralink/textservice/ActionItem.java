package com.sh.multitone.server.spectralink.textservice;

import org.mozilla.javascript.ScriptableObject;
import org.mozilla.javascript.annotations.JSGetter;

public class ActionItem extends ScriptableObject {
		private static final long serialVersionUID = 1L;

		private Object data;
		private String text;
		private ItemAction action;
		public ActionItem() { }
		public ActionItem(String text, Object data, ItemAction action) {
			this.text = text;
			this.action = action;
			this.data = data;
		}
		@JSGetter
		public String getText() {return text;}
		@JSGetter
		public ItemAction getAction() {return action;}
		@JSGetter
		public Object getData() {return data;}
		
		@Override
		public Object getDefaultValue(Class<?> typeHint) { return toString(); }

		@Override
		public String getClassName() { return "ActionItem"; }
	}