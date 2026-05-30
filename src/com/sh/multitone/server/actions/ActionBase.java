package com.sh.multitone.server.actions;

import org.mozilla.javascript.Callable;
import org.mozilla.javascript.Context;
import org.mozilla.javascript.ImporterTopLevel;
import org.mozilla.javascript.NativeJSON;
import org.mozilla.javascript.Scriptable;
import org.mozilla.javascript.ScriptableObject;
import org.mozilla.javascript.tools.shell.Global;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class ActionBase {

	private static final Logger LOG = LoggerFactory.getLogger(ActionBase.class.getName());

	final String name;
	final String args;
	final String code;
	
	public ActionBase(String name, String args, String code) {
		this.name = name;
		this.args = args;
		this.code = code;
	}
	
	
	public void run() {
		Context cx = Context.enter();
		try {
			// Set version to JavaScript1.2 so that we get object-literal style
			// printing instead of "[object Object]"
			cx.setLanguageVersion(Context.VERSION_1_2);

			// Initialize the standard objects (Object, Function, etc.)
			// This must be done before scripts can be executed.
			ScriptableObject scope = new ImporterTopLevel(cx); //cx.initStandardObjects();
			scope.defineFunctionProperties( new String[] {"defineClass"}, Global.class, ScriptableObject.DONTENUM);
			LOG.debug("ARGS: {}", args);
			Object jsargs = null;
			try {
				jsargs = NativeJSON.parse(cx, scope, args, new Callable() {
		            @Override
		            public Object call(Context context, Scriptable scriptable, Scriptable scriptable1, Object[] objects) {
		                return objects[1];
		            }
		        });
			} catch (Exception e) {
				LOG.error("Arguments {} parse error: {}", args, e.getMessage());				
			}
			ScriptableObject.putConstProperty(scope, "ARGS", jsargs);
			setContextProperties(scope);
			LOG.trace("SCRIPT: {}", code);
			Object result = cx.evaluateString(scope, code, name, 1, null);

			LOG.info("Script returned: {}", result);
		} catch (Exception e) {
			LOG.error("{}: {}", name, e);
		} finally {
			Context.exit();
		}
	}

	protected void setContextProperties(ScriptableObject scope) { 
		ScriptableObject.putConstProperty(scope, "SELF", this);
		ScriptableObject.putConstProperty(scope, "LOG", LOG);		
//		ScriptableObject.defineClass(scope, ActionItem.class);
	}

}
