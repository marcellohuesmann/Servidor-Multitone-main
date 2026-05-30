package com.sh.multitone.server.spectralink.textservice;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

import org.mozilla.javascript.Callable;
import org.mozilla.javascript.Context;
import org.mozilla.javascript.ImporterTopLevel;
import org.mozilla.javascript.NativeJSON;
import org.mozilla.javascript.Scriptable;
import org.mozilla.javascript.ScriptableObject;
import org.mozilla.javascript.tools.shell.Global;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.sh.multitone.server.daemons.EventsDaemon;
import com.sh.multitone.server.daemons.InterfacesDaemon;
import com.sh.multitone.server.daemons.TransportsDaemon;
import com.sh.multitone.server.handset.HandsetTaskManager;
import com.sh.multitone.server.spectralink.Spectralink;
import com.sh.multitone.server.spectralink.SpectralinkRequest;
import com.sh.multitone.server.spectralink.manager.SpectralinkTaskManager;
import com.sh.multitone.server.surgery.SurgicalCenterDaemon;
import com.sh.multitone.server.util.DbUtils;
import com.sh.multitone.server.util.Tools;
import com.sh.multitone.shared.TextApplication;
import com.sh.multitone.shared.TextCall;

public class TextService {	
	private static final Logger LOG = LoggerFactory.getLogger(TextService.class.getName());
	public static final int MAX_ITEMS = 7;
	public static final int ITEM_LENGTH = 15;
		
	private int callId;
	private String from;
	private String to;
	private SpectralinkRequest request;
	private Menu currentMenu;
	private DisplayText currentDisplay;
	private Prompt currentPrompt;
	private TextCall tc;
	private TextApplication ta;
	private long lastInteraction = System.currentTimeMillis();
	
	public TextService() { }
	
