package com.sh.multitone.server.interfaces.mv;

import java.io.ByteArrayOutputStream;
import java.util.Set;

import javax.xml.namespace.QName;
import javax.xml.soap.SOAPMessage;
import javax.xml.ws.handler.MessageContext;
import javax.xml.ws.handler.soap.SOAPHandler;
import javax.xml.ws.handler.soap.SOAPMessageContext;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MessageHandler implements SOAPHandler<SOAPMessageContext>{
	static final Logger LOG = LoggerFactory.getLogger(MessageHandler.class.getName());

	@Override
	public boolean handleMessage(SOAPMessageContext context) {
		try{
			Boolean isRequest = (Boolean) context.get(MessageContext.MESSAGE_OUTBOUND_PROPERTY);
			SOAPMessage soapMsg = context.getMessage();
			ByteArrayOutputStream os = new ByteArrayOutputStream();
			soapMsg.writeTo(os);
			LOG.trace("handleMessage(isRequest={}): {}", isRequest, os.toString());
		}catch(Exception e){
			LOG.error("handleMessage", e);
		}
		//continue other handler chain
		return true;
	}

	@Override
	public boolean handleFault(SOAPMessageContext context) {
		return true;
	}

	@Override
	public void close(MessageContext context) {
	}

	@Override
	public Set<QName> getHeaders() {
		return null;
	}
}