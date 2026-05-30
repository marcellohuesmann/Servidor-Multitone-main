package com.sh.multitone.server.util;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.text.Normalizer;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.naming.InitialContext;
import javax.sql.DataSource;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import javax.xml.ws.BindingProvider;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.w3c.dom.Node;

import com.extjs.gxt.ui.client.data.ModelData;
import com.mycila.xmltool.XMLDoc;
import com.mycila.xmltool.XMLTag;
import com.sh.multitone.server.daemons.HandsetEventsDaemon.HandsetEvent;
import com.sh.multitone.server.spectralink.Spectralink;
import com.sh.multitone.server.spectralink.manager.Rfp;
import com.sh.multitone.shared.MetaException;
import com.sh.multitone.shared.User;
import com.sh.multitone.shared.User.UserRights;

public class Tools {
	private static final Logger LOG = LoggerFactory.getLogger(Tools.class.getName());

	public static void logCredentials(User user, String method, boolean frequent, UserRights[] rights) {
		if (frequent) {
			if (LOG.isTraceEnabled()) {
				LOG.trace("*******************************************************");
				LOG.trace("Date: " + (new SimpleDateFormat("dd-MM-yyyy HH:mm:ss")).format(new Date()));
				LOG.trace("Method: " + method);
				LOG.trace("Required: " + Arrays.asList(rights).toString());
				LOG.trace("User: " + user);
				LOG.trace("*******************************************************");
			}
		} else {
			if (LOG.isDebugEnabled()) {
				LOG.debug("*******************************************************");
				LOG.debug("Date: " + (new SimpleDateFormat("dd-MM-yyyy HH:mm:ss")).format(new Date()));
				LOG.debug("Method: " + method);
				LOG.debug("Required: " + Arrays.asList(rights).toString());
				LOG.debug("User: " + user);
				LOG.debug("*******************************************************");
			}
		}
	}

	private static Map<String, DataSource> dsMap = new HashMap<String, DataSource>();
	
	public static Connection getCon(String dsname) throws MetaException {
		Connection con = null;
		try {
			DataSource ds = dsMap.get(dsname);
			if (ds == null) {
				InitialContext ctx = new InitialContext();
				ds = (DataSource) ctx.lookup("java:comp/env/jdbc/" + dsname);
				dsMap.put(dsname, ds);
			}		
			con = ds.getConnection();
			if (con != null) con.setAutoCommit(true);
			return con;
		} catch (Exception e) {
			LOG.error("", e);
			throw new MetaException(e.getMessage());
		}
	}
	public static Connection getCon() throws MetaException {
		return getCon("multitone");		
	}
	
	public static Connection getStaticCon() throws MetaException {	
		Connection conn     = null;  
		String url          = "jdbc:mysql://" + Config.get("database.host") + ":" + Config.get("database.port") + "/";
		String args 		= "?noAccessToProcedureBodies=true&useSSL=false";
		String db           = Config.get("database.name");
		String driver       = "com.mysql.jdbc.Driver";  
		String user         = Config.get("database.user");  
		String pass         = Config.get("database.password"); 

		try {  
			Class.forName(driver).newInstance();
		} catch (InstantiationException | IllegalAccessException | ClassNotFoundException e) {  
			LOG.error("", e);  
			throw new MetaException("fatal/" + e.getClass().getSimpleName());
		} 
		
		try {  
			conn = DriverManager.getConnection(url+db+args, user, pass);  
		} catch (SQLException e) {  
			LOG.error("", e);    
			throw new MetaException("fatal/SQLException");
		}  

		return conn;			
	}

	public static Connection getStaticCon(String host, int port, String dbname, String dbuser, String dbpwd) throws MetaException {	
		Connection conn     = null;  
		String url          = "jdbc:mysql://" + host + ":" + port + "/";
		String args 		= "?noAccessToProcedureBodies=true&useSSL=false";
		String db           = dbname;
		String driver       = "com.mysql.jdbc.Driver";  
		String user         = dbuser;
		String pass         = dbpwd; 

		try {  
			Class.forName(driver).newInstance();
		} catch (InstantiationException | IllegalAccessException | ClassNotFoundException e) {  
			LOG.error("", e);  
			throw new MetaException("fatal/" + e.getClass().getSimpleName());
		} 
		
		try {  
			conn = DriverManager.getConnection(url+db+args, user, pass);  
		} catch (SQLException e) {  
			LOG.error("", e);    
			throw new MetaException("fatal/SQLException");
		}  

		return conn;			
	}

