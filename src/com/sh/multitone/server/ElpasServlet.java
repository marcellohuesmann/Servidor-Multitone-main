package com.sh.multitone.server;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;

import javax.servlet.ServletInputStream;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.mycila.xmltool.XMLDoc;
import com.mycila.xmltool.XMLTag;
import com.sh.multitone.server.daemons.EventsDaemon;
import com.sh.multitone.server.daemons.InterfacesDaemon;
import com.sh.multitone.shared.Bed;
import com.sh.multitone.shared.EventType;
import com.sh.multitone.shared.EventType.EventSources;

@SuppressWarnings("serial")
public class ElpasServlet extends HttpServlet {
	private static final Logger LOG = LoggerFactory.getLogger(ElpasServlet.class.getName());
	
	/*
	<?xml version = "1.0" encoding = "UTF-8"?>
	<alert xmlns="urn:oasis:names:tc:emergency:cap:1.2">
	<identifier>12881</identifier>
	<sent>2022-07-22T11:49:01-03:00</sent>
	<addresses></addresses>
	<info>
	<multitoneEventId>99</multitoneEventId>
	<reader>RF 2º Corredor Direita</reader>
	<description>TAG RN não localizada na unidade. Ultima Localização:RF 2º Corredor Direita.</description>
	</info>
	</alert>
	*/

	@Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
		String body = getBody(request); 
		LOG.debug(body);
		XMLTag doc = XMLDoc.from(body);
		int eventId = Integer.parseInt(doc.getText("//multitoneEventId"));		
		String location = doc.getText("//reader");
		String remarks = doc.getText("//description");
		
		if (location.isEmpty()) location = "Nenhuma";
		
		EventType eventType = InterfacesDaemon.getInstance().getEventById(eventId);
		
		if (eventType == null) {
			LOG.error("Could not find event ID: [{}]", eventId);
			return;
		}
		
		Bed bed = InterfacesDaemon.getInstance().getBedByLabel(location);
		if (bed == null) {
			LOG.error("Could not find location: [{}]", location);
			return;
		}
		
		EventsDaemon.getInstance().eventReceived(EventSources.API, "Elpas", eventType, bed, remarks);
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

}
