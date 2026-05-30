package com.sh.multitone.client.interfaces;

import java.util.Arrays;
import java.util.List;

import com.extjs.gxt.ui.client.event.SelectionChangedEvent;
import com.extjs.gxt.ui.client.event.SelectionChangedListener;
import com.extjs.gxt.ui.client.widget.form.FieldSet;
import com.extjs.gxt.ui.client.widget.form.NumberField;
import com.extjs.gxt.ui.client.widget.form.SimpleComboBox;
import com.extjs.gxt.ui.client.widget.form.SimpleComboValue;
import com.extjs.gxt.ui.client.widget.form.TextField;
import com.extjs.gxt.ui.client.widget.layout.FormData;
import com.extjs.gxt.ui.client.widget.layout.FormLayout;
import com.google.gwt.core.shared.GWT;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.InterfaceBase;

public class TransportFieldset extends FieldSet {
	private SimpleComboBox<String> cboTransport;
	private SimpleComboBox<String> cboPort;
	private SimpleComboBox<Integer> cboBaud;
	private SimpleComboBox<Integer> cboDataBits;
	private SimpleComboBox<String> cboParity;
	private SimpleComboBox<String> cboStopBits;
	private TextField<String> txtServer;
	private NumberField txtPort;
	private NumberField txtTimeout;
	
	private final static String[] parities = { "NONE", "ODD", "EVEN", "MARK", "SPACE" };
	private final static String[] stopBits = { "1", "2", "1.5" };
	
	public TransportFieldset(InterfaceBase tap, List<String> ports) {
		FormData formData = new FormData();
		formData.setWidth(120);

		FormLayout layout = new FormLayout();
		layout.setLabelWidth(60);
		setLayout(layout);
		setHeadingHtml("Transporte");
		
		cboTransport = Tools.createComboBox("Tipo", null, false);
		cboTransport.add("TCP/IP Cliente");
		cboTransport.add("TCP/IP Servidor");
		cboTransport.add("RS232");
		add(cboTransport, formData);
		
		cboPort = Tools.createComboBox("Porta", null, false);
		cboPort.add(ports);
		add(cboPort, formData);
		
		cboBaud = Tools.createComboBox("Baud rate", null, false, 0, 0);
		cboBaud.add(Arrays.asList(new Integer[] {
				110, 300, 600, 1200, 2400, 4800, 9600, 14400,				  	
				19200, 28800, 38400, 56000, 57600, 115200 
		}));
		add(cboBaud, formData);
		
		cboDataBits = Tools.createComboBox("Data bits", null, false, 5, 8);
		add(cboDataBits, formData);
		
		cboParity = Tools.createComboBox("Parity", null, false);
		cboParity.add(Arrays.asList(parities));
		add(cboParity, formData);
		
		cboStopBits = Tools.createComboBox("Stop bits", null, false);
		cboStopBits.add(Arrays.asList(stopBits));
		add(cboStopBits, formData);
		
		txtServer = Tools.createTextField(null, "Servidor", false, false);
		add(txtServer, formData);
		
		txtPort = Tools.createNumericField(null, "Porta", false, 1, 65535);
		add(txtPort, formData);
		
		txtTimeout= Tools.createNumericField(null, "Inatividade (min)", false, 0, 60);
		add(txtTimeout, formData);

		cboTransport.addSelectionChangedListener(new SelectionChangedListener<SimpleComboValue<String>>() {			
			@Override
			public void selectionChanged(SelectionChangedEvent<SimpleComboValue<String>> se) {
				boolean isClient = cboTransport.getSimpleValue().equals("TCP/IP Cliente");
				boolean isServer = cboTransport.getSimpleValue().equals("TCP/IP Servidor");
				boolean isComm = !isClient && !isServer;
				cboPort.setVisible(isComm);
				cboPort.isValid();
				cboBaud.setVisible(isComm);
				cboBaud.isValid();
				cboDataBits.setVisible(isComm);
				cboDataBits.isValid();
				cboParity.setVisible(isComm);
				cboParity.isValid();
				cboStopBits.setVisible(isComm);
				cboStopBits.isValid();
				txtServer.setVisible(!isComm);
				txtServer.setFieldLabel(isServer ? "Interface" : "Servidor");
				txtServer.isValid();
				txtPort.setVisible(!isComm);
				txtPort.isValid();
				txtTimeout.setVisible(isServer);
				txtTimeout.isValid();
			}
		});
		
		if (tap.getSettings() != null) {
			GWT.log(tap.getSettings());
			String[] args = tap.getSettings().split(":");
			if (args.length == 4) {
				cboTransport.setSimpleValue("RS232");
				cboPort.setSimpleValue(tap.getType());
				cboBaud.setSimpleValue(Integer.parseInt(args[0]));
				cboDataBits.setSimpleValue(Integer.parseInt(args[1]));
				cboParity.setSimpleValue(parities[Integer.parseInt(args[2])]);
				cboStopBits.setSimpleValue(stopBits[Integer.parseInt(args[3]) - 1]);
			} else if (args.length == 2) {
				cboTransport.setSimpleValue("TCP/IP Cliente");
				txtServer.setValue(args[0]);
				txtPort.setValue(Integer.parseInt(args[1]));
			} else if (args.length == 3) {
				cboTransport.setSimpleValue("TCP/IP Servidor");
				txtServer.setValue(args[0]);
				txtPort.setValue(Integer.parseInt(args[1]));
				txtTimeout.setValue(Integer.parseInt(args[2]));
			} else {
				cboTransport.setSimpleValue("TCP/IP Cliente");
			}
		} else {
			cboTransport.setSimpleValue("TCP/IP Cliente");
		}
	}
	
	public String getSettings() {
		if (cboTransport.getSimpleValue().equals("TCP/IP Cliente")) {
			return txtServer.getValue() + "," + txtPort.getValue();
		} else if (cboTransport.getSimpleValue().equals("TCP/IP Servidor")) {
			return txtServer.getValue() + "," + txtPort.getValue() + "," + txtTimeout.getValue();
		} else {
			return cboPort.getSimpleValue() + "," +
					cboBaud.getSimpleValue() + "," + 
					cboDataBits.getSimpleValue() + "," + 
					cboParity.getSelectedIndex() + "," +
					(cboStopBits.getSelectedIndex() + 1);
		}
	}

	public boolean isValid() {
		if (cboTransport.getSimpleValue().equals("TCP/IP Cliente")) {
			return txtServer.isValid() && txtPort.isValid();
		} else if (cboTransport.getSimpleValue().equals("TCP/IP Servidor")) {
			return txtServer.isValid() && txtPort.isValid() && txtTimeout.isValid();
		} else {
			return cboPort.isValid() && 
					cboBaud.isValid() && 
					cboDataBits.isValid() && 
					cboParity.isValid() &&
					cboStopBits.isValid();
		}
	}
}
