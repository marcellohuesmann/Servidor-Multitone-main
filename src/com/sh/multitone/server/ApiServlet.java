package com.sh.multitone.server;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;

import javax.servlet.ServletInputStream;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.data.ModelData;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.sh.multitone.server.daemons.EventsDaemon;
import com.sh.multitone.server.daemons.EventsDaemon.EventItem;
import com.sh.multitone.server.daemons.InterfacesDaemon;
import com.sh.multitone.server.freeswitch.FreeSwitchController;
import com.sh.multitone.server.util.Config;
import com.sh.multitone.server.util.DbUtils;
import com.sh.multitone.server.util.Tools;
import com.sh.multitone.shared.EventType;
import com.sh.multitone.shared.EventType.EventSources;
import com.sh.multitone.shared.MetaException;

@SuppressWarnings("serial")
public class ApiServlet extends HttpServlet {
	private static final Logger LOG = LoggerFactory.getLogger(ApiServlet.class.getName());
	
	private enum ResultCodes {
		ERR_INVALID_ARGUMENTS,
		ERR_INVALID_EVENT,
		ERR_INVALID_BED,
		ERR_INVALID_REG,
		ERR_SYSTEM_ERROR,
		ERR_SUCCESS_ENABLED,
		ERR_SUCCESS_ACCEPTED,
		ERR_SUCCESS_STARTED,
		ERR_SUCCESS_DISABLED, 
		ERR_NOT_STARTED,
		ERR_ALREADY_STARTED,
		ERR_ALREADY_ACCEPTED,
		ERR_QUERY_RESULT;
	}

	private static String lastSipMessage = "";
	private static int sipMessageCount;
	private static int sipMessageErrors;
	private static final SimpleDateFormat SDF = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss");
	