	public static Connection getStaticMvCon() throws MetaException {	
		Connection conn     = null;  
		String url          = "jdbc:oracle:thin:@" + Config.get("mv.dbserver") + "/";
		String args 		= "";
		String db           = Config.get("mv.dbname");
		String driver       = "oracle.jdbc.driver.OracleDriver";  
		String user         = Config.get("mv.dbuser");  
		String pass         = Config.get("mv.dbpwd"); 

		try {  
			Class.forName(driver).newInstance();
		} catch (InstantiationException | IllegalAccessException | ClassNotFoundException e) {  
			LOG.error("", e);  
			throw new MetaException("fatal/" + e.getClass().getSimpleName());
		} 
		
		try {  
			conn = DriverManager.getConnection(url+db+args, user, pass);  
		} catch (SQLException e) {  
			LOG.error("", e);    
			throw new MetaException("fatal/SQLException");
		}  

		return conn;			
	}

	public static Connection getMvCon() throws MetaException {
		return getCon("mv");
	}

	public static Connection getConnection() {
		try {
			Connection con = getCon("multitone");
			return con;
		} catch (Exception e) {
			LOG.error("", e);
		}
		
		return null;
	}
	
	public static String formatElapsedTime(long milliseconds) {
		String fmt = String.format("%%0%dd", 2);
		long t = milliseconds / 1000;
		
		long d = t/86400;
		long h = (t%86400)/3600;
		long m = (t%3600)/60;
		long s = (t%60);
		
		return (d > 0 ? d + "d " : "") + (h>0 ? h + ":" : "") + String.format(fmt,m) + ":" + String.format(fmt,s);		
	}
	
	public static String formatElapsedTime2(long milliseconds) {
		String fmt = String.format("%%0%dd", 2);
		long t = milliseconds / 1000;
		
		long d = t/86400;
		long h = (t%86400)/3600;
		long m = (t%3600)/60;
		long s = (t%60);
		
		if (d > 0) {
			return d +"d";
		} else if (h > 0) {
			return h + "h";
		} else if (m > 0) {
			return m + "m";
		} else if (s > 0) {
			return s + "s";
		}
		
		return (d > 0 ? d + "d " : "") + (h>0 ? h + ":" : "") + String.format(fmt,m) + ":" + String.format(fmt,s);		
	}

	public static synchronized void saveXml(XMLTag doc, File fXmlFile) throws MetaException {
		PrintWriter out = null;
		try {
			LOG.info("Saving {}", fXmlFile.toString());
			out = new PrintWriter(fXmlFile);				
			out.print(doc.gotoRoot().toString().replaceAll("(?m)^\\s+$", ""));
		} catch (FileNotFoundException e) {
			LOG.error("", e);
			throw new MetaException(e.getMessage());
		} finally {
			try {out.close();} catch (Exception e) {}
		}		
	}
	
	public static String stripObject(Object o) {
		if (o == null) return "NULL";
		String s = o.toString();
		int pos = s.indexOf(':');
		if (pos > -1) return s.substring(pos+1).trim();
		return s;
	}

	public static String formatXml(String xml) {
		XMLTag doc = XMLDoc.from(xml);
		return formatXml(doc.toDocument(), "ISO-8859-1");
	}
	
