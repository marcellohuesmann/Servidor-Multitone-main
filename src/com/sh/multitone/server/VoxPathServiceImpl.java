package com.sh.multitone.server;

import java.io.BufferedReader;
import java.io.File;
import java.io.FilenameFilter;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.lang.reflect.Type;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.extjs.gxt.ui.client.data.BaseTreeModel;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import com.google.gwt.user.server.rpc.RemoteServiceServlet;
import com.sh.multitone.client.VoxPathService;
import com.sh.multitone.server.util.Config;
import com.sh.multitone.server.util.Tools;
import com.sh.multitone.shared.KeyValueModel;
import com.sh.multitone.shared.MetaException;
import com.sh.multitone.shared.User;
import com.sh.multitone.shared.User.UserRights;
import com.sh.multitone.shared.voxpath.Acd;
import com.sh.multitone.shared.voxpath.AcdStateConfig;
import com.sh.multitone.shared.voxpath.App;
import com.sh.multitone.shared.voxpath.AppState;
import com.sh.multitone.shared.voxpath.AppState.StateTypes;
import com.sh.multitone.shared.voxpath.GoogleApiEvent;
import com.sh.multitone.shared.voxpath.GoogleApiEvents;
import com.sh.multitone.shared.voxpath.Holiday;
import com.sh.multitone.shared.voxpath.HolidayOverwrite;
import com.sh.multitone.shared.voxpath.MultiDigit;
import com.sh.multitone.shared.voxpath.PlayMessage;
import com.sh.multitone.shared.voxpath.RecordMessage;
import com.sh.multitone.shared.voxpath.Script;
import com.sh.multitone.shared.voxpath.Start;
import com.sh.multitone.shared.voxpath.TimeCheck;
import com.sh.multitone.shared.voxpath.TimeRange;
import com.sh.multitone.shared.voxpath.TimeTable;
import com.sh.multitone.shared.voxpath.Transfer;
import com.sh.multitone.shared.voxpath.VoiceMenu;

/**
 * The server side implementation of the RPC service.
 */
@SuppressWarnings("serial")
public class VoxPathServiceImpl extends RemoteServiceServlet implements VoxPathService {
	private final static Logger LOG = LoggerFactory.getLogger(VoxPathServiceImpl.class);
	private static final SimpleDateFormat TIMEFMT = new SimpleDateFormat("HH:mm:ss");
	private static final SimpleDateFormat DATEFMT = new SimpleDateFormat("yyyy-MM-dd");

