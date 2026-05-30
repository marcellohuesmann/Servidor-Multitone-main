package com.sh.multitone.server;

import java.io.File;
import java.net.MalformedURLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import javax.servlet.ServletContextEvent;
import javax.servlet.ServletContextListener;
import javax.servlet.ServletRequestEvent;
import javax.servlet.ServletRequestListener;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import javax.servlet.http.HttpSessionAttributeListener;
import javax.servlet.http.HttpSessionBindingEvent;
import javax.servlet.http.HttpSessionEvent;
import javax.servlet.http.HttpSessionListener;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.joran.JoranConfigurator;
import ch.qos.logback.core.joran.spi.JoranException;
import ch.qos.logback.core.util.StatusPrinter;

import com.mycila.xmltool.XMLDoc;
import com.mycila.xmltool.XMLTag;
import com.sh.multitone.server.centrak.CentrakDaemon;
import com.sh.multitone.server.daemons.AlarmsDaemon;
import com.sh.multitone.server.daemons.EventReporterDaemon;
import com.sh.multitone.server.daemons.EventsDaemon;
import com.sh.multitone.server.daemons.HL7Daemon;
import com.sh.multitone.server.daemons.HandsetEventsDaemon;
import com.sh.multitone.server.daemons.InterfacesDaemon;
import com.sh.multitone.server.daemons.MarqueeDaemon;
import com.sh.multitone.server.daemons.SmartHospitalityDaemon;
import com.sh.multitone.server.daemons.TapDaemon;
import com.sh.multitone.server.daemons.TransportsDaemon;
import com.sh.multitone.server.daemons.YealinkDaemon;
import com.sh.multitone.server.freeswitch.FreeSwitchController;
import com.sh.multitone.server.interfaces.tasy.rdsl.TasyDaemon;
import com.sh.multitone.server.mobile.MobileHandsetSocket;
import com.sh.multitone.server.mobile.MobileTaskManager;
import com.sh.multitone.server.rauland.RtlsPushServer;
import com.sh.multitone.server.spectralink.manager.SpectralinkTaskManager;
import com.sh.multitone.server.surgery.SurgicalCenterDaemon;
import com.sh.multitone.server.util.Config;
import com.sh.multitone.server.util.Tools;
import com.sh.multitone.shared.Session;
import com.sh.multitone.shared.User;

public class SystemBootstrap implements ServletContextListener, ServletRequestListener, HttpSessionListener, HttpSessionAttributeListener {
	private static Logger LOG;
	
	public static String contextPath;
	public static Session settings;
	private static final List<HttpSession> sessions = new CopyOnWriteArrayList<HttpSession>();
	
	@Override
	public void contextDestroyed(ServletContextEvent arg0) {
		try {
			RtlsPushServer.shutdown();
			HL7Daemon.shutdown();
			TapDaemon.shutdown();
			InterfacesDaemon.shutdown();
			EventsDaemon.shutdown();
			TransportsDaemon.shutdown();
			HandsetEventsDaemon.shutdown();
			SpectralinkTaskManager.shutdown();
			MobileTaskManager.shutdown();
			MobileHandsetSocket.stopMonitoringThread();
			FreeSwitchController.shutdown();
			EventReporterDaemon.shutdown();
			AlarmsDaemon.shutdown();
			YealinkDaemon.shutdown();
			MarqueeDaemon.shutdown();
			SmartHospitalityDaemon.shutdown();
			SurgicalCenterDaemon.shutdown();
			CentrakDaemon.shutdown();
			TasyDaemon.shutdown();
			LOG.warn("Context destroyed");
		} catch (Exception e) {
			LOG.error("contextDestroyed", e);
		}
	}

	@Override
	public void contextInitialized(ServletContextEvent arg0) {
		contextPath = arg0.getServletContext().getRealPath("/WEB-INF/");
		contextPath = contextPath.replace('\\', '/');
		if (!contextPath.endsWith("/")) contextPath += "/";
		
		setLogPath();
		LoggerContext context = (LoggerContext) LoggerFactory.getILoggerFactory();	    
		try {
			JoranConfigurator configurator = new JoranConfigurator();
			configurator.setContext(context);
			// Call context.reset() to clear any previous configuration, e.g. default 
			// configuration. For multi-step configuration, omit calling context.reset().
			context.reset(); 
			configurator.doConfigure(contextPath + "logback.xml");
		} catch (JoranException je) {
			// StatusPrinter will handle this
		}
		StatusPrinter.printInCaseOfErrorsOrWarnings(context);
		
		LOG = LoggerFactory.getLogger(SystemBootstrap.class.getName());
		Config.create(contextPath);
		
		if (null != Config.get("dll.bootstrapper")) {
			try {
				Class.forName("com.sh.DLLBootstrapper");
			} catch (ClassNotFoundException e) {
				LOG.error("DLLBootstrapper failed", e.getMessage());
			}
		}
		
		try {
			cleanupSessionFiles(null);
			createSettings();
			EventReporterDaemon.createInstance();
			AlarmsDaemon.createInstance();
			if (settings.isFreeswitch()) FreeSwitchController.createInstance();
			if (settings.isYealink()) YealinkDaemon.createInstance();			
			if (settings.isSpectralink()) SpectralinkTaskManager.createInstance();
			if (settings.isMobile()) MobileTaskManager.createInstance();
			InterfacesDaemon.createInstance();
			if (settings.hasHandset()) TransportsDaemon.createInstance();
			if (settings.isSpectralink()) HandsetEventsDaemon.createInstance();
			EventsDaemon.createInstance();
			if (settings.isTapTransmitter()) TapDaemon.createInstance();
			if (settings.isHl7()) HL7Daemon.createInstance();
			if (settings.isRaulandRtls()) RtlsPushServer.createInstance();
			if (settings.isMarquee()) MarqueeDaemon.createInstance();
			if (settings.isSmartHospitality()) SmartHospitalityDaemon.createInstance();
			if (settings.isSurgicalCenter()) SurgicalCenterDaemon.createInstance();
			if (settings.isCentrak()) CentrakDaemon.createInstance();
			if (settings.isTasy()) TasyDaemon.createInstance();
		} catch (MalformedURLException e) {
			LOG.error("SystemBootstrap", e);
		}

		LOG.info("Context initialized");
	}
	
