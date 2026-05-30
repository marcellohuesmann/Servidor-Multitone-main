package com.sh.multitone.server.daemons;

import gnu.io.SerialPort;

import java.io.IOException;
import java.lang.reflect.Type;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Timer;
import java.util.TimerTask;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.extjs.gxt.ui.client.data.BaseModel;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.sh.multitone.server.ApiServlet;
import com.sh.multitone.server.SystemBootstrap;
import com.sh.multitone.server.daemons.TapDaemon.TapLogInfo;
import com.sh.multitone.server.rauland.MarqueeControllerProtocol;
import com.sh.multitone.server.rauland.MarqueeControllerProtocol.MarqueeControllerListener;
import com.sh.multitone.server.rauland.RtlsPushServer;
import com.sh.multitone.server.rauland.RtlsWebService;
import com.sh.multitone.server.rauland.TapPagingTerminalProtocol;
import com.sh.multitone.server.rauland.TapPagingTerminalProtocol.TapPagingTerminalListener;
import com.sh.multitone.server.rauland.TapRemoteEntryDeviceProtocol;
import com.sh.multitone.server.rauland.TapRemoteEntryDeviceProtocol.TapRemoteEntryDeviceListener;
import com.sh.multitone.server.rauland.TapRemoteEntryDeviceProtocol.TapRequest;
import com.sh.multitone.server.rfid.CardReaderProtocol;
import com.sh.multitone.server.rfid.CardReaderProtocol.ReaderProtocolListener;
import com.sh.multitone.server.spectralink.Spectralink;
import com.sh.multitone.server.spectralink.Spectralink.SpectralinkSessionHandler;
import com.sh.multitone.server.spectralink.manager.SpectralinkTaskManager;
import com.sh.multitone.server.transports.AbstractProtocol;
import com.sh.multitone.server.transports.AbstractTransport;
import com.sh.multitone.server.transports.NioClientManager;
import com.sh.multitone.server.transports.NioClientTransport;
import com.sh.multitone.server.transports.NioServerTransport;
import com.sh.multitone.server.transports.PdsClientTransport;
import com.sh.multitone.server.transports.PdsServerTransport;
import com.sh.multitone.server.transports.SerialTransport;
import com.sh.multitone.server.util.AlarmConnectionEmail;
import com.sh.multitone.server.util.AlarmEmail;
import com.sh.multitone.server.util.Config;
import com.sh.multitone.server.util.DbUtils;
import com.sh.multitone.server.util.Tools;
import com.sh.multitone.shared.Alarm.AlarmTypes;
import com.sh.multitone.shared.Badge;
import com.sh.multitone.shared.Bed;
import com.sh.multitone.shared.Card;
import com.sh.multitone.shared.Card.ExitReasons;
import com.sh.multitone.shared.EventType;
import com.sh.multitone.shared.EventType.EventSources;
import com.sh.multitone.shared.EventType.ServiceEvents;
import com.sh.multitone.shared.MarqueeControllerInterface;
import com.sh.multitone.shared.MetaException;
import com.sh.multitone.shared.MvIntegration;
import com.sh.multitone.shared.MvIntegration.IntegrationStep;
import com.sh.multitone.shared.Reader;
import com.sh.multitone.shared.ReaderInterface;
import com.sh.multitone.shared.SystemMonitor;
import com.sh.multitone.shared.TapPagingTerminalInterface;
import com.sh.multitone.shared.TapQueue;
import com.sh.multitone.shared.TapRemoteEntryInterface;

public class InterfacesDaemon implements TapPagingTerminalListener, TapRemoteEntryDeviceListener, SpectralinkSessionHandler, ReaderProtocolListener, MarqueeControllerListener {
	private static final Logger LOG = LoggerFactory.getLogger(InterfacesDaemon.class.getName());
	private static final SimpleDateFormat SDF = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss");
	private static final long CARD_CHECK_INTERVAL = 1000;
	private static final String HALLWAY = "Hallway";
	private static InterfacesDaemon instance;

	private NioClientManager clientManager;
	private Thread nioThread;
	private TimerTask taskCheckCardTimeout;
	private DailyRunnerDaemon maintenance;

	private int maintenanceHour;
	private long heartBeatInterval;
	private long heartBeatTimeout;
	private int tapTtl;
	private String tapPrefix;
	private long maxPresenceTime;
	private long doubleReadInterval;
	private boolean useNameAsBadgeID;
	private boolean useRtlsBadgePool;

	public static int tapDelay;

	private AlarmEmail alarmMessageNotSent;
	private AlarmConnectionEmail alarmSpectralink;
	private AlarmEmail alarmExitTimeout;
	private AlarmEmail alarmDoubleEntry;
	private AlarmEmail alarmInvalidCard;
	private AlarmEmail alarmInvalidTap;
	private AlarmEmail alarmInvalidSip;
	private AlarmEmail alarmPoolExhausted;
	private AlarmEmail alarmInvalidMarquee;

	private List<TapPagingTerminalProtocol> ptList = new ArrayList<TapPagingTerminalProtocol>();
	private List<CardReaderProtocol> crList = new ArrayList<CardReaderProtocol>();
	private List<MarqueeControllerProtocol> mcList = new ArrayList<MarqueeControllerProtocol>();
	private TapRemoteEntryDeviceProtocol reProtocol;

	private Map<Integer, Reader> readers = new LinkedHashMap<Integer, Reader>();
	private Map<Integer, Card> cards = new LinkedHashMap<Integer, Card>();
	private Map<Integer, Badge> badges = new LinkedHashMap<Integer, Badge>();
	private Map<Integer, Bed> beds = new LinkedHashMap<Integer, Bed>();
	private Map<Integer, EventType> eventTypes = new LinkedHashMap<Integer, EventType>();

	private InterfacesDaemon() { 
		try {
			long reconnectInterval = Long.parseLong(Config.get("interfaces.reconnectInterval")) * 1000; 
			clientManager = new NioClientManager(reconnectInterval);	

			nioThread = new Thread(clientManager);
			nioThread.setDaemon(true);
			nioThread.start();

			taskCheckCardTimeout = new TimerTask() {			
				@Override
				public void run() {
					synchronized(cards) {
						EventsDaemon eventsDaemon = EventsDaemon.getInstance();
						long now = System.currentTimeMillis();
						for(Iterator<Map.Entry<Integer, Card>> it = cards.entrySet().iterator(); it.hasNext(); ) {
							Map.Entry<Integer, Card> entry = it.next();
							Card c = entry.getValue();
							if (maxPresenceTime > 0 && now - c.getTime() >= maxPresenceTime) {
								Map<String,String> vars = new HashMap<String,String>();
								vars.put("$card", c.toString());
								Reader reader = readers.get(c.getIdReader());
								vars.put("$reader", reader.getReader());
								AlarmsDaemon.getInstance().alarm(alarmExitTimeout, true, vars);
								
								if (c.getBadge() != null) deallocateBadge(c.getBadge().getIdBadge());
								eventsDaemon.cardExit(c, reader, ExitReasons.TIMEOUT);
								LOG.info(c + ": EXIT TIMEOUT FROM " + readers.get(c.getIdReader()).getReader());
								it.remove();
							}
						}			
					}
				}
			};

			updateSettings();

			if (SystemBootstrap.settings.isTapTransmitter()) createRemoteEntryProtocol();
			if (SystemBootstrap.settings.isRaulandTap()) createPagingTerminalProtocol();
			if (SystemBootstrap.settings.isRaulandMarquee()) createMarqueeControllers();
			if (SystemBootstrap.settings.isRfid()) {
				createReaders();
				Timer timer = new Timer(true);
				timer.scheduleAtFixedRate(taskCheckCardTimeout, 0, CARD_CHECK_INTERVAL);
			}
			reloadEventTypes();
			reloadBeds();
			if (SystemBootstrap.settings.isRaulandRtls()) reloadBadges();
			if (SystemBootstrap.settings.isSpectralink()) Spectralink.getInstance().setSessionHandler(this);

			maintenance = new DailyRunnerDaemon(maintenanceHour, new Runnable() {
				@Override
				public void run() { 
					try {
						Maintenance.doMaintenance();
					} catch(Exception e) {
						LOG.error("Maintenance", e);
					}
				}
			}, "maintenance");
			maintenance.start();
		} catch (IOException e) {
			LOG.error("InterfacesController", e);
		}
	}

	public static InterfacesDaemon getInstance() { return instance; }
	public static boolean createInstance() {
		if (instance != null)
			return false;
		instance = new InterfacesDaemon();
		return instance.clientManager != null;
	}

