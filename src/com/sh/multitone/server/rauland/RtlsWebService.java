package com.sh.multitone.server.rauland;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Enumeration;
import java.util.Locale;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.mycila.xmltool.XMLDoc;
import com.mycila.xmltool.XMLTag;
import com.sh.multitone.server.SystemBootstrap;
import com.sh.multitone.server.daemons.InterfacesDaemon;
import com.sh.multitone.server.util.Config;
import com.sh.multitone.server.util.DbUtils;
import com.sh.multitone.server.util.Tools;
import com.sh.multitone.shared.MetaException;

public class RtlsWebService extends HttpServlet {
	private static final Logger LOG = LoggerFactory.getLogger(RtlsWebService.class.getName());
	private static final long serialVersionUID = 1L;

	private enum RequestTypes {
		GETVERSION("Version"),
		GETBADGEIDS("BadgeIDListReq"),
		GETLOCATIONTYPES("LocTypesReq"),
		GETLOCATIONNAMES("LocNamesReq"),
		GETBADGEDITEMTYPES("BadgedItemTypesReq"),
		GETBADGEDITEMNAMES("BadgedItemNamesReq"),
		GETALLBADGEASSIGNMENTS("BadgeAssignReq"),
		GETBADGEASSIGNMENTCHANGES("BadgeAssignChangeReq"),
		GETBADGEASSIGNBYID("BadgeAssignIDReq"),
		GETALLBADGELOCATIONS("BadgeLocReq"),
		GETBADGELOCATIONCHANGES("BadgeLocChangeReq"),
		GETALLBADGEDATA("BadgeDataAllReq"),
		GETBADGEDATACHANGES("BadgeDataChangeReq"),
		GETBADGEDATABYID("BadgeDataIDReq"),
		LOGON("Logon");
		private String apiRequest;
		private RequestTypes(String apiRequest) {this.apiRequest = apiRequest;}
	}
	private static final String RAULAND_DATE_FORMAT = "EEE, dd MMM yyyy HH:mm:ss.SSS";
	private static final SimpleDateFormat fmt = new SimpleDateFormat(RAULAND_DATE_FORMAT, Locale.ENGLISH);
	private static long lastRequestTime = 0;
	private static int requestCount = 0;
	private static String lastRequest = "";
	private boolean useNameAsBadgeID;
	
	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		if (!SystemBootstrap.settings.isRaulandRtls()) {
			response.setStatus(HttpServletResponse.SC_FORBIDDEN);
			return;
		}
		
		if (LOG.isTraceEnabled()) {
			LOG.trace("URL:" + request.getRequestURL());
			@SuppressWarnings("rawtypes")
			Enumeration headerNames = request.getHeaderNames();
			while(headerNames.hasMoreElements()) {
			  String headerName = (String)headerNames.nextElement();
			  LOG.trace(headerName + ":" + request.getHeader(headerName));
			}		
		}

		useNameAsBadgeID = Boolean.parseBoolean(Config.get("rbi.useNameAsBadgeID"));
		
		String soapAction = request.getHeader("soapaction").replace("\"", "");
		soapAction = soapAction.substring(soapAction.lastIndexOf('/') + 1);

		XMLTag root = XMLDoc.from(request.getInputStream(), true);
		LOG.trace(root.toString());

		String req = root.getText("//" + soapAction + "/sRequest");
		LOG.info(soapAction + ": " + req);

		RequestTypes rt = RequestTypes.valueOf(soapAction.toUpperCase());

		String xmlResp = "";
		switch (rt) {
		case GETVERSION:							//MANDATORY
			xmlResp = getVersion();
			break;
		case GETBADGEIDS:							//MANDATORY
			xmlResp = getBadgeIdList();
			break;
		case GETLOCATIONTYPES:
			xmlResp = "<RespAck>OK</RespAck>"
					+ "<LocType>Patient Room</LocType>";
			break;
		case GETLOCATIONNAMES:						//MANDATORY
			xmlResp = getLocationNames();
			break;
		case GETBADGEDITEMTYPES:
			xmlResp = "<RespAck>OK</RespAck>"
					+ "<BType>Staff</BType>";
			break;
		case GETBADGEDITEMNAMES:
			xmlResp = getBadgedItemNames();
			break;
		case GETALLBADGELOCATIONS:					// MANDATORY
			xmlResp = getBadgeLocationChanges(null);
			break;
		case GETBADGELOCATIONCHANGES:				// MANDATORY
			xmlResp = getBadgeLocationChanges(req);
			break;
		case GETALLBADGEDATA:						// MANDATORY
		case GETBADGEDATACHANGES:					// MANDATORY
			xmlResp = getAllBadgeData(null);
			break;
		case GETBADGEDATABYID:						// MANDATORY
			xmlResp = getBadgeDataById(req);
			break;
		case LOGON:
			xmlResp = "<RespAck>OK</RespAck>";
			break;
		default:
			xmlResp = "<RespAck>Unsupported Request</RespAck>";
		}

