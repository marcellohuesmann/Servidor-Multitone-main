package com.sh.multitone.server.rauland;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.nio.channels.ServerSocketChannel;
import java.nio.channels.SocketChannel;
import java.nio.channels.spi.SelectorProvider;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.sh.multitone.server.daemons.AlarmsDaemon;
import com.sh.multitone.server.transports.NioClientManager.ChangeRequest;
import com.sh.multitone.server.util.AlarmConnectionEmail;
import com.sh.multitone.server.util.Config;
import com.sh.multitone.shared.Alarm.AlarmTypes;

public class RtlsPushServer implements Runnable {
	private static final Logger LOG = LoggerFactory.getLogger(RtlsPushServer.class.getName());

	private static RtlsPushServer instance = null;
	private static Thread t;
	
	public static RtlsPushServer createInstance() {
		if (instance == null) {
			try {				
				instance = new RtlsPushServer(Config.get("rbi.address"), Integer.parseInt(Config.get("rbi.port")));
				t = new Thread(instance);
				t.setDaemon(true);
				t.start();
			} catch (IOException e) {
				instance = null;
			}			
		}
		return instance;		
	}
	
	public static RtlsPushServer getInstance() {
		return instance;
	}
	
	public static void shutdown() {
		if (instance == null)
			return;
		t.interrupt();
		instance = null;
		t = null;
	}

	private static final long POLL_TIMEOUT = 100;
	
	// The host:port combination to listen on
	private InetAddress hostAddress;
	private int port;

	// The channel on which we'll accept connections
	private ServerSocketChannel serverChannel;
	private SocketChannel clientChannel;
	
	// The selector we'll be monitoring
	private Selector selector;

	// The buffer into which we'll read data when it's available
	private ByteBuffer readBuffer = ByteBuffer.allocate(8192);

	// A list of PendingChange instances
	private List<ChangeRequest> pendingChanges = new LinkedList<ChangeRequest>();

	// Maps a SocketChannel to a list of ByteBuffer instances
	private List<ByteBuffer> pendingData = new ArrayList<ByteBuffer>();

	private int sequence;
	private long heartBeatTime;
	private long heartBeatInteval;
	private String heartBeatBadge;
	private String heartBeatLocation;

	private AlarmConnectionEmail alarm;

	private String lastError;
	private int errorsCount;
	private long upTime;
	private long downTime;
	private long packetCount;
	private long connectionCount;
	private String connectedIp;
	private int connectedPort;

	
	private RtlsPushServer(String address, int port) throws IOException {
		if (address == null || address.isEmpty())
			hostAddress = null;
		else
			hostAddress = InetAddress.getByName(address);
		this.port = port;
		selector = this.initSelector();
		sequence = 0;
		errorsCount = 0;
		
		upTime = 0;
		downTime = System.currentTimeMillis();
		packetCount = 0;
		connectionCount = 0;
		connectedIp = "";
		connectedPort = 0;
		lastError = "";
		
		clientChannel = null;
		
		updateSettings();
	}
	
	public int getPort() {return port;}
	
	public synchronized void updateSettings() {
		try {
			heartBeatInteval = Long.parseLong(Config.get("rbi.heartBeatInterval")) * 1000;
			heartBeatBadge = Config.get("rbi.heartBeatBadge");
			heartBeatLocation = Config.get("rbi.heartBeatLocation");
			alarm = new AlarmConnectionEmail(AlarmTypes.IFACE_RBI);
		} catch (Exception e) {
			LOG.error("", e);
		}
	}
	
	public String getLastError() {
		return lastError;
	}

	public long getUpTime() {
		return upTime;
	}
	
	public long getDownTime() {
		return downTime;
	}

	public String getConnectedIp() {
		return connectedIp;
	}
	
	public int getConnectedPort() {
		return connectedPort;
	}

	public long getPacketCount() {
		return packetCount;
	}

	public long getConnectionCount() {
		return connectionCount;
	}

	public synchronized void incrementError(String lastError) {
		if (lastError != null) this.lastError = lastError;
		errorsCount++;
		if (errorsCount < alarm.retries) return;		
		
		long now = System.currentTimeMillis();
		if (alarm.lastSentEmail != 0) {
			long elapsedHours = (now - alarm.lastSentEmail) / 3600000;
			if (elapsedHours < alarm.repeat) {
				return;
			}
		}
		Map<String,String> vars = new HashMap<String,String>();
		vars.put("$error", lastError);
		
		AlarmsDaemon.getInstance().alarm(alarm, true, vars);
		alarm.lastSentEmail = now;		
	}
	