	public static String formatXml(Node doc, String encoding) {
		try {
			TransformerFactory tf = TransformerFactory.newInstance();
			Transformer transformer = tf.newTransformer();
			transformer.setOutputProperty("{http://xml.apache.org/xslt}indent-amount", "2");
			transformer.setOutputProperty(OutputKeys.INDENT, "yes");
			if (encoding != null) {
				transformer.setOutputProperty(OutputKeys.ENCODING, encoding);
			}
			StringWriter writer = new StringWriter();
			transformer.transform(new DOMSource(doc), new StreamResult(writer));
			String output = writer.getBuffer().toString();
			return output;
		} catch (Exception e) {
			LOG.error("formatXml", e);
			return null;
		}
	}
	
	public static String getTransportLocation(int n, ModelData b, String format) {
		format = format.replace("$u" + n, b.get("building"));
		format = format.replace("$w" + n, b.get("wing"));
		format = format.replace("$rb" + n, b.get("room") + ((int) b.get("beds") == 1 ? "" : ":" + b.get("bed")));
		format = format.replace("$r" + n, b.get("room"));
		format = format.replace("$b" + n, b.get("bed"));
		return format;
	}
	
	public static String getLocation(ModelData bed, String format) {
		format = format.replace("$u", bed.get("building"));
		format = format.replace("$w", bed.get("wing"));
		format = format.replace("$rb", bed.get("room") + ((int) bed.get("beds") == 1 ? "" : ":" + bed.get("bed")));
		format = format.replace("$r", bed.get("room"));
		format = format.replace("$b", bed.get("bed"));
		return format;
	}
	
	public static String getLocationEvent(ModelData bed, ModelData event, String format) {
		format = getLocation(bed, format);
		format = format.replace("$e", event.get("event_type"));
		return format;
	}

	public static String getDefaultLocation(ModelData b) {
		String format = Config.get("location.default");
		return getLocation(b, format);		
	}
	
	public static void configureRequestContext(BindingProvider port, String url) {
		int REQUEST_TIMEOUT = 5000;
		int CONNECT_TIMEOUT = 5000;
		
		Map<String, Object> env = port.getRequestContext();
		env.put(BindingProvider.ENDPOINT_ADDRESS_PROPERTY, url);
        env.put("com.sun.xml.ws.connect.timeout", CONNECT_TIMEOUT);
        env.put("com.sun.xml.internal.ws.connect.timeout", CONNECT_TIMEOUT);
        env.put("javax.xml.ws.client.connectionTimeout", CONNECT_TIMEOUT);        
        env.put("com.sun.xml.ws.request.timeout", REQUEST_TIMEOUT);
        env.put("com.sun.xml.internal.ws.request.timeout", REQUEST_TIMEOUT);
        env.put("javax.xml.ws.client.receiveTimeout", REQUEST_TIMEOUT);        
    }

	public static String removeDiacritics(String value) {
		if (value == null) return null;
		value = Normalizer.normalize(value, Normalizer.Form.NFD);		
		value = value.replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
		return value;		
	}

	public static String getFormattedHandsetAlarmText(String format, HandsetEvent e, String text) {
		String fmt = format;
		fmt = fmt.replace("$a", e.getHandset().getAddress());
		fmt = fmt.replace("$m", e.getHandset().getStaffMember() == null ? "?" : e.getHandset().getStaffMember().getStaff());		
		fmt = fmt.replace("$t", text);
		for (int i = 0; i < Spectralink.RFP_MAX; i++) {
			Rfp rfp = e.getRfp(i);
			String baseStation = rfp.getRpnLabel();
			fmt = fmt.replace("$" + i + "a", baseStation == null ? "" : baseStation);
			fmt = fmt.replace("$" + i + "s", baseStation == null ? "" : rfp.getFormatedRssi());
		}
		fmt = fmt.replace("$l", Tools.getBaseStationList(e));
		return fmt;		
	}
	
	public static String getBaseStationList(HandsetEvent e) {
		List<String> list = new ArrayList<String>();
		for (int i = 0; i < Spectralink.RFP_MAX; i++) {
			Rfp rfp = e.getRfp(i);
			String baseStation = rfp.getRpnLabel(); 
			if ( baseStation == null) continue;
			list.add(baseStation + " " + rfp.getFormatedRssi());
		}
		return list.toString().replaceAll("\\[|\\]", "");
	}
		
}
