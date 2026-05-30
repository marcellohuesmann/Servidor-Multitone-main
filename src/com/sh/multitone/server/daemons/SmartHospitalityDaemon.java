package com.sh.multitone.server.daemons;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.channels.DatagramChannel;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.data.ModelData;
import com.sh.multitone.server.freeswitch.EslPool.EslClient;
import com.sh.multitone.server.util.AlarmEmail;
import com.sh.multitone.server.util.Config;
import com.sh.multitone.server.util.HexDump;
import com.sh.multitone.server.util.HexDump.Line;
import com.sh.multitone.server.util.Tools;
import com.sh.multitone.shared.Alarm.AlarmTypes;
import com.sh.multitone.shared.Bed;
import com.sh.multitone.shared.EventType;

public class SmartHospitalityDaemon {
	private static final Logger LOG = LoggerFactory.getLogger(SmartHospitalityDaemon.class.getName());

	private static SmartHospitalityDaemon instance = null;
	public static SmartHospitalityDaemon createInstance() { return instance == null ? (instance = new SmartHospitalityDaemon()) : null; }
	public static SmartHospitalityDaemon getInstance() { return instance; }
	public static void shutdown() { 
		if (instance == null) return;
		try {
			if (instance.server != null) {
				instance.server.terminate();
				instance.thread.join();
			}
			LOG.info("Stopped");
		} catch (InterruptedException e) {
			LOG.error("Shutdown", e);		
		}
	}
		
	private static final int BUF_SZ = 1024;
	private static final int POLL_TIMEOUT = 100;
	private static final SimpleDateFormat SDF = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss");
	private static final String PREFIX = "alis-sol";
	private static final String FAILED = "FALHA";
	private static final String SUCCESS = "OK";
	
	private class CallResult {
		public final SocketAddress sa;
		public final String req;
		public final String resp;
		public CallResult(SocketAddress sa, String req, String resp) throws CharacterCodingException {
			this.sa = sa; 
			this.req = req;
			this.resp = resp;
		}
	}
	
	private class RaulandCall implements Callable<CallResult> {
		private final String request;
		private final SocketAddress sa;
		
		private boolean valid;
		private String error = null;
		private EventType e = null;
		private Bed b = null;

		private String debugUser = Config.get("smarthospitality.debugUser");
		public RaulandCall(String request, SocketAddress sa) {
			this.request = request;
			this.sa = sa;

			String[] args = request.split("/");
			String event = args[1];
			String location = args[2];

			e = InterfacesDaemon.getInstance().getEventBySmartHospitalityEvent(event);
			if (e == null) {
				error = String.format("Evento não cadastrado {%s}", event);
				return;
			} else if (e.getR5kDtmf() == null || e.getR5kDtmf().isEmpty()) {
				error = String.format("Evento {%s} não possui DTMF Rauland cadastrado", e.getEventType());
				return;
			}
			b = InterfacesDaemon.getInstance().getBedBySmartHospitality(location);
			if (b == null) {
				error = String.format("Localidade não cadastrada {%s}", location);
				return;
			} else if (b.getR5Ext() == null || b.getR5ExtRoom() == null || b.getR5ExtWing() == null) {
				error = String.format("Localidade não possui endereço SIP Rauland válido", location);
				return;
			}
			
			valid = true;
		}
		
		@Override
		public CallResult call() throws Exception {
			EslClient esl = null;
			try {				
				if (error != null) {
					alarm(error);
					return new CallResult(sa, request, FAILED);
				}
				
				String sipAddress = String.format("%s*%s*%s", b.getR5ExtWing(), b.getR5ExtRoom(), b.getR5Ext());
				esl = new EslClient();
				long time = System.currentTimeMillis();
				boolean call = false;
				while (true) {
					esl.clearResults();
					String application = String.format("&javascript('rauland_event_call.js %s')", e.getR5kDtmf());
					if (debugUser == null) {
						String value = String.format("${originate(sofia/internal/sip:%s@${rauland_msc_ip} %s)}", 																							sipAddress, application);
						call = esl.execute("eval", value);
					} else {
						call = esl.execute("originate", debugUser + " " + application);
					}
					if (call || (callTimeout > 0 && System.currentTimeMillis() - time >= callTimeout)) break;
					Thread.sleep(300);
				}
				if (!call) {
					LOG.error("[{}:{}:{}] Failed to make Rauland call", request, sipAddress, sa);
					alarm(String.format("Falha ao chamar %s", sipAddress));
					return new CallResult(sa, request, FAILED);
				}
				time = System.currentTimeMillis();
				if (eventTimeout == 0) {
					responses++;
					lastResponse = time;
					LOG.warn("[{}:{}:{}] Event generation check is disabled", request, sipAddress, sa);
					return new CallResult(sa, request, SUCCESS);	
				}
				while (System.currentTimeMillis() - time <= eventTimeout) {
					try {
						if (EventsDaemon.getInstance().isActive(e.getIdEventType(), b.getIdBed())) {
							return new CallResult(sa, request, SUCCESS);	
						}
					} catch (NullPointerException npe) {
						LOG.error("waitEvent", npe);
					}
					Thread.sleep(300);
				}
				LOG.error("[{}:{}:{}] Timeout waiting for [{}]", request, sipAddress, sa, e);
				alarm(String.format("Tempo excedido aguardando %s", e));
				return new CallResult(sa, request, FAILED);
			} catch (Exception e) {
				LOG.error("call", e);
			} finally {
				try { esl.shutdown(); esl = null; } catch (Exception e) {}
			}
			return null;
		}		
	}
	