	public boolean send(String data) {		
		// And queue the data we want written
		synchronized (pendingData) {
			// sequence starts with 0
			data = "<API><MsgTag>" + sequence + "</MsgTag>" + data + "</API>";

			if (clientChannel != null && clientChannel.isConnected()) {
				pendingData.add(ByteBuffer.wrap(data.getBytes(Charset.forName("UTF-8"))));

				sequence++;
				if ( sequence > 255 )
					sequence = 1;
				
				return true;
				
			} else {
				incrementError("Tentativa de sincronismo sem conexão");
				return false;
			}
		}
	}

	public void run() {
		while (!Thread.currentThread().isInterrupted()) {
			try {
				// Process any pending changes
				synchronized (pendingChanges) {
					Iterator<ChangeRequest> changes = pendingChanges.iterator();
					while (changes.hasNext()) {
						ChangeRequest change = changes.next();
						switch (change.getType()) {
						case CHANGEOPS:
							SelectionKey key = change.getSocket().keyFor(selector);
							key.interestOps((Integer) change.getOps());
						default:
							break;
						}
					}
					this.pendingChanges.clear();
				}

				// Wait for an event one of the registered channels
				if (selector.select(POLL_TIMEOUT) == 0) {
					synchronized(pendingData) {
						if (clientChannel != null && clientChannel.isConnected() && !pendingData.isEmpty())
							clientChannel.keyFor(selector).interestOps(SelectionKey.OP_WRITE);
					}
					
					// check heartbeat
					if (heartBeatTime != 0) {
						long now = System.currentTimeMillis(); 
						if ((now - heartBeatTime) >= heartBeatInteval) {
							for (String l : heartBeatLocation.split(","))
								send("<BLocation>"
										+ "<BID>" + heartBeatBadge +"</BID>"
										+ "<LocName>" + l + "</LocName>"
										+ "<TimeEntered>" + RtlsWebService.getTime(new Date(now)) +"</TimeEntered>"
										+ "<Staff>"
										+ "<StaffID>0</StaffID>"
										+ "<BType>Staff</BType>"
										+ "<LName>Last</LName>"
										+ "<FName>Heartbeat</FName>"
										+ "</Staff>"										
										+ "</BLocation>");
							heartBeatTime = now;
						}
					}
					continue;					
				}
				
				// Iterate over the set of keys for which events are available
				Iterator<SelectionKey> selectedKeys = selector.selectedKeys().iterator();				
				while (selectedKeys.hasNext()) {
					SelectionKey key = (SelectionKey) selectedKeys.next();
					selectedKeys.remove();

					if (!key.isValid()) {
						continue;
					}

					// Check what event is available and deal with it
					if (key.isAcceptable()) {
						this.accept(key);
					} else if (key.isReadable()) {
						this.read(key);
					} else if (key.isWritable()) {
						this.write(key);
					}
				}
			} catch (Exception e) {
				e.printStackTrace();
			}
		}
		try {
			serverChannel.close();
		} catch (IOException e) {
		}
		serverChannel = null;
		clientChannel = null;
	}

	private void closeClient(String lastError) {
		if (clientChannel == null)
			return;
		LOG.warn(clientChannel + " Closing existing connection");
		try {
			clientChannel.close();
		} catch (IOException e) {
		}
		clientChannel.keyFor(selector).cancel();

		synchronized (pendingData) {
			pendingData.clear();
		}

		heartBeatTime = 0;
		upTime = 0;
		connectedIp = "";
		connectedPort = 0;
		packetCount = 0;
		clientChannel = null;
		downTime = System.currentTimeMillis();
		if (lastError == null)
			return;

		incrementError(lastError);
	}
	
	private void clientConnected() {
		heartBeatTime = System.currentTimeMillis() - heartBeatInteval;
		upTime = System.currentTimeMillis();
		downTime = 0;
//		sequence = 0;
		try {
			InetSocketAddress address = (InetSocketAddress) clientChannel.getRemoteAddress();
			connectedIp = address.getHostString();
			connectedPort = address.getPort();
		} catch (Exception e) {			
			LOG.error("", e);
		}
		connectionCount++;
		Map<String,String> vars = new HashMap<String,String>();
		vars.put("$error", "Conectado");
				
		AlarmsDaemon.getInstance().alarm(alarm, false, vars);
		alarm.lastSentEmail = 0;
	}
	
