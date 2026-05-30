package com.sh.multitone.server.daemons;

import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.extjs.gxt.ui.client.data.ModelData;
import com.sh.multitone.server.util.Config;
import com.sh.multitone.server.util.DbUtils;
import com.sh.multitone.server.util.Tools;
import com.sh.multitone.shared.EventType;
import com.sh.multitone.shared.EventType.EventSources;
import com.sh.multitone.shared.MetaException;

import ca.uhn.hl7v2.DefaultHapiContext;
import ca.uhn.hl7v2.HL7Exception;
import ca.uhn.hl7v2.HapiContext;
import ca.uhn.hl7v2.app.Initiator;
import ca.uhn.hl7v2.app.SimpleServer;
import ca.uhn.hl7v2.llp.LLPException;
import ca.uhn.hl7v2.model.Message;
import ca.uhn.hl7v2.model.Segment;
import ca.uhn.hl7v2.model.Varies;
import ca.uhn.hl7v2.model.v23.datatype.CE;
import ca.uhn.hl7v2.model.v23.group.ORU_R01_OBSERVATION;
import ca.uhn.hl7v2.model.v23.group.ORU_R01_ORDER_OBSERVATION;
import ca.uhn.hl7v2.model.v23.message.ADT_A08;
import ca.uhn.hl7v2.model.v23.message.ORU_R01;
import ca.uhn.hl7v2.model.v23.segment.PID;
import ca.uhn.hl7v2.model.v23.segment.PV1;
import ca.uhn.hl7v2.parser.Parser;
import ca.uhn.hl7v2.parser.PipeParser;
import ca.uhn.hl7v2.protocol.ReceivingApplication;
import ca.uhn.hl7v2.protocol.ReceivingApplicationException;
import ca.uhn.hl7v2.util.Terser;

public class HL7Daemon implements ReceivingApplication<Message> {
	private static final Logger LOG = LoggerFactory.getLogger(HL7Daemon.class.getName());

	private static final String FLD_SEP = "|";
	private static final String ENC_CHAR = "^~\\&";
	private static final String APL_ENV = "Multitone";

	private static HL7Daemon instance;
	private final int DEFAULT_PORT = 20000;
	private int port;
	private ExecutorService executor;
	public static boolean createInstance() {
		if (instance != null) {
			return false;
		}
		instance = new HL7Daemon();
		return true;
	}
	
	public static void shutdown() {
		if (instance == null || instance.server == null || !instance.server.isRunning()) {
			return;
		}
		LOG.debug("Shutting down");
		try {
			instance.server.getExecutorService().shutdownNow();
			instance.server.stopAndWait();
			instance.executor.shutdownNow();
		} catch (Exception e) {
			LOG.error("shutdown", e);
		} finally {
			instance = null;
		}
	}
	
	public static HL7Daemon getInstance() { return instance; }
	
	private SimpleServer server;
	
	private HL7Daemon() {
		restartServer();
	}
	
	public int getPort() {return port;}
	public void restartServer() {
		port = DEFAULT_PORT;
		try {
			port = Integer.parseInt(Config.get("hl7.serverPort"));
		} catch (NumberFormatException e) {
		}
		if (server != null && server.isRunning()) {
			server.getExecutorService().shutdownNow();
			server.stopAndWait();
		}
		
		HapiContext context = new DefaultHapiContext();
		context.getParserConfiguration().setValidating(false);		
		server = new SimpleServer(context, DEFAULT_PORT, false);
		server.registerApplication(this);
		server.start();
		
		if (executor != null) executor.shutdownNow();
		executor = Executors.newCachedThreadPool();
	}