	public TextService(int callId, String from, String to) {			
		this.callId = callId;
		this.from = from;
		this.to = to;
		
		tc = getSetup(to);
		if (tc == null) {
			LOG.error("[{}:{}:{}] INVALID DESTINATION", from, to, callId);
			return;
		}
		
		ta = getApplication(tc);
		if (ta == null) {
			LOG.error("[{}:{}:{}] INVALID APPLICATION ID: {}", from, to, callId, tc.getTextApplicationId());
			return;
		}
		LOG.info("[{}:{}:{}:{}] NEW TEXT CALL", from, to, callId, ta);
		request = Spectralink.getInstance().callAccept(callId);
		if (!request.isClear()) {
			return;
		}
		LOG.info("[{}:{}:{}:{}] ACCEPT: {}", from, to, callId, ta, request);		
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
//			ScriptableObject.defineClass(scope, ActionItem.class);
//			ScriptableObject.defineClass(scope, DisplayText.class);
//			ScriptableObject.defineClass(scope, ItemAction.class);
//			ScriptableObject.defineClass(scope, Menu.class);
//			ScriptableObject.defineClass(scope, MenuQuery.class);
//			ScriptableObject.defineClass(scope, Prompt.class);
			ScriptableObject.putConstProperty(scope, "SC", SurgicalCenterDaemon.getInstance());
			ScriptableObject.putConstProperty(scope, "TS", this);
			ScriptableObject.putConstProperty(scope, "HTM", HandsetTaskManager.getInstance());	
			ScriptableObject.putConstProperty(scope, "SL", Spectralink.getInstance());
			ScriptableObject.putConstProperty(scope, "EVENTS", EventsDaemon.getInstance());
			ScriptableObject.putConstProperty(scope, "IFACES", InterfacesDaemon.getInstance());
			ScriptableObject.putConstProperty(scope, "TRANSPORTS", TransportsDaemon.getInstance());
			ScriptableObject.putConstProperty(scope, "LOG", LOG);
			LOG.trace("ARGS: {}", tc.getArguments());
			Object args = null;
			try {
				if (tc.getArguments() != null && !tc.getArguments().isEmpty()) {
					args = NativeJSON.parse(cx, scope, tc.getArguments(), new Callable() {
			            @Override
			            public Object call(Context context, Scriptable scriptable, Scriptable scriptable1, Object[] objects) {
			                return objects[1];
			            }
			        });
				}
			} catch (Exception e) {
				LOG.error("Arguments parse error: {}", e.getMessage());				
			}
			ScriptableObject.putConstProperty(scope, "ARGS", args);
			LOG.trace("SCRIPT: {}", ta.getCode());
			Object result = cx.evaluateString(scope, ta.getCode(), ta.toString(), 1, null);

			LOG.info("Script returned: {}", result);
		} catch (Exception e) {
			LOG.error(ta.toString(), e);
			sendRelease();
		} finally {
			Context.exit();
		}
	}

	public String getFrom() { return from;}
	
	public int getCallId() { return callId; }
	
	public void sendRelease() {
		lastInteraction = System.currentTimeMillis();
		SpectralinkTaskManager.getInstance().releaseTextCall(this);		
	}
	
	public void sendDisplay(DisplayText dt) {
		lastInteraction = System.currentTimeMillis();
		request = Spectralink.getInstance().callDisplay(callId, dt.getText(), dt.getSetup());
		currentDisplay = dt;
		LOG.info("[{}:{}:{}] DISPLAY: {}", from, to, callId, request);
	}

	public void sendMenu(Menu menu) {
		lastInteraction = System.currentTimeMillis();
		String[] items = menu.getCurrentMenu();
		request = Spectralink.getInstance().callMenu(callId, items);
		currentMenu = menu;
		LOG.info("[{}:{}:{}] MENU: {}", from, to, callId, request);
	}		
	
	public void sendPrompt(Prompt prompt) {
		lastInteraction = System.currentTimeMillis();
		request = Spectralink.getInstance().callPrompt(callId, prompt.getPrompt(), prompt.getMode());
		currentPrompt = prompt;
		LOG.info("[{}:{}:{}] PROMPT: {}", from, to, callId, request);
	}
	
	public SpectralinkRequest getRequest() {return request;}

	public void processMenu(int index) {
		try {
			lastInteraction = System.currentTimeMillis();
			currentMenu.itemSelected(index);
		} catch (Exception e) {
			LOG.error("processMenu", e);
		}
	}
	public void processKey(String key) {
		try {
			lastInteraction = System.currentTimeMillis();
			currentDisplay.key(key);
		} catch (Exception e) {
			LOG.error("processKey", e);
		}
	}; 

	public void processPrompt(String text) {
		try {
			lastInteraction = System.currentTimeMillis();
			currentPrompt.text(text);
		} catch (Exception e) {
			LOG.error("processPrompt", e);
		}
		
	}	

	public DisplayText getFinalMessage(String text) {
		DisplayText dt = new DisplayText(null, text) {
			private static final long serialVersionUID = 1L;

			@Override
			public void key(String key) {
				sendRelease();
			}
		};
		return dt;
	}
	
	private TextCall getSetup(String destination) {
		Connection con = null;
		PreparedStatement ps = null;
		ResultSet r = null;
		
		try {
			con = Tools.getCon();
			ps = con.prepareStatement("SELECT * FROM text_calls WHERE destination=?");
			ps.setString(1, destination);
			LOG.debug(Tools.stripObject(ps));
			r = ps.executeQuery();
			if (!r.next()) return null;
			TextCall tc = new TextCall();
			tc.setTextCallId(r.getInt("id_text_call"));
			tc.setTextApplicationId(r.getInt("id_text_application"));
			tc.setDestination(r.getString("destination"));
			tc.setArguments(r.getString("arguments"));
			return tc;
		} catch (Exception e) {
			LOG.error(Tools.stripObject(ps), e);
			return null;
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}		
	}

	private TextApplication getApplication(TextCall tc) {
		Connection con = null;
		PreparedStatement ps = null;
		ResultSet r = null;
		
		try {
			con = Tools.getCon();
			ps = con.prepareStatement("SELECT * FROM text_applications WHERE id_text_application=?");
			ps.setInt(1, tc.getTextApplicationId());
			LOG.debug(Tools.stripObject(ps));
			r = ps.executeQuery();
			if (!r.next()) return null;
			TextApplication ta = new TextApplication();
			ta.setTextApplicationId(r.getInt("id_text_application"));
			ta.setTextApplication(r.getString("text_application"));
			ta.setCode(r.getString("code"));
			return ta;
		} catch (Exception e) {
			LOG.error(Tools.stripObject(ps), e);
			return null;
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}		
	}

	public void scheduleTimeout(int ms) {
		lastInteraction = System.currentTimeMillis() - SpectralinkTaskManager.getInstance().TEXT_CALL_TIMEOUT + ms;
	}
	
	public boolean hasTimedOut(int timeout) {		
		return timeout == 0 || lastInteraction == 0 || System.currentTimeMillis() - lastInteraction > timeout;
	}

	@Override
	public String toString() { 
		return String.format("[%s:%s]>%s", from, to, Tools.formatElapsedTime2(System.currentTimeMillis() - lastInteraction)); 
	}
}