	public static void shutdown() {
		if (instance == null) return;
		for (TapPagingTerminalProtocol ptProtocol : instance.ptList) {
			instance.shutdownInterface(ptProtocol);
		}
		for (CardReaderProtocol crProtocol : instance.crList) {
			instance.shutdownInterface(crProtocol);
		}
		instance.shutdownInterface(instance.reProtocol);
		if (SystemBootstrap.settings.isRfid()) instance.taskCheckCardTimeout.cancel();		
		instance.clientManager.terminate();
		instance.maintenance.stop();
		try {
			instance.nioThread.join();
			LOG.info("NioClientManager thread stopped");
		} catch (InterruptedException e) {
			LOG.error("Shutdown", e);
		}
	}

	public void updateSettings() {
		heartBeatInterval = Long.parseLong(Config.get("interfaces.heartBeatInterval")) * 1000;
		heartBeatTimeout = Long.parseLong(Config.get("interfaces.heartBeatTimeout")) * 1000;
		tapTtl = Integer.parseInt(Config.get("tap.re.ttl"));
		tapPrefix = Config.get("tap.re.prefix");
		tapDelay = Integer.parseInt(Config.get("tap.delay")) * 1000;
		long reconnectInterval = Long.parseLong(Config.get("interfaces.reconnectInterval")) * 1000; 
		clientManager.setReconnectInterval(reconnectInterval);
		maxPresenceTime = Long.parseLong(Config.get("readers.maxPresenceTime")) * 60 * 1000;
		doubleReadInterval = Long.parseLong(Config.get("readers.doubleReadInterval")) * 1000;
		useNameAsBadgeID = Boolean.parseBoolean(Config.get("rbi.useNameAsBadgeID"));
		useRtlsBadgePool = Boolean.parseBoolean(Config.get("rbi.useRtlsBadgePool"));

		if (reProtocol != null) {
			reProtocol.getTransport().setUserData(new AlarmConnectionEmail(AlarmTypes.IFACE_TRANSMITTER));
		}
		for (TapPagingTerminalProtocol ptProtocol : ptList) {
			ptProtocol.getTransport().setUserData(new AlarmConnectionEmail(AlarmTypes.IFACE_TAP));
		}
		for (CardReaderProtocol crProtocol : crList) {
			crProtocol.getTransport().setUserData(new AlarmConnectionEmail(AlarmTypes.IFACE_READER));
		}
		for (MarqueeControllerProtocol mcProtocol : mcList) {
			mcProtocol.getTransport().setUserData(new AlarmConnectionEmail(AlarmTypes.IFACE_MC));
		}

		alarmMessageNotSent = new AlarmEmail(AlarmTypes.MESSAGE_ERROR);
		alarmSpectralink = new AlarmConnectionEmail(AlarmTypes.IFACE_SL);			
		alarmExitTimeout = new AlarmEmail(AlarmTypes.EXIT_TIMEOUT);
		alarmDoubleEntry = new AlarmEmail(AlarmTypes.DOUBLE_ENTRY);
		alarmInvalidCard = new AlarmEmail(AlarmTypes.INVALID_CARD);
		alarmInvalidTap = new AlarmEmail(AlarmTypes.INVALID_TAP);
		alarmInvalidSip = new AlarmEmail(AlarmTypes.INVALID_SIP);
		alarmPoolExhausted = new AlarmEmail(AlarmTypes.POOL_EXHAUSTED);
		alarmInvalidMarquee = new AlarmEmail(AlarmTypes.INVALID_MC);

		maintenanceHour = Integer.parseInt(Config.get("maintenance.time"));
		if (maintenance != null) {
			if (maintenance.getHour() != maintenanceHour) {
				maintenance.stop();
				maintenance.setHour(maintenanceHour);
				maintenance.start();
			}
		}

		if (SystemBootstrap.settings.isHl7()) {
			HL7Daemon hl7 = HL7Daemon.getInstance();
			if (hl7 == null) return;
			int port = Integer.parseInt(Config.get("hl7.serverPort"));
			if (hl7.getPort() != port) {
				HL7Daemon.shutdown();
				HL7Daemon.createInstance();
			}
		}

		if (SystemBootstrap.settings.isRaulandRtls()) {
			RtlsPushServer pushServer = RtlsPushServer.getInstance();
			if (pushServer == null) return;
			int port = Integer.parseInt(Config.get("rbi.port"));
			if (pushServer.getPort() != port) {
				RtlsPushServer.shutdown();
				RtlsPushServer.createInstance();
			} else {
				pushServer.updateSettings();
			}
		}		
	}


	public void reloadTapPagingTerminal() {
		if (!SystemBootstrap.settings.isRaulandTap()) return;

		for (TapPagingTerminalProtocol ptProtocol : ptList) {
			shutdownInterface(ptProtocol);
		}
		ptList.clear();

		createPagingTerminalProtocol();		
	}


	public void reloadTapRemoteEntry() {
		if (!SystemBootstrap.settings.isTapTransmitter()) return;

		shutdownInterface(reProtocol);
		createRemoteEntryProtocol();
	}

	public void reloadReaderInterfaces() {
		if (!SystemBootstrap.settings.isRfid()) return;

		for (CardReaderProtocol crProtocol : crList) {
			shutdownInterface(crProtocol);
		}
		crList.clear();	

		createReaders();
	}

	public void reloadMarqueeInterfaces() {
		if (!SystemBootstrap.settings.isRaulandMarquee()) return;

		for (MarqueeControllerProtocol mcProtocol : mcList) {
			shutdownInterface(mcProtocol);
		}
		mcList.clear();	

		createMarqueeControllers();
	}

	private boolean createRemoteEntryProtocol() {
		try {
			String parameters = Config.get("tap.re.settings");
			String[] args = parameters.split(",");
			if (args.length == 4) {
				String label = args[0];
				int flags = Integer.parseInt(args[1]);
				String ip = args[2];
				int port = Integer.parseInt(args[3]);
				reProtocol = new TapRemoteEntryDeviceProtocol(label, flags, label, ip, port, clientManager, this);
				((PdsClientTransport) reProtocol.getTransport()).setHeartBeatInterval(heartBeatInterval);
				((PdsClientTransport) reProtocol.getTransport()).setHeartBeatTimeout(heartBeatTimeout);
				reProtocol.setTtl(tapTtl);
				reProtocol.setPrefix(tapPrefix);
				reProtocol.getTransport().setUserData(new AlarmConnectionEmail(AlarmTypes.IFACE_TRANSMITTER));
				return true;
			} else if (args.length == 5) {
				String label = args[0];
				int flags = Integer.parseInt(args[1]);
				String ip = args[2];
				int port = Integer.parseInt(args[3]);
				int readTimeout = Integer.parseInt(args[4]);
				reProtocol = new TapRemoteEntryDeviceProtocol(label, flags, ip, port, readTimeout, this);
				reProtocol.setTtl(tapTtl);
				reProtocol.setPrefix(tapPrefix);
				reProtocol.getTransport().setUserData(new AlarmConnectionEmail(AlarmTypes.IFACE_TRANSMITTER));
				return true;				
			} else if (args.length == 7){
				String label = args[0];
				int flags = Integer.parseInt(args[1]);
				String comm = args[2];
				int baud = Integer.parseInt(args[3]);
				int data = Integer.parseInt(args[4]);
				int parity = Integer.parseInt(args[5]);
				int stop = Integer.parseInt(args[6]);
				reProtocol = new TapRemoteEntryDeviceProtocol(label,flags, comm, baud, data, parity, stop, this);
				reProtocol.setTtl(tapTtl);
				reProtocol.setPrefix(tapPrefix);
				reProtocol.getTransport().setUserData(new AlarmConnectionEmail(AlarmTypes.IFACE_TRANSMITTER));
				return ((SerialTransport) reProtocol.getTransport()).isPortOpened();
			} else {
				LOG.error("Invalid Remote Entry Protocol parameters: {}", parameters);
				return false;
			}
		} catch (Exception e) {
			LOG.error("createRemoteEntryProtocol", e);
		}
		return false;
	}

