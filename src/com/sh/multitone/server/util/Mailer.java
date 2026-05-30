package com.sh.multitone.server.util;

import java.util.Properties;

import javax.mail.Message;
import javax.mail.MessagingException;
import javax.mail.PasswordAuthentication;
import javax.mail.Session;
import javax.mail.Transport;
import javax.mail.internet.AddressException;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeMessage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.sh.multitone.shared.MailSettings;

public class Mailer {
	private static final Logger LOG = LoggerFactory.getLogger(Mailer.class.getName());

	private static class Authenticator extends javax.mail.Authenticator {
		private PasswordAuthentication authentication;
		public Authenticator(String username, String password) { authentication = new PasswordAuthentication(username, password); }
		@Override
		protected PasswordAuthentication getPasswordAuthentication() { return authentication; }
	}

	public static void send(MailSettings settings, String to, String cc, String bcc, String subject, String content) throws AddressException, MessagingException {
		// Get system properties
		Properties properties = System.getProperties();

		// Setup mail server
		properties.put("mail.debug", LOG.isTraceEnabled() ? "true" : "false");
		properties.setProperty("mail.smtp.host", settings.getServer());
		properties.setProperty("mail.smtp.port", settings.getPort() + "");
		properties.setProperty("mail.smtp.auth", "true");
		properties.setProperty("mail.mime.charset", "ISO-8859-1"); 

		properties.setProperty("mail.smtp.starttls.enable", "false");
		properties.setProperty("mail.smtp.ssl.enable", "false");
		switch (settings.getSecurity()) {
		case STARTTLS:
			properties.setProperty("mail.smtp.starttls.enable","true");
			break;
		case TLS_SSL:
			properties.setProperty("mail.smtp.ssl.enable","true");
			break;
		case NENHUMA:
		default:
			break;		
		}

		Authenticator authenticator = new Authenticator(settings.getUser(), settings.getPassword());
		properties.setProperty("mail.smtp.submitter", authenticator.getPasswordAuthentication().getUserName());

		// Get the Session object with authentication.
		Session session = Session.getInstance(properties, authenticator);
		// Create a default MimeMessage object.
		Message message = new MimeMessage(session);
		// Set From: header field of the header.
		message.setFrom(new InternetAddress(settings.getFrom()));

		// Set To: header field of the header.
		message.addRecipients(Message.RecipientType.TO, InternetAddress.parse(to));
		if (cc != null) message.addRecipients(Message.RecipientType.CC, InternetAddress.parse(cc));
		if (bcc != null) message.addRecipients(Message.RecipientType.BCC, InternetAddress.parse(bcc));

		// Set Subject: header field
		if (subject != null) message.setSubject(subject);

		// Charset headers
		message.setHeader("content-type","text/html; charset=ISO-8859-1");
		message.setHeader("content-transfer-encoding", "quoted-printable");
		
		// Now set the actual message
		message.setContent(content, "text/html; charset=ISO-8859-1");
		
		// Send message			
		Transport.send(message);
	}	
}
