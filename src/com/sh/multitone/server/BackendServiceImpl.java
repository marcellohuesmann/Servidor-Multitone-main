package com.sh.multitone.server;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FilenameFilter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.lang.reflect.Type;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.sql.BatchUpdateException;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.text.Normalizer;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.xhtmlrenderer.pdf.ITextRenderer;

import ch.qos.logback.classic.LoggerContext;

import com.extjs.gxt.ui.client.Style.SortDir;
import com.extjs.gxt.ui.client.data.BaseBooleanFilterConfig;
import com.extjs.gxt.ui.client.data.BaseDateFilterConfig;
import com.extjs.gxt.ui.client.data.BaseListFilterConfig;
import com.extjs.gxt.ui.client.data.BaseListLoadResult;
import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.data.BaseNumericFilterConfig;
import com.extjs.gxt.ui.client.data.BasePagingLoadResult;
import com.extjs.gxt.ui.client.data.BaseStringFilterConfig;
import com.extjs.gxt.ui.client.data.BaseTreeModel;
import com.extjs.gxt.ui.client.data.FilterConfig;
import com.extjs.gxt.ui.client.data.FilterPagingLoadConfig;
import com.extjs.gxt.ui.client.data.ListLoadConfig;
import com.extjs.gxt.ui.client.data.ListLoadResult;
import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.data.PagingLoadConfig;
import com.extjs.gxt.ui.client.data.PagingLoadResult;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;
import com.google.gson.reflect.TypeToken;
import com.google.gwt.user.server.rpc.RemoteServiceServlet;
//import com.itextpdf.text.BadElementException;
//import com.itextpdf.text.BaseColor;
//import com.itextpdf.text.DocumentException;
//import com.itextpdf.text.Element;
//import com.itextpdf.text.Font;
//import com.itextpdf.text.Image;
//import com.itextpdf.text.PageSize;
//import com.itextpdf.text.Paragraph;
//import com.itextpdf.text.Phrase;
//import com.itextpdf.text.pdf.ColumnText;
//import com.itextpdf.text.pdf.PdfPTable;
//import com.itextpdf.text.pdf.PdfPageEventHelper;
//import com.itextpdf.text.pdf.PdfWriter;
import com.mycila.xmltool.XMLDoc;
import com.mycila.xmltool.XMLTag;
import com.sh.multitone.client.BackendService;
import com.sh.multitone.server.centrak.CentrakDaemon;
import com.sh.multitone.server.daemons.EventsDaemon;
import com.sh.multitone.server.daemons.EventsDaemon.EventItem;
import com.sh.multitone.server.daemons.HandsetEventsDaemon;
import com.sh.multitone.server.daemons.HandsetEventsDaemon.HandsetEvent;
import com.sh.multitone.server.daemons.InterfacesDaemon;
import com.sh.multitone.server.daemons.Maintenance;
import com.sh.multitone.server.daemons.MarqueeDaemon;
import com.sh.multitone.server.daemons.SmartHospitalityDaemon;
import com.sh.multitone.server.daemons.TransportsDaemon;
import com.sh.multitone.server.daemons.YealinkDaemon;
import com.sh.multitone.server.freeswitch.FreeSwitchController;
import com.sh.multitone.server.handset.HandsetTaskManager;
import com.sh.multitone.server.interfaces.mv.SoulReceiverImpl;
import com.sh.multitone.server.interfaces.tasy.rdsl.TasyDaemon;
import com.sh.multitone.server.mobile.MobileHandsetSocket;
import com.sh.multitone.server.spectralink.Spectralink;
import com.sh.multitone.server.spectralink.SpectralinkRequest;
import com.sh.multitone.server.spectralink.manager.SpectralinkTaskManager;
import com.sh.multitone.server.surgery.MapUtils;
import com.sh.multitone.server.surgery.SurgicalCenterDaemon;
import com.sh.multitone.server.util.Config;
import com.sh.multitone.server.util.Config.ConfigSetting;
import com.sh.multitone.server.util.DateUtils;
import com.sh.multitone.server.util.DbUtils;
import com.sh.multitone.server.util.GsonBaseModel;
import com.sh.multitone.server.util.Mailer;
import com.sh.multitone.server.util.RegexWordProcessor;
import com.sh.multitone.server.util.Tools;
import com.sh.multitone.server.util.Word;
import com.sh.multitone.server.util.WordHierarchyBuilder;
import com.sh.multitone.server.util.ZipUtils;
import com.sh.multitone.shared.Alarm.AlarmTypes;
import com.sh.multitone.shared.Asset;
import com.sh.multitone.shared.Badge;
import com.sh.multitone.shared.Bed;
import com.sh.multitone.shared.BedSetupData;
import com.sh.multitone.shared.BedTask;
import com.sh.multitone.shared.BroadcastGroup;
import com.sh.multitone.shared.CategorySeriesData;
import com.sh.multitone.shared.CentrakMonitor;
import com.sh.multitone.shared.CentrakTagControl;
import com.sh.multitone.shared.ConsoleButton;
import com.sh.multitone.shared.ConsoleCategory;
import com.sh.multitone.shared.ConsoleInterface;
import com.sh.multitone.shared.EventCategory;
import com.sh.multitone.shared.EventData;
import com.sh.multitone.shared.EventType;
import com.sh.multitone.shared.EventType.EventSources;
import com.sh.multitone.shared.EventType.ServiceEvents;
import com.sh.multitone.shared.ExportSettings;
import com.sh.multitone.shared.ExportSettings.ExportFormat;
import com.sh.multitone.shared.ExportSettings.ExportTypes;
import com.sh.multitone.shared.HandsetRecord.HandsetModels;
import com.sh.multitone.shared.FilterData;
import com.sh.multitone.shared.GraphFilter;
import com.sh.multitone.shared.HandsetAlarmSetup;
import com.sh.multitone.shared.HandsetRecord;
import com.sh.multitone.shared.HandsetSensors;
import com.sh.multitone.shared.KeyValueModel;
import com.sh.multitone.shared.LoggerRecord;
import com.sh.multitone.shared.LoggerRecord.LogLevel;
import com.sh.multitone.shared.MailSettings;
import com.sh.multitone.shared.MailSettings.MailSecurity;
import com.sh.multitone.shared.MsfStateReason.MsfStateReasonTypes;
import com.sh.multitone.shared.MarqueeControllerInterface;
import com.sh.multitone.shared.MarqueeInterface;
import com.sh.multitone.shared.MetaException;
import com.sh.multitone.shared.MsfStateReason;
import com.sh.multitone.shared.MvIntegration.IntegrationCommandTypes;
import com.sh.multitone.shared.MvIntegration.IntegrationTypes;
import com.sh.multitone.shared.MvMonitor;
import com.sh.multitone.shared.Preferences;
import com.sh.multitone.shared.Reader;
import com.sh.multitone.shared.ReaderInterface;
import com.sh.multitone.shared.RecordChange;
import com.sh.multitone.shared.RecordChange.BasicTypes;
import com.sh.multitone.shared.Session;
import com.sh.multitone.shared.SimulData;
import com.sh.multitone.shared.StaffGroup;
import com.sh.multitone.shared.StaffGroup.StaffGroupTypes;
import com.sh.multitone.shared.StaffMember;
import com.sh.multitone.shared.StaffMember.StaffDevices;
import com.sh.multitone.shared.Surgery;
import com.sh.multitone.shared.SurgeryConfig;
import com.sh.multitone.shared.SurgeryMap;
import com.sh.multitone.shared.SurgeryMap.SurgeryMapStates;
import com.sh.multitone.shared.SurgeryMap.SurgeryRoomStates;
import com.sh.multitone.shared.SurgeryNotification;
import com.sh.multitone.shared.SurgeryRoomInfo;
import com.sh.multitone.shared.SurgeryStep.SurgerySteps;
import com.sh.multitone.shared.SurgicalCenter;
import com.sh.multitone.shared.SystemMonitor;
import com.sh.multitone.shared.TapPagingTerminalInterface;
import com.sh.multitone.shared.TapRemoteEntryInterface;
import com.sh.multitone.shared.TextApplication;
import com.sh.multitone.shared.TextCall;
import com.sh.multitone.shared.TransportRequest;
import com.sh.multitone.shared.TransportRequestData;
import com.sh.multitone.shared.TransportRequestData.TransportDataTypes;
import com.sh.multitone.shared.TransportSetup;
import com.sh.multitone.shared.TreeFolder;
import com.sh.multitone.shared.User;
import com.sh.multitone.shared.User.UserChildTables;
import com.sh.multitone.shared.User.UserRights;
import com.sh.multitone.shared.task.Action;
import com.sh.multitone.shared.task.Action.ActionTypes;
import com.sh.multitone.shared.task.HandsetMessageAction;
import com.sh.multitone.shared.task.HandsetScreen;
import com.sh.multitone.shared.task.HandsetTaskAction;
import com.sh.multitone.shared.task.PagerTaskAction;
import com.sh.multitone.shared.task.Task;
import com.sh.multitone.shared.task.Task.RaulandCancelModes;
import com.sh.multitone.shared.task.Task.ScriptTriggers;
import com.sh.multitone.shared.task.Task.StepModes;
import com.sh.multitone.shared.task.Task.TaskSteps;

/**
 * The server-side implementation of the RPC service.
 */
@SuppressWarnings("serial")
public class BackendServiceImpl extends RemoteServiceServlet implements
		BackendService {
	static final Logger LOG = LoggerFactory.getLogger(BackendServiceImpl.class.getName());

	private void createSession(User user) {
		user.setUserAgent(getThreadLocalRequest().getHeader("User-Agent"));
		user.setRemoteAddr(getThreadLocalRequest().getRemoteAddr());
		getThreadLocalRequest().getSession().setAttribute("usr", user);
	}

	private User getUserFromSession() {
		Object o = getThreadLocalRequest().getSession().getAttribute("usr");
		if (o instanceof User)
			return (User) o;

		Connection con = null;
		PreparedStatement ps = null;
		ResultSet r = null;

		try {
			con = Tools.getCon();
			ps = con.prepareStatement("SELECT * FROM view_users WHERE ? REGEXP ip_regexp");
			ps.setString(1, getThreadLocalRequest().getRemoteAddr());
			LOG.debug(Tools.stripObject(ps));
			r = ps.executeQuery();
			if (r.first()) {
				return createSession(r);
			}
		} catch (Exception e) {
			LOG.error("getUserFromSession", e);
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}

		return null;
	}

	private void invalidateSession() {
		// getThreadLocalRequest().getSession().removeAttribute("usr");
		getThreadLocalRequest().getSession().invalidate();
	}

	private User requireFrequent(String method, UserRights... rightsArray) throws MetaException {
		User user = getUserFromSession();
		Tools.logCredentials(user, method, true, rightsArray);

		if (user == null)
			throw new MetaException("security/" + "sessionExpired");

		List<UserRights> rights = Arrays.asList(rightsArray);
		if (!rights.isEmpty() && !rights.contains(user.getUserRights())) {
			invalidateSession();
			throw new MetaException("security/" + "accessDenied");
		}
		return user;
	}

	private User require(String method, UserRights... rightsArray) throws MetaException {
		User user = getUserFromSession();
		Tools.logCredentials(user, method, false, rightsArray);

		if (user == null)
			throw new MetaException("security/" + "sessionExpired");

		List<UserRights> rights = Arrays.asList(rightsArray);
		if (!rights.isEmpty() && !rights.contains(user.getUserRights())) {
			invalidateSession();
			throw new MetaException("security/" + "accessDenied");
		}
		return user;
	}

	private void handleInsertUpdateException(Exception e) throws MetaException {
		LOG.warn("handleInsertUpdateException: redirected from {}", e.getMessage());
		if (e instanceof SQLException) {
			if (e.getMessage().contains("cannot be null"))
				throw new MetaException("Verifique se todos os campos obrigatórios foram preenchidos");
			else if (e.getMessage().contains("Duplicate")) {
				String msg = e.getMessage();
				msg = msg.replace("Duplicate entry", "Valor duplicado");
				msg = msg.substring(0, msg.indexOf("for key"));
				throw new MetaException(msg);
			} else {
				LOG.error("handleInsertUpdateException", e);
				throw new MetaException(e.getMessage());
			}
		} else if (e instanceof NullPointerException) {
			LOG.error("handleInsertUpdateException", e);
			throw new MetaException("Verifique se todos os campos obrigatórios foram preenchidos");
		} else {
			LOG.error("handleInsertUpdateException", e);
			throw new MetaException(e.getMessage());
		}
	}

	@Override
	public User login(String usuario, String md5) throws MetaException {
		Connection con = Tools.getCon();
		PreparedStatement ps = null;
		ResultSet r = null;
		String q = "";

		try {
			q = "SELECT * FROM view_users WHERE login=? AND md5_pwd=?";
			ps = con.prepareStatement(q);
			ps.setString(1, usuario);
			ps.setString(2, md5);
			LOG.debug(Tools.stripObject(ps));
			r = ps.executeQuery();
			if (r.first()) {
				return createSession(r);
			}
			return null;
		} catch (SQLException e) {
			LOG.error(q, e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}

	private User createSession(ResultSet r) throws SQLException {
		Integer idRights = (Integer) r.getObject("id_user_rights");
		if (null == idRights || UserRights.fromId(idRights) == null
				|| UserRights.fromId(idRights) == UserRights.DESABILITADO) {
			return null;
		}
		User login = new User();
		login.setLogin(r.getString("login"));
		login.setName(r.getString("name"));
		login.setIdUserRights(idRights);
		login.setIdUser(r.getInt("id_user"));
		login.setIdLocations(r.getString("id_beds"));
		login.setIdAlarmTypes(r.getString("id_alarm_types"));
		login.setIdStaffGroups(r.getString("id_staff_groups"));
		login.setIdEventTypes(r.getString("id_event_types"));
		String json = r.getString("preferences");
		if (json != null) {
			Gson gson = new GsonBuilder()
					// .registerTypeAdapter(FilterConfig.class, new FilterConfigInstanceCreator())
					.registerTypeAdapter(FilterConfig.class, new FilterConfigTypeAdapter())
					.create();
			login.setPreferences(gson.fromJson(json, Preferences.class));
		}
		login.setLoginTime(System.currentTimeMillis());
		createSession(login);
		return login;
	}

	@Override
	public Session getSession() throws MetaException {
		User user = getUserFromSession();
		if (user == null)
			return null;
		Session session = new Session(SystemBootstrap.settings);
		session.setUser(user);
		return session;
	}

	@Override
	public void logout() {
		invalidateSession();
	}

	@Override
	public void changePwd(String md5Old, String md5New) throws MetaException {
		User user = require("changePwd", UserRights.all());

		Connection con = Tools.getCon();
		PreparedStatement ps = null;
		String q = "UPDATE users SET md5_pwd=? WHERE id_user=? AND md5_pwd=?";

		try {
			ps = con.prepareStatement(q, Statement.RETURN_GENERATED_KEYS);
			ps.setString(1, md5New);
			ps.setInt(2, user.getIdUser());
			ps.setString(3, md5Old);
			LOG.debug(Tools.stripObject(ps));
			if (ps.executeUpdate() > 0)
				return;
			throw new MetaException("A senha anterior não é válida");
		} catch (SQLException e) {
			LOG.error(Tools.stripObject(ps), e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, ps, null);
		}
	}

	private void batchUpdate(String table, String idField, List<RecordChange> modifiedRecords, List<String> ignoreList)
			throws MetaException {
		Connection con = Tools.getCon();
		PreparedStatement ps = null;
		String baseQuery = "UPDATE " + table + " SET $f=? WHERE " + idField + "=?";
		String q = "";
		try {
			con.setAutoCommit(false);
			for (RecordChange r : modifiedRecords) {
				if (ignoreList != null && ignoreList.contains(r.field))
					continue;
				q = baseQuery.replace("$f", r.field);

				ps = con.prepareStatement(q);
				ps.setInt(2, r.id);

				if (r.type == BasicTypes.STRING) {
					ps.setString(1, (String) r.stringValue);
				} else if (r.type == BasicTypes.INTEGER) {
					ps.setObject(1, r.intValue, Types.INTEGER);
				} else if (r.type == BasicTypes.DATE) {
					// java.sql.Date date = new java.sql.Date(r.dateValueLong + ONE_MINUTE *
					// getUserOffset());
					java.sql.Date date = java.sql.Date.valueOf(r.dateValueString);
					ps.setDate(1, date);
				} else if (r.type == BasicTypes.DOUBLE) {
					ps.setObject(1, r.doubleValue, Types.DOUBLE);
				} else if (r.type == BasicTypes.LONG) {
					ps.setObject(1, r.longValue, Types.BIGINT);
				} else {
					ps.setObject(1, r.boolValue, Types.BOOLEAN);
				}
				LOG.debug(Tools.stripObject(ps));
				ps.executeUpdate();
				ps.close();
				ps = null;
			}
			con.commit();
		} catch (Exception e) {
			try {
				con.rollback();
			} catch (Exception se) {
			}
			LOG.error(Tools.stripObject(ps), e);
			handleInsertUpdateException(e);
		} finally {
			DbUtils.closeQuietly(con, ps, null);
		}
	}

	private void deleteRecord(String table, String idField, int id) throws MetaException {
		Connection con = null;
		String q = "DELETE FROM " + table + " WHERE " + idField + "=" + id;
		LOG.debug(q);
		try {
			con = Tools.getCon();
			con.createStatement().execute(q);
		} catch (SQLException e) {
			LOG.error(q, e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con);
		}
	}

	private String getWhereFromFilter(List<FilterConfig> configs) {
		return getWhereFromFilter(configs, false);
	}

	private String getWhereFromFilter(List<FilterConfig> configs, boolean checkCategory) {
		if (configs == null)
			return "";
		boolean categoryFiltered = false;
		String where = "";
		for (FilterConfig cfg : configs) {
			if (checkCategory && cfg.getField().equals("id_event_category")) {
				categoryFiltered = true;
			}
			// System.out.println(cfg.getField() + " " + cfg.getComparison() + " " +
			// cfg.getType());
			where += (!where.isEmpty() ? " AND " : "");
			if (cfg.getType().equals("numeric")) {
				where += cfg.getField();
				if (cfg.getComparison().equals("eq"))
					where += "=";
				else if (cfg.getComparison().equals("gt"))
					where += ">";
				else
					where += "<";
				where += (Number) cfg.getValue();
			} else if (cfg.getType().equals("string")) {
				where += cfg.getField();
				where += " LIKE '%" + cfg.getValue() + "%'";
			} else if (cfg.getType().equals("date")) {
				long d0 = DateUtils.getMidnightEpoch((Date) cfg.getValue());
				long d1 = DateUtils.getLastSecondEpoch((Date) cfg.getValue());
				where += cfg.getField();
				if (cfg.getComparison().equals("on"))
					where += " BETWEEN " + d0 + " AND " + d1;
				else if (cfg.getComparison().equals("after"))
					where += ">=" + d0;
				else
					where += "<=" + d1;
			} else if (cfg.getType().equals("list")) {
				if (cfg.getField().startsWith("id_")) {
					where += cfg.getField() + " IN ";
					@SuppressWarnings("unchecked")
					List<Integer> list = (ArrayList<Integer>) cfg.getValue();
					String s = list.toString();
					s = s.replace('[', '(');
					s = s.replace(']', ')');
					where += s;
				} else {
					where += cfg.getField() + " IN (";
					@SuppressWarnings("unchecked")
					List<String> list = (ArrayList<String>) cfg.getValue();
					for (int i = 0; i < list.size(); i++)
						where += "'" + list.get(i) + (i < list.size() - 1 ? "'," : "'");
					where += ")";
				}
			} else if (cfg.getType().equals("boolean")) {
				where += cfg.getField() + "=" + cfg.getValue();
			}
		}
		if (checkCategory && !categoryFiltered
				&& !getUserFromSession().getIdUserRights().equals(UserRights.ADMIN.getId())) {
			where += (!where.isEmpty() ? " AND " : "");
			where += getUserEventTypesFilter();
		}
		return where.isEmpty() ? "" : " WHERE " + where;
	}

	private String getUserEventTypesFilter() {
		List<Integer> list = getUserFromSession().getIdEventTypes();
		if (list.isEmpty())
			list.add(-1);
		String s = list.toString();
		s = s.replace('[', '(');
		s = s.replace(']', ')');
		return "id_event_type IN " + s;
	}

	@Override
	public ListLoadResult<User> getUsers(ListLoadConfig config) throws MetaException {
		require("getUsers", UserRights.ADMIN);

		Connection con = Tools.getCon();
		Statement s = null;
		ResultSet r = null;
		String q = "";

		try {
			q = "SELECT * FROM view_users";
			String sortField = config.getSortField();
			if (sortField != null) {
				q += " ORDER BY " + sortField;
				if (config.getSortDir().equals(SortDir.DESC))
					q += " DESC";
			}
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			List<User> users = new ArrayList<User>();
			while (r.next()) {
				User user = new User();
				user.setIdUser(r.getInt("id_user"));
				user.setLogin(r.getString("login"));
				user.setName(r.getString("name"));
				user.setIdUserRights(r.getInt("id_user_rights"));
				user.setIdLocations(r.getString("id_beds"));
				user.setIdAlarmTypes(r.getString("id_alarm_types"));
				user.setIdStaffGroups(r.getString("id_staff_groups"));
				user.setIdEventTypes(r.getString("id_event_types"));
				user.setIpRegExp(r.getString("ip_regexp"));
				String json = r.getString("preferences");
				if (json != null) {
					Gson gson = new GsonBuilder()
							// .registerTypeAdapter(FilterConfig.class, new FilterConfigInstanceCreator())
							.registerTypeAdapter(FilterConfig.class, new FilterConfigTypeAdapter())
							.create();
					user.setPreferences(gson.fromJson(json, Preferences.class));
				}
				users.add(user);
			}
			return new BaseListLoadResult<User>(users);
		} catch (Exception e) {
			LOG.error(q, e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	@Override
	public void updateUserChildTable(int userId, List<Integer> list, UserChildTables tableData) throws MetaException {
		require("updateUserChildTable", UserRights.ADMIN);
		Connection con = Tools.getCon();
		PreparedStatement ps = null;
		try {
			con.setAutoCommit(false);
			ps = con.prepareStatement(String.format("DELETE FROM %s WHERE id_user=?", tableData.childTable));
			ps.setInt(1, userId);
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
			ps.close();
			if (list != null) {
				for (int id : list) {
					ps = con.prepareStatement(String.format("INSERT INTO %s (id_user, %s) VALUES (?,?)",
							tableData.childTable, tableData.idField));
					ps.setInt(1, userId);
					ps.setInt(2, id);
					LOG.debug(Tools.stripObject(ps));
					ps.executeUpdate();
					ps.close();
				}
			}
			con.commit();
		} catch (SQLException e) {
			try {
				con.rollback();
			} catch (Exception se) {
			}
			LOG.error(Tools.stripObject(ps), e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, ps, null);
		}
	}

	@Override
	public void updateUserPreferences(int userId, Preferences pref) throws MetaException {
		require("updateUserPreferences", UserRights.ADMIN);
		Connection con = null;
		PreparedStatement ps = null;

		try {
			con = Tools.getCon();
			ps = con.prepareStatement("UPDATE users SET preferences=? WHERE id_user=?");
			Gson gson = new GsonBuilder().registerTypeAdapter(FilterConfig.class, new FilterConfigTypeAdapter())
					.create();
			ps.setString(1, gson.toJson(pref));
			ps.setInt(2, userId);
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
		} catch (Exception e) {
			LOG.error("updateUserPreferences", e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, ps, null);
		}
	}

	@Override
	public void deleteUser(int id) throws MetaException {
		require("deleteUser", UserRights.ADMIN);
		deleteRecord("users", "id_user", id);
	}

	@Override
	public void updateUsers(List<RecordChange> modifiedRecords) throws MetaException {
		require("updateUsers", UserRights.ADMIN);
		batchUpdate("users", "id_user", modifiedRecords, null);
	}

	@Override
	public int createUser(User user) throws MetaException {
		require("createUser", UserRights.ADMIN);

		Connection con = Tools.getCon();
		PreparedStatement ps = null;
		ResultSet r = null;
		String q = "";

		try {
			q = "INSERT INTO users " +
					"(login, md5_pwd, name, id_user_rights, ip_regexp) " +
					"VALUES (?,?,?,?,?)";

			ps = con.prepareStatement(q, Statement.RETURN_GENERATED_KEYS);
			int i = 1;

			ps.setString(i++, user.getLogin());
			ps.setString(i++, user.getMd5Pwd());
			ps.setString(i++, user.getName());
			ps.setInt(i++, user.getIdUserRights());
			ps.setString(i++, user.getIpRegExp());
			LOG.debug(Tools.stripObject(ps));

			ps.executeUpdate();
			r = ps.getGeneratedKeys();
			r.next();

			int id = r.getInt(1);

			return id;

		} catch (SQLException | NullPointerException e) {
			LOG.error(Tools.stripObject(ps));
			handleInsertUpdateException(e);
			return 0;
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}

	@Override
	public BaseModel getSettings() throws MetaException {
		// FIXME: ALL?
		require("getSettings", UserRights.all());
		// require("getSettings", UserRights.ADMIN);

		BaseModel settings = new BaseModel();
		settings.setAllowNestedValues(false);

		for (ConfigSetting cfg : Config.getValues()) {
			try {
				String value = Config.get(cfg.key);
				if (cfg.klass.equals(Integer.class)) {
					settings.set(cfg.key, Integer.parseInt(value));
				} else if (cfg.klass.equals(Boolean.class)) {
					settings.set(cfg.key, Boolean.parseBoolean(value));
				} else {
					settings.set(cfg.key, value);
				}
			} catch (NullPointerException | NumberFormatException e) {
				LOG.error("[{}]: {}", cfg.key, e.toString());
			}
		}

		Map<String, Boolean> alarms = new HashMap<String, Boolean>();
		for (AlarmTypes a : AlarmTypes.values()) {
			if (a.isPreference())
				alarms.put(a.getKey(), a.isConnection());
		}
		for (String key : alarms.keySet()) {
			try {
				String text = "";
				for (String l : Files.readAllLines(Paths.get(SystemBootstrap.contextPath + key + ".txt"),
						StandardCharsets.ISO_8859_1))
					text += l + " ";
				settings.set("alarm." + key + ".text", text);
				text = "";
				for (String l : Files.readAllLines(Paths.get(SystemBootstrap.contextPath + key + "_restore.txt"),
						StandardCharsets.ISO_8859_1))
					text += l + " ";
				settings.set("alarm." + key + ".text_restore", text);
			} catch (IOException e) {
				LOG.error("Alarm e-mail html read error ({}): {}", key, e.toString());
			}
		}

		return settings;
	}

	@Override
	public void setSettings(BaseModel settings) throws MetaException {
		require("setSettings", UserRights.ADMIN);

		for (ConfigSetting cfg : Config.getValues()) {
			try {
				if (cfg.klass.equals(Integer.class)) {
					Config.set(cfg.key, (Integer) settings.get(cfg.key) + "");
				} else if (cfg.klass.equals(Boolean.class)) {
					Config.set(cfg.key, (Boolean) settings.get(cfg.key) + "");
				} else {
					Config.set(cfg.key, (String) settings.get(cfg.key));
				}
			} catch (NullPointerException | NumberFormatException e) {
				LOG.error("[{}] : {}", cfg.key, e.toString());
				Config.set(cfg.key, cfg.def);
			}
		}

		Map<String, Boolean> alarms = new HashMap<String, Boolean>();
		for (AlarmTypes a : AlarmTypes.values()) {
			if (a.isPreference())
				alarms.put(a.getKey(), a.isConnection());
		}
		for (String key : alarms.keySet()) {
			try {
				String text = settings.get("alarm." + key + ".text");
				List<String> lines = new ArrayList<String>();
				if (text != null)
					lines = Arrays.asList(text.split(" "));
				Files.write(Paths.get(SystemBootstrap.contextPath + key + ".txt"), lines, StandardCharsets.ISO_8859_1);
				text = settings.get("alarm." + key + ".text_restore");
				if (text != null)
					lines = Arrays.asList(text.split(" "));
				Files.write(Paths.get(SystemBootstrap.contextPath + key + "_restore.txt"), lines,
						StandardCharsets.ISO_8859_1);
			} catch (IOException e) {
				LOG.error(SystemBootstrap.contextPath + key + ".txt", e.toString());
			}
		}

		try {
			Config.save();
			InterfacesDaemon.getInstance().updateSettings();
			if (SystemBootstrap.settings.isFreeswitch()) {
				FreeSwitchController.shutdown();
				FreeSwitchController.createInstance();
			}
			if (SystemBootstrap.settings.isYealink())
				YealinkDaemon.getInstance().updateSettings();
			if (SystemBootstrap.settings.isMarquee())
				MarqueeDaemon.getInstance().updateSettings();
			if (SystemBootstrap.settings.isSmartHospitality())
				SmartHospitalityDaemon.getInstance().updateSettings();
			if (SystemBootstrap.settings.isSurgicalCenter())
				SurgicalCenterDaemon.getInstance().updateSettings();
			if (SystemBootstrap.settings.isCentrak()) {
				CentrakDaemon.shutdown();
				CentrakDaemon.createInstance();
			}
			if (SystemBootstrap.settings.isTasy()) {
				TasyDaemon.shutdown();
				TasyDaemon.createInstance();
			}
		} catch (IOException e) {
			LOG.error("Error saving config", e);
			throw new MetaException(e.getMessage());
		}
	}

	@Override
	public void testEmail(BaseModel settings, BaseModel test) throws MetaException {
		require("testEmail", UserRights.ADMIN);

		try {
			MailSettings ms = new MailSettings();
			ms.setServer(settings.get("email.server"));
			ms.setPort(settings.get("email.port"));
			ms.setSecurity(MailSecurity.valueOf(settings.get("email.security")));
			ms.setUser(settings.get("email.user"));
			ms.setPassword(settings.get("email.password"));
			ms.setFrom(settings.get("email.from"));
			Mailer.send(ms, test.get("to"), test.get("cc"), test.get("bcc"), test.get("subject"), test.get("text"));
		} catch (Exception e) {
			throw new MetaException(e.toString() + " (" + e.getMessage() + ")");
		}
	}

	@Override
	public PagingLoadResult<ModelData> getEvents(int hours, List<Integer> categoryFilters,
			FilterPagingLoadConfig config) throws MetaException {
		User user = require("getEvents", UserRights.all());

		Connection con = Tools.getCon();
		Statement s = null;
		ResultSet r = null;
		String q = "";

		try {
			int totalLength = 0;
			String where = "";
			if (hours > 0) {
				String eventTypeFilters = "";
				if (user.getUserRights() != UserRights.ADMIN) {
					eventTypeFilters = user.getIdEventTypes().toString().replaceAll("\\[|\\]", "");
				}

				Calendar cal = Calendar.getInstance();
				cal.add(Calendar.HOUR, -hours);
				where = " WHERE t0 >= " + cal.getTimeInMillis();
				if (categoryFilters != null) {
					where += " AND id_event_category IN (" + categoryFilters.toString().replaceAll("\\[|\\]", "") + ")";
				}
				if (!eventTypeFilters.isEmpty()) {
					where += " AND id_event_type IN (" + eventTypeFilters + ")";
				}
				if (user.getUserRights() == UserRights.ANALISTA) {
					where += " AND t0_event_data='" + user.getLogin() + "'";
				}
			} else {
				where = getWhereFromFilter(config.getFilterConfigs(), true);
			}
			q = "SELECT COUNT(*) FROM view_events" + where;
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);
			r.next();
			totalLength = r.getInt(1);

			s.close();
			s = null;
			r.close();
			r = null;

			q = "SELECT * FROM view_events" + where;
			String sortField = config.getSortField();
			if (sortField != null) {
				q += " ORDER BY " + sortField;
				if (config.getSortDir().equals(SortDir.DESC))
					q += " DESC";
			}
			q += " LIMIT " + config.getOffset() + "," + config.getLimit();
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			List<ModelData> events = new ArrayList<ModelData>();
			while (r.next()) {
				ModelData event = new BaseModel();
				event.set("id_event", r.getInt("id_event"));
				event.set("id_mv_bed", r.getString("id_mv_bed"));
				event.set("id_mv",
						r.getObject("id_mv") == null ? null : ((BigInteger) r.getObject("id_mv")).longValue());
				event.set("last_id_mv", r.getObject("last_id_mv") == null ? null
						: ((BigInteger) r.getObject("last_id_mv")).longValue());
				event.set("t0", r.getLong("t0"));
				event.set("id_t0_event_source", r.getInt("id_t0_event_source"));
				event.set("t0_event_source", r.getString("t0_event_source"));
				event.set("t0_event_data", r.getString("t0_event_data"));
				event.set("t1", (Long) r.getObject("t1"));
				event.set("id_t1_event_source", (Integer) r.getObject("id_t1_event_source"));
				event.set("t1_event_source", r.getString("t1_event_source"));
				event.set("t1_event_data", r.getString("t1_event_data"));
				event.set("t2", (Long) r.getObject("t2"));
				event.set("id_t2_event_source", (Integer) r.getObject("id_t2_event_source"));
				event.set("t2_event_source", r.getString("t2_event_source"));
				event.set("t2_event_data", r.getString("t2_event_data"));
				event.set("t3", (Long) r.getObject("t3"));
				event.set("id_t3_event_source", (Integer) r.getObject("id_t3_event_source"));
				event.set("t3_event_source", r.getString("t3_event_source"));
				event.set("t3_event_data", r.getString("t3_event_data"));
				event.set("id_event_category", r.getInt("id_event_category"));
				event.set("event_category", r.getString("event_category"));
				event.set("id_event_type", r.getInt("id_event_type"));
				event.set("event_type", r.getString("event_type"));
				event.set("id_building", r.getInt("id_building"));
				event.set("building", r.getString("building"));
				event.set("id_wing", r.getInt("id_wing"));
				event.set("wing", r.getString("wing"));
				event.set("room", r.getString("room"));
				event.set("bed", r.getString("bed"));
				event.set("t0_date", r.getString("t0_date"));
				event.set("t1_date", r.getString("t1_date"));
				event.set("t2_date", r.getString("t2_date"));
				event.set("t3_date", r.getString("t3_date"));
				event.set("accept_time", r.getLong("accept_time"));
				event.set("response_time", r.getLong("response_time"));
				event.set("activity_time", r.getLong("activity_time"));
				event.set("total_time", r.getLong("total_time"));
				event.set("handset_attendances", r.getString("handset_attendances"));
				event.set("card_attendances", r.getString("card_attendances"));
				event.set("cancel_reason", r.getString("cancel_reason"));
				event.set("remarks", r.getString("remarks"));
				events.add(event);
			}
			return new BasePagingLoadResult<ModelData>(events, config.getOffset(), totalLength);
		} catch (SQLException e) {
			LOG.error(q, e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	@Override
	public PagingLoadResult<ModelData> getMsfLog(FilterPagingLoadConfig config) throws MetaException {
		require("getMsfLog", UserRights.all());

		Connection con = Tools.getCon();
		Statement s = null;
		ResultSet r = null;
		String q = "";

		try {
			int totalLength = 0;
			String where = getWhereFromFilter(config.getFilterConfigs(), true);
			q = "SELECT COUNT(*) FROM view_msf_log" + where;
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);
			r.next();
			totalLength = r.getInt(1);

			s.close();
			s = null;
			r.close();
			r = null;

			q = "SELECT * FROM view_msf_log" + where;
			String sortField = config.getSortField();
			if (sortField != null) {
				q += " ORDER BY " + sortField;
				if (config.getSortDir().equals(SortDir.DESC))
					q += " DESC";
			}
			q += " LIMIT " + config.getOffset() + "," + config.getLimit();
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			List<ModelData> events = new ArrayList<ModelData>();
			while (r.next()) {
				ModelData event = new BaseModel();
				event.set("id_msf_log", r.getInt("id_msf_log"));
				event.set("id_event", r.getInt("id_event"));
				event.set("id_msf_state", r.getInt("id_msf_state"));
				event.set("id_handset", r.getInt("id_handset"));
				event.set("handset", r.getString("handset"));
				event.set("staff_member", r.getString("staff_member"));
				event.set("address", r.getString("address"));
				event.set("s0_t1", (Long) r.getObject("s0_t1"));
				event.set("s1_t1", (Long) r.getObject("s1_t1"));
				event.set("s2_t1", (Long) r.getObject("s2_t1"));
				event.set("s0_elapsed", (Long) r.getObject("s0_elapsed"));
				event.set("s1_elapsed", (Long) r.getObject("s1_elapsed"));
				event.set("s2_elapsed", (Long) r.getObject("s2_elapsed"));
				event.set("s0_date", r.getString("s0_date"));
				event.set("s1_date", r.getString("s1_date"));
				event.set("s2_date", r.getString("s2_date"));
				event.set("t0", r.getLong("t0"));
				event.set("t0_date", r.getString("t0_date"));
				event.set("id_event_category", r.getInt("id_event_category"));
				event.set("event_category", r.getString("event_category"));
				event.set("id_event_type", r.getInt("id_event_type"));
				event.set("event_type", r.getString("event_type"));
				event.set("id_building", r.getInt("id_building"));
				event.set("building", r.getString("building"));
				event.set("id_wing", r.getInt("id_wing"));
				event.set("wing", r.getString("wing"));
				event.set("room", r.getString("room"));
				event.set("bed", r.getString("bed"));
				event.set("msf_state", r.getString("msf_state"));
				events.add(event);
			}
			return new BasePagingLoadResult<ModelData>(events, config.getOffset(), totalLength);
		} catch (SQLException e) {
			LOG.error(q, e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	public static void updateAlarmEvent(int id, String emailResult) {
		Connection con = null;
		PreparedStatement ps = null;

		try {
			con = Tools.getCon();
			ps = con.prepareStatement("UPDATE alarms SET email_result=? WHERE id_alarm=?");
			ps.setString(1, emailResult);
			ps.setInt(2, id);
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
		} catch (Exception e) {
			LOG.error(Tools.stripObject(ps), e);
		} finally {
			DbUtils.closeQuietly(con, ps, null);
		}
	}

	public static int createAlarmEvent(AlarmTypes type, boolean alarm, Map<String, String> vars) throws MetaException {
		Connection con = null;
		PreparedStatement ps = null;
		ResultSet r = null;

		try {
			con = Tools.getCon();
			ps = con.prepareStatement(
					"INSERT INTO alarms (alarm_epoch, id_alarm_type, alarm, alarm_data) VALUES (?,?,?,?)",
					PreparedStatement.RETURN_GENERATED_KEYS);
			int i = 1;
			ps.setLong(i++, System.currentTimeMillis());
			ps.setInt(i++, type.getId());
			ps.setBoolean(i++, alarm);
			String data = "";
			for (String key : type.getVars()) {
				data += AlarmTypes.getVarDesc(key) + ": " + vars.get(key) + " ";
			}
			ps.setString(i++, data.trim());
			LOG.debug(Tools.stripObject(ps));

			ps.executeUpdate();

			r = ps.getGeneratedKeys();
			r.next();
			return r.getInt(1);

		} catch (Exception e) {
			LOG.error(Tools.stripObject(ps), e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}

	@Override
	public PagingLoadResult<ModelData> getAlarms(int hours, List<Integer> alarmFilters, FilterPagingLoadConfig config)
			throws MetaException {
		require("getAlarms", UserRights.all());

		Connection con = Tools.getCon();
		Statement s = null;
		ResultSet r = null;
		String q = "";

		try {
			String where = getWhereFromFilter(config.getFilterConfigs());
			if (hours > 0) {
				Calendar cal = Calendar.getInstance();
				cal.add(Calendar.HOUR, -hours);
				where += (where.contains("WHERE") ? " AND " : " WHERE ") + "alarm_epoch >= " + cal.getTimeInMillis();

			}
			if (alarmFilters != null && !where.contains("id_alarm_type")) {
				where += (where.contains("WHERE") ? " AND " : " WHERE ") +
						"id_alarm_type IN (" + alarmFilters.toString().replaceAll("\\[|\\]", "") + ")";
			}

			int totalLength = 0;
			q = "SELECT COUNT(*) FROM view_alarms" + where;
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);
			r.next();
			totalLength = r.getInt(1);

			s.close();
			s = null;
			r.close();
			r = null;

			q = "SELECT * FROM view_alarms" + where;
			String sortField = config.getSortField();
			if (sortField != null) {
				q += " ORDER BY " + sortField;
				if (config.getSortDir().equals(SortDir.DESC))
					q += " DESC";
			}
			q += " LIMIT " + config.getOffset() + "," + config.getLimit();
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			List<ModelData> alarms = new ArrayList<ModelData>();
			while (r.next()) {
				ModelData alarm = new BaseModel();
				alarm.set("id_alarm", r.getInt("id_alarm"));
				alarm.set("id_alarm_type", r.getInt("id_alarm_type"));
				alarm.set("alarm", r.getBoolean("alarm"));
				alarm.set("alarm_type", r.getString("alarm_type"));
				alarm.set("alarm_data", r.getString("alarm_data"));
				alarm.set("email_result", r.getString("email_result"));
				alarm.set("alarm_epoch", r.getLong("alarm_epoch"));
				alarm.set("alarm_date", r.getString("alarm_date"));
				alarms.add(alarm);
			}
			return new BasePagingLoadResult<ModelData>(alarms, config.getOffset(), totalLength);
		} catch (SQLException e) {
			LOG.error(q, e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	private String[] toStringArray(List<String> list) {
		String[] a = new String[list.size()];
		list.toArray(a);
		return a;
	}

	@Override
	public <L extends ListLoadConfig> String getPdf(L config, ExportTypes export) throws MetaException {
		require("getPdf", UserRights.all());
		if (!"true".equals(Config.get("pdf.enabled"))) {
			throw new MetaException("Geração de PDF desabilitada no momento");
		}
		switch (export) {
			case ALARMS:
				return getPdf(config, export,
						new String[] { "ID", "Alarme", "Data", "Tipo", "Dados", "Resultado do email" },
						new String[] { "id_alarm", "alarm", "alarm_date", "alarm_type", "alarm_data", "email_result" },
						"SELECT * FROM view_alarms",
						null);
			case BEDS: {
				List<String> labels = new ArrayList<String>(Arrays.asList("Unidade", "Ala", "Quarto", "Leito"));
				List<String> fields = new ArrayList<String>(Arrays.asList("building", "wing", "room", "bed"));

				if (SystemBootstrap.settings.isTapTransmitter()) {
					labels.add("Envio de pager");
					fields.add("tap_actions");
				}
				if (SystemBootstrap.settings.hasHandset()) {
					labels.add("Chamada de ramais móveis");
					fields.add("msf_actions");
				}

				return getPdf(config, export,
						toStringArray(labels),
						toStringArray(fields),
						"SELECT * FROM view_beds",
						null);
			}
			case EVENT_CATEGORIES:
				return getPdf(config, export,
						new String[] { "ID", "Categoria de evento" },
						new String[] { "id_event_category", "event_category" },
						"SELECT * FROM event_categories",
						null);
			case EVENT_TYPES: {
				List<String> labels = new ArrayList<String>(Arrays.asList("ID", "Categoria", "Prioridade",
						"Tipo de evento", "Serviços", "Preferencial", "Timeout", "Cor"));
				List<String> fields = new ArrayList<String>(Arrays.asList("id_event_type", "event_category", "priority",
						"event_type", "mv_event", "preferred", "timeout", "background"));

				if (SystemBootstrap.settings.isRauland()) {
					labels.add("Rauland");
					fields.add("r4");
				}
				if (SystemBootstrap.settings.isRaulandMarquee()) {
					labels.add("Ramal R5K");
					fields.add("r5_ext");
				}
				if (SystemBootstrap.settings.isFreeswitch()) {
					labels.add("Ramal");
					fields.add("extension");
				}
				if (SystemBootstrap.settings.isHl7()) {
					labels.add("HL7");
					fields.add("hl7");
				}
				String filter = " WHERE id_event_type<>0";
				if (SystemBootstrap.settings.isRfid()) {
					filter = "";
				}
				return getPdf(config, export,
						toStringArray(labels),
						toStringArray(fields),
						"SELECT a.*, b.mv_event, c.event_category FROM event_types a LEFT JOIN mv_events b ON a.id_mv_event=b.id_mv_event "
								+ "LEFT JOIN event_categories c ON a.id_event_category=c.id_event_category" + filter,
						new ExportFormatter() {

							@Override
							public String formatField(String field, ResultSet r) {
								try {
									if (field.equals("background"))
										return "<span style=\"width: 100px; text-align: center; display: block; color:"
												+ r.getString("color") + "; background: " + r.getString("background")
												+ ";\">" + r.getString("background") + "</span>";
									else
										return r.getString(field);
								} catch (Exception e) {
									return e.getMessage();
								}
							}
						});
			}
			case EVENTS: {
				List<String> labels = new ArrayList<String>(Arrays.asList("ID", "Categoria", "Tipo", "T0 Origem",
						"T0 Dados", "T1 Origem", "T1 Dados", "T2 Origem", "T2 Dados", "Unidade", "Ala", "Quarto",
						"Leito", "Data", "Resposta", "Atividade", "Total", "Observações", "Cancelamento"));
				List<String> fields = new ArrayList<String>(Arrays.asList("id_event", "event_category", "event_type",
						"t0_event_source", "t0_event_data", "t1_event_source", "t1_event_data", "t2_event_source",
						"t2_event_data", "building", "wing", "room", "bed", "t0_date", "response", "activity", "total",
						"remarks", "cancel_reason"));

				if (SystemBootstrap.settings.hasHandset()) {
					labels.add("Ramais móveis");
					fields.add("handset_attendances");
				}
				if (SystemBootstrap.settings.isTapTransmitter()) {
					labels.add("Cartões");
					fields.add("card_attendances");
				}

				return getPdf(config, export,
						toStringArray(labels),
						toStringArray(fields),
						"SELECT * FROM view_events",
						null);
			}
			case TRANSPORTS: {
				List<String> labels = new ArrayList<String>(Arrays.asList("ID", "Atendimento", "Solicitante",
						"Paciente", "Transporte", "Tipo", "T0 Origem", "T0 Dados", "T1 Origem", "T1 Dados", "T2 Origem",
						"T2 Dados", "T3 Origem", "T3 Dados", "T4 Origem", "T4 Dados", "Setor", "Origem", "Destino",
						"Data", "Alocação", "Aceite", "Início", "Atividade", "Total", "Observações", "Cancelamento"));
				List<String> fields = new ArrayList<String>(
						Arrays.asList("id_transport", "id_patient", "requester_name", "patient_name", "transport_type",
								"transport_reason", "t0_event_source", "t0_event_data", "t1_event_source",
								"t1_event_data", "t2_event_source", "t2_event_data", "t3_event_source", "t3_event_data",
								"t4_event_source", "t4_event_data", "sector0", "bed0", "bed1", "t0_date", "allocation",
								"accept", "response", "activity", "total", "remarks", "cancel_reason"));

				if (SystemBootstrap.settings.hasHandset()) {
					labels.add("Ramais móveis");
					fields.add("handsets");
					labels.add("Grupo");
					fields.add("staff_group");
				}

				return getPdf(config, export,
						toStringArray(labels),
						toStringArray(fields),
						"SELECT * FROM view_transports",
						new ExportFormatter() {
							@Override
							public String formatField(String field, ResultSet r) {
								try {
									if (field.equals("bed0")) {
										return String.format("%s/%s-%s:%s", r.getString("building0"),
												r.getString("wing0"), r.getString("room0"), r.getString("bed0"));
									} else if (field.equals("bed1")) {
										return String.format("%s/%s-%s:%s", r.getString("building1"),
												r.getString("wing1"), r.getString("room1"), r.getString("bed1"));
									} else {
										return r.getString(field);
									}
								} catch (Exception e) {
									return e.getMessage();
								}
							}
						});
			}
			case INTERFACES:
				return getPdf(config, export,
						new String[] { "Tipo", "ID", "Interface", "IP", "Porta", "Configuração" },
						new String[] { "interface_type", "id_interface", "interface", "address", "port", "setup" },
						"SELECT * FROM view_all_interfaces",
						null);
			case HANDSET_ATTENDANCES:
				return getPdf(config, export,
						new String[] { "ID", "ID Evento", "Categoria", "Tipo do evento", "Unidade", "Ala", "Quarto",
								"Leito", "Nome", "Terminal", "Login", "Estado", "Data aceite", "Data início",
								"Data término", "Aceite", "Início", "Término" },
						new String[] { "id_msf_log", "id_event", "event_category", "event_type", "building", "wing",
								"room", "bed", "handset", "address", "staff_member", "msf_state", "s0_date", "s1_date",
								"s2_date", "s0_elapsed_fmt", "s1_elapsed_fmt", "s2_elapsed_fmt" },
						"SELECT * FROM view_msf_log",
						null);
			case HANDSET_TRANSPORT_ATTENDANCES: {
				return getPdf(config, export,
						new String[] { "ID", "ID Transporte", "Atendimento", "Solicitante", "Paciente", "Transporte",
								"Tipo", "Setor", "Origem", "Destino", "Agente", "Grupo", "Terminal", "Login", "Estado",
								"Data aceite", "Data início", "Data término", "Rejeições", "Timeouts", "Cobertura",
								"Aceite", "Início", "Término" },
						new String[] { "id_msf_log", "id_transport", "id_patient", "requester_name", "patient_name",
								"transport_type", "transport_reason", "sector0", "bed0", "bed1", "handset", "address",
								"staff_member", "staff_group", "msf_state", "s0_date", "s1_date", "s2_date", "reject",
								"timeout", "out_of_range", "s0_elapsed_fmt", "s1_elapsed_fmt", "s2_elapsed_fmt" },
						"SELECT * FROM view_msf_log2",
						new ExportFormatter() {
							@Override
							public String formatField(String field, ResultSet r) {
								try {
									if (field.equals("bed0")) {
										return String.format("%s/%s-%s:%s", r.getString("building0"),
												r.getString("wing0"), r.getString("room0"), r.getString("bed0"));
									} else if (field.equals("bed1")) {
										return String.format("%s/%s-%s:%s", r.getString("building1"),
												r.getString("wing1"), r.getString("room1"), r.getString("bed1"));
									} else {
										return r.getString(field);
									}
								} catch (Exception e) {
									return e.getMessage();
								}
							}
						});
			}
			case CARD_ATTENDANCES:
				return getPdf(config, export,
						new String[] { "ID", "ID Evento", "Categoria", "Tipo do evento", "Unidade", "Ala", "Quarto",
								"Leito", "Nome", "Cartão", "Entrada", "Duração", "Saída", "Tipo de saída" },
						new String[] { "id_attendance", "id_event", "event_category", "event_type", "building", "wing",
								"room", "bed", "staff_member", "card", "enter_date", "elapsed_fmt", "exit_date",
								"exit_reason" },
						"SELECT * FROM view_attendances",
						null);
			case HANDSETS:
				return getPdf(config, export,
						new String[] { "ID", "Ramal", "Descrição", "Grupos" },
						new String[] { "id_handset", "address", "handset", "group_list" },
						"SELECT * FROM view_handsets",
						null);
			case GROUPS:
				// TODO: view_staff_groups
				return getPdf(config, export,
						new String[] { "ID", "Grupo", "Terminais" },
						new String[] { "id_broadcast_group", "broadcast_group", "handset_list" },
						"SELECT * FROM view_broadcast_groups",
						null);
			case USERS:
				return getPdf(config, export,
						new String[] { "ID", "Usuário", "Nome", "Categorias", "Direitos" },
						new String[] { "id_user", "login", "name", "user_event_categories", "user_rights" },
						"SELECT * FROM view_users",
						null);
			case TAP:
				return getPdf(config, export,
						new String[] { "ID", "ID Evento", "Categoria", "Tipo do evento", "Unidade", "Ala", "Quarto",
								"Leito", "Pager", "Mensagem", "Resposta", "Data solicitação", "Data finalização",
								"Total" },
						new String[] { "id_tap_log", "id_event", "event_category", "event_type", "building", "wing",
								"room", "bed", "address", "message", "response", "start_date", "end_date", "total" },
						"SELECT * FROM view_tap_log",
						null);
			case HANDSET_EVENTS:
				return getPdf(config, export,
						new String[] { "ID", "Ramal", "Nome", "Agente", "Antena 0", "Sinal 0", "Antena 1", "Sinal 1",
								"Antena 2", "Sinal 2", "Antena 3", "Sinal 3", "Antena 4", "Sinal 4", "Resposta",
								"Atividade", "Total", "Observações", "Cancelamento" },
						new String[] { "id_handset_event", "address", "handset", "staff_member", "rpn0", "rssi0_perc",
								"rpn1", "rssi1_perc", "rpn2", "rssi2_perc", "rpn3", "rssi3_perc", "rpn4", "rssi4_perc",
								"t0_date", "response", "activity", "total", "remarks", "cancel_reason" },
						"SELECT * FROM view_handset_events",
						null);
			case HANDSET_LOG:
				return getPdf(config, export,
						new String[] { "ID", "Ramal", "Nome", "Data", "Bateria", "Carregando", "Antena 0", "Sinal 0",
								"Antena 1", "Sinal 1", "Antena 2", "Sinal 2", "Antena 3", "Sinal 3", "Antena 4",
								"Sinal 4", "Origem", "Release reason" },
						new String[] { "id_handset_log", "address", "handset", "check_date", "battery_perc", "charging",
								"rpn0", "rssi0_perc", "rpn1", "rssi1_perc", "rpn2", "rssi2_perc", "rpn3", "rssi3_perc",
								"rpn4", "rssi4_perc", "handset_log_src", "release_reason" },
						"SELECT * FROM view_handset_log",
						null);
			case STAFF:
				return getPdf(config, export,
						new String[] { "ID", "Nome", "Matrícula", "Cartão", "Pager" },
						new String[] { "id_staff_member", "staff_member", "registration", "card", "pager" },
						"SELECT * FROM staff_members",
						null);
			case BADGES:
				return getPdf(config, export,
						new String[] { "ID", "Identificação", "Nome" },
						new String[] { "id_badge", "badge", "badge_name" },
						"SELECT * FROM badges",
						null);
			default:
				break;
		}

		return null;
	}

	@Override
	public <L extends ListLoadConfig> String getTsv(L config, ExportTypes export, ExportFormat format)
			throws MetaException {
		require("getTsv", UserRights.all());
		switch (export) {
			case ALARMS:
				return getTsv(config, export, format,
						new String[] { "ID", "Alarme", "Data", "Tipo", "Dados", "Resultado do email" },
						new String[] { "id_alarm", "alarm", "alarm_date", "alarm_type", "alarm_data", "email_result" },
						"SELECT * FROM view_alarms",
						null);
			case EVENTS: {
				List<String> labels = new ArrayList<String>(Arrays.asList("ID", "Categoria", "Tipo", "T0 Origem",
						"T0 Dados", "T1 Origem", "T1 Dados", "T2 Origem", "T2 Dados", "T3 Origem", "T3 Dados",
						"Unidade", "Ala", "Quarto", "Leito", "Data", "Data aceite", "Data início", "Data finalização",
						"Aceite", "Início", "Atividade", "Total", "Observações", "Cancelamento"));
				List<String> fields = new ArrayList<String>(Arrays.asList("id_event", "event_category", "event_type",
						"t0_event_source", "t0_event_data", "t1_event_source", "t1_event_data", "t2_event_source",
						"t2_event_data", "t3_event_source", "t3_event_data", "building", "wing", "room", "bed",
						"t0_date", "t1_date", "t2_date", "t3_date", "accept", "response", "activity", "total",
						"remarks", "cancel_reason"));

				if (SystemBootstrap.settings.isMv()) {
					labels.addAll(Arrays.asList("Atend.", "Atend. ant.", "Leito MV"));
					fields.addAll(Arrays.asList("id_mv", "last_id_mv", "id_mv_bed"));
				}
				// if (SystemBootstrap.settings.isSpectralink()) {
				// labels.add("Ramais móveis");
				// fields.add("handset_attendances");
				// }
				if (SystemBootstrap.settings.isTapTransmitter()) {
					labels.add("Cartões");
					fields.add("card_attendances");
				}

				return getTsv(config, export, format,
						toStringArray(labels),
						toStringArray(fields),
						"SELECT * FROM view_events",
						null);
			}
			case TRANSPORTS: {
				List<String> labels = new ArrayList<String>(
						Arrays.asList("ID", "Atendimento", "Solicitante", "Paciente", "Nome social", "Tipo", "Motivo",
								"Precaução", "T0 Origem", "T0 Dados", "T1 Origem", "T1 Dados", "T2 Origem", "T2 Dados",
								"T3 Origem", "T3 Dados", "T4 Origem", "T4 Dados", "Setor O", "Unidade O", "Ala O",
								"Quarto O", "Leito O", "Setor D", "Unidade D", "Ala D", "Quarto D", "Leito D", "Data",
								"Alocação", "Aceite", "Início", "Atividade", "Total", "Observações", "Cancelamento"));
				List<String> fields = new ArrayList<String>(Arrays.asList("id_transport", "id_patient",
						"requester_name", "patient_name", "patient_social_name", "transport_type", "transport_reason",
						"precaution", "t0_event_source", "t0_event_data", "t1_event_source", "t1_event_data",
						"t2_event_source", "t2_event_data", "t3_event_source", "t3_event_data", "t4_event_source",
						"t4_event_data", "sector0", "building0", "wing0", "room0", "bed0", "sector1", "building1",
						"wing1", "room1", "bed1", "t0_date", "allocation", "accept", "response", "activity", "total",
						"remarks", "cancel_reason"));

				if (SystemBootstrap.settings.hasHandset()) {
					labels.add("Grupo");
					fields.add("staff_group");
					labels.add("Ramais móveis");
					fields.add("handsets");
				}

				return getTsv(config, export, format,
						toStringArray(labels),
						toStringArray(fields),
						"SELECT * FROM view_transports",
						null);
			}
			case HANDSET_ATTENDANCES:
				return getTsv(config, export, format,
						new String[] { "ID", "ID Evento", "Categoria", "Tipo do evento", "Unidade", "Ala", "Quarto",
								"Leito", "Nome", "Terminal", "Agente", "Estado", "Data evento", "Data aceite",
								"Data início", "Data término", "Aceite", "Início", "Término" },
						new String[] { "id_msf_log", "id_event", "event_category", "event_type", "building", "wing",
								"room", "bed", "handset", "address", "staff_member", "msf_state", "t0_date", "s0_date",
								"s1_date", "s2_date", "s0_elapsed_fmt", "s1_elapsed_fmt", "s2_elapsed_fmt" },
						"SELECT * FROM view_msf_log",
						null);
			case HANDSET_TRANSPORT_ATTENDANCES:
				return getTsv(config, export, format,
						new String[] { "ID", "ID Transporte", "Atendimento", "Solicitane", "Paciente", "Transporte",
								"Tipo", "Setor O", "Unidade O", "Ala O", "Quarto O", "Leito O", "Setor D", "Unidade D",
								"Ala D", "Quarto D", "Leito D", "Agente", "Grupo", "Terminal", "Login", "Estado",
								"Data", "Data aceite", "Data início", "Data término", "Rejeições", "Timeouts",
								"Cobertura", "Aceite", "Início", "Término" },
						new String[] { "id_msf_log", "id_transport", "id_patient", "requester_name", "patient_name",
								"transport_type", "transport_reason", "sector0", "building0", "wing0", "room0", "bed0",
								"sector1", "building1", "wing1", "room1", "bed1", "handset", "address", "staff_member",
								"staff_group", "msf_state", "t0_date", "s0_date", "s1_date", "s2_date", "reject",
								"timeout", "out_of_range", "s0_elapsed_fmt", "s1_elapsed_fmt", "s2_elapsed_fmt" },
						"SELECT * FROM view_msf_log2",
						null);
			case CARD_ATTENDANCES:
				return getTsv(config, export, format,
						new String[] { "ID", "ID Evento", "Categoria", "Tipo do evento", "Unidade", "Ala", "Quarto",
								"Leito", "Nome", "Grupos", "Cartão", "Entrada", "Duração", "Saída", "Tipo de saída" },
						new String[] { "id_attendance", "id_event", "event_category", "event_type", "building", "wing",
								"room", "bed", "staff_member", "groups", "card", "enter_date", "elapsed_fmt",
								"exit_date", "exit_reason" },
						"SELECT * FROM view_attendances",
						null);
			case TAP:
				return getTsv(config, export, format,
						new String[] { "ID", "ID Evento", "Categoria", "Tipo do evento", "Unidade", "Ala", "Quarto",
								"Leito", "Pager", "Mensagem", "Resposta", "Data solicitação", "Data finalização",
								"Total" },
						new String[] { "id_tap_log", "id_event", "event_category", "event_type", "building", "wing",
								"room", "bed", "address", "message", "response", "start_date", "end_date", "total" },
						"SELECT * FROM view_tap_log",
						null);
			case BEDS: {
				List<String> labels = new ArrayList<String>(
						Arrays.asList("Unidade", "Ala", "Quarto", "Leito", "Eventos/Tarefas"));
				List<String> fields = new ArrayList<String>(
						Arrays.asList("building", "wing", "room", "bed", "event_tasks"));

				return getTsv(config, export, format,
						toStringArray(labels),
						toStringArray(fields),
						"SELECT * FROM view_beds",
						null);
			}
			case EVENT_CATEGORIES:
				return getTsv(config, export, format,
						new String[] { "ID", "Categoria de evento" },
						new String[] { "id_event_category", "event_category" },
						"SELECT * FROM event_categories",
						null);
			case EVENT_TYPES: {
				List<String> labels = new ArrayList<String>(Arrays.asList("ID", "Categoria", "Prioridade",
						"Tipo de evento", "Serviços", "Preferencial", "Timeout", "Cor"));
				List<String> fields = new ArrayList<String>(Arrays.asList("id_event_type", "event_category", "priority",
						"event_type", "mv_event", "preferred", "timeout", "background"));

				if (SystemBootstrap.settings.isRauland()) {
					labels.add("Rauland");
					fields.add("r4");
				}
				if (SystemBootstrap.settings.isFreeswitch()) {
					labels.add("Ramal");
					fields.add("extension");
				}
				if (SystemBootstrap.settings.isHl7()) {
					labels.add("HL7");
					fields.add("hl7");
				}

				String filter = " WHERE id_event_type<>0";
				if (SystemBootstrap.settings.isRfid()) {
					filter = "";
				}

				return getTsv(config, export, format,
						toStringArray(labels),
						toStringArray(fields),
						"SELECT a.*, b.mv_event, c.event_category FROM event_types a LEFT JOIN mv_events b ON a.id_mv_event=b.id_mv_event "
								+ "LEFT JOIN event_categories c ON a.id_event_category=c.id_event_category" + filter,
						null);
			}
			case HANDSETS:
				return getTsv(config, export, format,
						new String[] { "ID", "Ramal", "Descrição", "Grupos" },
						new String[] { "id_handset", "address", "handset", "group_list" },
						"SELECT * FROM view_handsets",
						null);
			case HANDSET_LOG:
				return getTsv(config, export, format,
						new String[] { "ID", "Ramal", "Nome", "Login", "Data", "Bateria", "Carregando", "Antena 0",
								"Sinal 0", "Antena 1", "Sinal 1", "Antena 2", "Sinal 2", "Antena 3", "Sinal 3",
								"Antena 4", "Sinal 4", "Origem", "Release reason" },
						new String[] { "id_handset_log", "address", "handset", "staff_member", "check_date",
								"battery_perc", "charging", "rpn0", "rssi0_perc", "rpn1", "rssi1_perc", "rpn2",
								"rssi2_perc", "rpn3", "rssi3_perc", "rpn4", "rssi4_perc", "handset_log_src",
								"release_reason" },
						"SELECT * FROM view_handset_log",
						null);
			case HANDSET_EVENTS:
				return getTsv(config, export, format,
						new String[] { "ID", "Ramal", "Nome", "Agente", "Antena 0", "Sinal 0", "Antena 1", "Sinal 1",
								"Antena 2", "Sinal 2", "Antena 3", "Sinal 3", "Antena 4", "Sinal 4", "Resposta",
								"Atividade", "Total", "Observações", "Cancelamento" },
						new String[] { "id_handset_event", "address", "handset", "staff_member", "rpn0", "rssi0_perc",
								"rpn1", "rssi1_perc", "rpn2", "rssi2_perc", "rpn3", "rssi3_perc", "rpn4", "rssi4_perc",
								"t0_date", "response", "activity", "total", "remarks", "cancel_reason" },
						"SELECT * FROM view_handset_events",
						null);
			case STAFF:
				return getTsv(config, export, format,
						new String[] { "ID", "Nome", "Matrícula", "Cartão", "Pager", "Observações",
								"Parâmetros de login", "Dados de login", "Perfil de alarme", "Grupos" },
						new String[] { "id_staff_member", "staff_member", "registration", "card", "pager", "remarks",
								"login_data", "data_label", "handset_alarm_setup", "Groups" },
						"SELECT * FROM view_staff_members",
						null);
			case BADGES:
				return getTsv(config, export, format,
						new String[] { "ID", "Identificação", "Nome" },
						new String[] { "id_badge", "badge", "badge_name" },
						"SELECT * FROM badges",
						null);

			case TAG_TRACKING:
				return getTsv(config, export, format,
						new String[] { "ID", "ID Tag", "Tag",
								"Unidade", "Ala", "Quarto", "Leito",
								"Entrada", "Saída", "Duração",
								"Aviso", "Paciente", "Data", "Agente", "Matrícula", "Ativo", "Código" },
						new String[] { "id_centrak_tag_tracking", "id_centrak_tag", "tag",
								"building", "wing", "room", "bed",
								"t0_date", "t1_date", "duration",
								"id_mv", "patient", "surgery_date", "staff_member", "registration", "asset", "code" },
						"SELECT " +
								"ctt.id_centrak_tag_tracking," +
								"ct.id_centrak_tag, ct.tag," +
								"b.id_building, b.building, b.id_wing, b.wing, b.id_room, b.room, b.id_bed, b.bed, b.beds,"
								+
								"ctt.t0, ctt.t1," +
								"DATE_FORMAT(FROM_UNIXTIME((ctt.t0 / 1000)), '%d/%m/%Y %H:%i:%s') AS t0_date," +
								"DATE_FORMAT(FROM_UNIXTIME((ctt.t1 / 1000)), '%d/%m/%Y %H:%i:%s') AS t1_date," +
								"((ctt.t1 - ctt.t0) / 1000) AS duration," +
								"s.id_mv, s.patient, s.setup_start, " +
								"DATE_FORMAT(FROM_UNIXTIME((s.setup_start / 1000)), '%d/%m/%Y %H:%i:%s') AS `surgery_date`,"
								+
								"sm.staff_member, sm.registration," +
								"a.asset, a.`code` " +
								"FROM " +
								"centrak_tag_tracking ctt " +
								"JOIN view_centrak_tags ct ON ctt.id_centrak_tag = ct.id_centrak_tag " +
								"JOIN view_beds b ON ctt.id_bed = b.id_bed " +
								"LEFT JOIN surgeries s ON ct.id_surgery=s.id_surgery " +
								"LEFT JOIN staff_members sm ON ct.id_staff_member=sm.id_staff_member " +
								"LEFT JOIN assets a ON ct.id_asset=a.id_asset",
						null);
			case CLEANING_NOC:
				return getTsv(config, export, format,
						new String[] { "Atendimento", "Leito MV", "Tipo", "Unidade", "Ala", "Quarto", "Leito",
								"Tipo saída", "Saída", "Solicitação hig.", "Início hig.", "Fim hig.", "Início PL",
								"Fim PL", "Solicitação man.", "Início manut.", "Fim manut.", "Início hig.2",
								"Fim hig.2", /* "Início PL2", "Fim PL2", */"Canc. hig.", "Canc. manut.", "Realizado",
								"Ag. Hig.", "Hig.", "Ag. PL", "PL", "Ag. M", "Manutenção", "Total giro" },
						new String[] { "cd_atendimento", "cd_leito", "tp_leito", "building", "wing", "room", "bed",
								"tp_saida_leito", "sp_date", "ph_date", "l0_date", "l1_date", "p0_date", "p1_date",
								"sm_date", "m0_date", "m1_date", "l20_date", "l21_date",
								/* "p20_date", "p21_date", */ "cl_date", "cm_date", "f_date", "ag_l", "l", "ag_p", "p",
								"ag_m", "m", "t" },
						"SELECT cd_atendimento, cd_leito, tp_leito, building, wing, room, bed, tp_saida_leito, sp_date, ph_date, l0_date, l1_date, p0_date, p1_date,"
								+ "sm_date,m0_date,m1_date,l20_date, l21_date, p20_date, p21_date,cl_date,cm_date,f_date,"
								+ "CONCAT('',SEC_TO_TIME(ag_l)) AS ag_l,"
								+ "CONCAT('',SEC_TO_TIME(l)) AS l,"
								+ "CONCAT('',SEC_TO_TIME(ag_p)) AS ag_p,"
								+ "CONCAT('',SEC_TO_TIME(p)) AS p,"
								+ "CONCAT('',SEC_TO_TIME(ag_m)) AS ag_m,"
								+ "CONCAT('',SEC_TO_TIME(m)) AS m,"
								+ "CONCAT('',SEC_TO_TIME(t)) AS t"
								+ " FROM view_noc",
						null);
			case CLEANING_NOC_AVG:
				return getTsv(config, export, format,
						new String[] { "Data", "Ag. higienização", "Higienização", "Ag. pós-limpeza", "Pós-limpeza",
								"Ag. manutenção", "Manutenção", "Total" },
						new String[] { "sp", "ag_l_time", "l_time", "ag_p_time", "p_time", "ag_m_time", "m_time",
								"t_time" },
						"SELECT * FROM view_noc_avg",
						null);
			default:
				break;
		}

		return null;
	}

	private interface ExportFormatter {
		public String formatField(String field, ResultSet r);
	}

	private <L extends ListLoadConfig> String getPdf(L config, ExportTypes export, String[] columns, String[] fields,
			String query, ExportFormatter formatter) throws MetaException {
		Connection con = Tools.getCon();
		Statement s = null;
		ResultSet r = null;
		String q = "";

		try {
			long start = System.currentTimeMillis();

			String where = "";
			if (config instanceof FilterPagingLoadConfig)
				where = getWhereFromFilter(((FilterPagingLoadConfig) config).getFilterConfigs());
			q = query + where;
			if (config != null) {
				String sortField = config.getSortField();
				if (sortField != null) {
					q += " ORDER BY " + sortField;
					if (config.getSortDir().equals(SortDir.DESC))
						q += " DESC";
				}
			}
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			StringBuffer outputFile = new StringBuffer(SystemBootstrap.contextPath)
					.append("work/")
					.append(export.getFileName())
					.append("_")
					.append(getThreadLocalRequest().getSession().getId())
					.append(".html");

			File file = new File(outputFile.toString());
			if (!file.exists()) {
				file.createNewFile();
			}
			BufferedWriter bw = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(file), "UTF-8"));
			StringBuffer html = getPdfHeader(export.getHeader(),
					export == ExportTypes.EVENTS ||
							export == ExportTypes.TRANSPORTS ||
							export == ExportTypes.HANDSET_ATTENDANCES ||
							export == ExportTypes.HANDSET_TRANSPORT_ATTENDANCES);
			html.append("<table>");
			html.append("<thead>");
			html.append("<tr>");
			for (String c : columns)
				html.append("<td>" + c + "</td>");
			html.append("</tr> ");
			html.append("</thead>");
			html.append("<tbody>");

			bw.write(html.toString());
			html.setLength(0);

			while (r.next()) {
				html.append("<tr>");
				for (String f : fields) {
					String data = null;
					if (formatter == null)
						data = r.getString(f);
					else
						data = formatter.formatField(f, r);
					if (data == null)
						data = "";
					html.append("<td>" + data + "</td>");
				}
				html.append("</tr>");

				bw.write(html.toString());
				html.setLength(0);
			}

			html.append("</tbody>");
			html.append("</table>");
			html.append("</div>");
			html.append("</body>");
			html.append("</html>");
			html.append(' ');
			bw.write(html.toString());
			bw.close();
			LOG.debug("getPdf({}): {}ms", outputFile.toString(), System.currentTimeMillis() - start);
			return printPdf(outputFile.toString(), export.getFileName());
		} catch (Exception e) {
			LOG.error(q, e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	private StringBuffer getPdfHeader(String title, boolean landscape) {
		StringBuffer html = new StringBuffer();
		html.append("<html>");
		html.append("<head>");
		html.append("<meta http-equiv=\"content-type\" content=\"text/html; charset=UTF-8\" />");
		html.append("<style type=\"text/css\" media=\"all\">");
		html.append("<!--");
		html.append("body {font-family: sans-serif;}");
		html.append("td, tr {border: 1px solid black;}");
		html.append("thead tr td {font-size: 60%; font-weight: bold; color: white; background: black;}");
		html.append("tbody tr td {font-size: 50%;}");
		html.append("table {-fs-table-paginate: paginate; border-spacing: 0; border-collapse: collapse; width: 100%;}");
		html.append("div.header {display: block; text-align: center; position: running(header);}");
		html.append("div.header img {position: absolute; left: 0; top: 0; height: 40px;}");
		html.append("div.header h4 {text-align: right;}");
		html.append("div.footer {display: block; position: running(footer);}");
		html.append("div.content {page-break-after: avoid;}");
		if (landscape) {
			html.append("@page {size: A4 landscape;}");
		} else {
			html.append("@page {size: A4;}");
		}
		html.append("@page { @top-center { content: element(header); }}");
		html.append("@page { @bottom-center { content: element(footer); }}");
		html.append("#pagenumber:before { content: counter(page); } ");
		html.append("#pagecount:before { content: counter(pages); } ");
		html.append("-->");
		html.append("</style>");
		html.append("</head>");
		html.append("<body>");
		html.append("<div class=\"header\">");
		html.append("<img src=\"file:///" + getServletContext().getRealPath("/").replace('\\', '/') + "logo/"
				+ Config.get("custom.logo") + "\" />");
		html.append(
				"<h4>" + Config.get("custom.title") + " :: " + Config.get("window.title") + " - " + title + "</h4>");
		html.append("</div>");
		html.append("<div class=\"footer\">Página <span id='pagenumber'/> / <span id='pagecount'/></div>");
		html.append("<div class=\"content\">");
		return html;
	}

	private String printPdf(String htmlFile, String file) throws MetaException {
		String path = SystemBootstrap.contextPath + "work/";
		// parse our markup into an xml Document
		try {
			// parse the markup into an xml Document
			// DocumentBuilder builder =
			// DocumentBuilderFactory.newInstance().newDocumentBuilder();
			// Document doc = builder.parse(new
			// ByteArrayInputStream(htmlFile.toString().getBytes("UTF-8")));
			// ITextRenderer renderer = new ITextRenderer();
			// renderer.setDocument(doc, null);

			long start = System.currentTimeMillis();
			ITextRenderer renderer = new ITextRenderer();
			LOG.debug("printPdf({}) new ITextRenderer(): {}ms", htmlFile, System.currentTimeMillis() - start);
			start = System.currentTimeMillis();
			renderer.setDocument(new File(htmlFile));
			LOG.debug("printPdf({}) renderer.setDocument(): {}ms", htmlFile, System.currentTimeMillis() - start);
			start = System.currentTimeMillis();
			renderer.layout();
			LOG.debug("printPdf({}) renderer.layout(): {}ms", htmlFile, System.currentTimeMillis() - start);
			start = System.currentTimeMillis();
			String fileName = file + "_" + getThreadLocalRequest().getSession().getId() + ".pdf";
			String outputFile = path + fileName;
			OutputStream os = new FileOutputStream(outputFile);
			renderer.createPDF(os);
			os.close();
			LOG.debug("printPdf({}) renderer.createPDF(): {}ms", htmlFile, System.currentTimeMillis() - start);

			return "download?file=" + fileName + "&title=" + file + ".pdf";
		} catch (Exception e) {
			LOG.error("Error creating PDF", e);
			throw new MetaException(e.getMessage());
		}
	}

	private <L extends ListLoadConfig> String getTsv(L config, ExportTypes export, ExportFormat format,
			String[] columns, String[] fields, String query, ExportFormatter formatter) throws MetaException {
		String path = SystemBootstrap.contextPath + "work/";

		Connection con = Tools.getCon();
		Statement s = null;
		ResultSet r = null;
		String q = "";

		try {
			String where = "";
			if (config instanceof FilterPagingLoadConfig) {
				where = getWhereFromFilter(((FilterPagingLoadConfig) config).getFilterConfigs());
			}
			if (export == ExportTypes.TAG_TRACKING) {
				where = where.replace("id_centrak_tag", "ct.id_centrak_tag");
				where = where.replace("id_mv", "s.id_mv");
				where = where.replace("patient", "s.patient");
				where = where.replace("setup_start", "s.setup_start");
				where = where.replace("staff_member", "sm.staff_member");
				where = where.replace("registration", "sm.registration");
				where = where.replace("asset", "a.asset");
				where = where.replace("code", "a.code");
				where = where.replace("duration", "((ctt.t1 - ctt.t0) / 1000)");
			}
			q = query + where;
			if (config != null) {
				String sortField = config.getSortField();
				if (sortField != null) {
					q += " ORDER BY " + sortField;
					if (config.getSortDir().equals(SortDir.DESC))
						q += " DESC";
				}
			}
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			String fileName = export.getFileName() + "_" + getThreadLocalRequest().getSession().getId() + "."
					+ format.toString().toLowerCase();
			BufferedWriter writer = Files.newBufferedWriter(
					FileSystems.getDefault().getPath(path, fileName),
					Charset.forName("UTF-8"),
					StandardOpenOption.CREATE);

			StringBuffer line = new StringBuffer();
			for (int i = 0; i < columns.length; i++) {
				line.append(columns[i]);
				if (i < columns.length - 1)
					line.append(format.getDelimiter());
			}
			line.append("\r ");
			writer.write(line.toString());
			while (r.next()) {
				line.setLength(0);
				for (int i = 0; i < columns.length; i++) {
					String f = fields[i];
					String data = null;
					if (formatter == null) {
						// data = r.getString(f);
						Object o = r.getObject(f);
						if (o == null) {
							data = null;
						} else if (o instanceof String) {
							data = "\"" + o.toString() + "\"";
						} else {
							data = o.toString();
						}
					} else {
						data = formatter.formatField(f, r);
					}
					if (data == null)
						data = "";
					line.append(data);
					if (i < columns.length - 1)
						line.append(format.getDelimiter());
				}
				line.append("\r ");
				writer.write(line.toString());
			}
			writer.flush();
			writer.close();
			return "download?file=" + fileName + "&title=" + export.getFileName() + "."
					+ format.toString().toLowerCase();
		} catch (Exception e) {
			LOG.error(q, e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	@Override
	public ListLoadResult<LoggerRecord> getLoggers() throws MetaException {
		require("getLoggers", UserRights.ADMIN);

		String xml = SystemBootstrap.contextPath + "logback.xml";
		File fXmlFile = new File(xml);

		XMLTag doc = XMLDoc.from(fXmlFile, true);

		List<LoggerRecord> loggers = new ArrayList<LoggerRecord>();
		LoggerContext context = (LoggerContext) LoggerFactory.getILoggerFactory();
		for (Logger l : context.getLoggerList()) {
			LoggerRecord logger = new LoggerRecord();
			logger.setLogger(l.getName());

			String level = null;
			if (l.getName().equals("ROOT")) {
				level = doc.gotoTag("//root").getAttribute("level");
			} else if (doc.hasTag("//logger[@name='%s']", l.getName())) {
				level = doc.gotoTag("//logger[@name='%s']", l.getName()).getAttribute("level");
			}

			if (level != null)
				logger.setLogLevel(LogLevel.valueOf(level.toUpperCase()));

			if (l.isTraceEnabled())
				logger.setEffectiveLevel(LogLevel.TRACE);
			else if (l.isDebugEnabled())
				logger.setEffectiveLevel(LogLevel.DEBUG);
			else if (l.isInfoEnabled())
				logger.setEffectiveLevel(LogLevel.INFO);
			else if (l.isWarnEnabled())
				logger.setEffectiveLevel(LogLevel.WARN);
			else if (l.isErrorEnabled())
				logger.setEffectiveLevel(LogLevel.ERROR);
			else
				logger.setEffectiveLevel(LogLevel.OFF);

			loggers.add(logger);
		}
		return new BaseListLoadResult<LoggerRecord>(loggers);
	}

	@Override
	public void updateLoggers(Map<String, LogLevel> modified) throws MetaException {
		require("updateLoggers", UserRights.ADMIN);
		try {
			String xml = SystemBootstrap.contextPath + "logback.xml";
			File fXmlFile = new File(xml);

			XMLTag doc = XMLDoc.from(fXmlFile, true);
			Iterator<Entry<String, LogLevel>> it = modified.entrySet().iterator();
			while (it.hasNext()) {
				Entry<String, LogLevel> entry = it.next();
				String loggerName = entry.getKey();
				LogLevel level = entry.getValue();

				if (level == null) {
					if (loggerName.equals("ROOT")) {
						LOG.warn("ROOT logger can't be null. Doing nothing");
						throw new MetaException("ROOT não pode ser nulo");
					} else {
						if (doc.hasTag("//logger[@name='%s']", loggerName))
							doc.gotoTag("//logger[@name='%s']", loggerName).delete();
					}
				} else {
					if (loggerName.equals("ROOT")) {
						doc.gotoTag("//root").setAttribute("level", level.toString().toLowerCase());
					} else if (doc.hasTag("//logger[@name='%s']", loggerName)) {
						doc.gotoTag("//logger[@name='%s']", loggerName).setAttribute("level",
								level.toString().toLowerCase());
					} else {
						doc.gotoRoot()
								.addTag("logger")
								.addAttribute("name", loggerName)
								.addAttribute("level", level.toString().toLowerCase());
					}
				}
			}
			Tools.saveXml(doc, fXmlFile);
		} catch (Exception e) {
			LOG.error("", e);
			throw new MetaException(e.getMessage());
		}
	}

	@Override
	public String downloadLogs() throws MetaException {
		require("downloadLogs", UserRights.ADMIN);

		String path = SystemBootstrap.contextPath + "work/";
		String fileName = "multitone_logs_" + getThreadLocalRequest().getSession().getId() + ".zip";
		ZipUtils zip = new ZipUtils();
		try {
			zip.zipDir(SystemBootstrap.contextPath + "logs", path + fileName);
			return "download?file=" + fileName + "&title=multitone_logs.zip";
		} catch (IOException e) {
			LOG.error("downloadLogs", e);
			throw new MetaException(e.getMessage());
		}
	}

	@Override
	public void deleteWing(int id) throws MetaException {
		require("deleteWing", UserRights.ADMIN);
		deleteRecord("wings", "id_wing", id);
		InterfacesDaemon.getInstance().reloadBeds();
	}

	@Override
	public void deleteRoom(int id) throws MetaException {
		require("deleteRoom", UserRights.ADMIN);
		deleteRecord("rooms", "id_room", id);
		InterfacesDaemon.getInstance().reloadBeds();
	}

	private TreeFolder getBeds() throws MetaException {
		require("getBeds", UserRights.all());

		Connection con = Tools.getCon();
		Statement s = null;
		ResultSet r = null;
		String q = "";

		try {
			q = "SELECT * FROM view_beds order BY building, wing, room, bed";
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			TreeFolder root = new TreeFolder("root");
			int idBuilding = 0;
			int idWing = 0;
			TreeFolder wing = null;
			TreeFolder building = null;
			while (r.next()) {
				if (r.getInt("id_building") != idBuilding) {
					idBuilding = r.getInt("id_building");
					building = new TreeFolder(r.getString("building"));
					building.set("id", idBuilding);
					root.add(building);
					idWing = 0;
				}
				if (r.getInt("id_wing") != idWing) {
					idWing = r.getInt("id_wing");
					wing = new TreeFolder(r.getString("wing"));
					wing.set("id", idWing);
					wing.set("r5_ext", r.getString("r5_ext_wing"));
					building.add(wing);
				}
				String room = r.getString("room");
				String b = r.getString("bed");
				int beds = r.getInt("beds");
				TreeFolder bed = new TreeFolder(r.getString("room") + (beds == 1 ? "" : ":" + b));
				bed.set("id", r.getInt("id_bed"));
				bed.set("id_room", r.getInt("id_room"));
				bed.set("building", r.getString("building"));
				bed.set("wing", r.getString("wing"));
				bed.set("room", room);
				bed.set("bed", b);
				bed.set("beds", beds);
				bed.set("extension", r.getString("extension"));
				bed.set("r5_ext", r.getString("r5_ext"));
				bed.set("r5_ext_room", r.getString("r5_ext_room"));
				bed.set("smart_hospitality", r.getString("smart_hospitality"));
				bed.set("transport_max_time", r.getInt("transport_max_time"));
				wing.add(bed);
			}
			return root;
		} catch (SQLException e) {
			LOG.error(q, e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	@Override
	public void deleteBed(int id) throws MetaException {
		require("deleteBed", UserRights.ADMIN);
		deleteRecord("beds", "id_bed", id);
		InterfacesDaemon.getInstance().reloadBeds();
	}

	@Override
	public void testPage(String msg) throws MetaException {
		try {
			InterfacesDaemon.getInstance().messageReceived(null, null, msg);
		} catch (Exception e) {
			LOG.error("testPage", e);
			throw new MetaException(e.getMessage());
		}
	}

	@Override
	public ListLoadResult<EventType> getEventTypes(ListLoadConfig config) throws MetaException {
		require("getEventTypes", UserRights.ADMIN, UserRights.SUPERVISOR, UserRights.ANALISTA, UserRights.GESTOR);

		Connection con = Tools.getCon();
		Statement s = null;
		ResultSet r = null;
		String q = "";

		try {
			String filter = "";
			if (getUserFromSession().getIdUserRights() != UserRights.ADMIN.getId()) {
				filter = " WHERE " + getUserEventTypesFilter();
			}
			if (!SystemBootstrap.settings.isRfid()) {
				filter += filter.isEmpty() ? " WHERE " : " AND ";
				filter += "id_event_type<>0";
			}

			q = "SELECT * FROM event_types" + filter;
			if (config != null) {
				String sortField = config.getSortField();
				if (sortField != null) {
					q += " ORDER BY " + sortField;
					if (config.getSortDir().equals(SortDir.DESC))
						q += " DESC";
				}
			}
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			List<EventType> events = new ArrayList<EventType>();
			while (r.next()) {
				EventType event = new EventType();
				event.setIdEventType(r.getInt("id_event_type"));
				event.setEventType(r.getString("event_type"));
				event.setIdRauland(r.getString("r4"));
				event.setBackground(r.getString("background"));
				event.setColor(r.getString("color"));
				event.setPriority(r.getInt("priority"));
				event.setExtension(r.getString("extension"));
				event.setIdMvEvent((Integer) r.getObject("id_mv_event"));
				event.setIdEventCategory(r.getInt("id_event_category"));
				event.setHl7(r.getString("hl7"));
				event.setTimeout((Integer) r.getObject("timeout"));
				event.setPreferred(r.getBoolean("preferred"));
				event.setSmartHospitality(r.getString("smart_hospitality"));
				event.setR5kDtmf(r.getString("r5k_dtmf"));
				events.add(event);
			}
			return new BaseListLoadResult<EventType>(events);
		} catch (SQLException e) {
			LOG.error(q, e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	@Override
	public void deleteEventType(int id) throws MetaException {
		require("deleteEventType", UserRights.ADMIN);
		deleteRecord("event_types", "id_event_type", id);
		InterfacesDaemon.getInstance().reloadEventTypes();
	}

	@Override
	public void updateEventTypes(List<RecordChange> modifiedRecords) throws MetaException {
		require("updateEventTypes", UserRights.ADMIN);
		batchUpdate("event_types", "id_event_type", modifiedRecords, null);
		InterfacesDaemon.getInstance().reloadEventTypes();
	}

	@Override
	public int createEventType(EventType eventType) throws MetaException {
		require("createEventType", UserRights.ADMIN);

		Connection con = Tools.getCon();
		PreparedStatement ps = null;
		ResultSet r = null;
		String q = "";

		try {
			q = "INSERT INTO event_types " +
					"(event_type, r4, background, color, priority, extension, id_mv_event, id_event_category, hl7, timeout, preferred, smart_hospitality, r5k_dtmf) "
					+
					"VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)";

			ps = con.prepareStatement(q, Statement.RETURN_GENERATED_KEYS);
			int i = 1;

			ps.setString(i++, eventType.getEventType());
			ps.setString(i++, eventType.getIdRauland());
			ps.setString(i++, eventType.getBackground());
			ps.setString(i++, eventType.getColor());
			ps.setInt(i++, eventType.getPriority());
			ps.setString(i++, eventType.getExtension());
			ps.setObject(i++, eventType.getIdServiceEvent());
			ps.setInt(i++, eventType.getIdEventCategory());
			ps.setString(i++, eventType.getHl7());
			ps.setObject(i++, eventType.getTimeout());
			ps.setBoolean(i++, eventType.getPreferred());
			ps.setString(i++, eventType.getSmartHospitality());
			ps.setString(i++, eventType.getR5kDtmf());
			LOG.debug(Tools.stripObject(ps));

			ps.executeUpdate();
			r = ps.getGeneratedKeys();
			r.next();

			InterfacesDaemon.getInstance().reloadEventTypes();

			int id = r.getInt(1);
			return id;

		} catch (SQLException | NullPointerException e) {
			LOG.error(Tools.stripObject(ps));
			handleInsertUpdateException(e);
			return 0;
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}

	@Override
	public List<BaseModel> getEventList() throws MetaException {
		requireFrequent("getEventList", UserRights.all());
		return EventsDaemon.getInstance().toModelList();
	}

	@SuppressWarnings("unchecked")
	@Override
	public Map<String, List<? extends BaseModel>> getSetupData(List<String> keys) throws MetaException {
		User user = require("getSetupData", UserRights.all());

		Map<String, List<? extends BaseModel>> map = new HashMap<String, List<? extends BaseModel>>();
		for (String key : keys) {
			switch (key) {
				case "beds":
					map.put(key, (List<BaseModel>) ((List<?>) getAllBeds()));
					break;
				case "buildings":
					map.put(key, getKeyValueList("buildings", "id_building", "building"));
					break;
				case "wings":
					map.put(key, getKeyValueList("wings", "id_wing", "wing"));
					break;
				case "event_categories":
					// FIXME: sloppy...
					map.put(key, getEventCategories(user));
					break;
				case "event_sources":
					map.put(key, getKeyValueList("event_sources", "id_event_source", "event_source"));
					break;
				case "event_types":
					map.put(key, getEventTypes(false));
					break;
				case "event_types_all":
					map.put(key, getEventTypes(true));
					break;
				case "handsets":
					map.put(key, getKeyValueList("handsets", "id_handset", "handset"));
					break;
				case "broadcast_groups":
					map.put(key, getBroadcastGroups());
					break;
				case "tasks":
					map.put(key, getKeyValueList("tasks", "id_task", "task"));
					break;
				case "handset_alarm_setup":
					map.put(key,
							getKeyValueList("handset_alarm_setup", "id_handset_alarm_setup", "handset_alarm_setup"));
					break;
				case "pagers":
					map.put(key, getKeyValueList("view_pagers", "id_staff_member", "pager_user"));
					break;
				case "tap_rules":
					map.put(key, getKeyValueList("tap_rules", "id_tap_rule", "tap_rule"));
					break;
				case "cancel_reasons":
					map.put(key, getKeyValueList("cancel_reasons", "id_cancel_reason", "cancel_reason"));
					break;
				case "reader_interfaces":
					map.put(key, getKeyValueList("reader_interfaces", "id_interface", "interface"));
					break;
				case "transport_types":
					map.put(key, getKeyValueList("transport_types", "id_transport_type", "transport_type"));
					break;
				case "transport_type_classes":
					map.put(key, getKeyValueList("transport_type_classes", "id_transport_type_class",
							"transport_type_class"));
					break;
				case "transport_reasons":
					map.put(key, getKeyValueList("transport_reasons", "id_transport_reason", "transport_reason"));
					break;
				case "transport_groups":
					map.put(key,
							getKeyValueList("staff_groups", "id_staff_group", "staff_group", "id_staff_group_type=1"));
					break;
				case "staff_members":
					map.put(key, getKeyValueList("staff_members", "id_staff_member", "staff_member"));
					break;
				case "transport_staff_members":
					map.put(key,
							getKeyValueList("view_staff_members", "id_staff_member", "staff_member", "transport=TRUE"));
					break;
				case "nr_staff_members":
					map.put(key, getKeyValueList(
							"staff_member_groups a INNER JOIN staff_members b ON a.id_staff_member=b.id_staff_member",
							"a.id_staff_member", "b.staff_member",
							"a.id_staff_group=" + Config.get("surgery.nrGroupId")));
					break;
				case "nt_staff_members":
					map.put(key, getKeyValueList(
							"staff_member_groups a INNER JOIN staff_members b ON a.id_staff_member=b.id_staff_member",
							"a.id_staff_member", "b.staff_member",
							"a.id_staff_group=" + Config.get("surgery.ntGroupId")));
					break;
				case "transport_handsets": // FIXME: not really a "transport" kv list
					map.put(key, getKeyValueList("view_handsets", "id_handset", "CONCAT(address, ' (', handset, ')')"));
					break;
				case "sectors":
					map.put(key, getKeyValueList("sectors", "id_sector", "sector"));
					break;
				case "vp_apps":
					map.put(key, getKeyValueList("vp_apps", "id_vp_app", "vp_app"));
					break;
				case "text_applications":
					map.put(key, getKeyValueList("text_applications", "id_text_application", "text_application"));
					break;
				case "staff_groups":
					map.put(key, getKeyValueList("staff_groups", "id_staff_group", "staff_group"));
					break;
				case "codes_staff_groups":
					map.put(key,
							getKeyValueList("staff_groups", "id_staff_group", "staff_group", "id_staff_group_type=0"));
					break;
				case "transport_staff_groups":
					map.put(key,
							getKeyValueList("staff_groups", "id_staff_group", "staff_group", "id_staff_group_type=1"));
					break;
				case "patient_delays":
					map.put(key, getKeyValueList("patient_delays", "id_patient_delay", "patient_delay"));
					break;
				case "handset_models":
					map.put(key, getKeyValueList("handset_models", "id_handset_model", "handset_model"));
					break;
				case "centrak_monitors":
					map.put(key, getKeyValueList("centrak_monitors"));
					break;
				case "rejections":
					map.put(key, getKeyValueList("msf_state_reasons", "id_msf_state_reason", "msf_state_reason",
							"id_msf_state_reason_type=" + MsfStateReasonTypes.REJECTION.ordinal()));
					break;
				case "obstacles":
					map.put(key, getKeyValueList("msf_state_reasons", "id_msf_state_reason", "msf_state_reason",
							"id_msf_state_reason_type=" + MsfStateReasonTypes.OBSTACLE.ordinal()));
					break;
				default:
					LOG.error("Invalid key: " + key);
			}
		}
		return map;
	}

	@Override
	public void deleteKeyValueModelRecord(String table, String idField, int id) throws MetaException {
		require("deleteKeyValueModelRecord", UserRights.ADMIN);
		deleteRecord(table, idField, id);
	}

	@Override
	public void updateKeyValueModelTable(String table, String idField, List<RecordChange> modifiedRecords)
			throws MetaException {
		require("updateKeyValueModelTable", UserRights.ADMIN);
		batchUpdate(table, idField, modifiedRecords, null);
		InterfacesDaemon.getInstance().reloadEventTypes();
	}

	@Override
	public int createKeyValueModelRecord(String table, String valueField, KeyValueModel data) throws MetaException {
		require("createKeyValueRecord", UserRights.ADMIN);

		Connection con = Tools.getCon();
		PreparedStatement ps = null;
		ResultSet r = null;
		String q = "";

		try {
			q = String.format("INSERT INTO %s (%s) VALUES (?)", table, valueField);

			ps = con.prepareStatement(q, Statement.RETURN_GENERATED_KEYS);
			int i = 1;

			ps.setString(i++, data.getValue());
			LOG.debug(Tools.stripObject(ps));

			ps.executeUpdate();
			r = ps.getGeneratedKeys();
			r.next();

			int id = r.getInt(1);

			return id;
		} catch (SQLException | NullPointerException e) {
			LOG.error(Tools.stripObject(ps));
			handleInsertUpdateException(e);
			return 0;
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}

	private List<KeyValueModel> getEventCategories(User user) throws MetaException {
		Connection con = null;
		Statement s = null;
		ResultSet r = null;
		try {
			con = Tools.getCon();
			s = con.createStatement();
			String q = "SELECT id_event_category," +
					"event_category," +
					"GROUP_CONCAT(id_event_type) AS id_event_types " +
					"FROM view_event_categories " +
					(user.getUserRights() == UserRights.ADMIN ? "" : "WHERE " + getUserEventTypesFilter()) + " " +
					"GROUP BY id_event_category";
			r = s.executeQuery(q);

			List<KeyValueModel> list = new ArrayList<KeyValueModel>();
			while (r.next()) {
				KeyValueModel kvm = new KeyValueModel(r.getInt("id_event_category"), r.getString("event_category"));
				List<Integer> ids = new ArrayList<Integer>();
				kvm.set("id_event_types", ids);
				String eventTypes = r.getString("id_event_types");
				if (eventTypes != null) {
					for (String et : eventTypes.split(",")) {
						ids.add(Integer.parseInt(et));
					}
				}
				list.add(kvm);
			}
			return list;
		} catch (Exception e) {
			LOG.error("getEventCategories", e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	private List<KeyValueModel> getKeyValueList(String table) throws MetaException {
		String valueField = table.substring(0, table.length() - 1);
		String idField = "id_" + valueField;
		return getKeyValueList(table, idField, valueField);
	}

	private List<KeyValueModel> getKeyValueList(String table, String idField, String valueField) throws MetaException {
		return getKeyValueList(table, idField, valueField, "");
	}

	private List<KeyValueModel> getKeyValueList(String table, String idField, String valueField, String where)
			throws MetaException {
		Connection con = Tools.getCon();
		Statement s = null;
		ResultSet r = null;
		String q = "";
		try {
			q = "SELECT " + idField + "," + valueField + " FROM " + table +
					(where.isEmpty() ? "" : " WHERE " + where) +
					" ORDER BY " + valueField;
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);
			List<KeyValueModel> kvList = new ArrayList<KeyValueModel>();
			while (r.next())
				kvList.add(new KeyValueModel(r.getInt(idField), r.getString(valueField)));
			return kvList;
		} catch (SQLException e) {
			LOG.error(q, e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	private List<KeyValueModel> getBroadcastGroups() throws MetaException {
		Connection con = Tools.getCon();
		Statement s = null;
		ResultSet r = null;
		String q = "";
		try {
			q = "SELECT id_broadcast_group, broadcast_group, handset_count FROM view_broadcast_groups ORDER BY broadcast_group";
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);
			List<KeyValueModel> kvList = new ArrayList<KeyValueModel>();
			while (r.next()) {
				KeyValueModel kv = new KeyValueModel(r.getInt("id_broadcast_group"), r.getString("broadcast_group"));
				kv.set("handset_count", r.getInt("handset_count"));
				kvList.add(kv);
			}
			return kvList;
		} catch (SQLException e) {
			LOG.error(q, e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	private List<KeyValueModel> getEventTypes(boolean all) throws MetaException {
		Connection con = Tools.getCon();
		Statement s = null;
		ResultSet r = null;
		String q = "";
		try {
			if (getUserFromSession().getIdUserRights() != UserRights.ADMIN.getId() && all == false) {
				q = "SELECT id_event_type, event_type, color, background FROM event_types WHERE "
						+ getUserEventTypesFilter();
				if (!SystemBootstrap.settings.isRfid()) {
					q += " AND id_event_type<>0";
				}
				q += " ORDER BY event_type";
			} else {
				q = "SELECT id_event_type, event_type, color, background FROM event_types";
				if (!SystemBootstrap.settings.isRfid()) {
					q += " WHERE id_event_type<>0";
				}
				q += " ORDER BY event_type";
			}
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);
			List<KeyValueModel> kvList = new ArrayList<KeyValueModel>();
			while (r.next()) {
				KeyValueModel kv = new KeyValueModel(r.getInt("id_event_type"), r.getString("event_type"));
				if (!SystemBootstrap.settings.isRfid() && kv.getKey() == 0)
					continue;

				kv.set("color", r.getString("color"));
				kv.set("background", r.getString("background"));
				kvList.add(kv);
			}
			return kvList;
		} catch (SQLException e) {
			LOG.error(q, e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	private List<ModelData> getAllBeds() throws MetaException {
		Connection con = Tools.getCon();
		Statement s = null;
		ResultSet r = null;
		String q = "";

		try {
			q = "SELECT * FROM view_beds";
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			Gson gson = new Gson();
			List<ModelData> beds = new ArrayList<ModelData>();
			while (r.next()) {
				ModelData bed = new BaseModel();
				bed.set("id_wing", r.getInt("id_wing"));
				bed.set("wing", r.getString("wing"));
				bed.set("id_building", r.getInt("id_building"));
				bed.set("building", r.getString("building"));
				bed.set("r4_wing", r.getString("r4_wing"));
				bed.set("id_room", r.getInt("id_room"));
				bed.set("room", r.getString("room"));
				bed.set("r4_room", r.getString("r4_room"));
				bed.set("id_bed", r.getInt("id_bed"));
				bed.set("bed", r.getString("bed"));
				bed.set("r4", r.getString("r4"));
				bed.set("id_mv_bed", r.getString("id_mv_bed"));
				bed.set("extension", r.getString("extension"));
				bed.set("event_tasks", r.getString("event_tasks"));
				Map<Integer, Integer> eventTasksMap = gson.fromJson(r.getString("event_tasks_json"),
						new TypeToken<Map<Integer, Integer>>() {
						}.getType());
				bed.set("event_tasks_map", eventTasksMap);
				bed.set("hl7", r.getString("hl7"));
				bed.set("r5_ext", r.getString("r5_ext"));
				bed.set("r5_ext_room", r.getString("r5_ext_room"));
				bed.set("r5_ext_wing", r.getString("r5_ext_wing"));
				bed.set("transport_max_time", r.getInt("transport_max_time"));
				beds.add(bed);
			}
			return beds;
		} catch (Exception e) {
			LOG.error(q, e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	@Override
	public PagingLoadResult<ModelData> getAllBeds(List<Integer> eventTypesFilter, FilterPagingLoadConfig config)
			throws MetaException {
		require("getAllBeds", UserRights.all());

		Connection con = Tools.getCon();
		Statement s = null;
		ResultSet r = null;
		String q = "";

		try {
			int totalLength = 0;
			String where = getWhereFromFilter(config.getFilterConfigs());

			String where2 = eventTypesFilter == null ? ""
					: "AND e.id_event_type IN (" + eventTypesFilter.toString().replaceAll("\\[|\\]", "") + ") ";
			q = "SELECT COUNT(*) FROM view_beds" + where;
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);
			r.next();
			totalLength = r.getInt(1);

			s.close();
			s = null;
			r.close();
			r = null;

			where = where.replace("id_building", "d.id_building")
					.replace("id_wing", "c.id_wing");

			q = "SELECT " +
					"d.id_building AS id_building," +
					"d.building AS building," +
					"c.id_wing AS id_wing," +
					"c.wing AS wing," +
					"b.id_room AS id_room," +
					"b.room AS room," +
					"a.id_bed AS id_bed," +
					"a.bed AS bed," +
					"(SELECT " +
					"GROUP_CONCAT(CONCAT(e.event_type, ':', t.task) ORDER BY e.event_type ASC SEPARATOR ',') " +
					"FROM bed_event_tasks x " +
					"LEFT JOIN event_types e ON e.id_event_type = x.id_event_type " +
					"LEFT JOIN tasks t ON t.id_task = x.id_task " +
					"WHERE x.id_bed = a.id_bed " + where2 + " " +
					"GROUP BY x.id_bed) AS event_tasks," +
					"(SELECT " +
					"CONCAT('{', GROUP_CONCAT(CONCAT('\"', e.id_event_type, '\":', t.id_task) ORDER BY e.id_event_type ASC SEPARATOR ','), '}') "
					+
					"FROM bed_event_tasks x " +
					"LEFT JOIN event_types e ON e.id_event_type = x.id_event_type " +
					"LEFT JOIN tasks t ON t.id_task = x.id_task " +
					"WHERE x.id_bed = a.id_bed " + where2 + " " +
					"GROUP BY x.id_bed) AS event_tasks_json," +
					"(SELECT " +
					"CONCAT('{', GROUP_CONCAT(CONCAT('\"', e.id_event_type, '\":', t.id_task) ORDER BY e.id_event_type ASC SEPARATOR ','), '}') "
					+
					"FROM bed_event_tasks x " +
					"LEFT JOIN event_types e ON e.id_event_type = x.id_event_type " +
					"LEFT JOIN tasks t ON t.id_task = x.id_task " +
					"WHERE x.id_bed = a.id_bed " +
					"GROUP BY x.id_bed) AS event_tasks_json_unfiltered " +
					"FROM beds a " +
					"INNER JOIN rooms b ON a.id_room = b.id_room " +
					"INNER JOIN wings c ON b.id_wing = c.id_wing " +
					"INNER JOIN buildings d on c.id_building=d.id_building" + where;
			String sortField = config.getSortField();
			if (sortField != null) {
				q += " ORDER BY " + sortField;
				if (config.getSortDir().equals(SortDir.DESC))
					q += " DESC";
			}
			q += " LIMIT " + config.getOffset() + "," + config.getLimit();
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			Gson gson = new Gson();
			List<ModelData> beds = new ArrayList<ModelData>();
			while (r.next()) {
				ModelData bed = new BaseModel();
				bed.set("id_wing", r.getInt("id_wing"));
				bed.set("wing", r.getString("wing"));
				bed.set("id_building", r.getInt("id_building"));
				bed.set("building", r.getString("building"));
				bed.set("id_room", r.getInt("id_room"));
				bed.set("room", r.getString("room"));
				bed.set("id_bed", r.getInt("id_bed"));
				bed.set("bed", r.getString("bed"));
				bed.set("event_tasks", r.getString("event_tasks"));
				Map<Integer, Integer> eventTasksMap = gson.fromJson(r.getString("event_tasks_json"),
						new TypeToken<Map<Integer, Integer>>() {
						}.getType());
				bed.set("event_tasks_map", eventTasksMap);
				eventTasksMap = gson.fromJson(r.getString("event_tasks_json_unfiltered"),
						new TypeToken<Map<Integer, Integer>>() {
						}.getType());
				bed.set("event_tasks_map_unfiltered", eventTasksMap);
				beds.add(bed);
			}
			return new BasePagingLoadResult<ModelData>(beds, config == null ? 0 : config.getOffset(), totalLength);
		} catch (SQLException e) {
			LOG.error(q, e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	@Override
	public ListLoadResult<ModelData> getActivityVolumeSeries(GraphFilter filter) throws MetaException {
		User user = require("getActivityVolumeSeries", UserRights.all());

		Connection con = Tools.getCon();
		Statement s = null;
		ResultSet r = null;
		String q = "";

		if (filter.eventTypeFilter.isEmpty() && user.getIdUserRights() != UserRights.ADMIN.getId()) {
			filter.eventTypeFilter = getUserEventTypesFilter();
		}
		try {
			q = "SELECT a.event_type, a.background, COUNT(b.id_event) AS volume FROM" +
					" event_types a" +
					" LEFT JOIN" +
					" (SELECT id_wing, id_event, id_event_type FROM view_events " +
					" WHERE t0 BETWEEN " + DateUtils.getMidnightEpoch(filter.d0) + " AND "
					+ DateUtils.getLastSecondEpoch(filter.d1) +
					// " AND NOT ISNULL(t1) AND NOT ISNULL(t2)";
					" ";
			if (!filter.bedFilter.isEmpty())
				q += " AND " + filter.bedFilter;
			if (!filter.eventTypeFilter.isEmpty())
				q += " AND " + filter.eventTypeFilter;
			q += " ) b on a.id_event_type = b.id_event_type";// +
			if (!filter.eventTypeFilter.isEmpty()) {
				q += " WHERE " + filter.eventTypeFilter.replace("id", "a.id");
			} else if (!SystemBootstrap.settings.isRfid()) {
				q += " WHERE a.id_event_type <> 0";
			}
			q += " GROUP by a.id_event_type";
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			List<ModelData> series = new ArrayList<ModelData>();
			while (r.next()) {
				ModelData value = new BaseModel();
				value.set("event_type", r.getString("event_type"));
				value.set("background", r.getString("background"));
				value.set("volume", r.getInt("volume"));
				series.add(value);
			}
			return new BaseListLoadResult<ModelData>(series);
		} catch (SQLException e) {
			LOG.error(q, e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	@Override
	public Map<Integer, List<ModelData>> getAttendancePerformanceSeries(GraphFilter filter) throws MetaException {
		User user = require("getAttendancePerformanceSeries", UserRights.all());

		Connection con = Tools.getCon();
		Statement s = null;
		ResultSet r = null;
		String q = "";

		if (filter.eventTypeFilter.isEmpty() && user.getIdUserRights() != UserRights.ADMIN.getId()) {
			filter.eventTypeFilter = getUserEventTypesFilter();
		}

		try {
			String parameters = "0," + Config.get("performance.times") + ",-1";
			String[] limits = parameters.split(",");
			long d0 = DateUtils.getMidnightEpoch(filter.d0);
			long d1 = DateUtils.getLastSecondEpoch(filter.d1);
			int oldLimit = 0;
			q += "SELECT a.event_type, a.background, b.*" +
					" FROM event_types a" +
					" LEFT JOIN" +
					" (SELECT id_event_type,";
			for (int i = 0; i < limits.length; i++) {
				int limit = Integer.parseInt(limits[i].trim());

				if (limit == 0) {
					q += " COUNT(*) AS lim_total,";
				} else if (limit > 0) {
					// IFNULL(SUM(IF(response_time BETWEEN 0 AND 90,1,0)),0) As lim_90,
					q += String.format(" IFNULL(SUM(IF(response_time BETWEEN %d AND %d,1,0)),0) As lim_%d,", oldLimit,
							limit, limit);
					oldLimit = limit + 1;
				} else {
					q += String.format(
							" IFNULL(SUM(IF(response_time > %s OR ISNULL(response_time),1,0)),0) As lim_gt%s",
							limits[i - 1], limits[i - 1]);
				}
			}
			q += " FROM view_events " +
					" WHERE t0 BETWEEN " + d0 + " AND " + d1 +
					" AND NOT ISNULL(t1) AND NOT ISNULL(t2)";
			if (!filter.bedFilter.isEmpty()) {
				q += " AND " + filter.bedFilter;
			}
			q += " GROUP by id_event_type) b on a.id_event_type = b.id_event_type" +
					" WHERE a.id_event_type <> 0";
			if (!filter.eventTypeFilter.isEmpty()) {
				q += " AND " + filter.eventTypeFilter.replace("id", "a.id");
			}
			q += " GROUP by a.id_event_type";
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			Map<Integer, List<ModelData>> map = new LinkedHashMap<Integer, List<ModelData>>();
			while (r.next()) {
				ResultSetMetaData columns = r.getMetaData();
				for (int c = 0; c < columns.getColumnCount(); c++) {
					String field = columns.getColumnName(c + 1);
					Integer limit = null;
					if (field.equals("lim_total")) {
						limit = 0;
					} else if (field.startsWith("lim_gt")) {
						limit = -1;
					} else if (field.startsWith("lim_")) {
						limit = Integer.parseInt(field.substring(4));
					} else {
						continue;
					}
					List<ModelData> series = map.get(limit);
					if (series == null) {
						series = new ArrayList<ModelData>();
						map.put(limit, series);
					}
					ModelData value = new BaseModel();
					value.set("event_type", r.getString("event_type"));
					value.set("background", r.getString("background"));
					value.set("limit", limit);
					value.set("volume", r.getInt(field));
					series.add(value);
				}
			}
			return map;
		} catch (SQLException e) {
			LOG.error(q, e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	@Override
	public List<Integer> getHourlyActivitySeries(GraphFilter filter) throws MetaException {
		User user = require("getHourlyActivitySeries", UserRights.all());

		Connection con = Tools.getCon();
		Statement s = null;
		ResultSet r = null;
		String q = "";

		if (filter.eventTypeFilter.isEmpty() && user.getIdUserRights() != UserRights.ADMIN.getId()) {
			filter.eventTypeFilter = getUserEventTypesFilter();
		}

		try {
			q = "SELECT a.h, IFNULL(b.volume,0) AS volume FROM" +
					" hours  a" +
					" LEFT JOIN" +
					" (SELECT HOUR(FROM_UNIXTIME(t0 / 1000)) AS h, COUNT(*) AS volume FROM view_events " +
					" WHERE t0 BETWEEN " + DateUtils.getMidnightEpoch(filter.d0) + " AND "
					+ DateUtils.getLastSecondEpoch(filter.d1) +
					" AND NOT ISNULL(t1) AND NOT ISNULL(t2)";
			if (!filter.bedFilter.isEmpty())
				q += " AND " + filter.bedFilter;
			if (!filter.eventTypeFilter.isEmpty())
				q += " AND " + filter.eventTypeFilter;
			q += " GROUP BY h) b on a.h = b.h ORDER BY a.h";
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			List<Integer> result = new ArrayList<Integer>();
			while (r.next()) {
				result.add(r.getInt("volume"));
			}
			return result;
		} catch (SQLException e) {
			LOG.error(q, e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	@Override
	public String getGraphTsv(ExportSettings filter) throws MetaException {
		require("getGraphTsv", UserRights.all());
		String q = "";
		String[] headers = null;
		String[] fields = null;
		ExportFormatter formatter = null;
		long d0 = DateUtils.getMidnightEpoch(filter.d0);
		long d1 = DateUtils.getLastSecondEpoch(filter.d1);

		switch (filter.export) {
			case ACTIVITY_VOLUME:
				q = "SELECT a.event_type, a.background, COUNT(b.id_event) AS volume FROM" +
						" event_types a" +
						" LEFT JOIN" +
						" (SELECT id_event, id_event_type FROM view_events " +
						" WHERE t0 BETWEEN " + d0 + " AND " + d1 +
						" AND NOT ISNULL(t1) AND NOT ISNULL(t2)";
				if (!filter.bedFilter.isEmpty())
					q += " AND " + filter.bedFilter;
				if (!filter.eventTypeFilter.isEmpty())
					q += " AND " + filter.eventTypeFilter;
				q += " ) b ON a.id_event_type = b.id_event_type";// +
				if (!filter.eventTypeFilter.isEmpty()) {
					q += " WHERE " + filter.eventTypeFilter.replace("id", "a.id");
				} else if (!SystemBootstrap.settings.isRfid()) {
					q += " WHERE a.id_event_type <> 0";
				}

				q += " GROUP by a.id_event_type";

				headers = new String[] { "Evento", "Volume", "Cor" };
				fields = new String[] { "event_type", "volume", "background" };
				break;
			case ATTENDANCE_PERFORMANCE:
				String parameters = "0," + Config.get("performance.times") + ",-1";
				String[] limits = parameters.split(",");
				headers = new String[2 + limits.length];
				fields = new String[2 + limits.length];
				headers[0] = "Evento";
				headers[1] = "Cor";
				fields[0] = "event_type";
				fields[1] = "background";

				int oldLimit = 0;
				q += "SELECT a.event_type, a.background, b.*" +
						" FROM event_types a" +
						" LEFT JOIN" +
						" (SELECT id_event_type,";
				for (int i = 0; i < limits.length; i++) {
					int limit = Integer.parseInt(limits[i].trim());

					if (limit == 0) {
						headers[2 + i] = "TOTAL";
						fields[2 + i] = "lim_total";
						q += " COUNT(*) AS lim_total,";
					} else if (limit > 0) {
						headers[2 + i] = "≤ " + limit;
						fields[2 + i] = "lim_" + limit;
						// IFNULL(SUM(IF(response_time BETWEEN 0 AND 90,1,0)),0) As lim_90,
						q += String.format(" IFNULL(SUM(IF(response_time BETWEEN %d AND %d,1,0)),0) As lim_%d,",
								oldLimit, limit, limit);
						oldLimit = limit + 1;
					} else {
						headers[2 + i] = "> " + limits[i - 1];
						fields[2 + i] = "lim_gt" + limits[i - 1];
						q += String.format(
								" IFNULL(SUM(IF(response_time > %s OR ISNULL(response_time),1,0)),0) As lim_gt%s",
								limits[i - 1], limits[i - 1]);
					}
				}
				q += " FROM view_events " +
						" WHERE t0 BETWEEN " + d0 + " AND " + d1 +
						" AND NOT ISNULL(t1) AND NOT ISNULL(t2)";
				if (!filter.bedFilter.isEmpty()) {
					q += " AND " + filter.bedFilter;
				}
				q += " GROUP by id_event_type) b on a.id_event_type = b.id_event_type" +
						" WHERE a.id_event_type <> 0";
				if (!filter.eventTypeFilter.isEmpty()) {
					q += " AND " + filter.eventTypeFilter.replace("id", "a.id");
				}
				q += " GROUP by a.id_event_type";
				break;
			case HOURLY_ACTIVITY:
				q = "SELECT a.h, IFNULL(b.volume,0) AS volume FROM" +
						" hours a" +
						" LEFT JOIN" +
						" (SELECT HOUR(FROM_UNIXTIME(t0 / 1000)) AS h, COUNT(*) AS volume FROM view_events " +
						" WHERE t0 BETWEEN " + d0 + " AND " + d1 +
						" AND NOT ISNULL(t1) AND NOT ISNULL(t2)";
				if (!filter.bedFilter.isEmpty())
					q += " AND " + filter.bedFilter;
				if (!filter.eventTypeFilter.isEmpty())
					q += " AND " + filter.eventTypeFilter;
				q += " GROUP BY h) b on a.h = b.h ORDER BY a.h";

				headers = new String[] { "Período", "Atividade" };
				fields = new String[] { "h", "volume" };
				break;
			case TRANSPORTS_VOLUME:
				q = "SELECT a.sector, IFNULL(b.volume,0) AS volume FROM sectors a LEFT JOIN" +
						" (SELECT id_sector0, COUNT(*) AS volume FROM view_transports x";
				if (filter.hasGroupFilter()) {
					q += " INNER JOIN (SELECT id_transport FROM view_msf_log2 WHERE " + filter.getGroupFilter() +
							" GROUP BY id_transport) y ON x.id_transport=y.id_transport";
				}
				q += getQueryFilter(" WHERE ",
						"x.t0 BETWEEN " + DateUtils.getMidnightEpoch(filter.d0) + " AND "
								+ DateUtils.getLastSecondEpoch(filter.d1),
						filter.sectorsFilter0, filter.sectorsFilter1, filter.shiftFilter) +
						" GROUP BY id_sector0) b ON a.id_sector=b.id_sector0 ORDER BY a.sector";
				headers = new String[] { "Setor", "Volume" };
				fields = new String[] { "sector", "volume" };
				break;
			case TRANSPORTS_DAILY:
				q = "SELECT t0_day," +
						"SUM(IF(shift = 0, 1, 0)) AS 'day'," +
						"SUM(IF(shift = 1, 1, 0)) AS 'night'," +
						"COUNT(*) AS 'total'" +
						" FROM view_transports x";
				if (filter.hasGroupFilter()) {
					q += " INNER JOIN (SELECT id_transport FROM view_msf_log2 WHERE " + filter.getGroupFilter() +
							" GROUP BY id_transport) y ON x.id_transport=y.id_transport";
				}
				q += getQueryFilter(" WHERE ",
						"x.t0 BETWEEN " + DateUtils.getMidnightEpoch(filter.d0) + " AND "
								+ DateUtils.getLastSecondEpoch(filter.d1),
						filter.sectorsFilter0, filter.sectorsFilter1, filter.shiftFilter) +
						" GROUP BY t0_day" +
						" ORDER BY STR_TO_DATE(t0_day, '%d/%m/%Y') ASC";
				headers = new String[] { "Data", "Diurno", "Noturno", "Total" };
				fields = new String[] { "t0_day", "day", "night", "total" };
				break;
			case TRANSPORTS_STATUS:
				q = "SELECT " +
						"SUM(IF(id_t4_event_source = 4 AND cancel_reason <> 'REINÍCIO', 1, 0)) AS 'total_canceled'," +
						"SUM(IF(cancel_reason = 'REINÍCIO', 1, 0)) AS 'total_maintenance'," +
						"SUM(IF(id_t4_event_source = 6, 1, 0)) AS 'total_handsets'," +
						"SUM(IF(id_t4_event_source = 4 AND ISNULL(cancel_reason), 1, 0)) AS 'total_web'," +
						"COUNT(*) AS 'total_total'," +
						"SUM(IF(shift=0 AND id_t4_event_source = 4 AND cancel_reason <> 'REINÍCIO', 1, 0)) AS 'day_canceled',"
						+
						"SUM(IF(shift=0 AND cancel_reason = 'REINÍCIO', 1, 0)) AS 'day_maintenance'," +
						"SUM(IF(shift=0 AND id_t4_event_source = 6, 1, 0)) AS 'day_handsets'," +
						"SUM(IF(shift=0 AND id_t4_event_source = 4 AND ISNULL(cancel_reason), 1, 0)) AS 'day_web'," +
						"SUM(IF(shift=0, 1, 0)) AS 'day_total'," +
						"SUM(IF(shift=1 AND id_t4_event_source = 4 AND cancel_reason <> 'REINÍCIO', 1, 0)) AS 'night_canceled',"
						+
						"SUM(IF(shift=1 AND cancel_reason = 'REINÍCIO', 1, 0)) AS 'night_maintenance'," +
						"SUM(IF(shift=1 AND id_t4_event_source = 6, 1, 0)) AS 'night_handsets'," +
						"SUM(IF(shift=1 AND id_t4_event_source = 4 AND ISNULL(cancel_reason), 1, 0)) AS 'night_web'," +
						"SUM(IF(shift=1, 1, 0)) AS 'night_total' " +
						"FROM view_transports x";
				if (filter.hasGroupFilter()) {
					q += " INNER JOIN (SELECT id_transport FROM view_msf_log2 WHERE " + filter.getGroupFilter() +
							" GROUP BY id_transport) y ON x.id_transport=y.id_transport";
				}
				q += getQueryFilter(" WHERE ",
						"x.t0 BETWEEN " + DateUtils.getMidnightEpoch(filter.d0) + " AND "
								+ DateUtils.getLastSecondEpoch(filter.d1),
						filter.sectorsFilter0, filter.sectorsFilter1, filter.shiftFilter); {
				String h0[] = { "Cancelados", "Manutenção", "Finalizados ramais", "Finalizados WEB", "Total" };
				String h1[] = { "Total", "Diurno", "Noturno" };
				String f0[] = { "canceled", "maintenance", "handsets", "web", "total" };
				String f1[] = { "total", "day", "night" };
				headers = new String[h0.length * h1.length];
				int i = 0;
				for (String s1 : h1) {
					for (String s0 : h0) {
						headers[i++] = s0 + " " + s1;
					}
				}
				fields = new String[f0.length * f1.length];
				i = 0;
				for (String s1 : f1) {
					for (String s0 : f0) {
						fields[i++] = s1 + "_" + s0;
					}
				}
			}
				break;
			case TRANSPORTS_PERFORMANCE:
				q = "SELECT t0_day," +
						"SEC_TO_TIME(AVG((t4 - t1) / 1000) DIV 1) AS 'a'," +
						"SEC_TO_TIME(AVG((t2 - t1) / 1000) DIV 1) AS 'b'," +
						"SEC_TO_TIME(AVG((t4 - t2) / 1000) DIV 1) AS 'c'," +
						"SEC_TO_TIME(AVG((t4 - t3) / 1000) DIV 1) AS 'd'" +
						" FROM view_transports x";
				if (filter.hasGroupFilter()) {
					q += " INNER JOIN (SELECT id_transport FROM view_msf_log2 WHERE " + filter.getGroupFilter() +
							" GROUP BY id_transport) y ON x.id_transport=y.id_transport";
				}
				q += getQueryFilter(" WHERE ", "x.total_time > 0",
						"x.t0 BETWEEN " + DateUtils.getMidnightEpoch(filter.d0) + " AND "
								+ DateUtils.getLastSecondEpoch(filter.d1),
						filter.sectorsFilter0, filter.sectorsFilter1, filter.shiftFilter);
				q += " GROUP BY t0_day" +
						" ORDER BY STR_TO_DATE(t0_day, '%d/%m/%Y') ASC";
				headers = new String[] { "Data", "Tempo médio total", "Tempo médio de aceite",
						"Tempo médio após aceite", "Tempo médio de atividade" };
				fields = new String[] { "t0_day", "a", "b", "c", "d" };
				break;
			case TRANSPORTS_AVG_DURATION:
				q = "SELECT a.sector, IFNULL(b.volume,0) AS volume FROM sectors a LEFT JOIN " +
						"(SELECT id_sector0, SEC_TO_TIME(AVG((t4 - t1) / 1000) DIV 1) AS 'volume'" +
						" FROM view_transports x";
				if (filter.hasGroupFilter()) {
					q += " INNER JOIN (SELECT id_transport FROM view_msf_log2 WHERE " + filter.getGroupFilter() +
							" GROUP BY id_transport) y ON x.id_transport=y.id_transport";
				}
				q += getQueryFilter(" WHERE ", "x.total_time > 0",
						"x.t0 BETWEEN " + DateUtils.getMidnightEpoch(filter.d0) + " AND "
								+ DateUtils.getLastSecondEpoch(filter.d1),
						filter.sectorsFilter0, filter.sectorsFilter1, filter.shiftFilter) +
						" GROUP BY id_sector0) b ON a.id_sector=b.id_sector0 ORDER BY a.sector";
				headers = new String[] { "Setor", "Tempo médio total" };
				fields = new String[] { "sector", "volume" };
				break;
			case TRANSPORTS_TOTAL_HOUR:
				q = "SELECT a.h, IFNULL(b.days,0) AS days, IFNULL(b.volume, 0) AS volume, IFNULL(b.avg_volume, 0) AS avg_volume"
						+
						" FROM hours a" +
						" LEFT JOIN" +
						" (SELECT h, COUNT(*) AS days, SUM(volume) AS volume, AVG(volume) AS avg_volume FROM" +
						" (SELECT t0_day, HOUR(FROM_UNIXTIME(t0 / 1000)) AS h, COUNT(*) AS volume" +
						" FROM view_transports x ";
				if (filter.hasGroupFilter()) {
					q += " INNER JOIN (SELECT id_transport FROM view_msf_log2 WHERE " + filter.getGroupFilter() +
							" GROUP BY id_transport) y ON x.id_transport=y.id_transport";
				}
				q += getQueryFilter(" WHERE ", "NOT ISNULL(x.t4)",
						"x.t0 BETWEEN " + DateUtils.getMidnightEpoch(filter.d0) + " AND "
								+ DateUtils.getLastSecondEpoch(filter.d1),
						filter.sectorsFilter0, filter.sectorsFilter1, filter.shiftFilter) +
						" GROUP BY t0_day, h) t" +
						" GROUP BY h) b ON a.h = b.h" +
						" ORDER BY a.h";
				headers = new String[] { "Hora", "Chamados", "Dias", "Média" };
				fields = new String[] { "h", "volume", "days", "avg_volume" };
				break;
			case TRANSPORTS_HANDSETS:
				q = "SELECT a.address, " +
						"IFNULL(SUM(b.total),0) AS 'Chamados', " +
						"IFNULL(SUM(b.finished),0) AS 'Finalizados', " +
						"IFNULL(SUM(b.rejected),0) AS 'Rejeitados' " +
						"FROM view_handsets a LEFT JOIN  " +
						"(SELECT id_handset, " +
						"IF(id_msf_state >= 0, 1, 0) AS total, " +
						"IF(id_msf_state > 0 AND transport_finished, 1, 0) AS finished, " +
						"IF(id_msf_state = 0, 1, 0) AS rejected " +
						"FROM view_msf_log2 " +
						getQueryFilter(" WHERE ",
								"t0 BETWEEN " + DateUtils.getMidnightEpoch(filter.d0) + " AND "
										+ DateUtils.getLastSecondEpoch(filter.d1),
								filter.groupFilter, filter.agentFilter, filter.sectorsFilter0, filter.sectorsFilter1,
								filter.shiftFilter)
						+
						") b ON a.id_handset=b.id_handset " +
						"WHERE a.has_transport=TRUE " +
						"GROUP BY a.address";
				headers = new String[] { "Ramal", "Chamados", "Finalizados", "Rejeitados" };
				fields = new String[] { "address", "Chamados", "Finalizados", "Rejeitados" };
				break;
			case TRANSPORTS_AGENTS:
				q = "SELECT a.staff_member," +
						"b.total AS 'Chamados'," +
						"b.finished AS 'Finalizados'," +
						"b.rejected AS 'Rejeitados' " +
						"FROM view_registrations a LEFT JOIN " +
						"(SELECT id_staff_member," +
						"SUM(IF(id_msf_state >= 0, 1, 0)) AS total," +
						"SUM(IF(id_msf_state > 0 AND transport_finished, 1, 0)) AS finished," +
						"SUM(IF(id_msf_state = 0, 1, 0)) AS rejected " +
						"FROM view_msf_log2" +
						getQueryFilter(" WHERE ",
								"NOT ISNULL(id_staff_member)",
								"t0 BETWEEN " + DateUtils.getMidnightEpoch(filter.d0) + " AND "
										+ DateUtils.getLastSecondEpoch(filter.d1),
								filter.groupFilter,
								filter.agentFilter,
								filter.sectorsFilter0,
								filter.sectorsFilter1,
								filter.shiftFilter)
						+
						" GROUP BY id_staff_member) b ON a.id_staff_member = b.id_staff_member " +
						"WHERE a.transport = TRUE " +
						"ORDER BY a.staff_member";
				headers = new String[] { "Agente", "Chamados", "Finalizados", "Rejeitados" };
				fields = new String[] { "staff_member", "Chamados", "Finalizados", "Rejeitados" };
				break;
			case TRANSPORTS_SECTOR_HOUR:
				q = "SELECT a.h, a.sector, IFNULL(b.days,0) AS days, IFNULL(b.volume, 0) AS volume, IFNULL(b.avg_volume, 0) AS avg_volume"
						+
						" FROM (SELECT h, sector, id_sector FROM hours, sectors) a" +
						" LEFT JOIN" +
						" (SELECT id_sector0, h, COUNT(*) AS days, SUM(volume) AS volume, AVG(volume) AS avg_volume " +
						"FROM (SELECT t0_day, id_sector0, HOUR(FROM_UNIXTIME(t0 / 1000)) AS h, COUNT(*) AS volume " +
						"FROM view_transports x";
				if (filter.hasGroupFilter()) {
					q += " INNER JOIN (SELECT id_transport FROM view_msf_log2 WHERE " + filter.getGroupFilter() +
							" GROUP BY id_transport) y ON x.id_transport=y.id_transport";
				}
				q += getQueryFilter(" WHERE ", "NOT ISNULL(x.t4)",
						"x.t0 BETWEEN " + DateUtils.getMidnightEpoch(filter.d0) + " AND "
								+ DateUtils.getLastSecondEpoch(filter.d1),
						filter.sectorsFilter0, filter.sectorsFilter1, filter.shiftFilter) +
						" GROUP BY t0_day, id_sector0 , h ) t" +
						" GROUP BY id_sector0, h) b ON a.h = b.h AND a.id_sector = b.id_sector0" +
						" ORDER BY a.h,a.sector";
				headers = new String[] { "Hora", "Setor", "Chamados", "Dias", "Média" };
				fields = new String[] { "h", "sector", "volume", "days", "avg_volume" };
				break;
			case TRANSPORTS_TOTAL_MONTH:
				q = "SELECT DATE_FORMAT(a.mmyyyy, '%m/%Y') as mmyyyy, " +
						"IFNULL(SUM(canceled),0) AS canceled, IFNULL(SUM(finished),0) AS finished " +
						"FROM ( " +
						"SELECT CURRENT_DATE() as mmyyyy " +
						"UNION ALL " +
						"SELECT DATE_ADD(CURRENT_DATE(), INTERVAL -1 MONTH) " +
						"UNION ALL " +
						"SELECT DATE_ADD(CURRENT_DATE(), INTERVAL -2 MONTH) " +
						"UNION ALL " +
						"SELECT DATE_ADD(CURRENT_DATE(), INTERVAL -3 MONTH) " +
						"UNION ALL " +
						"SELECT DATE_ADD(CURRENT_DATE(), INTERVAL -4 MONTH) " +
						"UNION ALL " +
						"SELECT DATE_ADD(CURRENT_DATE(), INTERVAL -5 MONTH) " +
						"UNION ALL " +
						"SELECT DATE_ADD(CURRENT_DATE(), INTERVAL -6 MONTH) " +
						"UNION ALL " +
						"SELECT DATE_ADD(CURRENT_DATE(), INTERVAL -7 MONTH) " +
						"UNION ALL " +
						"SELECT DATE_ADD(CURRENT_DATE(), INTERVAL -8 MONTH) " +
						"UNION ALL " +
						"SELECT DATE_ADD(CURRENT_DATE(), INTERVAL -9 MONTH) " +
						"UNION ALL " +
						"SELECT DATE_ADD(CURRENT_DATE(), INTERVAL -10 MONTH) " +
						"UNION ALL " +
						"SELECT DATE_ADD(CURRENT_DATE(), INTERVAL -11 MONTH) " +
						") a LEFT JOIN  " +
						"(SELECT t0, IF(ISNULL(cancel_reason),0,1) AS canceled, IF(ISNULL(cancel_reason),1,0) AS finished FROM view_transports x ";
				if (filter.hasGroupFilter()) {
					q += " INNER JOIN (SELECT id_transport FROM view_msf_log2 WHERE " + filter.getGroupFilter() +
							" GROUP BY id_transport) y ON x.id_transport=y.id_transport";
				}
				q += getQueryFilter(" WHERE ", filter.sectorsFilter0, filter.sectorsFilter1, filter.shiftFilter) +
						") b " +
						"ON DATE_FORMAT(a.mmyyyy, '%m/%Y') = DATE_FORMAT(FROM_UNIXTIME(t0 / 1000), '%m/%Y') " +
						"GROUP BY a.mmyyyy " +
						"ORDER BY DATE_FORMAT(a.mmyyyy, '%Y/%m')";
				headers = new String[] { "Data", "Chamados", "Cancelados" };
				fields = new String[] { "mmyyyy", "finished", "canceled" };
				break;
			default:
				break;
		}

		return getTsv(null, filter.export, filter.format, headers, fields, q, formatter);
	}

	@Override
	public SimulData getSimulData() throws MetaException {
		User user = require("getSimulData", UserRights.all());
		SimulData sd = new SimulData();
		sd.beds = getBeds();
		sd.events = new ArrayList<EventType>();
		sd.events.addAll(getEventTypes(null).getData());
		// for (RecEventType r : getEventTypes(null).getData())
		// sd.events.add(r);
		sd.handsets = getHandsets(null).getData();
		sd.categoryFilters = getEventCategories(user);
		sd.transportReasons = getKeyValueList("transport_reasons", "id_transport_reason", "transport_reason");
		sd.transportTypes = getKeyValueList("transport_types", "id_transport_type", "transport_type");
		return sd;
	}

	@Override
	public void simulTapEvent(int idBed, String eventType, boolean cancel) throws MetaException {
		User user = require("simulTapEvent", UserRights.ADMIN, UserRights.SUPERVISOR, UserRights.GESTOR);
		InterfacesDaemon.getInstance().simulTapEvent(user.getLogin(), idBed, eventType, cancel);
	}

	@Override
	public void createTapPagingTerminalInterface(TapPagingTerminalInterface iface) throws MetaException {
		require("createTapPagingTerminalInterface", UserRights.ADMIN);
		Connection con = Tools.getCon();
		PreparedStatement ps = null;

		try {
			ps = con.prepareStatement("INSERT INTO tap_interfaces (interface, settings, pager) VALUES (?,?,?)");
			ps.setString(1, iface.getInterface());
			ps.setString(2, iface.getFlags() + "," + iface.getSettings());
			ps.setString(3, iface.getPager());
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();

			InterfacesDaemon.getInstance().reloadTapPagingTerminal();
		} catch (SQLException e) {
			LOG.error("createTapPagingTerminalInterface", e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, ps, null);
		}
	}

	@Override
	public void updateTapPagingTerminalInterface(TapPagingTerminalInterface iface) throws MetaException {
		require("updateTapPagingTerminalInterface", UserRights.ADMIN);
		Connection con = Tools.getCon();
		PreparedStatement ps = null;

		try {
			ps = con.prepareStatement(
					"UPDATE tap_interfaces SET interface=?, settings=?, pager=? WHERE id_interface=?");
			ps.setString(1, iface.getInterface());
			ps.setString(2, iface.getFlags() + "," + iface.getSettings());
			ps.setString(3, iface.getPager());
			ps.setInt(4, iface.getIdInterface());
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();

			InterfacesDaemon.getInstance().reloadTapPagingTerminal();
		} catch (SQLException e) {
			LOG.error("updateTapPagingTerminalInterface", e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, ps, null);
		}
	}

	@Override
	public void deleteTapPagingTerminalInterface(int id) throws MetaException {
		require("deleteTapPagingTerminalInterface", UserRights.ADMIN);
		deleteRecord("tap_interfaces", "id_interface", id);

		InterfacesDaemon.getInstance().reloadTapPagingTerminal();
	}

	@Override
	public void createMarqueeControllerInterface(MarqueeControllerInterface iface) throws MetaException {
		require("createMarqueeControllerInterface", UserRights.ADMIN);
		Connection con = Tools.getCon();
		PreparedStatement ps = null;

		try {
			ps = con.prepareStatement("INSERT INTO mc_interfaces (mc_interface, settings) VALUES (?,?)");
			ps.setString(1, iface.getInterface());
			ps.setString(2, iface.getSettings());
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();

			InterfacesDaemon.getInstance().reloadMarqueeInterfaces();
		} catch (SQLException e) {
			LOG.error("createMarqueeControllerInterface", e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, ps, null);
		}
	}

	@Override
	public void updateMarqueeControllerInterface(MarqueeControllerInterface iface) throws MetaException {
		require("updateMarqueeControllerInterface", UserRights.ADMIN);
		Connection con = Tools.getCon();
		PreparedStatement ps = null;

		try {
			ps = con.prepareStatement("UPDATE mc_interfaces SET mc_interface=?, settings=? WHERE id_mc_interface=?");
			ps.setString(1, iface.getInterface());
			ps.setString(2, iface.getSettings());
			ps.setInt(3, iface.getIdInterface());
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();

			InterfacesDaemon.getInstance().reloadMarqueeInterfaces();
		} catch (SQLException e) {
			LOG.error("updateMarqueeControllerInterface", e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, ps, null);
		}
	}

	@Override
	public void deleteMarqueeControllerInterface(int id) throws MetaException {
		require("deleteMarqueeControllerInterface", UserRights.ADMIN);
		deleteRecord("mc_interfaces", "id_mc_interface", id);

		InterfacesDaemon.getInstance().reloadMarqueeInterfaces();
	}

	@Override
	public void updateTapRemoteEntryInterface(TapRemoteEntryInterface iface) throws MetaException {
		require("updateTapRemoteEntryInterface", UserRights.ADMIN);

		Config.set("tap.re.settings", iface.getInterface() + ",0," + iface.getSettings());
		Config.set("tap.re.ttl", iface.getTtl() + "");
		Config.set("tap.re.prefix", iface.getPrefix());
		Config.set("tap.re.maxAddressLength", iface.getLength() + "");
		try {
			Config.save();
		} catch (IOException e) {
			throw new MetaException("Não foi possível salvar as alterações");
		}
		InterfacesDaemon.getInstance().updateSettings();
		InterfacesDaemon.getInstance().reloadTapRemoteEntry();
	}

	@Override
	public List<String> getCommPorts() throws MetaException {
		require("getCommPorts", UserRights.ADMIN);
		return InterfacesDaemon.getInstance().getSerialPorts();
	}

	@Override
	public SystemMonitor getInterfaceStatus() throws MetaException {
		requireFrequent("getInterfaceStatus", UserRights.all());
		SystemMonitor m = InterfacesDaemon.getInstance().getMonitorData();
		Spectralink sl = Spectralink.getInstance();
		if (sl != null) {
			BaseModel model = sl.toModel();
			model.set("settings", SpectralinkTaskManager.getInstance().getSettings());
			m.setSpectralink(model);
		}
		CentrakDaemon cd = CentrakDaemon.getInstance();
		if (cd != null) {
			m.setCentrak(CentrakDaemon.getInterfaceStatus());
		}
		TasyDaemon td = TasyDaemon.getInstance();
		if (td != null) {
			m.setTasy(td.getStats());
		}

		return m;
	}

	@Override
	public ListLoadResult<BroadcastGroup> getBroadcastGroups(ListLoadConfig config) throws MetaException {
		require("getBroadcastGroups", UserRights.ADMIN, UserRights.SUPERVISOR, UserRights.ANALISTA);

		Connection con = Tools.getCon();
		Statement s = null;
		ResultSet r = null;
		String q = "";

		try {
			q = "SELECT * FROM view_broadcast_groups";
			if (config != null) {
				String sortField = config.getSortField();
				if (sortField != null) {
					q += " ORDER BY " + sortField;
					if (config.getSortDir().equals(SortDir.DESC))
						q += " DESC";
				}
			}
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			List<BroadcastGroup> groups = new ArrayList<BroadcastGroup>();
			while (r.next()) {
				BroadcastGroup group = new BroadcastGroup();
				group.setIdGroup(r.getInt("id_broadcast_group"));
				group.setGroup(r.getString("broadcast_group"));
				group.setHandsetList(r.getString("handset_list"));
				group.setGroupTypeId(r.getInt("id_staff_group_type"));
				group.setGroupType(r.getString("staff_group_type"));
				groups.add(group);
			}
			return new BaseListLoadResult<BroadcastGroup>(groups);
		} catch (SQLException e) {
			LOG.error(q, e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	@Override
	public int createBroadcastGroup(BroadcastGroup newGroup) throws MetaException {
		require("createBroadcastGroup", UserRights.ADMIN, UserRights.SUPERVISOR);

		Connection con = Tools.getCon();
		PreparedStatement ps = null;
		ResultSet r = null;
		String q = "";

		try {
			q = "INSERT INTO broadcast_groups (broadcast_group, id_staff_group_type) VALUES (?,?)";

			ps = con.prepareStatement(q, PreparedStatement.RETURN_GENERATED_KEYS);
			int i = 1;

			ps.setString(i++, newGroup.getGroup());
			ps.setInt(i++, newGroup.getGroupTypeId());
			LOG.debug(Tools.stripObject(ps));

			ps.executeUpdate();
			r = ps.getGeneratedKeys();
			r.next();
			HandsetTaskManager.getInstance().reloadHandsets();
			return r.getInt(1);

		} catch (SQLException | NullPointerException e) {
			LOG.error(Tools.stripObject(ps));
			handleInsertUpdateException(e);
			return 0;
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}

	@Override
	public void deleteBroadcastGroup(int id) throws MetaException {
		require("deleteBroadcastGroup", UserRights.ADMIN, UserRights.SUPERVISOR);
		deleteRecord("broadcast_groups", "id_broadcast_group", id);
		HandsetTaskManager.getInstance().reloadHandsets();
	}

	@Override
	public void updateBroadcastGroups(List<RecordChange> modifiedRecords) throws MetaException {
		require("updateBroadcastGroups", UserRights.ADMIN, UserRights.SUPERVISOR);
		batchUpdate("broadcast_groups", "id_broadcast_group", modifiedRecords, null);
		HandsetTaskManager.getInstance().reloadHandsets();
	}

	@Override
	public String testBroadcast(int idBroadcastGroup, String text) throws MetaException {
		require("testBroadcast", UserRights.all());
		try {
			SpectralinkRequest request = Spectralink.getInstance().sendBroadcast(
					Spectralink.PRIORITY_LOW,
					text,
					3,
					"group",
					idBroadcastGroup + "");
			request.getResponse();
			if (request.isClear()) {
				return "Enviado";
			} else {
				return request.getError();
			}
		} catch (Exception e) {
			throw new MetaException(e.getMessage());
		}
	}

	@Override
	public PagingLoadResult<HandsetRecord> getHandsets(FilterPagingLoadConfig config) throws MetaException {
		requireFrequent("getHandsets", UserRights.ADMIN, UserRights.SUPERVISOR, UserRights.ANALISTA, UserRights.GESTOR);

		Connection con = Tools.getCon();
		Statement s = null;
		ResultSet r = null;
		String q = "";

		try {
			int totalLength = 0;
			String where = String.format(" WHERE id_handset_model %s %d",
					SystemBootstrap.settings.isMobile() ? "=" : "<>", HandsetModels.MOBILE.id);

			if (config != null) {
				where = getWhereFromFilter(config.getFilterConfigs());
				q = "SELECT COUNT(*) FROM view_handsets" + where;
				LOG.trace(q);
				s = con.createStatement();
				r = s.executeQuery(q);
				r.next();
				totalLength = r.getInt(1);

				s.close();
				s = null;
				r.close();
				r = null;
			}

			q = "SELECT * FROM view_handsets" + where;
			if (config != null) {
				String sortField = config.getSortField();
				if (sortField != null) {
					q += " ORDER BY " + sortField;
					if (config.getSortDir().equals(SortDir.DESC))
						q += " DESC";
				}
				q += " LIMIT " + config.getOffset() + "," + config.getLimit();
			}
			LOG.trace(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			List<HandsetRecord> handsets = new ArrayList<HandsetRecord>();
			if (!SystemBootstrap.settings.hasHandset()) {
				return new BasePagingLoadResult<HandsetRecord>(handsets, config == null ? 0 : config.getOffset(),
						totalLength);
			}
			HandsetEventsDaemon HED = HandsetEventsDaemon.getInstance();
			while (r.next()) {
				HandsetRecord handset = new HandsetRecord();
				handset.setHandsetId(r.getInt("id_handset"));
				handset.setHandset(r.getString("handset"));
				handset.setAddress(r.getString("address"));
				// handset.setGroups(r.getString("group_list"), r.getString("group_ids"),
				// r.getString("group_transports"));
				// handset.setGroupList(r.getString("group_list"));
				// handset.setGroupIds(r.getString("group_ids"));

				handset.setHandsetModelId(r.getInt("id_handset_model"));
				handset.setCheckDate(r.getString("check_date"));
				handset.setCheckElapsed(r.getString("check_elapsed"));
				handset.setBattery((Integer) r.getObject("battery"));
				handset.setCharging((Boolean) r.getObject("charging"));
				handset.setSensor((Integer) r.getObject("sensor"));
				for (int i = 0; i < 5; i++) {
					handset.setRpn(i, (String) r.getObject("rpn" + i));
					handset.setRssi(i, (Integer) r.getObject("rssi" + i));
				}
				handset.setUserName(r.getString("staff_member"));
				handset.set("login_time", (Long) r.getObject("login_time"));
				handset.set("login_date", r.getString("login_date"));
				handset.set("pause_limit", (Long) r.getObject("pause_limit"));
				handset.set("pause_remaining", r.getString("pause_remaining"));
				if (HED != null) {
					HandsetEvent he = HED.findByHandsetId(handset.getHandsetId());
					handset.set("id_handset_event", he == null ? null : he.getHandsetEventId());
					handset.set("man_down_event", he == null ? null : he.getHandsetTask().toModel());
				}

				handsets.add(handset);
			}
			return new BasePagingLoadResult<HandsetRecord>(handsets, config == null ? 0 : config.getOffset(),
					totalLength);
		} catch (SQLException e) {
			LOG.error(q, e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	@Override
	public void updateHandset(List<RecordChange> changes) throws MetaException {
		require("updateHandset", UserRights.ADMIN, UserRights.SUPERVISOR, UserRights.ANALISTA);
		batchUpdate("handsets", "id_handset", changes, null);

		HandsetTaskManager.getInstance().reloadHandsets();
	}

	@Override
	public int createHandset(HandsetRecord newHandset) throws MetaException {
		require("createHandset", UserRights.ADMIN, UserRights.SUPERVISOR, UserRights.ANALISTA);

		Connection con = Tools.getCon();
		PreparedStatement ps = null;
		ResultSet r = null;
		String q = "";

		try {
			q = "INSERT INTO handsets (address, handset, id_handset_model) VALUES (?,?,?)";

			ps = con.prepareStatement(q, Statement.RETURN_GENERATED_KEYS);
			int i = 1;

			ps.setString(i++, newHandset.getAddress());
			ps.setString(i++, newHandset.getHandset());
			ps.setInt(i++, newHandset.getHandsetModelId());
			LOG.debug(Tools.stripObject(ps));

			ps.executeUpdate();
			r = ps.getGeneratedKeys();
			r.next();

			int id = r.getInt(1);

			HandsetTaskManager.getInstance().reloadHandsets();

			return id;

		} catch (SQLException | NullPointerException e) {
			LOG.error(Tools.stripObject(ps));
			handleInsertUpdateException(e);
			HandsetTaskManager.getInstance().reloadHandsets();
			return 0;
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}

	}

	@Override
	public void deleteHandset(int id) throws MetaException {
		require("deleteHandset", UserRights.ADMIN, UserRights.SUPERVISOR);
		deleteRecord("handsets", "id_handset", id);

		HandsetTaskManager.getInstance().reloadHandsets();
	}

	@Override
	public String updateGroup(HandsetRecord handset, List<BroadcastGroup> groups) throws MetaException {
		require("updateGroup", UserRights.ADMIN, UserRights.SUPERVISOR, UserRights.ANALISTA);

		Connection con = Tools.getCon();
		PreparedStatement ps = null;
		ResultSet r = null;

		try {
			ps = con.prepareStatement("DELETE FROM handset_groups WHERE id_handset=?");
			ps.setInt(1, handset.getHandsetId());
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
			ps.close();
			ps = null;

			for (BroadcastGroup g : groups) {
				ps = con.prepareStatement("INSERT INTO handset_groups (id_handset, id_broadcast_group) VALUES (?,?)");
				ps.setInt(1, handset.getHandsetId());
				ps.setInt(2, g.getIdGroup());
				LOG.debug(Tools.stripObject(ps));
				ps.executeUpdate();
				ps.close();
				ps = null;
			}
			HandsetTaskManager.getInstance().reloadHandsets();
			return "OK";
		} catch (SQLException | NullPointerException e) {
			LOG.error(Tools.stripObject(ps));
			handleInsertUpdateException(e);
			return null;
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}

	private static void setActions(Task task) {
		Connection con = null;
		PreparedStatement ps = null;
		ResultSet r = null;
		try {
			con = Tools.getCon();
			ps = con.prepareStatement("SELECT * FROM actions WHERE id_task=?");
			ps.setInt(1, task.getId());
			LOG.debug(Tools.stripObject(ps));
			r = ps.executeQuery();
			Gson gson = new Gson();
			while (r.next()) {
				Action a = null;
				String code = r.getString("code");
				ActionTypes type = ActionTypes.fromId(r.getInt("id_action_type"));
				switch (type) {
					case EMAIL:
						break;
					case FS_CALL:
						break;
					case PAGER:
						a = gson.fromJson(code, PagerTaskAction.class);
						break;
					case RAULAND_EVENT:
						break;
					case SL_SMS:
						a = gson.fromJson(code, HandsetMessageAction.class);
						break;
					case SL_TASK:
						a = GsonBaseModel.gson.fromJson(code, HandsetTaskAction.class);
						break;
					case SL_TEXTCALL:
						break;
					default:
						break;
				}
				if (a == null)
					continue;
				a.setTask(task);
				TaskSteps s = TaskSteps.fromId(r.getInt("id_task_step"));
				task.getActions(s).add(a);
			}
		} catch (Exception e) {
			LOG.error(Tools.stripObject(ps), e);
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}

	public static Task getTask(ResultSet r) throws SQLException {
		Task task = new Task();
		task.setId(r.getInt("id_task"));
		task.setName(r.getString("task"));
		task.setRemarks(r.getString("remarks"));
		task.setRaulandMode(RaulandCancelModes.values()[r.getInt("rauland_mode")]);
		task.setAllowDuplicates(r.getBoolean("allow_duplicates"));
		task.setStepMode(TaskSteps.ACCEPT, StepModes.fromId(r.getInt("t1_mode")));
		task.setStepMode(TaskSteps.START, StepModes.fromId(r.getInt("t2_mode")));
		task.setStepMode(TaskSteps.FINISH, StepModes.fromId(r.getInt("t3_mode")));
		task.setTimerInterval(r.getInt("timer"));
		Gson gson = new Gson();
		Map<ScriptTriggers, Map<TaskSteps, String>> scriptMap = gson.fromJson(r.getString("script_map"),
				new TypeToken<Map<ScriptTriggers, Map<TaskSteps, String>>>() {
				}.getType());
		task.setScriptMap(scriptMap);
		setActions(task);
		return task;
	}

	@Override
	public Task getTask(int id) throws MetaException {
		require("getTasks", UserRights.ADMIN, UserRights.SUPERVISOR, UserRights.ANALISTA);

		Connection con = Tools.getCon();
		PreparedStatement ps = null;
		ResultSet r = null;
		String q = "";

		try {
			ps = con.prepareStatement("SELECT * FROM tasks WHERE id_task=?");
			ps.setInt(1, id);
			LOG.debug(Tools.stripObject(ps));
			r = ps.executeQuery();
			r.next();
			return getTask(r);
		} catch (SQLException e) {
			LOG.error(q, e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}

	@Override
	public List<Task> getTasks(FilterPagingLoadConfig config) throws MetaException {
		require("getTasks", UserRights.ADMIN, UserRights.SUPERVISOR, UserRights.ANALISTA);

		Connection con = Tools.getCon();
		Statement s = null;
		ResultSet r = null;
		String q = "";

		try {
			String where = "";

			q = "SELECT * FROM tasks" + where;
			if (config != null) {
				String sortField = config.getSortField();
				if (sortField != null) {
					q += " ORDER BY " + sortField;
					if (config.getSortDir().equals(SortDir.DESC))
						q += " DESC";
				}
			}
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			List<Task> list = new ArrayList<Task>();
			while (r.next()) {
				list.add(getTask(r));
			}
			return list;
		} catch (SQLException e) {
			LOG.error(q, e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	@Override
	public int saveTask(Task task) throws MetaException {
		require("saveTask", UserRights.ADMIN);

		Connection con = Tools.getCon();
		PreparedStatement ps = null;
		ResultSet r = null;

		try {
			con.setAutoCommit(false);

			if (task.getId() == 0) {
				ps = con.prepareStatement("INSERT INTO tasks "
						+ "(task, remarks, rauland_mode, allow_duplicates,"
						+ "t1_mode, t2_mode, t3_mode, script_map, timer) "
						+ "VALUES (?,?,?,?,?,?,?,?,?)", Statement.RETURN_GENERATED_KEYS);
			} else {
				ps = con.prepareStatement("UPDATE tasks SET "
						+ "task=?,"
						+ "remarks=?,"
						+ "rauland_mode=?,"
						+ "allow_duplicates=?,"
						+ "t1_mode=?,"
						+ "t2_mode=?,"
						+ "t3_mode=?,"
						+ "script_map=?,"
						+ "timer=? "
						+ "WHERE id_task=?");
			}

			int taskId = task.getId();
			int i = 1;
			ps.setString(i++, task.getName());
			ps.setString(i++, task.getRemarks());
			ps.setInt(i++, task.getRaulandMode().ordinal());
			ps.setBoolean(i++, task.isAllowDuplicates());
			ps.setInt(i++, task.getStepMode(TaskSteps.ACCEPT).id);
			ps.setInt(i++, task.getStepMode(TaskSteps.START).id);
			ps.setInt(i++, task.getStepMode(TaskSteps.FINISH).id);
			ps.setString(i++, GsonBaseModel.gson.toJson(task.getScriptMap()));
			ps.setInt(i++, task.getTimerInterval());
			if (taskId != 0) {
				ps.setInt(i++, task.getId());
				LOG.debug(Tools.stripObject(ps));
				ps.executeUpdate();
			} else {
				LOG.debug(Tools.stripObject(ps));
				ps.executeUpdate();
				r = ps.getGeneratedKeys();
				r.next();
				taskId = r.getInt(1);
			}

			ps.close();
			ps = con.prepareStatement("DELETE FROM actions WHERE id_task=?");
			ps.setInt(1, taskId);
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
			ps.close();
			for (TaskSteps s : TaskSteps.values()) {
				for (Action a : task.getActions(s)) {
					ps = con.prepareStatement(
							"INSERT INTO actions (id_task, id_task_step, id_action_type, action, code) VALUES (?,?,?,?,?)");
					i = 1;
					ps.setInt(i++, taskId);
					ps.setInt(i++, s.id);
					ps.setInt(i++, a.getType().id);
					ps.setString(i++, a.getName());
					ps.setString(i++, GsonBaseModel.gson.toJson(a));
					LOG.debug(Tools.stripObject(ps));
					ps.executeUpdate();
					ps.close();
				}
			}
			con.commit();

			return taskId;
		} catch (SQLException | NullPointerException e) {
			LOG.error(Tools.stripObject(ps), e);
			DbUtils.rollbackAndCloseQuietly(con);
			handleInsertUpdateException(e);
			return 0;
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}

	@Override
	public void deleteTask(int id) throws MetaException {
		require("deleteTask", UserRights.ADMIN);
		deleteRecord("tasks", "id_task", id);
	}

	@Override
	public String testMsf(Bed simulBed, EventType simulEventType, HandsetRecord simulHandset, String format,
			HandsetScreen msf) throws MetaException {
		require("testMsf", UserRights.all());
		try {
			if (simulBed == null && simulEventType == null) {
				format = format.replace("$a", simulHandset.getAddress());
				format = format.replace("$h", simulHandset.getHandset());
				format = format.replace("$t", msf.getText());
			} else {
				format = Tools.getLocationEvent(simulBed, simulEventType, format);
				format = format.replace("$i", "12345678");
				format = format.replace("$n", "NOME DO PACIENTE");
				format = format.replace("$d", "14/03/1973");
				format = format.replace("$t", msf.getText() != null ? msf.getText() : "");
			}
			SpectralinkRequest request = Spectralink.getInstance().sendMsg(Spectralink.PRIORITY_LOW, 0,
					Spectralink.SL_DELETE,
					0,
					simulHandset.getAddress(),
					msf.getIcon(),
					msf.getColor() | (simulEventType == null ? 0x10 : simulEventType.getPriority() << 4),
					msf.getAlertTone(),
					msf.isVibrate(),
					msf.getAlertVolume(),
					format,
					"");
			request.getResponse();
			if (request.isClear()) {
				return "Enviado";
			} else {
				return request.getError();
			}
		} catch (Exception e) {
			throw new MetaException(e.getMessage());
		}
	}

	@Override
	public void updateBedTasks(List<Integer> beds, List<BedTask> actions) throws MetaException {
		require("updateBedTasks", UserRights.ADMIN);

		Connection con = Tools.getCon();
		PreparedStatement ps = null;
		try {
			con.setAutoCommit(false);
			for (Integer id : beds) {
				ps = con.prepareStatement("DELETE FROM bed_event_tasks WHERE id_bed=?");
				ps.setInt(1, id);
				LOG.debug(Tools.stripObject(ps));
				ps.executeUpdate();
				ps.close();
				ps = null;

				for (BedTask a : actions) {
					ps = con.prepareStatement(
							"INSERT INTO bed_event_tasks (id_bed, id_event_type, id_task) VALUES (?,?,?)");
					ps.setInt(1, id);
					ps.setInt(2, a.getIdEventType());
					ps.setInt(3, a.getIdTask());
					LOG.debug(Tools.stripObject(ps));
					ps.executeUpdate();
					ps.close();
					ps = null;
				}
			}
			con.commit();
		} catch (SQLException e) {
			try {
				con.rollback();
			} catch (Exception se) {
			}
			LOG.error(Tools.stripObject(ps), e);
			handleInsertUpdateException(e);
		} finally {
			DbUtils.closeQuietly(con, ps, null);
		}
	}

	@Override
	public void updateSpectralinkInterface(BaseModel iface) throws MetaException {
		require("updateSpectralinkInterface", UserRights.ADMIN);

		for (String p : iface.getProperties().keySet())
			Config.set("sl." + p, iface.get(p).toString());

		try {
			Config.save();
			SpectralinkTaskManager.shutdown();
			SpectralinkTaskManager.createInstance();
		} catch (IOException e) {
			throw new MetaException("Não foi possível salvar as alterações");
		}

	}

	@Override
	public List<List<String>> previewImportHandsets(String encoding, boolean skipFirstLine) throws MetaException {
		require("previewImport", UserRights.ADMIN, UserRights.SUPERVISOR);

		String delimiter = (String) getServletContext().getAttribute("delimiter");
		if (delimiter.equals(","))
			delimiter = ",(?=([^\"]*\"[^\"]*\")*[^\"]*$)";

		int lines = 0;
		int previousCount = 0;
		String fileName = SystemBootstrap.contextPath + "work/" +
				getThreadLocalRequest().getSession().getId();
		File file = new File(fileName);
		BufferedReader reader = null;
		try {
			List<List<String>> result = new ArrayList<List<String>>();
			reader = new BufferedReader(new InputStreamReader(new FileInputStream(file), encoding));
			while (lines < 100) {
				String line = reader.readLine();
				if (line == null)
					break;
				if (line.trim().isEmpty()) {
					lines++;
					continue;
				}
				String[] fields = line.split(delimiter);
				if (!(skipFirstLine && lines == 0))
					result.add(Arrays.asList(fields));
				if (previousCount == 0)
					previousCount = fields.length;
				else if (previousCount != fields.length)
					throw new MetaException("Erro ao processar linha: " + lines + ": " + line);
				lines++;
			}
			return result;
		} catch (Exception e) {
			LOG.error("", e);
			throw new MetaException(e.getMessage());
		} finally {
			try {
				reader.close();
			} catch (IOException e) {
			}
		}
	}

	private boolean validateImportUser(String user, String md5Pwd, Connection con) throws MetaException {
		PreparedStatement ps = null;
		ResultSet r = null;
		String q = "";

		try {
			q = "SELECT * FROM users WHERE login=? AND md5_pwd=?";
			ps = con.prepareStatement(q);
			ps.setString(1, user);
			ps.setString(2, md5Pwd);
			LOG.debug(Tools.stripObject(ps));
			r = ps.executeQuery();
			if (r.first())
				return true;
			throw new MetaException("Senha incorreta");
		} catch (SQLException e) {
			LOG.error(Tools.stripObject(ps), e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(r);
			DbUtils.closeQuietly(ps);
		}
	}

	@SuppressWarnings("resource")
	@Override
	public String importHandsets(boolean deleteBefore, boolean skipFirstLine, boolean ignoreDuplicates, String encoding,
			int addressCol, int nameCol, String md5Pwd) throws MetaException {
		User user = require("importHandsets", UserRights.ADMIN, UserRights.SUPERVISOR);

		Connection con = Tools.getCon();
		if (!validateImportUser(user.getLogin(), md5Pwd, con))
			return null;

		PreparedStatement ps = null;
		Statement s = null;

		String q = "INSERT " + (ignoreDuplicates ? "IGNORE" : "")
				+ " INTO handsets (address, handset) VALUES (?,?)";

		String delimiter = (String) getServletContext().getAttribute("delimiter");
		if (delimiter.equals(","))
			delimiter = ",(?=([^\"]*\"[^\"]*\")*[^\"]*$)";

		String fileName = SystemBootstrap.contextPath + "work/" + getThreadLocalRequest().getSession().getId();
		File file = new File(fileName);
		BufferedReader reader = null;
		int lines = 0;
		int importedLines = 0;
		int previousCount = 0;
		int skipped = 0;
		String line = null;
		try {
			con.setAutoCommit(false);
			if (deleteBefore) {
				s = con.createStatement();
				s.executeUpdate("DELETE FROM handsets");
				s.close();
			}
			ps = con.prepareStatement(q);
			boolean pendingExecute = false;
			reader = new BufferedReader(new InputStreamReader(new FileInputStream(file), encoding));
			while (true) {
				line = reader.readLine();
				if (line == null)
					break;
				lines++;
				if (line.trim().isEmpty()) {
					continue;
				}
				String[] fields = line.split(delimiter);
				if (previousCount == 0) {
					previousCount = fields.length;
				} else if (previousCount != fields.length) {
					throw new MetaException("Erro@" + lines + ": Número de campos inconsistente");
				}

				if (skipFirstLine && lines == 1) {
					skipped = 1;
					continue;
				}

				String address = fields[addressCol].replace("\"", "").trim();
				String userName = fields[nameCol].replace("\"", "").trim();
				// userName = Normalizer.normalize(userName, Normalizer.Form.NFD);
				// userName = userName.replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
				ps.setString(1, address);
				ps.setString(2, userName);
				ps.addBatch();
				pendingExecute = true;
				if (lines % 1000 == 0) {
					int[] bres = ps.executeBatch();
					for (int i : bres) {
						if (i == 1)
							importedLines++;
					}
					pendingExecute = false;
				}
			}
			if (pendingExecute) {
				int[] bres = ps.executeBatch();
				for (int i : bres) {
					if (i == 1)
						importedLines++;
				}
			}
			con.commit();
			return "Registros importados: " + importedLines + "/" + lines;
		} catch (IOException | SQLException | NumberFormatException | IndexOutOfBoundsException e) {
			try {
				con.rollback();
			} catch (Exception se) {
			}
			LOG.error(Tools.stripObject(ps), e);
			String ename = e.getClass().getSimpleName();
			if (e instanceof BatchUpdateException) {
				int[] updateInfo = ((BatchUpdateException) e).getUpdateCounts();
				int count = 0;
				for (int i : updateInfo) {
					count++;
					if (i < 0)
						break;
				}
				throw new MetaException(ename + "@" + (skipped + importedLines + count) + ": " + e.getMessage());
			} else {
				throw new MetaException(ename + "@" + lines + ": " + e.getMessage());
			}
		} finally {
			DbUtils.closeQuietly(s);
			DbUtils.closeQuietly(con, ps, null);
			if (reader != null) {
				try {
					reader.close();
				} catch (IOException e) {
				}
				;
				reader = null;
			}
		}
	}

	@Override
	public PagingLoadResult<ModelData> getTapLog(FilterPagingLoadConfig config) throws MetaException {
		require("getTapLog", UserRights.all());

		Connection con = Tools.getCon();
		Statement s = null;
		ResultSet r = null;
		String q = "";

		try {
			int totalLength = 0;
			String where = getWhereFromFilter(config.getFilterConfigs(), true);
			q = "SELECT COUNT(*) FROM view_tap_log" + where;
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);
			r.next();
			totalLength = r.getInt(1);

			s.close();
			s = null;
			r.close();
			r = null;

			q = "SELECT * FROM view_tap_log" + where;
			String sortField = config.getSortField();
			if (sortField != null) {
				q += " ORDER BY " + sortField;
				if (config.getSortDir().equals(SortDir.DESC))
					q += " DESC";
			}
			q += " LIMIT " + config.getOffset() + "," + config.getLimit();
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			List<ModelData> events = new ArrayList<ModelData>();
			while (r.next()) {
				ModelData event = new BaseModel();
				event.set("id_tap_log", r.getInt("id_tap_log"));
				event.set("id_event", r.getInt("id_event"));
				event.set("message", r.getString("message"));
				event.set("address", r.getString("address"));
				event.set("response", r.getString("response"));
				event.set("ttl", r.getInt("ttl"));
				event.set("start_time", r.getLong("start_time"));
				event.set("end_time", r.getLong("end_time"));
				event.set("total_time", r.getLong("total_time"));
				event.set("start_date", r.getString("start_date"));
				event.set("end_date", r.getString("end_date"));
				event.set("id_event_category", r.getInt("id_event_category"));
				event.set("event_category", r.getString("event_category"));
				event.set("id_event_type", r.getInt("id_event_type"));
				event.set("event_type", r.getString("event_type"));
				event.set("id_building", r.getInt("id_building"));
				event.set("building", r.getString("building"));
				event.set("id_wing", r.getInt("id_wing"));
				event.set("wing", r.getString("wing"));
				event.set("room", r.getString("room"));
				event.set("bed", r.getString("bed"));
				events.add(event);
			}
			return new BasePagingLoadResult<ModelData>(events, config.getOffset(), totalLength);
		} catch (SQLException e) {
			LOG.error(q, e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	@Override
	public void tapTest(String address, String message) throws MetaException {
		require("tapTest", UserRights.ADMIN);
		try {
			InterfacesDaemon.getInstance().sendTapMessage("TEST", address, new StringBuffer(message), null);
		} catch (Exception e) {
			LOG.error("tapTest", e);
			throw new MetaException(e.getMessage());
		}
	}

	@Override
	public void deleteHandsetAlarmSetup(int id) throws MetaException {
		require("deleteHandsetAlarmSetup", UserRights.ADMIN);
		deleteRecord("handset_alarm_setup", "id_handset_alarm_setup", id);

		SpectralinkTaskManager.getInstance().reloadHandsetAlarmSetup();
	}

	@Override
	public List<HandsetAlarmSetup> getHandsetAlarmSetupList() throws MetaException {
		require("getHandsetAlarmSetupList", UserRights.ADMIN, UserRights.SUPERVISOR, UserRights.ANALISTA);

		Connection con = Tools.getCon();
		Statement s = null;
		ResultSet r = null;
		String q = "";

		try {
			q = "SELECT * FROM handset_alarm_setup";
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			List<HandsetAlarmSetup> list = new ArrayList<HandsetAlarmSetup>();
			while (r.next()) {
				String json = r.getString("setup");
				HandsetAlarmSetup has = GsonBaseModel.gson.fromJson(json, HandsetAlarmSetup.class);
				has.setId(r.getInt("id_handset_alarm_setup"));
				has.setName(r.getString("handset_alarm_setup"));
				list.add(has);
			}
			return list;
		} catch (SQLException e) {
			LOG.error(q, e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	@Override
	public int saveHandsetAlarmSetup(HandsetAlarmSetup setup) throws MetaException {
		require("saveHandsetAlarmSetup", UserRights.ADMIN);

		Connection con = Tools.getCon();
		PreparedStatement ps = null;
		ResultSet r = null;
		try {
			if (setup.getId() == 0) {
				ps = con.prepareStatement("INSERT INTO handset_alarm_setup (handset_alarm_setup, setup) VALUES (?,?)",
						Statement.RETURN_GENERATED_KEYS);
				ps.setString(1, setup.getName());
				ps.setString(2, GsonBaseModel.gson.toJson(setup));
				LOG.debug(Tools.stripObject(ps));
				ps.executeUpdate();
				r = ps.getGeneratedKeys();
				r.next();
				setup.setId(r.getInt(1));
			} else {
				ps = con.prepareStatement(
						"UPDATE handset_alarm_setup SET handset_alarm_setup=?, setup=? WHERE id_handset_alarm_setup=?");
				ps.setString(1, setup.getName());
				ps.setString(2, GsonBaseModel.gson.toJson(setup));
				ps.setInt(3, setup.getId());
				LOG.debug(Tools.stripObject(ps));
				ps.executeUpdate();
			}
			SpectralinkTaskManager.getInstance().reloadHandsetAlarmSetup();
			return setup.getId();
		} catch (SQLException | NullPointerException e) {
			LOG.error(Tools.stripObject(ps));
			handleInsertUpdateException(e);
			return 0;
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}

	@Override
	public PagingLoadResult<ModelData> getHandsetLog(FilterPagingLoadConfig config) throws MetaException {
		require("getHandsetLog", UserRights.all());

		Connection con = Tools.getCon();
		Statement s = null;
		ResultSet r = null;
		String q = "";

		try {
			int totalLength = 0;
			String where = getWhereFromFilter(config.getFilterConfigs());
			q = "SELECT COUNT(*) FROM view_handset_log" + where;
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);
			r.next();
			totalLength = r.getInt(1);

			s.close();
			s = null;
			r.close();
			r = null;

			q = "SELECT * FROM view_handset_log" + where;
			String sortField = config.getSortField();
			if (sortField != null) {
				q += " ORDER BY " + sortField;
				if (config.getSortDir().equals(SortDir.DESC))
					q += " DESC";
			}
			q += " LIMIT " + config.getOffset() + "," + config.getLimit();
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			List<ModelData> alarms = new ArrayList<ModelData>();
			while (r.next()) {
				ModelData log = new BaseModel();
				log.set("id_handset_log", r.getInt("id_handset_log"));
				log.set("id_handset", r.getInt("id_handset"));
				log.set("id_handset_log_src", r.getInt("id_handset_log_src"));
				log.set("release_reason", r.getString("release_reason"));
				log.set("battery", r.getObject("battery"));
				log.set("check_time", r.getLong("check_time"));
				log.set("charging", r.getObject("charging"));
				log.set("rpn0", r.getObject("rpn0"));
				log.set("rpn1", r.getObject("rpn1"));
				log.set("rpn2", r.getObject("rpn2"));
				log.set("rpn3", r.getObject("rpn3"));
				log.set("rpn4", r.getObject("rpn4"));
				log.set("rssi0", r.getObject("rssi0"));
				log.set("rssi1", r.getObject("rssi1"));
				log.set("rssi2", r.getObject("rssi2"));
				log.set("rssi3", r.getObject("rssi3"));
				log.set("rssi4", r.getObject("rssi4"));
				BigDecimal bd = r.getBigDecimal("battery_perc");
				log.set("battery_perc", bd == null ? null : bd.doubleValue());
				for (int i = 0; i < 5; i++) {
					bd = r.getBigDecimal("rssi" + i + "_perc");
					log.set("rssi" + i + "_perc", bd == null ? null : bd.doubleValue());
				}
				log.set("check_date", r.getString("check_date"));
				log.set("address", r.getString("address"));
				log.set("handset", r.getString("handset"));
				log.set("handset_log_src", r.getString("handset_log_src"));
				log.set("id_staff_member", r.getObject("id_staff_member"));
				log.set("staff_member", r.getString("staff_member"));
				alarms.add(log);
			}
			return new BasePagingLoadResult<ModelData>(alarms, config.getOffset(), totalLength);
		} catch (SQLException e) {
			LOG.error(q, e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	private boolean validateUser(String user, String md5Pwd) throws MetaException {
		Connection con = Tools.getCon();
		PreparedStatement ps = null;
		ResultSet r = null;
		String q = "";

		try {
			q = "SELECT * FROM users WHERE login=? AND md5_pwd=?";
			ps = con.prepareStatement(q);
			ps.setString(1, user);
			ps.setString(2, md5Pwd);
			LOG.debug(Tools.stripObject(ps));
			r = ps.executeQuery();
			if (r.first())
				return true;
			throw new MetaException("Senha incorreta");
		} catch (SQLException e) {
			LOG.error(Tools.stripObject(ps), e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}

	@Override
	public void cancelEvent(int id, String reason, String md5Pwd) throws MetaException {
		User user = require("cancelEvent", UserRights.ADMIN, UserRights.ANALISTA, UserRights.SUPERVISOR,
				UserRights.GESTOR);
		if (validateUser(user.getLogin(), md5Pwd)) {
			EventsDaemon.getInstance().cancelEvent(id, EventSources.WEB, user.getLogin(), reason);
		}
	}

	@Override
	public void sendMvData(Map<String, String> map) throws MetaException {
		require("sendMvData", UserRights.all());
		SoulReceiverImpl.sendIntegrationData(map);
	}

	@Override
	public MvMonitor getMvData() throws MetaException {
		requireFrequent("getMvData", UserRights.all());
		return SoulReceiverImpl.getMvMonitor();
	}

	@Override
	public ListLoadResult<EventCategory> getEventCategories(ListLoadConfig config) throws MetaException {
		require("getEventCategories", UserRights.ADMIN, UserRights.SUPERVISOR, UserRights.ANALISTA, UserRights.GESTOR);

		Connection con = Tools.getCon();
		Statement s = null;
		ResultSet r = null;
		String q = "";

		try {
			q = "SELECT * FROM event_categories";
			if (config != null) {
				String sortField = config.getSortField();
				if (sortField != null) {
					q += " ORDER BY " + sortField;
					if (config.getSortDir().equals(SortDir.DESC))
						q += " DESC";
				}
			}
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			List<EventCategory> events = new ArrayList<EventCategory>();
			while (r.next()) {
				EventCategory cat = new EventCategory();
				cat.setIdEventCategory(r.getInt("id_event_category"));
				cat.setEventCategory(r.getString("event_category"));
				events.add(cat);
			}
			return new BaseListLoadResult<EventCategory>(events);
		} catch (SQLException e) {
			LOG.error(q, e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	@Override
	public void deleteEventCategory(int id) throws MetaException {
		require("deleteEventCategory", UserRights.ADMIN);
		deleteRecord("event_categories", "id_event_category", id);
	}

	@Override
	public void updateEventCategories(List<RecordChange> modifiedRecords) throws MetaException {
		require("updateEventCategories", UserRights.ADMIN);
		batchUpdate("event_categories", "id_event_category", modifiedRecords, null);
		InterfacesDaemon.getInstance().reloadEventTypes();
	}

	@Override
	public int createEventCategory(EventCategory eventCategory) throws MetaException {
		require("createEventCategory", UserRights.ADMIN);

		Connection con = Tools.getCon();
		PreparedStatement ps = null;
		ResultSet r = null;
		String q = "";

		try {
			q = "INSERT INTO event_categories (event_category) VALUES (?)";

			ps = con.prepareStatement(q, Statement.RETURN_GENERATED_KEYS);
			int i = 1;

			ps.setString(i++, eventCategory.getEventCategory());
			LOG.debug(Tools.stripObject(ps));

			ps.executeUpdate();
			r = ps.getGeneratedKeys();
			r.next();

			int id = r.getInt(1);

			return id;
		} catch (SQLException | NullPointerException e) {
			LOG.error(Tools.stripObject(ps));
			handleInsertUpdateException(e);
			return 0;
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}

	@Override
	public ListLoadResult<MsfStateReason> getMsfStateReasons(ListLoadConfig config) throws MetaException {
		require("getMsfStateReasons", UserRights.ADMIN, UserRights.SUPERVISOR, UserRights.ANALISTA, UserRights.GESTOR);

		Connection con = Tools.getCon();
		Statement s = null;
		ResultSet r = null;
		String q = "";

		try {
			q = "SELECT * FROM msf_state_reasons";
			if (config != null) {
				String sortField = config.getSortField();
				if (sortField != null) {
					q += " ORDER BY " + sortField;
					if (config.getSortDir().equals(SortDir.DESC))
						q += " DESC";
				}
			}
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			List<MsfStateReason> reasons = new ArrayList<MsfStateReason>();
			while (r.next()) {
				MsfStateReason reason = new MsfStateReason();
				reason.setId(r.getInt("id_msf_state_reason"));
				reason.setTypeId(r.getInt("id_msf_state_reason_type"));
				reason.setName(r.getString("msf_state_reason"));
				reasons.add(reason);
			}
			return new BaseListLoadResult<MsfStateReason>(reasons);
		} catch (SQLException e) {
			LOG.error(q, e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	@Override
	public void deleteMsfStateReason(int id) throws MetaException {
		require("deleteMsfStateReason", UserRights.ADMIN);
		deleteRecord("msf_state_reasons", "id_msf_state_reason", id);
	}

	@Override
	public void updateMsfStateReason(List<RecordChange> modifiedRecords) throws MetaException {
		require("updateMsfStateReason", UserRights.ADMIN);
		batchUpdate("msf_state_reasons", "id_msf_state_reason", modifiedRecords, null);
		InterfacesDaemon.getInstance().reloadEventTypes();
	}

	@Override
	public int createMsfStateReason(MsfStateReason reason) throws MetaException {
		require("createMsfStateReason", UserRights.ADMIN);

		Connection con = Tools.getCon();
		PreparedStatement ps = null;
		ResultSet r = null;
		String q = "";

		try {
			q = "INSERT INTO msf_state_reasons (id_msf_state_reason_type, msf_state_reason) VALUES (?,?)";

			ps = con.prepareStatement(q, Statement.RETURN_GENERATED_KEYS);
			int i = 1;

			ps.setInt(i++, reason.getTypeId());
			ps.setString(i++, reason.getName());
			LOG.debug(Tools.stripObject(ps));

			ps.executeUpdate();
			r = ps.getGeneratedKeys();
			r.next();

			int id = r.getInt(1);

			return id;
		} catch (SQLException | NullPointerException e) {
			LOG.error(Tools.stripObject(ps));
			handleInsertUpdateException(e);
			return 0;
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}

	@Override
	public TreeFolder getTreeEventTypes() throws MetaException {
		Connection con = Tools.getCon();
		Statement s = null;
		ResultSet r = null;
		String q = "";

		try {
			q = "SELECT * FROM view_event_categories";
			if (getUserFromSession().getIdUserRights() != UserRights.ADMIN.getId()) {
				q += " WHERE " + getUserEventTypesFilter();
			}
			if (!SystemBootstrap.settings.isRfid()) {
				if (q.contains("WHERE")) {
					q += " AND id_event_type <> 0";
				} else {
					q += " WHERE id_event_type <> 0";
				}
			}

			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			TreeFolder root = new TreeFolder("root");
			int idCategory = 0;
			TreeFolder category = null;
			while (r.next()) {
				if (r.getInt("id_event_category") != idCategory) {
					idCategory = r.getInt("id_event_category");
					category = new TreeFolder(r.getString("event_category"));
					category.set("id", idCategory);
					root.add(category);
				}
				TreeFolder event = new TreeFolder(r.getString("event_type"));
				event.set("id", r.getInt("id_event_type"));
				event.set("event_type", r.getString("event_type"));
				category.add(event);
			}
			return root;
		} catch (SQLException e) {
			LOG.error(q, e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	@Override
	public FilterData getFilterData() throws MetaException {
		require("getFilterData", UserRights.all());
		FilterData data = new FilterData();
		data.beds = getBeds();
		data.eventTypes = getTreeEventTypes();
		data.eventCategories = getKeyValueList("event_categories", "id_event_category", "event_category");
		data.sectors = getKeyValueList("sectors", "id_sector", "sector");
		data.logins = getKeyValueList("view_registrations", "id_staff_member", "staff_member", "transport=true");
		data.staffGroups = getKeyValueList("staff_groups", "id_staff_group", "staff_group");
		data.transportGroups = getKeyValueList("staff_groups", "id_staff_group", "staff_group",
				"id_staff_group_type=1");
		return data;
	}

	@Override
	public void deleteBuilding(int id) throws MetaException {
		require("deleteBuilding", UserRights.ADMIN);
		deleteRecord("buildings", "id_building", id);
		InterfacesDaemon.getInstance().reloadBeds();
	}

	@Override
	public List<KeyValueModel> getWings(List<Integer> buildingIds) throws MetaException {
		require("getWings", UserRights.ADMIN, UserRights.SUPERVISOR, UserRights.ANALISTA);

		Connection con = Tools.getCon();
		Statement s = null;
		ResultSet r = null;
		String q = "";

		try {
			q = "SELECT * FROM view_wings";
			if (!buildingIds.isEmpty()) {
				q += " WHERE id_building IN (" + buildingIds.toString().replaceAll("\\[|\\]", "") + ")";
			}
			q += " ORDER BY wing";
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			List<KeyValueModel> wings = new ArrayList<KeyValueModel>();
			while (r.next()) {
				wings.add(new KeyValueModel(r.getInt("id_wing"), r.getString("wing")));
			}
			return wings;
		} catch (SQLException e) {
			LOG.error(q, e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	@Override
	public List<ModelData> getCleaningAvg(GraphFilter filter) throws MetaException {
		require("getCleaningAvg", UserRights.all());

		Connection con = Tools.getCon();
		Statement s = null;
		ResultSet r = null;
		String q = "";

		try {
			long d0 = DateUtils.getMidnightEpoch(filter.d0);
			long d1 = DateUtils.getLastSecondEpoch(filter.d1);
			int min = 600; // 10min
			int max = 9000; // 150min
			q = "SELECT " +
					"building," +
					"wing," +
					"COUNT(*) AS 'count'," +
					"AVG(total_time) AS 'avg'," +
					"MIN(total_time) AS 'min'," +
					"MAX(total_time) AS 'max'" +
					" FROM view_events a" +
					" INNER JOIN event_types b ON a.id_event_type = b.id_event_type" +
					" WHERE b.id_mv_event=" + ServiceEvents.LIMPEZA.id +
					" AND IFNULL(cancel_reason,'') <> 'TIMEOUT'" +
					" AND t0 BETWEEN " + d0 + " AND " + d1 +
					" AND total_time BETWEEN " + min + " AND " + max;
			if (!filter.bedFilter.isEmpty()) {
				q += " AND " + filter.bedFilter;
			}
			q += " GROUP BY building, wing";
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			List<ModelData> values = new ArrayList<ModelData>();
			while (r.next()) {
				ModelData value = new BaseModel();
				value.set("building", r.getString("building"));
				value.set("wing", r.getString("wing"));
				value.set("count", r.getInt("count"));
				value.set("min", r.getInt("min"));
				value.set("max", r.getInt("max"));
				value.set("avg", r.getDouble("avg"));
				values.add(value);
			}
			return values;
		} catch (SQLException e) {
			LOG.error(q, e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	@Override
	public String getReportFile(ExportTypes type, ExportSettings settings, GraphFilter filter) throws MetaException {
		long d0 = DateUtils.getMidnightEpoch(filter.d0);
		long d1 = DateUtils.getLastSecondEpoch(filter.d1);
		String q;
		switch (type) {
			case CLEANING_AVG:
				int min = 600; // 10min
				int max = 9000; // 150min
				q = "SELECT " +
						"building," +
						"wing," +
						"COUNT(*) AS 'count'," +
						"CONCAT('', SEC_TO_TIME(ROUND(AVG(total_time),0))) AS 'avg', " +
						"CONCAT('', SEC_TO_TIME(MIN(total_time))) AS 'min', " +
						"CONCAT('', SEC_TO_TIME(MAX(total_time))) AS 'max', " +
						"ROUND(AVG(total_time),0) AS avg_secs," +
						"MIN(total_time) AS min_secs," +
						"MAX(total_time) AS max_secs " +
						" FROM view_events a" +
						" INNER JOIN event_types b ON a.id_event_type = b.id_event_type" +
						" WHERE b.id_mv_event=" + ServiceEvents.LIMPEZA.id +
						" AND IFNULL(cancel_reason,'') <> 'TIMEOUT'" +
						" AND t0 BETWEEN " + d0 + " AND " + d1 +
						" AND total_time BETWEEN " + min + " AND " + max;

				if (!filter.bedFilter.isEmpty()) {
					q += " AND " + filter.bedFilter;
				}
				q += " GROUP BY building,wing WITH ROLLUP";

				if (settings == null) {
					return getPdf(null, ExportTypes.CLEANING_AVG,
							new String[] { "Unidade", "Ala", "Limpezas", "Tempo mínimo", "Tempo máximo",
									"Tempo médio" },
							new String[] { "building", "wing", "count", "min", "max", "avg" },
							q,
							new ExportFormatter() {
								@Override
								public String formatField(String field, ResultSet r) {
									try {
										if (r.getString("building") == null && r.getString("wing") == null) {
											if (field.equals("building")) {
												return "<span style=\"font-weight: bold\">Total</span>";
											} else if (field.equals("wing")) {
												return "";
											} else {
												return "<span style=\"font-weight: bold\">" + r.getString(field)
														+ "</span>";
											}
										} else if (r.getString("wing") == null) {
											if (field.equals("building")) {
												return "<span style=\"font-weight: bold\">" + "Total "
														+ r.getString(field) + "</span>";
											} else if (field.equals("wing")) {
												return "";
											} else {
												return "<span style=\"font-weight: bold\">" + r.getString(field)
														+ "</span>";
											}
										} else {
											return r.getString(field);
										}
									} catch (SQLException e) {
										return e.getMessage();
									}
								}
							});
				} else {
					return getTsv(null, settings.export, settings.format,
							new String[] { "Unidade", "Ala", "Limpezas", "Tempo mínimo", "Tempo máximo", "Tempo médio",
									"Mínimo (s)", "Máximo (s)", "Média (s)" },
							new String[] { "building", "wing", "count", "min", "max", "avg", "min_secs", "max_secs",
									"avg_secs" },
							q,
							null);
				}
			default:
				return null;
		}
	}

	private String generateRegExp(String field, String table) throws MetaException {
		Connection con = null;
		Statement s = null;
		ResultSet r = null;
		try {
			con = Tools.getCon();
			s = con.createStatement();
			String q = String.format("SELECT DISTINCT(%s) FROM %s WHERE %s IS NOT NULL", field, table, field);
			r = s.executeQuery(q);
			List<String> words = new ArrayList<String>();
			while (r.next()) {
				words.add(r.getString(field));
			}
			final Word word = WordHierarchyBuilder.createWordTree(words);
			final RegexWordProcessor wp = new RegexWordProcessor();
			word.processAll(wp);

			return wp.getResult();
		} catch (Exception e) {
			LOG.error("generateRegExp", e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	@Override
	public String generateRegExp(List<String> args) throws MetaException {
		// FIXME
		String wings = null;
		String rooms = null;
		String beds = null;
		for (String arg : args) {
			if ("wings".equals(arg)) {
				wings = generateRegExp("r4", "wings");
			} else if ("rooms".equals(arg)) {
				rooms = generateRegExp("r4", "rooms");
			} else if ("beds".equals(arg)) {
				beds = generateRegExp("r4", "beds");
			}
		}

		if (wings == null) {
			throw new MetaException("Nenhuma ala gerada");
		} else if (rooms == null && beds == null) {
			return String.format("^(%s)(.*?)(?:\\:(.*?))?\\s(.*)$", wings);
		} else if (beds == null) {
			if (rooms == null)
				throw new MetaException("Argumentos incorretos");
			return String.format("^(%s)(%s)(?:\\:(.*?))?\\s(.*)$",
					wings, rooms);
		} else if (rooms == null) {
			return String.format("^(%s)(.*?)(?:\\:(%s))?\\s(.*)$",
					wings, beds);
		} else {
			return String.format("^(%s)(%s)(?:\\:(%s))?\\s(.*)$",
					wings, rooms, beds);
		}
	}

	@Override
	public void generateEvent(Integer bedId, Integer eventTypeId) throws MetaException {
		User user = require("generateEvent", UserRights.ADMIN, UserRights.SUPERVISOR, UserRights.ANALISTA,
				UserRights.GESTOR);
		EventsDaemon el = EventsDaemon.getInstance();
		InterfacesDaemon ic = InterfacesDaemon.getInstance();
		if (null == el.eventReceived(EventSources.WEB, user.getLogin(), ic.getEventById(eventTypeId),
				ic.getBed(bedId))) {
			throw new MetaException("Não foi possível gerar o evento");
		}
	}

	@Override
	public void finishEvent(Integer bedId, Integer eventTypeId) throws MetaException {
		User user = require("finishEvent", UserRights.ADMIN, UserRights.SUPERVISOR, UserRights.ANALISTA,
				UserRights.GESTOR);
		EventsDaemon el = EventsDaemon.getInstance();
		EventItem e = el.getEvent(eventTypeId, bedId);
		if (e == null) {
			throw new MetaException("Evento já finalizado");
		}
		EventType chainedEvent = el.getChainedEvent(e);
		if (!el.finished(EventSources.WEB, user.getLogin(), eventTypeId, bedId, chainedEvent)) {
			throw new MetaException("Não foi possível finalizar o evento");
		}
	}

	@Override
	public BedSetupData getBedSetup() throws MetaException {
		require("getBedSetup", UserRights.ADMIN, UserRights.ANALISTA, UserRights.SUPERVISOR);

		Connection con = Tools.getCon();
		Statement s = null;
		ResultSet r = null;
		try {
			BaseTreeModel root = new BaseTreeModel();
			root.set("name", "");
			root.set("type", "root");

			String q = "SELECT " +
					"a.*," +
					"b.id_wing," +
					"b.wing," +
					"b.r4 AS r4_wing," +
					"b.r5_ext AS r5_ext_wing," +
					"c.id_room," +
					"c.room," +
					"c.r4 AS r4_room," +
					"c.r5_ext AS r5_ext_room," +
					"d.id_bed," +
					"d.bed," +
					"d.r4," +
					"d.r5_ext," +
					"d.extension," +
					"d.id_mv_bed," +
					"d.hl7," +
					"d.id_reader," +
					"d.id_sector," +
					"d.smart_hospitality," +
					"d.transport_max_time," +
					"CONCAT(e.interface, '/', e.reader) AS reader," +
					"f.id_surgical_center," +
					"f.surgical_center," +
					"(SELECT GROUP_CONCAT(id_centrak_monitor) FROM bed_centrak_monitors WHERE id_bed=d.id_bed) AS centrak_monitors "
					+
					"FROM buildings a " +
					"LEFT JOIN wings b ON a.id_building = b.id_building " +
					"LEFT JOIN rooms c ON b.id_wing = c.id_wing " +
					"LEFT JOIN beds d ON c.id_room = d.id_room " +
					"LEFT JOIN view_readers e ON d.id_reader = e.id_reader " +
					"LEFT JOIN surgical_centers f ON f.id_surgical_center=d.id_surgical_center " +
					"ORDER BY id_building , id_wing , id_room , id_bed;";
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			int b = 0;
			Integer wid = null, rid = null, bid = null, tid = null;
			BaseTreeModel building = null, wing = null, room = null, bed = null;
			while (r.next()) {
				tid = r.getInt("id_building");
				if (b != tid) {
					b = tid;
					building = new BaseTreeModel();
					building.set("id", b);
					building.set("name", r.getString("building"));
					building.set("type", "b");
					root.add(building);
				}
				tid = (Integer) r.getObject("id_wing");
				if (tid == null) {
					wid = rid = bid = null;
					continue;
				} else if (!tid.equals(wid)) {
					wid = tid;
					wing = new BaseTreeModel();
					wing.set("id", wid);
					wing.set("name", r.getString("wing"));
					wing.set("r4", r.getString("r4_wing"));
					wing.set("r5_ext", r.getString("r5_ext_wing"));
					wing.set("type", "w");
					building.add(wing);
				}

				tid = (Integer) r.getObject("id_room");
				if (tid == null) {
					rid = bid = null;
					continue;
				} else if (!tid.equals(rid)) {
					rid = tid;
					room = new BaseTreeModel();
					room.set("id", rid);
					room.set("name", r.getString("room"));
					room.set("r4", r.getString("r4_room"));
					room.set("r5_ext", r.getString("r5_ext_room"));
					room.set("type", "r");
					wing.add(room);
				}

				tid = (Integer) r.getObject("id_bed");
				if (tid == null) {
					bid = null;
					continue;
				} else if (!tid.equals(bid)) {
					bid = tid;
					bed = new BaseTreeModel();
					bed.set("id", bid);
					bed.set("name", r.getString("bed"));
					bed.set("r4", r.getString("r4"));
					bed.set("r5_ext", r.getString("r5_ext"));
					bed.set("extension", r.getString("extension"));
					bed.set("id_mv_bed", r.getString("id_mv_bed"));
					bed.set("hl7", r.getString("hl7"));
					bed.set("id_reader", (Integer) r.getObject("id_reader"));
					bed.set("reader", r.getString("reader"));
					bed.set("id_sector", (Integer) r.getObject("id_sector"));
					bed.set("smart_hospitality", r.getString("smart_hospitality"));
					bed.set("transport_max_time", r.getInt("transport_max_time"));
					bed.set("id_surgical_center", (Integer) r.getObject("id_surgical_center"));
					bed.set("surgical_center", r.getString("surgical_center"));
					bed.set("centrak_monitors", r.getString("centrak_monitors"));
					bed.set("type", "");
					room.add(bed);
				}
			}

			BedSetupData bs = new BedSetupData();
			bs.sectors = getKeyValueList("sectors");
			bs.surgicalSuits = getKeyValueList("surgical_centers");
			bs.centrakMonitors = getKeyValueList("centrak_monitors");
			bs.tree = root;
			return bs;
		} catch (SQLException e) {
			LOG.error("getBedSetup", e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	@Override
	public BaseTreeModel createBuilding() throws MetaException {
		require("createBuilding", UserRights.ADMIN);

		Connection con = Tools.getCon();
		CallableStatement cs = null;
		ResultSet r = null;

		try {
			cs = con.prepareCall("{CALL addBuilding()}");
			LOG.debug(Tools.stripObject(cs));
			r = cs.executeQuery();
			r.next();
			BaseTreeModel building = new BaseTreeModel();
			building.set("type", "b");
			building.set("id", r.getInt("id_building"));
			building.set("name", r.getString("building"));

			BaseTreeModel wing = new BaseTreeModel();
			wing.set("type", "w");
			wing.set("id", r.getInt("id_wing"));
			wing.set("name", r.getString("wing"));
			building.add(wing);

			BaseTreeModel room = new BaseTreeModel();
			room.set("type", "r");
			room.set("id", r.getInt("id_room"));
			room.set("name", r.getString("room"));
			wing.add(room);

			BaseTreeModel bed = new BaseTreeModel();
			bed.set("type", "");
			bed.set("id", r.getInt("id_bed"));
			bed.set("name", r.getString("bed"));
			room.add(bed);

			InterfacesDaemon.getInstance().reloadBeds();

			return building;
		} catch (SQLException | NullPointerException e) {
			LOG.error(Tools.stripObject(cs), e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, cs, r);
		}
	}

	@Override
	public BaseTreeModel createWing(int buildingId) throws MetaException {
		require("createWing", UserRights.ADMIN);

		Connection con = Tools.getCon();
		CallableStatement cs = null;
		ResultSet r = null;

		try {
			cs = con.prepareCall("{CALL addWing(?)}");
			cs.setInt(1, buildingId);
			LOG.debug(Tools.stripObject(cs));
			r = cs.executeQuery();
			r.next();

			BaseTreeModel wing = new BaseTreeModel();
			wing.set("type", "w");
			wing.set("id", r.getInt("id_wing"));
			wing.set("name", r.getString("wing"));

			BaseTreeModel room = new BaseTreeModel();
			room.set("type", "r");
			room.set("id", r.getInt("id_room"));
			room.set("name", r.getString("room"));
			wing.add(room);

			BaseTreeModel bed = new BaseTreeModel();
			bed.set("type", "");
			bed.set("id", r.getInt("id_bed"));
			bed.set("name", r.getString("bed"));
			room.add(bed);

			InterfacesDaemon.getInstance().reloadBeds();

			return wing;
		} catch (SQLException | NullPointerException e) {
			LOG.error(Tools.stripObject(cs), e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, cs, r);
		}
	}

	@Override
	public BaseTreeModel createRoom(int wingId) throws MetaException {
		require("createRoom", UserRights.ADMIN);

		Connection con = Tools.getCon();
		CallableStatement cs = null;
		ResultSet r = null;

		try {
			cs = con.prepareCall("{CALL addRoom(?)}");
			cs.setInt(1, wingId);
			LOG.debug(Tools.stripObject(cs));
			r = cs.executeQuery();
			r.next();

			BaseTreeModel room = new BaseTreeModel();
			room.set("type", "r");
			room.set("id", r.getInt("id_room"));
			room.set("name", r.getString("room"));

			BaseTreeModel bed = new BaseTreeModel();
			bed.set("type", "");
			bed.set("id", r.getInt("id_bed"));
			bed.set("name", r.getString("bed"));
			room.add(bed);

			InterfacesDaemon.getInstance().reloadBeds();

			return room;
		} catch (SQLException | NullPointerException e) {
			LOG.error(Tools.stripObject(cs), e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, cs, r);
		}
	}

	@Override
	public BaseTreeModel createBed(int roomId) throws MetaException {
		require("createBed", UserRights.ADMIN);

		Connection con = Tools.getCon();
		CallableStatement cs = null;
		ResultSet r = null;

		try {
			cs = con.prepareCall("{CALL addBed(?)}");
			cs.setInt(1, roomId);
			LOG.debug(Tools.stripObject(cs));
			r = cs.executeQuery();
			r.next();

			BaseTreeModel bed = new BaseTreeModel();
			bed.set("type", "");
			bed.set("id", r.getInt("id_bed"));
			bed.set("name", r.getString("bed"));

			InterfacesDaemon.getInstance().reloadBeds();

			return bed;
		} catch (SQLException | NullPointerException e) {
			LOG.error(Tools.stripObject(cs), e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, cs, r);
		}
	}

	@Override
	public void updateBedSetup(List<RecordChange> modifiedRecords) throws MetaException {
		require("updateBedSetup", UserRights.ADMIN);
		Connection con = Tools.getCon();
		PreparedStatement ps = null;
		try {
			con.setAutoCommit(false);
			for (RecordChange r : modifiedRecords) {
				ps = con.prepareStatement(String.format("UPDATE %s SET %s=? WHERE %s=?", r.table, r.field, r.pk));
				ps.setInt(2, r.id);

				if (r.type == BasicTypes.STRING) {
					ps.setString(1, (String) r.stringValue);
				} else if (r.type == BasicTypes.INTEGER) {
					ps.setObject(1, r.intValue, Types.INTEGER);
				} else if (r.type == BasicTypes.DATE) {
					java.sql.Date date = java.sql.Date.valueOf(r.dateValueString);
					ps.setDate(1, date);
				} else if (r.type == BasicTypes.DOUBLE) {
					ps.setObject(1, r.doubleValue, Types.DOUBLE);
				} else if (r.type == BasicTypes.LONG) {
					ps.setObject(1, r.longValue, Types.BIGINT);
				} else {
					ps.setObject(1, r.boolValue, Types.BOOLEAN);
				}
				LOG.debug(Tools.stripObject(ps));
				ps.executeUpdate();
				ps.close();
				ps = null;
			}
			con.commit();

			InterfacesDaemon.getInstance().reloadBeds();
		} catch (SQLException e) {
			try {
				con.rollback();
			} catch (Exception se) {
			}
			LOG.error(Tools.stripObject(ps), e);
			handleInsertUpdateException(e);
		} finally {
			DbUtils.closeQuietly(con, ps, null);
		}
	}

	@Override
	public void createReaderInterface(ReaderInterface iface) throws MetaException {
		require("createReaderInterface", UserRights.ADMIN);
		Connection con = Tools.getCon();
		PreparedStatement ps = null;

		try {
			ps = con.prepareStatement("INSERT INTO reader_interfaces (interface, settings) VALUES (?,?)");
			ps.setString(1, iface.getInterface());
			ps.setString(2, iface.getSettings());
			ps.executeUpdate();

			InterfacesDaemon.getInstance().reloadReaderInterfaces();
		} catch (SQLException e) {
			LOG.error("createReaderInterface", e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, ps, null);
		}
	}

	@Override
	public void updateReaderInterface(ReaderInterface iface) throws MetaException {
		require("updateReaderInterface", UserRights.ADMIN);
		Connection con = Tools.getCon();
		PreparedStatement ps = null;

		try {
			ps = con.prepareStatement("UPDATE reader_interfaces SET interface=?, settings=? WHERE id_interface=?");
			ps.setString(1, iface.getInterface());
			ps.setString(2, iface.getSettings());
			ps.setInt(3, iface.getIdInterface());
			ps.executeUpdate();

			InterfacesDaemon.getInstance().reloadReaderInterfaces();
		} catch (SQLException e) {
			LOG.error("updateTapPagingTerminalInterface", e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, ps, null);
		}
	}

	@Override
	public void deleteReaderInterface(int id) throws MetaException {
		require("deleteReaderInterface", UserRights.ADMIN);
		deleteRecord("reader_interfaces", "id_interface", id);

		InterfacesDaemon.getInstance().reloadReaderInterfaces();
	}

	@Override
	public ListLoadResult<Reader> getReaders(ListLoadConfig config, Integer interfaceId) throws MetaException {
		require("getReaders", UserRights.ADMIN);

		Connection con = Tools.getCon();
		Statement s = null;
		ResultSet r = null;
		String q = "";

		try {
			q = "SELECT * FROM readers WHERE id_interface=" + interfaceId;
			String sortField = config.getSortField();
			if (sortField != null) {
				q += " ORDER BY " + sortField;
				if (config.getSortDir().equals(SortDir.DESC))
					q += " DESC";
			}
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			List<Reader> Readers = new ArrayList<Reader>();
			while (r.next()) {
				Reader addr = new Reader();
				addr.setIdReader(r.getInt("id_reader"));
				addr.setIdInterface(r.getInt("id_interface"));
				addr.setAddress(r.getInt("address"));
				addr.setReader(r.getString("reader"));
				addr.setRauland(r.getString("rauland"));
				Readers.add(addr);
			}
			return new BaseListLoadResult<Reader>(Readers);
		} catch (SQLException e) {
			LOG.error(q, e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	@Override
	public TreeFolder getReaders() throws MetaException {
		require("getReaders", UserRights.ADMIN);

		Connection con = Tools.getCon();
		Statement s = null;
		ResultSet r = null;
		String q = "";

		try {
			q = "SELECT * FROM view_readers order BY interface, reader";
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			TreeFolder root = new TreeFolder("root");
			int idInterface = 0;
			TreeFolder iface = null;
			while (r.next()) {
				if (r.getInt("id_interface") != idInterface) {
					idInterface = r.getInt("id_interface");
					iface = new TreeFolder(r.getString("interface"));
					iface.set("id", idInterface);
					root.add(iface);
				}
				TreeFolder reader = new TreeFolder(r.getString("reader"));
				reader.set("id", r.getInt("id_reader"));
				iface.add(reader);
			}
			return root;
		} catch (SQLException e) {
			LOG.error(q, e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	@Override
	public void deleteReader(int id) throws MetaException {
		require("deleteReader", UserRights.ADMIN);
		deleteRecord("readers", "id_reader", id);

		InterfacesDaemon.getInstance().reloadReaderInterfaces();
	}

	@Override
	public void updateReaders(List<RecordChange> modifiedRecords) throws MetaException {
		require("updateReaders", UserRights.ADMIN);
		batchUpdate("readers", "id_reader", modifiedRecords, null);

		InterfacesDaemon.getInstance().reloadReaderInterfaces();
	}

	@Override
	public int createReader(Reader reader) throws MetaException {
		require("createReader", UserRights.ADMIN);

		Connection con = Tools.getCon();
		PreparedStatement ps = null;
		ResultSet r = null;
		String q = "";

		try {
			q = "INSERT INTO readers " +
					"(id_interface, address, reader, rauland) " +
					"VALUES (?,?,?,?)";

			ps = con.prepareStatement(q, Statement.RETURN_GENERATED_KEYS);
			int i = 1;

			ps.setInt(i++, reader.getIdInterface());
			ps.setInt(i++, reader.getAddress());
			ps.setString(i++, reader.getReader());
			ps.setString(i++, reader.getRauland());
			LOG.debug(Tools.stripObject(ps));

			ps.executeUpdate();
			r = ps.getGeneratedKeys();
			r.next();

			int id = r.getInt(1);

			InterfacesDaemon.getInstance().reloadReaderInterfaces();

			return id;

		} catch (SQLException | NullPointerException e) {
			LOG.error(Tools.stripObject(ps));
			handleInsertUpdateException(e);
			return 0;
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}

	@Override
	public PagingLoadResult<Badge> getBadges(FilterPagingLoadConfig config) throws MetaException {
		require("getBadges", UserRights.ADMIN, UserRights.AUXILIAR);

		Connection con = Tools.getCon();
		Statement s = null;
		ResultSet r = null;
		String q = "";

		try {
			int totalLength = 0;
			String where = "";

			if (config != null) {
				where = getWhereFromFilter(config.getFilterConfigs());
				q = "SELECT COUNT(*) FROM badges" + where;
				LOG.debug(q);
				s = con.createStatement();
				r = s.executeQuery(q);
				r.next();
				totalLength = r.getInt(1);

				s.close();
				s = null;
				r.close();
				r = null;
			}

			q = "SELECT * FROM badges" + where;
			if (config != null) {
				String sortField = config.getSortField();
				if (sortField != null) {
					q += " ORDER BY " + sortField;
					if (config.getSortDir().equals(SortDir.DESC))
						q += " DESC";
				}
				q += " LIMIT " + config.getOffset() + "," + config.getLimit();
			}
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			List<Badge> cards = new ArrayList<Badge>();
			while (r.next()) {
				Badge card = new Badge();
				card.setIdBadge(r.getInt("id_badge"));
				card.setBadge(r.getLong("badge"));
				card.setBadgeName(r.getString("badge_name"));
				cards.add(card);
			}

			return new BasePagingLoadResult<Badge>(cards, config == null ? 0 : config.getOffset(), totalLength);
		} catch (SQLException e) {
			LOG.error(q, e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	@Override
	public void deleteBadge(int id) throws MetaException {
		require("deleteBadge", UserRights.ADMIN, UserRights.AUXILIAR);
		deleteRecord("badges", "id_badge", id);
		InterfacesDaemon.getInstance().reloadBadges();
	}

	@Override
	public void updateBadges(List<RecordChange> modifiedRecords) throws MetaException {
		require("updateBadges", UserRights.ADMIN, UserRights.AUXILIAR);
		batchUpdate("badges", "id_badge", modifiedRecords, null);
		InterfacesDaemon.getInstance().reloadBadges();
	}

	@Override
	public int createBadge(Badge card) throws MetaException {
		require("createBadge", UserRights.ADMIN, UserRights.AUXILIAR);

		Connection con = Tools.getCon();
		PreparedStatement ps = null;
		ResultSet r = null;
		String q = "";

		try {
			q = "INSERT INTO badges " +
					"(badge, badge_name) " +
					"VALUES (?,?)";

			ps = con.prepareStatement(q, Statement.RETURN_GENERATED_KEYS);
			int i = 1;

			ps.setLong(i++, card.getBadge());
			ps.setString(i++, card.getBadgeName());
			LOG.debug(Tools.stripObject(ps));

			ps.executeUpdate();
			r = ps.getGeneratedKeys();
			r.next();

			int id = r.getInt(1);

			InterfacesDaemon.getInstance().reloadBadges();
			return id;

		} catch (SQLException | NullPointerException e) {
			LOG.error(Tools.stripObject(ps));
			handleInsertUpdateException(e);
			return 0;
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}

	@Override
	public List<List<String>> previewImportBadges(String encoding, boolean skipFirstLine) throws MetaException {
		require("previewImportBadges", UserRights.ADMIN);
		return previewImport(encoding, skipFirstLine);
	}

	@SuppressWarnings("resource")
	@Override
	public String importBadges(boolean deleteBefore, boolean skipFirstLine, boolean ignoreDuplicates, String encoding,
			int cardCol, int nameCol, String md5Pwd) throws MetaException {
		User user = require("importBadges", UserRights.ADMIN);

		Connection con = Tools.getCon();
		if (!validateImportUser(user.getLogin(), md5Pwd, con))
			return null;

		PreparedStatement ps = null;
		Statement s = null;
		String q = "INSERT " + (ignoreDuplicates ? "IGNORE" : "")
				+ " INTO badges (badge, badge_name) VALUES (?,?)";

		String delimiter = (String) getServletContext().getAttribute("delimiter");
		if (delimiter.equals(","))
			delimiter = ",(?=([^\"]*\"[^\"]*\")*[^\"]*$)";

		String fileName = SystemBootstrap.contextPath + "work/" + getThreadLocalRequest().getSession().getId();
		File file = new File(fileName);
		BufferedReader reader = null;
		int lines = 0;
		int importedLines = 0;
		int previousCount = 0;
		int skipped = 0;
		String line = null;
		try {
			con.setAutoCommit(false);
			if (deleteBefore) {
				s = con.createStatement();
				s.executeUpdate("DELETE FROM badges");
			}
			ps = con.prepareStatement(q);
			boolean pendingExecute = false;
			reader = new BufferedReader(new InputStreamReader(new FileInputStream(file), encoding));
			while (true) {
				line = reader.readLine();
				if (line == null)
					break;

				lines++;
				if (line.trim().isEmpty()) {
					continue;
				}
				String[] fields = line.split(delimiter);
				if (previousCount == 0) {
					previousCount = fields.length;
				} else if (previousCount != fields.length) {
					throw new MetaException("Erro@" + lines + ": Número de campos inconsistente");
				}

				if (skipFirstLine && lines == 1) {
					skipped = 1;
					continue;
				}

				Long card = Long.parseLong(fields[cardCol].replace("\"", "").trim());
				String userName = fields[nameCol].replace("\"", "").trim();
				userName = Normalizer.normalize(userName, Normalizer.Form.NFD);
				userName = userName.replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
				ps.setLong(1, card);
				ps.setString(2, userName);
				ps.addBatch();
				pendingExecute = true;
				if (lines % 1000 == 0) {
					int[] bres = ps.executeBatch();
					for (int i : bres) {
						if (i == 1)
							importedLines++;
					}
					pendingExecute = false;
				}
			}
			if (pendingExecute) {
				int[] bres = ps.executeBatch();
				for (int i : bres) {
					if (i == 1)
						importedLines++;
				}
			}
			con.commit();

			InterfacesDaemon.getInstance().reloadBadges();
			return "Registros importados: " + importedLines + "/" + lines;
		} catch (IOException | SQLException | NumberFormatException | IndexOutOfBoundsException e) {
			try {
				con.rollback();
			} catch (Exception se) {
			}
			LOG.error(Tools.stripObject(ps), e);
			String ename = e.getClass().getSimpleName();
			if (e instanceof BatchUpdateException) {
				int[] updateInfo = ((BatchUpdateException) e).getUpdateCounts();
				int count = 0;
				for (int i : updateInfo) {
					count++;
					if (i < 0)
						break;
				}
				throw new MetaException(ename + "@" + (skipped + importedLines + count) + ": " + e.getMessage());
			} else {
				throw new MetaException(ename + "@" + lines + ": " + e.getMessage());
			}
		} finally {
			DbUtils.closeQuietly(s);
			DbUtils.closeQuietly(con, ps, null);
		}
	}

	@Override
	public PagingLoadResult<ModelData> getAttendances(FilterPagingLoadConfig config) throws MetaException {
		require("getAttendances", UserRights.all());

		Connection con = Tools.getCon();
		Statement s = null;
		ResultSet r = null;
		String q = "";

		try {
			int totalLength = 0;
			String where = getWhereFromFilter(config.getFilterConfigs());
			q = "SELECT COUNT(*) FROM view_attendances" + where;
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);
			r.next();
			totalLength = r.getInt(1);

			s.close();
			s = null;
			r.close();
			r = null;

			q = "SELECT * FROM view_attendances" + where;
			String sortField = config.getSortField();
			if (sortField != null) {
				q += " ORDER BY " + sortField;
				if (config.getSortDir().equals(SortDir.DESC))
					q += " DESC";
			}
			q += " LIMIT " + config.getOffset() + "," + config.getLimit();
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			List<ModelData> events = new ArrayList<ModelData>();
			while (r.next()) {
				ModelData event = new BaseModel();
				event.set("id_attendance", r.getInt("id_attendance"));
				event.set("id_event", r.getInt("id_event"));
				event.set("id_exit_reason", r.getInt("id_exit_reason"));
				event.set("exit_reason", r.getString("exit_reason"));
				event.set("id_staff_member", r.getInt("id_staff_member"));
				event.set("card", r.getLong("card"));
				event.set("staff_member", r.getString("staff_member"));
				event.set("id_groups", r.getString("id_groups"));
				event.set("groups", r.getString("groups"));
				event.set("enter_epoch", r.getLong("enter_epoch"));
				event.set("exit_epoch", r.getLong("exit_epoch"));
				event.set("elapsed", r.getLong("elapsed"));
				event.set("enter_date", r.getString("enter_date"));
				event.set("exit_date", r.getString("exit_date"));
				event.set("id_event_type", r.getInt("id_event_type"));
				event.set("event_type", r.getString("event_type"));
				event.set("id_wing", r.getInt("id_wing"));
				event.set("wing", r.getString("wing"));
				event.set("room", r.getString("room"));
				event.set("bed", r.getString("bed"));
				event.set("id_event_category", r.getInt("id_event_category"));
				event.set("event_category", r.getString("event_category"));
				event.set("id_building", r.getInt("id_building"));
				event.set("building", r.getString("building"));
				event.set("id_badge", (Integer) r.getObject("id_badge"));
				event.set("badge", (Long) r.getObject("badge"));
				event.set("badge_name", r.getString("badge_name"));
				events.add(event);
			}
			return new BasePagingLoadResult<ModelData>(events, config.getOffset(), totalLength);
		} catch (SQLException e) {
			LOG.error(q, e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	@Override
	public ListLoadResult<TextCall> getTextCalls(ListLoadConfig config) throws MetaException {
		require("getTextCalls", UserRights.ADMIN);

		Connection con = Tools.getCon();
		Statement s = null;
		ResultSet r = null;
		String q = "";

		try {
			q = "SELECT * FROM text_calls";
			String sortField = config.getSortField();
			if (sortField != null) {
				q += " ORDER BY " + sortField;
				if (config.getSortDir().equals(SortDir.DESC))
					q += " DESC";
			}
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			List<TextCall> calls = new ArrayList<TextCall>();
			while (r.next()) {
				TextCall tc = new TextCall();
				tc.setTextCallId(r.getInt("id_text_call"));
				tc.setTextApplicationId(r.getInt("id_text_application"));
				tc.setTextCall(r.getString("text_call"));
				tc.setDestination(r.getString("destination"));
				tc.setArguments(r.getString("arguments"));
				calls.add(tc);
			}
			return new BaseListLoadResult<TextCall>(calls);
		} catch (SQLException e) {
			LOG.error(q, e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	@Override
	public int createTextCall(TextCall tc) throws MetaException {
		require("createTextCall", UserRights.ADMIN);

		Connection con = Tools.getCon();
		PreparedStatement ps = null;
		ResultSet r = null;
		String q = "";

		try {
			q = "INSERT INTO text_calls (id_text_application, text_call, destination, arguments) VALUES (?,?,?,?)";

			ps = con.prepareStatement(q, Statement.RETURN_GENERATED_KEYS);
			int i = 1;

			ps.setInt(i++, tc.getTextApplicationId());
			ps.setString(i++, tc.getTextCall());
			ps.setString(i++, tc.getDestination());
			ps.setString(i++, tc.getArguments());
			LOG.debug(Tools.stripObject(ps));

			ps.executeUpdate();
			r = ps.getGeneratedKeys();
			r.next();

			return r.getInt(1);

		} catch (SQLException | NullPointerException e) {
			LOG.error(Tools.stripObject(ps));
			handleInsertUpdateException(e);
			return 0;
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}

	@Override
	public void updateTextCalls(List<RecordChange> changes) throws MetaException {
		require("updateTextCalls", UserRights.ADMIN);
		batchUpdate("text_calls", "id_text_call", changes, null);
	}

	@Override
	public void deleteTextCall(int id) throws MetaException {
		require("deleteTextCall", UserRights.ADMIN);
		deleteRecord("text_calls", "id_text_call", id);
	}

	@Override
	public ListLoadResult<TextApplication> getTextApplications(ListLoadConfig config) throws MetaException {
		require("getTextApplications", UserRights.ADMIN);

		Connection con = Tools.getCon();
		Statement s = null;
		ResultSet r = null;
		String q = "";

		try {
			q = "SELECT * FROM text_applications";
			String sortField = config.getSortField();
			if (sortField != null) {
				q += " ORDER BY " + sortField;
				if (config.getSortDir().equals(SortDir.DESC))
					q += " DESC";
			}
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			List<TextApplication> applications = new ArrayList<TextApplication>();
			while (r.next()) {
				TextApplication tc = new TextApplication();
				tc.setTextApplicationId(r.getInt("id_text_application"));
				tc.setTextApplication(r.getString("text_application"));
				tc.setCode(r.getString("code"));
				applications.add(tc);
			}
			return new BaseListLoadResult<TextApplication>(applications);
		} catch (SQLException e) {
			LOG.error(q, e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	@Override
	public int createTextApplication(TextApplication ta) throws MetaException {
		require("createTextApplication", UserRights.ADMIN);

		Connection con = Tools.getCon();
		PreparedStatement ps = null;
		ResultSet r = null;
		String q = "";

		try {
			q = "INSERT INTO text_applications (text_application, code) VALUES (?,?)";

			ps = con.prepareStatement(q, Statement.RETURN_GENERATED_KEYS);
			int i = 1;

			ps.setString(i++, ta.getTextApplication());
			ps.setString(i++, ta.getCode());

			LOG.debug(Tools.stripObject(ps));

			ps.executeUpdate();
			r = ps.getGeneratedKeys();
			r.next();

			return r.getInt(1);

		} catch (SQLException | NullPointerException e) {
			LOG.error(Tools.stripObject(ps));
			handleInsertUpdateException(e);
			return 0;
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}

	@Override
	public void updateTextApplications(List<RecordChange> changes) throws MetaException {
		require("updateTextApplications", UserRights.ADMIN);
		batchUpdate("text_applications", "id_text_application", changes, null);
	}

	@Override
	public void deleteTextApplication(int id) throws MetaException {
		require("deleteTextApplication", UserRights.ADMIN);
		deleteRecord("text_applications", "id_text_application", id);
	}

	@Override
	public void doMaintenance() throws MetaException {
		require("doMaintenance", UserRights.ADMIN);
		try {
			Maintenance.doMaintenance();
		} catch (Exception e) {
			throw new MetaException(e.getMessage());
		}
	}

	@Override
	public void simulTapExpression(String expression) throws MetaException {
		require("simulTapExpression", UserRights.ADMIN);

		ListLoadResult<EventType> result = getEventTypes(null);
		for (EventType t : result.getData()) {
			if (t.getIdRauland() == null)
				continue;
			simulTapExpression(expression, t.getIdRauland());
		}
		simulTapExpression(expression, "Cancel");
		for (EventType t : result.getData()) {
			if (t.getIdRauland() == null)
				continue;
			simulTapExpression(expression, t.getIdRauland() + " Cancel");
		}
	}

	@SuppressWarnings("resource")
	private void simulTapExpression(String expression, String event) throws MetaException {
		Connection con = Tools.getCon();
		PreparedStatement ps = null;
		ResultSet r = null;
		String label = null;
		String tap = null;
		String del = SystemBootstrap.settings.isRaulandTap() ? ":" : "_";
		try {
			Pattern pattern = Pattern.compile(expression);

			ps = con.prepareStatement(
					"SELECT " +
							"CONCAT(wing, '/', room, '" + del + "', bed) AS label," +
							"CONCAT(r4_wing, r4_room, '" + del + "', r4, ' " + event + "') AS tap " +
							"FROM view_beds WHERE CONCAT(r4_wing, r4_room, '" + del + "', r4, ' " + event
							+ "') IS NOT NULL " +
							"UNION ALL " +
							"SELECT " +
							"DISTINCT(CONCAT(wing, '/', room)) AS label," +
							"CONCAT(r4_wing, r4_room, ' " + event + "') AS tap " +
							"FROM view_beds " +
							"WHERE CONCAT(r4_wing, r4_room, ' " + event + "') IS NOT NULL");
			LOG.debug(Tools.stripObject(ps));
			r = ps.executeQuery();
			while (r.next()) {
				label = r.getString("label");
				tap = r.getString("tap");
				Matcher m = pattern.matcher(tap);
				if (!m.matches()) {
					throw new MetaException(String.format("Falha ao validar mensagem: [%s] (%s)", tap, label));
				} else if (m.groupCount() != 4) {
					throw new MetaException(
							String.format("Esperados 4 grupos de captura, obtido: [%d] para mensagem: [%s] (%s)",
									m.groupCount(), tap, label));
				} else if (!event.equals(m.group(4))) {
					throw new MetaException(String.format("Esperado [%s], obtido: [%s] para mensagem: [%s] (%s)", event,
							m.group(4), tap, label));
				}
			}
		} catch (Exception e) {
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}

	@Override
	public TransportRequestData getTransportRequestData() throws MetaException {
		require("getTransportRequestData", UserRights.all());
		TransportRequestData td = new TransportRequestData();
		// td.transportReasons = getKeyValueList("transport_reasons",
		// "id_transport_reason", "transport_reason");
		// td.transportTypes = getKeyValueList("transport_types", "id_transport_type",
		// "transport_type");
		td.setup = getTransportSetup().ta;
		td.transportGroups = getKeyValueList("staff_groups", "id_staff_group", "staff_group", "id_staff_group_type=1");
		td.staffMembers = getKeyValueList("staff_members", "id_staff_member", "staff_member");
		td.transportClasses = getKeyValueList("transport_type_classes", "id_transport_type_class",
				"transport_type_class");
		td.beds = getBeds();

		Connection con = Tools.getCon();
		Statement s = null;
		ResultSet r = null;
		String q = "";

		try {
			q = "SELECT * FROM transport_precautions ORDER BY transport_precaution";
			LOG.trace(q);
			s = con.createStatement();
			r = s.executeQuery(q);
			td.transportPrecautions = new ArrayList<KeyValueModel>();
			while (r.next()) {
				KeyValueModel kvm = new KeyValueModel(r.getInt("id_transport_precaution"),
						r.getString("transport_precaution"));
				kvm.set("enabled", r.getBoolean("enabled"));
				td.transportPrecautions.add(kvm);
			}
			r.close();
			s.close();

			q = "SELECT * FROM transport_reasons ORDER BY transport_reason";
			LOG.trace(q);
			s = con.createStatement();
			r = s.executeQuery(q);
			td.transportReasons = new ArrayList<KeyValueModel>();
			while (r.next()) {
				KeyValueModel kvm = new KeyValueModel(r.getInt("id_transport_reason"), r.getString("transport_reason"));
				kvm.set("enabled", r.getBoolean("enabled"));
				kvm.set("priority", r.getInt("priority"));
				td.transportReasons.add(kvm);
			}
			r.close();
			s.close();

			q = "SELECT * FROM transport_types ORDER BY transport_type";
			LOG.trace(q);
			s = con.createStatement();
			r = s.executeQuery(q);
			td.transportTypes = new ArrayList<KeyValueModel>();
			while (r.next()) {
				KeyValueModel kvm = new KeyValueModel(r.getInt("id_transport_type"), r.getString("transport_type"));
				kvm.set("enabled", r.getBoolean("enabled"));
				kvm.set("min_members", r.getInt("min_members"));
				kvm.set("id_transport_type_class", (Integer) r.getObject("id_transport_type_class"));
				kvm.set("patient", r.getBoolean("patient"));
				td.transportTypes.add(kvm);
			}
			r.close();
			s.close();

			// if (td.setup.getGroupMode() == GroupModes.HANDSETS) {
			// q = "SELECT * FROM view_handsets WHERE id_handset IN " +
			// "(SELECT a.id_handset FROM handset_groups a "
			// + "INNER JOIN broadcast_groups b ON a.id_broadcast_group=b.id_broadcast_group
			// "
			// + "WHERE b.id_staff_group_type=1)";
			// } else {
			q = "SELECT * FROM view_handsets";
			// }
			LOG.trace(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			List<HandsetRecord> handsets = new ArrayList<HandsetRecord>();
			while (r.next()) {
				HandsetRecord handset = new HandsetRecord();
				handset.setGroups(r.getString("staff_group_list"), r.getString("staff_group_ids"),
						r.getString("staff_group_types"));
				if (!handset.isStaffGroupType(StaffGroupTypes.TRANSPORT))
					continue;
				handset.setHandsetId(r.getInt("id_handset"));
				handset.setHandset(r.getString("handset"));
				handset.setAddress(r.getString("address"));
				handset.setLoginId((Integer) r.getObject("id_staff_member"));

				handset.setCheckDate(r.getString("check_date"));
				handset.setCheckElapsed(r.getString("check_elapsed"));
				handset.setBattery((Integer) r.getObject("battery"));
				handset.setCharging((Boolean) r.getObject("charging"));
				for (int i = 0; i < 5; i++) {
					handset.setRpn(i, (String) r.getObject("rpn" + i));
					handset.setRssi(i, (Integer) r.getObject("rssi" + i));
				}
				handsets.add(handset);
			}
			td.handsets = handsets;
			td.requireHisId = "true".equals(Config.get("transport.requireHisId"));
			td.agentsFromType = "true".equals(Config.get("transport.agentsFromType"));
			td.allowChangeAgents = "true".equals(Config.get("transport.allowChangeAgents"));
			td.priorityFromReason = "true".equals(Config.get("transport.priorityFromReason"));
			td.allowChangePriority = "true".equals(Config.get("transport.allowChangePriority"));
			td.allowAgentSelect = "true".equals(Config.get("transport.allowAgentSelect"));
			td.allowSchedule = "true".equals(Config.get("transport.allowSchedule"));
			return td;
		} catch (SQLException e) {
			LOG.error(q, e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	@Override
	public Integer requestTransport(Integer transportId, HandsetTaskAction setup, TransportRequest request,
			boolean reconfigure) throws MetaException {
		User user = require("requestTransport", UserRights.all());
		if (reconfigure) {
			TransportsDaemon.getInstance().modifyTransport(transportId, request, setup);
			return 0;
		} else {
			return TransportsDaemon.getInstance().requestTransport(transportId, setup, request, EventSources.WEB,
					user.getLogin());
		}

	}

	@Override
	public List<BaseModel> getTransportList() throws MetaException {
		User user = requireFrequent("getTransportList", UserRights.all());
		return TransportsDaemon.getInstance()
				.toModelList(user.getUserRights() == UserRights.TRANSPORT_REQ ? user.getLogin() : null);
	}

	@Override
	public void cancelTransport(Integer id, String reason, String md5Pwd) throws MetaException {
		User user = require("cancelTransport", UserRights.all());
		if (reason == null && md5Pwd == null) {
			TransportsDaemon.getInstance().finishTransport(id, user.getLogin());
		} else if (validateUser(user.getLogin(), md5Pwd)) {
			TransportsDaemon.getInstance().cancelTransport(id, user.getLogin(), reason);
		}
	}

	@Override
	public PagingLoadResult<ModelData> getTransports(int hours, FilterPagingLoadConfig config) throws MetaException {
		require("getTransports", UserRights.all());

		Connection con = Tools.getCon();
		Statement s = null;
		ResultSet r = null;
		String q = "";

		try {
			int totalLength = 0;
			String where = "";
			if (hours > 0) {
				Calendar cal = Calendar.getInstance();
				cal.add(Calendar.HOUR, -hours);
				where = " WHERE t0 >= " + cal.getTimeInMillis();
			} else {
				where = getWhereFromFilter(config.getFilterConfigs(), false);
			}
			q = "SELECT COUNT(*) FROM view_transports" + where;
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);
			r.next();
			totalLength = r.getInt(1);

			s.close();
			s = null;
			r.close();
			r = null;

			q = "SELECT * FROM view_transports" + where;
			String sortField = config.getSortField();
			if (sortField != null) {
				q += " ORDER BY " + sortField;
				if (config.getSortDir().equals(SortDir.DESC))
					q += " DESC";
			}
			q += " LIMIT " + config.getOffset() + "," + config.getLimit();
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			List<ModelData> events = new ArrayList<ModelData>();
			while (r.next()) {
				ModelData event = new BaseModel();
				event.set("id_transport", r.getInt("id_transport"));
				event.set("id_patient", r.getString("id_patient"));
				event.set("patient_name", r.getString("patient_name"));
				event.set("patient_social_name", r.getString("patient_social_name"));
				event.set("requester_name", r.getString("requester_name"));
				event.set("t0", r.getLong("t0"));
				event.set("id_t0_event_source", r.getInt("id_t0_event_source"));
				event.set("t0_event_source", r.getString("t0_event_source"));
				event.set("t0_event_data", r.getString("t0_event_data"));
				event.set("t1", (Long) r.getObject("t1"));
				event.set("id_t1_event_source", (Integer) r.getObject("id_t1_event_source"));
				event.set("t1_event_source", r.getString("t1_event_source"));
				event.set("t1_event_data", r.getString("t1_event_data"));
				event.set("t2", (Long) r.getObject("t2"));
				event.set("id_t2_event_source", (Integer) r.getObject("id_t2_event_source"));
				event.set("t2_event_source", r.getString("t2_event_source"));
				event.set("t2_event_data", r.getString("t2_event_data"));
				event.set("t3", (Long) r.getObject("t3"));
				event.set("id_t3_event_source", (Integer) r.getObject("id_t3_event_source"));
				event.set("t3_event_source", r.getString("t3_event_source"));
				event.set("t3_event_data", r.getString("t3_event_data"));
				event.set("t4", (Long) r.getObject("t4"));
				event.set("id_t4_event_source", (Integer) r.getObject("id_t4_event_source"));
				event.set("t4_event_source", r.getString("t4_event_source"));
				event.set("t4_event_data", r.getString("t4_event_data"));
				event.set("id_transport_reason", r.getInt("id_transport_reason"));
				event.set("transport_reason", r.getString("transport_reason"));
				event.set("id_transport_type", r.getInt("id_transport_type"));
				event.set("transport_type", r.getString("transport_type"));
				event.set("precaution", r.getString("precaution"));
				event.set("id_building0", r.getInt("id_building0"));
				event.set("building0", r.getString("building0"));
				event.set("id_wing0", r.getInt("id_wing0"));
				event.set("wing0", r.getString("wing0"));
				event.set("room0", r.getString("room0"));
				event.set("bed0", r.getString("bed0"));
				event.set("id_sector0", (Integer) r.getObject("id_sector0"));
				event.set("sector0", r.getString("sector0"));
				event.set("id_building1", r.getInt("id_building1"));
				event.set("building1", r.getString("building1"));
				event.set("id_wing1", r.getInt("id_wing1"));
				event.set("wing1", r.getString("wing1"));
				event.set("room1", r.getString("room1"));
				event.set("bed1", r.getString("bed1"));
				event.set("id_sector1", (Integer) r.getObject("id_sector1"));
				event.set("sector1", r.getString("sector1"));
				event.set("t0_date", r.getString("t0_date"));
				event.set("t1_date", r.getString("t1_date"));
				event.set("t2_date", r.getString("t2_date"));
				event.set("t3_date", r.getString("t3_date"));
				event.set("t4_date", r.getString("t4_date"));
				event.set("allocation_time", r.getLong("allocation_time"));
				event.set("accept_time", r.getLong("accept_time"));
				event.set("response_time", r.getLong("response_time"));
				event.set("activity_time", r.getLong("activity_time"));
				event.set("total_time", r.getLong("total_time"));
				event.set("handset_attendances", r.getString("handset_attendances"));
				event.set("handsets", r.getString("handsets"));
				event.set("cancel_reason", r.getString("cancel_reason"));
				event.set("remarks", r.getString("remarks"));
				event.set("priority", r.getInt("priority"));
				event.set("id_staff_group", (Integer) r.getObject("id_staff_group"));
				event.set("staff_group", r.getString("staff_group"));
				events.add(event);
			}
			return new BasePagingLoadResult<ModelData>(events, config.getOffset(), totalLength);
		} catch (SQLException e) {
			LOG.error(q, e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	@Override
	public PagingLoadResult<ModelData> getMsfLogTransport(FilterPagingLoadConfig config) throws MetaException {
		require("getMsfLogTransport", UserRights.all());

		Connection con = Tools.getCon();
		Statement s = null;
		ResultSet r = null;
		String q = "";

		try {
			int totalLength = 0;
			String where = getWhereFromFilter(config.getFilterConfigs(), false);
			q = "SELECT COUNT(*) FROM view_msf_log2" + where;
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);
			r.next();
			totalLength = r.getInt(1);

			s.close();
			s = null;
			r.close();
			r = null;

			q = "SELECT * FROM view_msf_log2" + where;
			String sortField = config.getSortField();
			if (sortField != null) {
				q += " ORDER BY " + sortField;
				if (config.getSortDir().equals(SortDir.DESC))
					q += " DESC";
			}
			q += " LIMIT " + config.getOffset() + "," + config.getLimit();
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			List<ModelData> events = new ArrayList<ModelData>();
			while (r.next()) {
				ModelData event = new BaseModel();
				event.set("id_msf_log", r.getInt("id_msf_log"));
				event.set("id_transport", r.getInt("id_transport"));
				event.set("id_msf_state", r.getInt("id_msf_state"));
				event.set("id_handset", r.getInt("id_handset"));
				event.set("handset", r.getString("handset"));
				event.set("address", r.getString("address"));
				event.set("staff_member", r.getString("staff_member"));
				event.set("id_staff_group", (Integer) r.getObject("id_staff_group"));
				event.set("staff_group", r.getString("staff_group"));
				event.set("s0_t1", (Long) r.getObject("s0_t1"));
				event.set("s1_t1", (Long) r.getObject("s1_t1"));
				event.set("s2_t1", (Long) r.getObject("s2_t1"));
				event.set("s0_elapsed", (Long) r.getObject("s0_elapsed"));
				event.set("s1_elapsed", (Long) r.getObject("s1_elapsed"));
				event.set("s2_elapsed", (Long) r.getObject("s2_elapsed"));
				event.set("s0_date", r.getString("s0_date"));
				event.set("s1_date", r.getString("s1_date"));
				event.set("s2_date", r.getString("s2_date"));
				event.set("t0", r.getLong("t0"));
				event.set("t0_date", r.getString("t0_date"));
				event.set("msf_state", r.getString("msf_state"));
				event.set("id_transport_reason", r.getInt("id_transport_reason"));
				event.set("transport_reason", r.getString("transport_reason"));
				event.set("id_transport_type", r.getInt("id_transport_type"));
				event.set("transport_type", r.getString("transport_type"));
				event.set("id_building0", r.getInt("id_building0"));
				event.set("building0", r.getString("building0"));
				event.set("id_wing0", r.getInt("id_wing0"));
				event.set("wing0", r.getString("wing0"));
				event.set("room0", r.getString("room0"));
				event.set("bed0", r.getString("bed0"));
				event.set("sector0", r.getString("sector0"));
				event.set("id_sector0", (Integer) r.getObject("id_sector0"));
				event.set("id_building1", r.getInt("id_building1"));
				event.set("building1", r.getString("building1"));
				event.set("id_wing1", r.getInt("id_wing1"));
				event.set("wing1", r.getString("wing1"));
				event.set("room1", r.getString("room1"));
				event.set("bed1", r.getString("bed1"));
				event.set("sector1", r.getString("sector1"));
				event.set("id_sector1", (Integer) r.getObject("id_sector1"));
				event.set("id_patient", r.getString("id_patient"));
				event.set("patient_name", r.getString("patient_name"));
				event.set("requester_name", r.getString("requester_name"));
				event.set("timeout", r.getInt("timeout"));
				event.set("reject", r.getInt("reject"));
				event.set("out_of_range", r.getInt("out_of_range"));

				events.add(event);
			}
			return new BasePagingLoadResult<ModelData>(events, config.getOffset(), totalLength);
		} catch (SQLException e) {
			LOG.error(q, e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	@Override
	public ListLoadResult<ModelData> getAgents(StaffGroupTypes groupType, Integer staffGroupId, boolean filterPending)
			throws MetaException {
		if (filterPending) {
			require("getAgents", UserRights.all());
		} else {
			requireFrequent("getAgents", UserRights.all());
		}
		try {
			return new BaseListLoadResult<ModelData>(
					HandsetTaskManager.getInstance().getAgents(groupType, staffGroupId, filterPending));
		} catch (Exception e) {
			return new BaseListLoadResult<ModelData>(new ArrayList<ModelData>());
		}
	}

	@Override
	public List<Integer> getTransportGraph(int hours) throws MetaException {
		require("getTransportGraph", UserRights.all());

		Connection con = Tools.getCon();
		Statement s = null;
		ResultSet r = null;
		String q = "";

		try {
			Calendar cal = Calendar.getInstance();
			cal.add(Calendar.HOUR, -hours);

			q = "SELECT a.h, IFNULL(b.volume,0) AS volume FROM" +
					" hours  a" +
					" LEFT JOIN" +
					" (SELECT HOUR(FROM_UNIXTIME(t0 / 1000)) AS h, COUNT(*) AS volume FROM transports " +
					" WHERE t0 >= " + cal.getTimeInMillis() +
					" AND NOT ISNULL(t4)" +
					" GROUP BY h) b on a.h = b.h ORDER BY a.h";
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			List<Integer> result = new ArrayList<Integer>();
			while (r.next()) {
				result.add(r.getInt("volume"));
			}
			return result;
		} catch (SQLException e) {
			LOG.error(q, e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	@Override
	public void updateTransportData(TransportDataTypes type, List<RecordChange> changes) throws MetaException {
		require("updateTransportData", UserRights.ADMIN);
		batchUpdate(type.table, type.id, changes, null);
	}

	@Override
	public int createTransportData(TransportDataTypes type, KeyValueModel newItem) throws MetaException {
		require("createTransportData", UserRights.ADMIN);
		Connection con = Tools.getCon();
		PreparedStatement ps = null;
		ResultSet r = null;
		try {
			String q;
			if (type == TransportDataTypes.TRANSPORT_TYPES) {
				q = String.format("INSERT INTO %s (%s, enabled, min_members, id_transport_type_class) VALUES (?,?,?,?)",
						type.table, type.field);
			} else if (type == TransportDataTypes.TRANSPORT_REASONS) {
				q = String.format("INSERT INTO %s (%s, enabled, priority) VALUES (?,?,?)", type.table, type.field);
			} else {
				q = String.format("INSERT INTO %s (%s, enabled) VALUES (?,?)", type.table, type.field);
			}
			ps = con.prepareStatement(q, PreparedStatement.RETURN_GENERATED_KEYS);
			ps.setString(1, newItem.getValue());
			ps.setBoolean(2, newItem.get("enabled"));
			if (type == TransportDataTypes.TRANSPORT_TYPES) {
				ps.setInt(3, newItem.get("min_members"));
				ps.setObject(4, newItem.get("id_transport_type_class"));
			} else if (type == TransportDataTypes.TRANSPORT_REASONS) {
				ps.setInt(3, newItem.get("priority"));
			}
			LOG.debug(Tools.stripObject(ps));

			ps.executeUpdate();
			r = ps.getGeneratedKeys();
			r.next();

			return r.getInt(1);

		} catch (SQLException | NullPointerException e) {
			LOG.error(Tools.stripObject(ps));
			handleInsertUpdateException(e);
			return 0;
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}

	@Override
	public void deleteTransportData(TransportDataTypes type, int id) throws MetaException {
		require("deleteTransportData", UserRights.ADMIN);
		deleteRecord(type.table, type.id, id);
	}

	@Override
	public void saveTransportSetup(TransportSetup ts) throws MetaException {
		require("saveTransportTaskAction", UserRights.ADMIN);

		try {
			Gson gson = new Gson();
			Config.set("transport.setup", gson.toJson(ts.ta));
			Config.set("transport.scripts", gson.toJson(ts.scripts));
			Config.set("transport.prioritySeconds", ts.prioritySeconds + "");
			Config.save();
		} catch (Exception e) {
			LOG.error("saveTransportSetup", e);
			throw new MetaException(e.getMessage());
		}
	}

	@Override
	public TransportSetup getTransportSetup() throws MetaException {
		require("getTransportSetup", UserRights.all());

		TransportSetup ts = new TransportSetup();
		try {
			Gson gson = new Gson();
			ts.ta = gson.fromJson(Config.get("transport.setup"), HandsetTaskAction.class);
			ts.scripts = gson.fromJson(Config.get("transport.scripts"), new TypeToken<Map<TaskSteps, String>>() {
			}.getType());
			ts.prioritySeconds = Integer.parseInt(Config.get("transport.prioritySeconds"));
		} catch (Exception e) {
			LOG.error("getTransportSetup", e);
			throw new MetaException(e.getMessage());
		}
		return ts;
	}

	@Override
	public String testMsf(Bed bed0, Bed bed1, String transportType,
			String transportReason, HandsetRecord simulHandset,
			Integer priority, String format, String format2, HandsetScreen msf) throws MetaException {
		require("testMsf", UserRights.all());
		try {
			format = Tools.getTransportLocation(0, bed0, format);
			format = Tools.getTransportLocation(1, bed1, format);
			format = format.replace("$i", "12345678");
			format = format.replace("$r", transportReason);
			format = format.replace("$y", transportType);
			format = format.replace("$n", "Nome Paciente");
			format = format.replace("$d", "14/03/1973");
			format = format.replace("$o", "Observação transporte");
			String text = msf.getText() == null ? "" : msf.getText();
			format = format.replace("$t", text);
			msf.setText(format);

			SpectralinkRequest request = Spectralink.getInstance().sendMsg(Spectralink.PRIORITY_LOW, 0,
					Spectralink.SL_DELETE,
					0,
					simulHandset.getAddress(),
					msf.getIcon(),
					msf.getColor() | priority << 4,
					msf.getAlertTone(),
					msf.isVibrate(),
					msf.getAlertVolume(),
					format,
					"");

			format2 = Tools.getTransportLocation(0, bed0, format2);
			format2 = Tools.getTransportLocation(1, bed1, format2);
			format2 = format2.replace("$i", "12345678");
			format2 = format2.replace("$r", transportReason);
			format2 = format2.replace("$y", transportType);
			format2 = format2.replace("$n", "Nome Paciente");
			format2 = format2.replace("$d", "14/03/1973");
			format2 = format2.replace("$o", "Observação transporte");
			Spectralink.getInstance().sendSms(Spectralink.PRIORITY_LOW, 0, simulHandset.getAddress(), "", format2, 0);

			request.getResponse();
			if (request.isClear()) {
				return "Enviado";
			} else {
				return request.getError();
			}
		} catch (Exception e) {
			throw new MetaException(e.getMessage());
		}

	}

	@Override
	public String getFreeSwitchStatus() throws MetaException {
		requireFrequent("getFreeSwitchStatus", UserRights.all());
		return FreeSwitchController.getInstance().getStatus();
	}

	@Override
	public List<ModelData> getMvStatusList() throws MetaException {
		require("getMvStatusList", UserRights.ADMIN);
		IntegrationTypes type = IntegrationTypes.valueOf(Config.get("mv.type"));
		List<ModelData> list = new ArrayList<ModelData>();
		for (IntegrationCommandTypes s : IntegrationCommandTypes.values()) {
			if (s.integration != type)
				continue;
			BaseModel m = new BaseModel();
			m.set("statusLeito", s.code);
			m.set("statusLeitoDePara", s.status);
			list.add(m);
		}
		return list;
	}

	@Override
	public void resetTransport(int id) throws MetaException {
		require("resetTransport", UserRights.all());
		TransportsDaemon.getInstance().resetTransport(id);
	}

	@Override
	public KeyValueModel createSector() throws MetaException {
		require("createSector", UserRights.ADMIN);
		Connection con = Tools.getCon();
		PreparedStatement ps = null;
		ResultSet r = null;
		String newSector = "Novo setor";
		try {
			ps = con.prepareStatement("INSERT INTO sectors (sector) VALUES (?)",
					PreparedStatement.RETURN_GENERATED_KEYS);
			ps.setString(1, newSector);
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
			r = ps.getGeneratedKeys();
			r.next();
			return new KeyValueModel(r.getInt(1), newSector);
		} catch (SQLException | NullPointerException e) {
			LOG.error(Tools.stripObject(ps));
			handleInsertUpdateException(e);
			return null;
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}

	@Override
	public void deleteSector(int id) throws MetaException {
		require("deleteSector", UserRights.ADMIN);
		deleteRecord("sectors", "id_sector", id);
	}

	@Override
	public void updateSectors(List<RecordChange> modifiedRecords) throws MetaException {
		require("updateSectors", UserRights.ADMIN);
		batchUpdate("sectors", "id_sector", modifiedRecords, null);
	}

	private String getQueryFilter(String prefix, String... filters) {
		String q = "";
		List<String> list = new ArrayList<String>();
		for (String f : filters) {
			if (f == null || f.isEmpty())
				continue;
			list.add(f);
		}
		Iterator<String> it = list.iterator();
		while (it.hasNext()) {
			q += it.next();
			if (it.hasNext())
				q += " AND ";
		}
		q = q.trim();
		if (q.isEmpty())
			return "";

		return prefix + q;
	}

	@Override
	public ListLoadResult<ModelData> getTransportVolumeSeries(GraphFilter filter) throws MetaException {
		require("getTransportVolumeSeries", UserRights.all());

		Connection con = Tools.getCon();
		Statement s = null;
		ResultSet r = null;
		String q = "";

		try {
			q = "SELECT a.sector, IFNULL(b.volume,0) AS volume FROM sectors a LEFT JOIN" +
					" (SELECT id_sector0, COUNT(*) AS volume FROM view_transports x";
			if (filter.hasGroupFilter()) {
				q += " INNER JOIN (SELECT id_transport FROM view_msf_log2 WHERE " + filter.getGroupFilter() +
						" GROUP BY id_transport) y ON x.id_transport=y.id_transport";
			}
			q += getQueryFilter(" WHERE ",
					"x.t0 BETWEEN " + DateUtils.getMidnightEpoch(filter.d0) + " AND "
							+ DateUtils.getLastSecondEpoch(filter.d1),
					filter.sectorsFilter0, filter.sectorsFilter1, filter.shiftFilter) +
					" GROUP BY id_sector0) b ON a.id_sector=b.id_sector0 ORDER BY a.sector";
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			List<ModelData> series = new ArrayList<ModelData>();
			while (r.next()) {
				ModelData value = new BaseModel();
				value.set("sector", r.getString("sector"));
				value.set("volume", r.getInt("volume"));
				series.add(value);
			}
			return new BaseListLoadResult<ModelData>(series);
		} catch (SQLException e) {
			LOG.error(q, e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	@Override
	public ListLoadResult<ModelData> getTransportDailySeries(GraphFilter filter) throws MetaException {
		require("getTransportDailySeries", UserRights.all());

		Connection con = Tools.getCon();
		Statement s = null;
		ResultSet r = null;
		String q = "";

		try {
			q = "SELECT t0_day," +
					"SUM(IF(shift = 0, 1, 0)) AS 'day'," +
					"SUM(IF(shift = 1, 1, 0)) AS 'night'," +
					"COUNT(*) AS 'total'" +
					" FROM view_transports x";
			if (filter.hasGroupFilter()) {
				q += " INNER JOIN (SELECT id_transport FROM view_msf_log2 WHERE " + filter.getGroupFilter() +
						" GROUP BY id_transport) y ON x.id_transport=y.id_transport";
			}
			q += getQueryFilter(" WHERE ",
					"x.t0 BETWEEN " + DateUtils.getMidnightEpoch(filter.d0) + " AND "
							+ DateUtils.getLastSecondEpoch(filter.d1),
					filter.sectorsFilter0, filter.sectorsFilter1, filter.shiftFilter) +
					" GROUP BY t0_day" +
					" ORDER BY STR_TO_DATE(t0_day, '%d/%m/%Y') ASC";
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			List<ModelData> series = new ArrayList<ModelData>();
			while (r.next()) {
				ModelData value = new BaseModel();
				value.set("date", r.getString("t0_day"));
				value.set("day", r.getInt("day"));
				value.set("night", r.getInt("night"));
				value.set("total", r.getInt("total"));
				series.add(value);
			}
			return new BaseListLoadResult<ModelData>(series);
		} catch (SQLException e) {
			LOG.error(q, e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	@Override
	public ListLoadResult<ModelData> getTransportStatusSeries(GraphFilter filter) throws MetaException {
		require("getTransportStatusSeries", UserRights.all());

		Connection con = Tools.getCon();
		Statement s = null;
		ResultSet r = null;
		String q = "";

		try {
			q = "SELECT " +
					"SUM(IF(id_t4_event_source = 4 AND cancel_reason <> 'REINÍCIO', 1, 0)) AS 'total_canceled'," +
					"SUM(IF(cancel_reason = 'REINÍCIO', 1, 0)) AS 'total_maintenance'," +
					"SUM(IF(id_t4_event_source = 6, 1, 0)) AS 'total_handsets'," +
					"SUM(IF(id_t4_event_source = 4 AND ISNULL(cancel_reason), 1, 0)) AS 'total_web'," +
					"COUNT(*) AS 'total_total'," +
					"SUM(IF(shift=0 AND id_t4_event_source = 4 AND cancel_reason <> 'REINÍCIO', 1, 0)) AS 'day_canceled',"
					+
					"SUM(IF(shift=0 AND cancel_reason = 'REINÍCIO', 1, 0)) AS 'day_maintenance'," +
					"SUM(IF(shift=0 AND id_t4_event_source = 6, 1, 0)) AS 'day_handsets'," +
					"SUM(IF(shift=0 AND id_t4_event_source = 4 AND ISNULL(cancel_reason), 1, 0)) AS 'day_web'," +
					"SUM(IF(shift=0, 1, 0)) AS 'day_total'," +
					"SUM(IF(shift=1 AND id_t4_event_source = 4 AND cancel_reason <> 'REINÍCIO', 1, 0)) AS 'night_canceled',"
					+
					"SUM(IF(shift=1 AND cancel_reason = 'REINÍCIO', 1, 0)) AS 'night_maintenance'," +
					"SUM(IF(shift=1 AND id_t4_event_source = 6, 1, 0)) AS 'night_handsets'," +
					"SUM(IF(shift=1 AND id_t4_event_source = 4 AND ISNULL(cancel_reason), 1, 0)) AS 'night_web'," +
					"SUM(IF(shift=1, 1, 0)) AS 'night_total' " +
					"FROM view_transports x";
			if (filter.hasGroupFilter()) {
				q += " INNER JOIN (SELECT id_transport FROM view_msf_log2 WHERE " + filter.getGroupFilter() +
						" GROUP BY id_transport) y ON x.id_transport=y.id_transport";
			}
			q += getQueryFilter(" WHERE ",
					"x.t0 BETWEEN " + DateUtils.getMidnightEpoch(filter.d0) + " AND "
							+ DateUtils.getLastSecondEpoch(filter.d1),
					filter.sectorsFilter0, filter.sectorsFilter1, filter.shiftFilter);
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);
			String[] prefixes = { "total", "day", "night" };
			List<ModelData> list = new ArrayList<ModelData>();
			r.next();
			for (String prefix : prefixes) {
				ModelData value = new BaseModel();
				value.set("Cancelados", r.getInt(prefix + "_canceled"));
				value.set("Manutenção", r.getInt(prefix + "_maintenance"));
				value.set("Finalizados ramais", r.getInt(prefix + "_handsets"));
				value.set("Finalizados WEB", r.getInt(prefix + "_web"));
				value.set("Total", r.getInt(prefix + "_total"));
				list.add(value);
			}
			return new BaseListLoadResult<ModelData>(list);
		} catch (SQLException e) {
			LOG.error(q, e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	@Override
	public ListLoadResult<ModelData> getTransportPerformanceSeries(GraphFilter filter) throws MetaException {
		require("getTransportPerformanceSeries", UserRights.all());
		Connection con = Tools.getCon();
		Statement s = null;
		ResultSet r = null;
		String q = "";

		try {
			q = "SELECT t0_day," +
					"(AVG((t4 - t1) / 1000) DIV 1) AS 'a'," +
					"(AVG((t2 - t1) / 1000) DIV 1) AS 'b'," +
					"(AVG((t4 - t2) / 1000) DIV 1) AS 'c'," +
					"(AVG((t4 - t3) / 1000) DIV 1) AS 'd'" +
					" FROM view_transports x";
			if (filter.hasGroupFilter()) {
				q += " INNER JOIN (SELECT id_transport FROM view_msf_log2 WHERE " + filter.getGroupFilter() +
						" GROUP BY id_transport) y ON x.id_transport=y.id_transport";
			}
			q += getQueryFilter(" WHERE ", "x.total_time > 0",
					"x.t0 BETWEEN " + DateUtils.getMidnightEpoch(filter.d0) + " AND "
							+ DateUtils.getLastSecondEpoch(filter.d1),
					filter.sectorsFilter0, filter.sectorsFilter1, filter.shiftFilter);
			q += " GROUP BY t0_day" +
					" ORDER BY STR_TO_DATE(t0_day, '%d/%m/%Y') ASC";
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			List<ModelData> series = new ArrayList<ModelData>();
			while (r.next()) {
				ModelData value = new BaseModel();
				value.set("date", r.getString("t0_day"));
				value.set("a", r.getInt("a"));
				value.set("b", r.getInt("b"));
				value.set("c", r.getInt("c"));
				value.set("d", r.getInt("d"));
				series.add(value);
			}
			return new BaseListLoadResult<ModelData>(series);
		} catch (SQLException e) {
			LOG.error(q, e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	@Override
	public ListLoadResult<ModelData> getTransportAverageDurationSeries(GraphFilter filter) throws MetaException {
		require("getTransportAverageDurationSeries", UserRights.all());
		Connection con = Tools.getCon();
		Statement s = null;
		ResultSet r = null;
		String q = "";

		try {
			q = "SELECT a.sector, IFNULL(b.volume,0) AS volume FROM sectors a LEFT JOIN " +
					"(SELECT id_sector0, (AVG((t4 - t1) / 1000) DIV 1) AS 'volume'" +
					" FROM view_transports x";
			if (filter.hasGroupFilter()) {
				q += " INNER JOIN (SELECT id_transport FROM view_msf_log2 WHERE " + filter.getGroupFilter() +
						" GROUP BY id_transport) y ON x.id_transport=y.id_transport";
			}
			q += getQueryFilter(" WHERE ", "x.total_time > 0",
					"x.t0 BETWEEN " + DateUtils.getMidnightEpoch(filter.d0) + " AND "
							+ DateUtils.getLastSecondEpoch(filter.d1),
					filter.sectorsFilter0, filter.sectorsFilter1, filter.shiftFilter) +
					" GROUP BY id_sector0) b ON a.id_sector=b.id_sector0 ORDER BY a.sector";
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			List<ModelData> series = new ArrayList<ModelData>();
			while (r.next()) {
				ModelData value = new BaseModel();
				value.set("sector", r.getString("sector"));
				value.set("a", r.getInt("volume"));
				series.add(value);
			}
			return new BaseListLoadResult<ModelData>(series);
		} catch (SQLException e) {
			LOG.error(q, e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	@Override
	public List<ModelData> getTransportTotalHourlySeries(GraphFilter filter) throws MetaException {
		require("getTransportTotalHourlySeries", UserRights.all());

		Connection con = Tools.getCon();
		Statement s = null;
		ResultSet r = null;
		String q = "";

		try {
			q = "SELECT a.h, IFNULL(b.days,0) AS days, IFNULL(b.volume, 0) AS volume, IFNULL(b.avg_volume, 0) AS avg_volume"
					+
					" FROM hours a" +
					" LEFT JOIN" +
					" (SELECT h, COUNT(*) AS days, SUM(volume) AS volume, AVG(volume) AS avg_volume FROM" +
					" (SELECT t0_day, HOUR(FROM_UNIXTIME(t0 / 1000)) AS h, COUNT(*) AS volume" +
					" FROM view_transports x ";
			if (filter.hasGroupFilter()) {
				q += " INNER JOIN (SELECT id_transport FROM view_msf_log2 WHERE " + filter.getGroupFilter() +
						" GROUP BY id_transport) y ON x.id_transport=y.id_transport";
			}
			q += getQueryFilter(" WHERE ", "NOT ISNULL(x.t4)",
					"x.t0 BETWEEN " + DateUtils.getMidnightEpoch(filter.d0) + " AND "
							+ DateUtils.getLastSecondEpoch(filter.d1),
					filter.sectorsFilter0, filter.sectorsFilter1, filter.shiftFilter) +
					" GROUP BY t0_day, h) t" +
					" GROUP BY h) b ON a.h = b.h" +
					" ORDER BY a.h";
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			List<ModelData> result = new ArrayList<ModelData>();
			while (r.next()) {
				BaseModel m = new BaseModel();
				m.set("volume", r.getInt("volume"));
				m.set("avg_volume", r.getDouble("avg_volume"));
				m.set("days", r.getInt("days"));
				result.add(m);
			}
			return result;
		} catch (SQLException e) {
			LOG.error(q, e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	@Override
	public Map<String, List<ModelData>> getTransportSectorHourlySeries(GraphFilter filter) throws MetaException {
		require("getTransportSectorHourlySeries", UserRights.all());

		Connection con = Tools.getCon();
		Statement s = null;
		ResultSet r = null;
		String q = "";

		try {
			q = "SELECT a.h, a.sector, IFNULL(b.days,0) AS days, IFNULL(b.volume, 0) AS volume, IFNULL(b.avg_volume, 0) AS avg_volume"
					+
					" FROM (SELECT h, sector, id_sector FROM hours, sectors) a" +
					" LEFT JOIN" +
					" (SELECT id_sector0, h, COUNT(*) AS days, SUM(volume) AS volume, AVG(volume) AS avg_volume " +
					"FROM (SELECT t0_day, id_sector0, HOUR(FROM_UNIXTIME(t0 / 1000)) AS h, COUNT(*) AS volume " +
					"FROM view_transports x";
			if (filter.hasGroupFilter()) {
				q += " INNER JOIN (SELECT id_transport FROM view_msf_log2 WHERE " + filter.getGroupFilter() +
						" GROUP BY id_transport) y ON x.id_transport=y.id_transport";
			}
			q += getQueryFilter(" WHERE ", "NOT ISNULL(x.t4)",
					"x.t0 BETWEEN " + DateUtils.getMidnightEpoch(filter.d0) + " AND "
							+ DateUtils.getLastSecondEpoch(filter.d1),
					filter.sectorsFilter0, filter.sectorsFilter1, filter.shiftFilter) +
					" GROUP BY t0_day, id_sector0 , h ) t" +
					" GROUP BY id_sector0, h) b ON a.h = b.h AND a.id_sector = b.id_sector0" +
					" ORDER BY a.h,a.sector";
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			Map<String, List<ModelData>> result = new LinkedHashMap<String, List<ModelData>>();
			while (r.next()) {
				List<ModelData> list;
				String sector = r.getString("sector");
				list = result.get(sector);
				if (list == null) {
					list = new ArrayList<ModelData>();
					result.put(sector, list);
				}
				BaseModel m = new BaseModel();
				m.set("volume", r.getInt("volume"));
				m.set("avg_volume", r.getDouble("avg_volume"));
				m.set("days", r.getInt("days"));
				list.add(m);
			}
			return result;
		} catch (SQLException e) {
			LOG.error(q, e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	@Override
	public CategorySeriesData getTransportHandsetSeries(GraphFilter filter) throws MetaException {
		require("getTransportHandsetSeries", UserRights.all());

		Connection con = Tools.getCon();
		Statement s = null;
		ResultSet r = null;
		String q = "";

		try {
			q = "SELECT a.address, " +
					"IFNULL(SUM(b.total),0) AS 'Chamados', " +
					"IFNULL(SUM(b.finished),0) AS 'Finalizados', " +
					"IFNULL(SUM(b.rejected),0) AS 'Rejeitados' " +
					"FROM view_handsets a LEFT JOIN  " +
					"(SELECT id_handset, " +
					"IF(id_msf_state >= 0, 1, 0) AS total, " +
					"IF(id_msf_state > 0 AND transport_finished, 1, 0) AS finished, " +
					"IF(id_msf_state = 0, 1, 0) AS rejected " +
					"FROM view_msf_log2 " +
					getQueryFilter(" WHERE ",
							"t0 BETWEEN " + DateUtils.getMidnightEpoch(filter.d0) + " AND "
									+ DateUtils.getLastSecondEpoch(filter.d1),
							filter.groupFilter, filter.agentFilter, filter.sectorsFilter0, filter.sectorsFilter1,
							filter.shiftFilter)
					+
					") b ON a.id_handset=b.id_handset " +
					"WHERE a.has_transport=TRUE " +
					"GROUP BY a.address";
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);
			CategorySeriesData result = new CategorySeriesData();
			String[] fields = { "Chamados", "Finalizados", "Rejeitados" };
			for (String f : fields) {
				result.series.put(f, new ArrayList<Integer>());
			}
			while (r.next()) {
				result.categories.add(r.getString("address"));
				for (String f : fields) {
					result.series.get(f).add(r.getInt(f));
				}
			}
			return result;
		} catch (SQLException e) {
			LOG.error(q, e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	@Override
	public CategorySeriesData getTransportAgentSeries(GraphFilter filter) throws MetaException {
		// FIXME
		require("getTransportAgentSeries", UserRights.all());

		Connection con = Tools.getCon();
		Statement s = null;
		ResultSet r = null;
		String q = "";

		try {
			q = "SELECT a.staff_member," +
					"b.total AS 'Chamados'," +
					"b.finished AS 'Finalizados'," +
					"b.rejected AS 'Rejeitados' " +
					"FROM view_registrations a LEFT JOIN " +
					"(SELECT id_staff_member," +
					"SUM(IF(id_msf_state >= 0, 1, 0)) AS total," +
					"SUM(IF(id_msf_state > 0 AND transport_finished, 1, 0)) AS finished," +
					"SUM(IF(id_msf_state = 0, 1, 0)) AS rejected " +
					"FROM view_msf_log2" +
					getQueryFilter(" WHERE ",
							"NOT ISNULL(id_staff_member)",
							"t0 BETWEEN " + DateUtils.getMidnightEpoch(filter.d0) + " AND "
									+ DateUtils.getLastSecondEpoch(filter.d1),
							filter.groupFilter,
							filter.agentFilter,
							filter.sectorsFilter0,
							filter.sectorsFilter1,
							filter.shiftFilter)
					+
					" GROUP BY id_staff_member) b ON a.id_staff_member = b.id_staff_member " +
					"WHERE a.transport = TRUE " +
					"ORDER BY a.staff_member";
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);
			CategorySeriesData result = new CategorySeriesData();
			String[] fields = { "Chamados", "Finalizados", "Rejeitados" };
			for (String f : fields) {
				result.series.put(f, new ArrayList<Integer>());
			}
			while (r.next()) {
				result.categories.add(r.getString("staff_member"));
				for (String f : fields) {
					result.series.get(f).add(r.getInt(f));
				}
			}
			return result;
		} catch (SQLException e) {
			LOG.error(q, e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	@Override
	public List<ModelData> getTransportTotalMonthlySeries(GraphFilter filter) throws MetaException {
		require("getTransportTotalMonthlySeries", UserRights.all());
		Connection con = Tools.getCon();
		Statement s = null;
		ResultSet r = null;
		String q = "";

		try {
			q = "SELECT DATE_FORMAT(a.mmyyyy, '%m/%Y') as mmyyyy, " +
					"IFNULL(SUM(canceled),0) AS canceled, IFNULL(SUM(finished),0) AS finished " +
					"FROM ( " +
					"SELECT CURRENT_DATE() as mmyyyy " +
					"UNION ALL " +
					"SELECT DATE_ADD(CURRENT_DATE(), INTERVAL -1 MONTH) " +
					"UNION ALL " +
					"SELECT DATE_ADD(CURRENT_DATE(), INTERVAL -2 MONTH) " +
					"UNION ALL " +
					"SELECT DATE_ADD(CURRENT_DATE(), INTERVAL -3 MONTH) " +
					"UNION ALL " +
					"SELECT DATE_ADD(CURRENT_DATE(), INTERVAL -4 MONTH) " +
					"UNION ALL " +
					"SELECT DATE_ADD(CURRENT_DATE(), INTERVAL -5 MONTH) " +
					"UNION ALL " +
					"SELECT DATE_ADD(CURRENT_DATE(), INTERVAL -6 MONTH) " +
					"UNION ALL " +
					"SELECT DATE_ADD(CURRENT_DATE(), INTERVAL -7 MONTH) " +
					"UNION ALL " +
					"SELECT DATE_ADD(CURRENT_DATE(), INTERVAL -8 MONTH) " +
					"UNION ALL " +
					"SELECT DATE_ADD(CURRENT_DATE(), INTERVAL -9 MONTH) " +
					"UNION ALL " +
					"SELECT DATE_ADD(CURRENT_DATE(), INTERVAL -10 MONTH) " +
					"UNION ALL " +
					"SELECT DATE_ADD(CURRENT_DATE(), INTERVAL -11 MONTH) " +
					") a LEFT JOIN  " +
					"(SELECT t0, IF(ISNULL(cancel_reason),0,1) AS canceled, IF(ISNULL(cancel_reason),1,0) AS finished FROM view_transports x ";
			if (filter.hasGroupFilter()) {
				q += " INNER JOIN (SELECT id_transport FROM view_msf_log2 WHERE " + filter.getGroupFilter() +
						" GROUP BY id_transport) y ON x.id_transport=y.id_transport";
			}
			q += getQueryFilter(" WHERE ", filter.sectorsFilter0, filter.sectorsFilter1, filter.shiftFilter) +
					") b " +
					"ON DATE_FORMAT(a.mmyyyy, '%m/%Y') = DATE_FORMAT(FROM_UNIXTIME(t0 / 1000), '%m/%Y') " +
					"GROUP BY a.mmyyyy " +
					"ORDER BY DATE_FORMAT(a.mmyyyy, '%Y/%m')";
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			List<ModelData> series = new ArrayList<ModelData>();
			while (r.next()) {
				ModelData value = new BaseModel();
				value.set("date", r.getString("mmyyyy"));
				value.set("canceled", r.getInt("canceled"));
				value.set("finished", r.getInt("finished"));
				series.add(value);
			}
			return series;
		} catch (SQLException e) {
			LOG.error(q, e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	private PagingLoadResult<ModelData> getDbPatientIntegration(PagingLoadConfig loadConfig) throws MetaException {
		if (!"true".equals(Config.get("mv.dbenabled"))) {
			LOG.warn("getDbPatientIntegration: HIS DB ABSENT");
			return new BasePagingLoadResult<ModelData>(new ArrayList<ModelData>());
		}

		List<ModelData> result = new ArrayList<ModelData>();
		Connection con = Tools.getMvCon();
		PreparedStatement ps = null;
		ResultSet r = null;
		try {
			String query = loadConfig.get("query");
			query = query
					.replace("!", "!!")
					.replace("%", "!%")
					.replace("_", "!_")
					.replace("[", "![");
			String field = loadConfig.get("queryField");
			String sql = "SELECT NM_PACIENTE, NM_SOCIAL, TO_CHAR(DT_NASCIMENTO,'DD/MM/YYYY') AS DT_NASCIMENTO, CD_ATENDIMENTO, CD_LEITO FROM %1$s.VW_ATENDIMENTO WHERE %2$s LIKE ? ESCAPE '!' ORDER BY %2$s";
			if ("id_mv".equals(field)) {
				field = "CD_ATENDIMENTO";
				query = query + "%";
			} else if ("patient_name".equals(field)) {
				field = "UPPER(NM_PACIENTE)";
				query = ("%" + query + "%").toUpperCase();
			} else {
				LOG.error("field: {}", field);
				throw new MetaException("Busca inválida");
			}
			sql = String.format(sql, Config.get("mv.dbuser"), field);
			ps = con.prepareStatement(sql);
			ps.setString(1, query);
			LOG.debug("{} {}", query, sql);
			r = ps.executeQuery();
			while (r.next()) {
				BaseModel m = new BaseModel();
				m.set("patient_name", r.getString("NM_PACIENTE"));
				m.set("patient_social_name", r.getString("NM_SOCIAL"));
				m.set("birth_date", r.getString("DT_NASCIMENTO"));
				m.set("id_mv", r.getString("CD_ATENDIMENTO"));
				Bed bed = InterfacesDaemon.getInstance().getBedByMvId(r.getInt("CD_LEITO") + "");
				m.set("id_bed", bed != null ? bed.getIdBed() : null);
				result.add(m);
			}

			return new BasePagingLoadResult<ModelData>(result);
		} catch (Exception e) {
			LOG.error(Tools.stripObject(ps), e);
			return null;
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}

	private PagingLoadResult<ModelData> getHl7PatientIntegration(PagingLoadConfig loadConfig) throws MetaException {
		List<ModelData> result = new ArrayList<ModelData>();
		Connection con = Tools.getCon();
		PreparedStatement ps = null;
		ResultSet r = null;
		try {
			String query = loadConfig.get("query");
			query = query
					.replace("!", "!!")
					.replace("%", "!%")
					.replace("_", "!_")
					.replace("[", "![");
			String field = loadConfig.get("queryField");
			String sql = "SELECT patient_name, birth_date, id_mv, id_bed FROM view_beds_hl7 WHERE %1$s LIKE ? ESCAPE '!' ORDER BY %1$s";
			if ("id_mv".equals(field)) {
				query = query + "%";
			} else if ("patient_name".equals(field)) {
				query = "%" + query + "%";
			} else {
				LOG.error("field: {}", field);
				throw new MetaException("Busca inválida");
			}
			ps = con.prepareStatement(String.format(sql, field));
			ps.setString(1, query);
			LOG.debug(Tools.stripObject(ps));
			r = ps.executeQuery();
			while (r.next()) {
				BaseModel m = new BaseModel();
				m.set("patient_name", r.getString("patient_name"));
				m.set("birth_date", r.getString("birth_date"));
				m.set("id_mv", r.getString("id_mv"));
				m.set("id_bed", r.getInt("id_bed"));
				result.add(m);
			}

			return new BasePagingLoadResult<ModelData>(result);
		} catch (Exception e) {
			LOG.error(Tools.stripObject(ps), e);
			return null;
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}

	private PagingLoadResult<ModelData> getTasyPatientIntegration(PagingLoadConfig loadConfig) throws MetaException {
		List<ModelData> result = new ArrayList<ModelData>();
		Connection con = Tools.getCon();
		PreparedStatement ps = null;
		ResultSet r = null;
		try {
			String query = loadConfig.get("query");
			query = query
					.replace("!", "!!")
					.replace("%", "!%")
					.replace("_", "!_")
					.replace("[", "![");
			String field = loadConfig.get("queryField");
			String sql = "SELECT patient_name, birth_date, id_mv, id_bed FROM view_beds_tasy WHERE %1$s LIKE ? ESCAPE '!' ORDER BY %1$s";
			if ("id_mv".equals(field)) {
				query = query + "%";
			} else if ("patient_name".equals(field)) {
				query = "%" + query + "%";
			} else {
				LOG.error("field: {}", field);
				throw new MetaException("Busca inválida");
			}
			ps = con.prepareStatement(String.format(sql, field));
			ps.setString(1, query);
			LOG.debug(Tools.stripObject(ps));
			r = ps.executeQuery();
			while (r.next()) {
				BaseModel m = new BaseModel();
				m.set("patient_name", r.getString("patient_name"));
				m.set("birth_date", r.getString("birth_date"));
				m.set("id_mv", r.getString("id_mv"));
				m.set("id_bed", r.getInt("id_bed"));
				result.add(m);
			}

			return new BasePagingLoadResult<ModelData>(result);
		} catch (Exception e) {
			LOG.error(Tools.stripObject(ps), e);
			return null;
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}

	public PagingLoadResult<ModelData> getPatientIntegration(PagingLoadConfig loadConfig) throws MetaException {
		requireFrequent("getPatientIntegration", UserRights.all());
		List<ModelData> result = new ArrayList<ModelData>();
		if (SystemBootstrap.settings.isHl7() && "true".equals(Config.get("hl7.adt.enabled"))) {
			return getHl7PatientIntegration(loadConfig);
		} else if (SystemBootstrap.settings.isSurgicalCenter()) {
			return getDbPatientIntegration(loadConfig);
		} else if (SystemBootstrap.settings.isTasy()) {
			return getTasyPatientIntegration(loadConfig);
		} else if ("true".equals(Config.get("mv.dbenabled"))) {
			return getDbPatientIntegration(loadConfig);
		} else if (!"true".equals(Config.get("mv.enabled"))) {
			return new BasePagingLoadResult<ModelData>(result);
		}
		Connection con = Tools.getCon();
		PreparedStatement ps = null;
		ResultSet r = null;
		try {
			String query = loadConfig.get("query");
			query = query
					.replace("!", "!!")
					.replace("%", "!%")
					.replace("_", "!_")
					.replace("[", "![");
			String field = loadConfig.get("queryField");
			String sql = "SELECT patient_name, birth_date, id_mv, id_bed FROM view_beds WHERE %1$s LIKE ? ESCAPE '!' ORDER BY %1$s";
			if ("id_mv".equals(field)) {
				query = query + "%";
			} else if ("patient_name".equals(field)) {
				query = "%" + query + "%";
			} else {
				LOG.error("field: {}", field);
				throw new MetaException("Busca inválida");
			}
			ps = con.prepareStatement(String.format(sql, field));
			ps.setString(1, query);
			LOG.debug(Tools.stripObject(ps));
			r = ps.executeQuery();
			while (r.next()) {
				BaseModel m = new BaseModel();
				m.set("patient_name", r.getString("patient_name"));
				m.set("birth_date", r.getString("birth_date"));
				m.set("id_mv", r.getString("id_mv"));
				m.set("id_bed", r.getInt("id_bed"));
				result.add(m);
			}

			return new BasePagingLoadResult<ModelData>(result);
		} catch (Exception e) {
			LOG.error(Tools.stripObject(ps), e);
			return null;
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}

	@Override
	public Map<String, String> getConfig(List<String> list) throws MetaException {
		require("getConfig", UserRights.all());
		Map<String, String> result = new HashMap<String, String>();
		for (String config : list)
			result.put(config, Config.get(config));
		return result;
	}

	@Override
	public void setConfig(String key, String value) throws MetaException {
		require("setConfig", UserRights.all());
		Config.set(key, value);
		try {
			Config.save();
		} catch (IOException e) {
			throw new MetaException(e.getMessage());
		}
	}

	@Override
	public void createConsoleInterface(ConsoleInterface iface) throws MetaException {
		require("createConsoleInterface", UserRights.ADMIN);
		Connection con = Tools.getCon();
		PreparedStatement ps = null;
		ResultSet r = null;
		try {
			ps = con.prepareStatement("INSERT INTO consoles " +
					"(console, address, web_address, sip_address, sip_user, sip_pwd, event_format, auto_setup, volume) VALUES (?,?,?,?,?,?,?,?,?)",
					PreparedStatement.RETURN_GENERATED_KEYS);
			int i = 1;
			ps.setString(i++, iface.getName());
			ps.setString(i++, iface.getAddress());
			ps.setString(i++, iface.getWebAddress());
			ps.setString(i++, iface.getSipAddress());
			ps.setString(i++, iface.getSipUser());
			ps.setString(i++, iface.getSipPassword());
			ps.setString(i++, iface.getEventFormat());
			ps.setBoolean(i++, iface.isAutoSetup());
			ps.setInt(i++, iface.getVolume());
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
			r = ps.getGeneratedKeys();
			r.next();
			int id = r.getInt(1);
			iface.setIdConsole(id);
			updateConsoleButtons(iface, con);

			YealinkDaemon.getInstance().reloadConsoles();
		} catch (SQLException e) {
			LOG.error("createConsoleInterface", e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, ps, null);
		}
	}

	@Override
	public void updateConsoleInterface(ConsoleInterface iface) throws MetaException {
		require("updateConsoleInterface", UserRights.ADMIN);
		Connection con = Tools.getCon();
		PreparedStatement ps = null;

		try {
			ps = con.prepareStatement("UPDATE consoles SET " +
					"console=?, address=?, web_address=?, " +
					"sip_address=?, sip_user=?, sip_pwd=?, event_format=?, auto_setup=?, volume=? WHERE id_console=?");
			int i = 1;
			ps.setString(i++, iface.getName());
			ps.setString(i++, iface.getAddress());
			ps.setString(i++, iface.getWebAddress());
			ps.setString(i++, iface.getSipAddress());
			ps.setString(i++, iface.getSipUser());
			ps.setString(i++, iface.getSipPassword());
			ps.setString(i++, iface.getEventFormat());
			ps.setBoolean(i++, iface.isAutoSetup());
			ps.setInt(i++, iface.getVolume());
			ps.setInt(i++, iface.getIdConsole());
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
			updateConsoleButtons(iface, con);

			YealinkDaemon.getInstance().reloadConsoles();
		} catch (SQLException e) {
			LOG.error("updateConsoleInterface", e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, ps, null);
		}
	}

	private void updateConsoleButtons(ConsoleInterface iface, Connection con) throws SQLException {
		PreparedStatement ps = null;
		try {
			ps = con.prepareStatement("DELETE FROM console_buttons WHERE id_console=?");
			ps.setInt(1, iface.getIdConsole());
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
			ps.close();
			ps = null;
			for (ConsoleButton b : iface.getButtons()) {
				if (!b.isValid())
					continue;
				ps = con.prepareStatement(
						"INSERT INTO console_buttons (id_console, id_room, id_bed, button, label, destination) "
								+ "VALUES(?,?,?,?,?,?)");
				int i = 1;
				ps.setInt(i++, iface.getIdConsole());
				ps.setObject(i++, b.getRoomId() == 0 ? null : b.getRoomId());
				ps.setObject(i++, b.getBedId() == 0 ? null : b.getBedId());
				ps.setInt(i++, iface.getButtons().indexOf(b));
				ps.setString(i++, b.getLabel());
				ps.setString(i++, b.getValue());
				LOG.debug(Tools.stripObject(ps));
				ps.executeUpdate();
				ps.close();
				ps = null;
			}

		} finally {
			DbUtils.closeQuietly(ps);
		}

	}

	@Override
	public void deleteConsoleInterface(int id) throws MetaException {
		require("deleteConsoleInterface", UserRights.ADMIN);
		deleteRecord("consoles", "id_console", id);

		YealinkDaemon.getInstance().reloadConsoles();
	}

	@Override
	public void updateConsoleCategories(int consoleId, List<ConsoleCategory> categories) throws MetaException {
		require("updateConsoleCategories", UserRights.ADMIN);
		Connection con = Tools.getCon();
		PreparedStatement ps = null;
		try {
			ps = con.prepareStatement("DELETE FROM console_event_categories WHERE id_console=?");
			ps.setInt(1, consoleId);
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
			ps.close();
			for (ConsoleCategory cc : categories) {
				ps = con.prepareStatement(
						"INSERT INTO console_event_categories(id_console, id_event_category, timeout) VALUES (?,?,?)");
				ps.setInt(1, consoleId);
				ps.setInt(2, cc.getCategoryId());
				ps.setInt(3, cc.getTimeout());
				LOG.debug(Tools.stripObject(ps));
				ps.executeUpdate();
				ps.close();
			}
			YealinkDaemon.getInstance().reloadConsoles();
		} catch (SQLException e) {
			LOG.error(Tools.stripObject(ps), e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, ps, null);
		}
	}

	@Override
	public void updateConsoleLocations(int consoleId, List<Integer> locations) throws MetaException {
		require("updateConsoleLocations", UserRights.ADMIN);
		Connection con = Tools.getCon();
		PreparedStatement ps = null;
		try {
			con.setAutoCommit(false);
			ps = con.prepareStatement("DELETE FROM console_beds WHERE id_console=?");
			ps.setInt(1, consoleId);
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
			ps.close();
			if (locations != null) {
				for (int id : locations) {
					ps = con.prepareStatement("INSERT INTO console_beds (id_console, id_bed) VALUES (?,?)");
					ps.setInt(1, consoleId);
					ps.setInt(2, id);
					LOG.debug(Tools.stripObject(ps));
					ps.executeUpdate();
					ps.close();
				}
			}
			con.commit();
			YealinkDaemon.getInstance().reloadConsoles();
		} catch (SQLException e) {
			LOG.error(Tools.stripObject(ps), e);
			try {
				con.rollback();
			} catch (Exception ee) {
			}
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, ps, null);
		}
	}

	@Override
	public List<String> getConsoleAudio() throws MetaException {
		require("getConsoleAudio", UserRights.ADMIN);
		try {
			final List<String> result = new ArrayList<String>();
			result.add("[Sem áudio]");
			File folder = new File(SystemBootstrap.contextPath + ".." + File.separator +
					"yealink" + File.separator + "audio");
			folder.listFiles(new FilenameFilter() {
				public boolean accept(File dir, String filename) {
					if (filename.endsWith(".wav")) {
						result.add(filename.substring(0, filename.length() - 4));
					}
					return true;
				}
			});
			Collections.sort(result);
			return result;
		} catch (Exception e) {
			throw new MetaException(e.getMessage());
		}
	}

	@Override
	public BaseTreeModel getBedSetupR5Ext() throws MetaException {
		require("getBedSetup", UserRights.ADMIN, UserRights.ANALISTA, UserRights.SUPERVISOR);

		Connection con = Tools.getCon();
		Statement s = null;
		ResultSet r = null;
		try {
			BaseTreeModel root = new BaseTreeModel();
			root.set("name", "");
			root.set("type", "root");

			String q = "SELECT " +
					"a.*," +
					"b.id_wing," +
					"b.wing," +
					"b.r4 AS r4_wing," +
					"b.r5_ext AS r5_ext_wing," +
					"c.id_room," +
					"c.room," +
					"c.r4 AS r4_room," +
					"c.r5_ext AS r5_ext_room," +
					"d.id_bed," +
					"d.bed," +
					"d.r4," +
					"d.r5_ext," +
					"d.extension," +
					"d.id_mv_bed," +
					"d.hl7," +
					"d.id_reader," +
					"d.id_sector," +
					"CONCAT(e.interface, '/', e.reader) AS reader " +
					"FROM buildings a " +
					"LEFT JOIN wings b ON a.id_building = b.id_building " +
					"LEFT JOIN rooms c ON b.id_wing = c.id_wing " +
					"LEFT JOIN beds d ON c.id_room = d.id_room " +
					"LEFT JOIN view_readers e ON d.id_reader = e.id_reader " +
					"WHERE b.r5_ext IS NOT NULL OR c.r5_ext IS NOT NULL OR d.r5_ext IS NOT NULL " +
					"ORDER BY id_building , id_wing , id_room , id_bed;";
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			int b = 0;
			Integer wid = null, rid = null, bid = null, tid = null;
			BaseTreeModel building = null, wing = null, room = null, bed = null;
			while (r.next()) {
				tid = r.getInt("id_building");
				if (b != tid) {
					b = tid;
					building = new BaseTreeModel();
					building.set("id", b);
					building.set("name", r.getString("building"));
					building.set("type", "b");
					root.add(building);
				}
				tid = (Integer) r.getObject("id_wing");
				if (tid == null) {
					wid = rid = bid = null;
					continue;
				} else if (!tid.equals(wid)) {
					wid = tid;
					wing = new BaseTreeModel();
					wing.set("id", wid);
					wing.set("name", r.getString("wing"));
					wing.set("r4", r.getString("r4_wing"));
					wing.set("r5_ext", r.getString("r5_ext_wing"));
					wing.set("type", "w");
					building.add(wing);
				}

				tid = (Integer) r.getObject("id_room");
				if (tid == null) {
					rid = bid = null;
					continue;
				} else if (!tid.equals(rid)) {
					rid = tid;
					room = new BaseTreeModel();
					room.set("id", rid);
					room.set("name", r.getString("room"));
					room.set("r4", r.getString("r4_room"));
					room.set("r5_ext", r.getString("r5_ext_room"));
					room.set("type", "r");
					wing.add(room);
				}

				tid = (Integer) r.getObject("id_bed");
				if (tid == null) {
					bid = null;
					continue;
				} else if (!tid.equals(bid)) {
					if (r.getString("r5_ext") == null)
						continue;

					bid = tid;
					bed = new BaseTreeModel();
					bed.set("id", bid);
					bed.set("name", r.getString("bed"));
					bed.set("r4", r.getString("r4"));
					bed.set("r5_ext", r.getString("r5_ext"));
					bed.set("extension", r.getString("extension"));
					bed.set("id_mv_bed", r.getString("id_mv_bed"));
					bed.set("hl7", r.getString("hl7"));
					bed.set("id_reader", (Integer) r.getObject("id_reader"));
					bed.set("reader", r.getString("reader"));
					bed.set("id_sector", (Integer) r.getObject("id_sector"));
					bed.set("type", "");
					room.add(bed);
				}
			}

			return root;
		} catch (SQLException e) {
			LOG.error("getBedSetup", e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	@Override
	public void createMarqueeInterface(MarqueeInterface iface) throws MetaException {
		require("createMarqueeInterface", UserRights.ADMIN);
		Connection con = Tools.getCon();
		PreparedStatement ps = null;
		ResultSet r = null;
		try {
			ps = con.prepareStatement("INSERT INTO marquees " +
					"(marquee, settings, format, empty_text) VALUES (?,?,?,?)",
					PreparedStatement.RETURN_GENERATED_KEYS);
			int i = 1;
			ps.setString(i++, iface.getName());
			ps.setString(i++, iface.getAddress() + ":" + iface.getPort());
			ps.setString(i++, iface.getFormat());
			ps.setString(i++, iface.getEmptyText());
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
			r = ps.getGeneratedKeys();
			r.next();
			int id = r.getInt(1);
			iface.setIdMarquee(id);
			MarqueeDaemon.getInstance().reloadMarquees();
		} catch (SQLException e) {
			LOG.error("createMarqueeInterface", e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, ps, null);
		}
	}

	@Override
	public void updateMarqueeInterface(MarqueeInterface iface) throws MetaException {
		require("updateMarqueeInterface", UserRights.ADMIN);
		Connection con = Tools.getCon();
		PreparedStatement ps = null;

		try {
			ps = con.prepareStatement("UPDATE marquees SET " +
					"marquee=?, settings=?, format=?, empty_text=? WHERE id_marquee=?");
			int i = 1;
			ps.setString(i++, iface.getName());
			ps.setString(i++, iface.getAddress() + ":" + iface.getPort());
			ps.setString(i++, iface.getFormat());
			ps.setString(i++, iface.getEmptyText());
			ps.setInt(i++, iface.getIdMarquee());
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
			MarqueeDaemon.getInstance().reloadMarquees();
		} catch (SQLException e) {
			LOG.error("updateMarqueeInterface", e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, ps, null);
		}
	}

	@Override
	public void deleteMarqueeInterface(int id) throws MetaException {
		require("deleteMarqueeInterface", UserRights.ADMIN);
		deleteRecord("marquees", "id_marquee", id);
		MarqueeDaemon.getInstance().reloadMarquees();
	}

	@Override
	public void updateMarqueeCategories(int marqueeId, List<Integer> categories) throws MetaException {
		require("updateMarqueeCategories", UserRights.ADMIN);
		Connection con = Tools.getCon();
		PreparedStatement ps = null;
		try {
			ps = con.prepareStatement("DELETE FROM marquee_event_categories WHERE id_marquee=?");
			ps.setInt(1, marqueeId);
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
			ps.close();
			for (int id : categories) {
				ps = con.prepareStatement(
						"INSERT INTO marquee_event_categories(id_marquee, id_event_category) VALUES (?,?)");
				ps.setInt(1, marqueeId);
				ps.setInt(2, id);
				LOG.debug(Tools.stripObject(ps));
				ps.executeUpdate();
				ps.close();
			}
			MarqueeDaemon.getInstance().reloadMarquees();
		} catch (SQLException e) {
			LOG.error(Tools.stripObject(ps), e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, ps, null);
		}

	}

	@Override
	public void updateMarqueeLocations(int marqueeId, List<Integer> locations) throws MetaException {
		require("updateMarqueeLocations", UserRights.ADMIN);
		Connection con = Tools.getCon();
		PreparedStatement ps = null;
		try {
			con.setAutoCommit(false);
			ps = con.prepareStatement("DELETE FROM marquee_beds WHERE id_marquee=?");
			ps.setInt(1, marqueeId);
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
			ps.close();
			if (locations != null) {
				for (int id : locations) {
					ps = con.prepareStatement("INSERT INTO marquee_beds (id_marquee, id_bed) VALUES (?,?)");
					ps.setInt(1, marqueeId);
					ps.setInt(2, id);
					LOG.debug(Tools.stripObject(ps));
					ps.executeUpdate();
					ps.close();
				}
			}
			con.commit();
			MarqueeDaemon.getInstance().reloadMarquees();
		} catch (SQLException e) {
			try {
				con.rollback();
			} catch (Exception ee) {
			}
			LOG.error(Tools.stripObject(ps), e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, ps, null);
		}
	}

	@Override
	public List<List<String>> previewImportStaffMembers(String encoding, boolean skipFirstLine) throws MetaException {
		require("previewImportStaffMembers", UserRights.ADMIN);
		return previewImport(encoding, skipFirstLine);
	}

	private List<List<String>> previewImport(String encoding, boolean skipFirstLine) throws MetaException {
		String delimiter = (String) getServletContext().getAttribute("delimiter");
		if (delimiter.equals(","))
			delimiter = ",(?=([^\"]*\"[^\"]*\")*[^\"]*$)";

		int lines = 0;
		int previousCount = 0;
		String fileName = SystemBootstrap.contextPath + "work/" + getThreadLocalRequest().getSession().getId();
		File file = new File(fileName);
		BufferedReader reader = null;
		try {
			List<List<String>> result = new ArrayList<List<String>>();
			reader = new BufferedReader(new InputStreamReader(new FileInputStream(file), encoding));
			while (lines < 100) {
				String line = reader.readLine();
				if (line == null)
					break;
				if (line.trim().isEmpty()) {
					lines++;
					continue;
				}
				String[] fields = line.split(delimiter, -1);
				if (!(skipFirstLine && lines == 0))
					result.add(Arrays.asList(fields));
				if (previousCount == 0)
					previousCount = fields.length;
				else if (previousCount != fields.length)
					throw new MetaException("Erro ao processar linha: " + lines + ": " + line);
				lines++;
			}
			return result;
		} catch (Exception e) {
			LOG.error("", e);
			throw new MetaException(e.getMessage());
		} finally {
			try {
				reader.close();
			} catch (IOException e) {
			}
		}

	}

	@SuppressWarnings("resource")
	@Override
	public String importStaffMembers(boolean deleteBefore, boolean skipFirstLine, boolean ignoreDuplicates,
			String encoding,
			int nameCol, int remCol, int regCol, int cardCol, int pagerCol, String md5Pwd) throws MetaException {

		User user = require("importStaffMembers", UserRights.ADMIN);

		Connection con = Tools.getCon();
		if (!validateImportUser(user.getLogin(), md5Pwd, con))
			return null;

		PreparedStatement ps = null;
		Statement s = null;
		String q = "INSERT " + (ignoreDuplicates ? "IGNORE" : "")
				+ " INTO staff_members (staff_member, remarks, registration, card, pager) VALUES (?,?,?,?,?)";

		String delimiter = (String) getServletContext().getAttribute("delimiter");
		if (delimiter.equals(","))
			delimiter = ",(?=([^\"]*\"[^\"]*\")*[^\"]*$)";

		String fileName = SystemBootstrap.contextPath + "work/" + getThreadLocalRequest().getSession().getId();
		File file = new File(fileName);
		BufferedReader reader = null;
		int lines = 0;
		int importedLines = 0;
		int previousCount = 0;
		int skipped = 0;
		String line = null;
		try {
			con.setAutoCommit(false);
			if (deleteBefore) {
				s = con.createStatement();
				s.executeUpdate("DELETE FROM staff_members");
				s.close();
			}
			ps = con.prepareStatement(q);
			boolean pendingExecute = false;
			reader = new BufferedReader(new InputStreamReader(new FileInputStream(file), encoding));
			while (true) {
				line = reader.readLine();

				if (line == null)
					break;
				lines++;
				if (line.trim().isEmpty())
					continue;

				String[] fields = line.split(delimiter);
				if (previousCount == 0) {
					previousCount = fields.length;
				} else if (previousCount != fields.length) {
					throw new MetaException("Erro@" + lines + ": Número de campos inconsistente");
				}

				if (skipFirstLine && lines == 1) {
					skipped = 1;
					continue;
				}

				String member = Tools.removeDiacritics(fields[nameCol].replace("\"", "").trim());
				String remarks = remCol == -1 ? null : fields[remCol].replace("\"", "").trim();
				String registration = regCol == -1 ? null : fields[regCol].replace("\"", "").trim();
				Long card = cardCol == -1 ? null : Long.parseLong(fields[cardCol].replace("\"", "").trim());
				String pager = pagerCol == -1 ? null : fields[pagerCol].replace("\"", "").trim();

				int c = 1;
				ps.setString(c++, member);
				ps.setString(c++, remarks);
				ps.setString(c++, registration);
				ps.setObject(c++, card);
				ps.setString(c++, pager);
				ps.addBatch();
				pendingExecute = true;
				if (lines % 1000 == 0) {
					int[] bres = ps.executeBatch();
					for (int i : bres) {
						if (i == 1)
							importedLines++;
					}
					pendingExecute = false;
				}
			}
			if (pendingExecute) {
				int[] bres = ps.executeBatch();
				for (int i : bres) {
					if (i == 1)
						importedLines++;
				}
			}
			con.commit();
			return "Registros importados: " + importedLines + "/" + lines;
		} catch (IOException | SQLException | NumberFormatException | IndexOutOfBoundsException e) {
			try {
				con.rollback();
			} catch (Exception se) {
			}
			LOG.error(Tools.stripObject(ps), e);
			String ename = e.getClass().getSimpleName();
			if (e instanceof BatchUpdateException) {
				int[] updateInfo = ((BatchUpdateException) e).getUpdateCounts();
				int count = 0;
				for (int i : updateInfo) {
					count++;
					if (i < 0)
						break;
				}
				throw new MetaException(ename + "@" + (skipped + importedLines + count) + ": " + e.getMessage());
			} else {
				throw new MetaException(ename + "@" + lines + ": " + e.getMessage());
			}
		} finally {
			DbUtils.closeQuietly(s);
			DbUtils.closeQuietly(con, ps, null);
			if (reader != null) {
				try {
					reader.close();
				} catch (IOException e) {
				}
				;
				reader = null;
			}
		}
	}

	@Override
	public PagingLoadResult<StaffMember> getStaffMembers(FilterPagingLoadConfig config, List<StaffDevices> filters)
			throws MetaException {
		require("getStaffMembers", UserRights.all());

		Connection con = Tools.getCon();
		Statement s = null;
		ResultSet r = null;
		String q = "";

		try {
			int totalLength = 0;
			String where = "";

			if (config != null) {
				where = getWhereFromFilter(config.getFilterConfigs());

				String where2 = "";
				for (StaffDevices sd : filters) {
					where2 += where2.isEmpty() ? "" : " OR ";
					where2 += sd.field + " IS NOT NULL";
				}
				if (!where2.isEmpty()) {
					where += where.isEmpty() ? " WHERE " : " AND ";
					where += "(" + where2 + ")";
				}

				q = "SELECT COUNT(*) FROM view_staff_members" + where;
				LOG.debug(q);
				s = con.createStatement();
				r = s.executeQuery(q);
				r.next();
				totalLength = r.getInt(1);

				s.close();
				s = null;
				r.close();
				r = null;
			}

			q = "SELECT * FROM view_staff_members" + where;
			if (config != null) {
				String sortField = config.getSortField();
				if (sortField != null) {
					q += " ORDER BY " + sortField;
					if (config.getSortDir().equals(SortDir.DESC))
						q += " DESC";
				}
				q += " LIMIT " + config.getOffset() + "," + config.getLimit();
			}
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			List<StaffMember> members = new ArrayList<StaffMember>();
			while (r.next()) {
				StaffMember member = new StaffMember();
				member.setIdStaff(r.getInt("id_staff_member"));
				member.setStaff(r.getString("staff_member"));
				member.setCard((Long) r.getObject("card"));
				member.setPager(r.getString("pager"));
				member.setRegistration(r.getString("registration"));
				member.setPassword(r.getString("password"));
				member.setRemarks(r.getString("remarks"));
				member.setLastTask((Long) r.getObject("last_task"));
				member.setLoginData(r.getString("login_data"));
				member.setDataLabel(r.getString("data_label"));
				member.setTimeouts(r.getInt("timeouts"));
				member.setRejections(r.getInt("rejections"));
				member.setCalls(r.getInt("calls"));
				member.setHandsetAlarmSetupId((Integer) r.getObject("id_handset_alarm_setup"));
				member.set("groups", r.getString("groups"));
				member.set("id_groups", r.getString("id_groups"));
				member.setTagId(r.getInt("id_centrak_tag"));
				member.setTag(r.getInt("tag"));

				Bed bed = new Bed();
				bed.setBuilding(r.getString("building"));
				bed.setWing(r.getString("wing"));
				bed.setRoom(r.getString("room"));
				bed.setBed(r.getString("bed"));
				bed.setBeds(r.getInt("beds"));
				if (bed.getBuilding() != null) {
					member.setLocation(Tools.getDefaultLocation(bed));
				}

				members.add(member);
			}

			return new BasePagingLoadResult<StaffMember>(members, config == null ? 0 : config.getOffset(), totalLength);
		} catch (SQLException e) {
			LOG.error(q, e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	@Override
	public void deleteStaffMember(int id) throws MetaException {
		require("deleteStaffMember", UserRights.ADMIN, UserRights.AUXILIAR);
		deleteRecord("staff_members", "id_staff_member", id);
	}

	@Override
	public void updateStaffMember(List<RecordChange> modifiedRecords) throws MetaException {
		require("updateStaffMember", UserRights.ADMIN, UserRights.AUXILIAR);
		batchUpdate("staff_members", "id_staff_member", modifiedRecords, null);
	}

	@Override
	public int createStaffMember(StaffMember staffMember) throws MetaException {
		require("createStaffMember", UserRights.ADMIN, UserRights.AUXILIAR);

		Connection con = Tools.getCon();
		PreparedStatement ps = null;
		ResultSet r = null;
		String q = "";

		try {
			q = "INSERT INTO staff_members (staff_member, remarks, registration, password, card, pager, login_data, data_label, id_handset_alarm_setup) VALUES (?,?,?,?,?,?,?,?,?)";

			ps = con.prepareStatement(q, Statement.RETURN_GENERATED_KEYS);
			int i = 1;

			ps.setString(i++, staffMember.getStaff());
			ps.setString(i++, staffMember.getRemarks());
			ps.setString(i++, staffMember.getRegistration());
			ps.setString(i++, staffMember.getPassword());
			ps.setObject(i++, staffMember.getCard());
			ps.setString(i++, staffMember.getPager());
			ps.setString(i++, staffMember.getLoginData());
			ps.setString(i++, staffMember.getDataLabel());
			ps.setObject(i++, staffMember.getHandsetAlarmSetupId());
			LOG.debug(Tools.stripObject(ps));

			ps.executeUpdate();
			r = ps.getGeneratedKeys();
			r.next();

			int id = r.getInt(1);

			return id;
		} catch (SQLException | NullPointerException e) {
			LOG.error(Tools.stripObject(ps));
			handleInsertUpdateException(e);
			return 0;
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}

	@Override
	public ListLoadResult<ModelData> getConsoleDialplan(ListLoadConfig config, int consoleId) throws MetaException {
		require("getConsoleDialplan", UserRights.all());

		Connection con = Tools.getCon();
		PreparedStatement ps = null;
		ResultSet r = null;
		try {
			String q = "SELECT * FROM view_console_beds WHERE id_console=?";
			String sortField = config == null ? null : config.getSortField();
			if (sortField != null) {
				q += " ORDER BY " + sortField;
				if (config.getSortDir().equals(SortDir.DESC))
					q += " DESC";
			}
			ps = con.prepareStatement(q);
			ps.setInt(1, consoleId);
			LOG.debug(Tools.stripObject(ps));
			r = ps.executeQuery();

			List<ModelData> dialplans = new ArrayList<ModelData>();
			while (r.next()) {
				BaseModel dp = new BaseModel();
				dp.set("id_console_bed", r.getInt("id_console_bed"));
				dp.set("building", r.getString("building"));
				dp.set("wing", r.getString("wing"));
				dp.set("room", r.getString("room"));
				dp.set("bed", r.getString("bed"));
				dp.set("extension", r.getString("extension"));
				dialplans.add(dp);
			}
			return new BaseListLoadResult<ModelData>(dialplans);
		} catch (Exception e) {
			LOG.error(Tools.stripObject(ps), e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}

	@Override
	public void updateConsoleBeds(List<RecordChange> changes) throws MetaException {
		require("updateConsoleBeds", UserRights.ADMIN);
		batchUpdate("console_beds", "id_console_bed", changes, null);
		FreeSwitchController.getInstance().updateConsolesDialplan();
	}

	private class FilterConfigTypeAdapter implements JsonSerializer<FilterConfig>, JsonDeserializer<FilterConfig> {
		private Gson gson = new Gson();
		private final SimpleDateFormat SDF = new SimpleDateFormat("yyyy-MM-dd");

		@Override
		public JsonElement serialize(FilterConfig config, Type type, JsonSerializationContext context) {
			JsonObject json = new JsonObject();
			json.add("field", gson.toJsonTree(config.getField()));
			json.add("type", gson.toJsonTree(config.getType()));
			json.add("comparison", gson.toJsonTree(config.getComparison()));
			if ("date".equals(config.getType())) {
				json.add("value", gson.toJsonTree(SDF.format(config.getValue())));
			} else {
				json.add("value", gson.toJsonTree(config.getValue()));
			}
			return json;
		}

		@Override
		public FilterConfig deserialize(JsonElement element, Type arg1, JsonDeserializationContext arg2)
				throws JsonParseException {
			FilterConfig config = null;
			JsonObject json = element.getAsJsonObject();
			String type = json.get("type").getAsString();
			String field = json.get("field").getAsString();
			JsonElement value = json.get("value");
			switch (json.get("type").getAsString()) {
				case "string":
					config = new BaseStringFilterConfig(type, value.getAsString());
					break;
				case "boolean":
					config = new BaseBooleanFilterConfig(type, json.get("value").getAsString());
					break;
				case "date":
					try {
						SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
						config = new BaseDateFilterConfig(type, json.get("comparison").getAsString(),
								sdf.parse(json.get("value").getAsString()));
					} catch (Exception e) {
						LOG.error("FilterConfig#deserialize", e);
					}
					break;
				case "list":
					List<String> list = new ArrayList<String>();
					JsonArray array = value.getAsJsonArray();
					for (int i = 0; i < array.size(); i++) {
						list.add(array.get(i).getAsString());
					}
					config = new BaseListFilterConfig(type, list);
					break;
				case "numeric":
					try {
						String v = json.get("value").toString();
						Double dblValue = Double.parseDouble(v);
						config = new BaseNumericFilterConfig(type, json.get("comparison").getAsString(),
								dblValue.intValue());
					} catch (Exception e) {
					}
					break;
			}
			if (config != null) {
				config.setField(field);
				return config;
			} else {
				return null;
			}
		}
	}

	@Override
	public void updatePreferences(Preferences pref) throws MetaException {
		User user = require("updatePreferences", UserRights.all());
		Connection con = null;
		PreparedStatement ps = null;

		try {
			con = Tools.getCon();
			ps = con.prepareStatement("UPDATE users SET preferences=? WHERE id_user=?");
			Gson gson = new GsonBuilder().registerTypeAdapter(FilterConfig.class, new FilterConfigTypeAdapter())
					.create();
			ps.setString(1, gson.toJson(pref));
			ps.setInt(2, user.getIdUser());
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
			user.setPreferences(pref);
		} catch (Exception e) {
			LOG.error("updatePreferences", e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, ps, null);
		}
	}

	@Override
	public ListLoadResult<StaffGroup> getStaffGroups(ListLoadConfig config) throws MetaException {
		require("getStaffGroups", UserRights.ADMIN, UserRights.SUPERVISOR, UserRights.ANALISTA);

		Connection con = Tools.getCon();
		Statement s = null;
		ResultSet r = null;
		String q = "";

		try {
			q = "SELECT * FROM view_staff_groups";
			if (config != null) {
				String sortField = config.getSortField();
				if (sortField != null) {
					q += " ORDER BY " + sortField;
					if (config.getSortDir().equals(SortDir.DESC))
						q += " DESC";
				}
			}
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			List<StaffGroup> groups = new ArrayList<StaffGroup>();
			while (r.next()) {
				StaffGroup group = new StaffGroup();
				group.setIdStaffGroup(r.getInt("id_staff_group"));
				group.setStaffGroup(r.getString("staff_group"));
				group.setIdStaffGroupType(r.getInt("id_staff_group_type"));
				group.set("members", r.getString("members"));
				groups.add(group);
			}
			return new BaseListLoadResult<StaffGroup>(groups);
		} catch (SQLException e) {
			LOG.error(q, e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	@Override
	public void updateStaffGroups(List<RecordChange> modifiedRecords) throws MetaException {
		require("updateStaffGroups", UserRights.ADMIN);
		batchUpdate("staff_groups", "id_staff_group", modifiedRecords, null);

		if (SystemBootstrap.settings.hasHandset())
			HandsetTaskManager.getInstance().reloadHandsets();
	}

	@Override
	public int createStaffGroup(StaffGroup newGroup) throws MetaException {
		require("createStaffGroup", UserRights.ADMIN, UserRights.AUXILIAR);

		Connection con = Tools.getCon();
		PreparedStatement ps = null;
		ResultSet r = null;
		String q = "";

		try {
			q = "INSERT INTO staff_groups (staff_group, id_staff_group_type) VALUES (?,?)";

			ps = con.prepareStatement(q, Statement.RETURN_GENERATED_KEYS);
			int i = 1;

			ps.setString(i++, newGroup.getStaffGroup());
			ps.setInt(i++, newGroup.getIdStaffGroupType());
			LOG.debug(Tools.stripObject(ps));

			ps.executeUpdate();
			r = ps.getGeneratedKeys();
			r.next();

			int id = r.getInt(1);

			if (SystemBootstrap.settings.hasHandset())
				HandsetTaskManager.getInstance().reloadHandsets();

			return id;
		} catch (SQLException | NullPointerException e) {
			LOG.error(Tools.stripObject(ps));
			handleInsertUpdateException(e);
			return 0;
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}

	@Override
	public void deleteStaffGroup(int id) throws MetaException {
		require("deleteStaffGroup", UserRights.ADMIN);
		deleteRecord("staff_groups", "id_staff_group", id);
		if (SystemBootstrap.settings.hasHandset())
			HandsetTaskManager.getInstance().reloadHandsets();
	}

	@Override
	public ModelData getGroupMembersData(int staffGroupId) throws MetaException {
		require("getGroupMembersData", UserRights.all());

		Connection con = Tools.getCon();
		PreparedStatement ps = null;
		ResultSet r = null;
		try {
			ps = con.prepareStatement("SELECT id_staff_member, staff_member FROM staff_members ORDER BY staff_member");
			LOG.debug(Tools.stripObject(ps));
			r = ps.executeQuery();

			List<KeyValueModel> list = new ArrayList<KeyValueModel>();
			while (r.next()) {
				list.add(new KeyValueModel(r.getInt("id_staff_member"), r.getString("staff_member")));
			}

			BaseModel model = new BaseModel();
			model.set("all", list);

			r.close();
			ps.close();

			ps = con.prepareStatement("SELECT a.id_staff_member, b.staff_member "
					+ "FROM staff_member_groups a "
					+ "INNER JOIN staff_members b ON a.id_staff_member=b.id_staff_member "
					+ "WHERE a.id_staff_group=? "
					+ "ORDER BY b.staff_member");
			ps.setInt(1, staffGroupId);
			LOG.debug(Tools.stripObject(ps));
			r = ps.executeQuery();

			list = new ArrayList<KeyValueModel>();
			while (r.next()) {
				list.add(new KeyValueModel(r.getInt("id_staff_member"), r.getString("staff_member")));
			}
			model.set("members", list);
			return model;
		} catch (Exception e) {
			LOG.error(Tools.stripObject(ps), e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}

	@Override
	public void updateGroupMembers(int staffGroupId, List<Integer> list) throws MetaException {
		require("updateGroupMembers", UserRights.ADMIN);

		Connection con = Tools.getCon();
		PreparedStatement ps = null;
		try {
			con.setAutoCommit(false);
			ps = con.prepareStatement("DELETE FROM staff_member_groups WHERE id_staff_group=?");
			ps.setInt(1, staffGroupId);
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();

			ps.close();
			ps = con.prepareStatement("INSERT INTO staff_member_groups (id_staff_member, id_staff_group) VALUES (?,?)");
			for (Integer id : list) {
				ps.setInt(1, id);
				ps.setInt(2, staffGroupId);
				LOG.debug(Tools.stripObject(ps));
				ps.addBatch();
			}
			ps.executeBatch();
			con.commit();

			if (SystemBootstrap.settings.hasHandset())
				HandsetTaskManager.getInstance().reloadHandsets();
		} catch (SQLException e) {
			try {
				con.rollback();
			} catch (Exception se) {
			}
			LOG.error(Tools.stripObject(ps), e);
			handleInsertUpdateException(e);
		} finally {
			DbUtils.closeQuietly(con, ps, null);
		}
	}

	@Override
	public void updateMemberGroups(int staffMemberId, List<Integer> list) throws MetaException {
		require("updateMemberGroups", UserRights.ADMIN, UserRights.AUXILIAR);

		Connection con = Tools.getCon();
		PreparedStatement ps = null;
		try {
			con.setAutoCommit(false);
			ps = con.prepareStatement("DELETE FROM staff_member_groups WHERE id_staff_member=?");
			ps.setInt(1, staffMemberId);
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();

			ps.close();
			ps = con.prepareStatement("INSERT INTO staff_member_groups (id_staff_member, id_staff_group) VALUES (?,?)");
			for (Integer id : list) {
				ps.setInt(1, staffMemberId);
				ps.setInt(2, id);
				LOG.debug(Tools.stripObject(ps));
				ps.addBatch();
			}
			ps.executeBatch();
			con.commit();

			if (SystemBootstrap.settings.hasHandset())
				HandsetTaskManager.getInstance().reloadHandsets();
		} catch (SQLException e) {
			try {
				con.rollback();
			} catch (Exception se) {
			}
			LOG.error(Tools.stripObject(ps), e);
			handleInsertUpdateException(e);
		} finally {
			DbUtils.closeQuietly(con, ps, null);
		}
	}

	@Override
	public Map<String, List<ModelData>> getEventHourlySeries(int hours, String eventCategoryFilters)
			throws MetaException {
		User user = requireFrequent("getEventHourlySeries", UserRights.all());

		Connection con = Tools.getCon();
		Statement s = null;
		ResultSet r = null;
		String q = "";

		Calendar cal = Calendar.getInstance();
		cal.add(Calendar.HOUR, -hours);

		String eventTypeFilters = "";
		if (user.getUserRights() != UserRights.ADMIN) {
			eventTypeFilters = user.getIdEventTypes().toString().replaceAll("\\[|\\]", "");
		}
		try {
			q = "SELECT a.h, a.event_type, a.background, IFNULL(b.days,0) AS days, IFNULL(b.volume, 0) AS volume, IFNULL(b.avg_volume, 0) AS avg_volume"
					+
					" FROM (SELECT h, event_type, background, id_event_type FROM hours, event_types";
			if (eventCategoryFilters != null && !eventCategoryFilters.isEmpty()) {
				q += " WHERE id_event_category IN (" + eventCategoryFilters + ")";
			}
			if (!eventTypeFilters.isEmpty()) {
				q += (eventCategoryFilters != null && !eventCategoryFilters.isEmpty()) ? " AND " : " WHERE ";
				q += "id_event_type IN (" + eventTypeFilters + ")";
			}
			q += " ) a" +
					" LEFT JOIN" +
					" (SELECT id_event_type, h, COUNT(*) AS days, SUM(volume) AS volume, AVG(volume) AS avg_volume " +
					"FROM (SELECT t0_day, id_event_type, id_event_category, HOUR(FROM_UNIXTIME(t0 / 1000)) AS h, COUNT(*) AS volume "
					+
					"FROM view_events x" +
					" WHERE NOT ISNULL(x.t2) AND x.t0 >= " + cal.getTimeInMillis();
			q += " GROUP BY t0_day, id_event_type , h ) t" +
					" GROUP BY id_event_type, h) b ON a.h = b.h AND a.id_event_type = b.id_event_type" +
					" ORDER BY a.h,a.event_type";
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			Map<String, List<ModelData>> result = new LinkedHashMap<String, List<ModelData>>();
			while (r.next()) {
				List<ModelData> list;
				String eventType = r.getString("event_type");
				list = result.get(eventType);
				if (list == null) {
					list = new ArrayList<ModelData>();
					result.put(eventType, list);
				}
				BaseModel m = new BaseModel();
				m.set("volume", r.getInt("volume"));
				m.set("avg_volume", r.getDouble("avg_volume"));
				m.set("days", r.getInt("days"));
				m.set("background", r.getString("background"));
				list.add(m);
			}
			return result;
		} catch (SQLException e) {
			LOG.error(q, e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	@Override
	public void agentLogin(String address, StaffMember staff) throws MetaException {
		HandsetTaskManager.getInstance().loginHandset(address, staff);
		if (SystemBootstrap.settings.isMobile()) {
			MobileHandsetSocket.serverLogin(address);
		}
	}

	@Override
	public void agentLogout(List<String> addresses) throws MetaException {
		for (String address : addresses) {
			HandsetTaskManager.getInstance().logoutHandset(address);
			if (SystemBootstrap.settings.isMobile()) {
				MobileHandsetSocket.serverLogout(address, "Logout via interface WEB");
			}
		}
	}

	@Override
	public ListLoadResult<SurgicalCenter> getSurgicalSuits(ListLoadConfig config) throws MetaException {
		require("getSurgicalSuits", UserRights.ADMIN);

		Connection con = Tools.getCon();
		Statement s = null;
		ResultSet r = null;

		try {
			String q = "SELECT * FROM surgical_centers";
			if (config != null) {
				String sortField = config.getSortField();
				if (sortField != null) {
					q += " ORDER BY " + sortField;
					if (config.getSortDir().equals(SortDir.DESC))
						q += " DESC";
				}
			}
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			List<SurgicalCenter> surgicalCenters = new ArrayList<SurgicalCenter>();
			while (r.next()) {
				SurgicalCenter ss = new SurgicalCenter();
				ss.setId(r.getInt("id_surgical_center"));
				ss.setName(r.getString("surgical_center"));
				surgicalCenters.add(ss);
			}

			return new BaseListLoadResult<SurgicalCenter>(surgicalCenters);
		} catch (Exception e) {
			LOG.error("", e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	@Override
	public void deleteSurgicalSuit(int id) throws MetaException {
		require("deleteSurgicalSuit", UserRights.ADMIN);
		deleteRecord("sugical_suits", "id_surgical_center", id);
	}

	@Override
	public void updateSurgicalSuits(List<RecordChange> modifiedRecords) throws MetaException {
		require("updateSurgicalSuits", UserRights.ADMIN);
		batchUpdate("surgical_centers", "id_surgical_center", modifiedRecords, null);
	}

	@Override
	public int createSurgicalSuit(SurgicalCenter surgicalCenter) throws MetaException {
		require("createSurgicalSuit", UserRights.ADMIN);

		Connection con = Tools.getCon();
		PreparedStatement ps = null;
		ResultSet r = null;

		try {
			ps = con.prepareStatement("INSERT INTO surgical_centers (surgical_center) VALUES(?)",
					Statement.RETURN_GENERATED_KEYS);
			int i = 1;
			ps.setString(i++, surgicalCenter.getName());
			LOG.debug(Tools.stripObject(ps));

			ps.executeUpdate();
			r = ps.getGeneratedKeys();
			r.next();

			return r.getInt(1);

		} catch (Exception e) {
			LOG.error(Tools.stripObject(ps));
			handleInsertUpdateException(e);
			return 0;
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}

	@Override
	public void saveSurgeryMap(SurgeryMap map) throws MetaException {
		User user = require("saveSurgeryMap", UserRights.ADMIN, UserRights.GESTOR);
		MapUtils.validateDates(map);
		MapUtils.saveSurgeryMap(map, user);
	}

	@Override
	public SurgeryMap synchronizeMap(SurgeryMap map) throws MetaException {
		User user = require("synchronizeMap", UserRights.ADMIN, UserRights.GESTOR);
		return MapUtils.synchronizeMap(map, user);
	}

	@Override
	public SurgeryMap getSurgeryMap(int y, int m, int d) throws MetaException {
		User user = require("getSurgeryMap", UserRights.ADMIN, UserRights.GESTOR);
		SurgeryMap map = MapUtils.getSurgeryMap(y, m, d);
		return map == null ? MapUtils.createSurgeryMap(y, m, d, user) : map;
	}

	@Override
	public SurgeryConfig getSurgeryConfig() throws MetaException {
		require("getSurgeryConfig", UserRights.ADMIN, UserRights.GESTOR, UserRights.PAINEL);
		return SurgicalCenterDaemon.getInstance().getSurgeryConfig();
	}

	@Override
	public SurgeryMapStates setSurgeryMapState(SurgeryMap map, SurgeryMapStates toState) throws MetaException {
		require("setSurgeryMapState", UserRights.ADMIN, UserRights.GESTOR);
		Connection con = null;
		PreparedStatement ps = null;
		ResultSet r = null;
		try {
			con = Tools.getCon();
			ps = con.prepareStatement("SELECT id_surgery_map_state FROM surgery_maps WHERE id_surgery_map=?");
			ps.setInt(1, map.getId());
			LOG.debug(Tools.stripObject(ps));
			r = ps.executeQuery();
			r.next();
			SurgeryMapStates state = SurgeryMapStates.fromId(r.getInt("id_surgery_map_state"));
			String exmsg = String.format("Não é possível alterar o estado de <b>%s</b> para <b>%s</b>", state.desc,
					toState.desc);
			switch (state) {
				case EDITING:
					switch (toState) {
						case READY:
							break;
						default:
							throw new MetaException(exmsg);
					}
					break;
				case READY:
					switch (toState) {
						case EDITING:
							break;
						default:
							throw new MetaException(exmsg);
					}
					break;
				default:
					throw new MetaException(exmsg);
			}
			r.close();
			ps.close();
			ps = con.prepareStatement("UPDATE surgery_maps SET id_surgery_map_state=? WHERE id_surgery_map=?");
			ps.setInt(1, toState.id);
			ps.setInt(2, map.getId());
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
			return toState;
		} catch (Exception e) {
			LOG.error("setSurgeryMapState", e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}

	@Override
	public List<SurgeryNotification> getSurgeryNotifications() throws MetaException {
		require("getSurgeryNotifications", UserRights.ADMIN, UserRights.GESTOR);
		return SurgicalCenterDaemon.getInstance().getSurgeryNotifications();
	}

	@Override
	public SurgeryNotification getSurgeryNotification(int notificationId) throws MetaException {
		require("getSurgeryNotification", UserRights.ADMIN);
		return SurgicalCenterDaemon.getInstance().getSurgeryNotification(notificationId);
	}

	@Override
	public Surgery updateSurgeryStep(Surgery surgery, SurgerySteps step, EventData eventData) throws MetaException {
		require("updateSurgeryStep", UserRights.ADMIN, UserRights.GESTOR);
		return SurgicalCenterDaemon.getInstance().updateSurgeryStep(surgery, step, eventData);
	}

	@Override
	public SurgeryMap getCurrentSurgeryMap(int id) throws MetaException {
		require("getCurrentSurgeryMap", UserRights.ADMIN, UserRights.GESTOR);
		return SurgicalCenterDaemon.getInstance().getCurrentMap(id);
	}

	@Override
	public Map<Integer, SurgeryRoomStates> getSurgeryRoomStates() throws MetaException {
		require("getSurgeryRoomStates", UserRights.ADMIN, UserRights.GESTOR);
		return SurgicalCenterDaemon.getInstance().getRoomStates();
	}

	@Override
	public List<Surgery> getSurgeries(List<Integer> surgeriesIds) throws MetaException {
		require("getSurgeries", UserRights.ADMIN, UserRights.GESTOR);
		List<Surgery> surgeries = new ArrayList<Surgery>();
		for (int id : surgeriesIds) {
			Surgery surgery = SurgicalCenterDaemon.getInstance().getSurgeryById(id);
			if (surgery == null) {
				LOG.error("Requested surgery [{}] not found", id);
				continue;
			}
			surgeries.add(surgery);
		}
		return surgeries;
	}

	@Override
	public void removeSurgery(Surgery surgery, boolean cancel, String remarks) throws MetaException {
		require("removeSurgery", UserRights.ADMIN, UserRights.GESTOR);
		SurgicalCenterDaemon.getInstance().removeSurgery(surgery, cancel, remarks);
	}

	@Override
	public void enterEditMode(SurgeryMap map) throws MetaException {
		User user = require("enterEditMode", UserRights.ADMIN, UserRights.GESTOR);
		SurgicalCenterDaemon.getInstance().requestMapEdit(user);
	}

	@Override
	public void exitEditMode(SurgeryMap map) throws MetaException {
		User user = require("exitEditMode", UserRights.ADMIN, UserRights.GESTOR);
		SurgicalCenterDaemon.getInstance().requestMapUpdate(user, map);
	}

	@Override
	public void removeSurgeryNotification(int id) throws MetaException {
		require("removeSurgeryNotification", UserRights.ADMIN, UserRights.GESTOR);
		SurgicalCenterDaemon.getInstance().removeSurgeryNotification(id);
	}

	@Override
	public SurgeryMap resetSurgeryMap(SurgeryMap map) throws MetaException {
		User user = require("resetSurgeryMap", UserRights.ADMIN, UserRights.GESTOR);
		return MapUtils.resetSurgeryMap(map, user);
	}

	@Override
	public ModelData getPatientIntegrationFromSurgery(int surgeryId) throws MetaException {
		require("getPatientIntegrationFromSurgery", UserRights.all());

		if (!"true".equals(Config.get("mv.dbenabled"))) {
			LOG.warn("getPatientIntegrationFromSurgery: HIS DB ABSENT");
			throw new MetaException("Integração com sistema de gestão hospitalar desabilitada");
		} else if ("TASY".equals(Config.get("surgery.mode"))) {
			// TODO
			LOG.warn("getPatientIntegrationFromSurgery: HIS DB ABSENT");
			throw new MetaException("Integração com sistema de gestão hospitalar desabilitada");
		}

		Connection con = null;
		PreparedStatement ps = null;
		ResultSet r = null;
		try {
			con = Tools.getCon();
			ps = con.prepareStatement("SELECT id_mv FROM surgeries WHERE id_surgery=?");
			ps.setInt(1, surgeryId);
			LOG.debug(Tools.stripObject(ps));
			r = ps.executeQuery();
			if (!r.next())
				throw new MetaException("Nenhum atendimento encontrado para esta cirurgia");
			int mvSurgeryId = r.getInt("id_mv");
			DbUtils.closeQuietly(con, ps, r);

			con = Tools.getMvCon();
			ps = con.prepareStatement(
					"SELECT NM_PACIENTE, TO_CHAR(DT_NASCIMENTO,'DD/MM/YYYY') AS DT_NASCIMENTO, CD_ATENDIMENTO, CD_LEITO "
							+
							"FROM VW_ATENDIMENTO WHERE CD_AVISO_CIRURGIA=?");
			ps.setInt(1, mvSurgeryId);
			r = ps.executeQuery();
			if (!r.next())
				throw new MetaException("Nenhum atendimento encontrado para o aviso de cirurgia " + mvSurgeryId);

			BaseModel m = new BaseModel();
			m.set("patient_name", r.getString("NM_PACIENTE"));
			m.set("birth_date", r.getString("DT_NASCIMENTO"));
			m.set("id_mv", r.getString("CD_ATENDIMENTO"));
			Bed bed = InterfacesDaemon.getInstance().getBedByMvId(r.getInt("CD_LEITO") + "");
			m.set("id_bed", bed != null ? bed.getIdBed() : null);
			return m;
		} catch (Exception e) {
			LOG.error("getMvAttendanceFromSurgery");
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}

	@Override
	public ModelData getSurgeryTransport(int surgeryId) throws MetaException {
		requireFrequent("getSurgeryTransport", UserRights.ADMIN, UserRights.GESTOR);

		Connection con = null;
		PreparedStatement ps = null;
		ResultSet r = null;
		try {
			con = Tools.getCon();
			ps = con.prepareStatement(
					"SELECT * FROM view_transports t INNER JOIN surgeries s ON t.id_transport=s.id_transport WHERE s.id_surgery=?");
			ps.setInt(1, surgeryId);
			LOG.trace(Tools.stripObject(ps));
			r = ps.executeQuery();
			if (!r.next())
				return null;

			BaseModel model = new BaseModel();
			model.set("id_patient", r.getString("id_patient"));
			model.set("cancel_reason", r.getString("cancel_reason"));
			for (int i = 0; i < 5; i++) {
				String date = "t" + i + "_date";
				model.set(date, r.getString(date));
			}
			return model;
		} catch (Exception e) {
			LOG.error("getSurgeryTransport", e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}

	@Override
	public void surgeryTransportRequested(int id, Integer newTransportId) throws MetaException {
		User user = require("surgeryTransportRequested", UserRights.ADMIN, UserRights.GESTOR);
		Surgery surgery = SurgicalCenterDaemon.getInstance().getSurgeryById(id);
		surgery.setTransportId(newTransportId);
		MapUtils.updateSurgeryEx(surgery);
		EventData eventData = new EventData(EventSources.WEB, user.getLogin(),
				DateUtils.getIsoDateTime(System.currentTimeMillis()));
		SurgicalCenterDaemon.getInstance().updateSurgeryStep(surgery, SurgerySteps.TRANSPORT_REQ, eventData);
	}

	@Override
	public Map<Integer, SurgeryRoomInfo> getSurgeryRoomInfo() throws MetaException {
		requireFrequent("getSurgeryRoomInfo", UserRights.ADMIN, UserRights.GESTOR);
		return SurgicalCenterDaemon.getInstance().getRoomInfo();
	}

	@Override
	public void updateSurgeryRoomAgent(int mapId, int roomId, boolean nr, Integer agentId) throws MetaException {
		requireFrequent("updateSurgeryRoomAgent", UserRights.ADMIN, UserRights.GESTOR);
		MapUtils.updateSurgeryRoomAgent(mapId, roomId, nr, agentId);
	}

	@Override
	public ModelData getSurgeryMonitorData() throws MetaException {
		requireFrequent("getSurgeryMonitorData", UserRights.ADMIN, UserRights.GESTOR, UserRights.PAINEL);
		BaseModel model = new BaseModel();
		model.set("rooms", SurgicalCenterDaemon.getInstance().getRoomMonitorData());
		List<ModelData> agents = new ArrayList<ModelData>();
		agents.addAll(HandsetTaskManager.getInstance().getAgents(StaffGroupTypes.CODES, null, false));
		agents.addAll(HandsetTaskManager.getInstance().getAgents(StaffGroupTypes.TRANSPORT, null, false));
		model.set("agents", agents);
		return model;
	}

	@Override
	public List<ModelData> getSurgeonsMonitorData() throws MetaException {
		requireFrequent("getSurgeonMonitorData", UserRights.ADMIN, UserRights.GESTOR, UserRights.PAINEL);
		return SurgicalCenterDaemon.getInstance().getSurgeonsMonitorData();
	}

	@Override
	public void updatePatientDelay(int surgeryId, Integer patientDelayId) throws MetaException {
		require("updatePatientDelay", UserRights.ADMIN, UserRights.GESTOR);
		SurgicalCenterDaemon.getInstance().updatePatientDelay(surgeryId, patientDelayId);
	}

	@Override
	public Surgery refreshSurgeryData(int id) throws MetaException {
		require("refreshSurgeryData", UserRights.ADMIN, UserRights.GESTOR);
		return SurgicalCenterDaemon.getInstance().refreshSurgeryData(id);
	}

	@Override
	public void finishHandsetTask(int id) throws MetaException {
		require("finishHandsetTask", UserRights.ADMIN, UserRights.GESTOR);
		HandsetTaskManager.getInstance().removeEvent(id);
	}

	@Override
	public ListLoadResult<ModelData> getBaseStations(ListLoadConfig config) throws MetaException {
		require("getBaseStations", UserRights.ADMIN);

		Connection con = Tools.getCon();
		Statement s = null;
		ResultSet r = null;
		String q = "";

		try {
			q = "SELECT * FROM base_stations";
			if (config != null) {
				String sortField = config.getSortField();
				if (sortField != null) {
					q += " ORDER BY " + sortField;
					if (config.getSortDir().equals(SortDir.DESC))
						q += " DESC";
				}
			}
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			List<ModelData> baseStations = new ArrayList<ModelData>();
			while (r.next()) {
				ModelData bs = new BaseModel();
				bs.set("id_base_station", r.getInt("id_base_station"));
				bs.set("base_station", r.getString("base_station"));
				bs.set("rpn", r.getInt("rpn"));
				baseStations.add(bs);
			}
			return new BaseListLoadResult<ModelData>(baseStations);
		} catch (SQLException e) {
			LOG.error(q, e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	@Override
	public void updateBaseStations(List<RecordChange> changes) throws MetaException {
		require("updateBaseStations", UserRights.ADMIN);
		batchUpdate("base_stations", "id_base_station", changes, null);
	}

	@Override
	public int createBaseStation(ModelData bs) throws MetaException {
		require("createBaseStation", UserRights.ADMIN);

		Connection con = Tools.getCon();
		PreparedStatement ps = null;
		ResultSet r = null;
		String q = "";

		try {
			q = "INSERT INTO base_stations (rpn, base_station) VALUES (?,?)";

			ps = con.prepareStatement(q, Statement.RETURN_GENERATED_KEYS);
			int i = 1;
			ps.setInt(i++, bs.get("rpn"));
			ps.setString(i++, bs.get("base_station"));
			LOG.debug(Tools.stripObject(ps));

			ps.executeUpdate();
			r = ps.getGeneratedKeys();
			r.next();

			int id = r.getInt(1);

			return id;
		} catch (SQLException | NullPointerException e) {
			LOG.error(Tools.stripObject(ps));
			handleInsertUpdateException(e);
			return 0;
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}

	@Override
	public void deleteBaseStation(int id) throws MetaException {
		require("deleteBaseStation", UserRights.ADMIN);
		deleteRecord("base_stations", "id_base_station", id);
	}

	@Override
	public HandsetSensors readHandsetSensors(String address) throws MetaException {
		require("readHandsetSensors", UserRights.ADMIN);
		try {
			HandsetSensors config = new HandsetSensors();
			Spectralink spectralink = Spectralink.getInstance();

			SpectralinkRequest r = null;
			HashMap<String, Object> resp = null;

			if ("true".equals(Config.get("sl.alarm_retry_config"))) {
				r = spectralink.alarmRetryQuery(address);
				resp = r.getResponse();
				if (!r.isClear())
					throw new MetaException(r.getError());
				if (resp.containsKey("avg_time_between_retry")) {
					config.setNotificationInterval((int) resp.get("avg_time_between_retry"));
				}
			}

			r = spectralink.sensorConfigQuery(Spectralink.HE_NOT_MOVING, address);
			resp = r.getResponse();
			if (!r.isClear())
				throw new MetaException(r.getError());
			byte[] data = (byte[]) resp.get("data");
			config.setMotion(data[1] & Spectralink.HE_SENSIBILITY_MASK);
			if (config.getMotion() > 0) {
				config.setPreAlarm(data[0] & Spectralink.HE_PREALARM_MASK);
				if (data.length > 2)
					config.setThreshold(data[2] & Spectralink.HE_THRESHOLD_MASK);
			}

			r = spectralink.sensorConfigQuery(Spectralink.HE_NOT_VERTICAL, address);
			resp = r.getResponse();
			if (!r.isClear())
				throw new MetaException(r.getError());
			data = (byte[]) resp.get("data");
			config.setInclination(data[1] & Spectralink.HE_SENSIBILITY_MASK);
			if (config.getInclination() > 0) {
				config.setPreAlarm(data[0] & Spectralink.HE_PREALARM_MASK);
				if (data.length > 2)
					config.setThreshold(data[2] & Spectralink.HE_THRESHOLD_MASK);
			}

			return config;
		} catch (Exception e) {
			throw new MetaException(e.getMessage());
		}
	}

	@Override
	public void writeHandsetSensors(String address, HandsetSensors config) throws MetaException {
		require("writeHandsetSensors", UserRights.ADMIN);

		try {
			Spectralink spectralink = Spectralink.getInstance();

			SpectralinkRequest r = null;

			if ("true".equals(Config.get("sl.alarm_retry_config"))) {
				r = spectralink.alarmRetryConfig(address, 0, 0, config.getNotificationInterval(), 0, 0, 0, "");
				r.getResponse();
				if (!r.isClear())
					throw new MetaException(r.getError());
			}

			if (config.getMotion() == 0) {
				r = spectralink.sensorNoMoveConfig(address, 0, 0, false, 0);
			} else {
				r = spectralink.sensorNoMoveConfig(address, config.getPreAlarm(), config.getMotion(), true,
						config.getThreshold());
			}
			r.getResponse();
			if (!r.isClear())
				throw new MetaException(r.getError());

			if (config.getMotion() == 0) {
				r = spectralink.sensorNotVerticalConfig(address, 0, 0, 0);
			} else {
				r = spectralink.sensorNotVerticalConfig(address, config.getPreAlarm(), config.getInclination(),
						config.getThreshold());
			}
			r.getResponse();
			if (!r.isClear())
				throw new MetaException(r.getError());

		} catch (Exception e) {
			throw new MetaException(e.getMessage());
		}
	}

	@Override
	public PagingLoadResult<ModelData> getHandsetSensorEvents(FilterPagingLoadConfig config) throws MetaException {
		require("getHandsetSensorEvents", UserRights.all());

		Connection con = Tools.getCon();
		Statement s = null;
		ResultSet r = null;
		String q = "";

		try {
			int totalLength = 0;
			String where = getWhereFromFilter(config.getFilterConfigs(), true);
			q = "SELECT COUNT(*) FROM view_handset_events" + where;
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);
			r.next();
			totalLength = r.getInt(1);

			s.close();
			s = null;
			r.close();
			r = null;

			q = "SELECT * FROM view_handset_events" + where;
			String sortField = config.getSortField();
			if (sortField != null) {
				q += " ORDER BY " + sortField;
				if (config.getSortDir().equals(SortDir.DESC))
					q += " DESC";
			}
			q += " LIMIT " + config.getOffset() + "," + config.getLimit();
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			List<ModelData> events = new ArrayList<ModelData>();
			while (r.next()) {
				ModelData event = new BaseModel();
				event.set("id_handset_event", r.getInt("id_handset_event"));
				event.set("address", r.getString("address"));
				event.set("handset", r.getString("handset"));
				event.set("t0", r.getLong("t0"));
				event.set("id_t0_event_source", r.getInt("id_t0_event_source"));
				event.set("t0_event_source", r.getString("t0_event_source"));
				event.set("t0_event_data", r.getString("t0_event_data"));
				event.set("t1", (Long) r.getObject("t1"));
				event.set("id_t1_event_source", (Integer) r.getObject("id_t1_event_source"));
				event.set("t1_event_source", r.getString("t1_event_source"));
				event.set("t1_event_data", r.getString("t1_event_data"));
				event.set("t2", (Long) r.getObject("t2"));
				event.set("id_t2_event_source", (Integer) r.getObject("id_t2_event_source"));
				event.set("t2_event_source", r.getString("t2_event_source"));
				event.set("t2_event_data", r.getString("t2_event_data"));
				event.set("t3", (Long) r.getObject("t3"));
				event.set("id_t3_event_source", (Integer) r.getObject("id_t3_event_source"));
				event.set("t3_event_source", r.getString("t3_event_source"));
				event.set("t3_event_data", r.getString("t3_event_data"));
				event.set("id_staff_member", r.getObject("id_staff_member"));
				event.set("staff_member", r.getString("staff_member"));
				event.set("t0_date", r.getString("t0_date"));
				event.set("t1_date", r.getString("t1_date"));
				event.set("t2_date", r.getString("t2_date"));
				event.set("t3_date", r.getString("t3_date"));
				event.set("ack", (Long) r.getObject("ack"));
				event.set("restore", (Long) r.getObject("restore"));
				event.set("ack_date", r.getString("ack_date"));
				event.set("restore_date", r.getString("restore_date"));
				event.set("accept_time", r.getLong("accept_time"));
				event.set("response_time", r.getLong("response_time"));
				event.set("activity_time", r.getLong("activity_time"));
				event.set("total_time", r.getLong("total_time"));
				event.set("cancel_reason", r.getString("cancel_reason"));
				event.set("remarks", r.getString("remarks"));
				event.set("rpn0", r.getObject("rpn0"));
				event.set("rpn1", r.getObject("rpn1"));
				event.set("rpn2", r.getObject("rpn2"));
				event.set("rpn3", r.getObject("rpn3"));
				event.set("rpn4", r.getObject("rpn4"));
				event.set("rssi0", r.getObject("rssi0"));
				event.set("rssi1", r.getObject("rssi1"));
				event.set("rssi2", r.getObject("rssi2"));
				event.set("rssi3", r.getObject("rssi3"));
				event.set("rssi4", r.getObject("rssi4"));
				for (int i = 0; i < 5; i++) {
					BigDecimal bd = r.getBigDecimal("rssi" + i + "_perc");
					event.set("rssi" + i + "_perc", bd == null ? null : bd.doubleValue());
				}
				events.add(event);
			}
			return new BasePagingLoadResult<ModelData>(events, config.getOffset(), totalLength);
		} catch (SQLException e) {
			LOG.error(q, e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	@Override
	public PagingLoadResult<ModelData> getMsfLogSensors(FilterPagingLoadConfig config) throws MetaException {
		require("getMsfLogSensors", UserRights.all());

		Connection con = Tools.getCon();
		Statement s = null;
		ResultSet r = null;
		String q = "";

		try {
			int totalLength = 0;
			String where = getWhereFromFilter(config.getFilterConfigs(), true);
			q = "SELECT COUNT(*) FROM view_msf_log3" + where;
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);
			r.next();
			totalLength = r.getInt(1);

			s.close();
			s = null;
			r.close();
			r = null;

			q = "SELECT * FROM view_msf_log3" + where;
			String sortField = config.getSortField();
			if (sortField != null) {
				q += " ORDER BY " + sortField;
				if (config.getSortDir().equals(SortDir.DESC))
					q += " DESC";
			}
			q += " LIMIT " + config.getOffset() + "," + config.getLimit();
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			List<ModelData> events = new ArrayList<ModelData>();
			while (r.next()) {
				ModelData event = new BaseModel();
				event.set("id_msf_log", r.getInt("id_msf_log"));
				event.set("id_handset_event", r.getInt("id_handset_event"));
				event.set("alarm_handset", r.getString("alarm_handset"));
				event.set("alarm_address", r.getString("alarm_address"));
				event.set("alarm_staff_member", r.getString("alarm_staff_member"));
				event.set("id_msf_state", r.getInt("id_msf_state"));
				event.set("id_handset", r.getInt("id_handset"));
				event.set("handset", r.getString("handset"));
				event.set("staff_member", r.getString("staff_member"));
				event.set("address", r.getString("address"));
				event.set("s0_t1", (Long) r.getObject("s0_t1"));
				event.set("s1_t1", (Long) r.getObject("s1_t1"));
				event.set("s2_t1", (Long) r.getObject("s2_t1"));
				event.set("s0_elapsed", (Long) r.getObject("s0_elapsed"));
				event.set("s1_elapsed", (Long) r.getObject("s1_elapsed"));
				event.set("s2_elapsed", (Long) r.getObject("s2_elapsed"));
				event.set("s0_date", r.getString("s0_date"));
				event.set("s1_date", r.getString("s1_date"));
				event.set("s2_date", r.getString("s2_date"));
				event.set("t0", r.getLong("t0"));
				event.set("t0_date", r.getString("t0_date"));
				event.set("msf_state", r.getString("msf_state"));
				events.add(event);
			}
			return new BasePagingLoadResult<ModelData>(events, config.getOffset(), totalLength);
		} catch (SQLException e) {
			LOG.error(q, e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	@Override
	public void finishHandsetEvent(int id) throws MetaException {
		User user = require("finishHandsetEvent", UserRights.ADMIN);
		HandsetEventsDaemon.getInstance().finish(EventSources.WEB, user.getLogin(), id, null);
	}

	@Override
	public void saveSurgery(Surgery surgery) throws MetaException {
		require("saveSurgery", UserRights.ADMIN, UserRights.GESTOR);
		SurgicalCenterDaemon.getInstance().saveSurgery(surgery);
	}

	@Override
	public List<Surgery> getSurgeries(int mapId) throws MetaException {
		require("getSurgeries", UserRights.ADMIN, UserRights.GESTOR);
		return MapUtils.getLocalSurgeries(mapId);
	}

	@Override
	public void restoreSurgery(int surgeryId) throws MetaException {
		require("restoreSurgery", UserRights.ADMIN, UserRights.GESTOR);
		SurgicalCenterDaemon.getInstance().restoreSurgery(surgeryId);
	}

	@Override
	public void updateBedCentrakMonitors(int bedId, List<Integer> selection) throws MetaException {
		require("updateBedCentrakMonitors", UserRights.ADMIN, UserRights.GESTOR);
		Connection con = Tools.getCon();
		PreparedStatement ps = null;
		try {
			con.setAutoCommit(false);
			ps = con.prepareStatement("DELETE FROM bed_centrak_monitors WHERE id_bed=?");
			ps.setInt(1, bedId);
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
			ps.close();
			for (int id : selection) {
				ps = con.prepareStatement("INSERT INTO bed_centrak_monitors(id_bed, id_centrak_monitor) VALUES (?,?)");
				ps.setInt(1, bedId);
				ps.setInt(2, id);
				LOG.debug(Tools.stripObject(ps));
				ps.executeUpdate();
				ps.close();
			}
			con.commit();
			CentrakDaemon.config();
		} catch (SQLException e) {
			LOG.error(Tools.stripObject(ps), e);
			if (e instanceof SQLException && e.getMessage().contains("Duplicate")) {
				String msg = e.getMessage();
				msg = msg.replace("Duplicate entry", "Valor duplicado");
				msg = msg.substring(0, msg.indexOf("for key"));
				throw new MetaException(msg);
			}
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.rollbackAndCloseQuietly(con);
			DbUtils.closeQuietly(ps);
			try {
				con.setAutoCommit(true);
			} catch (Exception e) {
			}
		}
	}

	@Override
	public List<KeyValueModel> getTagAssociationMonitors(List<Integer> types) throws MetaException {
		require("getCheckinMonitors", UserRights.all());

		Connection con = Tools.getCon();
		PreparedStatement ps = null;
		ResultSet r = null;
		try {
			String inClause = types.toString().replaceAll("\\[|\\]", "");
			ps = con.prepareStatement(
					"SELECT c.id_centrak_monitor_type, c.id_centrak_monitor, b.building, b.wing, b.room, b.bed, b.beds, c.monitor "
							+
							"FROM bed_centrak_monitors a " +
							"INNER JOIN view_beds b ON a.id_bed=b.id_bed " +
							"INNER JOIN centrak_monitors c ON a.id_centrak_monitor=c.id_centrak_monitor " +
							"WHERE c.id_centrak_monitor_type IN (" + inClause + ")");
			LOG.debug(Tools.stripObject(ps));
			r = ps.executeQuery();

			List<KeyValueModel> list = new ArrayList<KeyValueModel>();
			while (r.next()) {
				BaseModel bed = new BaseModel();
				bed.set("building", r.getString("building"));
				bed.set("wing", r.getString("wing"));
				bed.set("room", r.getString("room"));
				bed.set("bed", r.getString("bed"));
				bed.set("beds", r.getInt("beds"));

				KeyValueModel kvm = new KeyValueModel(r.getInt("id_centrak_monitor"), Tools.getDefaultLocation(bed));
				kvm.set("monitor", r.getInt("monitor"));
				kvm.set("id_centrak_monitor_type", r.getInt("id_centrak_monitor_type"));
				list.add(kvm);
			}

			return list;
		} catch (Exception e) {
			LOG.error(Tools.stripObject(ps), e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}

	@Override
	public int updateSurgeryTag(Surgery surgery, int tag, int monitor, boolean force) throws MetaException {
		getSession();
		require("updateSurgeryTag", UserRights.ADMIN, UserRights.GESTOR, UserRights.AUXILIAR);
		return SurgicalCenterDaemon.getInstance().udpateSurgeryTag(surgery, tag, monitor, force);
	}

	@Override
	public void removeSurgeryTag(Surgery surgery, int tag) throws MetaException {
		require("removeSurgeryTag", UserRights.ADMIN, UserRights.GESTOR);
		SurgicalCenterDaemon.getInstance().removeSurgeryTag(surgery, tag);
	}

	@Override
	public Surgery addTestSurgery(SurgeryMap map, Surgery s) throws MetaException {
		require("addTestSurgery", UserRights.ADMIN);
		return SurgicalCenterDaemon.getInstance().addTestSurgery(map, s);
	}

	@Override
	public int createCentrakMonitor(CentrakMonitor monitor) throws MetaException {
		require("createCentrakMonitor", UserRights.ADMIN);

		Connection con = null;
		PreparedStatement ps = null;
		ResultSet r = null;
		try {
			con = Tools.getCon();
			ps = con.prepareStatement("INSERT INTO centrak_monitors "
					+ "(centrak_monitor, monitor, id_centrak_monitor_type, out_of_range) "
					+ "VALUES (?,?,?,?)", PreparedStatement.RETURN_GENERATED_KEYS);
			int i = 1;
			ps.setString(i++, monitor.getCentrakMonitor());
			ps.setInt(i++, monitor.getMonitor());
			ps.setInt(i++, monitor.getCentrakMonitorTypeId());
			ps.setBoolean(i++, monitor.isOutOfRange());
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
			r = ps.getGeneratedKeys();
			r.next();
			int newId = r.getInt(1);
			CentrakDaemon.config();
			return newId;
		} catch (Exception e) {
			LOG.error("createCentrakMonitor", e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}

	@Override
	public void deleteCentrakMonitor(int id) throws MetaException {
		require("deleteCentrakMonitor", UserRights.ADMIN);
		deleteRecord("centrak_monitors", "id_centrak_monitor", id);
		CentrakDaemon.config();
	}

	@Override
	public ListLoadResult<CentrakMonitor> getCentrakMonitors(ListLoadConfig config) throws MetaException {
		require("getCentrakMonitors", UserRights.ADMIN);

		Connection con = Tools.getCon();
		Statement s = null;
		ResultSet r = null;
		try {
			String q = "SELECT * FROM centrak_monitors";
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);
			List<CentrakMonitor> list = new ArrayList<CentrakMonitor>();
			while (r.next()) {
				CentrakMonitor cm = new CentrakMonitor();
				cm.setCentrakMonitorId(r.getInt("id_centrak_monitor"));
				cm.setCentrakMonitor(r.getString("centrak_monitor"));
				cm.setCentrakMonitorTypeId(r.getInt("id_centrak_monitor_type"));
				cm.setMonitor(r.getInt("monitor"));
				cm.setOutOfRange(r.getBoolean("out_of_range"));
				cm.setLbi((Boolean) r.getObject("lbi"));
				cm.setLastRead((Long) r.getObject("last_read"));
				list.add(cm);
			}
			CentrakDaemon.config();
			return new BaseListLoadResult<CentrakMonitor>(list);
		} catch (SQLException e) {
			LOG.error("getCentrakMonitors", e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	@Override
	public void updateCentrakMonitors(List<RecordChange> changes) throws MetaException {
		require("updateCentrakMonitors", UserRights.ADMIN);
		batchUpdate("centrak_monitors", "id_centrak_monitor", changes, null);
		CentrakDaemon.config();
	}

	@Override
	public List<ModelData> getActiveCentrakTags() throws MetaException {
		requireFrequent("getActiveCentrakTags", UserRights.all());

		return CentrakDaemon.getTrackingData();
	}

	@Override
	public PagingLoadResult<Asset> getAssets(FilterPagingLoadConfig config) throws MetaException {
		require("getAssets", UserRights.all());

		Connection con = Tools.getCon();
		Statement s = null;
		ResultSet r = null;
		String q = "";

		try {
			int totalLength = 0;
			String where = "";

			if (config != null) {
				where = getWhereFromFilter(config.getFilterConfigs());
				q = "SELECT COUNT(*) FROM view_assets" + where;
				LOG.debug(q);
				s = con.createStatement();
				r = s.executeQuery(q);
				r.next();
				totalLength = r.getInt(1);

				s.close();
				s = null;
				r.close();
				r = null;
			}

			q = "SELECT * FROM view_assets" + where;
			if (config != null) {
				String sortField = config.getSortField();
				if (sortField != null) {
					q += " ORDER BY " + sortField;
					if (config.getSortDir().equals(SortDir.DESC))
						q += " DESC";
				}
				q += " LIMIT " + config.getOffset() + "," + config.getLimit();
			}
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			List<Asset> assets = new ArrayList<Asset>();
			while (r.next()) {
				Asset asset = new Asset();
				asset.setAssetId(r.getInt("id_asset"));
				asset.setAsset(r.getString("asset"));
				asset.setCode(r.getString("code"));
				asset.setRemarks(r.getString("remarks"));
				asset.setTagId(r.getInt("id_centrak_tag"));
				asset.setTag(r.getInt("tag"));

				Bed bed = new Bed();
				bed.setBuilding(r.getString("building"));
				bed.setWing(r.getString("wing"));
				bed.setRoom(r.getString("room"));
				bed.setBed(r.getString("bed"));
				bed.setBeds(r.getInt("beds"));
				if (bed.getBuilding() != null) {
					asset.setLocation(Tools.getDefaultLocation(bed));
				}

				assets.add(asset);
			}

			return new BasePagingLoadResult<Asset>(assets, config == null ? 0 : config.getOffset(), totalLength);
		} catch (SQLException e) {
			LOG.error(q, e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	@Override
	public int createAsset(Asset asset) throws MetaException {
		require("createAsset", UserRights.ADMIN, UserRights.AUXILIAR);

		Connection con = Tools.getCon();
		PreparedStatement ps = null;
		ResultSet r = null;
		String q = "";

		try {
			q = "INSERT INTO assets (asset, code, remarks) VALUES (?, ?, ?)";

			ps = con.prepareStatement(q, Statement.RETURN_GENERATED_KEYS);
			int i = 1;

			ps.setString(i++, asset.getAsset());
			ps.setString(i++, asset.getCode());
			ps.setString(i++, asset.getRemarks());
			LOG.debug(Tools.stripObject(ps));

			ps.executeUpdate();
			r = ps.getGeneratedKeys();
			r.next();

			int id = r.getInt(1);

			return id;
		} catch (SQLException | NullPointerException e) {
			LOG.error(Tools.stripObject(ps));
			handleInsertUpdateException(e);
			return 0;
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}

	@Override
	public void deleteAsset(int id) throws MetaException {
		require("deleteAsset", UserRights.ADMIN, UserRights.AUXILIAR);
		deleteRecord("assets", "id_asset", id);
	}

	@Override
	public Asset updateAssetTag(Asset asset, int tag, int monitor, boolean force) throws MetaException {
		require("updateAssetTag", UserRights.ADMIN, UserRights.GESTOR, UserRights.AUXILIAR);
		asset.setTagId(CentrakDaemon.associateTag(null, null, asset, tag, monitor, force));
		asset.setTag(tag);

		Connection con = null;
		PreparedStatement ps = null;
		try {
			con = Tools.getCon();
			ps = con.prepareStatement("UPDATE assets SET id_centrak_tag=? WHERE id_asset=?");
			ps.setInt(1, asset.getTagId());
			ps.setInt(2, asset.getAssetId());
			ps.executeUpdate();

			return asset;
		} catch (Exception e) {
			LOG.error("updateAssetTag", e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, ps, null);
		}
	}

	@Override
	public void updateAssets(List<RecordChange> changes) throws MetaException {
		require("updateAssets", UserRights.ADMIN, UserRights.AUXILIAR);
		batchUpdate("assets", "id_asset", changes, null);
	}

	@Override
	public void removeAssetTag(int assetId, int tag) throws MetaException {
		require("removeAssetTag", UserRights.ADMIN, UserRights.GESTOR);

		Connection con = null;
		PreparedStatement ps = null;
		try {
			CentrakDaemon.checkoutTag(tag);

			con = Tools.getCon();
			ps = con.prepareStatement("UPDATE assets SET id_centrak_tag=NULL WHERE id_asset=?");
			ps.setInt(1, assetId);
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
		} catch (Exception e) {
			LOG.error("removeAssetTag", e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, ps, null);
		}
	}

	@Override
	public StaffMember updateStaffMemberTag(StaffMember agent, int tag, int monitor, boolean force)
			throws MetaException {
		getSession();
		require("updateStaffMemberTag", UserRights.ADMIN, UserRights.GESTOR, UserRights.AUXILIAR);
		agent.setTagId(CentrakDaemon.associateTag(null, agent, null, tag, monitor, force));
		agent.setTag(tag);

		Connection con = null;
		PreparedStatement ps = null;
		ResultSet r = null;
		try {
			con = Tools.getCon();
			ps = con.prepareStatement("UPDATE staff_members SET id_centrak_tag=? WHERE id_staff_member=?");
			ps.setInt(1, agent.getTagId());
			ps.setInt(2, agent.getIdStaff());
			ps.executeUpdate();

			return agent;
		} catch (Exception e) {
			LOG.error("updateStaffMemberTag", e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}

	@Override
	public void removeStaffMemberTag(int staffMemberId, int tag) throws MetaException {
		require("removeStaffMemberTag", UserRights.ADMIN, UserRights.GESTOR);

		Connection con = null;
		PreparedStatement ps = null;
		try {
			CentrakDaemon.checkoutTag(tag);

			con = Tools.getCon();
			ps = con.prepareStatement("UPDATE staff_members SET id_centrak_tag=NULL WHERE id_staff_member=?");
			ps.setInt(1, staffMemberId);
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
		} catch (Exception e) {
			LOG.error("removeStaffMemberTag", e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, ps, null);
		}
	}

	@Override
	public ListLoadResult<User> getSessions() throws MetaException {
		require("getSessions", UserRights.ADMIN);
		return new BaseListLoadResult<User>(SystemBootstrap.getSessionUsers());
	}

	@Override
	public ListLoadResult<ModelData> getCentrakTrackingData(int surgeryId, int staffId, int assetId, int time)
			throws MetaException {
		requireFrequent("getCentrakTrackingData", UserRights.all());
		Connection con = null;
		PreparedStatement ps = null;
		ResultSet r = null;
		try {
			con = Tools.getCon();
			String query = "SELECT " +
					"ctt.id_centrak_tag_tracking," +
					"ct.id_centrak_tag, ct.tag," +
					"b.building, b.wing, b.room, b.bed, b.beds," +
					"ctt.t0, ctt.t1, ctt.checkout, " +
					"DATE_FORMAT(FROM_UNIXTIME((ctt.t0 / 1000)), '%d/%m/%Y %H:%i:%s') AS d0," +
					"DATE_FORMAT(FROM_UNIXTIME((ctt.t1 / 1000)), '%d/%m/%Y %H:%i:%s') AS d1," +
					"SEC_TO_TIME(((ctt.t1 - ctt.t0) / 1000)) AS duration," +
					"s.id_mv, s.patient, s.setup_start, " +
					"DATE_FORMAT(FROM_UNIXTIME((s.setup_start / 1000)), '%d/%m/%Y %H:%i:%s') AS `surgery_date`," +
					"sm.staff_member, sm.registration," +
					"a.asset, a.`code` " +
					"FROM " +
					"centrak_tag_tracking ctt " +
					"JOIN view_centrak_tags ct ON ctt.id_centrak_tag = ct.id_centrak_tag " +
					"JOIN view_beds b ON ctt.id_bed = b.id_bed " +
					"LEFT JOIN surgeries s ON ct.id_surgery=s.id_surgery " +
					"LEFT JOIN staff_members sm ON ct.id_staff_member=sm.id_staff_member " +
					"LEFT JOIN assets a ON ct.id_asset=a.id_asset " +
					"WHERE ";
			if (time > 0) {
				Calendar cal = Calendar.getInstance();
				cal.add(Calendar.HOUR, -time);
				query += "ctt.t0 >= " + cal.getTimeInMillis() + " AND ";
			}
			if (surgeryId != 0) {
				query += "s.id_surgery=? ";
			} else if (staffId != 0) {
				query += "sm.id_staff_member=? ";
			} else if (assetId != 0) {
				query += "a.id_asset=? ";
			}
			query += "ORDER BY ctt.id_centrak_tag_tracking ";
			ps = con.prepareStatement(query);
			if (surgeryId != 0) {
				ps.setInt(1, surgeryId);
			} else if (staffId != 0) {
				ps.setInt(1, staffId);
			} else if (assetId != 0) {
				ps.setInt(1, assetId);
			}
			LOG.debug(Tools.stripObject(ps));
			List<ModelData> tracking = new ArrayList<ModelData>();
			r = ps.executeQuery();
			while (r.next()) {
				BaseModel model = new BaseModel();
				model.set("id_centrak_tag_tracking", r.getInt("id_centrak_tag_tracking"));
				model.set("id_centrak_tag", r.getInt("id_centrak_tag"));
				model.set("tag", r.getInt("tag"));
				Bed bed = new Bed();
				bed.setBuilding(r.getString("building"));
				bed.setWing(r.getString("wing"));
				bed.setRoom(r.getString("room"));
				bed.setBed(r.getString("bed"));
				bed.setBeds(r.getInt("beds"));
				model.set("location", Tools.getDefaultLocation(bed));
				model.set("t0", r.getLong("t0"));
				model.set("t1", r.getLong("t1"));
				model.set("d0", r.getString("d0"));
				model.set("d1", r.getString("d1"));
				model.set("duration", r.getString("duration"));
				model.set("checkout", r.getBoolean("checkout"));
				model.set("id_mv", r.getInt("id_mv"));
				model.set("patient", r.getString("patient"));
				model.set("setup_start", r.getLong("setup_start"));
				model.set("surgery_date", r.getString("surgery_date"));
				model.set("staff_member", r.getString("staff_member"));
				model.set("registration", r.getString("registration"));
				model.set("asset", r.getString("asset"));
				model.set("code", r.getString("code"));
				tracking.add(model);
			}
			return new BaseListLoadResult<ModelData>(tracking);
		} catch (Exception e) {
			LOG.error("getCentrakTrackingData", e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}

	@Override
	public Surgery getSurgeryByMvId(int mvId) throws MetaException {
		getSession();
		require("getSurgeryByMvId", UserRights.all());
		return SurgicalCenterDaemon.getInstance().getSurgeryByMvId(mvId);
	}

	@Override
	public Surgery getSurgeryByMvAttId(int attId) throws MetaException {
		getSession();
		require("getSurgeryByMvAttId", UserRights.all());
		return SurgicalCenterDaemon.getInstance().getSurgeryByMvAttId(attId);
	}

	@Override
	public StaffMember getStaffMemberByRegistration(int registration) throws MetaException {
		getSession();
		require("getStaffMemberByRegistration", UserRights.all());

		Connection con = null;
		PreparedStatement ps = null;
		ResultSet r = null;

		try {
			con = Tools.getCon();
			ps = con.prepareStatement("SELECT * FROM view_staff_members WHERE registration=?");
			ps.setInt(1, registration);
			LOG.debug(Tools.stripObject(ps));
			r = ps.executeQuery();
			if (!r.next())
				return null;
			StaffMember member = new StaffMember();
			member.setIdStaff(r.getInt("id_staff_member"));
			member.setStaff(r.getString("staff_member"));
			member.setCard((Long) r.getObject("card"));
			member.setPager(r.getString("pager"));
			member.setRegistration(r.getString("registration"));
			member.setPassword(r.getString("password"));
			member.setRemarks(r.getString("remarks"));
			member.setLastTask((Long) r.getObject("last_task"));
			member.setLoginData(r.getString("login_data"));
			member.setDataLabel(r.getString("data_label"));
			member.setTimeouts(r.getInt("timeouts"));
			member.setRejections(r.getInt("rejections"));
			member.setCalls(r.getInt("calls"));
			member.setHandsetAlarmSetupId((Integer) r.getObject("id_handset_alarm_setup"));
			member.set("groups", r.getString("groups"));
			member.set("id_groups", r.getString("id_groups"));
			member.setTagId(r.getInt("id_centrak_tag"));
			member.setTag(r.getInt("tag"));

			Bed bed = new Bed();
			bed.setBuilding(r.getString("building"));
			bed.setWing(r.getString("wing"));
			bed.setRoom(r.getString("room"));
			bed.setBed(r.getString("bed"));
			bed.setBeds(r.getInt("beds"));
			if (bed.getBuilding() != null) {
				member.setLocation(Tools.getDefaultLocation(bed));
			}

			return member;
		} catch (SQLException e) {
			LOG.error("getStaffMemberByRegistration", e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}

	@Override
	public String checkoutTag(int tag, String code) throws MetaException {
		getSession();
		require("checkoutTag", UserRights.ADMIN, UserRights.GESTOR, UserRights.AUXILIAR);
		return CentrakDaemon.checkoutTagAndReferences(tag, code);
	}

	@Override
	public PagingLoadResult<ModelData> getCentrakTrackingReport(FilterPagingLoadConfig config) throws MetaException {
		require("getCentrakTrackingReport", UserRights.all());
		Connection con = null;
		PreparedStatement ps = null;
		ResultSet r = null;
		try {
			con = Tools.getCon();
			if (config.getFilterConfigs() != null) {
				for (FilterConfig c : config.getFilterConfigs()) {
					if (c.getField().equals("checkout")) {
						c.setField("ctt.checkout");
					}
				}
			}
			String where = getWhereFromFilter(config.getFilterConfigs(), false);
			if (!where.isEmpty()) {
				where = where.replace("id_centrak_tag", "ct.id_centrak_tag");
				where = where.replace("id_mv", "s.id_mv");
				where = where.replace("patient", "s.patient");
				where = where.replace("setup_start", "s.setup_start");
				where = where.replace("staff_member", "sm.staff_member");
				where = where.replace("registration", "sm.registration");
				where = where.replace("asset", "a.asset");
				where = where.replace("code", "a.code");
				where = where.replace("duration", "((ctt.t1 - ctt.t0) / 1000)");
			}
			String query = "SELECT " +
					"ctt.id_centrak_tag_tracking," +
					"ct.id_centrak_tag, ct.tag," +
					"b.id_building, b.building, b.id_wing, b.wing, b.id_room, b.room, b.id_bed, b.bed, b.beds," +
					"ctt.t0, ctt.t1, ctt.checkout, " +
					"DATE_FORMAT(FROM_UNIXTIME((ctt.t0 / 1000)), '%d/%m/%Y %H:%i:%s') AS t0_date," +
					"DATE_FORMAT(FROM_UNIXTIME((ctt.t1 / 1000)), '%d/%m/%Y %H:%i:%s') AS t1_date," +
					"((ctt.t1 - ctt.t0) / 1000) AS duration," +
					"s.id_mv, s.patient, s.setup_start, " +
					"DATE_FORMAT(FROM_UNIXTIME((s.setup_start / 1000)), '%d/%m/%Y %H:%i:%s') AS `surgery_date`," +
					"sm.staff_member, sm.registration," +
					"a.asset, a.`code` " +
					"FROM " +
					"centrak_tag_tracking ctt " +
					"JOIN view_centrak_tags ct ON ctt.id_centrak_tag = ct.id_centrak_tag " +
					"JOIN view_beds b ON ctt.id_bed = b.id_bed " +
					"LEFT JOIN surgeries s ON ct.id_surgery=s.id_surgery " +
					"LEFT JOIN staff_members sm ON ct.id_staff_member=sm.id_staff_member " +
					"LEFT JOIN assets a ON ct.id_asset=a.id_asset " + where;
			String countQuery = "SELECT COUNT(*) FROM (" + query + ") x";
			ps = con.prepareStatement(countQuery);
			LOG.debug(Tools.stripObject(ps));
			r = ps.executeQuery();
			r.next();
			int totalLength = r.getInt(1);
			DbUtils.closeQuietly(null, ps, r);

			String sortField = config.getSortField();
			if (sortField != null) {
				query += " ORDER BY " + sortField;
				if (config.getSortDir().equals(SortDir.DESC))
					query += " DESC";
			}
			query += " LIMIT " + config.getOffset() + "," + config.getLimit();

			ps = con.prepareStatement(query);
			LOG.debug(Tools.stripObject(ps));
			List<ModelData> tracking = new ArrayList<ModelData>();
			r = ps.executeQuery();
			while (r.next()) {
				BaseModel model = new BaseModel();
				model.set("id_centrak_tag_tracking", r.getInt("id_centrak_tag_tracking"));
				model.set("id_centrak_tag", r.getInt("id_centrak_tag"));
				model.set("tag", r.getInt("tag"));
				model.set("building", r.getString("building"));
				model.set("wing", r.getString("wing"));
				model.set("room", r.getString("room"));
				model.set("bed", r.getString("bed"));
				model.set("id_building", r.getInt("id_building"));
				model.set("id_wing", r.getInt("id_wing"));
				model.set("id_room", r.getInt("id_room"));
				model.set("id_bed", r.getInt("id_bed"));
				model.set("t0", r.getLong("t0"));
				model.set("t1", r.getLong("t1"));
				model.set("t0_date", r.getString("t0_date"));
				model.set("t1_date", r.getString("t1_date"));
				model.set("duration", r.getLong("duration"));
				model.set("checkout", r.getBoolean("checkout"));
				model.set("id_mv", (Integer) r.getObject("id_mv"));
				model.set("patient", r.getString("patient"));
				model.set("setup_start", (Long) r.getObject("setup_start"));
				model.set("surgery_date", r.getString("surgery_date"));
				model.set("staff_member", r.getString("staff_member"));
				model.set("registration", r.getString("registration"));
				model.set("asset", r.getString("asset"));
				model.set("code", r.getString("code"));
				tracking.add(model);
			}
			return new BasePagingLoadResult<ModelData>(tracking, config.getOffset(), totalLength);
		} catch (Exception e) {
			LOG.error("getCentrakTrackingReport", e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}

	@Override
	public PagingLoadResult<ModelData> getCleaningNoc(FilterPagingLoadConfig config) throws MetaException {
		require("getCleaningNoc", UserRights.all());

		Connection con = Tools.getCon();
		Statement s = null;
		ResultSet r = null;
		String q = "";

		try {
			int totalLength = 0;
			String where = getWhereFromFilter(config.getFilterConfigs(), false);
			q = "SELECT COUNT(*) FROM view_noc" + where;
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);
			r.next();
			totalLength = r.getInt(1);

			s.close();
			s = null;
			r.close();
			r = null;

			q = "SELECT * FROM view_noc" + where;
			String sortField = config.getSortField();
			if (sortField != null) {
				q += " ORDER BY " + sortField;
				if (config.getSortDir().equals(SortDir.DESC))
					q += " DESC";
			}
			q += " LIMIT " + config.getOffset() + "," + config.getLimit();
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			List<ModelData> models = new ArrayList<ModelData>();
			while (r.next()) {
				ModelData m = new BaseModel();
				m.set("cd_atendimento", r.getInt("cd_atendimento"));
				m.set("cd_leito", r.getInt("cd_leito"));
				m.set("tp_leito", r.getString("tp_leito"));
				m.set("tp_saida_leito", r.getString("tp_saida_leito"));
				m.set("cd_solicitacao_limpeza", r.getObject("cd_solicitacao_limpeza"));
				m.set("cd_solicitacao_manut", r.getObject("cd_solicitacao_manut"));
				m.set("sp", r.getObject("sp"));
				m.set("sp_date", r.getString("sp_date"));
				m.set("ph", r.getObject("ph"));
				m.set("ph_date", r.getString("ph_date"));
				m.set("l0", r.getObject("l0"));
				m.set("l0_date", r.getString("l0_date"));
				m.set("l1", r.getObject("l1"));
				m.set("l1_date", r.getString("l1_date"));
				m.set("p0", r.getObject("p0"));
				m.set("p0_date", r.getString("p0_date"));
				m.set("p1", r.getObject("p1"));
				m.set("p1_date", r.getString("p1_date"));
				m.set("sm", r.getObject("sm"));
				m.set("sm_date", r.getString("sm_date"));
				m.set("m0", r.getObject("m0"));
				m.set("m0_date", r.getString("m0_date"));
				m.set("m1", r.getObject("m1"));
				m.set("m1_date", r.getString("m1_date"));
				m.set("l20", r.getObject("l20"));
				m.set("l20_date", r.getString("l20_date"));
				m.set("l21", r.getObject("l21"));
				m.set("l21_date", r.getString("l21_date"));
				m.set("p20", r.getObject("p20"));
				m.set("p20_date", r.getString("p20_date"));
				m.set("p21", r.getObject("p21"));
				m.set("p21_date", r.getString("p21_date"));
				m.set("cl", r.getObject("cl"));
				m.set("cl_date", r.getString("cl_date"));
				m.set("cm", r.getObject("cm"));
				m.set("cm_date", r.getString("cm_date"));
				m.set("f", r.getObject("f"));
				m.set("f_date", r.getString("f_date"));
				m.set("ag_l", r.getObject("ag_l"));
				m.set("l", r.getObject("l"));
				m.set("ag_p", r.getObject("ag_p"));
				m.set("p", r.getObject("p"));
				m.set("ag_m", r.getObject("ag_m"));
				m.set("m", r.getObject("m"));
				m.set("t", r.getObject("t"));
				m.set("id_building", r.getInt("id_building"));
				m.set("building", r.getString("building"));
				m.set("id_wing", r.getInt("id_wing"));
				m.set("wing", r.getString("wing"));
				m.set("room", r.getString("room"));
				m.set("bed", r.getString("bed"));
				models.add(m);
			}
			return new BasePagingLoadResult<ModelData>(models, config.getOffset(), totalLength);
		} catch (SQLException e) {
			LOG.error(q, e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	@Override
	public PagingLoadResult<ModelData> getCleaningNocAvg(FilterPagingLoadConfig config) throws MetaException {
		require("getCleaningNocAvg", UserRights.all());

		Connection con = Tools.getCon();
		Statement s = null;
		ResultSet r = null;
		String q = "";

		try {
			int totalLength = 0;
			String where = getWhereFromFilter(config.getFilterConfigs(), false);
			q = "SELECT COUNT(*) FROM view_noc_avg" + where;
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);
			r.next();
			totalLength = r.getInt(1);

			s.close();
			s = null;
			r.close();
			r = null;

			q = "SELECT * FROM view_noc_avg" + where;
			String sortField = config.getSortField();
			if (sortField != null) {
				q += " ORDER BY " + sortField;
				if (config.getSortDir().equals(SortDir.DESC))
					q += " DESC";
			}
			q += " LIMIT " + config.getOffset() + "," + config.getLimit();
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			List<ModelData> models = new ArrayList<ModelData>();
			while (r.next()) {
				ModelData m = new BaseModel();
				m.set("sp", r.getString("sp"));
				m.set("ag_l", r.getLong("ag_l"));
				m.set("ag_l_time", r.getString("ag_l_time"));
				m.set("l", r.getLong("l"));
				m.set("l_time", r.getString("l_time"));
				m.set("ag_p", r.getLong("ag_p"));
				m.set("ag_p_time", r.getString("ag_p_time"));
				m.set("p", r.getLong("p"));
				m.set("p_time", r.getString("p_time"));
				m.set("ag_m", r.getLong("ag_m"));
				m.set("ag_m_time", r.getString("ag_m_time"));
				m.set("m", r.getLong("m"));
				m.set("m_time", r.getString("m_time"));
				m.set("t", r.getLong("t"));
				m.set("t_time", r.getString("t_time"));
				models.add(m);
			}
			return new BasePagingLoadResult<ModelData>(models, config.getOffset(), totalLength);
		} catch (SQLException e) {
			LOG.error(q, e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	@Override
	public int updateSurgeryLocation(int tag, int monitor) throws MetaException {
		getSession();
		require("updateSurgeryLocation", UserRights.ADMIN, UserRights.GESTOR, UserRights.AUXILIAR);
		return SurgicalCenterDaemon.getInstance().updateSurgeryLocation(tag, monitor);
	}

	@Override
	public CentrakTagControl createCentrakTagControl(CentrakTagControl tc) throws MetaException {
		require("createCentrakTagControl", UserRights.ADMIN);

		Connection con = null;
		PreparedStatement ps = null;
		ResultSet r = null;
		try {
			tc.setCreated(System.currentTimeMillis());

			con = Tools.getCon();
			ps = con.prepareStatement("INSERT INTO centrak_tag_control "
					+ "(id_centrak_tag_type, tag, created, remarks) "
					+ "VALUES (?,?,?,?)", PreparedStatement.RETURN_GENERATED_KEYS);
			int i = 1;
			ps.setInt(i++, tc.getCentrakTagTypeId());
			ps.setInt(i++, tc.getTag());
			ps.setLong(i++, tc.getCreated());
			ps.setString(i++, tc.getRemarks());
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
			r = ps.getGeneratedKeys();
			r.next();
			tc.setCentrakTagControlId(r.getInt(1));

			return tc;
		} catch (Exception e) {
			LOG.error("createCentrakTagControl", e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}

	@Override
	public void deleteCentrakTagControl(int id) throws MetaException {
		require("deleteCentrakTagControl", UserRights.ADMIN);
		deleteRecord("centrak_tag_control", "id_centrak_tag_control", id);
	}

	@Override
	public ListLoadResult<CentrakTagControl> getCentrakTagControl(ListLoadConfig config) throws MetaException {
		require("getCentrakTagControl", UserRights.ADMIN);

		Connection con = Tools.getCon();
		Statement s = null;
		ResultSet r = null;
		try {
			String q = "SELECT ctc.*," +
					"CASE " +
					"WHEN ct.id_surgery IS NOT NULL THEN " +
					"CONCAT('Aviso: ', s.id_mv, ' - ', s.patient, ' - ', DATE_FORMAT(FROM_UNIXTIME((s.setup_start / 1000)), '%d/%m/%Y %H:%i:%s')) "
					+
					"WHEN ct.id_staff_member IS NOT NULL THEN " +
					"CONCAT('Agente: ', sm.staff_member, ' (', sm.registration, ')') " +
					"WHEN ct.id_asset IS NOT NULL THEN " +
					"CONCAT('Equipamento: ', a.asset, ' (', a.`code`, ')') " +
					"ELSE " +
					"NULL " +
					"END AS association," +
					"ct.checkin, " +
					"cm.centrak_monitor AS location " +
					"FROM centrak_tag_control ctc " +
					"LEFT JOIN centrak_monitors cm ON ctc.monitor=cm.monitor " +
					"LEFT JOIN centrak_tags ct ON ctc.tag=ct.tag AND ct.checkout IS NULL " +
					"LEFT JOIN surgeries s ON ct.id_surgery=s.id_surgery " +
					"LEFT JOIN staff_members sm ON ct.id_staff_member=sm.id_staff_member " +
					"LEFT JOIN assets a ON ct.id_asset=a.id_asset";
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);
			List<CentrakTagControl> list = new ArrayList<CentrakTagControl>();
			while (r.next()) {
				CentrakTagControl tc = new CentrakTagControl();
				tc.setCentrakTagControlId(r.getInt("id_centrak_tag_control"));
				tc.setCentrakTagTypeId(r.getInt("id_centrak_tag_type"));
				tc.setTag(r.getInt("tag"));
				tc.setCreated(r.getLong("created"));
				tc.setRemarks(r.getString("remarks"));
				tc.setMonitor((Integer) r.getObject("monitor"));
				tc.setLocation(r.getString("location"));
				tc.setCheckin((Long) r.getObject("checkin"));
				tc.setAssociation(r.getString("association"));
				tc.setLbi((Boolean) r.getObject("lbi"));
				tc.setLastRead((Long) r.getObject("last_read"));
				list.add(tc);
			}
			return new BaseListLoadResult<CentrakTagControl>(list);
		} catch (SQLException e) {
			LOG.error("getCentrakTagControl", e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}
	}

	@Override
	public void updateCentrakTagControl(List<RecordChange> changes) throws MetaException {
		require("updateCentrakTagControl", UserRights.ADMIN);
		batchUpdate("centrak_tag_control", "id_centrak_tag_control", changes, null);
	}

	@Override
	public List<BaseModel> getWebAgentEvents(String extension) throws MetaException {
		List<BaseModel> events = new ArrayList<BaseModel>();
		Connection con = null;
		PreparedStatement ps = null;
		ResultSet r = null;
		try {
			con = Tools.getCon();
			ps = con.prepareStatement("SELECT " +
					"e.id_event," +
					"e.t0," +
					"e.t0_event_data," +
					"e.t1," +
					"e.t2," +
					"et.event_type," +
					"b.building," +
					"b.wing," +
					"b.room," +
					"b.bed," +
					"b.beds " +
					"FROM `events` e " +
					"INNER JOIN event_types et ON e.id_event_type=et.id_event_type " +
					"INNER JOIN view_beds b ON e.id_bed=b.id_bed " +
					"INNER JOIN wa ON e.id_event=wa.id_event " +
					"WHERE e.t3 IS NULL " +
					"AND wa.reject IS NULL " +
					"AND (e.t1 IS NULL OR (e.t1_event_data=wa.extension)) " +
					"AND wa.extension=?;");
			ps.setString(1, extension);
			LOG.debug(Tools.stripObject(ps));
			r = ps.executeQuery();
			while (r.next()) {
				BaseModel m = new BaseModel();
				m.set("t0", r.getLong("t0"));
				m.set("t0_event_data", r.getString("t0_event_data"));
				m.set("t1", (Long) r.getObject("t1"));
				m.set("t2", (Long) r.getObject("t2"));
				m.set("id_event", r.getInt("id_event"));
				Bed bed = new Bed();
				bed.setBed(r.getString("bed"));
				bed.setRoom(r.getString("room"));
				bed.setWing(r.getString("wing"));
				bed.setBuilding(r.getString("building"));
				bed.setBeds(r.getInt("beds"));
				m.set("bed", bed);
				EventType eventType = new EventType();
				eventType.setEventType(r.getString("event_type"));
				m.set("event_type", eventType);
				m.set("reftime", System.currentTimeMillis());

				events.add(m);
			}

			return events;
		} catch (Exception e) {
			LOG.error("getWebAgentEvents", e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}

	@Override
	public void updateWebAgent(String extension, int eventId, String command) throws MetaException {

		Connection con = null;
		PreparedStatement ps = null;
		try {
			con = Tools.getCon();

			EventItem event = EventsDaemon.getInstance().getEventById(eventId);
			if (event == null)
				throw new MetaException("CÓDIGO JÁ FINALIZADO");
			int eventTypeId = event.getEventType().getIdEventType();
			int bedId = event.getBed().getIdBed();

			switch (command) {
				case "REJECT":
					ps = con.prepareStatement("UPDATE wa SET reject=? WHERE id_event=? AND extension=?");
					break;
				case "ACCEPT":
					if (event.getT1() != null)
						throw new MetaException("CÓDIGO JÁ ACEITO POR OUTRO USUÁRIO");
					EventsDaemon.getInstance().setT1(EventSources.API, extension, eventTypeId, bedId);
					ps = con.prepareStatement("UPDATE wa SET accept=? WHERE id_event=? AND extension=?");
					break;
				case "START":
					if (event.getT2() != null)
						throw new MetaException("CÓDIGO JÁ INICIADO POR OUTRO USUÁRIO");
					EventsDaemon.getInstance().setT2(EventSources.API, extension, eventTypeId, bedId);
					ps = con.prepareStatement("UPDATE wa SET start=? WHERE id_event=? AND extension=?");
					break;
				case "FINISH":
				default:
					EventsDaemon.getInstance().finished(EventSources.API, extension, event, null);
					ps = con.prepareStatement("UPDATE wa SET finish=? WHERE id_event=? AND extension=?");
					break;
			}
			int i = 1;
			ps.setLong(i++, System.currentTimeMillis());
			ps.setInt(i++, eventId);
			ps.setString(i++, extension);
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
		} catch (Exception e) {
			LOG.error("updateWebAgent", e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, ps, null);
		}

	}

	@Override
	public List<ModelData> getCompanionMonitorData() throws MetaException {
		requireFrequent("getCompanionMonitorData", UserRights.ADMIN, UserRights.GESTOR, UserRights.PAINEL);
		return SurgicalCenterDaemon.getInstance().getCompanionMonitorData();
	}

	@Override
	public String getSetting(String key) throws MetaException {
		require("getSettings", UserRights.all());
		return Config.get(key);
	}

}
