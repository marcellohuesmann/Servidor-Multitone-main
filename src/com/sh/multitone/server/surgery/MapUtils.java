package com.sh.multitone.server.surgery;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.lang.reflect.Type;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.KeyManagementException;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.cert.X509Certificate;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.data.ModelData;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;
import com.google.gson.JsonSyntaxException;
import com.sh.multitone.server.interfaces.tasy.hsl.TasyAlergia;
import com.sh.multitone.server.interfaces.tasy.hsl.TasyCirurgia;
import com.sh.multitone.server.interfaces.tasy.hsl.TasyCirurgia.StatusCirurgia;
import com.sh.multitone.server.interfaces.tasy.hsl.TasyCirurgias;
import com.sh.multitone.server.interfaces.tasy.hsl.TasyMedico;
import com.sh.multitone.server.util.Config;
import com.sh.multitone.server.util.DateUtils;
import com.sh.multitone.server.util.DbUtils;
import com.sh.multitone.server.util.Tools;
import com.sh.multitone.shared.DateInterval;
import com.sh.multitone.shared.EventData;
import com.sh.multitone.shared.EventType.EventSources;
import com.sh.multitone.shared.KeyValueModel;
import com.sh.multitone.shared.MetaException;
import com.sh.multitone.shared.Surgery;
import com.sh.multitone.shared.Surgery.SurgeryStates;
import com.sh.multitone.shared.SurgeryMap;
import com.sh.multitone.shared.SurgeryMap.SurgeryMapStates;
import com.sh.multitone.shared.SurgeryRoomInfo;
import com.sh.multitone.shared.SurgeryStep;
import com.sh.multitone.shared.SurgeryStep.SurgerySteps;
import com.sh.multitone.shared.User;


public class MapUtils {
	private static final Logger LOG = LoggerFactory.getLogger(MapUtils.class.getName());
//	private static List<Long> mapsPending = new CopyOnWriteArrayList<Long>();
	
	public static List<Surgery> getLocalSurgeries(SurgeryMap map) throws MetaException {
		return getLocalSurgeries(map.getId(), map.getState());
	}

	public static List<Surgery> getLocalSurgeries(int mapId) throws MetaException {
		return getLocalSurgeries(mapId, null);
	}
	
