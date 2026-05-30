package com.sh.multitone.server;

import java.io.IOException;
import java.util.Enumeration;

import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.sh.multitone.server.daemons.YealinkDaemon;
import com.sh.multitone.shared.ConsoleInterface;

public class YealinkServlet extends HttpServlet {
	private static final long serialVersionUID = 1L;
	private static final Logger LOG = LoggerFactory.getLogger(YealinkServlet.class.getName());

	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
		ConsoleInterface console = null;
		try {
			if (!SystemBootstrap.settings.isYealink()) {
				LOG.trace("NEW REQUEST [{}]: {}", req.getRemoteAddr(), getRequestArguments(req));
				resp.sendError(HttpServletResponse.SC_FORBIDDEN);
				return;
			}

			LOG.debug("NEW REQUEST [{}]: {}", req.getRemoteAddr(), getRequestArguments(req));

			String action = req.getParameter("action");
			if (action == null) {
				resp.sendError(HttpServletResponse.SC_BAD_REQUEST);
				return;
			}

			String id = req.getParameter("id");
			if (id != null) {
				console = YealinkDaemon.getInstance().getConsole(Integer.parseInt(id));
			}
			if (console == null) {
				console = YealinkDaemon.getInstance().getConsole(req.getRemoteAddr());
			}

			if (console == null) {
				resp.sendError(HttpServletResponse.SC_BAD_REQUEST);
				return;
			}
			
			String xml = null;
			switch (action) {
			case "bootstrap":
				xml = YealinkDaemon.getInstance().getBootstrap(console);
				break;
			case "splash":
				xml = YealinkDaemon.getInstance().getSplash(console);
				break;
			case "setup":
				xml = YealinkDaemon.getInstance().getSetup(console);
				break;
			case "refresh":
				xml = YealinkDaemon.getInstance().getUpdate(console, null, true);
				break;				
			case "events":
				xml = console.getLastXmlEvents();
				console.setLastSentTime(System.currentTimeMillis());
				break;
			case "buttons":
				xml = console.getLastXmlButtons();
				console.setLastSentTime(System.currentTimeMillis());
				break;
			case "events_menu":
				xml = YealinkDaemon.getInstance().getEventsMenu(console, null);
				console.setLastSentTime(System.currentTimeMillis());
				break;
			}

			if (xml == null) {
				resp.sendError(HttpServletResponse.SC_BAD_REQUEST);
			} else {
				LOG.debug("SENDING [{}]: {}", req.getRemoteAddr(), xml);
				xml = "xml=" + xml;
				resp.setContentType("text/xml; charset=UTF-8");
				resp.setContentLength(xml.getBytes().length);
				resp.getOutputStream().write(xml.getBytes());
				console.incReceived(YealinkDaemon.getInstance().getStatDate());
			}			
		}
		catch (Exception e) {
			LOG.error("", e);
			resp.sendError(500);
			if (console != null) {
				console.incErrors(YealinkDaemon.getInstance().getStatDate());
			}
		}

	}

	private StringBuffer getRequestArguments(HttpServletRequest request) {
		StringBuffer sb = new StringBuffer();
		Enumeration<String> params = request.getParameterNames(); 
		while(params.hasMoreElements()){
			String paramName = params.nextElement();
			sb.append(String.format("[%s]=[%s]", paramName, request.getParameter(paramName)));
			if (params.hasMoreElements()) sb.append(",");
		}
		return sb;
	}
}