	private void setLogPath() {
		try {
			String xml = contextPath + "logback.xml";
			File fXmlFile = new File(xml);

			XMLTag doc = XMLDoc.from(fXmlFile, true);
			doc.gotoTag("//configuration/property[@name='LOG_PATH']")
			.setAttribute("value", contextPath.replace("\\", "\\\\") + "logs");
			Tools.saveXml(doc, fXmlFile);
		} catch (Exception e) {
			// LOG is null here
			e.printStackTrace();
		}
	}
	
	private void createSettings() {
		settings = new Session();		
		String interfaces = Config.get("interfaces");
		if (interfaces == null) {
			return;
		}
		// FIXME: ENUM!!!
		List<String> toEnable = Arrays.asList(interfaces.replace(" ", "").split(","));
		settings.setFreeswitch(toEnable.contains("FREESWITCH"));
		settings.setHl7(toEnable.contains("HL7"));
		settings.setMv(toEnable.contains("MV"));
		settings.setRaulandRtls(toEnable.contains("RAULAND_RTLS") && toEnable.contains("RFID"));
		settings.setRaulandTap(toEnable.contains("RAULAND_TAP"));
		settings.setRaulandMarquee(toEnable.contains("RAULAND_MARQUEE"));
		settings.setRaulandSip(toEnable.contains("RAULAND_SIP") && toEnable.contains("FREESWITCH"));
		settings.setRfid(toEnable.contains("RFID"));
		settings.setSpectralink(toEnable.contains("SPECTRALINK"));
		settings.setMobile(toEnable.contains("MOBILE"));
		settings.setTapTransmitter(toEnable.contains("TAP_TRANSMITTER"));
		settings.setYealink(toEnable.contains("YEALINK") && toEnable.contains("FREESWITCH"));
		settings.setMarquee(toEnable.contains("MARQUEE"));
		settings.setSmartHospitality(toEnable.contains("SMART_HOSPITALITY") && toEnable.contains("FREESWITCH"));
		settings.setSurgicalCenter(toEnable.contains("SURGICAL_CENTER") && (toEnable.contains("SPECTRALINK") || toEnable.contains("MOBILE")));
		settings.setCentrak(toEnable.contains("CENTRAK"));
		settings.setTasy(toEnable.contains("TASY"));
		
		if (settings.isSpectralink() && settings.isMobile()) settings.setMobile(false);
	}

	@Override
	public void sessionCreated(HttpSessionEvent sessionEvent) {
	}

	@Override
	public void sessionDestroyed(HttpSessionEvent sessionEvent) {
		Object o = sessionEvent.getSession().getAttribute("usr");
		if (o instanceof User) {
			User user = (User) o;
			LOG.info("SESSION DESTROYED: {}", user);
			sessions.remove(sessionEvent.getSession());
		}
		
		cleanupSessionFiles(sessionEvent.getSession().getId());
	}

	public static void cleanupSessionFiles(String id) {
		try {
			LOG.info("Cleaning up work folder: {}", id == null ? "all files" : "session [" + id + "]");
			File workFolder = new File(contextPath + "work");
			for(File file: workFolder.listFiles()) { 
			    if (!file.isDirectory())  {
			    	if (id == null || file.getName().contains(id)) {
			    		LOG.info("Deleting {}", file.getName());
			    		file.delete();
			    	}
			    }
			}
		} catch (Exception e) {
			LOG.error("cleanupSessionFiles", e);
		}
	}
	
	@Override
	public void requestInitialized(ServletRequestEvent req) {
		if (req.getServletRequest() instanceof HttpServletRequest) {
			HttpServletRequest httpReq = (HttpServletRequest) req.getServletRequest();
			if (httpReq.getSession() != null) {
				httpReq.getSession().setAttribute("remote_ip", httpReq.getRemoteAddr());
				httpReq.getSession().setAttribute("remote_port", httpReq.getRemotePort());
			}
		}
	}

	@Override
	public void requestDestroyed(ServletRequestEvent sre) {
	}

	@Override
	public void attributeAdded(HttpSessionBindingEvent hsbe) {
		if ("usr".equals(hsbe.getName())) {
			Object o = hsbe.getSession().getAttribute("usr");
			if (o instanceof User) {
				User user = (User) o;
				LOG.info("SESSION CREATED: {}", user);
				sessions.add(hsbe.getSession());
			}			
		}
	}

	@Override
	public void attributeRemoved(HttpSessionBindingEvent hsbe) {		
	}

	@Override
	public void attributeReplaced(HttpSessionBindingEvent hsbe) {		
	}
	
	public static List<User> getSessionUsers() {
		long now = System.currentTimeMillis();
		List<User> users = new ArrayList<User>();
		for (HttpSession session : sessions) {
			Object o = session.getAttribute("usr");
			if (o instanceof User) {
				User user = (User) o;
				user.setElapsed(now - user.getLoginTime());
				users.add(user);
			}
		}
		return users;
	}
}
