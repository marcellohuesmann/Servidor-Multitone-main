package com.sh.multitone.server;

import gwtupload.server.UploadAction;
import gwtupload.server.exceptions.UploadActionException;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.List;

import javax.imageio.ImageIO;
import javax.servlet.http.HttpServletRequest;

import org.apache.commons.fileupload.FileItem;
import org.apache.commons.io.FilenameUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.sh.multitone.shared.User;

@SuppressWarnings("serial")
public class UploadServlet extends UploadAction {
	private static final Logger LOG = LoggerFactory.getLogger(UploadServlet.class.getName());
	
	@Override
	public String executeAction(HttpServletRequest request, List<FileItem> sessionFiles) throws UploadActionException {

		Object o = getThreadLocalRequest().getSession().getAttribute("usr");
		User user = null;
		if (o instanceof User) {
			user = (User) o;
			LOG.info("File upload from user: " + user);
		}
		else {
			LOG.error("Security breach attempted: " + request.getRemoteHost() + ":" + request.getRemotePort());
			throw new UploadActionException("security/Access is denied");
		}

		LOG.info("Upload filename:" + sessionFiles.get(0).getName());

		try {
			FileItem fi = sessionFiles.get(0);				
			String req = request.getParameter("type");
			if (req.equals("logo")) {
				File file = testImageFile(fi);
				sessionFiles.get(0).write(file);
				return file.getName();
			} else if (req.equals("import_handsets") || req.equals("import_staff")  || req.equals("import_badges")) {
				String fmt = testImportFile(fi);
				String filePath = SystemBootstrap.contextPath + "work/";
				(new File(filePath)).mkdirs();
				String fileName = filePath + getThreadLocalRequest().getSession().getId();
				File file = new File(fileName);
				sessionFiles.get(0).write(file);
				return fmt;
			} else
				throw new UploadActionException("Parâmetros incorretos");
		}
		catch (Exception e) {
			LOG.error("", e);
			throw new UploadActionException(e.getMessage());
		} finally {
			/// Remove files from session because we have a copy of them
			removeSessionFileItems(request);
		}
	}

	private String testImportFile(FileItem fi) throws UploadActionException {
		if (testImportFile(fi, ",")) {
			getServletContext().setAttribute("delimiter", ",");
			return "csv";
		}
		
		if (testImportFile(fi, "\\t")) {			
			getServletContext().setAttribute("delimiter", "\\t");
			return "tsv";
		}
				
		throw new UploadActionException("Não foi possível determinar o formato do arquivo");
	}
	
	private boolean testImportFile(FileItem fi, String delimiter) {
		int lines = 0;
		int previousCount = 0;
		if (delimiter.equals(","))
			delimiter = ",(?=([^\"]*\"[^\"]*\")*[^\"]*$)";
		BufferedReader reader = null;
		try {
			reader = new BufferedReader(new InputStreamReader(fi.getInputStream(), "UTF-8"));
			while (lines < 100) {
				String line = reader.readLine();
				if (line == null)
					break;
				if (line.trim().isEmpty())
					continue;
				String[] fields = line.split(delimiter, -1);
				if (previousCount == 0)
					previousCount = fields.length;
				else if (previousCount != fields.length)
					return false;
				lines++;				
			}
			if (lines > 0 && previousCount >= 2)
				return true;
		} catch (IOException e) {
			LOG.error("", e);
		} finally {
			try {reader.close();} catch (IOException e) {}
		}		

		return false;
	}
	
	private File testImageFile(FileItem fi) {
		try {
			InputStream input = fi.getInputStream();
	        if (null == ImageIO.read(input))
	        	throw new UploadActionException("O arquivo não é uma imagem válida");
		} catch (IOException e) {
			LOG.error("", e);
			throw new UploadActionException("O arquivo não é uma imagem válida");		
		}
		
		String filePath = getServletContext().getRealPath("/") + "/logo/";
		(new File(filePath)).mkdirs();

		String ext = FilenameUtils.getExtension(fi.getName());
		String base = FilenameUtils.getBaseName(fi.getName());
		
		int c = 0;
		File file = new File(filePath + base + "." + ext);
		while ( file.exists() ) {
			file = new File(filePath + base + "_" + ++c + "." + ext);
		}
		
		return file;
		
	}
}
