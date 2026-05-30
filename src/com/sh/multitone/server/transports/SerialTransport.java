package com.sh.multitone.server.transports;

import gnu.io.CommPort;
import gnu.io.CommPortIdentifier;
import gnu.io.SerialPort;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SerialTransport extends AbstractTransport {
	private static final Logger LOG = LoggerFactory.getLogger(SerialTransport.class.getName());

	private SerialPort commPort;
	private Thread thread;
	private SerialReadWrite runnable;

	public SerialTransport(String portName, int baudRate, int dataBits, int parity, int stopBits, AbstractProtocol protocol, TransportListener listener) {
		super(protocol, listener, TransportTypes.Serial);
		lastError = "Abrindo porta serial";
		connectTime = 0;
		try {
			LOG.info("{}: Opening {} {}:{}:{}:{}", this, portName, baudRate, dataBits, parity, stopBits);
			CommPortIdentifier portIdentifier = CommPortIdentifier.getPortIdentifier( portName );
			if( portIdentifier.isCurrentlyOwned() ) {
				LOG.error("{}: Port is currently in use", this);
			} else {
				int timeout = 2000;
				CommPort commPort = portIdentifier.open( this.getClass().getName(), timeout );

				if( commPort instanceof SerialPort ) {
					SerialPort serialPort = ( SerialPort )commPort;
					serialPort.setSerialPortParams( baudRate, dataBits, stopBits, parity);
					InputStream in = serialPort.getInputStream();
					runnable = new SerialReadWrite(in, this);
					thread = new Thread(runnable);
					thread.start();

					this.commPort = (SerialPort) commPort;
					
					lastError = "";
					connectTime = System.currentTimeMillis();
				} else {
					LOG.error("{}: Only serial ports are supported", this);
					lastError = "Erro ao abrir serial";
				}				
			}
		} catch (Exception e) {
			LOG.error("{}: {}", this, e.toString());
			lastError = "Erro ao abrir serial";
		}
	}

	public boolean isPortOpened() {return commPort != null;}
	public SerialPort getPort() {return commPort;}
	
	public void close() {
		if (!isPortOpened())
			return;

		runnable.terminate();
		try {
			thread.join();
			commPort.close();
			LOG.info("{}: Transport thread stopped", this);
		} catch (InterruptedException e) {
			LOG.error("{}: close()", this, e.toString());
		}				
	}
	
	private class SerialReadWrite implements Runnable {
		boolean running = true;
		InputStream in;
		AbstractTransport transport;
		public SerialReadWrite(InputStream in, AbstractTransport transport) {
			this.in = in;
			this.transport = transport;
		}

		public void terminate() {
			running = false;			
		}

		@Override
		public void run() {
			transport.protocol.setReady(true);
			boolean eof = false;
			while (running && !eof) {
				byte[] buffer = new byte[ 1024 ];
				try {
					int len = in.available();
					if (len > 0) {
						LOG.trace("{}: About to read {} bytes", transport, len);
						int read = in.read(buffer);
						if (read > 0) {
							LOG.trace("{}: Read {} bytes", transport, read);
							byte[] received = new byte[read];
							System.arraycopy(buffer, 0, received, 0, read);

							transport.protocol.dataArrival(received);
						} else if (read == -1) {
							eof = true;
						} else {
							LOG.warn("{}: 0 bytes read?", transport);							
						}
					} else {
						transport.protocol.checkTimeout();
						Thread.sleep(10);
					}
				} catch( IOException e ) {
					LOG.error("{}: run() {}", transport, e.toString());
					lastError = "Erro de E/S serial";
					eof = true;
				} catch (InterruptedException e) {
					LOG.error("{}: run() {}", transport, e.toString());
					lastError = "Abortado";
				}				
			}
			transport.protocol.setReady(false);
			listener.connectionError(transport, lastError);
		}
	}

	public static List<String> getSerialPorts() {
		List<String> list = new ArrayList<String>();
		@SuppressWarnings("unchecked")
		java.util.Enumeration<CommPortIdentifier> portEnum = CommPortIdentifier.getPortIdentifiers();
		while ( portEnum.hasMoreElements() ) {
			CommPortIdentifier portIdentifier = portEnum.nextElement();
			if (portIdentifier.getPortType() == CommPortIdentifier.PORT_SERIAL)
				list.add(portIdentifier.getName());
		}        	
		return list;		
	}
	
	public static void listPorts() {
		@SuppressWarnings("unchecked")
		java.util.Enumeration<CommPortIdentifier> portEnum = CommPortIdentifier.getPortIdentifiers();
		while ( portEnum.hasMoreElements() ) 
		{
			CommPortIdentifier portIdentifier = portEnum.nextElement();
			System.out.println(portIdentifier.getName()  +  " - " +  getPortTypeName(portIdentifier.getPortType()) );
		}        
	}

	public static String getPortTypeName ( int portType ) {
		switch ( portType )
		{
		case CommPortIdentifier.PORT_I2C:
			return "I2C";
		case CommPortIdentifier.PORT_PARALLEL:
			return "Parallel";
		case CommPortIdentifier.PORT_RAW:
			return "Raw";
		case CommPortIdentifier.PORT_RS485:
			return "RS485";
		case CommPortIdentifier.PORT_SERIAL:
			return "Serial";
		default:
			return "unknown type";
		}
	}

	@Override
	public void write(byte[] data) {
		try {
			commPort.getOutputStream().write(data);
		} catch (IOException e) {
			LOG.error("{}: {}", this, e.toString());
		}
	}
}