	private class AppStatesDeserializer implements JsonDeserializer<List<AppState>> {
		@Override
		public List<AppState> deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) throws JsonParseException {
			List<AppState> states = new ArrayList<AppState>();
			JsonArray jsonArray = json.getAsJsonArray();
			for (int i = 0; i < jsonArray.size(); i++) {
				JsonObject state = jsonArray.get(i).getAsJsonObject();
				JsonElement type = state.get("type");
				StateTypes stateType = StateTypes.valueOf(type.getAsString());
				switch (stateType) {
				case ACD:
					states.add((AppState) context.deserialize(state, Acd.class));
					break;
				case MENU:
					states.add((AppState) context.deserialize(state, VoiceMenu.class));
					break;
				case MESSAGE:
					states.add((AppState) context.deserialize(state, PlayMessage.class));
					break;
				case MULTI_DIGIT:
					states.add((AppState) context.deserialize(state, MultiDigit.class));
					break;
				case RECORD:
					states.add((AppState) context.deserialize(state, RecordMessage.class));
					break;
				case SCRIPT:
					states.add((AppState) context.deserialize(state, Script.class));
					break;
				case START:
					states.add((AppState) context.deserialize(state, Start.class));
					break;
				case TIME_CHECK:
					states.add((AppState) context.deserialize(state, TimeCheck.class));
					break;
				case TRANSFER:
					states.add((AppState) context.deserialize(state, Transfer.class));
					break;
				default:
					break;

				}
			}
			return states;
		}
	}
	private User getUserFromSession() {
		Object o = getThreadLocalRequest().getSession().getAttribute("usr");
		if (o == null || o instanceof User)
			return (User) o;
		return null;
	}

	private void deleteUserFromSession() {
		getThreadLocalRequest().getSession().removeAttribute("usr");
		getThreadLocalRequest().getSession().removeAttribute("folderMap");
	}

	private User require(String method, UserRights ... rightsArray) throws MetaException {
		User user = getUserFromSession();
		Tools.logCredentials(user, method, false, rightsArray);

		if (user == null)
			throw new MetaException("security/" + "sessionExpired");

		List<UserRights> rights = Arrays.asList(rightsArray);
		if (!rights.isEmpty() && !rights.contains(user.getUserRights())) {
			deleteUserFromSession();
			throw new MetaException("security/" + "accessDenied");
		}
		return user;
	}	

	private boolean deleteRecord(String table, String idField, int id) throws MetaException {
		Connection con = null;
		String q = "";
		try {			
			q = "DELETE FROM " + table + " WHERE " + idField + "=" + id;
			LOG.debug(q);
			con = Tools.getCon();
			con.createStatement().execute(q);
			return true;
		} catch (Exception e) {
			throw new MetaException(e.getMessage());
		} finally {
			if (con != null) {try {con.close();} catch(SQLException se) {};con = null;}
		}
	}	

	public static void saveApp(String name, String code) throws Exception {
		File f = new File(Config.get("freeswitch.path") + "scripts/shvp/json/" + name + ".json");
		PrintWriter out = null;
		try {
			out = new PrintWriter(f);
			out.print(code);
		} finally {
			try {out.close();} catch (Exception e) {}
		}		
	}

	private List<KeyValueModel> retrieveMap(String table, String keyField, String valueField) throws MetaException {		
		Connection con = null;
		Statement s = null;
		ResultSet r = null;
		String q = "";		
		try {
			con = Tools.getCon();
			q = "SELECT " + keyField + "," + valueField + " FROM " + table +" ORDER BY " + valueField;
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);
			List<KeyValueModel> result = new ArrayList<KeyValueModel>();
			while (r.next()) {
				result.add(new KeyValueModel(r.getInt(keyField), r.getString(valueField)));
			}
			return result;
		} catch (Exception e) {
			throw new MetaException(e.getMessage());
		} finally {
			if (s != null) {try {s.close();} catch(SQLException se) {};s = null;}
			if (r != null) {try {r.close();} catch(SQLException se) {};r = null;}
			if (con != null) {try {con.close();} catch(SQLException se) {};con = null;}				
		}
	}

	@Override
	public App loadApplication(int id) throws MetaException {
		require("loadApplication", UserRights.ADMIN);

		Connection con = null;
		PreparedStatement ps = null;
		ResultSet r = null;
		try {
			con = Tools.getCon();
			ps = con.prepareStatement("SELECT * FROM vp_apps WHERE id_vp_app=?");
			ps.setInt(1, id);
			LOG.debug(Tools.stripObject(ps));
			r = ps.executeQuery();
			r.next();
			String json = r.getString("code");

			Type typeToken = new TypeToken<List<AppState>>() { }.getType();
			Gson gson = new GsonBuilder().registerTypeAdapter(typeToken, new AppStatesDeserializer()).create();
			App app = gson.fromJson(json, App.class);
			app.setId(id);
			if (!App.CURRENT_VERSION.equals(app.getVersion())) {
				upgradeApplication(app);
			}
			return app;			
		} catch (Exception e) {
			throw new MetaException(e.getMessage());
		} finally {
			if (ps != null) {try {ps.close();} catch(SQLException se) {};ps = null;}
			if (r != null) {try {r.close();} catch(SQLException se) {};r = null;}
			if (con != null) {try {con.close();} catch(SQLException se) {};con = null;}				
		}
	}

	private void upgradeApplication(App app) throws MetaException {
		LOG.info("Upgrading application {}", app.getName());
		
		AppState start = null;

		Map<String, AppState> stateMap = new LinkedHashMap<String, AppState>();
		for (AppState state : app.getStates()) {
			if (state.getType() == StateTypes.START) {
				start = state;
			}
			stateMap.put(state.getName(), state);
		}
		
		if (start == null) {
			start = new Start();
			start.setX(10);
			start.setY(10);
			AppState initialState = stateMap.get(app.getInitialState());
			if (initialState != null) {
				start.connect("P", initialState.getName());
			}
			app.getStates().add(0, start);
		}				
		
		app.setVersion(App.CURRENT_VERSION);
		saveApplication(app);
	}

	@Override
	public List<KeyValueModel> loadApplications() throws MetaException {
		require("loadApplications", UserRights.ADMIN);

		return retrieveMap("vp_apps", "id_vp_app", "vp_app");
	}

	@Override
	public void deleteApplication(int id) throws MetaException {
		require("deleteApplication", UserRights.ADMIN);
		deleteRecord("vp_apps", "id_vp_app", id);
	}

	@Override
	public int saveApplication(App app) throws MetaException {
		require("saveApplication", UserRights.ADMIN);
		Connection con = null;
		PreparedStatement ps = null;
		ResultSet r = null;
		try {
			Gson gson = new Gson();
			String code = gson.toJson(app);

			con = Tools.getCon();
			if (app.getId() == 0) {
				ps = con.prepareStatement("INSERT INTO vp_apps (vp_app, code) VALUES (?,?)", Statement.RETURN_GENERATED_KEYS);
			} else {
				ps = con.prepareStatement("UPDATE vp_apps SET vp_app=?, code=? WHERE id_vp_app=?");
			}
			ps.setString(1, app.getName());
			ps.setString(2, code);
			if (app.getId() == 0) {
				LOG.debug(Tools.stripObject(ps));
				ps.executeUpdate();
				r = ps.getGeneratedKeys();
				r.next();
				app.setId(r.getInt(1));
			} else {
				ps.setInt(3, app.getId());
				LOG.debug(Tools.stripObject(ps));
				ps.executeUpdate();
			}
			saveApp(app.getName(), code);

			return app.getId();
		} catch (Exception e) {
			throw new MetaException(e.getMessage());
		} finally {
			if (ps != null) {try {ps.close();} catch(SQLException se) {};ps = null;}
			if (r != null) {try {r.close();} catch(SQLException se) {};r = null;}
			if (con != null) {try {con.close();} catch(SQLException se) {};con = null;}				
		}		
	}

	@Override
	public boolean hasApplicationChanged(App app) throws MetaException {
		require("hasApplicationChanged", UserRights.ADMIN);

		Connection con = null;
		PreparedStatement ps = null;
		ResultSet r = null;
		try {
			Gson gson = new Gson();
			if (app.getId() == 0) {
				App blank = new App();
				return !gson.toJson(app).equals(gson.toJson(blank));
			} else {
				con = Tools.getCon();
				ps = con.prepareStatement("SELECT code FROM vp_apps WHERE id_vp_app=?");
				ps.setInt(1, app.getId());
				LOG.debug(Tools.stripObject(ps));
				r = ps.executeQuery();
				if (!r.next()) return false;

				return !gson.toJson(app).equals(r.getString("code"));
			}
		} catch (Exception e) {
			throw new MetaException(e.getMessage());
		} finally {
			if (ps != null) {try {ps.close();} catch(SQLException se) {};ps = null;}
			if (r != null) {try {r.close();} catch(SQLException se) {};r = null;}
			if (con != null) {try {con.close();} catch(SQLException se) {};con = null;}				
		}
	}

	@Override
	public KeyValueModel cloneApplication(int id) throws MetaException {
		Connection con = null;
		PreparedStatement ps = null;
		ResultSet r = null;
		try {
			App app = loadApplication(id);

			con = Tools.getCon();
			ps = con.prepareStatement("SELECT getUniqueAppName(?) AS app_name");
			ps.setString(1, app.getName());
			LOG.debug(Tools.stripObject(ps));
			r = ps.executeQuery();
			r.next();
			app.setName(r.getString("app_name"));
			app.setId(0);
			id = saveApplication(app);			
			KeyValueModel kvm = new KeyValueModel(id, app.getName());
			return kvm;
		} catch (Exception e) {
			throw new MetaException(e.getMessage());
		} finally {
			if (ps != null) {try {ps.close();} catch(SQLException se) {};ps = null;}
			if (r != null) {try {r.close();} catch(SQLException se) {};r = null;}
			if (con != null) {try {con.close();} catch(SQLException se) {};con = null;}				
		}
	}

	private void walk( BaseTreeModel btm, String path, boolean dirOnly ) {
		LOG.debug(path);

		File root = new File( path );
		File[] list = root.listFiles();
		List<File> files = Arrays.asList(list);
		Collections.sort(files, new Comparator<File>() {
			@Override
			public int compare(File o1, File o2) {
				return o1.getName().compareTo(o2.getName());
			}
		});
		if (list == null) return;

		for ( File f : files ) {
			BaseTreeModel child = createFile(f.getName());
			if ( f.isDirectory() ) {
				btm.add(child);
				walk(child, f.getAbsolutePath(), dirOnly );
			} else if (dirOnly) {
				continue;
			} else if (f.getName().endsWith(".wav")){
				btm.add(child);
			}
		}
	}

	private BaseTreeModel createFile(String f) {
		BaseTreeModel btm = new BaseTreeModel();
		btm.set("file", f);
		return btm;
	}

	@Override
	public BaseTreeModel retrieveDirContents(String path, boolean dirOnly) throws MetaException {
		try {
			String baseDir = Config.get("freeswitch.path") + "sounds/";
			BaseTreeModel btm = new BaseTreeModel();
			walk(btm, baseDir, dirOnly);
			return btm;
		} catch (Exception e) {
			LOG.debug("", e);
			throw new MetaException(e.getMessage());
		}
	}


	@Override
	public List<Holiday>retrieveHolidays() throws MetaException {
		Connection con = null;
		Statement s = null;
		ResultSet r = null;
		String q = "";		
		try {
			List<Holiday> holidays = new ArrayList<Holiday>();
			con = Tools.getCon();
			q = "SELECT * FROM vp_holidays ORDER BY holiday_date";
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);
			while (r.next()) {
				Holiday h = new Holiday();
				h.idHoliday = r.getInt("id_vp_holiday");
				h.holiday = r.getString("vp_holiday");
				h.date = DATEFMT.format(r.getDate("holiday_date"));
				h.extraMessage = r.getString("extra_message");
				holidays.add(h);
			}
			return holidays;
		} catch (SQLException | MetaException e) {
			throw new MetaException(e.getMessage());
		} finally {
			if (s != null) {try {s.close();} catch(SQLException se) {};s = null;}
			if (r != null) {try {r.close();} catch(SQLException se) {};r = null;}
			if (con != null) {try {con.close();} catch(SQLException se) {};con = null;}				
		}
	}

	@Override
	public List<TimeTable> retrieveTimeTables() throws MetaException {
		Connection con = null;
		Statement s = null;
		ResultSet r = null;
		String q = "";		
		try {			
			List<TimeTable> ttList = new ArrayList<TimeTable>();
			con = Tools.getCon();
			q = "SELECT * FROM vptt"; 
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);
			while (r.next()) {
				TimeTable tt = new TimeTable();
				tt.idTimeTable = r.getInt("id_vptt");
				tt.key = r.getString("tt_key");
				for (int i = 0; i < 7; i++) {
					String w = "w" + (i+1) + "_";
					TimeRange range = new TimeRange();
					Time tmStart = r.getTime(w + "start");
					Time tmEnd = r.getTime(w + "end");
					range.start = tmStart == null ? null : TIMEFMT.format(tmStart);
					range.end = tmEnd == null ? null : TIMEFMT.format(tmEnd);
					range.enabled = range.start != null && range.end != null;
					tt.ranges.add(range);					
				}
				ttList.add(tt);
			}
			return ttList;
		} catch (SQLException | MetaException e) {
			throw new MetaException(e.getMessage());
		} finally {
			if (s != null) {try {s.close();} catch(SQLException se) {};s = null;}
			if (r != null) {try {r.close();} catch(SQLException se) {};r = null;}
			if (con != null) {try {con.close();} catch(SQLException se) {};con = null;}				
		}
	}

	@Override
	public List<HolidayOverwrite> retrieveTimeTableHolidays(int id) throws MetaException {
		Connection con = null;
		PreparedStatement ps = null;
		ResultSet r = null;
		String q = "";		
		try {			
			con = Tools.getCon();
			q = "SELECT a.*, b.tt_key FROM vptt_holidays a " +
					"INNER JOIN vptt b ON a.id_vptt=b.id_vptt " +
					"INNER JOIN vp_holidays c ON a.id_vp_holiday=c.id_vp_holiday " +
					"WHERE c.id_vp_holiday=?"; 
			ps = con.prepareStatement(q);
			ps.setInt(1, id);
			LOG.debug(Tools.stripObject(ps));
			r = ps.executeQuery();
			List<HolidayOverwrite> holidays = new ArrayList<HolidayOverwrite>();
			while (r.next()) {
				HolidayOverwrite h = new HolidayOverwrite();
				h.idTimeTableHoliday = r.getInt("id_vptt_holiday");
				h.idTimeTable = r.getInt("id_vptt");
				h.idHoliday = r.getInt("id_vp_holiday");
				h.key = r.getString("tt_key");
				Time tmStart = r.getTime("valid_start");
				Time tmEnd = r.getTime("valid_end");
				h.range.start = tmStart == null ? null : TIMEFMT.format(tmStart);
				h.range.end = tmEnd == null ? null : TIMEFMT.format(tmEnd);
				h.range.enabled = tmStart != null && tmEnd != null;
				h.extraMessage = r.getString("extra_message");
				holidays.add(h);
			}
			return holidays;
		} catch (Exception e) {
			throw new MetaException(e.getMessage());
		} finally {
			if (ps != null) {try {ps.close();} catch(SQLException se) {};ps = null;}
			if (r != null) {try {r.close();} catch(SQLException se) {};r = null;}
			if (con != null) {try {con.close();} catch(SQLException se) {};con = null;}				
		}
	}

	@Override
	public TimeTable createTimeTable() throws MetaException {
		Connection con = null;
		CallableStatement cs = null;
		ResultSet r = null;
		try {
			con = Tools.getCon();
			cs = con.prepareCall("{call addTimeTable(?)}",
					ResultSet.TYPE_FORWARD_ONLY,
					ResultSet.CONCUR_READ_ONLY,
					ResultSet.CLOSE_CURSORS_AT_COMMIT);
			cs.setString(1, "Nova chave");
			LOG.debug(Tools.stripObject(cs));
			r = cs.executeQuery();
			r.next();
			TimeTable tt = new TimeTable();
			tt.idTimeTable = r.getInt("id_vptt");
			tt.key = r.getString("tt_key");
			for (int i = 0; i < 7; i++) {
				String w = "w" + (i+1) + "_";
				TimeRange range = new TimeRange();
				Time tmStart = r.getTime(w + "start");
				Time tmEnd = r.getTime(w + "end");
				range.start = tmStart == null ? null : TIMEFMT.format(tmStart);
				range.end = tmEnd == null ? null : TIMEFMT.format(tmEnd);
				range.enabled = range.start != null && range.end != null;
				tt.ranges.add(range);					
			}
			return tt;
		} catch (Exception e) {
			throw new MetaException(e.getMessage());
		} finally {
			if (cs != null) {try {cs.close();} catch(SQLException se) {};cs = null;}
			if (r != null) {try {r.close();} catch(SQLException se) {};r = null;}
			if (con != null) {try {con.close();} catch(SQLException se) {};con = null;}				
		}
	}

	@Override
	public Holiday createHoliday() throws MetaException {
		Connection con = null;
		CallableStatement cs = null;
		ResultSet r = null;
		try {
			con = Tools.getCon();
			cs = con.prepareCall("{call addHoliday()}", 
					ResultSet.TYPE_FORWARD_ONLY,
					ResultSet.CONCUR_READ_ONLY,
					ResultSet.CLOSE_CURSORS_AT_COMMIT
					);
			LOG.debug(Tools.stripObject(cs));
			r = cs.executeQuery();
			r.next();
			Holiday h = new Holiday();
			h.idHoliday = r.getInt("id_vp_holiday");
			h.holiday = r.getString("vp_holiday");
			h.date = DATEFMT.format(r.getDate("holiday_date"));
			h.extraMessage = r.getString("extra_message");
			return h;
		} catch (Exception e) {
			throw new MetaException(e.getMessage());
		} finally {
			if (cs != null) {try {cs.close();} catch(SQLException se) {};cs = null;}
			if (r != null) {try {r.close();} catch(SQLException se) {};r = null;}
			if (con != null) {try {con.close();} catch(SQLException se) {};con = null;}				
		}
	}	

	@Override
	public List<Holiday> importHolidays(int year) throws MetaException {

		Connection con = null;
		CallableStatement cs = null;

		try {
			String googleApi = "https://www.googleapis.com/calendar/v3/calendars/";
			String event = "pt.brazilian#holiday@group.v.calendar.google.com";
			String path = "/events?";
			Map<String,String> args = new LinkedHashMap<String, String>();
			args.put("orderBy","startTime");
			args.put("singleEvents","true");
			args.put("timeMax",year + "-12-31T23:59:59-03:00");
			args.put("timeMin",year + "-01-01T00:00:00-03:00");
			args.put("timeZone","GMT-0300");
			args.put("fields","items(start,summary)");
			args.put("key",Config.get("google.key"));

			String googleUrl = googleApi + URLEncoder.encode(event, "UTF-8") + path;
			String arguments = "";
			for (String s: args.keySet())			
				arguments += (arguments.isEmpty() ? "" : "&") + s + "=" + URLEncoder.encode(args.get(s), "UTF-8");
			googleUrl += arguments;

			URL url = new URL(googleUrl);

			HttpURLConnection httpCon = (HttpURLConnection) url.openConnection();

			int responseCode = httpCon.getResponseCode();
			if (responseCode != 200) {
				throw new MetaException("Falha na conexão ao Google API (" + responseCode + ")");
			}

			BufferedReader in = new BufferedReader(new InputStreamReader(httpCon.getInputStream()));
			String inputLine;
			StringBuffer apiResponse = new StringBuffer();

			while ((inputLine = in.readLine()) != null) {
				apiResponse.append(inputLine);
			}
			in.close();

			String json = apiResponse.toString();
			Gson gson = new Gson();
			GoogleApiEvents events = gson.fromJson(json, new TypeToken<GoogleApiEvents>(){}.getType());

			con = Tools.getCon();
			for (GoogleApiEvent e : events.items) {
				cs = con.prepareCall("{call importHoliday(?,?)}");
				cs.setString(1, e.summary);
				cs.setDate(2, new java.sql.Date(DATEFMT.parse(e.start.date).getTime()));
				LOG.debug(Tools.stripObject(cs));
				cs.executeUpdate();
				cs.close();
				cs = null;
			}

			return retrieveHolidays();
		} catch (Exception e) {
			throw new MetaException(e.getMessage());
		} finally {
			if (cs != null) {try {cs.close();} catch(SQLException se) {};cs = null;}
			if (con != null) {try {con.close();} catch(SQLException se) {};con = null;}				
		}
	}
	
	@Override
	public void updateTimeTable(TimeTable tt) throws MetaException {
		Connection con = null;
		PreparedStatement ps = null;
		ResultSet r = null;
		String q = "";		
		try {
			con = Tools.getCon();
			q = "UPDATE vptt SET tt_key=?,w1_start=?,w1_end=?,w2_start=?,w2_end=?,w3_start=?,w3_end=?,"
					+ "w4_start=?,w4_end=?,w5_start=?,w5_end=?,w6_start=?,w6_end=?,w7_start=?,w7_end=? "
					+ "WHERE id_vptt=?"; 
			ps = con.prepareStatement(q);
			int i = 1;
			ps.setString(i++, tt.key);
			for (int w = 0; w < 7; w++) {
				String tmStart =  tt.ranges.get(w).start;
				String tmEnd = tt.ranges.get(w).end;
				ps.setTime(i++, tmStart == null ? null : new Time(TIMEFMT.parse(tmStart).getTime()));
				ps.setTime(i++, tmEnd == null ? null : new Time(TIMEFMT.parse(tmEnd).getTime()));
			}
			ps.setInt(i++, tt.idTimeTable);
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
		} catch (Exception e) {
			throw new MetaException(e.getMessage());
		} finally {
			if (ps != null) {try {ps.close();} catch(SQLException se) {};ps = null;}
			if (r != null) {try {r.close();} catch(SQLException se) {};r = null;}
			if (con != null) {try {con.close();} catch(SQLException se) {};con = null;}				
		}
	}	
	
	@Override
	public void updateHoliday(Holiday h) throws MetaException {
		Connection con = null;
		PreparedStatement ps = null;
		ResultSet r = null;
		String q = "";		
		try {
			con = Tools.getCon();
			q = "UPDATE vp_holidays SET vp_holiday=?, holiday_date=?, extra_message=? WHERE id_vp_holiday=?"; 
			ps = con.prepareStatement(q);
			int i = 1;
			ps.setString(i++, h.holiday);
			ps.setDate(i++, new java.sql.Date(DATEFMT.parse(h.date).getTime()));
			ps.setString(i++, h.extraMessage);
			ps.setInt(i++, h.idHoliday);
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
		} catch (Exception e) {
			throw new MetaException(e.getMessage());
		} finally {
			if (ps != null) {try {ps.close();} catch(SQLException se) {};ps = null;}
			if (r != null) {try {r.close();} catch(SQLException se) {};r = null;}
			if (con != null) {try {con.close();} catch(SQLException se) {};con = null;}				
		}
	}

	@Override
	public void updateTimeTableHoliday(HolidayOverwrite h) throws MetaException {
		Connection con = null;
		PreparedStatement ps = null;
		ResultSet r = null;
		String q = "";		
		try {
			con = Tools.getCon();
			q = "UPDATE vptt_holidays SET id_vptt=?, id_vp_holiday=?, valid_start=?, valid_end=?, extra_message=? WHERE id_vptt_holiday=?"; 
			ps = con.prepareStatement(q);
			int i = 1;
			ps.setInt(i++, h.idTimeTable);
			ps.setInt(i++, h.idHoliday);
			ps.setTime(i++, h.range.start == null ? null : new java.sql.Time(TIMEFMT.parse(h.range.start).getTime()));
			ps.setTime(i++, h.range.end == null ? null : new java.sql.Time(TIMEFMT.parse(h.range.end).getTime()));
			ps.setString(i++, h.extraMessage);
			ps.setInt(i++, h.idTimeTableHoliday);
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
		} catch (Exception e) {
			throw new MetaException(e.getMessage());
		} finally {
			if (ps != null) {try {ps.close();} catch(SQLException se) {};ps = null;}
			if (r != null) {try {r.close();} catch(SQLException se) {};r = null;}
			if (con != null) {try {con.close();} catch(SQLException se) {};con = null;}				
		}
	}
	
	@Override
	public void deleteTimeTable(int id) throws MetaException {
		require("deleteTimeTable", UserRights.ADMIN);
		deleteRecord("vptt", "id_vptt", id);
	}
	
	@Override
	public void deleteHoliday(int id) throws MetaException {
		require("deleteHoliday", UserRights.ADMIN);
		deleteRecord("vp_holidays", "id_vp_holiday", id);
	}
	
	private String[] retrieveAnnounceScripts() {
		File folder = new File(Config.get("freeswitch.path") + "scripts/shvp/announce/");
		File[] listOfFiles = folder.listFiles(new FilenameFilter() {			
			@Override
			public boolean accept(File dir, String name) {
				return name.endsWith(".js");
			}
		});
		String[] scripts = new String[listOfFiles.length];
		int i = 0;
		for (File f : listOfFiles) {
			scripts[i++] = f.getName();
		}
		
		return scripts;
	}
	
//	private List<String> retrieveLocalStreams() throws MetaException {
//		List<RecLocalStream> localStreams;
//		localStreams = Freeswitch.getLocalStreams();
//		List<String> streams = new ArrayList<String>();
//		for (RecLocalStream stream : localStreams) streams.add(stream.getName());
//		return streams;
//	}
	
	@Override
	public AcdStateConfig getAcdStateConfig() throws MetaException {
		try {
			AcdStateConfig config = new AcdStateConfig();
			config.announceScripts.addAll(Arrays.asList(retrieveAnnounceScripts()));
//			config.localSteams.addAll(retrieveLocalStreams());
			config.queues.addAll(retrieveMap("queues", "id_queue", "queue"));
			return config;
		} catch (Exception e) {
			throw new MetaException(e.getMessage());			
		}
	}
	
}