	private synchronized boolean processMessage(String location, String event) {
		Connection con = null;
		PreparedStatement ps = null;
		ResultSet r = null;
		if (event == null || event.isEmpty()) return false;
		event = event.replaceAll("[^\\p{Print}]", "");
		
		try {
			con = Tools.getCon();
			ps = con.prepareStatement("SELECT id_bed FROM beds WHERE hl7=?");
			ps.setString(1, location);
			LOG.debug(Tools.stripObject(ps));
			r = ps.executeQuery();
			if (r.next()) {
				int idBed = r.getInt("id_bed");
				
				ps.close();
				ps = con.prepareStatement("SELECT id_event_type FROM event_types WHERE hl7=?");
				ps.setString(1, event);
				LOG.debug(Tools.stripObject(ps));
				r.close();
				r = ps.executeQuery();
				if (r.next()) {
					int idEventType = r.getInt("id_event_type");
					
					ps.close();
					ps = con.prepareStatement("SELECT SUM(tap_actions) AS tap_actions, SUM(msf_actions) AS msf_actions FROM " + 
							"(SELECT 0 AS tap_actions, COUNT(*) AS msf_actions FROM bed_msf_actions WHERE id_bed=? AND id_event_type=? " + 
							"UNION ALL " + 
							"SELECT COUNT(*) AS tap_actions, 0 AS msf_actions FROM bed_tap_actions WHERE id_bed=? AND id_event_type=?) x");
					ps.setInt(1, idBed);
					ps.setInt(2, idEventType);
					ps.setInt(3, idBed);
					ps.setInt(4, idEventType);
					r = ps.executeQuery();
					r.next();
					
					EventsDaemon events = EventsDaemon.getInstance();
					InterfacesDaemon ic = InterfacesDaemon.getInstance();
					EventType eventType = ic.getEventByHl7Event(event);
					if (!events.isActive(idEventType, idBed)) {
						events.eventReceived(EventSources.HL7, "HL7", eventType, ic.getBed(idBed));
					} else {
						LOG.trace("[{}:{}] Event is already active", location, event);
					}
					return true;

				} else {
					LOG.debug("[{}:{}] Event type not found", location, event);
					return false;
				}
			} else {
				LOG.debug("[{}:{}] Bed not found", location, event);
				return true;
			}
		} catch (SQLException | MetaException e) {
			LOG.error(Tools.stripObject(ps), e);
			return false;
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}	
	
	enum AdtEvents {
		A01("ADMISSION"),
		A02("TRANSFER"),
		A03("DISCHARGE"),
		A04("REGISTRATION"),
		A08("UPDATE"),
		A11("CANCEL_ADMISSION"),
		A12("CANCEL_TRANSFER"),
		A13("CANCEL_DISCHARGE"),
		A17("SWAP"),
		A41("MERGE");
		final String oper;
		AdtEvents(String oper) { this.oper = oper;}
	}

	class AdtParser {
		int hisId;
		int oldHisId;
		String patientName;
		String birthDate;
		String roomId;
		String roomName;
		String utf8Message;
		final Terser terser;
		final AdtEvents event;
		final boolean swap;
		public AdtParser(Terser terser, Message message, AdtEvents event, boolean swap) throws NumberFormatException, HL7Exception, UnsupportedEncodingException {
			this.terser = terser;
			this.event = event;
			this.swap = swap;
			switch (event) {
			case A01:
			case A08:
			case A02:
			case A12:
			case A13:
			case A17:
				String pv1Type = getPath("PV1-2");
				if (!"I".equals(pv1Type)) {
					LOG.info("Ignoring PV1 type: {}", pv1Type);
					return;
				}
				break;
			default:
				break;
			}
			if (event == AdtEvents.A41) {
				hisId = Integer.parseInt(getPath("/PATIENT/PID-3-1"));
				oldHisId = Integer.parseInt(getPath("/PATIENT/MRG-1-1"));
			} else {
				hisId = Integer.parseInt(getPath("PID-3-1"));
				patientName = getPatientName();
				birthDate = getPath("PID-7");
				roomId = getPath(Config.get("hl7.adt.roomId"));
				roomName = getPath(Config.get("hl7.adt.roomName"));
			}
			if (!swap) {
				if ("8859/1".equals(terser.get("MSH-20"))) {
					utf8Message = new String(message.toString().getBytes("ISO-8859-1"), "UTF-8");
				} else {
					utf8Message = message.toString();
				}
				
			}			
			LOG.info("HL7: {} HIS: {} HIS-OLD: {} PATIENT: {} BDATE: {} ROOM: {} ({})", message.getName(), hisId, oldHisId, patientName, birthDate, roomId, roomName);
		}		
		private String getPath(String path) throws HL7Exception {
			String newPath = path;
			if (swap) {
				newPath = path.substring(0, 3) + "2" + path.substring(3);
			}
			return terser.get(newPath);
		}
		private String getPatientName() throws HL7Exception {
			String familyName = getPath("PID-5-1");
			String givenName = getPath("PID-5-2");
			String middleName = getPath("PID-5-3");
			if (middleName != null) {
				return String.format("%s %s %s", givenName, middleName, familyName);
			} else {
				return String.format("%s %s", givenName, familyName);
			}
		}
	}
	
	@Override
	public Message processMessage(Message theMessage, Map<String, Object> theMetadata) throws ReceivingApplicationException, HL7Exception {
		try {
			
			try {				
				Terser terser = new Terser(theMessage);
				String messageCode = terser.get("MSH-9-1");
				String triggerEvent = terser.get("MSH-9-2");
				if (theMessage instanceof ORU_R01) {
					ORU_R01 oru = (ORU_R01) theMessage;
					String location = oru.getRESPONSE().getPATIENT().getVISIT().getPV1().getAssignedPatientLocation().getPointOfCare().toString();
					LOG.trace("Location: [{}]" , location);					
					for (ORU_R01_ORDER_OBSERVATION obs : oru.getRESPONSE().getORDER_OBSERVATIONAll()) {
						for (ORU_R01_OBSERVATION oruobs : obs.getOBSERVATIONAll()) {
							Varies v = oruobs.getOBX().getObx5_ObservationValue()[0];
							String event = v.getData().toString();
							LOG.info("OBX.5: [{}]" , event);						
							if (!processMessage(location, event)) {
								CE ce = oruobs.getOBX().getObx3_ObservationIdentifier();
								LOG.info("OBX.3: [{}]" , ce);
								processMessage(location, ce.getCe1_Identifier().toString());
							}
						}
					}
				} else if ("true".equals(Config.get("hl7.adt.enabled")) && "ADT".equals(messageCode)) {
					LOG.info("Message: {}-{}", messageCode, triggerEvent);
					AdtEvents eventType = AdtEvents.valueOf(triggerEvent);
					AdtParser parser = new AdtParser(terser, theMessage, eventType, false);
					if (parser.hisId != 0) {
						if (eventType == AdtEvents.A17) {
							AdtParser parser2 = new AdtParser(terser, theMessage, eventType, true);
							if (parser2.hisId != 0) {
								if (parser2.patientName == null || parser2.roomId == null) {
									LOG.warn("One or more required fields are null");
								} else if (parser.hisId == parser2.hisId) {
									LOG.warn("Can't swap same HIS ID");
								} else if (parser2.roomId.equals(parser.roomId)) {
									LOG.warn("Can't swap to same ROOM");
								} else {
									adtUpdate(eventType.oper, parser, parser2);
								}
							} else {
								LOG.warn("Could not parse message");
							}
						} else {
							adtUpdate(eventType.oper, parser, null);
						}
					} else {
						LOG.warn("Could not parse message");
					}
				} else {
					LOG.warn("Message not supported: {}-{}", messageCode, triggerEvent);
				}
				return theMessage.generateACK();
			} catch (HL7Exception e) {
				LOG.error(e.getMessage());				
				return theMessage.generateACK();
			}
		} catch (Exception e) {
			LOG.error("processMessage", e);
			return null;
		} 
	}

	private boolean adtUpdate(String oper, AdtParser parser, AdtParser parser2) {
		Connection con = null;
		CallableStatement cs = null;

		try {
//			`hl7AdtUpdate`(
//			hisId INT, 
//			patientName VARCHAR(64), 
//			birthDate VARCHAR(32), 
//			roomId VARCHAR(64), 
//			hisId2 INT, 
//			patientName2 VARCHAR(64), 
//			birthDate2 VARCHAR(32), 
//			roomId2 VARCHAR(64), 
//			oper VARCHAR(32), 
//			hl7Message TEXT, 
//			dateUpdated BIGINT, 
//			OUT warn VARCHAR(512), 
//			OUT result VARCHAR(512))
			con = Tools.getCon();
			cs = con.prepareCall("{CALL hl7AdtUpdate(?,?,?,?,?,?,?,?,?,?,?,?,?)}");
			int i = 1;
			cs.setInt(i++, parser.hisId);
			cs.setString(i++, parser.patientName);
			cs.setString(i++, parser.birthDate);
			cs.setString(i++, parser.roomId);		
			if (parser.event == AdtEvents.A41) {
				cs.setObject(i++, parser.oldHisId);
			} else {
				cs.setObject(i++, parser2 == null ? null : parser2.hisId);				
			}
			cs.setString(i++, parser2 == null ? null : parser2.patientName);
			cs.setString(i++, parser2 == null ? null : parser2.birthDate);
			cs.setString(i++, parser2 == null ? null : parser2.roomId);
			cs.setString(i++, oper);
			cs.setString(i++, parser.utf8Message);			
			cs.setLong(i++, System.currentTimeMillis());
			cs.registerOutParameter(i++, Types.VARCHAR);
			cs.registerOutParameter(i++, Types.VARCHAR);				
			LOG.debug(Tools.stripObject(cs));
			cs.execute();
			String warn = cs.getString(12);
			if (warn != null) LOG.warn(warn);
			String result = cs.getString(13);
			if (result != null) LOG.info(result);

			return true;
		} catch (Exception e) {
			LOG.error("adtUpdate", e);
		} finally {
			DbUtils.closeQuietly(con, cs, null);
		}
		return false;
	}
	
	@Override
	public boolean canProcess(Message theMessage) { 
		return true;
	}
		
	public void broadcastEvent(ModelData event) {
		if (!Boolean.parseBoolean(Config.get("hl7.forward.enabled"))) return;
		executor.submit(new MessageSender(event));
	}
	
/*
 * 		add("hl7.serverPort", Integer.class, "20000");
		add("hl7.forward.enabled", Boolean.class, "false");
		add("hl7.forward.serverName", String.class, "localhost");
		add("hl7.forward.serverPort", Integer.class, "20000");
		add("hl7.forward.useTls", Boolean.class, "false");
		add("hl7.forward.facility", String.class, "MultitoneServer");
		add("hl7.forward.ackTimeoutMs", Integer.class, "5000");
 */
	private class MessageSender implements Callable<Boolean> {
		private String host;
		private int port;
		private String facility;
		private boolean tls;
		private int timeoutMs;
		private String action;
		private String location;
		private String eventType;
		private int eventId;
		public MessageSender(ModelData event) {
			host = Config.get("hl7.forward.serverName");
			port = Integer.parseInt(Config.get("hl7.forward.serverPort"));
			facility = Config.get("hl7.forward.facility");
			tls = Boolean.parseBoolean(Config.get("hl7.forward.useTls"));
			timeoutMs = Integer.parseInt(Config.get("hl7.forward.ackTimeoutMs"));
			
			action = event.get("action");
			ModelData eventTypeModel = event.get("event_type");			
			eventType = eventTypeModel.get("event_type");
			ModelData locationModel = event.get("bed");
			location = Tools.getLocation(locationModel, "$w:$r:$b");
			eventId = (Integer) event.get("id_event");
		}
		@Override
		public Boolean call() throws Exception {
			return sendHl7Message(host, port, tls, facility, timeoutMs, action, location, eventType, eventId);
		}

		
	}
	
	private static boolean sendHl7Message(String host, int port, boolean tls, String facility, int timeoutMs, String action, String location, String eventType, int eventId) {
		HapiContext context = null;
		ca.uhn.hl7v2.app.Connection connection = null;
		try {
			context = new DefaultHapiContext();
			
			// Create a new ADT A08 message
	        ADT_A08 adt = new ADT_A08();
	        adt.initQuickstart("ADT", "A08", "P");
	        // field separator
	        adt.getMSH().getFieldSeparator().setValue(FLD_SEP);
	        // encoding chars
	        adt.getMSH().getEncodingCharacters().setValue(ENC_CHAR);
	        // sending app
	        adt.getMSH().getSendingApplication().getNamespaceID().setValue(APL_ENV);
	        // sending site
	        adt.getMSH().getSendingFacility().getNamespaceID().setValue(facility);
	        // message control ID
	        adt.getMSH().getMessageControlID().setValue(eventId + "");
	        // event date time
	        SimpleDateFormat HL7_DATE = new SimpleDateFormat("yyyyMMddhhmmss");
	        adt.getMSH().getDateTimeOfMessage().getTimeOfAnEvent().setValue(HL7_DATE.format(Calendar.getInstance().getTime()));
	                
	        // Set the necessary fields for the event
	        PID pid = adt.getPID();
	        pid.getPatientName(0).getFamilyName().setValue(eventType);
	        pid.getPatientName(0).getGivenName().setValue(action);
	        PV1 pv1 = adt.getPV1();
	        pv1.getAssignedPatientLocation().getBed().setValue(location);

	        // Create a parser and encode the message
	        Parser parser = new PipeParser();
	        String encodedMessage = parser.encode(adt);

	        // Print the generated HL7 message
	        LOG.info("TX: {}", encodedMessage);
	        
	        connection = context.newClient(host, port, tls);
	        Initiator initiator = connection.getInitiator();

	        initiator.setTimeout(timeoutMs, TimeUnit.MILLISECONDS);
	        Message response = initiator.sendAndReceive(adt);
	        String responseString = parser.encode(response);
	        LOG.info("RX: {}", responseString);	        
	        return true;
		} catch (Exception e) {
			LOG.error("sendHl7Message", e);
			return false;
		} finally {
			if (connection != null) try { connection.close(); } catch (Exception e) { }
			if (context != null) try { context.close(); } catch (Exception e) { }
		}
		
	}
	
	public static void main(String[] args) throws HL7Exception, LLPException, IOException {
		sendHl7Message("localhost", 10000, false, "TESTE", 1000, "STARTED", "ALA:QUARTO:LEITO", "CODIGO", new Random().nextInt());
	}
	
}
