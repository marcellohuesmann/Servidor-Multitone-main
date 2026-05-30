package com.sh.multitone.server.transports;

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
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.sh.multitone.server.transports.NioClientManager.ChangeRequest;

public class NioServerTransport extends AbstractTransport implements Runnable {
	private static final Logger LOG = LoggerFactory.getLogger(NioServerTransport.class.getName());
	private static final long POLL_TIMEOUT = 100;
	
	private InetAddress hostAddress;
	private int port;
	private ServerSocketChannel serverChannel;
	private SocketChannel clientChannel;
	private Selector selector;
	private ByteBuffer readBuffer = ByteBuffer.allocate(8192);
	private List<ChangeRequest> pendingChanges = new LinkedList<ChangeRequest>();
	private List<ByteBuffer> pendingData = new ArrayList<ByteBuffer>();
	private Thread thread;

	private long lastReadTime;
	private long downTime;
	private long connectionCount;
	private String connectedIp;
	private int connectedPort;
	private int readTimeout;
	private boolean running;
	protected int invalidPacketCount;
	
	public NioServerTransport(String host, int port, int readTimeout, AbstractProtocol protocol, TransportListener listener) {
		super(protocol, listener, TransportTypes.TcpServer);
		try {
			if (host == null || host.isEmpty()) { 
				hostAddress = null;
			} else { 
				hostAddress = InetAddress.getByName(host);
			}
			this.port = port;
			this.readTimeout = readTimeout;
			selector = initSelector();
			
			connectTime = 0;
			downTime = System.currentTimeMillis();
			connectionCount = 0;
			connectedIp = "";
			connectedPort = 0;
			lastError = "Aguardando conexão " + getHost() + ":" + getPort();
		
			clientChannel = null;
		
			thread = new Thread(this, "NioServerTransport");
			thread.setDaemon(true);
			thread.start();
			
		} catch (Exception e) {
			LOG.error("{}: {}", this, e.getMessage());
			lastError = e.getMessage();
		}
	}

	public long getDownTime() { return downTime; }
	public String getConnectedIp() { return connectedIp; }	
	public int getConnectedPort() { return connectedPort; }
	public long getConnectionCount() { return connectionCount; }
	public String getHost() { return hostAddress == null ? "0.0.0.0" : hostAddress.getHostAddress(); }
	public int getPort() { return port; }
	public int getReadTimeout() { return readTimeout; }

	public void close() {
		running = false;
		try {
			thread.join();
		} catch (Exception e) {
			LOG.error("close", e);
		} finally {
			try { serverChannel.socket().close(); } catch (Exception e) { }
		}
	}

	@Override
	public void write(byte[] data) {
		synchronized(pendingData) {
			pendingData.add(ByteBuffer.wrap(data));
		}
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
		
		LOG.info("{}: New connection", socketChannel);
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
			numRead = socketChannel.read(readBuffer);
		} catch (IOException e) {
			// The remote forcibly closed the connection, cancel
			// the selection key and close the channel.
			LOG.error("{}: The remote forcibly closed the connection", socketChannel);
			closeClient("A conexão foi encerrada inesperadamente");
			return;
		}

		if (numRead == -1) {
			// Remote entity shut the socket down cleanly. Do the
			// same from our end and cancel the channel.
			LOG.error("{}: The remote entity shut the socket down cleanly", socketChannel);
			closeClient("A conexão foi encerrada pelo cliente");
			return;
		}

		lastReadTime = System.currentTimeMillis();
		byte[] dataCopy = new byte[numRead];
		System.arraycopy(readBuffer.array(), 0, dataCopy, 0, numRead);
		dataArrival(dataCopy);
	}

	protected void dataArrival(byte[] dataCopy) {
		protocol.dataArrival(dataCopy);		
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
			}

			if (pendingData.isEmpty()) {
				// We wrote away all data, so we're no longer interested
				// in writing on this socket. Switch back to waiting for
				// data.
				key.interestOps(SelectionKey.OP_READ);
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
		InetSocketAddress isa = new InetSocketAddress(hostAddress, port);		
		serverChannel.socket().bind(isa);

		// Register the server socket channel, indicating an interest in 
		// accepting new connections
		serverChannel.register(socketSelector, SelectionKey.OP_ACCEPT);

		LOG.info("Server listening @ {}", serverChannel);
		return socketSelector;
	}

	private void closeClient(String lastError) {
		if (clientChannel == null) return;
		LOG.warn("{}: Closing existing connection", clientChannel);
		try { clientChannel.close(); } catch (IOException e) { }
		try { clientChannel.keyFor(selector).cancel(); } catch (Exception e) { }

		synchronized (pendingData) {
			pendingData.clear();
		}

		lastReadTime = 0;
		connectTime = 0;
		connectedIp = "";
		connectedPort = 0;
		clientChannel = null;
		downTime = System.currentTimeMillis();
		listener.connectionError(this, lastError);
		protocol.setReady(false);
	}
	
	private void clientConnected() {
		lastReadTime = connectTime = System.currentTimeMillis();
		downTime = 0;
		try {
			InetSocketAddress address = (InetSocketAddress) clientChannel.getRemoteAddress();
			connectedIp = address.getHostString();
			connectedPort = address.getPort();
			listener.connected(this);
			protocol.setReady(true);
		} catch (Exception e) {			
			LOG.error("clientConnected", e);
		}
		connectionCount++;
	}
	
	@Override
	public void run() {
		running = true;
		while (running) {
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
						if (clientChannel != null && clientChannel.isConnected() && !pendingData.isEmpty()) {
							clientChannel.keyFor(selector).interestOps(SelectionKey.OP_WRITE);
						}
					}
										
					// check timeout
					if (clientChannel != null && readTimeout != 0 && lastReadTime != 0) {
						protocol.checkTimeout();

						long now = System.currentTimeMillis(); 
						if (now - lastReadTime > readTimeout * 60000) {
							LOG.error("{}: Read timeout", clientChannel);
							closeClient("Cliente desconectado por inatividade");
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
				if (e instanceof IOException) {
					closeClient(e.getMessage());
				}
				LOG.error("run", e);
			}
		}
		try { serverChannel.close(); } catch (IOException e) {} finally { serverChannel = null; clientChannel = null; }
	}
}