	private void accept(SelectionKey key) throws IOException {
		// For an accept to be pending the channel must be a server socket channel.
		ServerSocketChannel serverSocketChannel = (ServerSocketChannel) key.channel();

		// Accept the connection and make it non-blocking
		SocketChannel socketChannel = serverSocketChannel.accept();
		socketChannel.configureBlocking(false);

		// Register the new SocketChannel with our Selector, indicating
		// we'd like to be notified when there's data waiting to be read
		socketChannel.register(selector, SelectionKey.OP_READ);
		
		LOG.info(socketChannel + " New connection");
		closeClient(null);
		clientChannel = socketChannel;
		clientConnected();		
	}

	private void read(SelectionKey key) throws IOException {
		SocketChannel socketChannel = (SocketChannel) key.channel();

		// Clear out our read buffer so it's ready for new data
		readBuffer.clear();

		// Attempt to read off the channel
		int numRead;
		try {
			numRead = socketChannel.read(this.readBuffer);
		} catch (IOException e) {
			// The remote forcibly closed the connection, cancel
			// the selection key and close the channel.
			LOG.error(socketChannel + " The remote forcibly closed the connection");
			closeClient("A conexão foi encerrada inesperadamente");
			return;
		}

		if (numRead == -1) {
			// Remote entity shut the socket down cleanly. Do the
			// same from our end and cancel the channel.
			LOG.error(socketChannel + " The remote entity shut the socket down cleanly");
			closeClient("A conexão foi encerrada pelo cliente");
			return;
		}

		byte[] dataCopy = new byte[numRead];
		System.arraycopy(readBuffer.array(), 0, dataCopy, 0, numRead);		
		LOG.debug(socketChannel + " RX:" + new String(dataCopy));

		synchronized (pendingData) {
			String data = "<API><Resp><ReqType>Logon</ReqType><RespAck>OK</RespAck></Resp></API>";
			pendingData.add(ByteBuffer.wrap(data.getBytes(Charset.forName("UTF-8"))));
		}
	}

	private void write(SelectionKey key) throws IOException {
		SocketChannel socketChannel = (SocketChannel) key.channel();

		synchronized (pendingData) {
			// Write until there's not more data ...
			while (!pendingData.isEmpty()) {
				ByteBuffer buf = (ByteBuffer) pendingData.get(0);
				socketChannel.write(buf);
				if (buf.remaining() > 0) {
					// ... or the socket's buffer fills up
					break;
				}
				{
					buf.flip();
					CharBuffer charBuffer = StandardCharsets.UTF_8.decode(buf);
					String text = charBuffer.toString();
					LOG.debug(socketChannel + " TX: " + text);					
				}
				pendingData.remove(0);
				packetCount++;
			}

			if (pendingData.isEmpty()) {
				// We wrote away all data, so we're no longer interested
				// in writing on this socket. Switch back to waiting for
				// data.
				key.interestOps(SelectionKey.OP_READ);
				heartBeatTime = System.currentTimeMillis();
			}
		}
	}

	private Selector initSelector() throws IOException {
		// Create a new selector
		Selector socketSelector = SelectorProvider.provider().openSelector();

		// Create a new non-blocking server socket channel
		this.serverChannel = ServerSocketChannel.open();
		serverChannel.configureBlocking(false);

		// Bind the server socket to the specified address and port
		InetSocketAddress isa = new InetSocketAddress(this.hostAddress, this.port);		
		serverChannel.socket().bind(isa);

		// Register the server socket channel, indicating an interest in 
		// accepting new connections
		serverChannel.register(socketSelector, SelectionKey.OP_ACCEPT);

		LOG.info("Server listening @ " + serverChannel);
		return socketSelector;
	}

	public static void main(String[] args) {
		try {
			RtlsPushServer server = new RtlsPushServer(null, 2031);
			server.heartBeatBadge = "HEARTBEAT";
			server.heartBeatInteval = 10000;
			Thread t = new Thread(server);
			t.setDaemon(true);
			t.start();
			Scanner scanner = new Scanner(System.in);
			while (!t.isInterrupted()) {
				String cmd = scanner.nextLine();
				if (cmd.equals("q"))
					t.interrupt();
				else
					server.send(cmd);
			}
			scanner.close();
		} catch (IOException e) {
			e.printStackTrace();
		}
	}

}