	public static ModelData getSipMonitorData() {
		if (FreeSwitchController.getInstance().getStatus() == null) return null;
		ModelData model = new BaseModel();
		model.set("last_message_time", lastSipMessage);
		model.set("message_count", sipMessageCount);
		model.set("error_count", sipMessageErrors);
		return model;
	}
	
	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
		boolean json = false;
		try {
			LOG.info("{}: {}", req.getRemoteAddr(), req.getQueryString());

			String source = req.getParameter("src");
			
			if (source == null) {
				respond(resp, ResultCodes.ERR_INVALID_ARGUMENTS, json);
				return;
			} else if (source.startsWith("URA") && !SystemBootstrap.settings.isFreeswitch()) {
				LOG.error("FREESWITCH not enabled as an active interface");
				resp.setStatus(HttpServletResponse.SC_FORBIDDEN);
				return;
			} else if (source.equals("RAULAND_SIP") && !SystemBootstrap.settings.isRaulandSip()) {
				LOG.error("RAULAND_SIP not enabled as an active interface");
				resp.setStatus(HttpServletResponse.SC_FORBIDDEN);
				return;
			}
			
			String event = req.getParameter("event");
			
			if (source.equals("RAULAND_SIP")) {
				lastSipMessage = SDF.format(new Date());
				sipMessageCount++;
				if (!InterfacesDaemon.getInstance().processRaulandMessage(EventSources.RAULAND_SIP, source, req.getRemoteAddr(), event)) {
					sipMessageErrors++;
				}
				resp.setStatus(HttpServletResponse.SC_OK); 
			} else {
				String action = req.getParameter("action");
				String extension = req.getParameter("extension");

				if (action != null) {
					json = true;
					if (action.equals("QUERY")) {
						if (source == null || (event == null && extension == null)) {					
							respond(resp, ResultCodes.ERR_INVALID_ARGUMENTS, json);
							return;
						}
						queryData(resp, source, event, extension, json);
					} else if (action.equals("QUERY_STAFF")) {
						String reg = req.getParameter("registration");
						if (source == null || reg == null) {					
							respond(resp, ResultCodes.ERR_INVALID_ARGUMENTS, json);
							return;
						}
						queryRegistration(resp, reg);					
					} else if (action.equals("EXECUTE")) {
						String eventId = req.getParameter("eventId");
						String command = req.getParameter("command");
						String bedId = req.getParameter("bedId");
						String remarks = req.getParameter("remarks");
						if (eventId == null || bedId == null || command == null) {
							respond(resp, ResultCodes.ERR_INVALID_ARGUMENTS, json);
							return;
						}
						CodeData cd = new CodeData(Integer.parseInt(eventId), 0, CodeCommands.valueOf(command));
						BedData bd = new BedData(Integer.parseInt(bedId), 0);
						respond(resp, executeCommand(source, cd, bd, remarks), json);
					} else if (action.equals("BCST_START")) {
						if (!SystemBootstrap.settings.isFreeswitch()) {
							LOG.error("FREESWITCH not enabled as an active interface");
							resp.setStatus(HttpServletResponse.SC_FORBIDDEN);
							return;
						} 
						String destinations = req.getParameter("destinations");
						String sms = req.getParameter("sms");
						String audio = req.getParameter("audio");
						if (destinations == null || sms == null || audio == null) {
							respond(resp, ResultCodes.ERR_INVALID_ARGUMENTS, json);
							return;
						}					
						int bcstId = FreeSwitchController.getInstance().addBroadcast(Arrays.asList(destinations.split(",")), sms, audio);
						respond(resp, bcstId);
					} else if (action.equals("BCST_CANCEL")) {
						if (!SystemBootstrap.settings.isFreeswitch()) {
							LOG.error("FREESWITCH not enabled as an active interface");
							resp.setStatus(HttpServletResponse.SC_FORBIDDEN);
							return;
						}
						String bcstId = req.getParameter("bcstId"); 
						if (bcstId == null) {
							respond(resp, ResultCodes.ERR_INVALID_ARGUMENTS, json);
							return;
						}										
						FreeSwitchController.getInstance().removeBroadcast(Integer.parseInt(bcstId));
					} else {
						respond(resp, ResultCodes.ERR_INVALID_ARGUMENTS, json);
					}
				} else if (source == null || event == null || extension == null) {
					respond(resp, ResultCodes.ERR_INVALID_ARGUMENTS, json);
				} else {
					queryData(resp, source, event, extension, json);
				}				
			}
		}
		catch (Exception e) {
			LOG.error("", e);
			resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
			respond(resp, ResultCodes.ERR_SYSTEM_ERROR, json);
		}
	}
	
	private void queryRegistration(HttpServletResponse resp, String reg) throws MetaException {
		Connection con = Tools.getCon();
		PreparedStatement ps = null;
		ResultSet r = null;
		
		try {			
			ps = con.prepareStatement("SELECT * FROM view_staff_members WHERE registration=?");
			ps.setString(1, reg);
			LOG.debug(Tools.stripObject(ps));
			r = ps.executeQuery();
			if (!r.first()) {
				respond(resp, ResultCodes.ERR_INVALID_REG, true);
				return;
			} 			
			
			JsonObject staff = new JsonObject();
			staff.addProperty("id", r.getInt("id_staff_member"));
			staff.addProperty("name", r.getString("staff_member"));
			staff.addProperty("transport", r.getBoolean("transport"));
			JsonObject json = new JsonObject();
			json.addProperty("result", ResultCodes.ERR_QUERY_RESULT.name());
			json.add("staff", staff);
			resp.setContentType("application/json");
			resp.setStatus(HttpServletResponse.SC_OK);
			resp.getOutputStream().write(json.toString().getBytes());	
			
		} catch (Exception e) {
			LOG.error("getBedData", e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}			
	}

	private enum CodeCommands { TOGGLE, ENABLE, ACCEPT, START, DISABLE }
	private class CodeData {
		final int eventId;
		final int categoryId;
		final CodeCommands command;
		public CodeData(int eventId, int categoryId, CodeCommands command) { 
			this.eventId = eventId; this.categoryId = categoryId; this.command = command; 
		}
	}
	
	private class BedData {
		final int bedId;
		final int bedIndex;
		public BedData(int bedId, int bedIndex) { this.bedId = bedId; this.bedIndex = bedIndex; }
	}
	
	private void queryData(HttpServletResponse resp, String source, String event, String extension, boolean isJson) throws MetaException, IOException {
		CodeData cd = null;
		if (event != null) {
			cd = getCodeData(event);
			if (cd.command == null || cd.eventId == -1) {
				respond(resp, ResultCodes.ERR_INVALID_EVENT, isJson);
				return;
			}
		}
		
		List<BedData> beds = getBedData(extension);
		if (beds.size() == 1 && isJson == false) {
			respond(resp, executeCommand(source, cd, beds.get(0), null), isJson);
		} else if (isJson) {
			JsonObject json = new JsonObject();
			json.addProperty("result", ResultCodes.ERR_QUERY_RESULT.name());
			if (cd != null) {
				JsonObject cdJson = new JsonObject();
				cdJson.addProperty("eventId", cd.eventId);
				cdJson.addProperty("categoryId", cd.categoryId);
				cdJson.addProperty("command", cd.command.name());			
				json.add("codeData", cdJson);
			}
			JsonArray arJson = new JsonArray();
			for (BedData b : beds) {
				JsonObject bdJson = new JsonObject();
				bdJson.addProperty("bedId", b.bedId);
				bdJson.addProperty("bedIndex", b.bedIndex);
				arJson.add(bdJson);
			}
			json.add("bedList", arJson);

			resp.setContentType("application/json");
			resp.setStatus(HttpServletResponse.SC_OK);
			resp.getOutputStream().write(json.toString().getBytes());
		} else {
			respond(resp, ResultCodes.ERR_INVALID_BED, isJson);
		}
	}
	
	private ResultCodes executeCommand(String source, CodeData code, BedData bed, String remarks) throws MetaException {
		InterfacesDaemon ic = InterfacesDaemon.getInstance();			

		EventType eventType = ic.getEventById(code.eventId);
		if (eventType == null) {
			return ResultCodes.ERR_INVALID_EVENT;
		}

		EventsDaemon events = EventsDaemon.getInstance();
		if (code.command == CodeCommands.TOGGLE) {
			if (events.isActive(eventType.getIdEventType(), bed.bedId)) {
				if ("true".equals(Config.get("api.dontDisableOnToggle"))) {
					return ResultCodes.ERR_SUCCESS_ENABLED;
				} else {
					events.finished(EventSources.API, source, eventType.getIdEventType(), bed.bedId, null);
					return ResultCodes.ERR_SUCCESS_DISABLED;
				}
			} else {
				EventItem event = events.eventReceived(EventSources.API, source, eventType, ic.getBed(bed.bedId), remarks);
				return event == null ? ResultCodes.ERR_SYSTEM_ERROR : ResultCodes.ERR_SUCCESS_ENABLED;
			}
		} else {
			if (code.command == CodeCommands.ENABLE) {
				// FIXME: CHECK THIS BLOCK!!!
				if (eventType.getIdServiceEvent() != null && "true".equals(Config.get("events.enableEventChain"))) {
					EventItem active = events.getActiveServiceEvent(bed.bedId);
					if (active != null) {
						if (events.finished(EventSources.API, source, active.getEventType().getIdEventType(), bed.bedId, eventType)) {
							return ResultCodes.ERR_SUCCESS_ENABLED;
						} else {
							return ResultCodes.ERR_SYSTEM_ERROR;
						}
					}
				}
				EventItem event = events.eventReceived(EventSources.API, source, eventType, ic.getBed(bed.bedId), remarks);
				return event == null ? ResultCodes.ERR_SYSTEM_ERROR : ResultCodes.ERR_SUCCESS_ENABLED;
			} else if (code.command == CodeCommands.START) {
				if (events.isActive(eventType.getIdEventType(), bed.bedId)) {
					if (events.checkT2(code.eventId, bed.bedId)) {
						return ResultCodes.ERR_ALREADY_STARTED;
					} else if (events.setT2(EventSources.API, source, code.eventId, bed.bedId)) {
						return ResultCodes.ERR_SUCCESS_STARTED;						
					} else {
						return ResultCodes.ERR_SYSTEM_ERROR;	
					}
				} else {
					return ResultCodes.ERR_NOT_STARTED;
				}
			} else if (code.command == CodeCommands.ACCEPT) {
				if (events.isActive(eventType.getIdEventType(), bed.bedId)) {
					if (events.checkT1(code.eventId, bed.bedId)) {
						return ResultCodes.ERR_ALREADY_ACCEPTED;
					} else if (events.setT1(EventSources.API, source, code.eventId, bed.bedId)) {
						return ResultCodes.ERR_SUCCESS_ACCEPTED;						
					} else {
						return ResultCodes.ERR_SYSTEM_ERROR;	
					}
				} else {
					return ResultCodes.ERR_NOT_STARTED;
				}
			} else if (code.command == CodeCommands.DISABLE) {
				EventItem e = events.getEvent(eventType.getIdEventType(), bed.bedId);
				if (e != null) {
					EventType chainedEvent = events.getChainedEvent(e);
					if (events.finished(EventSources.API, source, eventType.getIdEventType(), bed.bedId, chainedEvent)) {
						return ResultCodes.ERR_SUCCESS_DISABLED;
					} else {
						return ResultCodes.ERR_SYSTEM_ERROR;	
					}
				} else {
					return ResultCodes.ERR_NOT_STARTED;
				}
			} else {
				return ResultCodes.ERR_SYSTEM_ERROR;
			}
		}
	}
	
	private void respond(HttpServletResponse resp, ResultCodes result, boolean isJson) throws IOException {
		if (isJson) {
			JsonObject json = new JsonObject();
			json.addProperty("result", result.name());
			resp.setContentType("application/json");
			resp.setStatus(HttpServletResponse.SC_OK);
			resp.getOutputStream().write(json.toString().getBytes());
		} else {
			resp.setContentType("text/plain");
			resp.setStatus(HttpServletResponse.SC_OK);
			resp.getOutputStream().write(result.name().getBytes());
		}
	}
		
	private void respond(HttpServletResponse resp, int bcstId) throws IOException {
		JsonObject json = new JsonObject();
		json.addProperty("result", ResultCodes.ERR_SUCCESS_ENABLED.name());
		json.addProperty("bcstId", bcstId);
		resp.setContentType("application/json");
		resp.setStatus(HttpServletResponse.SC_OK);
		resp.getOutputStream().write(json.toString().getBytes());
	}

	private CodeData getCodeData(String event) throws MetaException {
		Connection con = Tools.getCon();
		PreparedStatement ps = null;
		ResultSet r = null;
		String q = "";  
		try {			
			boolean toggle = "true".equalsIgnoreCase(Config.get("api.toggleEvent"));
			String referenceEvent = event;

			CodeCommands cc = null;

			if (toggle) {
				cc = CodeCommands.TOGGLE;
			} else {
				String command = "0";
				if (!event.endsWith("0")) {
					referenceEvent = event.substring(0, event.length() - 1) + "0";
					command = event.substring(event.length() - 1, event.length());
				}
				switch (command) {
				case "0":
					cc = CodeCommands.ENABLE;
					break;
				case "1":
					cc = CodeCommands.START;
					break;
				case "2":
					cc = CodeCommands.DISABLE;
					break;
				default:
					cc = null;
					break;
				}
			}
						
			q = "SELECT id_event_type, id_event_category FROM event_types WHERE extension=?";
			ps = con.prepareStatement(q);
			ps.setString(1, referenceEvent);
			LOG.debug(Tools.stripObject(ps));
			r = ps.executeQuery();
			if (r.first()) {
				return new CodeData(r.getInt("id_event_type"), r.getInt("id_event_category"), cc);
			} 
			return new CodeData(-1, 0, cc);
		} catch (Exception e) {
			LOG.error("getCodeData", e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}
	
	private List<BedData> getBedData(String extension) throws MetaException {
		Connection con = Tools.getCon();
		PreparedStatement ps = null;
		ResultSet r = null;
		List<BedData> result = new ArrayList<BedData>();
		
		try {			
			ps = con.prepareStatement("SELECT id_bed FROM beds WHERE extension=?");
			ps.setString(1, extension);
			LOG.debug(Tools.stripObject(ps));
			r = ps.executeQuery();
			if (r.first()) {
				result.add(new BedData(r.getInt("id_bed"), 0));
				return result;
			} 
			r.close();
			ps.close();
			
			ps = con.prepareStatement("SELECT id_bed, extension FROM beds WHERE extension LIKE ? ORDER BY extension");
			ps.setString(1, extension + "-%");
			LOG.debug(Tools.stripObject(ps));
			r = ps.executeQuery();
			while (r.next()) {
				String e = r.getString("extension");
				String indexPart = e.substring(e.indexOf('-') + 1);
				Integer index = Integer.parseInt(indexPart);
				result.add(new BedData(r.getInt("id_bed"), index));
			}
			return result;
		} catch (Exception e) {
			LOG.error("getBedData", e);
			throw new MetaException(e.getMessage());
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}
	
	@Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
		LOG.debug(getBody(request));
    }
	
	private String getBody(HttpServletRequest request) throws IOException {

	    String body = null;
	    StringBuilder stringBuilder = new StringBuilder();
	    BufferedReader bufferedReader = null;

	    try {
	        ServletInputStream inputStream = request.getInputStream();
	        if (inputStream != null) {
	            bufferedReader = new BufferedReader(new InputStreamReader(inputStream));
	            char[] charBuffer = new char[128];
	            int bytesRead = -1;
	            while ((bytesRead = bufferedReader.read(charBuffer)) > 0) {
	                stringBuilder.append(charBuffer, 0, bytesRead);
	            }
	        } else {
	            stringBuilder.append("");
	        }
	    } catch (IOException ex) {
	        throw ex;
	    } finally {
	        if (bufferedReader != null) {
	            try {
	                bufferedReader.close();
	            } catch (IOException ex) {
	                throw ex;
	            }
	        }
	    }

	    body = stringBuilder.toString();
	    return body;
	}

	public static void main(String[] args) {
		String event = "*1002";
		String referenceEvent = event;
		String command = "0";
		if (!event.endsWith("0")) {
			referenceEvent = event.substring(0, event.length() - 1) + "0";
			command = event.substring(event.length() - 1, event.length());
		}
		System.out.println("Command: " + command);
		System.out.println("Reference event: " + referenceEvent);
	}
}