	private class UDPServer implements Runnable {		
		private boolean running = true;
		private List<CallResult> immediateSendList = new ArrayList<CallResult>();
		private List<String> pendingCommands = new ArrayList<String>();
		
		@Override
		public void run() {			
			LOG.info("Thread enter");
			uptime = System.currentTimeMillis();
			try {		            
				Selector selector = Selector.open();
				DatagramChannel channel = DatagramChannel.open();
				InetSocketAddress isa = new InetSocketAddress(port);
				channel.socket().bind(isa);
				channel.configureBlocking(false);
				SelectionKey k = channel.register(selector, SelectionKey.OP_READ);
				// clientKey.attach(new Con());
				alarm("Servidor UDP ativo na porta " + port, false, AlarmTypes.IFACE_SH);
				while (running) {
					try {
						selector.select(POLL_TIMEOUT);
						Iterator<SelectionKey> selectedKeys = selector.selectedKeys().iterator();
						while (selectedKeys.hasNext()) {
							try {
								SelectionKey key = (SelectionKey) selectedKeys.next();
								selectedKeys.remove();

								if (!key.isValid()) {
									continue;
								}

								if (key.isReadable()) {
									Future<CallResult> f = read(key);
									if (f != null) pending.add(f); 
								} else if (key.isWritable()) {
									write(key);
								} 
							} catch (Exception e) {
								LOG.error("selector switch", e);
							}
						}
						if (immediateSendList.size() > 0) {
							k.interestOps(SelectionKey.OP_WRITE);
						} else {
							for (Future<CallResult> f : pending) {
								if (f.isDone()) k.interestOps(SelectionKey.OP_WRITE);
								break;
							}
						}
					} catch (Exception e) {
						LOG.error("main loop", e);
					}
				}
			} catch (Exception e) {
				lastError = e.getMessage();
				alarm(String.format("Falha ao ativar servidor UDP na porta %d {%s}", port, lastError), true, AlarmTypes.IFACE_SH);
				LOG.error("Fatal", e);
			}				
			LOG.info("Thread exit");
			running = false;
		}
		public void terminate() {running = false;}
		
		private Future<CallResult> read(SelectionKey key) throws IOException {
			DatagramChannel chan = (DatagramChannel)key.channel();
			ByteBuffer request = ByteBuffer.allocate(BUF_SZ);
			SocketAddress sa = chan.receive(request);
			byte[] buffer = new byte[request.position()];
			request.flip();
			request.get(buffer,0, buffer.length);
			String command = new String(buffer, StandardCharsets.UTF_8);
			lastRequest = System.currentTimeMillis();
			requests++;
			try {
				InetSocketAddress inetAddr = (InetSocketAddress) sa;
				String address = inetAddr.getAddress().getHostAddress();
				for (Line l : HexDump.chunks(0, buffer, 16)) {
					LOG.debug("[{}:{}]: RX {}", address, inetAddr.getPort(), l.getLn(16));
				}
				if (!pattern.matcher(address).matches()) {
					alarm(String.format("Endereço bloqueado {%s} (%s)", address, command));
					return null;
				} 
				String[] args = command.split("/");
				if (args.length != 3 || !args[0].equals(PREFIX)) {
					alarm(String.format("Comando incorreto {%s}", command));
					return null;
				}
								
				if (pendingCommands.contains(command)) {
					alarm(String.format("Solicitação duplicada: {%s}", command));
					immediateSendList.add(new CallResult(sa, command, FAILED));
					return null;
				} 
				
				RaulandCall call = new RaulandCall(command, sa);
				if (call.valid) {
					if (verifyEvent && EventsDaemon.getInstance().isActive(call.e.getIdEventType(),  call.b.getIdBed())) {
						LOG.warn("Evento [{}] já ativo no leito [{}]", call.e, call.b);
						immediateSendList.add(new CallResult(sa, command, SUCCESS));
						return null;
					} else {
						pendingCommands.add(command);
						LOG.debug("ADDED {}: {}",command, pendingCommands);
						return executor.submit(call);
					}
				}
				
				alarm(call.error);
				immediateSendList.add(new CallResult(sa, command, FAILED));
				return null;
			} catch (Exception e) {
				LOG.error("read", e);
				return null;
			} finally {
				try { key.interestOps(SelectionKey.OP_READ);} catch (Exception e) { }				
			}
		}