		xmlResp = "<API><Resp>"
				+ "<ReqType>" + rt.apiRequest + "</ReqType>"
				+ xmlResp 
				+ "</Resp></API>";

		root.gotoRoot()
		.gotoTag("//" + soapAction)
		.renameTo(soapAction + "Response")		
		.deleteChilds()
		.addTag(soapAction + "Result")
		.addText(xmlResp);

		LOG.info("Response: " + xmlResp);
		
		String soapResponse = root.toString();
		soapResponse = soapResponse.replace("xmlns=\"\"", "xmlns=\"http://rauland.com/webservices\""); //WTF!
		LOG.trace(soapResponse);
		
		response.setContentType("text/xml");
		response.setCharacterEncoding("utf-8");
		response.setContentLength(soapResponse.length());
		response.getWriter().println(soapResponse);
		
		lastRequest = soapAction;
		lastRequestTime = System.currentTimeMillis();
		requestCount++;
	}

	private String getVersion() {
		String xml = "<RespAck>OK</RespAck>"
				+ "<ProtocolVersion>1.0</ProtocolVersion>"
				+ "<Brand>Multitone Locator Service</Brand>"
				+ "<AppVersion>1.0</AppVersion>"
				+ "<Time>" + getTime(new Date()) + "</Time>";

		return xml;				
	}

	private String getBadgeIdList() throws ServletException {		
		Connection con = null;
		try {
			con = Tools.getCon();
		} catch (MetaException e) {
			throw new ServletException(e.getMessage());
		}
		Statement s = null;
		ResultSet r = null;
		String q = "";

		try {
			if (useNameAsBadgeID)
				q = "SELECT staff_member FROM staff_members WHERE card IS NOT NULL";
			else
				q = "SELECT card FROM staff_members WHERE card IS NOT NULL";
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			String xml = "<RespAck>OK</RespAck>";
			xml += "<BID>" + Config.get("rbi.heartBeatBadge") + "</BID>";
				
			while (r.next())
				if (useNameAsBadgeID)
					xml += "<BID>" + r.getString("staff_member") + "</BID>";
				else
					xml += "<BID>" + r.getLong("card") + "</BID>";
			return xml;
		} catch(SQLException e) {
			LOG.error(q ,e);
			throw new ServletException(e.getMessage());		
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}		
	}

	private String getLocationNames() throws ServletException {		
		Connection con = null;
		try {
			con = Tools.getCon();
		} catch (MetaException e) {
			throw new ServletException(e.getMessage());
		}
		Statement s = null;
		ResultSet r = null;
		String q = "";

		try {
			q = "SELECT alias FROM readers";
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			String xml = "<RespAck>OK</RespAck>";
			while (r.next()) {
				for (String l : r.getString("alias").split(","))
					xml += "<Loc>"
							+ "<LocName>" + l + "</LocName>"
							+ "</Loc>";
			}
			return xml;
		} catch(SQLException e) {
			LOG.error(q ,e);
			throw new ServletException(e.getMessage());		
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}		
	}

	private String getBadgedItemNames() throws ServletException {		
		Connection con = null;
		try {
			con = Tools.getCon();
		} catch (MetaException e) {
			throw new ServletException(e.getMessage());
		}
		Statement s = null;
		ResultSet r = null;
		String q = "";

		try {
			q = "SELECT * FROM staff_members WHERE card IS NOT NULL";
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			String xml = "<RespAck>OK</RespAck>";
			while (r.next())
				xml += "<Staff>"
						+ "<StaffID>" + r.getInt("id_staff_member") + "</StaffID>"
						+ "<BType>Staff</BType>"
						+ "<LName>Last</LName>"
						+ "<FName>" + r.getString("staff_member") + "</FName>"
						+ "</Staff>";
			xml += "<Staff>"
					+ "<StaffID>0</StaffID>"
					+ "<BType>Staff</BType>"
					+ "<LName>Last</LName>"
					+ "<FName>Heartbeat</FName>"
					+ "</Staff>";			
			return xml;
		} catch(SQLException e) {
			LOG.error(q ,e);
			throw new ServletException(e.getMessage());		
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}		
	}

	private String getBadgeLocationChanges(String requestData) throws ServletException {
		if (requestData == null)
			return InterfacesDaemon.getInstance().getCardPresenceXml(0, null);
		else {
			XMLTag root = XMLDoc.from(requestData);
			String date = root.getText("//AfterTime");
			long time;
			try {
				SimpleDateFormat fmt = new SimpleDateFormat(RAULAND_DATE_FORMAT, Locale.ENGLISH);
				time = fmt.parse(date.replaceAll(" GMT", "")).getTime();				
			} catch (ParseException e) {
				LOG.error(e.toString());
				throw new ServletException(e.getMessage());
			}
			return "<RespAck>OK</RespAck>"
					+ InterfacesDaemon.getInstance().getCardPresenceXml(0, time);
		}					
	}

	private String getAllBadgeData(Long card) throws ServletException {		
		Connection con = null;
		try {
			con = Tools.getCon();
		} catch (MetaException e) {
			LOG.error("DB connection error");
			throw new ServletException(e.getMessage());
		}
		Statement s = null;
		ResultSet r = null;
		String q = "";

		try {
			String where = "";
			if (card != null) {
				where = " WHERE card=" + card;
			} else {
				where = " WHERE card IS NOT NULL";
			}
			q = "SELECT * FROM staff_members" + where;
			LOG.debug(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			String xml = "";
			while (r.next()) {				
				String bdata = InterfacesDaemon.getInstance().getCardPresenceXml(r.getInt("id_staff_member"), null);
				if (bdata.isEmpty())
					bdata = "<BData>"
							+ "<BID>" + (useNameAsBadgeID ? r.getString("staff_member") : r.getLong("card")) + "</BID>"
							+ "<BType>Staff</BType>"
							+ InterfacesDaemon.getInstance().getCardPresenceXml(r.getInt("id_staff_member"), null)
							+ "<Staff>"
							+ "<StaffID>" + r.getInt("id_staff_member") + "</StaffID>"
							+ "<BType>Staff</BType>"
							+ "<LName>Last</LName>"
							+ "<FName>" + r.getString("staff_member") + "</FName>"
							+ "</Staff>"
							+ "</BData>";
				xml += bdata;
			}
			xml += "<BData>"
					+ "<BID>" + Config.get("rbi.heartBeatBadge") + "</BID>"
					+ "<BType>Staff</BType>"
					+ "<Staff>"
					+ "<StaffID>0</StaffID>"
					+ "<BType>Staff</BType>"
					+ "<LName>Last</LName>"
					+ "<FName>Heartbeat</FName>"
					+ "</Staff>"
					+ "</BData>";
			if (card == null) {
				RtlsPushServer.getInstance().send(xml);
				return "<RespAck>OK</RespAck>"
				+ "<Time>" + RtlsWebService.getTime(new Date()) + "</Time>";

			} else {
				if (xml.isEmpty())
					return "<RespAck>Invalid Badge</RespAck>";

				return "<RespAck>OK</RespAck>"
						+ xml;
			}
		} catch(SQLException e) {
			LOG.error(q ,e);
			throw new ServletException(e.getMessage());		
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}		
	}
	
	private String getBadgeDataById(String requestData) throws ServletException {
		XMLTag root = XMLDoc.from(requestData);
		String badge = root.getText("//BID");
		long card;
		try {
			card = Long.parseLong(badge);
			return getAllBadgeData(card);
		} catch (NumberFormatException e) {
			LOG.error(e.toString());
			return "<RespAck>Invalid Badge</RespAck>";
		}
	};
	
	public static String getBody(HttpServletRequest request) throws IOException {

		String body = null;
		StringBuilder stringBuilder = new StringBuilder();
		BufferedReader bufferedReader = null;

		try {
			InputStream inputStream = request.getInputStream();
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

	public synchronized static String getTime(Date date) {
		return fmt.format(date) + " GMT";
	}
	
	public static String getLastRequest() {
		return lastRequest;
	}
	
	public static long getLastRequestTime() {
		return lastRequestTime;
	}
	
	public static int getRequestCount() {
		return requestCount;
	}
	
	public static void main(String args[]) throws ParseException {
		String temp = "";
		String hex = "DE3B4537";
		System.out.println(hex);
		for (int i = 0; i < hex.length() - 1; i += 2) {
			String swap = hex.substring(i+1,i+2) + hex.substring(i,i+1);
			temp += swap;
		}
		hex = temp;
		System.out.println(hex);
	}
}