	private static List<Surgery> getLocalSurgeries(int mapId, SurgeryMapStates mapState) throws MetaException {
		Connection con = null;
		PreparedStatement ps = null;
		ResultSet r = null;

		try {
			con = Tools.getCon();
			String excludeStates = " ";
			if (mapState != null) {
				excludeStates = String.format(" AND id_surgery_state NOT IN (%d,%d) ", SurgeryStates.TRANSFERRED.id, SurgeryStates.CANCELED.id);
			} 
			ps = con.prepareStatement("SELECT "+ 
					"b.map_date AS map_date,"+ 
					"a.id_surgery AS id_surgery,"+ 
					"a.id_surgery_map AS id_surgery_map,"+ 
					"a.id_original_surgery_map AS id_original_surgery_map,"+ 
					"a.id_mv AS id_mv,"+ 
					"a.id_bed AS id_bed,"+ 
					"a.id_surgery_state AS id_surgery_state,"+ 
					"a.schedule_start AS schedule_start,"+ 
					"a.schedule_end AS schedule_end,"+ 
					"a.setup_start AS setup_start,"+ 
					"a.setup_end AS setup_end,"+ 
					"a.current_start AS current_start,"+ 
					"a.current_end AS current_end,"+ 
					"a.patient AS patient,"+ 
					"a.id_mv_surgeon AS id_mv_surgeon,"+ 
					"a.surgeon AS surgeon,"+ 
					"a.id_mv_surgery AS id_mv_surgery,"+ 
					"a.surgery AS surgery,"+ 
					"a.remarks AS remarks,"+ 
					"a.report AS report,"+ 
					"a.id_transport AS id_transport,"+ 
					"GETISODATETIME(a.schedule_start) AS schedule0,"+ 
					"GETISODATETIME(a.schedule_end) AS schedule1,"+ 
					"GETISODATETIME(a.setup_start) AS setup0,"+ 
					"GETISODATETIME(a.setup_end) AS setup1,"+ 
					"GETISODATETIME(a.current_start) AS current0,"+ 
					"GETISODATETIME(a.current_end) AS current1,"+ 
					"GROUP_CONCAT(DISTINCT e.id_surgery_tag ORDER BY e.surgery_tag ASC SEPARATOR ',') AS tags,"+ 
					"GROUP_CONCAT(CONCAT(c.id_surgery_step, "+ 
					"'\\t', "+ 
					"IFNULL(c.id_event_source, '-1'), "+ 
					"'\\t', "+ 
					"IFNULL(CONVERT( c.event_data USING UTF8), "+ 
					"''), "+ 
					"'\\t', "+ 
					"IFNULL(CONVERT( GETISODATETIME(c.date_executed) USING UTF8), "+ 
					"'0')) "+ 
					"ORDER BY c.id_surgery_step ASC "+ 
					"SEPARATOR ',') AS steps,"+ 
					"a.id_patient_delay AS id_patient_delay,"+ 
					"a.surgeon_panel_ready,"+
					"a.priority_cleaning,"+
					"f.patient_delay AS patient_delay,"+
					"a.id_centrak_tag, g.tag, " +
					"GETISODATETIME(a.tag_checkin_date) AS tag_checkin_date," +
					"GETISODATETIME(a.tag_room_date) AS tag_room_date," +
					"GETISODATETIME(a.tag_ar_date) AS tag_ar_date," +
					"GETISODATETIME(a.tag_checkout_date) AS tag_checkout_date " +
					"FROM "+ 
					"surgeries a "+ 
					"INNER JOIN surgery_maps b ON a.id_surgery_map = b.id_surgery_map "+ 
					"INNER JOIN surgery_surgery_steps c ON a.id_surgery = c.id_surgery "+ 
					"LEFT JOIN surgery_surgery_tags d ON a.id_surgery = d.id_surgery "+ 
					"LEFT JOIN surgery_tags e ON d.id_surgery_tag=e.id_surgery_tag "+ 
					"LEFT JOIN patient_delays f ON a.id_patient_delay = f.id_patient_delay "+
					"LEFT JOIN centrak_tags g ON a.id_centrak_tag=g.id_centrak_tag " +
					"WHERE b.id_surgery_map=?" + excludeStates +
					"GROUP BY a.id_surgery");
			ps.setInt(1, mapId);
			LOG.debug(Tools.stripObject(ps));
			r = ps.executeQuery();
			List<Surgery> surgeries = new ArrayList<Surgery>(); 
			while (r.next()) {
				Surgery surgery = new Surgery();
				surgery.setId(r.getInt("id_surgery"));
				surgery.setOriginalMapId(r.getInt("id_original_surgery_map"));
				surgery.setMvId(r.getInt("id_mv"));
				surgery.setBedId(r.getInt("id_bed"));
				surgery.setSurgeryId(r.getInt("id_mv_surgery"));
				surgery.setSurgery(r.getString("surgery"));
				surgery.setSurgeonId(r.getInt("id_mv_surgeon"));
				surgery.setSurgeon(r.getString("surgeon"));
				surgery.setPatient(r.getString("patient"));
				surgery.setScheduleInterval(new DateInterval(r.getString("schedule0"), r.getString("schedule1")));
				surgery.setSetupInterval(new DateInterval(r.getString("setup0"), r.getString("setup1")));
				surgery.setCurrentInterval(new DateInterval(r.getString("current0"), r.getString("current1")));
				surgery.setState(SurgeryStates.fromId(r.getInt("id_surgery_state")));
				surgery.setRemarks(r.getString("remarks"));
				surgery.setReport(gson.fromJson(r.getString("report"), BaseModel.class));
				surgery.setTransportId((Integer) r.getObject("id_transport"));
				surgery.setPatientDelayId((Integer) r.getObject("id_patient_delay"));
				surgery.setTagId(r.getInt("id_centrak_tag"));
				surgery.setTag(r.getInt("tag"));
				String tags = r.getString("tags");
				if (tags != null) {
					for (String t : tags.split(",")) {
						surgery.getTags().add(Integer.parseInt(t));
					}
				}
				surgery.setSurgeonPanelReady(r.getBoolean("surgeon_panel_ready"));
				surgery.setPriorityCleaning(r.getBoolean("priority_cleaning"));
				surgery.setTagCheckin(r.getString("tag_checkin_date"));
				surgery.setTagRoom(r.getString("tag_room_date"));
				surgery.setTagAr(r.getString("tag_ar_date"));
				surgery.setTagCheckout(r.getString("tag_checkout_date"));
				surgeries.add(surgery);
				String steps = r.getString("steps");
//				if (surgery.getMvId() == 291726) { }
				if (steps != null) {
					// id_surgery_step\tid_event_source\tevent_date\tdate_created
					for (String stepData : steps.split(",")) {
						String[] args = stepData.split("\t", 4);
						SurgerySteps s = SurgerySteps.fromId(Integer.parseInt(args[0]));
						EventSources source = EventSources.fromId(Integer.parseInt(args[1]));
						String data = args[2];
						String date = "0".equals(args[3]) ? null : args[3];
						SurgeryStep step = surgery.getStep(s);
						step.setFinish(new EventData(source, data, date));
					}
				}
			}
			return surgeries;
		} catch (Exception e) { 
			LOG.error("getSurgeries", e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}

	}

	public static List<Surgery> getRemoteSurgeries(int y, int m, int d) throws MetaException {
		if ("TASY".equals(Config.get("surgery.mode"))) {
			return getRemoteSurgeriesTasy(y, m, d);
		} else if (!"true".equals(Config.get("mv.dbenabled"))) {
			LOG.warn("getRemoteSurgeries: HIS DB ABSENT");
			return new ArrayList<Surgery>();
		} else {
			return getRemoteSurgeriesMv(y, m, d);
		}
	}
	
	private static String getTasyData(String service, String args) throws IOException, MetaException, NoSuchAlgorithmException, KeyManagementException {		
		long startTime = System.currentTimeMillis();
		String wsUrl = null;
		try {			 	        
//			args = URLEncoder.encode(args, StandardCharsets.UTF_8.toString());
			String ws = Config.get("surgery.tasy.ws");
			if (ws.endsWith("/")) {
				ws = ws.substring(0, ws.length()-1);
			}
			String auth = Config.get("surgery.tasy.username") + ":" + Config.get("surgery.tasy.password");
			String basicAuth = "Basic " + new String(Base64.getEncoder().encode(auth.getBytes()));
			wsUrl = String.format("%1$s/%2$s?%3$s", ws, service, args);
			
			URL url = new URL(wsUrl);			
			HttpURLConnection con = (HttpURLConnection) url.openConnection();
			
			if (ws.startsWith("https") && !"true".equals(Config.get("surgery.tasy.strictSsl"))) {
				SSLContext context = SSLContext.getInstance("TLSv1.2");
				TrustManager[] trustManager = new TrustManager[] {
				    new X509TrustManager() {
				       public X509Certificate[] getAcceptedIssuers() {
				           return new X509Certificate[0];
				       }
				       public void checkClientTrusted(X509Certificate[] certificate, String str) {}
				       public void checkServerTrusted(X509Certificate[] certificate, String str) {}
				    }
				};
				context.init(null, trustManager, new SecureRandom());

				HttpsURLConnection sslCon = (HttpsURLConnection) con;
				sslCon.setSSLSocketFactory(context.getSocketFactory());				
			}	
			
			con.setRequestProperty("Authorization", basicAuth);			
			
			LOG.debug("[{}] Querying service", wsUrl);
			con.connect();
			
			StringBuilder sb = new StringBuilder();
			String inputLine;
			BufferedReader in = new BufferedReader(new InputStreamReader(con.getInputStream()));			
			while ((inputLine = in.readLine()) != null) sb.append(inputLine);
			in.close();
			
			if (con.getResponseCode() == 200) {				
				String json = sb.toString();				
				LOG.debug("[{}] {}", wsUrl, json);
				return json;
			} else {
				throw new MetaException("[" + wsUrl + "] Response code: " + con.getResponseCode());
			}
		} finally {
			LOG.debug("[{}] Total time ms: {}", wsUrl, System.currentTimeMillis() - startTime);
		}
	}

	private static List<Surgery> getRemoteSurgeriesTasy(int y, int m, int d) throws MetaException {
		String args = null;
		try {
			Calendar dt = Calendar.getInstance();
			dt.clear();
			dt.set(y, m, d);
			args = String.format("dt_inicio=%1$s&dt_fim=%1$s", DateUtils.getDate(dt.getTimeInMillis()));
			
			List<Surgery> surgeries = new ArrayList<Surgery>();
			String json = getTasyData("cirurgia", args);
			Gson gson = new Gson();
			TasyCirurgias surgeryList = gson.fromJson(json, TasyCirurgias.class); 
			for (TasyCirurgia ts : surgeryList.ListaCirurgias) {
				if (StatusCirurgia.CANCELADA.name().equals(ts.status_cirurgia.toUpperCase())) continue;
				if (ts.nm_paciente == null) continue;
				if (ts.medicos == null || ts.medicos.isEmpty()) continue;
				if (ts.medicos.get(0).nome_medico == null) continue;
				
				Surgery s = new Surgery();
				if (StatusCirurgia.EXECUTADA.name().equals(ts.status_cirurgia.toUpperCase())) {
					s.setState(SurgeryStates.EXECUTED);
				} else {
					s.setState(SurgeryStates.PENDING);	
				}				
				s.setMvId(ts.getSurgeryId());
				s.setSurgeryId(0);
				s.setSurgery(ts.getSurgery());
				s.setSurgeonId(ts.getMainSurgeonId());
				s.setSurgeon(ts.getMainSurgeon());
				s.setPatient(ts.nm_paciente);
				s.setScheduleInterval(new DateInterval(ts.getStartDate(), ts.getEndDate()));
				s.setSetupInterval(s.getScheduleInterval());
				s.setCurrentInterval(s.getScheduleInterval());
				s.setReport(getTasySurgeryReport(ts));
				s.setBedId(getBedIdFromTasyBedId(ts.nr_seq_sala_cir));
				
				if (s.getBedId() != 0) {
					s.setState(SurgeryStates.CONFIGURED);
				}
				surgeries.add(s);				
			}
			return surgeries;
		} catch (Exception e) {
			LOG.error("getRemoteSurgeriesTasy: " + args, e);
			throw new MetaException(e.getMessage());
		}
	}
	
	private static int getBedIdFromTasyBedId(int hisBedId) {
		if (hisBedId == 0) return 0;
		
		Connection con = null;
		PreparedStatement ps = null;
		ResultSet rs = null;
		try {
			con = Tools.getCon();
			ps = con.prepareStatement("SELECT id_bed FROM beds WHERE id_mv_bed=?");
			ps.setString(1, hisBedId + "");
			LOG.debug(Tools.stripObject(ps));
			rs = ps.executeQuery();
			if (!rs.next()) {
				LOG.warn("Could not find bed from HIS ID {}", hisBedId);
				return 0; 
			}
			return rs.getInt("id_bed");
		} catch (Exception e) {
			LOG.error("getBedIdFromTasyBedId", e);
			return 0;
		} finally {
			DbUtils.closeQuietly(con, ps, rs);
		}
	}

	private static ModelData getTasySurgeryReport(TasyCirurgia ts) throws MetaException {
		BaseModel model = new BaseModel();		
		// NOME / DATA NASCIMENTO / IDADE / TIPO ANESTESIA / CD_CEN_CIR / DS_LEITO // CONVENIO
		model.set("patient", ts.nm_paciente);
		model.set("room", ts.cd_unidade_basica); // FIXME
		model.set("id_room", 0); // FIXME
		model.set("surgical_suit_id", 0); // FIXME
		model.set("birthdate", ts.getBirthDate());
		model.set("age", ts.qt_idade_paciente);
		model.set("anesthesia", ts.anestesia);
		model.set("health_plan", ts.nm_convenio);
		model.set("registration", ts.nr_atendimento);
		
		// CIRURGIAS / MEDICOS
		ModelData surgery = new BaseModel();
		surgery.set("id", 0); // FIXME
		surgery.set("surgery", ts.getSurgery()); // FIXME
		surgery.set("main", "S"); // FIXME
		List<ModelData> doctors = new ArrayList<ModelData>();
		for (TasyMedico tm : ts.medicos) {
			BaseModel doctor = new BaseModel();
			doctor.set("id", tm.getId());
			doctor.set("name", tm.nome_medico);
			doctor.set("role", ""); // FIXME
			doctor.set("main", tm.principal ? "S" : "N");
			doctors.add(doctor);
		}
		surgery.set("doctors", doctors);

		List<ModelData> surgeries = new ArrayList<ModelData>();
		surgeries.add(surgery);
		model.set("surgeries", surgeries);
		
		// ALERGIAS
		List<ModelData> alergies = new ArrayList<ModelData>();
		if (ts.alergias != null) {
			for (TasyAlergia ta : ts.alergias) {
				BaseModel alergy = new BaseModel();
				alergy.set("alergy", ta.ds_necessidade_especial);
				alergy.set("remarks", ""); // FIXME
				alergies.add(alergy);
			}
		}
		model.set("alergies", alergies);

		// CAIXAS			
		List<ModelData> boxes = new ArrayList<ModelData>();
		model.set("boxes", boxes);

		// IMAGEM
		List<BaseModel> imageList = new ArrayList<BaseModel>();			
		model.set("image", imageList);
		
		// EQUIPAMENTOS
		List<ModelData> equipment = new ArrayList<ModelData>();
		model.set("equipment", equipment);

		return model;
	}

	private static List<Surgery> getRemoteSurgeriesMv(int y, int m, int d) throws MetaException {
		
		Connection con = null;
		PreparedStatement ps = null;
		ResultSet r = null;

		try {
			Calendar start = Calendar.getInstance();
			start.clear();
			start.set(y, m, d);
			Calendar end = (Calendar) start.clone(); 
			end.add(Calendar.DATE, 1);
			SimpleDateFormat dbFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

			con = Tools.getMvCon();
			ps = con.prepareStatement("SELECT "
					+ "a.CD_AVISO_CIRURGIA AS id, "
					+ "a.NM_PACIENTE AS patient, "
					+ "TO_CHAR(a.DT_INICIO_AGE_CIR, 'YYYY-MM-DD\"T\"HH24:MI:SS') AS d0, "
					+ "TO_CHAR(a.DT_FINAL_AGE_CIR, 'YYYY-MM-DD\"T\"HH24:MI:SS') AS d1, "
					+ "b.DS_CIRURGIA AS surgery, "
					+ "b.CD_CIRURGIA AS id_mv_surgery, "
					+ "b.NM_PRESTADOR AS surgeon, "
					+ "b.CD_PRESTADOR AS id_mv_surgeon "
					+ "FROM VW_AVISO_CIRURGIA a "
					+ "INNER JOIN VW_CIRURGIA_PRESTADOR_AVISO b ON a.CD_AVISO_CIRURGIA=b.CD_AVISO_CIRURGIA "
					//				+ "WHERE a.TP_SITUACAO='G' "
					//				+ "AND ("
					+ "WHERE "
					+ "a.DT_INICIO_AGE_CIR BETWEEN TO_DATE(?, 'YYYY-MM-DD HH24:MI:SS') AND TO_DATE(?, 'YYYY-MM-DD HH24:MI:SS') "
					+ "AND a.DT_FINAL_AGE_CIR IS NOT NULL "
					+ "AND a.DT_FINAL_AGE_CIR > a.DT_INICIO_AGE_CIR "
					+ "AND b.CIR_PRINCIPAL='S' and b.CD_ATI_MED='01' "
					+ "ORDER BY a.DT_INICIO_AGE_CIR");
			String d0 = dbFormat.format(start.getTime());
			String d1 = dbFormat.format(end.getTime());
			LOG.debug("START: {} END: {}", d0, d1);
			int i = 1;			
			ps.setString(i++, d0);
			ps.setString(i++, d1);
//			ps.setString(i++, d0);
//			ps.setString(i++, d1);
			r = ps.executeQuery();
			int rows = 0;
			List<Surgery> surgeries = new ArrayList<Surgery>();
			while (r.next()) {
				Surgery s = new Surgery();
				s.setState(SurgeryStates.PENDING);
				s.setMvId(r.getInt("id"));
				s.setSurgeryId(r.getInt("id_mv_surgery"));
				s.setSurgery(r.getString("surgery"));
				s.setSurgeonId(r.getInt("id_mv_surgeon"));
				s.setSurgeon(r.getString("surgeon"));
				s.setPatient(r.getString("patient"));
				s.setScheduleInterval(new DateInterval(r.getString("d0"), r.getString("d1")));
				if (!s.getScheduleInterval().isValid()) {
					LOG.warn("[{}] Ignoring invalid surgery dates obtained from MV: {}", s.getScheduleInterval());
					continue;
				}
				s.setSetupInterval(new DateInterval(r.getString("d0"), r.getString("d1")));
				s.setCurrentInterval(new DateInterval(r.getString("d0"), r.getString("d1")));
				s.setReport(getSurgeryReport(con, s));
				surgeries.add(s);
				rows++;
			}
			LOG.debug("ORACLE ROWS: {}", rows);

			return surgeries;
		} catch (Exception e) { 
			LOG.error("getRemoteSurgeriesMv", e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}		
	}
	
	public static void updateSurgeonCount(SurgeryMap map) {
		if (map == null) return;
		Map<Integer, Integer> surgeonMap = new HashMap<Integer, Integer>();
		for (Surgery s : map.getSurgeries()) {
			if (s.getState() == SurgeryStates.CANCELED || s.getState() == SurgeryStates.TRANSFERRED) continue;
			Integer count = surgeonMap.get(s.getSurgeonId());
			if (count == null) {
				surgeonMap.put(s.getSurgeonId(), 1);
			} else {
				surgeonMap.put(s.getSurgeonId(), ++count);
			}
		}
		for (Surgery s : map.getSurgeries()) {
			Integer count = surgeonMap.get(s.getSurgeonId()); 
			s.setSurgeries(count == null ? 1 : count);
		}
	}
	
	public static void updateSurgeryRoomInfo(SurgeryMap map) {
		if (map == null) return;
		Connection con = null;
		PreparedStatement ps = null;
		ResultSet r = null;
		try {
			con = Tools.getCon();
			ps = con.prepareStatement("SELECT a.id_surgery_map_staff_members_beds,"
					+ "a.id_bed, b.room,"
					+ "a.id_staff_member_nt, c.staff_member AS staff_member_nt,"
					+ "a.id_staff_member_nr, d.staff_member AS staff_member_nr "
					+ "FROM surgery_map_staff_members_beds a "
					+ "INNER JOIN view_beds b ON a.id_bed=b.id_bed "
					+ "LEFT JOIN staff_members c ON a.id_staff_member_nt=c.id_staff_member "
					+ "LEFT JOIN staff_members d ON a.id_staff_member_nr=d.id_staff_member "
					+ "WHERE a.id_surgery_map=?");
			ps.setInt(1, map.getId());
			LOG.debug(Tools.stripObject(ps));
			r = ps.executeQuery();
			while (r.next()) {
				SurgeryRoomInfo sri = new SurgeryRoomInfo();
				sri.setId(r.getInt("id_surgery_map_staff_members_beds"));
				sri.setRoom(new KeyValueModel(r.getInt("id_bed"), r.getString("room")));
				if (r.getInt("id_staff_member_nt") != 0) {
					sri.setNt(new KeyValueModel(r.getInt("id_staff_member_nt"), r.getString("staff_member_nt")));
				}
				if (r.getInt("id_staff_member_nr") != 0) {
					sri.setNr(new KeyValueModel(r.getInt("id_staff_member_nr"), r.getString("staff_member_nr")));
				}
				map.getRoomInfo().put(sri.getRoom().getKey(), sri);
			}
			checkLoggedInSurgeryAgents(map, true);
			checkLoggedInSurgeryAgents(map, false);
		} catch (Exception e) {
			LOG.error("updateSurgeryRoomInfo", e);
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}
	
	private static void checkLoggedInSurgeryAgents(SurgeryMap map, boolean nr) throws MetaException, NumberFormatException, SQLException {
		Connection con = null;
		PreparedStatement ps = null;
		ResultSet r = null;

		
		for ( SurgeryRoomInfo s : map.getRoomInfo().values()) {
			if (nr) {
				s.setNrAgent(null);
			} else {
				s.setNtAgent(null);
			}
		}

		try {
			con = Tools.getCon();
			ps = con.prepareStatement("SELECT " + 
					"a.address, a.id_staff_member, c.staff_member, c.login_data " + 
					"FROM handsets a " + 
					"INNER JOIN staff_member_groups b ON a.id_staff_member=b.id_staff_member " + 
					"INNER JOIN staff_members c ON b.id_staff_member=c.id_staff_member " + 
					"WHERE b.id_staff_group=?");
			ps.setInt(1, Integer.parseInt(Config.get(String.format("surgery.%sGroupId", nr?"nr":"nt"))));			
			LOG.debug(Tools.stripObject(ps));
			Gson gson = new Gson();
			r = ps.executeQuery();
			while (r.next()) {
				checkRoomAgents(map, gson, r, nr);
			}
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}
	
	private static int parseRoom(String room) throws MetaException {
		Pattern p = Pattern.compile("^S(\\d+).*$");
		Matcher m = p.matcher(room);
		if (m.matches()) {
			return Integer.parseInt(m.group(1));
		}
		throw new MetaException("[" + room + "]: Invalid room pattern");
	}
	
	private static void checkRoomAgents(SurgeryMap map, Gson gson, ResultSet r, boolean nr) throws JsonSyntaxException, SQLException, MetaException {
		JsonObject jsonObject = new JsonParser().parse(r.getString("login_data")).getAsJsonObject(); //new Gson().fromJson(r.getString("login_data"), JsonObject.class);
		if (jsonObject == null || jsonObject.get("location") == null) return;
		JsonArray locations = jsonObject.get("location").getAsJsonArray();
		for (int i = 0; i < locations.size(); i++) {
			int location = locations.get(i).getAsInt();
			Iterator<Entry<Integer, SurgeryRoomInfo>> it = map.getRoomInfo().entrySet().iterator();
			while (it.hasNext()) {
				SurgeryRoomInfo sri = it.next().getValue();
				if (parseRoom(sri.getRoom().getValue()) == location) {
					KeyValueModel kvm = new KeyValueModel(r.getInt("id_staff_member"), r.getString("staff_member"));
					kvm.set("extension", r.getString("address"));
					if (nr) {
						sri.setNrAgent(kvm);
					} else {
						sri.setNtAgent(kvm);
					}
					break;
				}
			}
		}
	}

	public static Surgery getSurgeryFromMvId(int id, List<Surgery> surgeries) {
		for (Surgery s : surgeries) {
			if (s.getMvId() == id) return s;
		}
		return null;
	}
	
	public static Map<Integer, Boolean> getSurgeriesDiff(List<Surgery> local, List<Surgery> remote) {
		Map<Integer, Boolean> diff = new LinkedHashMap<Integer, Boolean>();
		for (Surgery s : remote) {
			if (null == getSurgeryFromMvId(s.getMvId(), local)) {
				diff.put(s.getMvId(), true);
			}
		}
		for (Surgery s : local) {
			if (s.getOriginalMapId() != 0) continue;
			if (null == getSurgeryFromMvId(s.getMvId(), remote)) {
				diff.put(s.getMvId(), false);
			}
		}
		return diff;
	}
	
	public static SurgeryMap getSurgeryMap(Calendar cal, SurgeryMapStates ... states) {
		try {
			cal.set(Calendar.HOUR_OF_DAY, 0);
			cal.set(Calendar.MINUTE, 0);
			cal.set(Calendar.SECOND, 0);
			cal.set(Calendar.MILLISECOND, 0);
			return getSurgeryMap(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DATE), states);
		} catch (Exception e) {
			LOG.error("getSurgeryMap", e);
			return null;
		}
	}
	

	private static SurgeryMap createMap(ResultSet r) throws SQLException, MetaException {
		SurgeryMap map = new SurgeryMap();
		map.setId(r.getInt("id_surgery_map"));
		map.setMapDate(r.getLong("map_date"));
		map.setMapUpdated(r.getLong("map_updated"));
		map.setMapSynched(r.getLong("map_synched"));
		map.setUpdateUserId(r.getInt("id_user"));
		map.setState(SurgeryMapStates.fromId(r.getInt("id_surgery_map_state")));
		map.setCoordinator(r.getString("coordinator"));
		map.getSurgeries().addAll(MapUtils.getLocalSurgeries(map));
		updateSurgeryRoomInfo(map);
		updateSurgeonCount(map);
		return map;		
	}
	

	public static SurgeryMap getSurgeryMap(int y, int m, int d, SurgeryMapStates ... states) throws MetaException {
		Connection con = null;
		PreparedStatement ps = null;
		ResultSet r = null;
		try {
			con = Tools.getCon();
			if (states.length == 0) {
				ps = con.prepareStatement("SELECT * FROM view_surgery_maps WHERE map_date=?");
			} else {
				List<Integer> list = new ArrayList<Integer>();
				for (SurgeryMapStates state : states) {
					list.add(state.id);
				}
				String inClause = "IN (" + list.toString().replaceAll("\\[|\\]", "") + ")";
				ps = con.prepareStatement("SELECT * FROM view_surgery_maps WHERE map_date=? AND id_surgery_map_state " + inClause);
			}
			Calendar start = Calendar.getInstance();
			start.clear();
			start.set(y, m, d);
			ps.setLong(1, start.getTimeInMillis());
			LOG.debug(Tools.stripObject(ps));
			r = ps.executeQuery();
			if (r.next()) {
				return createMap(r);
			} else {
				return null;
			}
		} catch (Exception e) {
			LOG.error("getSurgeryMap", e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}
	
	public static SurgeryMap getSurgeryMap(int id) throws MetaException {
		Connection con = null;
		PreparedStatement ps = null;
		ResultSet r = null;
		try {
			con = Tools.getCon();
			ps = con.prepareStatement("SELECT * FROM surgery_maps WHERE id_surgery_map=?");
			ps.setInt(1, id);
			LOG.debug(Tools.stripObject(ps));
			r = ps.executeQuery();
			if (r.next()) {
				return createMap(r);
			} else {
				return null;
			}
		} catch (Exception e) {
			LOG.error("getSurgeryMap", e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}
	
	public static String getMapDate(SurgeryMap map) {return DateUtils.getDate(map.getMapDate()) ; }

	private static class BaseModelTypeAdapter implements JsonSerializer<BaseModel>, JsonDeserializer<BaseModel>{
		@Override
		public JsonElement serialize(BaseModel model, Type type, JsonSerializationContext context) {
			JsonObject json = new JsonObject();
			for (String key : model.getPropertyNames()) {
				Object data = model.get(key);
				JsonElement e;
				if (data instanceof BaseModel) {
					e = gson.toJsonTree(((BaseModel) data).getProperties());
				} else {
					e = gson.toJsonTree(data);
				}
				json.add(key, e);				
			}
			return json;
		}

		@Override
		public BaseModel deserialize(JsonElement el, Type type, JsonDeserializationContext context) throws JsonParseException {			
			BaseModel model = new BaseModel();
			deserialize(model, el.getAsJsonObject());
			return model;
		}
		
		private void deserialize(BaseModel model, JsonElement json) {
			JsonObject o = json.getAsJsonObject();
			Iterator<Entry<String, JsonElement>> it = o.entrySet().iterator();
			while (it.hasNext()) {
				Entry<String, JsonElement> e = it.next();
				String prop = e.getKey();
				JsonElement el = e.getValue();
				if (el.isJsonArray()) {
					List<BaseModel> modelList = new ArrayList<BaseModel>();
					JsonArray ar = el.getAsJsonArray();
					for (int i = 0; i < ar.size(); i++) {
						BaseModel item = new BaseModel();
						deserialize(item, ar.get(i));
						modelList.add(item);
					}
					model.set(prop, modelList);
				} else {
					if (el.isJsonPrimitive()) {
						JsonPrimitive p = el.getAsJsonPrimitive();
						if (p.isNumber()) {
							model.set(prop, p.getAsNumber().intValue());
						} else {
							model.set(prop, gson.fromJson(el, Object.class));
						}
					}
				}
			}
		}
	}
	
	private static Gson gson = new GsonBuilder().registerTypeAdapter(BaseModel.class, new BaseModelTypeAdapter()).create();

	private static ModelData getSurgeryReport(Connection con, Surgery s) throws MetaException {
		return getSurgeryReport(con, s.getMvId());
	}

	private static ModelData findReportSurgery(List<ModelData> surgeries, int surgeryId, int doctorId, String role) {
		for (ModelData s : surgeries) {
			if (surgeryId != (int) s.get("id")) continue;
			List<ModelData> doctors = s.get("doctors");
			boolean hasDoctor = false;
			for (ModelData d : doctors) {
				if (doctorId == (int) d.get("id") && role.equals(d.get("role"))) {
					hasDoctor = true;
					break;
				}
			}
			if (hasDoctor == false) return s;
		}
		return null;
	}
	
	public static String getAnesthetist(ModelData report) {
		try {
			List<ModelData> surgeries = report.get("surgeries");
			for (ModelData s : surgeries) {
				if (!"S".equals(s.get("main"))) continue;
				List<ModelData> doctors = s.get("doctors");
				for (ModelData d : doctors) {
					if (!"ANESTESISTA".equals(d.get("role"))) continue;
					return d.get("name") + "";
				}
			}
			return "&nbsp;";
		} catch (Exception e) {
			LOG.error("getAnesthetist", e);
			return "&nbsp;";
		}
	}

	private static ModelData getSurgeryReport(Connection con, int mvId) throws MetaException {
		PreparedStatement ps = null;
		ResultSet r = null;

		try {
			BaseModel model = new BaseModel();
			// CAIXAS			
			ps = con.prepareStatement("SELECT DS_CAIXA FROM VW_CAIXAS_CIRURGIAS WHERE CD_AVISO_CIRURGIA=?");
			ps.setInt(1, mvId);
			r = ps.executeQuery();
			List<ModelData> boxes = new ArrayList<ModelData>();
			while (r.next()) {
				BaseModel box = new BaseModel();
				box.set("box", r.getString("DS_CAIXA"));
				boxes.add(box);
			} 
			model.set("boxes", boxes);
			ps.close();
			r.close();
			
			// CIRURGIAS / MEDICOS
//			ps = con.prepareStatement("SELECT * FROM VW_CIRURGIA_PRESTADOR_AVISO WHERE CD_AVISO_CIRURGIA=?");
			ps = con.prepareStatement("select ac.cd_aviso_cirurgia, " + 
					"c.cd_cirurgia, " + 
					"c.ds_cirurgia, " + 
					"ca.sn_principal cir_principal, " + 
					"prest.cd_prestador, " + 
					"prest.nm_prestador, " + 
					"pa.sn_principal prest_principal, " + 
					"pa.cd_ati_med, " + 
					"ati.ds_ati_med, " + 
					"ca.cd_convenio,  " + 
					"conv.nm_convenio " + 
					"from dbamv.aviso_cirurgia ac,  " + 
					"dbamv.cirurgia_aviso ca, " + 
					"dbamv.prestador_aviso pa, " + 
					"dbamv.cirurgia c, " + 
					"dbamv.convenio conv, " + 
					"dbamv.prestador prest, " + 
					"dbamv.ati_med ati " + 
					"where ac.cd_aviso_cirurgia = ca.cd_aviso_cirurgia " + 
					"and   ac.cd_aviso_cirurgia = pa.cd_aviso_cirurgia " + 
					"and   ca.cd_cirurgia_aviso = pa.cd_cirurgia_aviso " + 
					"and   ca.cd_convenio = conv.cd_convenio " + 
					"and   pa.cd_prestador = prest.cd_prestador " + 
					"and   pa.cd_ati_med = ati.cd_ati_med " + 
					"and   ca.cd_cirurgia = pa.cd_cirurgia " + 
					"and   ca.cd_cirurgia = c.cd_cirurgia " + 
					"and   ac.cd_aviso_cirurgia=? " +
					"order by c.cd_cirurgia, ca.sn_principal DESC");
			ps.setInt(1, mvId);
			r = ps.executeQuery();
			List<ModelData> surgeries = new ArrayList<ModelData>();
			while (r.next()) {
				// CONVENIO na 1a iteração
				if (!model.getProperties().containsKey("plano")) {
					model.set("health_plan", String.format("%d-%s",
							r.getInt("CD_CONVENIO"), r.getString("NM_CONVENIO")));
				}
				// CIRURGIA
				int id = r.getInt("CD_CIRURGIA");
				int doctorId = r.getInt("CD_PRESTADOR");
				String role = r.getString("DS_ATI_MED");
				ModelData surgery = findReportSurgery(surgeries, id, doctorId, role);
				if (surgery == null) {
					surgery = new BaseModel();
					surgery.set("id", id);
					surgery.set("surgery", r.getString("DS_CIRURGIA"));
					surgery.set("main", null == r.getString("CIR_PRINCIPAL") ? "N" : r.getString("CIR_PRINCIPAL"));
					surgery.set("doctors", new ArrayList<ModelData>());
					surgeries.add(surgery);
				}
				BaseModel doctor = new BaseModel();
				doctor.set("id", doctorId);
				doctor.set("name", r.getString("NM_PRESTADOR"));
				doctor.set("role", role);
				doctor.set("main", null == r.getString("PREST_PRINCIPAL") ? "N" : r.getString("PREST_PRINCIPAL"));
				List<ModelData> doctors = surgery.get("doctors");
				doctors.add(doctor);
			}
			model.set("surgeries", surgeries);
			ps.close();
			r.close();
			
			// NOME / DATA NASCIMENTO / IDADE / TIPO ANESTESIA / CD_CEN_CIR / DS_LEITO
			ps = con.prepareStatement("SELECT a.NM_PACIENTE, " +
					"TO_CHAR(a.DT_NASCIMENTO, 'DD/MM/YYYY') AS DN, " +
					"CD_LEITO, DS_LEITO, IDADE, CD_CEN_CIR, DS_TIP_ANEST, a.CD_ATENDIMENTO " +
					"FROM (" +
					"select ac.cd_aviso_cirurgia, " + 
					"a.cd_atendimento, " + 
					"p.dt_nascimento, " + 
					"nvl(dbamv.fn_idade(p.dt_nascimento,'a',sysdate),ac.ds_idade) idade, " + 
					"nvl(ac.nm_paciente,p.nm_paciente)nm_paciente, " + 
					"to_char(ac.vl_tempo_previsto,'HH24:MI') tempo, " + 
					"ac.cd_cen_cir, " + 
					"ac.tp_situacao, " + 
					"ac.cd_tip_anest, " + 
					"t.ds_tip_anest " + 
					"from dbamv.aviso_cirurgia ac,  " + 
					"dbamv.atendime a, " + 
					"dbamv.paciente p, " + 
					"dbamv.tip_anest t " + 
					"where ac.cd_atendimento = a.cd_atendimento (+) " + 
					"and   ac.cd_paciente = p.cd_Paciente (+) " + 
					"and   ac.cd_tip_anest = t.cd_tip_anest (+) " + 
					"and   ac.cd_cen_cir not in (7,5)" + 
					") a " +
					"LEFT JOIN VW_ATENDIMENTO b ON a.CD_AVISO_CIRURGIA=b.CD_AVISO_CIRURGIA " +
					"WHERE a.CD_AVISO_CIRURGIA=?"); 
			ps.setInt(1, mvId);
			r = ps.executeQuery();
			r.next();
			model.set("patient", r.getString("NM_PACIENTE"));
			model.set("room", r.getString("DS_LEITO"));
			model.set("id_room", r.getInt("CD_LEITO"));
			model.set("surgical_suit_id", r.getInt("CD_CEN_CIR"));
			model.set("birthdate", r.getString("DN"));
			model.set("age", r.getString("IDADE"));
			model.set("anesthesia", r.getString("DS_TIP_ANEST"));
			model.set("id_his", r.getString("CD_ATENDIMENTO"));
			ps.close();
			r.close();				
			
			// IMAGEM
			ps = con.prepareStatement("SELECT DS_EXA_RX FROM VW_IMAGEM_CIRURGIAS WHERE CD_AVISO_CIRURGIA=?");
			ps.setInt(1, mvId);
			r = ps.executeQuery();
			List<BaseModel> imageList = new ArrayList<BaseModel>();			
			while (r.next()) {
				BaseModel image = new BaseModel();
				image.set("image", r.getString("DS_EXA_RX"));
				imageList.add(image);
			}
			model.set("image", imageList);
			ps.close();
			r.close();
			
			// EQUIPAMENTOS
			ps = con.prepareStatement("SELECT DS_APARELHO_EQUIPAMENTO FROM VW_EQUIPAMENTOS_CIRURGIA WHERE CD_AVISO_CIRURGIA=?");
			ps.setInt(1, mvId);
			r = ps.executeQuery();
			List<ModelData> equipment = new ArrayList<ModelData>();
			while (r.next()) {
				BaseModel e = new BaseModel();
				e.set("equipment", r.getString("DS_APARELHO_EQUIPAMENTO"));
				equipment.add(e);
			} 
			model.set("equipment", equipment);
			ps.close();
			r.close();

			// ALERGIAS
			ps = con.prepareStatement("SELECT * FROM VW_ALERGIAS_CIRURGIAS WHERE CD_AVISO_CIRURGIA=?");
			ps.setInt(1, mvId);
			r = ps.executeQuery();
			List<ModelData> alergies = new ArrayList<ModelData>();
			while (r.next()) {
				BaseModel alergy = new BaseModel();
				alergy.set("alergy", r.getString("DS_SUBSTANCIA"));
				alergy.set("remarks", r.getString("DS_AVISO"));
				alergies.add(alergy);
			}
			model.set("alergies", alergies);
			ps.close();
			r.close();

			return model;
		} catch (Exception e) { 
			LOG.error("getSurgeryReport", e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(ps);
			DbUtils.closeQuietly(r);
		}				
	}
	
	public static void saveSurgeryMap(SurgeryMap map, User user) throws MetaException {		
		Connection con = null;
		PreparedStatement ps = null;
		PreparedStatement ps2 = null;
		ResultSet r = null;
		try {
			con = Tools.getCon();
			con.setAutoCommit(false);
			ps = con.prepareStatement("UPDATE surgeries SET "
					+ "id_mv=?, id_bed=?, id_surgery_state=?, "
					+ "schedule_start=?, schedule_end=?, "
					+ "setup_start=?, setup_end=?, "
					+ "current_start=?, current_end=?, "
					+ "patient=?, id_mv_surgeon=?, surgeon=?, id_mv_surgery=?, surgery=?, "
					+ "remarks=?, report=?, id_transport=?, surgeon_panel_ready=?, priority_cleaning=? "
					+ "WHERE id_surgery=?");
			for (Surgery s : map.getSurgeries()) {
				int i = 1;
				ps.setInt(i++, s.getMvId());
				ps.setObject(i++, s.getBedId() == 0 ? null : s.getBedId());
				ps.setInt(i++, s.getState().id);
				ps.setLong(i++, DateUtils.getFromIsoString(s.getScheduleInterval().getStartDate()).getTimeInMillis());
				ps.setLong(i++, DateUtils.getFromIsoString(s.getScheduleInterval().getEndDate()).getTimeInMillis());
				ps.setLong(i++, DateUtils.getFromIsoString(s.getSetupInterval().getStartDate()).getTimeInMillis());
				ps.setLong(i++, DateUtils.getFromIsoString(s.getSetupInterval().getEndDate()).getTimeInMillis());
				ps.setLong(i++, DateUtils.getFromIsoString(s.getCurrentInterval().getStartDate()).getTimeInMillis());
				ps.setLong(i++, DateUtils.getFromIsoString(s.getCurrentInterval().getEndDate()).getTimeInMillis());
				ps.setString(i++, s.getPatient());
				ps.setInt(i++, s.getSurgeonId());
				ps.setString(i++, s.getSurgeon());
				ps.setInt(i++, s.getSurgeryId());
				ps.setString(i++, s.getSurgery());
				ps.setString(i++,  s.getRemarks());
				ps.setString(i++, gson.toJson(s.getReport()));
				ps.setObject(i++, s.getTransportId());
				ps.setBoolean(i++, s.isSurgeonPanelReady());
				ps.setBoolean(i++, s.isPriorityCleaning());
				ps.setInt(i++, s.getId());
				LOG.debug(Tools.stripObject(ps));
				ps.addBatch();
				if (s.getTags().size() == 0) {
					ps2 = con.prepareStatement("DELETE FROM surgery_surgery_tags WHERE id_surgery=?");
					ps2.setInt(1, s.getId());
					LOG.debug(Tools.stripObject(ps2));
					ps2.executeUpdate();
					ps2.close();
				} else {
					ps2 = con.prepareStatement("INSERT INTO surgery_surgery_tags (id_surgery, id_surgery_tag) "
							+ "VALUES (?,?) "
							+ "ON DUPLICATE KEY UPDATE id_surgery_surgery_tag=id_surgery_surgery_tag");
					for (int t : s.getTags()) {
						ps2.setInt(1, s.getId());
						ps2.setInt(2, t);
						LOG.debug(Tools.stripObject(ps2));
						ps2.addBatch();						
					}
					ps2.executeBatch();
					ps2.close();
					ps2 = con.prepareStatement("DELETE FROM surgery_surgery_tags "
							+ "WHERE id_surgery=? AND id_surgery_tag NOT IN ("
							+ s.getTags().toString().replaceAll("\\[|\\]", "") + ")");
					ps2.setInt(1, s.getId());
					LOG.debug(Tools.stripObject(ps2));
					ps2.executeUpdate();
					ps2.close();
				}
			}
			ps.executeBatch();
			ps.close();
			ps = con.prepareStatement("UPDATE surgery_maps SET map_updated=?, id_user=?, coordinator=? WHERE id_surgery_map=?");
			int i = 1;
			ps.setLong(i++, System.currentTimeMillis());
			ps.setInt(i++, user.getIdUser());
			ps.setString(i++, map.getCoordinator());
			ps.setInt(i++, map.getId());
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
			con.commit();
			con.setAutoCommit(true);
		} catch (Exception e) {
			LOG.error("saveSurgeryMap", e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.rollbackAndCloseQuietly(con);
			DbUtils.closeQuietly(null, ps, r);
			DbUtils.closeQuietly(ps2);
		}
	}
	
	public static SurgeryMap createSurgeryMap(int y, int m, int d, User user) throws MetaException {				
		Connection con = null;
		PreparedStatement ps = null;
		CallableStatement cs = null;
		ResultSet r = null;
		try {
			Calendar cal = Calendar.getInstance();
			cal.clear();
			cal.set(y, m, d);

			con = Tools.getCon();
			ps = con.prepareStatement("INSERT INTO surgery_maps "
					+ "(id_surgery_map_state, map_date, map_updated, id_user) "
					+ "VALUES(?,?,?,?)", Statement.RETURN_GENERATED_KEYS);
			int i = 1;
			long now = System.currentTimeMillis();
			ps.setInt(i++, SurgeryMapStates.EDITING.id);
			ps.setLong(i++, cal.getTimeInMillis());
			ps.setLong(i++, now);
			ps.setLong(i++, user.getIdUser());
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
			r = ps.getGeneratedKeys();
			r.next();
			
			SurgeryMap map = new SurgeryMap();
			map.setId(r.getInt(1));
			map.setMapDate(cal.getTimeInMillis());
			map.setMapUpdated(now);
			map.setUpdateUserId(user.getIdUser());
			synchronizeMap(map, user);
			
			cs = con.prepareCall("{CALL createSurgeryRoomStaff(?)}");
			cs.setInt(1, map.getId());
			LOG.debug(Tools.stripObject(cs));
			cs.execute();
			updateSurgeryRoomInfo(map);
			
			return map;
		} catch (Exception e) {
			LOG.error("getSurgeryMap", e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, ps, r);
			DbUtils.closeQuietly(cs);
		}
	}
	
	public static Surgery createTestSurgery(SurgeryMap map, Surgery s) throws MetaException {
		s.setState(SurgeryStates.PENDING);
		Calendar start = Calendar.getInstance();
		start.setTimeInMillis(map.getMapDate());
		start.set(Calendar.HOUR_OF_DAY, 12);
		Calendar end = Calendar.getInstance();
		end.setTimeInMillis(map.getMapDate());
		end.set(Calendar.HOUR_OF_DAY, 14);
		String d0 = DateUtils.getIsoDateTime(start);
		String d1 = DateUtils.getIsoDateTime(end);
		s.setScheduleInterval(new DateInterval(d0, d1));
		s.setSetupInterval(new DateInterval(d0, d1));
		s.setCurrentInterval(new DateInterval(d0, d1));
		String report = "{\"boxes\":[],\"surgical_suit_id\":1,\"image\":[],\"birthdate\":\"14/03/1947\",\"health_plan\":\"00-TESTE\",\"surgeries\":[{\"doctors\":[{\"role\":\"CIRURGIAO\",\"name\":\"$surgeon\",\"main\":\"N\",\"id\":1},{\"role\":\"ANESTESISTA\",\"name\":\"ANESTESISTA TESTE\",\"main\":\"N\",\"id\":-1}],\"id\":0,\"surgery\":\"$surgery\"}],\"equipment\":[{\"equipment\":\"BISTURI ELETRICO\"}],\"alergies\":[],\"room\":\"RTST\",\"anesthesia\":\"GERAL + BLOQUEIO\",\"patient\":\"$patient\",\"id_room\":0,\"age\":\"72\"}";
		report = report
				.replace("$patient", s.getPatient())
				.replace("$surgeon", s.getSurgeon())
				.replace("$surgery", s.getSurgery());
		s.setReport(gson.fromJson(report, BaseModel.class));
		return createSurgery(map, s);
	}	

	public static Surgery createSurgery(SurgeryMap map, Surgery surgery) throws MetaException {
		Connection con = null;
		PreparedStatement ps = null;
		ResultSet r = null;
		try {
			con = Tools.getCon();
			ps = con.prepareStatement("INSERT INTO surgeries " + 
					"(id_surgery_map, " + 
					"id_mv, " + 
					"id_bed, " + 
					"id_surgery_state, " + 
					"schedule_start, " + 
					"schedule_end, " + 
					"setup_start, " + 
					"setup_end, " + 
					"current_start, " + 
					"current_end, " + 
					"patient, " +
					"id_mv_surgeon, " +
					"surgeon, " + 
					"id_mv_surgery, " +
					"surgery, " + 
					"remarks," +
					"report) " + 
					"VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)", Statement.RETURN_GENERATED_KEYS);
				int i = 1;
				ps.setInt(i++, map.getId());
				ps.setInt(i++, surgery.getMvId());
				ps.setObject(i++, surgery.getBedId() == 0 ? null : surgery.getBedId());
				ps.setInt(i++, surgery.getState().id);
				ps.setLong(i++, DateUtils.getFromIsoString(surgery.getScheduleInterval().getStartDate()).getTimeInMillis());
				ps.setLong(i++, DateUtils.getFromIsoString(surgery.getScheduleInterval().getEndDate()).getTimeInMillis());
				ps.setLong(i++, DateUtils.getFromIsoString(surgery.getSetupInterval().getStartDate()).getTimeInMillis());
				ps.setLong(i++, DateUtils.getFromIsoString(surgery.getSetupInterval().getEndDate()).getTimeInMillis());
				ps.setLong(i++, DateUtils.getFromIsoString(surgery.getCurrentInterval().getStartDate()).getTimeInMillis());
				ps.setLong(i++, DateUtils.getFromIsoString(surgery.getCurrentInterval().getEndDate()).getTimeInMillis());
				ps.setString(i++, surgery.getPatient());
				ps.setInt(i++, surgery.getSurgeonId());
				ps.setString(i++, surgery.getSurgeon());
				ps.setInt(i++, surgery.getSurgeryId());
				ps.setString(i++, surgery.getSurgery());
				ps.setString(i++, surgery.getRemarks());
				ps.setString(i++, gson.toJson(surgery.getReport()));
				LOG.debug(Tools.stripObject(ps));
				ps.executeUpdate();
				r = ps.getGeneratedKeys();
				r.next();
				surgery.setId(r.getInt(1));
				return surgery;
		} catch (Exception e) {
			LOG.error("createSurgery", e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}		
	}

	
	public static SurgeryMap synchronizeMap(SurgeryMap map, User user) throws MetaException {
		
		if ("MV".equals(Config.get("surgery.mode")) && "true".equals(Config.get("mv.skipSurgeriesSynch"))) return map;
		boolean tasy = "TASY".equals(Config.get("surgery.mode"));

		Connection con = null;
		PreparedStatement psUpdate = null;
		PreparedStatement psAdd = null;
		PreparedStatement psRemove = null;
		PreparedStatement psFix = null;
		CallableStatement cs = null;
		
		ResultSet r = null;
		try {
			con = Tools.getCon();
			con.setAutoCommit(false);
			
			psFix = con.prepareStatement("DELETE FROM surgeries WHERE id_surgery_map=? " + 
					"AND (schedule_start > schedule_end OR setup_start > setup_end OR current_start > current_end)");
			psFix.setInt(1, map.getId());
			int fixed = psFix.executeUpdate();
			
			psUpdate = con.prepareStatement("UPDATE surgeries SET "
					+ "patient=?,"
					+ "id_surgery_state=?,"
					+ "id_bed=?,"
					+ "schedule_start=?,"
					+ "schedule_end=?,"
					+ "id_mv_surgeon=?,"
					+ "surgeon=?," 				
					+ "report=? "
					+ "WHERE id_surgery=?");
			psAdd = con.prepareStatement("INSERT INTO surgeries " + 
					"(id_surgery_map, " + 
					"id_mv, " + 
					"id_bed, " + 
					"id_surgery_state, " + 
					"schedule_start, " + 
					"schedule_end, " + 
					"setup_start, " + 
					"setup_end, " + 
					"current_start, " + 
					"current_end, " + 
					"patient, " +
					"id_mv_surgeon, " +
					"surgeon, " + 
					"id_mv_surgery, " +
					"surgery, " + 
					"remarks," +
					"report) " + 
					"VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)", Statement.RETURN_GENERATED_KEYS);
			psRemove = con.prepareStatement("DELETE FROM surgeries WHERE id_surgery=?");
			Calendar cal = Calendar.getInstance();
			cal.setTimeInMillis(map.getMapDate());
			List<Surgery> remote = MapUtils.getRemoteSurgeries(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DATE));
			for (Surgery sr : remote) {
				Surgery s = map.getSurgeryFromMvId(sr.getMvId());
				if (s == null) continue;
				if (!MapUtils.compareAndUpdateSurgery(s, sr).isEmpty()) {
					int i = 1;
					psUpdate.setString(i++, s.getPatient());
					if (tasy) {
						s.setState(s.getState() == SurgeryStates.EXECUTED ? SurgeryStates.PENDING : s.getState());
					}
					psUpdate.setInt(i++, s.getState().id);
					psUpdate.setObject(i++, s.getBedId() == 0 ? null : s.getBedId());
					psUpdate.setLong(i++, DateUtils.getFromIsoString(s.getScheduleInterval().getStartDate()).getTimeInMillis());
					psUpdate.setLong(i++, DateUtils.getFromIsoString(s.getScheduleInterval().getEndDate()).getTimeInMillis());
					psUpdate.setInt(i++, s.getSurgeonId());
					psUpdate.setString(i++, s.getSurgeon());
					psUpdate.setString(i++, gson.toJson(s.getReport()));
					psUpdate.setInt(i++, s.getId());
					LOG.debug(Tools.stripObject(psUpdate));
					psUpdate.addBatch();					
				}
			}
			Map<Integer, Boolean> diff = MapUtils.getSurgeriesDiff(map.getSurgeries(), remote);
			Iterator<Entry<Integer, Boolean>> it = diff.entrySet().iterator();
			while (it.hasNext()) {
				Entry<Integer, Boolean> e = it.next();
				boolean add = e.getValue();
				int mvId = e.getKey();
				if (add) {
					Surgery s = MapUtils.getSurgeryFromMvId(mvId, remote);
					int i = 1;
					psAdd.setInt(i++, map.getId());
					psAdd.setInt(i++, s.getMvId());
					psAdd.setObject(i++, s.getBedId() == 0 ? null : s.getBedId());
					if (tasy) {
						s.setState(s.getState() == SurgeryStates.EXECUTED ? SurgeryStates.PENDING : s.getState());
					}
					psAdd.setInt(i++, s.getState().id);
					psAdd.setLong(i++, DateUtils.getFromIsoString(s.getScheduleInterval().getStartDate()).getTimeInMillis());
					psAdd.setLong(i++, DateUtils.getFromIsoString(s.getScheduleInterval().getEndDate()).getTimeInMillis());
					psAdd.setLong(i++, DateUtils.getFromIsoString(s.getSetupInterval().getStartDate()).getTimeInMillis());
					psAdd.setLong(i++, DateUtils.getFromIsoString(s.getSetupInterval().getEndDate()).getTimeInMillis());
					psAdd.setLong(i++, DateUtils.getFromIsoString(s.getCurrentInterval().getStartDate()).getTimeInMillis());
					psAdd.setLong(i++, DateUtils.getFromIsoString(s.getCurrentInterval().getEndDate()).getTimeInMillis());
					psAdd.setString(i++, s.getPatient());
					psAdd.setInt(i++, s.getSurgeonId());
					psAdd.setString(i++, s.getSurgeon());
					psAdd.setInt(i++, s.getSurgeryId());
					psAdd.setString(i++, s.getSurgery());
					psAdd.setString(i++, s.getRemarks());
					psAdd.setString(i++, gson.toJson(s.getReport()));
					LOG.debug(Tools.stripObject(psAdd));
					psAdd.addBatch();
					map.getSurgeries().add(s);
				} else {
					Surgery s = MapUtils.getSurgeryFromMvId(mvId, map.getSurgeries());
					psRemove.setInt(1, s.getId());
					LOG.debug(Tools.stripObject(psRemove));
					psRemove.addBatch();
					map.getSurgeries().remove(s);
				}
			}
			int[] updated = psUpdate.executeBatch();
			int[] added = psAdd.executeBatch();
			r = psAdd.getGeneratedKeys();
			int i = 0;
			while (r.next()) {
				remote.get(i++).setId(r.getInt(1));
			}
			int[] removed = psRemove.executeBatch();
			
			LOG.info("UPDATED: {} ADDED: {} REMOVED: {} ERROR: {}", updated.length, added.length, removed.length, fixed);
			
			
			long now = System.currentTimeMillis();
			if (updated.length > 0 || added.length > 0 || removed.length > 0) {
				psUpdate.close();
				psUpdate = con.prepareStatement("UPDATE surgery_maps SET map_synched=?, map_updated=?, id_user=? WHERE id_surgery_map=?");
				i = 1;
				psUpdate.setLong(i++, now);
				psUpdate.setLong(i++, now);
				psUpdate.setInt(i++, user.getIdUser());
				psUpdate.setInt(i++, map.getId());
				LOG.debug(Tools.stripObject(psUpdate));
				psUpdate.executeUpdate();
				map.setMapUpdated(now);
				map.setUpdateUserId(user.getIdUser());
			}
			cs = con.prepareCall("{CALL createSurgeryRoomStaff(?)}");
			cs.setInt(1, map.getId());
			cs.execute();
			LOG.debug(Tools.stripObject(cs));
			updateSurgeryRoomInfo(map);			
			
			con.commit();
			con.setAutoCommit(true);
			
			map.setMapSynched(now);
			MapUtils.updateSurgeonCount(map);
			
			
			return map;
		} catch (Exception e) {
			LOG.error("synchronizeMap", e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.rollbackAndCloseQuietly(con);
			DbUtils.closeQuietly(psUpdate);
			DbUtils.closeQuietly(psAdd);
			DbUtils.closeQuietly(psRemove);
			DbUtils.closeQuietly(psFix);
			DbUtils.closeQuietly(cs);
			DbUtils.closeQuietly(r);
		}		
	}

	public static boolean compareReport(ModelData a, ModelData b) {
		try {
			for (String prop : b.getPropertyNames()) {
				Object oA = a.get(prop);
				Object oB = b.get(prop);
				if (oA instanceof List) {
					@SuppressWarnings("unchecked")
					List<ModelData> listA = (List<ModelData>) oA;
					@SuppressWarnings("unchecked")
					List<ModelData> listB = (List<ModelData>) oB;
					boolean found = false;
					for (ModelData mA : listA) {
						for (ModelData mB : listB) {
							if (compareReport(mA, mB)) {
								found = true;
								continue;
							}
						}
						if (!found) return false;
					}
				} else if (oA == null) {
					if (oA != oB) {
						LOG.trace("{}: {} != {}", prop, oA, oB);
						return false;
					} else {
						LOG.trace("{}: {} == {}", prop, oA, oB);
						return true;
					}
				} else if (oA.equals(oB) == false) {
					LOG.trace("{}: {} != {}", prop, oA, oB);
					return false;
				}
			}
			return true;
		} catch (Exception e) {
			LOG.error("compareReport", e);
			return false;
		}
	}
	
	public static List<String> compareAndUpdateSurgery(Surgery a, Surgery b) {
		List<String> changes = new ArrayList<String>();
		boolean tasy = "TASY".equals(Config.get("surgery.mode"));
		if (tasy && a.getBedId() != b.getBedId()) {
			a.setBedId(b.getBedId());
			a.setState(SurgeryStates.CONFIGURED);
			changes.add("Sala");
		}		
		if (!a.getPatient().equals(b.getPatient())) {
			a.setPatient(b.getPatient());
			changes.add("Paciente");
		}		
		if (!a.getScheduleInterval().getStartDate().equals(b.getScheduleInterval().getStartDate())) {
			a.getScheduleInterval().setStartDate(b.getScheduleInterval().getStartDate());
			changes.add("Agendamento");
		} 
		if (!a.getScheduleInterval().getEndDate().equals(b.getScheduleInterval().getEndDate())) {
			a.getScheduleInterval().setEndDate(b.getScheduleInterval().getEndDate());
			if (!changes.contains("Agendamento")) changes.add("Agendamento");
		}
		
		if (tasy && changes.contains("Agendamento")) {
			if (a.isLocked()) {
				LOG.warn("SCHEDULED CHANGED ON LOCKED SURGERY: {}", a);
			} else {
				a.getSetupInterval().setStartDate(a.getScheduleInterval().getStartDate());
				a.getSetupInterval().setEndDate(a.getScheduleInterval().getEndDate());
				a.getCurrentInterval().setStartDate(a.getScheduleInterval().getStartDate());
				a.getCurrentInterval().setEndDate(a.getScheduleInterval().getEndDate());
				changes.add("Horário");
			}
		}
		
		if (!compareReport(a.getReport(), b.getReport())) {
			LOG.debug("{} a:{}", a.getMvId(), gson.toJson(a.getReport()));
			LOG.debug("{} b:{}", b.getMvId(), gson.toJson(b.getReport()));
			a.setReport(b.getReport());
			changes.add("Relatório");
		} 
		if (a.getSurgeonId() != b.getSurgeonId()) {
			a.setSurgeonId(b.getSurgeonId());
			changes.add("Cirurgião");
		} 
		if (!a.getSurgeon().equals(b.getSurgeon())) {
			a.setSurgeon(b.getSurgeon());
			if (!changes.contains("Cirurgião")) changes.add("Cirurgião");
		}
		return changes;
	}

	public static void updateMapState(SurgeryMap map, SurgeryMapStates state) {
		Connection con = null;
		PreparedStatement ps = null;
		ResultSet r = null;
				
		try {
			con = Tools.getCon();
			ps = con.prepareStatement("UPDATE surgery_maps SET id_surgery_map_state=? WHERE id_surgery_map=?");
			int i = 1;
			ps.setInt(i++, state.id);
			ps.setInt(i++, map.getId());
			LOG.debug(Tools.stripObject(ps));
			int changes = ps.executeUpdate();
			if (changes == 0) {
				LOG.warn("[{}] MAP STATE NOT CHANGED", map.getMapDate());
			} else {
				LOG.debug("[{}] MAP STATE CHANGED: {} > {}", map.getMapDate(), map.getState(), state);
				map.setState(state);
			}			
		} catch (Exception e) {
			LOG.error("activateMap", e);
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}					
	}

	private static void updateSurgeryOnMapOrg(Surgery surgery) {
		if (surgery.getOriginalMapId() == 0) return;
		updateSurgeryOnMapOrg(surgery.getId());
	}
	
	private static void updateSurgeryOnMapOrg(int surgeryId) {
		Connection con = null;
		CallableStatement cs = null;
		try {
			con = Tools.getCon();
			cs = con.prepareCall("{CALL updateSurgeryOnMapOrg(?)}");
			cs.setInt(1, surgeryId);
			LOG.debug(Tools.stripObject(cs));
			cs.execute();
		} catch (Exception e) {
			LOG.error("updateSurgeryOnMapOrg", e);
		} finally {
			DbUtils.closeQuietly(con, cs, null);
		}
	}

	public static void updateSurgeryState(Surgery surgery) {
		Connection con = null;
		PreparedStatement ps = null;
		try {
			con = Tools.getCon();
			ps = con.prepareStatement("UPDATE surgeries SET "
					+ "id_bed=?,"
					+ "id_original_surgery_map=?,"
					+ "id_surgery_state=?,"
					+ "id_mv_surgeon=?, surgeon=?,"
					+ "schedule_start=?, schedule_end=?,"
					+ "setup_start=?, setup_end=?,"
					+ "current_start=?, current_end=?,"
					+ "report=?,"
				    + "remarks=? "
					+ "WHERE id_surgery=?");
			int i = 1;
			ps.setObject(i++, surgery.getBedId() == 0 ? null : surgery.getBedId());
			ps.setObject(i++, surgery.getOriginalMapId() == 0 ? null : surgery.getOriginalMapId());
			ps.setInt(i++, surgery.getState().id);
			ps.setInt(i++, surgery.getSurgeonId());
			ps.setString(i++, surgery.getSurgeon());
			ps.setLong(i++, DateUtils.getFromIsoString(surgery.getScheduleInterval().getStartDate()).getTimeInMillis());
			ps.setLong(i++, DateUtils.getFromIsoString(surgery.getScheduleInterval().getEndDate()).getTimeInMillis());
			ps.setLong(i++, DateUtils.getFromIsoString(surgery.getSetupInterval().getStartDate()).getTimeInMillis());
			ps.setLong(i++, DateUtils.getFromIsoString(surgery.getSetupInterval().getEndDate()).getTimeInMillis());
			ps.setLong(i++, DateUtils.getFromIsoString(surgery.getCurrentInterval().getStartDate()).getTimeInMillis());
			ps.setLong(i++, DateUtils.getFromIsoString(surgery.getCurrentInterval().getEndDate()).getTimeInMillis());
			ps.setString(i++, gson.toJson(surgery.getReport()));
			ps.setString(i++, surgery.getRemarks());
			ps.setInt(i++, surgery.getId());
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
			
			updateSurgeryOnMapOrg(surgery);
		} catch (Exception e) {
			LOG.error("updateSurgery", e);
		} finally {
			DbUtils.closeQuietly(con, ps, null);
		}
	}
	
	public static void updateSurgery(Surgery surgery) {
		updateSurgeryState(surgery);
		try { updateSurgerySteps(surgery); } catch (Exception e) { }
	}
	
	public static void updateSurgerySteps(Surgery surgery) throws MetaException {
		Connection con = null;
		PreparedStatement ps = null;		
		try {
			con = Tools.getCon();
			con.setAutoCommit(false);
			ps = con.prepareStatement("UPDATE surgery_surgery_steps SET "
					+ "id_event_source=?, event_data=?, date_executed=? "
					+ "WHERE id_surgery=? AND id_surgery_step=?");
			for (SurgerySteps s : SurgerySteps.values()) {
				int i = 1;
				EventData data = surgery.getStep(s).getFinish();
				ps.setObject(i++, data.getType() != null ? data.getType().id : null);
				ps.setString(i++, data.getData());
				if (data.isSet()) {
					ps.setLong(i++, DateUtils.getFromIsoString(data.getDate(), false).getTimeInMillis());
				} else {
					ps.setObject(i++, null);
				}
				ps.setInt(i++, surgery.getId());
				ps.setInt(i++, s.id);
				ps.addBatch();
				LOG.debug(Tools.stripObject(ps));
			}
			ps.executeBatch();
			con.commit();
			con.setAutoCommit(true);
			
			updateSurgeryOnMapOrg(surgery);
		} catch (Exception e) {
			LOG.error("updateStep", e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, ps, null);
		}		
	}

	public static SurgeryMap resetSurgeryMap(SurgeryMap map, User user) throws MetaException {
		Connection con = null;
		PreparedStatement ps = null;
		try {
			con = Tools.getCon();
			ps = con.prepareStatement("DELETE FROM surgeries WHERE id_surgery_map=?");
			ps.setInt(1, map.getId());
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
			map.getSurgeries().clear();
			return synchronizeMap(map, user);
		} catch (Exception e) {
			LOG.error("resetSurgeryMap", e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, ps, null);
		}
	}
	
	public static void updateSurgeryRoomAgent(int mapId, int roomId, boolean nr, Integer agentId) throws MetaException {
		Connection con = null;
		PreparedStatement ps = null;
		ResultSet r = null;
		try {
			con = Tools.getCon();
			if (nr == false && agentId != null) {
				ps = con.prepareStatement("SELECT a.id_bed, b.room "
						+ "FROM surgery_map_staff_members_beds a "
						+ "INNER JOIN view_beds b ON a.id_bed=b.id_bed "
						+ "WHERE a.id_surgery_map=? AND a.id_staff_member_nt=?");
				ps.setInt(1, mapId);
				ps.setInt(2, agentId);
				LOG.debug(Tools.stripObject(ps));
				r = ps.executeQuery();
				if (r.next()) {
					throw new MetaException(String.format("Técnico de sala já definido na sala [%s]", r.getString("room")));
				}
				r.close();
				ps.close();
			}
			ps = con.prepareStatement("UPDATE surgery_map_staff_members_beds SET id_staff_member_" + (nr?"nr":"nt") + "=? WHERE id_surgery_map=? AND id_bed=?");
			ps.setObject(1, agentId);
			ps.setInt(2, mapId);
			ps.setInt(3, roomId);
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
			
			SurgicalCenterDaemon.getInstance().updateSurgeryRoomInfo(mapId);
		} catch (Exception e) {
			LOG.error("updateSurgeryRoomAgent", e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}

	public static void updatePatientDelay(int surgeryId, Integer patientDelayId) {
		Connection con = null;
		PreparedStatement ps = null;
		try {
			con = Tools.getCon();
			ps = con.prepareStatement("UPDATE surgeries SET id_patient_delay=? WHERE id_surgery=?");
			int i = 1;
			ps.setObject(i++, patientDelayId);
			ps.setInt(i++, surgeryId);
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
			
			updateSurgeryOnMapOrg(surgeryId);
		} catch (Exception e) {
			LOG.error("updatePatientDelay", e);
		} finally {
			DbUtils.closeQuietly(con, ps, null);
		}
	}
	
	public static Surgery getRemoteSurgery(int mvId) throws MetaException {	
		if (!"true".equals(Config.get("mv.dbenabled"))) {
			LOG.warn("getRemoteSurgery: HIS DB ABSENT");
			throw new MetaException("Integração com sistema de gestão hospitalar desabilitada");
		}
		
		Connection con = null;
		PreparedStatement ps = null;
		ResultSet r = null;

		try {
			con = Tools.getMvCon();
			ps = con.prepareStatement("SELECT "
					+ "a.CD_AVISO_CIRURGIA AS id, "
					+ "a.NM_PACIENTE AS patient, "
					+ "TO_CHAR(a.DT_INICIO_AGE_CIR, 'YYYY-MM-DD\"T\"HH24:MI:SS') AS d0, "
					+ "TO_CHAR(a.DT_FINAL_AGE_CIR, 'YYYY-MM-DD\"T\"HH24:MI:SS') AS d1, "
					+ "b.DS_CIRURGIA AS surgery, "
					+ "b.CD_CIRURGIA AS id_mv_surgery, "
					+ "b.NM_PRESTADOR AS surgeon, "
					+ "b.CD_PRESTADOR AS id_mv_surgeon "
					+ "FROM VW_AVISO_CIRURGIA a "
					+ "INNER JOIN VW_CIRURGIA_PRESTADOR_AVISO b ON a.CD_AVISO_CIRURGIA=b.CD_AVISO_CIRURGIA "
					+ "WHERE a.CD_AVISO_CIRURGIA=? "
					+ "AND b.CIR_PRINCIPAL='S' and b.CD_ATI_MED='01' "
					//				+ "GROUP BY a.CD_AVISO_CIRURGIA "
					+ "ORDER BY a.DT_INICIO_AGE_CIR");
			LOG.debug("CD_AVISO_CIRURGIA: {}", mvId);
			ps.setInt(1, mvId);			
			r = ps.executeQuery();
			if (!r.next()) throw new MetaException("Falha ao atualizar dados da cirurgia " + mvId);
			Surgery surgery = new Surgery();
			surgery.setState(SurgeryStates.PENDING);
			surgery.setMvId(r.getInt("id"));
			surgery.setSurgeryId(r.getInt("id_mv_surgery"));
			surgery.setSurgery(r.getString("surgery"));
			surgery.setSurgeonId(r.getInt("id_mv_surgeon"));
			surgery.setSurgeon(r.getString("surgeon"));
			surgery.setPatient(r.getString("patient"));
			surgery.setScheduleInterval(new DateInterval(r.getString("d0"), r.getString("d1")));
			surgery.setSetupInterval(new DateInterval(r.getString("d0"), r.getString("d1")));
			surgery.setCurrentInterval(new DateInterval(r.getString("d0"), r.getString("d1")));
			surgery.setReport(getSurgeryReport(con, surgery));

			return surgery;
		} catch (Exception e) { 
			LOG.error("getRemoteSurgery", e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}		
	}

	public static void updateSurgeryEx(Surgery surgery) throws MetaException {
		Connection con = null;
		PreparedStatement ps = null;
		ResultSet r = null;
		try {
			con = Tools.getCon();
			con.setAutoCommit(false);
			ps = con.prepareStatement("UPDATE surgeries SET "
					+ "id_mv_surgery=?,"
					+ "surgery=?,"
					+ "remarks=?,"
					+ "id_transport=?,"
					+ "id_centrak_tag=?,"
					+ "surgeon_panel_ready=?,"
					+ "priority_cleaning=?,"
					+ "tag_checkin_date=?,"
					+ "tag_room_date=?,"
					+ "tag_ar_date=?,"
					+ "tag_checkout_date=? "
					+ "WHERE id_surgery=?");
			int i = 1;
			ps.setInt(i++, surgery.getSurgeryId());
			ps.setString(i++, surgery.getSurgery());
			ps.setString(i++,  surgery.getRemarks());
			ps.setObject(i++, surgery.getTransportId());
			ps.setObject(i++, surgery.getTagId() == 0 ? null : surgery.getTagId());
			ps.setBoolean(i++, surgery.isSurgeonPanelReady());
			ps.setBoolean(i++, surgery.isPriorityCleaning());
			ps.setObject(i++, DateUtils.getEpochFromIsoString(surgery.getTagCheckin()));
			ps.setObject(i++, DateUtils.getEpochFromIsoString(surgery.getTagRoom()));
			ps.setObject(i++, DateUtils.getEpochFromIsoString(surgery.getTagAr()));
			ps.setObject(i++, DateUtils.getEpochFromIsoString(surgery.getTagCheckout()));
			ps.setInt(i++, surgery.getId());
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
			ps.close();
			if (surgery.getTags().size() == 0) {
				ps = con.prepareStatement("DELETE FROM surgery_surgery_tags WHERE id_surgery=?");
				ps.setInt(1, surgery.getId());
				LOG.debug(Tools.stripObject(ps));
				ps.executeUpdate();
				ps.close();
			} else {
				ps = con.prepareStatement("INSERT INTO surgery_surgery_tags (id_surgery, id_surgery_tag) "
						+ "VALUES (?,?) "
						+ "ON DUPLICATE KEY UPDATE id_surgery_surgery_tag=id_surgery_surgery_tag");
				for (int t : surgery.getTags()) {
					ps.setInt(1, surgery.getId());
					ps.setInt(2, t);
					LOG.debug(Tools.stripObject(ps));
					ps.addBatch();						
				}
				ps.executeBatch();
				ps.close();
				ps = con.prepareStatement("DELETE FROM surgery_surgery_tags "
						+ "WHERE id_surgery=? AND id_surgery_tag NOT IN ("
						+ surgery.getTags().toString().replaceAll("\\[|\\]", "") + ")");
				ps.setInt(1, surgery.getId());
				LOG.debug(Tools.stripObject(ps));
				ps.executeUpdate();
				ps.close();
			}
			con.commit();
			con.setAutoCommit(true);
			
			updateSurgeryOnMapOrg(surgery);
		} catch (Exception e) {
			LOG.error("updateSurgeryEx", e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.rollbackAndCloseQuietly(con);
			DbUtils.closeQuietly(null, ps, r);
		}
	}

	public static Surgery restoreSurgery(int mapId, int surgeryId) throws MetaException {
		Connection con = null;
		PreparedStatement ps = null;
		try {
			con = Tools.getCon();
			ps = con.prepareStatement("UPDATE surgeries SET " +
					"id_bed=NULL," + 
					"id_surgery_state=" + SurgeryStates.PENDING.id + " " + 
					"WHERE id_surgery_map=? " +
					"AND id_surgery=? ");
			ps.setInt(1, mapId);
			ps.setInt(2, surgeryId);
			LOG.debug(Tools.stripObject(ps));
			if (ps.executeUpdate() == 0) throw new MetaException("Não foi possível restaurar a cirurgia");
			ps.close();
			ps = con.prepareStatement("UPDATE surgery_surgery_steps SET "
					+ "date_executed=NULL, id_event_source=NULL, event_data=NULL "
					+ "WHERE id_surgery=?");
			ps.setInt(1, surgeryId);
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
			ps.close();
			Surgery restored = null;
			for (Surgery surgery : getLocalSurgeries(mapId)) {
				if (surgery.getId() == surgeryId) {
					restored = surgery;
					break;
				}
			}
			return restored;
		} catch (Exception e) {
			LOG.error("updatePatientDelay", e);
			return null;
		} finally {
			DbUtils.closeQuietly(con, ps, null);
		}
	}

	public static String getSurgeryNewDate(Surgery surgery) {
		if (!"true".equals(Config.get("mv.dbenabled"))) {
			LOG.warn("getSurgeryNewDate: HIS DB ABSENT");
			return null;
		}
		
		Calendar cal = DateUtils.getFromIsoString(surgery.getScheduleInterval().getStartDate());
		cal.set(Calendar.HOUR_OF_DAY, 23);
		cal.set(Calendar.MINUTE, 59);
		cal.set(Calendar.SECOND, 59);
		cal.set(Calendar.MILLISECOND, 0);
		
		Connection con = null;
		PreparedStatement ps = null;
		ResultSet r = null;

		try {
			SimpleDateFormat dbFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

			con = Tools.getMvCon();
			ps = con.prepareStatement("SELECT "
					+ "TO_CHAR(DT_INICIO_AGE_CIR, 'YYYY-MM-DD\"T\"HH24:MI:SS') AS d0 "
					+ "FROM VW_AVISO_CIRURGIA "
					+ "WHERE CD_AVISO_CIRURGIA=? "
					+ "AND DT_INICIO_AGE_CIR > TO_DATE(?, 'YYYY-MM-DD HH24:MI:SS')");
			ps.setInt(1, surgery.getMvId());
			ps.setString(2, dbFormat.format(cal.getTime()));
			r = ps.executeQuery();
			if (r.next()) {
				Calendar newDate = DateUtils.getFromIsoString(r.getString("d0"));
				return DateUtils.getDate(newDate.getTimeInMillis());
			} else {
				return null;
			}
		} catch (Exception e) {
			LOG.error("getSurgeryNewDate", e);
			return null;
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}
	
	private static void surgeryMapMaintenance(Calendar start, Calendar end, boolean mvCompare, boolean removeCancelledSurgeries, boolean rebuildReport, boolean rebuildSchedule) {
		Connection con = null;
		Connection mvcon = null;
		PreparedStatement ps = null;
		ResultSet r = null;
		SimpleDateFormat DATE_FORMAT = new SimpleDateFormat("yyyy-MM-dd");
		SimpleDateFormat ISO_FORMAT = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss");
		
		LOG.info("START DATE:       {}", DATE_FORMAT.format(start.getTime()));
		LOG.info("END DATE:         {}", DATE_FORMAT.format(end.getTime()));
		LOG.info("MV COMPARE:       {}", mvCompare);
		LOG.info("REMOVE CANCELLED: {}", removeCancelledSurgeries);
		LOG.info("REBUILD REPORT:   {}", rebuildReport);
		try {
			mvcon = Tools.getStaticMvCon();			
			con = Tools.getStaticCon();
			con.setAutoCommit(false);

			int i;
			
			if (removeCancelledSurgeries) {
				LOG.info("********************************");
				LOG.info("* REMOVING CANCELLED SURGERIES *");
				LOG.info("********************************");
				ps = con.prepareStatement("DELETE a "
						+ "FROM surgeries a "
						+ "INNER JOIN surgery_maps b ON a.id_surgery_map=b.id_surgery_map "
						+ "WHERE b.map_date BETWEEN ? AND ? AND a.id_surgery_state IN (?,?)");
				i = 1;
				ps.setLong(i++, start.getTimeInMillis());
				ps.setLong(i++, end.getTimeInMillis());
				ps.setInt(i++,  SurgeryStates.CANCELED.id);
				ps.setInt(i++,  SurgeryStates.TRANSFERRED.id);
				LOG.debug(Tools.stripObject(ps));
				int count = ps.executeUpdate();
				LOG.info("* CANCELLED/TRASNFERRED SURGERIES REMOVED: {} *", count);
				DbUtils.closeQuietly(ps);
			}
			
			if (mvCompare) {
				LOG.info("**************************");
				LOG.info("* COMPARING MV SURGERIES *");
				LOG.info("**************************");
				ps = con.prepareStatement("SELECT "
						+ "*, UNIX_TIMESTAMP(DT_INICIO_AGE_CIR)*1000 AS map_date "
						+ "FROM view_mv_multitone_fix "
						+ "WHERE DT_INICIO_AGE_CIR BETWEEN ? AND ?");
				i = 1;
				ps.setString(i++, DATE_FORMAT.format(start.getTime()));
				ps.setString(i++, DATE_FORMAT.format(end.getTime()));
				LOG.debug(Tools.stripObject(ps));
				r = ps.executeQuery();
				while (r.next()) {
					String date = DATE_FORMAT.format(new Date(r.getLong("map_date")));
					LOG.info("* COMPARING MV SURGERIES: {} *", date);
					
					String surgeriesToRemove = r.getString("avisos_errados_do_dia");
					if (surgeriesToRemove != null) {
						PreparedStatement psRemove = con.prepareStatement("DELETE a "
								+ "FROM surgeries a "
								+ "INNER JOIN surgery_maps b ON a.id_surgery_map=b.id_surgery_map "
								+ "WHERE b.map_date=? AND a.id_mv IN (" + r.getString("avisos_errados_do_dia") + ")");
						psRemove.setLong(1, r.getLong("map_date"));
						LOG.debug(Tools.stripObject(psRemove));
						int count = psRemove.executeUpdate();
						LOG.info("* INVALID SURGERIES EXCLUDED: {}/{} *", count, surgeriesToRemove.split(",").length);
						DbUtils.closeQuietly(psRemove);
					}
					String surgeriesToAdd = r.getString("avisos_faltando"); 
					if (surgeriesToAdd != null) {
						int surgeryMapId = 0;
						PreparedStatement psMap = con.prepareStatement("SELECT id_surgery_map FROM surgery_maps WHERE map_date=?");
						psMap.setLong(1, r.getLong("map_date"));
						LOG.debug(Tools.stripObject(psMap));
						ResultSet rMap = psMap.executeQuery();
						if (rMap.next()) {
							surgeryMapId = rMap.getInt("id_surgery_map");
							DbUtils.closeQuietly(null, psMap, rMap);
						} else {
							LOG.info("* CREATING MISSING SURGERY MAP: {} *", date);
							
							DbUtils.closeQuietly(null, psMap, rMap);
							psMap = con.prepareStatement("INSERT INTO surgery_maps "
									+ "(id_surgery_map_state, map_date, map_updated, id_user) "
									+ "VALUES(?,?,?,?)", Statement.RETURN_GENERATED_KEYS);
							i = 1;
							long now = System.currentTimeMillis();
							psMap.setInt(i++, SurgeryMapStates.EXECUTED.id);
							psMap.setLong(i++, r.getLong("map_date"));
							psMap.setLong(i++, now);
							psMap.setLong(i++, 1);
							LOG.debug(Tools.stripObject(psMap));
							psMap.executeUpdate();
							rMap = psMap.getGeneratedKeys();
							rMap.next();
							surgeryMapId = rMap.getInt(1);
							DbUtils.closeQuietly(null, psMap, rMap);
						}
						PreparedStatement psSurgeries = mvcon.prepareStatement("select ac.cd_aviso_cirurgia," + 
								"s.ds_resumida," + 
								"to_char(age.dt_inicio_age_cir,'YYYY-MM-DD\"T\"HH24:MI:SS') dt_inicio_age_cir, " + 
								"to_char(age.dt_final_age_cir,'YYYY-MM-DD\"T\"HH24:MI:SS') dt_final_age_cir," + 
								"to_char(ac.dt_realizacao,'YYYY-MM-DD\"T\"HH24:MI:SS') dt_realiz," + 
								"to_char(ac.dt_saida_sal_cir,'YYYY-MM-DD\"T\"HH24:MI:SS')dt_saida_sal," +
								"ac.nm_paciente, " +
								"c.ds_cirurgia," + 
								"c.cd_cirurgia," + 
								"p.cd_prestador," + 
								"p.nm_prestador " + 
								"from dbamv.aviso_cirurgia ac," + 
								"     dbamv.cirurgia_aviso ca," + 
								"     dbamv.prestador_aviso pa," + 
								"     dbamv.age_cir age," + 
								"     dbamv.cirurgia c," + 
								"     dbamv.sal_cir s," + 
								"     dbamv.prestador p " + 
								"where ac.cd_sal_cir = s.cd_sal_cir " + 
								"and   ac.cd_aviso_cirurgia = ca.cd_aviso_cirurgia " + 
								"and   ac.cd_aviso_cirurgia = pa.cd_aviso_cirurgia " + 
								"and   ca.cd_cirurgia_aviso = pa.cd_cirurgia_aviso " + 
								"and   ca.cd_cirurgia = pa.cd_cirurgia " + 
								"and   pa.cd_prestador = p.cd_prestador " + 
								"and   ca.sn_principal = 'S' " + 
								"and   pa.sn_principal = 'S' " + 
								"and   ca.cd_cirurgia = c.cd_cirurgia " + 
								"and   ac.cd_aviso_cirurgia = age.cd_aviso_cirurgia " + 
								"and   ac.cd_aviso_cirurgia IN (" + surgeriesToAdd + ")");
						ResultSet rSurgeries = psSurgeries.executeQuery();
						Pattern pat = Pattern.compile("^SO\\s(\\d{2}).*$");
						psMap = con.prepareStatement("INSERT INTO surgeries " + 
								"(id_surgery_map, " + 
								"id_mv, " + 
								"id_bed, " + 
								"id_surgery_state, " + 
								"schedule_start, " + 
								"schedule_end, " + 
								"setup_start, " + 
								"setup_end, " + 
								"current_start, " + 
								"current_end, " + 
								"patient, " +
								"id_mv_surgeon, " +
								"surgeon, " + 
								"id_mv_surgery, " +
								"surgery, " + 
								"remarks," +
								"report) " + 
								"VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)");						
						while (rSurgeries.next()) {
							Integer bedId = null;
							String room = rSurgeries.getString("ds_resumida").trim();
							Matcher m = pat.matcher(room);
							if (m.matches()) {
								PreparedStatement psRoom = con.prepareStatement("SELECT id_bed FROM view_beds WHERE id_wing <> 85 AND room LIKE 'S" + m.group(1) + "%'");
								ResultSet rRoom = psRoom.executeQuery();
								if (rRoom.next()) bedId = rRoom.getInt("id_bed");
								DbUtils.closeQuietly(null, psRoom, rRoom);
							}
							LOG.info("* CREATING SURGERY [{}] *", rSurgeries.getInt("cd_aviso_cirurgia"));
							try {
								i = 1;
								psMap.setInt(i++, surgeryMapId);
								psMap.setInt(i++, rSurgeries.getInt("cd_aviso_cirurgia"));
								psMap.setObject(i++, bedId);
								psMap.setInt(i++, bedId != null ? SurgeryStates.EXECUTED.id : SurgeryStates.PENDING.id);
								psMap.setLong(i++, DateUtils.getFromIsoString(rSurgeries.getString("dt_inicio_age_cir")).getTimeInMillis());
								psMap.setLong(i++, DateUtils.getFromIsoString(rSurgeries.getString("dt_final_age_cir")).getTimeInMillis());
								psMap.setLong(i++, DateUtils.getFromIsoString(rSurgeries.getString("dt_inicio_age_cir")).getTimeInMillis());
								psMap.setLong(i++, DateUtils.getFromIsoString(rSurgeries.getString("dt_final_age_cir")).getTimeInMillis());
								psMap.setLong(i++, DateUtils.getFromIsoString(rSurgeries.getString("dt_realiz")).getTimeInMillis());
								psMap.setLong(i++, DateUtils.getFromIsoString(rSurgeries.getString("dt_saida_sal")).getTimeInMillis());
								psMap.setString(i++, rSurgeries.getString("nm_paciente"));
								psMap.setInt(i++, rSurgeries.getInt("cd_prestador"));
								psMap.setString(i++, rSurgeries.getString("nm_prestador"));
								psMap.setInt(i++, rSurgeries.getInt("cd_cirurgia"));
								psMap.setString(i++, rSurgeries.getString("ds_cirurgia"));
								psMap.setString(i++, "ORIGEM: MV");
								psMap.setString(i++, "");
								LOG.debug(Tools.stripObject(psMap));
								psMap.addBatch();
							} catch (Exception e) {
								LOG.error("psMap batch", e);
							}
						}
						int[] results = psMap.executeBatch();
						DbUtils.closeQuietly(psMap);
						int count = 0;
						for (int res : results) count += res;						
						LOG.info("* SURGERIES CREATED: {}/{} *", count, surgeriesToAdd.split(",").length);
					}
				}
			}			
						
			if (rebuildReport) {
				LOG.info("******************************");
				LOG.info("* REBUILDING SURGERY REPORTS *");
				LOG.info("******************************");
				
				ps = con.prepareStatement("SELECT "
						+ "a.id_surgery, a.id_mv, DATE(FROM_UNIXTIME(b.map_date/1000)) AS map "
						+ "FROM surgeries a "
						+ "INNER JOIN surgery_maps b ON a.id_surgery_map=b.id_surgery_map "
						+ "WHERE b.map_date BETWEEN ? AND ? "
						+ "ORDER BY b.map_date");
				i = 1;
				ps.setLong(i++, start.getTimeInMillis());
				ps.setLong(i++, end.getTimeInMillis());
				LOG.debug(Tools.stripObject(ps));
				r = ps.executeQuery();
				
				PreparedStatement psBatch = con.prepareStatement("UPDATE surgeries SET "
						+ "surgery=?, id_mv_surgery=?,"
						+ "surgeon=?, id_mv_surgeon=?,"
						+ "report=? "
						+ "WHERE id_surgery=?");
				
				while (r.next()) {							
					LOG.info("* REBUILDING REPORT: {} [{}] *", r.getString("map"), r.getInt("id_mv"));
					i = 1;					
					ModelData report;
					try {
						report = getSurgeryReport(mvcon, r.getInt("id_mv"));
					} catch (Exception e) {
						LOG.error("getSurgeryReport({}) failed: {}", r.getInt("id_mv"), e.getMessage());
						continue;
					}
					List<ModelData> surgeries = report.get("surgeries");
//					if (r.getInt("id_mv") == 308965) {
//						LOG.info("AQUI");
//					}
					boolean mainSurgeryFound = false;
					boolean mainSurgeonFound = false;
					for (ModelData surgery : surgeries) {
						if ("S".equals(surgery.get("main"))) {
							mainSurgeryFound = true;
							psBatch.setString(i++, surgery.get("surgery"));
							psBatch.setInt(i++, surgery.get("id"));
							List<ModelData> doctors = surgery.get("doctors");
							for (ModelData doctor : doctors) {
								if ("S".equals(doctor.get("main"))) {
									mainSurgeonFound = true;
									psBatch.setString(i++, doctor.get("name"));
									psBatch.setInt(i++, doctor.get("id"));
									break;
								}
							}
							break;
						}
					}
					if (mainSurgeonFound && mainSurgeryFound) {
						psBatch.setString(i++, gson.toJson(report));
						psBatch.setInt(i++, r.getInt("id_surgery"));
						LOG.debug(Tools.stripObject(psBatch));
						psBatch.addBatch();
//						psBatch.executeUpdate();
//						psBatch.close();
					} else {
						LOG.error("FAILED TO REBUILD REPORT [{}]: SURGERY [{}] SURGEON [{}]", r.getInt("id_mv"), mainSurgeryFound, mainSurgeonFound);
					}
				}
				psBatch.executeBatch();
				
				DbUtils.closeQuietly(ps);
				DbUtils.closeQuietly(psBatch);
				DbUtils.closeQuietly(r);
			}
			
			if (rebuildSchedule) {
				LOG.info("*****************************");
				LOG.info("* REBUILDING SCHEDULE DATES *");
				LOG.info("*****************************");
				
				ps = con.prepareStatement("SELECT "
						+ "a.id_surgery, a.id_mv, DATE(FROM_UNIXTIME(b.map_date/1000)) AS map "
						+ "FROM surgeries a "
						+ "INNER JOIN surgery_maps b ON a.id_surgery_map=b.id_surgery_map "
						+ "WHERE b.map_date BETWEEN ? AND ? "
						+ "ORDER BY b.map_date");
				i = 1;
				ps.setLong(i++, start.getTimeInMillis());
				ps.setLong(i++, end.getTimeInMillis());
				LOG.debug(Tools.stripObject(ps));
				r = ps.executeQuery();
				
				PreparedStatement psBatch = con.prepareStatement("UPDATE surgeries SET "
						+ "schedule_start=?, schedule_end=? "
						+ "WHERE id_surgery=?");
				
				while (r.next()) {					
					LOG.info("* REBUILDING SCHEDULE: {} [{}] *", r.getString("map"), r.getInt("id_mv"));

					PreparedStatement psDates = mvcon.prepareStatement("SELECT "
							+ "TO_CHAR(DT_INICIO_AGE_CIR, 'YYYY-MM-DD\"T\"HH24:MI:SS') AS d0, "
							+ "TO_CHAR(DT_FINAL_AGE_CIR, 'YYYY-MM-DD\"T\"HH24:MI:SS') AS d1 "
							+ "FROM dbamv.age_cir "
							+ "WHERE cd_aviso_cirurgia=?");
					psDates.setInt(1, r.getInt("id_mv"));
					ResultSet rsDates = psDates.executeQuery();					
					if (!rsDates.next()) {
						LOG.error("FAILED TO REBUILD SCHEDULE DATES [{}]", r.getInt("id_mv"));
					} else {
						i = 1;
						psBatch.setLong(i++, ISO_FORMAT.parse(rsDates.getString("d0")).getTime());
						psBatch.setLong(i++, ISO_FORMAT.parse(rsDates.getString("d1")).getTime());
						psBatch.setInt(i++, r.getInt("id_Surgery"));
						LOG.debug(Tools.stripObject(psBatch));
						psBatch.addBatch();						
					}
					rsDates.close();
					rsDates = null;
					psDates.close();
					psDates = null;					
				}
				psBatch.executeBatch();
				
				DbUtils.closeQuietly(ps);
				DbUtils.closeQuietly(psBatch);
				DbUtils.closeQuietly(r);
			}
			
			LOG.info("COMMITING DATA");
			con.commit();
			LOG.info("DONE");
		} catch (Exception e) {
			LOG.error("surgeryMapMaintenance", e);
		} finally {
			DbUtils.rollbackAndCloseQuietly(con);
			DbUtils.closeQuietly(mvcon);
		}
	}
		
	public static Surgery getMvIdFromAttId(SurgeryMap map, int attId) throws MetaException {
		if ("TASY".equals(Config.get("surgery.mode"))) {
			return getSurgeryFromPatientRegistrationTasy(map, attId);
		} else {
			return getSurgeryFromPatientRegistrationMv(map, attId); 
		}
	}
	private static Surgery getSurgeryFromPatientRegistrationTasy(SurgeryMap map, int attId) {
		String registrationId = attId + "";
		for (Surgery s : map.getSurgeries()) {
			String registration = s.getReport().get("registration");
			if (registrationId.equals(registration)) return s;
		}
		return null;
	}
	
	private static Surgery getSurgeryFromPatientRegistrationMv(SurgeryMap map, int attId) throws MetaException { 
		if (!"true".equals(Config.get("mv.dbenabled"))) {
			LOG.warn("getSurgeryFromPatientRegistrationMv: HIS DB ABSENT");
			return null;
		}
		
		Connection con = null;
		PreparedStatement ps = null;
		ResultSet r = null;

		try {
			con = Tools.getMvCon();
			
			List<Integer> surgeryIdList = new ArrayList<Integer>();
			for (Surgery s : map.getSurgeries()) {
				surgeryIdList.add(s.getMvId());
			}
			String inClause = surgeryIdList.isEmpty() ? "" :
				" AND CD_AVISO_CIRURGIA IN (" + surgeryIdList.toString().replaceAll("\\[|\\]", "") + ")";
			ps = con.prepareStatement("SELECT CD_AVISO_CIRURGIA FROM VW_ATENDIMENTO WHERE CD_ATENDIMENTO=?" + inClause);
			ps.setInt(1, attId);
			LOG.debug(Tools.stripObject(ps));
			r = ps.executeQuery();
			Surgery surgery = null;
			if (r.next()) {
				for (Surgery s : map.getSurgeries()) {
					if (s.getMvId() == r.getInt("CD_AVISO_CIRURGIA")) {
						surgery = s;
						break;
					}
				}
			}
			return surgery;
		} catch (Exception e) { 
			LOG.error("getSurgeryFromPatientRegistrationMv", e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}

	private static boolean isValidDate(DateInterval d) {
		Calendar d0 = DateUtils.getFromIsoString(d.getStartDate());
		Calendar d1 = DateUtils.getFromIsoString(d.getEndDate());
		return d.isValid() && d0 != null && d1 != null && d0.getTimeInMillis() < d1.getTimeInMillis();
	}
	
	public static void validateDates(SurgeryMap map) throws MetaException {
		if (map == null) return;
		
		for (Surgery s : map.getSurgeries()) {
			if (!isValidDate(s.getScheduleInterval())) throw new MetaException("Aviso " + s.getMvId() + ": data de agendamento inválida [" + s.getScheduleInterval().toString() + "]");
			if (!isValidDate(s.getSetupInterval())) throw new MetaException("Aviso " + s.getMvId() + ": data de configuração inválida [" + s.getSetupInterval().toString() + "]");
			if (!isValidDate(s.getCurrentInterval())) throw new MetaException("Aviso " + s.getMvId() + ": data de execução inválida [" + s.getCurrentInterval().toString() + "]");
		}
	}
	
	public static void main(String args[]) throws ParseException {
		SimpleDateFormat DATE_FORMAT = new SimpleDateFormat("yyyy-MM-dd");
		if (args.length != 7) {
			LOG.error("USAGE: com.sh.multitone.server.surgery.MapUtils propPath start end mvCompare removeCancelled rebuildReport rebuildSchedule");
			return;
		}
		Config.create(args[0]);
		Calendar start = Calendar.getInstance();
		start.setTime(DATE_FORMAT.parse(args[1]));
		Calendar end = Calendar.getInstance();
		end.setTime(DATE_FORMAT.parse(args[2]));
		boolean mvCompare = "1".equals(args[3]);
		boolean removeCancelled = "1".equals(args[4]);
		boolean rebuildReport = "1".equals(args[5]);
		boolean rebuildSchedule = "1".equals(args[6]);
		surgeryMapMaintenance(start, end, mvCompare, removeCancelled, rebuildReport, rebuildSchedule);
	}

//	public static void main(String args[]) throws ParseException {
//		String jsonA = "{\"boxes\":[],\"surgical_suit_id\":0,\"image\":[],\"birthdate\":\"14/01/2021\",\"health_plan\":\"Particular\",\"surgeries\":[{\"doctors\":[{\"role\":\"\",\"name\":\"Alfredo Carlos Simões Dornellas de Barros (CRM 31918)\",\"main\":\"S\",\"id\":31918}],\"main\":\"S\",\"id\":0,\"surgery\":\"NÃO DEFINIDA\"}],\"patient\":\"Paciente Confirmar Cirurgico\",\"equipment\":[],\"alergies\":[],\"id_room\":0,\"age\":\"1\",\"anesthesia\":\"Taxa de reserva de sala - PART\"}";
//		String jsonB = "{\"boxes\":[],\"surgical_suit_id\":0,\"image\":[],\"birthdate\":\"14/01/2021\",\"health_plan\":\"Particular\",\"surgeries\":[{\"doctors\":[{\"role\":\"\",\"name\":\"Alfredo Carlos Simões Dornellas de Barros (CRM 31918)\",\"main\":\"S\",\"id\":31918}],\"main\":\"S\",\"id\":0,\"surgery\":\"NÃO DEFINIDA\"}],\"equipment\":[],\"alergies\":[],\"anesthesia\":\"Taxa de reserva de sala - PART\",\"patient\":\"Paciente Confirmar Cirurgico\",\"id_room\":0,\"age\":\"1\"}";
//		ModelData modelA = gson.fromJson(jsonA, BaseModel.class);
//		ModelData modelB = gson.fromJson(jsonB, BaseModel.class);
//		System.out.println("A=B: " + compareReport(modelA, modelB));
//	}

}
