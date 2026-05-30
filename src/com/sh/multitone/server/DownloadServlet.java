package com.sh.multitone.server;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;

import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.sh.multitone.shared.User;

@SuppressWarnings("serial")
public class DownloadServlet extends HttpServlet {
	private static final Logger LOG = LoggerFactory.getLogger(DownloadServlet.class.getName());
	
	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {		
		Object o = req.getSession().getAttribute("usr");
		User user = null;
		if (o instanceof User) {
			user = (User) o;
			LOG.info("File download from user: " + user);
		}
		else {
			LOG.error("Security breach attempted: " + req.getRemoteHost() + ":" + req.getRemotePort());
			resp.sendError(403);
			return;
		}
		
		try {
			String fname = req.getParameter("file");
			String title = req.getParameter("title");
			String path = SystemBootstrap.contextPath + "work/" + fname;
			sendDownloadRequest(path, title, resp);
		}
		catch (Exception e) {
			LOG.error("", e);
			resp.sendError(500);
		}
	}

	private void sendDownloadRequest(String path, String title, HttpServletResponse resp) throws IOException {
		File f = new File(path);
		if (!f.exists()) {
			resp.sendError(404);
			return;						
		}

		resp.setContentType(Files.probeContentType(f.toPath()));
		resp.setHeader("Content-Disposition", "attachment; filename=\"" + title + "\"");
		resp.setContentLength((int) f.length());
		FileInputStream is = new FileInputStream(f);
		int read=0;
		byte[] bytes = new byte[2048];
		OutputStream os = resp.getOutputStream();	 
		while((read = is.read(bytes))!= -1){
			os.write(bytes, 0, read);
		}
		os.flush();
		os.close();
		is.close();
	}

}