		private void write(SelectionKey key) throws IOException {
			DatagramChannel chan = (DatagramChannel)key.channel();

			for (CallResult cs : immediateSendList) {
				write(chan, cs);
			}
			immediateSendList.clear();
			
			Iterator<Future<CallResult>> it = pending.iterator();
			while (it.hasNext()) {
				Future<CallResult> f = it.next();
				if (!f.isDone()) continue;		
				CallResult cs = null;
				try { cs = f.get(); } catch (Exception e) { }
				if (cs != null) {
					write(chan, cs);
					pendingCommands.remove(cs.req);
					LOG.debug("REMOVED {}: {}", cs.req, pendingCommands);
				}
				it.remove();
			}
			key.interestOps(SelectionKey.OP_READ);
		}
		
		private void write(DatagramChannel chan, CallResult cs) throws IOException {
			String payload = String.format("%s/%s", cs.req, ignoreErrors ? SUCCESS : cs.resp);
			ByteBuffer buf = Charset.forName( "UTF-8" ).newEncoder().encode(CharBuffer.wrap(payload)); 
			InetSocketAddress inetAddr = (InetSocketAddress) cs.sa;
			String address = inetAddr.getAddress().getHostAddress();
			for (Line l : HexDump.chunks(0, buf.array(), 16)) {
				LOG.debug("[{}:{}]: TX {}", address, inetAddr.getPort(), l.getLn(16));
			}
			chan.send(buf, cs.sa);
		}
	}

	private int port = 0;
	private Pattern pattern = Pattern.compile(".*");
	private int eventTimeout = 0;
	private int callTimeout = 5000;
	private Thread thread;
	private UDPServer server;
	private ExecutorService executor;	
	private long uptime, lastRequest, lastResponse;
	private int requests, responses, timeouts, errors;
	private boolean ignoreErrors;
	private boolean verifyEvent;	
	private String lastError;
	private List<Future<CallResult>> pending = new ArrayList<Future<CallResult>>();
	
	private SmartHospitalityDaemon() { 
		updateSettings();
	}

	private void alarm(String error, boolean alarm, AlarmTypes type) {
		LOG.error(error);
		Map<String,String> vars = new HashMap<String,String>();
		vars.put("$error", error);
		AlarmEmail ae = new AlarmEmail(type);
		AlarmsDaemon.getInstance().alarm(ae, alarm, vars);
		if (alarm) errors ++;		
	}
	
	private void alarm(String error) {
		alarm(error, true, AlarmTypes.SH_MESSAGE);
	}
	
	public void updateSettings() {
		int newPort = -1;
		try {newPort = Integer.parseInt(Config.get("smarthospitality.port"));} catch (Exception e) {}
		try {eventTimeout = Integer.parseInt(Config.get("smarthospitality.eventTimeout")) * 1000;} catch (Exception e) {}
		try {pattern = Pattern.compile(Config.get("smarthospitality.whiteList"));} catch (Exception e) {}
		try {callTimeout = Integer.parseInt(Config.get("smarthospitality.callTimeout")) * 1000;} catch (Exception e) {}
		ignoreErrors = "true".equals(Config.get("smarthospitality.ignoreErrors"));
		verifyEvent = "true".equals(Config.get("smarthospitality.verifyEvent"));
		if (newPort == port) return;
		port = newPort;
		if (thread != null) {
			try {
				server.terminate();
				thread.join();
			} catch (Exception e) {
				LOG.error("updateSettings", e);
			}
		}
		
		if (executor != null) {
			try { executor.shutdownNow(); }  catch (Exception e) { }
		}
		executor = Executors.newCachedThreadPool();
		
		uptime = requests = responses = timeouts = errors = 0;
		lastResponse = lastRequest = 0;
		lastError = null;
		
		server = new UDPServer();
		thread = new Thread(server);
		thread.setDaemon(true);
		thread.setName("UDP Server");
		thread.start();		
	}

	public ModelData getMonitorData() {
		BaseModel m = new BaseModel();
		if (thread == null || !server.running) {
			m.set("running", false);
			m.set("last_error", lastError);
		} else {
			m.set("running", true);
			m.set("uptime", uptime == 0 ? "" : Tools.formatElapsedTime(System.currentTimeMillis() - uptime));
			m.set("last_request", lastRequest == 0 ? "" : SDF.format(new Date(lastRequest)));
			m.set("last_response", lastResponse == 0 ? "" : SDF.format(new Date(lastResponse)));
			m.set("requests", requests);
			m.set("responses", responses);
			m.set("timeouts", timeouts);
			m.set("errors", errors);
		}
		return m;
	}	
}