	private void createPagingTerminalProtocol() {
		Connection con = Tools.getConnection();
		Statement s = null;
		ResultSet r = null;
		String q = "";

		try {
			q = "SELECT * FROM tap_interfaces"; 
			LOG.info(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			while (r.next()) {
				String label = r.getInt("id_interface") + ":" + r.getString("interface");
				String settings = r.getString("settings");
				String pager = r.getString("pager");
				String[] args = settings.split(",");
				if (args.length == 3) {
					int flags = Integer.parseInt(args[0]);
					String ip = args[1];
					int port = Integer.parseInt(args[2]);
					TapPagingTerminalProtocol ptProtocol = new TapPagingTerminalProtocol(label, flags, label, ip, port, clientManager, this);
					((PdsClientTransport) ptProtocol.getTransport()).setHeartBeatInterval(heartBeatInterval);
					((PdsClientTransport) ptProtocol.getTransport()).setHeartBeatTimeout(heartBeatTimeout);
					ptProtocol.getTransport().setUserData(new AlarmConnectionEmail(AlarmTypes.IFACE_TAP));
					ptProtocol.setPager(pager);
					ptList.add(ptProtocol);
				} else if (args.length == 4) {
					int flags = Integer.parseInt(args[0]);
					String ip = args[1];
					int port = Integer.parseInt(args[2]);
					int readTimeout = Integer.parseInt(args[3]);
					TapPagingTerminalProtocol ptProtocol = new TapPagingTerminalProtocol(label, flags, ip, port, readTimeout, this);
					ptProtocol.getTransport().setUserData(new AlarmConnectionEmail(AlarmTypes.IFACE_TAP));
					ptProtocol.setPager(pager);
					ptList.add(ptProtocol);
				} else if (args.length == 6){
					int flags = Integer.parseInt(args[0]);
					String comm = args[1];
					int baud = Integer.parseInt(args[2]);
					int data = Integer.parseInt(args[3]);
					int parity = Integer.parseInt(args[4]);
					int stop = Integer.parseInt(args[5]);
					TapPagingTerminalProtocol ptProtocol = new TapPagingTerminalProtocol(label,flags, comm, baud, data, parity, stop, this);
					ptProtocol.getTransport().setUserData(new AlarmConnectionEmail(AlarmTypes.IFACE_TAP));
					ptProtocol.setPager(pager);
					ptList.add(ptProtocol);
				} else {
					LOG.error("Invalid settings: {}", settings);
				}				
			}			
		} catch (Exception e) {
			LOG.error("", e);
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}						
	}

	private void createReaders() {
		Connection con = Tools.getConnection();
		Statement s = null;
		ResultSet r = null;
		String q = "";

		try {
			q = "SELECT * FROM reader_interfaces"; 
			LOG.info(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			readers.clear();
			while (r.next()) {
				String label = r.getInt("id_interface") + ":" + r.getString("interface");
				String settings = r.getString("settings");
				String[] args = settings.split(",");
				if (args.length == 2) {
					String ip = args[0];
					int port = Integer.parseInt(args[1]);
					CardReaderProtocol crProtocol = new CardReaderProtocol(label, label, ip, port, clientManager, this);
					((PdsClientTransport) crProtocol.getTransport()).setHeartBeatInterval(heartBeatInterval);
					((PdsClientTransport) crProtocol.getTransport()).setHeartBeatTimeout(heartBeatTimeout);
					crProtocol.getTransport().setUserData(new AlarmConnectionEmail(AlarmTypes.IFACE_READER));
					crProtocol.setId(r.getInt("id_interface"));
					loadReaders(crProtocol, con);
					crList.add(crProtocol);
				} else if (args.length == 3) {
					String ip = args[0];
					int port = Integer.parseInt(args[1]);
					int readTimeout = Integer.parseInt(args[2]);
					CardReaderProtocol crProtocol = new CardReaderProtocol(label, ip, port, readTimeout, this);
					crProtocol.getTransport().setUserData(new AlarmConnectionEmail(AlarmTypes.IFACE_READER));
					crProtocol.setId(r.getInt("id_interface"));
					loadReaders(crProtocol, con);
					crList.add(crProtocol);
				} else if (args.length == 5) {
					String comm = args[0];
					int baud = Integer.parseInt(args[1]);
					int data = Integer.parseInt(args[2]);
					int parity = Integer.parseInt(args[3]);
					int stop = Integer.parseInt(args[4]);
					CardReaderProtocol crProtocol = new CardReaderProtocol(label, comm, baud, data, parity, stop, this);
					crProtocol.getTransport().setUserData(new AlarmConnectionEmail(AlarmTypes.IFACE_READER));
					crProtocol.setId(r.getInt("id_interface"));
					loadReaders(crProtocol, con);
					crList.add(crProtocol);
				} else {
					LOG.error("Invalid settings: {}", settings);
				}
			}			
		} catch (Exception e) {
			LOG.error("", e);
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}						
	}

	private void loadReaders(CardReaderProtocol iface, Connection con) throws SQLException {
		Statement s = null;
		ResultSet r = null;
		String q = "";

		try {
			q = "SELECT * FROM view_readers WHERE id_interface=" + iface.getId(); 
			LOG.info(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			while (r.next()) {
				Reader reader = new Reader();
				reader.setIdReader(r.getInt("id_reader"));
				reader.setIdInterface(r.getInt("id_interface"));
				reader.setAddress(r.getInt("address"));
				reader.setReader(r.getString("interface") + "/" + r.getString("reader"));
				reader.setRauland(r.getString("rauland"));
				iface.getReaders().put(reader.getIdReader(), reader);
				iface.getAddresses().put(reader.getAddress(), reader);
				readers.put(reader.getIdReader(), reader);
			}
		} finally {
			if (s != null) {try {s.close();} catch(SQLException se) {};s = null;}
			if (r != null) {try {r.close();} catch(SQLException se) {};r = null;}
		}		
	}

	private void createMarqueeControllers() {
		Connection con = Tools.getConnection();
		Statement s = null;
		ResultSet r = null;
		String q = "";

		try {
			q = "SELECT * FROM mc_interfaces"; 
			LOG.info(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			mcList.clear();
			while (r.next()) {
				String label = r.getInt("id_mc_interface") + ":" + r.getString("mc_interface");
				String settings = r.getString("settings");
				String[] args = settings.split(",");
				if (args.length == 2) {
					String ip = args[0];
					int port = Integer.parseInt(args[1]);
					MarqueeControllerProtocol mcProtocol = new MarqueeControllerProtocol(label, label, ip, port, clientManager, this);
					((PdsClientTransport) mcProtocol.getTransport()).setHeartBeatInterval(heartBeatInterval);
					((PdsClientTransport) mcProtocol.getTransport()).setHeartBeatTimeout(heartBeatTimeout);
					mcProtocol.getTransport().setUserData(new AlarmConnectionEmail(AlarmTypes.IFACE_MC));
					mcList.add(mcProtocol);
				} else if (args.length == 3) {
					String ip = args[0];
					int port = Integer.parseInt(args[1]);
					int readTimeout = Integer.parseInt(args[2]);
					MarqueeControllerProtocol mcProtocol = new MarqueeControllerProtocol(label, ip, port, readTimeout, this);
					mcProtocol.getTransport().setUserData(new AlarmConnectionEmail(AlarmTypes.IFACE_MC));
					mcList.add(mcProtocol);
				} else if (args.length == 5) {
					String comm = args[0];
					int baud = Integer.parseInt(args[1]);
					int data = Integer.parseInt(args[2]);
					int parity = Integer.parseInt(args[3]);
					int stop = Integer.parseInt(args[4]);
					MarqueeControllerProtocol mcProtocol = new MarqueeControllerProtocol(label, comm, baud, data, parity, stop, this);
					mcProtocol.getTransport().setUserData(new AlarmConnectionEmail(AlarmTypes.IFACE_MC));
					mcList.add(mcProtocol);
				} else {
					LOG.error("Invalid settings: {}", settings);
				}
			}			
		} catch (Exception e) {
			LOG.error("", e);
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}						
	}

	private void shutdownInterface(AbstractProtocol protocol) {
		if (protocol == null) return;

		AbstractTransport transport = protocol.getTransport();
		if (transport instanceof NioClientTransport) {
			clientManager.removeClient((NioClientTransport) transport);					
		} else if (transport instanceof SerialTransport) {
			( (SerialTransport) transport).close();
		} else if (transport instanceof PdsServerTransport) {
			( (PdsServerTransport) transport).close();
		}
	}

	public List<String> getSerialPorts() {
		return SerialTransport.getSerialPorts();
	}

	public void reloadEventTypes() {
		Connection con = Tools.getConnection();
		Statement s = null;
		ResultSet r = null;
		String q = "";

		try {
			q = "SELECT * FROM event_types ORDER BY id_event_type"; 
			LOG.info(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			eventTypes.clear();

			while (r.next()) {
				EventType eventType = new EventType();
				eventType.setIdEventType(r.getInt("id_event_type"));
				eventType.setEventType(r.getString("event_type").trim());
				eventType.setIdRauland(r.getString("r4"));
				eventType.setBackground(r.getString("background"));
				eventType.setColor(r.getString("color"));
				eventType.setPriority(r.getInt("priority"));
				eventType.setExtension(r.getString("extension"));
				eventType.setIdMvEvent((Integer) r.getObject("id_mv_event"));
				eventType.setIdEventCategory(r.getInt("id_event_category"));
				eventType.setHl7(r.getString("hl7"));
				eventType.setTimeout((Integer) r.getObject("timeout"));
				eventType.setSmartHospitality(r.getString("smart_hospitality"));
				eventType.setR5kDtmf(r.getString("r5k_dtmf"));
				eventTypes.put(eventType.getIdEventType(), eventType);
			}
		} catch (Exception e) {
			LOG.error("", e);			
		} finally {
			if (s != null) {try {s.close();} catch(SQLException se) {};s = null;}
			if (r != null) {try {r.close();} catch(SQLException se) {};r = null;}
		}		
	}

	public void reloadBeds() {
		Connection con = Tools.getConnection();
		Statement s = null;
		ResultSet r = null;
		String q = "";

		try {
			q = "SELECT * FROM view_beds";						
			LOG.info(q);
			s = con.createStatement();
			r = s.executeQuery(q);
			SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
			beds.clear();
			Gson gson = new Gson();
			while (r.next()) {
				Bed b = new Bed();
				b.setIdBuilding(r.getInt("id_building"));
				b.setBuilding(r.getString("building"));
				b.setIdWing(r.getInt("id_wing"));
				b.setWing(r.getString("wing"));
				b.setIdRoom(r.getInt("id_room"));
				b.setRoom(r.getString("room"));
				b.setIdBed(r.getInt("id_bed"));
				b.setBed(r.getString("bed"));
				b.setBeds(r.getInt("beds"));
				b.setIdRauland(r.getString("r4"));
				b.setIdRaulandRoom(r.getString("r4_room"));
				b.setIdRaulandWing(r.getString("r4_wing"));
				b.setExtension(r.getString("extension"));
				b.setIdMv(r.getString("id_mv_bed"));
				b.setIdReader((Integer) r.getObject("id_reader"));
				b.setR5Ext(r.getString("r5_ext"));
				b.setR5ExtRoom(r.getString("r5_ext_room"));
				b.setR5ExtWing(r.getString("r5_ext_wing"));
				b.setSmartHospitality(r.getString("smart_hospitality"));
				b.setTransportMaxTime(r.getInt("transport_max_time"));
				b.setSurgicalCenterId(r.getInt("id_surgical_center"));
				
				MvIntegration mi = b.getMvIntegration();
				mi.setServiceId((Integer) r.getObject("id_service"));
				mi.setPatientName(r.getString("patient_name"));
				String bd = r.getString("birth_date");
				if (bd != null) { b.getMvIntegration().setPatientBirthDate(sdf.parse(bd)); }

				mi.setMvId(r.getString("id_mv"));
				mi.setStatus(r.getString("state"));
				mi.setCleaningType(r.getString("c_state"));
				Type type = new TypeToken<List<IntegrationStep>>(){}.getType();
				List<IntegrationStep> list = null;
				try { list = gson.fromJson(r.getString("operations"), type); } catch (Exception e) { }
				mi.setOperations(list);

				mi.setLastMvId(r.getString("last_id_mv"));
				mi.setLastStatus(r.getString("last_state"));
				mi.setLastCleaningType(r.getString("last_c_state"));
				list = null;
				try { list = gson.fromJson(r.getString("last_operations"), type); } catch (Exception e) { }
				mi.setLastOperations(list);

				beds.put(b.getIdBed(), b);
			}			
		} catch (Exception e) {
			LOG.error("", e);
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}						
	}

	public synchronized void reloadBadges() {
		if (!SystemBootstrap.settings.isRaulandRtls()) return;

		Connection con = Tools.getConnection();
		Statement s = null;
		ResultSet r = null;
		String q = "";

		try {
			q = "SELECT * FROM badges";						
			LOG.info(q);
			s = con.createStatement();
			r = s.executeQuery(q);

			badges.clear();
			while (r.next()) {
				Badge b = new Badge();
				b.setIdBadge(r.getInt("id_badge"));
				b.setBadge(r.getLong("badge"));
				b.setBadgeName(r.getString("badge_name"));
				badges.put(b.getIdBadge(), b);
			}			
		} catch (Exception e) {
			LOG.error("", e);
		} finally {
			DbUtils.closeQuietly(con, s, r);
		}						
	}

	public synchronized Badge allocateBadge(String card, String reader, Integer badgeId) {
		if (!SystemBootstrap.settings.isRaulandRtls()) return null;

		for (Badge b : badges.values()) {
			if (!b.isAllocated() && (badgeId == null || badgeId.equals(b.getIdBadge()))) {
				LOG.info("Badge ALLOCATION: {} = {}@{}", b, card, reader);
				b.setAllocated(true);
				LOG.info("POOL: {}/{} badges allocated", getAllocatedBadges(), badges.size());
				return b;
			}
		}
		LOG.error("Badge ALLOCATION failed: {}@{}", card, reader);
		Map<String, String> vars = new HashMap<String, String>();
		vars.put("$card", card);
		vars.put("$reader", reader);
		
		AlarmsDaemon.getInstance().alarm(alarmPoolExhausted, true, vars);
		
		return null;
	}

	public synchronized void deallocateBadge(int id) {
		if (!SystemBootstrap.settings.isRaulandRtls()) return;

		Badge b = badges.get(id);
		if (b == null) {
			LOG.error("Badge DEALLOCATION failed: inexistent ID {}", id);
		} else {
			LOG.info("Badge DEALLOCATION: {}", b);
			b.setAllocated(false);
			LOG.info("POOL: {}/{} badges allocated", getAllocatedBadges(), badges.size());
		}
	}

	private int getAllocatedBadges() {
		int c = 0;
		for (Badge b : badges.values()) {
			if (b.isAllocated()) c++;
		}
		return c;
	}

	public SystemMonitor getMonitorData() {
		SystemMonitor tm = new SystemMonitor();
		if (SystemBootstrap.settings.isTapTransmitter()) {
			TapRemoteEntryInterface re = new TapRemoteEntryInterface();
			re.setInterface(reProtocol.getLabel());
			re.setTtl(reProtocol.getTtl());
			re.setPrefix(reProtocol.getPrefix());
			re.setLength(Integer.parseInt(Config.get("tap.re.maxAddressLength")));
			if (reProtocol.getTransport() instanceof SerialTransport) {
				SerialTransport st = (SerialTransport) reProtocol.getTransport();
				SerialPort sp = st.getPort();
				if (sp != null) {
					re.setSettings(sp.getBaudRate() + ":" + sp.getDataBits() + ":" + sp.getParity() + ":" + sp.getStopBits());
					re.setType(sp.getName());
				} else {
					re.setSettings("Falha na abertura da porta");
					re.setType("ERRO");
				}
			} else if (reProtocol.getTransport() instanceof PdsClientTransport) {
				PdsClientTransport pds = (PdsClientTransport) reProtocol.getTransport();
				re.setSettings(pds.getAddress() + ":" + pds.getPort());
				re.setType("TCP/IP Cliente");
			} else if (reProtocol.getTransport() instanceof PdsServerTransport) {
				PdsServerTransport pds = (PdsServerTransport) reProtocol.getTransport();
				re.setSettings(pds.getHost() + ":" + pds.getPort() + ":" + pds.getReadTimeout());
				re.setType("TCP/IP Servidor");
			}
			
			if (reProtocol.getTransport().isConnected()) {
				re.setUpTime(Tools.formatElapsedTime(System.currentTimeMillis() - reProtocol.getTransport().getConnectTime()));
				re.setMessageCount(reProtocol.getMessageCount());
				re.setErrorCount(reProtocol.getErrorCount());
				re.setTimeoutCount(reProtocol.getTimeoutCount());
				if (reProtocol.getLastMessageTime() > 0)
					re.setLastMessageTime(SDF.format(new Date(reProtocol.getLastMessageTime())));

			} else {
				re.setUpTime("");
				re.setLastError(reProtocol.getTransport().getLastError());
			}		
			tm.setTapRemoteEntry(re);

			List<TapQueue> queue = new ArrayList<TapQueue>();
			for (TapRequest r : reProtocol.getQueue()) {
				TapQueue q = new TapQueue();
				q.setSource(r.getSource());
				q.setAddress(r.getAddress());
				q.setMessage(r.getMessage());
				q.setTtl(r.getTtl());
				q.setTime(Tools.formatElapsedTime(System.currentTimeMillis() - r.getTime()));
				queue.add(q);
			}
			tm.setQueue(queue);				
		}


		if (SystemBootstrap.settings.isRaulandTap()) {
			List<TapPagingTerminalInterface> recPtList = new ArrayList<TapPagingTerminalInterface>();
			for (TapPagingTerminalProtocol ptProtocol : ptList) {
				TapPagingTerminalInterface pt = new TapPagingTerminalInterface();
				String args[] = ptProtocol.getLabel().split(":");
				pt.setIdInterface(Integer.parseInt(args[0]));
				pt.setInterface(args[1]);
				pt.setFlags(ptProtocol.getFlags());
				pt.setPager(ptProtocol.getPager());
				if (ptProtocol.getTransport() instanceof SerialTransport) {
					SerialTransport st = (SerialTransport) ptProtocol.getTransport();
					SerialPort sp = st.getPort();
					if (sp != null) {
						pt.setSettings(sp.getBaudRate() + ":" + sp.getDataBits() + ":" + sp.getParity() + ":" + sp.getStopBits());
						pt.setType(sp.getName());
					} else {
						pt.setSettings("Falha na abertura da porta");
						pt.setType("ERRO");
					}
				} else if (ptProtocol.getTransport() instanceof PdsClientTransport) {
					PdsClientTransport pds = (PdsClientTransport) ptProtocol.getTransport();
					pt.setSettings(pds.getAddress() + ":" + pds.getPort());
					pt.setType("TCP/IP Cliente");
				} else if (ptProtocol.getTransport() instanceof PdsServerTransport) {
					PdsServerTransport pds = (PdsServerTransport) ptProtocol.getTransport();
					pt.setSettings(pds.getHost() + ":" + pds.getPort() + ":" + pds.getReadTimeout());
					pt.setType("TCP/IP Servidor");
				}
				
				if (ptProtocol.getTransport().isConnected()) {
					pt.setUpTime(Tools.formatElapsedTime(System.currentTimeMillis() - ptProtocol.getTransport().getConnectTime()));
					pt.setMessageCount(ptProtocol.getMessageCount());
					pt.setErrorCount(ptProtocol.getErrorCount());
					pt.setTimeoutCount(ptProtocol.getTimeoutCount());
					if (ptProtocol.getLastMessageTime() > 0)
						pt.setLastMessageTime(SDF.format(new Date(ptProtocol.getLastMessageTime())));

				} else {
					pt.setUpTime("");
					pt.setLastError(ptProtocol.getTransport().getLastError());
				}

				recPtList.add(pt);
			}
			tm.setPagingTerminalList(recPtList);
		}

		if (SystemBootstrap.settings.isRaulandMarquee()) {
			List<MarqueeControllerInterface> marqueeList = new ArrayList<MarqueeControllerInterface>();
			for (MarqueeControllerProtocol mcProtocol : mcList) {
				MarqueeControllerInterface mi = new MarqueeControllerInterface();
				String args[] = mcProtocol.getLabel().split(":");
				mi.setIdInterface(Integer.parseInt(args[0]));
				mi.setInterface(args[1]);
				if (mcProtocol.getTransport() instanceof SerialTransport) {
					SerialTransport st = (SerialTransport) mcProtocol.getTransport();
					SerialPort sp = st.getPort();
					if (sp != null) {
						mi.setSettings(sp.getBaudRate() + ":" + sp.getDataBits() + ":" + sp.getParity() + ":" + sp.getStopBits());
						mi.setType(sp.getName());
					} else {
						mi.setSettings("Falha na abertura da porta");
						mi.setType("ERRO");
					}
				} else if (mcProtocol.getTransport() instanceof PdsClientTransport) {
					PdsClientTransport pds = (PdsClientTransport) mcProtocol.getTransport();
					mi.setSettings(pds.getAddress() + ":" + pds.getPort());
					mi.setType("TCP/IP Cliente");
				} else if (mcProtocol.getTransport() instanceof PdsServerTransport) {
					PdsServerTransport pds = (PdsServerTransport) mcProtocol.getTransport();
					mi.setSettings(pds.getHost() + ":" + pds.getPort() + ":" + pds.getReadTimeout());
					mi.setType("TCP/IP Servidor");
				}

				if (mcProtocol.getTransport().isConnected()) {
					mi.setUpTime(Tools.formatElapsedTime(System.currentTimeMillis() - mcProtocol.getTransport().getConnectTime()));
					mi.setMessageCount(mcProtocol.getMessageCount());
					mi.setErrorCount(mcProtocol.getErrorCount());
					if (mcProtocol.getLastMessageTime() > 0) {
						mi.setLastMessageTime(SDF.format(new Date(mcProtocol.getLastMessageTime())));
					}
				} else {
					mi.setUpTime("");
					mi.setLastError(mcProtocol.getTransport().getLastError());
				}

				marqueeList.add(mi);
			}
			tm.setMarqueeControllerList(marqueeList);
		}

		if (SystemBootstrap.settings.isRfid()) {
			List<ReaderInterface> rcCrList = new ArrayList<ReaderInterface>();
			for (CardReaderProtocol crProtocol : crList) {
				ReaderInterface reader = new ReaderInterface();
				String args[] = crProtocol.getLabel().split(":");
				reader.setIdInterface(Integer.parseInt(args[0]));
				reader.setInterface(args[1]);
				if (crProtocol.getTransport() instanceof SerialTransport) {
					SerialTransport st = (SerialTransport) crProtocol.getTransport();
					SerialPort sp = st.getPort();
					if (sp != null) {
						reader.setSettings(sp.getBaudRate() + ":" + sp.getDataBits() + ":" + sp.getParity() + ":" + sp.getStopBits());
						reader.setType(sp.getName());
					} else {
						reader.setSettings("Falha na abertura da porta");
						reader.setType("ERRO");
					}
				} else if (crProtocol.getTransport() instanceof PdsClientTransport) {
					PdsClientTransport pds = (PdsClientTransport) crProtocol.getTransport();
					reader.setSettings(pds.getAddress() + ":" + pds.getPort());
					reader.setType("TCP/IP Cliente");
				} else if (crProtocol.getTransport() instanceof PdsServerTransport) {
					PdsServerTransport pds = (PdsServerTransport) crProtocol.getTransport();
					reader.setSettings(pds.getHost() + ":" + pds.getPort() + ":" + pds.getReadTimeout());
					reader.setType("TCP/IP Servidor");
				}

				if (crProtocol.getTransport().isConnected()) {
					reader.setUpTime(Tools.formatElapsedTime(System.currentTimeMillis() - crProtocol.getTransport().getConnectTime()));
					reader.setMessageCount(crProtocol.getMessageCount());
					reader.setErrorCount(crProtocol.getErrorCount());
					reader.setReadCount(crProtocol.getReadCount());
					reader.setIgnoredReadCount(crProtocol.getIgnoredReadCount());
					reader.setInvalidCardCount(crProtocol.getInvalidCardCount());
					reader.setLastCardRead(crProtocol.getLastCardRead());
					reader.setLastReader(crProtocol.getLastReader());
					if (crProtocol.getLastMessageTime() > 0) {
						reader.setLastMessageTime(SDF.format(new Date(crProtocol.getLastMessageTime())));
					}
				} else {
					reader.setUpTime("");
					reader.setLastError(crProtocol.getTransport().getLastError());
				}

				rcCrList.add(reader);
			}
			tm.setReaderList(rcCrList);
		}

		if (SystemBootstrap.settings.isRaulandRtls()) {
			RtlsPushServer pushServer = RtlsPushServer.getInstance();
			BaseModel rbiPush = new BaseModel();
			rbiPush.set("label", "Push Server");
			if (pushServer.getUpTime() > 0) {
				rbiPush.set("address", pushServer.getConnectedIp() + ":" + pushServer.getConnectedPort());
				rbiPush.set("uptime", Tools.formatElapsedTime(System.currentTimeMillis() - pushServer.getUpTime()));			
				rbiPush.set("packets", pushServer.getPacketCount());
			}
			else {
				rbiPush.set("uptime", "");
				rbiPush.set("downtime", Tools.formatElapsedTime(System.currentTimeMillis() - pushServer.getDownTime()));
				rbiPush.set("last_error", pushServer.getLastError());
			}
			rbiPush.set("reconnections", pushServer.getConnectionCount());
			tm.setRtlsPushServer(rbiPush);

			BaseModel rbiWs = new BaseModel();
			rbiWs.set("label", "Web Service");
			if (RtlsWebService.getLastRequestTime() == 0) {
				rbiWs.set("last_request_date", "");
			} else {
				rbiWs.set("last_request_date", new SimpleDateFormat("dd/MM/yyyy HH:mm:ss").format(new Date(RtlsWebService.getLastRequestTime())));
			}
			rbiWs.set("request_count", RtlsWebService.getRequestCount());
			rbiWs.set("last_request", RtlsWebService.getLastRequest());
			tm.setRtlsWebService(rbiWs);
		}
		
		if (SystemBootstrap.settings.isYealink()) {
			tm.setConsoleList(YealinkDaemon.getInstance().getMonitorData());
		}

		if (SystemBootstrap.settings.isMarquee()) {
			tm.setMarqueeList(MarqueeDaemon.getInstance().getMonitorData());
		}
		
		if (SystemBootstrap.settings.isSmartHospitality()) {
			tm.setSmartHospitality(SmartHospitalityDaemon.getInstance().getMonitorData());
		}
		
		if (SystemBootstrap.settings.isRaulandSip()) {
			tm.setRaulandSip(ApiServlet.getSipMonitorData());
		}
		return tm;
	}

	@Override
	public void connectionError(AbstractTransport transport, String error) {
		if (transport.getUserData() instanceof AlarmConnectionEmail) {
			AlarmConnectionEmail ace = (AlarmConnectionEmail) transport.getUserData();
			long now = System.currentTimeMillis();

			if (transport instanceof PdsClientTransport) {
				PdsClientTransport pds = (PdsClientTransport) transport;
				if (pds.getConnectionErrors() < ace.retries) {
					return;
				}
			}

			if (ace.lastSentEmail != 0) {
				long elapsedHours = (now - ace.lastSentEmail) / 3600000;
				if (elapsedHours < ace.repeat) {
					return;
				}
			}

			Map<String,String> vars = new HashMap<String,String>();
			vars.put("$interface", transport.toString());
			vars.put("$error", error);

			AlarmsDaemon.getInstance().alarm(ace, true, vars);
			ace.lastSentEmail = now;					
		}
	}

	@Override
	public void connected(AbstractTransport transport) {		
		if (transport.getUserData() instanceof AlarmConnectionEmail) {
			AlarmConnectionEmail ace = (AlarmConnectionEmail) transport.getUserData();
			ace.lastSentEmail = 0;
			Map<String,String> vars = new HashMap<String,String>();
			vars.put("$interface", transport.toString());
			if (transport instanceof NioServerTransport) {
				NioServerTransport server = (NioServerTransport) transport;
				vars.put("$error", "Nova conexão: " + server.getConnectedIp() + ":" + server.getConnectedPort());
			} else {
				vars.put("$error", "Conexão restaurada");
			}
			
			AlarmsDaemon.getInstance().alarm(ace,  false, vars);
		}
	}

	@Override
	public void sessionError(String error) {
		LOG.error("Session error: {}", error);
		long now = System.currentTimeMillis();

		if (Spectralink.getInstance().getConnectionErrors() < alarmSpectralink.retries) {
			return;
		}

		if (alarmSpectralink.lastSentEmail != 0) {
			long elapsedHours = (now - alarmSpectralink.lastSentEmail) / 3600000;
			if (elapsedHours < alarmSpectralink.repeat) {
				return;
			}
		}

		try { SpectralinkTaskManager.getInstance().sessionError(); } catch (Exception e) { }

		Map<String,String> vars = new HashMap<String,String>();
		vars.put("$interface", Config.get("sl.host"));
		vars.put("$error", error);

		AlarmsDaemon.getInstance().alarm(alarmSpectralink, true, vars);
		alarmSpectralink.lastSentEmail = now;				
	}

	@Override
	public void sessionConnected() {
		LOG.info("Session connected");
		alarmSpectralink.lastSentEmail = 0;
		Map<String,String> vars = new HashMap<String,String>();
		vars.put("$interface", Config.get("sl.host"));
		vars.put("$error", "Conexão restaurada");

		AlarmsDaemon.getInstance().alarm(alarmSpectralink, false, vars);
	}

	@Override
	public boolean messageReceived(TapPagingTerminalProtocol handler, String address, String msg) {
		String source = handler == null ? null : handler.getLabel().split(":")[1]; 

		if (address != null && !address.equals(handler.getPager())) {
			LOG.debug("{} Invalid address {}", handler, address);
			return true;
		}
		processRaulandMessage(EventSources.RAULAND_TAP, source, address, msg);
		return true;
	}

	public boolean processRaulandMessage(EventSources eventSource, String source, String address, String msg) {
		// 4 capture groups: wing, room, bed, event
		Pattern pattern = null;
		Matcher matcher = null;
		String patternTap = Config.get(eventSource == EventSources.RAULAND_TAP ? "tap.pattern" : "sip.pattern");
		String patternCancel = Config.get(eventSource == EventSources.RAULAND_TAP ? "tap.cancelPattern" : "sip.cancelPattern");
		AlarmEmail alarm = eventSource == EventSources.RAULAND_TAP ? alarmInvalidTap : alarmInvalidSip;
		
		try {
			pattern = Pattern.compile(patternTap);
			matcher = pattern.matcher(msg);
			if (!matcher.matches() || matcher.groupCount() < 4) {
				LOG.error("{} Invalid pattern: {}", source, msg);

				Map<String,String> vars = new HashMap<String,String>();
				vars.put("$error", "Padrão inválido");
				if (source == null) {
					vars.put("$interface", "{Teste de RegEx}");
				} else {
					vars.put("$interface", source);
				}
				vars.put("$msg", String.format("{%s}", msg));
				vars.put("$pager", String.format("{%s}", address));
				
				AlarmsDaemon.getInstance().alarm(alarm, true, vars);

				return false;
			}

			String wing = matcher.group(1);
			String room = matcher.group(2);
			String bed = matcher.group(3);
			String event = matcher.group(4);
			
			EventType eventType = null; 
			boolean cancelEvent = false;
			pattern = Pattern.compile(patternCancel);
			matcher = pattern.matcher(event);
			if (matcher.matches()) {
				if (matcher.groupCount() < 1) {
					LOG.error("{} Invalid cancel pattern: {}", source, event);
	
					Map<String,String> vars = new HashMap<String,String>();
					vars.put("$error", "Padrão de cancelamento inválido");
					if (source == null) {
						vars.put("$interface", "{Teste de RegEx}");
					} else {
						vars.put("$interface", source);
					}
					vars.put("$msg", String.format("{%s}", msg));
					vars.put("$pager", String.format("{%s}", address));
					
					AlarmsDaemon.getInstance().alarm(alarm, true, vars);
	
					return false;
				} else {
					event = matcher.group(1);
					if (event != null) {
						eventType = getEventByR4(event.trim());
						cancelEvent = eventType != null;
					} else {
						cancelEvent = true;
					}					
				}
			} else {
				eventType = getEventByR4(event.trim());
			}

			if (eventType == null && cancelEvent == false) {
				LOG.error("{} Invalid event type: {}", source, event);
				
				Map<String,String> vars = new HashMap<String,String>();
				vars.put("$error", String.format("Evento não cadastrado {%s}", event));
				if (source == null)
					vars.put("$interface", "{Teste de RegEx}");
				else
					vars.put("$interface", source);
				vars.put("$msg", String.format("{%s}", msg));
				vars.put("$pager", String.format("{%s}", address));

				AlarmsDaemon.getInstance().alarm(alarm, true, vars);
				
				return false;
			}		

			boolean found = false;			
			for (Bed b : beds.values()) {
				if (wing.equals(b.getIdRaulandWing()) && room.equals(b.getIdRaulandRoom()) && (bed == null || bed.equals(b.getIdRauland()))) {
					found = true;
					if (cancelEvent) {
						if (eventType == null) {
							EventsDaemon.getInstance().tapCancelAll(source, b);
						} else {
							EventsDaemon.getInstance().tapCancel(eventSource, source, eventType, b);
						}
					} else {
						EventsDaemon.getInstance().eventReceived(eventSource, source == null ? "{Teste de RegEx}" : source, eventType, b);
						if (bed == null) break;
					}
				}
			}
			
			if (!found) {
				LOG.warn("{} Invalid R4 ID {}:{}:{}", source, wing, room, bed);
				
				Map<String,String> vars = new HashMap<String,String>();
				vars.put("$error", String.format("Ala/Quarto/Leito não cadastrado {%s:%s:%s}", wing, room, bed));
				if (source == null)
					vars.put("$interface", "{Teste de RegEx}");
				else
					vars.put("$interface", source);
				vars.put("$msg", String.format("{%s}", msg));
				vars.put("$pager", String.format("{%s}", address));
				
				AlarmsDaemon.getInstance().alarm(alarm, true, vars);
				
				return false;
			}
			
			return true;
		} catch (PatternSyntaxException e) {
			LOG.error("{} Invalid regex: {}", source, patternTap);
			return false;
		}
	}

	private void processMarqueeMessage(MarqueeControllerProtocol handler, String msg, boolean cancelEvent) {
		// 4 capture groups: wing, room, bed, event
		Pattern pattern = null;
		Matcher matcher = null;
		String patternMarquee = Config.get("mc.pattern"); //"^(.*?)\\:(.*?)(?:\\:(.*?))?\\s(.*)$";

		try {
			pattern = Pattern.compile(patternMarquee);
			matcher = pattern.matcher(msg);
			if (!matcher.matches()) {
				LOG.error("{} Invalid pattern: {}", handler.getLabel(), msg);
				
				Map<String,String> vars = new HashMap<String,String>();
				vars.put("$error", "Padrão inválido");
				vars.put("$interface", handler.getLabel());
				vars.put("$msg", String.format("{%s}", msg));

				AlarmsDaemon.getInstance().alarm(alarmInvalidMarquee, true, vars);

				return;
			}

			String wing = matcher.group(1);
			String room = matcher.group(2);
			String bed = matcher.group(3);
			String event = matcher.group(4);

			EventType eventType = null;
			eventType = getEventByR5Marquee(event.trim());

			if (eventType == null) {
				LOG.error("{} Invalid event type: {}", handler.getLabel(), event);

				Map<String,String> vars = new HashMap<String,String>();
				vars.put("$error", String.format("Evento não cadastrado {%s}", event));
				vars.put("$interface", handler.getLabel());
				vars.put("$msg", String.format("{%s}", msg));

				AlarmsDaemon.getInstance().alarm(alarmInvalidMarquee, true, vars);

				return;
			}		

			boolean found = false;			
			for (Bed b : beds.values()) {
				if (wing.equals(b.getIdRaulandWing()) && room.equals(b.getIdRaulandRoom()) && (bed == null || bed.equals(b.getIdRauland()))) {
					found = true;
					if (cancelEvent) {
						EventsDaemon.getInstance().tapCancel(EventSources.RAULAND_MC, handler.getLabel(), eventType, b);						
					} else {
						EventsDaemon.getInstance().eventReceived(EventSources.RAULAND_MC, handler.getLabel(), eventType, b);
						if (bed == null) break;
					}
				}
			}			
			if (!found) {
				LOG.warn("{} Invalid R4 ID {}:{}:{}", handler.getLabel(), wing, room, bed);

				Map<String,String> vars = new HashMap<String,String>();
				vars.put("$error", String.format("Ala/Quarto/Leito não cadastrado {%s:%s:%s}", wing, room, bed));
				vars.put("$interface", handler.getLabel());
				vars.put("$msg", String.format("{%s}", msg));
				
				AlarmsDaemon.getInstance().alarm(alarmInvalidMarquee, true, vars);
			}
		} catch (PatternSyntaxException e) {
			LOG.error("{} Invalid regex: {}", handler.getLabel(), patternMarquee);
			return;
		}

	}

	@Override
	public void eventAdded(MarqueeControllerProtocol handler, String data) {
		processMarqueeMessage(handler, data, false);
	}

	@Override
	public void eventRemoved(MarqueeControllerProtocol handler, String data) {
		processMarqueeMessage(handler, data, true);
	}	


	@Override
	public void requestCompleted(TapRemoteEntryDeviceProtocol handler, TapRequest request) {
		TapLogInfo logInfo = (TapLogInfo) request.getUser();

		if (request.getResponse().equals(TapRequest.REQUEST_FAILED) || request.getResponse().equals(TapRequest.REQUEST_ABORTED)) {

			Map<String,String> vars = new HashMap<String,String>();
			vars.put("$address", request.getAddress());
			vars.put("$source", "Evento #" + logInfo.eventId);
			vars.put("$message", request.getMessage());
			vars.put("$response", request.getResponse());
			
			AlarmsDaemon.getInstance().alarm(alarmMessageNotSent, true, vars);

			if (request.getResponse().equals(TapRequest.REQUEST_FAILED)) return;
		}

		if (request.getSource().isEmpty()) return; // just a test, no logging

		Connection con = Tools.getConnection();
		PreparedStatement ps = null;

		try {
			ps = con.prepareStatement("INSERT INTO tap_log (id_event, id_task, pager_task, step, message, address, start_time, end_time, response, ttl) VALUES (?,?,?,?,?,?,?,?,?,?)");
			int i = 1;
			ps.setInt(i++, logInfo.eventId);
			ps.setInt(i++, logInfo.taskId);
			ps.setString(i++, logInfo.pagerTask);
			ps.setInt(i++, logInfo.step);
			ps.setString(i++, request.getMessage());
			ps.setString(i++, request.getAddress());
			ps.setLong(i++, request.getTime());
			ps.setLong(i++, System.currentTimeMillis());
			ps.setString(i++, request.getResponse());
			ps.setInt(i++, request.getTtl());
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
		} catch (Exception e) {
			LOG.error("", e);
		} finally {
			DbUtils.closeQuietly(con, ps, null);
		}						
	}

	public boolean sendTapMessage(String source, String address, StringBuffer msg, Object user) {
		if (!SystemBootstrap.settings.isTapTransmitter()) return false;

		if (address != null && !address.isEmpty()) {
			reProtocol.addRequest(source, address, msg, user);
			return true;
		}
		return false;
	}

	public Bed getBed(int idBed) {
		return beds.get(idBed);
	}

	public Bed getBedByMvId(String mvId) {
		if (mvId == null) return null;
		for (Bed b : beds.values()) {
			if (mvId.equals(b.getIdMv())) return b;
		}
		return null;
	}
	
	public Bed getBedByLabel(String label) {
		for (Bed b : beds.values()) {
			if (label.equals(b.getBed())) return b;
		}
		return null;
	}

	public Bed getBedBySmartHospitality(String sh) {
		for (Bed b : beds.values()) {
			if (sh.equals(b.getSmartHospitality())) return b;
		}
		return null;
	}

	public void simulTapEvent(String source, int idBed, String event, boolean cancel) throws MetaException {
		if (!SystemBootstrap.settings.isRaulandTap() && !SystemBootstrap.settings.isRaulandSip()) return;
		EventType eventType = getEventByR4(event);
		Bed bed = beds.get(idBed);
		if (bed == null) {
			throw new MetaException("Leito não encontrado");
		} else if (eventType == null) {
			throw new MetaException("Tipo de evento não encontrado");
		}
		EventSources eventSource = SystemBootstrap.settings.isRaulandTap() ? EventSources.RAULAND_TAP : EventSources.RAULAND_SIP;
		if (cancel) {
			EventsDaemon.getInstance().tapCancel(eventSource, source, eventType, beds.get(idBed));
		} else {
			EventsDaemon.getInstance().eventReceived(eventSource, source, eventType, bed);
		}
	}

	public EventType getEventById(Integer id) {
		return eventTypes.get(id);
	}

	public EventType getEventByR4(String r4Event) {
		if (r4Event == null) return null;
		Iterator<EventType> it = eventTypes.values().iterator();
		while (it.hasNext()) {
			EventType e = it.next();
			if (r4Event.equals(e.getIdRauland())) {
				return e;
			}
		}
		return null;
	}

	public EventType getEventByR5Marquee(String r5Event) {
		if (r5Event == null) return null;
		Iterator<EventType> it = eventTypes.values().iterator();
		while (it.hasNext()) {
			EventType e = it.next();
			if (e.getIdRauland() == null) continue;
			if (e.getIdRauland().startsWith(r5Event)) {
				return e;
			}
		}
		return null;
	}

	public EventType getEventByServiceEvent(ServiceEvents ev) {
		Iterator<EventType> it = eventTypes.values().iterator();
		while (it.hasNext()) {
			EventType e = it.next();
			if (e.getIdServiceEvent() != null && e.getIdServiceEvent().equals(ev.id)) {
				return e;
			}
		}
		return null;
	}

	public EventType getEventByHl7Event(String hl7) {
		Iterator<EventType> it = eventTypes.values().iterator();
		while (it.hasNext()) {
			EventType e = it.next();
			if (hl7.equals(e.getHl7())) {
				return e;
			}
		}
		return null;
	}

	public EventType getEventByLabel(String label) {
		Iterator<EventType> it = eventTypes.values().iterator();
		while (it.hasNext()) {
			EventType e = it.next();
			if (label.equals(e.getEventType())) {
				return e;
			}
		}
		return null;
	}

	public EventType getEventBySmartHospitalityEvent(String sh) {
		Iterator<EventType> it = eventTypes.values().iterator();
		while (it.hasNext()) {
			EventType e = it.next();
			if (sh.equals(e.getSmartHospitality())) {
				return e;
			}
		}
		return null;
	}

	public void addAttendance(int staffMemberId, Card card, Reader reader, Integer badgeId) {
		synchronized(cards) {
			if (useRtlsBadgePool && badgeId != null) {
				card.setBadge(allocateBadge(card.toString(), reader.toString(), badgeId));
			}
			cards.put(staffMemberId, card);
		}
	}
	
	public Reader getReader(int readerId) {
		return readers.get(readerId);
	}
	
	@Override
	public void cardRead(CardReaderProtocol handler, long card, int addr) {
		synchronized(cards) {
			Connection con = Tools.getConnection();
			Statement s = null;
			ResultSet r = null;
			String q = "";
			EventsDaemon eventsDaemon = EventsDaemon.getInstance();
			RtlsPushServer pushServer = RtlsPushServer.getInstance();
			try {
				q = "SELECT * FROM staff_members WHERE card=" + card; 
				LOG.info(q);
				s = con.createStatement();
				r = s.executeQuery(q);

				if (r.next()) {
					Card c = new Card();
					c.setIdStaffMember(r.getInt("id_staff_member"));
					c.setCard(card);
					c.setUserName(r.getString("staff_member"));

					if (!handler.getAddresses().containsKey(addr)) {
						LOG.warn("No reader with addr: " + addr + " @ " + handler);
						return;
					}
					Reader reader = handler.getAddresses().get(addr);
					c.setIdReader(reader.getIdReader());

					long now = System.currentTimeMillis();
					if (cards.containsKey(c.getIdStaffMember())) {
						Card other = cards.get(c.getIdStaffMember());
						if (c.getIdReader().equals(other.getIdReader())) {
							if (now - other.getTime() <= doubleReadInterval) {
								LOG.warn(c + ": IGNORING DOUBLE READ (" + (now - other.getTime()) + " ms)");
								handler.incIgnoredReadCount();
							} else {
								eventsDaemon.cardExit(other, reader, ExitReasons.NORMAL);
								LOG.info(c + ": EXITING LOCATION " + reader.getReader());
								cards.remove(c.getIdStaffMember());
								handler.incReadCount();
								if (pushServer != null) {
									String rbiData = rbiLocationXml(Arrays.asList(HALLWAY), now, other);
									pushServer.send(rbiData);
								}
								if (other.getBadge() != null) deallocateBadge(other.getBadge().getIdBadge());
							}
						} else {
							Map<String,String> vars = new HashMap<String,String>();
							vars.put("$card", c.toString());
							vars.put("$reader", readers.get(other.getIdReader()).getReader());
							vars.put("$newreader", reader.getReader());
							
							AlarmsDaemon.getInstance().alarm(alarmDoubleEntry, true, vars);

							eventsDaemon.cardExit(other, readers.get(other.getIdReader()), ExitReasons.DOUBLE_ENTER);
							LOG.warn(c + ": FORCE EXIT " + readers.get(other.getIdReader()).getReader());
							if (pushServer != null) {
								String rbiData = rbiLocationXml(Arrays.asList(HALLWAY), now, other);
								pushServer.send(rbiData);
							}
							if (other.getBadge() != null) deallocateBadge(other.getBadge().getIdBadge());

							c.setTime(now);
							if (useRtlsBadgePool) c.setBadge(allocateBadge(c.toString(), reader.getReader(), null));
							cards.put(c.getIdStaffMember(), c);							
							eventsDaemon.cardEnter(c, reader);
							LOG.info(c + ": NEW LOCATION " + reader.getReader());
							handler.incReadCount();
							if (pushServer != null) {
								String rbiData = rbiLocationXml(readers.get(c.getIdReader()).getRaulandArray(), c.getTime(), c);
								pushServer.send(rbiData);
							}
						}
					} else {
						c.setTime(now);
						if (useRtlsBadgePool) c.setBadge(allocateBadge(c.toString(), reader.getReader(), null));
						cards.put(c.getIdStaffMember(), c);						
						eventsDaemon.cardEnter(c, reader);

						LOG.info(c + ": NEW LOCATION " + reader.getReader());
						handler.incReadCount();
						if (pushServer != null) {
							String rbiData = rbiLocationXml(readers.get(c.getIdReader()).getRaulandArray(), c.getTime(), c);
							RtlsPushServer.getInstance().send(rbiData);
						}
					}
				} else {
					LOG.warn("CARD " + card + " NOT FOUND");
					handler.incInvalidCardCount();
					Map<String,String> vars = new HashMap<String,String>();
					vars.put("$cardnum", card + "");
					if (!handler.getAddresses().containsKey(addr)) {
						LOG.warn("No reader with addr: " + addr + " @ " + handler);
						vars.put("$reader", "Addr " + addr);
					} else {					
						Reader reader = handler.getAddresses().get(addr);
						vars.put("$reader", reader.getReader());
					}
					
					AlarmsDaemon.getInstance().alarm(alarmInvalidCard, true, vars);
				}
			} catch (Exception e) {
				LOG.error("", e);
			} finally {
				DbUtils.closeQuietly(con, s, r);
			}				
		}
	}

	private String rbiLocationXml(List<String> alias, long time, Card c) {
		String xml = "";
		for (String l : alias) {
			String badge = (c.getBadge() == null ? c.getCard() : c.getBadge().getBadge()) + "";
			String name = c.getBadge() == null ? c.getUserName() : c.getBadge().getBadgeName();
			xml += "<BLocation>"
					+ "<BID>" + (useNameAsBadgeID ? name : badge) + "</BID>"
					+ "<LocName>" + l + "</LocName>"
					+ "<TimeEntered>" + RtlsWebService.getTime(new Date(time)) +"</TimeEntered>"
					+ "<Staff>"
					+ "<StaffID>" + c.getIdStaffMember() + "</StaffID>"
					+ "<BType>Staff</BType>"
					+ "<LName>Last</LName>"
					+ "<FName>" + name + "</FName>"
					+ "</Staff>"
					+ "</BLocation>";
		}
		return xml;
	}

	public String getCardPresenceXml(int idCard, Long afterTime) {
		synchronized(cards) {
			String xml = "";

			if (idCard != 0) {
				if (cards.containsKey(idCard)) {
					Card c = cards.get(idCard);
					for (String l : readers.get(c.getIdReader()).getRaulandArray()) {
						String badge = (c.getBadge() == null ? c.getCard() : c.getBadge().getBadge()) + "";
						String name = c.getBadge() == null ? c.getUserName() : c.getBadge().getBadgeName();

						xml += "<BData>"
								+ "<BID>" + (useNameAsBadgeID ? name : badge) + "</BID>"
								+ "<LocName>" + l + "</LocName>"
								+ "<TimeEntered>" + RtlsWebService.getTime(new Date(c.getTime())) +"</TimeEntered>"									
								+ "<Staff>"
								+ "<StaffID>" + c.getIdStaffMember() + "</StaffID>"
								+ "<BType>Staff</BType>"
								+ "<LName>Last</LName>"
								+ "<FName>" + name + "</FName>"
								+ "</Staff>"
								+ "</BData>";
					}
				}
			}
			else {
				for (Card c : cards.values()) {
					if (afterTime != null && c.getTime() < afterTime) {
						continue;
					}
					String badge = (c.getBadge() == null ? c.getCard() : c.getBadge().getBadge()) + "";
					String name = c.getBadge() == null ? c.getUserName() : c.getBadge().getBadgeName();					
					xml += "<BLocation>"
							+ "<BID>" + (useNameAsBadgeID ? name : badge) + "</BID>"
							+ "<LocName>" + readers.get(c.getIdReader()).getRauland() + "</LocName>"
							+ "<TimeEntered>" + RtlsWebService.getTime(new Date(c.getTime())) +"</TimeEntered>"
							+ "<Staff>"
							+ "<StaffID>" + c.getIdStaffMember() + "</StaffID>"
							+ "<BType>Staff</BType>"
							+ "<LName>Last</LName>"
							+ "<FName>" + name + "</FName>"
							+ "</Staff>"							
							+ "</BLocation>";
				}
			}

			return xml;
		}
	};
	public Collection<Bed> getBeds() { return beds.values(); }
}
