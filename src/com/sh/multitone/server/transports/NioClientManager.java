package com.sh.multitone.server.transports;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.nio.channels.SocketChannel;
import java.nio.channels.spi.SelectorProvider;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class NioClientManager implements Runnable {
	private static final Logger LOG = LoggerFactory.getLogger(NioClientManager.class.getName());
		
	public static class ChangeRequest {
		public enum RequestType {
			REGISTER,
			CHANGEOPS,
			DEREGISTER
		}	
		private SocketChannel socket;
		private RequestType type;
		private Object ops;
		private NioClientTransport handler;

		private ChangeRequest(RequestType type) {
			this.type = type;
			handler = null;
			socket = null;
			ops = 0;
		}
		public static ChangeRequest changeOp(SocketChannel socket, int ops) {
			ChangeRequest req = new ChangeRequest(RequestType.CHANGEOPS);
			req.socket = socket;
			req.ops = ops;
			return req;
		}

		public static ChangeRequest addClient(NioClientTransport handler) {
			ChangeRequest req = new ChangeRequest(RequestType.REGISTER);
			req.handler = handler;
			return req;
		}

		public static ChangeRequest removeClient(NioClientTransport handler) {
			ChangeRequest req = new ChangeRequest(RequestType.DEREGISTER);
			req.ops = handler;
			return req;
		}

		public RequestType getType() {return type;}
		public SocketChannel getSocket() {return socket;}	
		public Object getOps() {return ops;}
		public NioClientTransport getHandler() {return handler;}

	}
	
	private static class ReconnectData {
		public long disconnectTime;
		public NioClientTransport handler;
		public ReconnectData(NioClientTransport handler) {
			disconnectTime = System.currentTimeMillis();
			this.handler = handler;
		}
	}
	
	private boolean running = true;

	private static final long POLL_TIMEOUT = 20;

	// The selector we'll be monitoring
	private Selector selector;

	// The buffer into which we'll read data when it's available
	private ByteBuffer readBuffer = ByteBuffer.allocate(8192);

	// A list of PendingChange instances
	private List<ChangeRequest> pendingChanges = new LinkedList<ChangeRequest>();

	// A list of handlers to reconnect after a timeout
	private List<ReconnectData> reconnectList = new ArrayList<ReconnectData>();

	// The reconnect interval
	private long reconnectInterval;

	public NioClientManager(long reconnectInterval) throws IOException {
		// Set the reconnect interval
		this.reconnectInterval = reconnectInterval;
		// Create a new selector
		selector = SelectorProvider.provider().openSelector();
	}

	public void addClient(NioClientTransport client) {
		synchronized (pendingChanges) {
			pendingChanges.add(ChangeRequest.addClient(client));
		}
	}

	public void removeClient(NioClientTransport transport) {
		synchronized (pendingChanges) {
			pendingChanges.add(ChangeRequest.removeClient(transport));
		}
	}

	public void requestWrite(SocketChannel socket) {
		synchronized (pendingChanges) {
			pendingChanges.add(ChangeRequest.changeOp(socket, SelectionKey.OP_WRITE));
		}
	}

	public void setReconnectInterval(long reconnectInterval) {
		this.reconnectInterval = reconnectInterval;
	}

	public void terminate() {
		running = false;
	}
	
	public void run() {
		while (running) {
			try {
				// Process any pending changes
				synchronized (pendingChanges) {
					Iterator<ChangeRequest> changes = pendingChanges.iterator();
					while (changes.hasNext()) {
						ChangeRequest change = (ChangeRequest) changes.next();
						switch (change.getType()) {
						case CHANGEOPS:
							try {
								SelectionKey key = change.getSocket().keyFor(selector);
								if (key.isValid())
									key.interestOps((Integer) change.getOps());
							} catch (Exception e) {
								LOG.error("Pending changes loop", e);
								changes.remove();
								continue;
							}
							break;
						case REGISTER:
							initiateConnection(change.getHandler());
							break;
						case DEREGISTER:
							boolean removed = false;
							NioClientTransport iface = (NioClientTransport) change.getOps();
							iface.markForDeletion();
							Iterator<SelectionKey> it = selector.keys().iterator();
							while (it.hasNext()) {
								SelectionKey key = it.next();
								if (!key.isValid()) {
									LOG.error("DEREGISTER: Invalid key");
									continue;
								}
								if (key.attachment() instanceof NioClientTransport) {
									NioClientTransport handler = (NioClientTransport) key.attachment();
									if (change.getOps() instanceof NioClientTransport) {
										if (handler.getKey().equals(iface.getKey())) {
											LOG.info("{}: Deregistered (selector.keys())", handler);
											// handler.connectionError("Server deregistered the interface");
											removed = true;
											close(key, false);										
											break;
										}											
									} else {
										LOG.error("DEREGISTER: Invalid ops object");
									}
								} else {
									LOG.error("DEREGISTER: Invalid key object");
								}
							}

							if (!removed) {
								Iterator<ReconnectData> rdIter = reconnectList.iterator();
								while (rdIter.hasNext()) {
									ReconnectData rd = rdIter.next();
									if (rd.handler.getKey().equals(iface.getKey())) {
										LOG.info("{}: Deregistered (reconnectList)", iface);
										rdIter.remove();
										removed = true;
										break;
									}
								}																							
							}

							if (!removed)
								LOG.error("DEREGISTER: Could not deregister {}", iface);

							break;
						}
					}
					pendingChanges.clear();
				}

				// Wait for an event one of the registered channels
				selector.select(POLL_TIMEOUT);

				// Iterate over the set of keys for which events are available
				Iterator<SelectionKey> selectedKeys = selector.selectedKeys().iterator();

				// check if select timed out
				if (!selectedKeys.hasNext()) {
					Iterator<ReconnectData> rdIter = reconnectList.iterator();
					while (rdIter.hasNext()) {
						ReconnectData rd = rdIter.next();
						if (System.currentTimeMillis() - rd.disconnectTime > reconnectInterval) {
							LOG.debug("{}: Reconnecting", rd.handler);
							pendingChanges.add(ChangeRequest.addClient(rd.handler));
							rdIter.remove();
						}
					}

					Iterator<SelectionKey> it = selector.keys().iterator();
					while (it.hasNext()) {
						SelectionKey key = it.next();
						if (!key.isValid()) {
							continue;
						}

						if (key.attachment() instanceof NioClientTransport) {
							NioClientTransport handler = (NioClientTransport) key.attachment();
							if (!handler.checkTimeout()) {
								LOG.error("{}: Protocol timeout. Reconnecting", handler);
								handler.connectionTimedOut();
								close(key, true);
								break;
							}							
						}
					}
					continue;
				}

				while (selectedKeys.hasNext()) {
					SelectionKey key = (SelectionKey) selectedKeys.next();
					selectedKeys.remove();

					if (!key.isValid()) {						
						continue;
					}

					// Check what event is available and deal with it
					if (key.isConnectable()) {
						this.finishConnection(key);
					} else if (key.isReadable()) {
						this.read(key);
					} else if (key.isWritable()) {
						this.write(key);
					}
				}
			} catch (Exception e) {
				LOG.error("" ,e);
			}
		}
		
		try { selector.close(); } catch (IOException e) {}; 
	}

	private void close(SelectionKey key, boolean scheduleReconnect) {
		key.cancel();
		SocketChannel socket = (SocketChannel) key.channel();
		try {
			socket.close();
		} catch (IOException e) {
		}
		if (!scheduleReconnect)
			return;		
		NioClientTransport handler = (NioClientTransport) key.attachment();
		if (handler.isMarkedFormDeletion()) {
			LOG.debug("Marked for deletion, not reconnecting");
		} else
			reconnectList.add(new ReconnectData(handler));
	}

	private void read(SelectionKey key) throws IOException {
		SocketChannel socketChannel = (SocketChannel) key.channel();
		NioClientTransport handler = (NioClientTransport) key.attachment();

		// Clear out our read buffer so it's ready for new data
		readBuffer.clear();

		// Attempt to read off the channel
		int numRead;
		try {
			numRead = socketChannel.read(readBuffer);
		} catch (IOException e) {
			// The remote forcibly closed the connection, cancel
			// the selection key and close the channel.
			LOG.error("{}: The remote forcibly closed the connection", handler);
			close(key, true);
			handler.connectionDropped();
			return;
		}

		if (numRead == -1) {
			// Remote entity shut the socket down cleanly. Do the
			// same from our end and cancel the channel.
			LOG.error("{}: Remote entity shut the socket down cleanly", handler);
			close(key, true);
			handler.connectionClosed();
			return;
		}

		byte[] rspData = new byte[numRead];
		System.arraycopy(readBuffer.array(), 0, rspData, 0, numRead);

//		if (LOG.isDebugEnabled()) {
//			for (Line l : HexDump.chunks(0, rspData, 16))
//				LOG.debug("RX: {} {}", handler.toString(), l.getLn(16));
//		}

		handler.dataArrival(rspData);
	}

	private void write(SelectionKey key) throws IOException {
		NioClientTransport handler = (NioClientTransport) key.attachment();
		SocketChannel socketChannel = (SocketChannel) key.channel();
		Iterator<byte[]> it = handler.getWriteBuffers().iterator();
		while (it.hasNext()) {
			byte[] ba = it.next();
//			if (LOG.isDebugEnabled()) {
//				for (Line l : HexDump.chunks(0, ba, 16))
//					LOG.debug("TX: {} {}", handler.toString(), l.getLn(16));
//			}
			try {
				int written = socketChannel.write(ByteBuffer.wrap(ba));  
				if (written != ba.length) {
					LOG.error("{}: Only {} / {} byte written!", handler, written, ba.length);
				}
			} catch (IOException e) {
				LOG.error("Write failed", e);
				close(key, true);
				handler.connectionDropped();
				return;
			}
			it.remove();
		}
		key.interestOps(SelectionKey.OP_READ);
	}

	private void finishConnection(SelectionKey key) throws IOException {
		SocketChannel socketChannel = (SocketChannel) key.channel();

		// Finish the connection. If the connection operation failed
		// this will raise an IOException.
		NioClientTransport handler = (NioClientTransport) key.attachment();
		try {
			socketChannel.finishConnect();
			handler.connected(socketChannel);
			LOG.info("{}: Connected", handler);
		} catch (IOException e) {
			// Cancel the channel's registration with our selector
			LOG.error("{}: {}", handler, e.getMessage());
			close(key, true);
			if (!handler.isMarkedFormDeletion())
				handler.connectionError(e.getMessage());
			return;
		}

		// Register an interest in writing on this channel
		key.interestOps(SelectionKey.OP_READ);
	}

	private SocketChannel initiateConnection(NioClientTransport iface) throws IOException {
		LOG.info("{}: Connecting {}:{}", iface, iface.getAddress(), iface.getPort());
		// Create a non-blocking socket channel
		SocketChannel socketChannel = SocketChannel.open();
		socketChannel.configureBlocking(false);

		// Kick off connection establishment
		socketChannel.connect(new InetSocketAddress(iface.getAddress(), iface.getPort()));

		socketChannel.register(selector, SelectionKey.OP_CONNECT, iface);

		iface.connecting();

		return socketChannel;
	}

}
