package com.sh.multitone.server.freeswitch;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.freeswitch.esl.client.inbound.Client;
import org.freeswitch.esl.client.inbound.InboundConnectionFailure;
import org.freeswitch.esl.client.transport.message.EslMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.sh.multitone.server.util.Config;
import com.sh.multitone.shared.MetaException;

public class EslPool {
	private final static Logger LOG = LoggerFactory.getLogger(EslPool.class.getName());
	
	public static class EslApi {
		public String api = "";
		public String value = "";
		public EslApi(String api) {this.api = api;}
		public EslApi(String api, String value) {this.api = api; this.value = value;}
		@Override
		public String toString() {return api + (value.isEmpty() ? "" : " " + value);}
	}
	
	public static class EslResult {
		EslMessage eslMessage;
		public EslResult(EslMessage eslMessage, boolean silent) {
			this.eslMessage = eslMessage;
			if (!silent)
				LOG.debug(eslMessage.getBodyLines().toString());
		}
		public EslMessage get() {
			return eslMessage;
		}
		
		public String asString() {
			StringBuffer buffer = new StringBuffer();
			for (String s : eslMessage.getBodyLines())
				buffer.append(s).append("\n");
			return buffer.toString();
		}
		
		public String getFirst() {
			if (eslMessage.getBodyLines().isEmpty()) {
				LOG.warn("Empty getBodyLines()!!!");
				return null;
			}
			return eslMessage.getBodyLines().get(0);
		}		
		
		public List<String> getBodyLines() {
			return eslMessage.getBodyLines();
		}
		
		public String getLast() {
			if (eslMessage.getBodyLines().isEmpty()) {
				LOG.warn("Empty getBodyLines()!!!");
				return null;
			}
			return eslMessage.getBodyLines().get(eslMessage.getBodyLines().size()-1);
		}		
		public static boolean isSuccess(String result) {
			return !result.startsWith("-ERR");
		}
		public boolean isSuccess() {
			String last = getLast();
			if (last == null)
				return false;
			return !last.startsWith("-ERR");
		}		
		public String stripResult() {
			String last = getFirst();
			if (last == null)
				return null;
			return last.replaceAll("\\+OK|\\-ERR", "").trim();
		}		
		public static String stripResult(String result) {
			return result.replaceAll("\\+OK|\\-ERR", "").trim();
		}
		
	}
	
	public static class EslClient {
		private static final long upTime = System.currentTimeMillis();
		private Client client;
		private List<EslResult> results;
		public EslClient() throws MetaException {
//			DEBUG:			
//			String host = "localhost";
//			int port = 8021;
//			String pwd = "ClueCon";
//			int timeout = 2;

			String host = Config.get("freeswitch.host");
			int port = Integer.parseInt(Config.get("freeswitch.port"));
			String pwd = Config.get("freeswitch.pwd");
			int timeout = Integer.parseInt(Config.get("freeswitch.timeout"));
			
			LOG.info("Connecting to Freeswitch @ {}:{} with {}s timeout", host, port, timeout);
			try {
				client = new Client();
				client.connect(host, port, pwd, timeout);
//				client.connect(new InetSocketAddress(host, port), pwd, timeout);
				results = new ArrayList<EslResult>();
				LOG.info("Connected to Freeswitch!");
			} catch (InboundConnectionFailure e) {
				client = null;
				LOG.trace("" ,e);
				throw new MetaException(e.getMessage());
			}		
		}
		
		public long getUpTime() {
			return upTime;
		}
		
		public int execute(EslApi... commands) {
			return execute(Arrays.asList(commands), true);
		}
		
		public int execute(boolean continueOnFail, EslApi... commands) {
			return execute(Arrays.asList(commands), continueOnFail);
		}
		
		public int execute(List<EslApi> commands, boolean continueOnFail) {
			int executed = 0;
			for (EslApi cmd : commands) {
				boolean done = execute(cmd);  
				if (!done && !continueOnFail) {
					LOG.warn("Execution aborted on EslApi[{}]", executed);
					return executed;
				}
				if (done)
					executed++;
			}
			return executed;
		}

		public boolean execute(String api) {
			return execute(new EslApi(api));
		}
		
		public boolean execute(String api, String value) {
			return execute(new EslApi(api, value));
		}
		
		public boolean execute(EslApi cmd) {
			return execute(cmd, false);
		}
		
		public boolean execute(EslApi cmd, boolean silent) {
			if (!silent)
				LOG.debug(cmd.toString());
			EslMessage eslMessage = client.sendSyncApiCommand(cmd.api, cmd.value);
//			EslMessage eslMessage = client.sendApiCommand(cmd.api, cmd.value);
			EslResult result = new EslResult(eslMessage, silent);
			results.add(result);
			return result.isSuccess();
		}

		public List<EslResult> getResults() {
			return results;
		}
		
		public EslResult getLastResult() {
			if (results.isEmpty())
				return null;
			return results.get(results.size()-1);
		}
		
		public void clearResults() {
			results.clear();
		}
		
		public void returnToPool() {
			results.clear();
			instance.returnToPool(this);
		}
		
		// raw access to the Client object
		public Client get() {return client;}
		
		public void shutdown() {
			LOG.info("EslClient shutdown");
			results.clear();
			client.close();
			client = null;
		}		
	}
	
	private static EslPool instance = null;
	private Map<EslClient, Long> allocationMap;
	private EslPool() {
		allocationMap = new HashMap<EslClient, Long>();
	}
	public static EslPool createInstance() {
		if (instance == null) {
			instance = new EslPool();
			LOG.info("EslPool create");
		}
		return instance;
	}
	
	public static EslClient getClient() throws MetaException {
		if (instance == null) return null;
		
		synchronized(instance.allocationMap) {
			for (Map.Entry<EslClient, Long> entry : instance.allocationMap.entrySet()) {
				if (entry.getValue() == null) {
					EslClient client = entry.getKey();
					instance.allocationMap.put(client, System.currentTimeMillis());
					if (!client.getResults().isEmpty()) {
						LOG.warn("Found unallocated client with {} results pending", client.getResults().size());
						client.clearResults();
					}
					return client;
				}
			}
			EslClient client = new EslClient();
			instance.allocationMap.put(client, System.currentTimeMillis());
			instance.dumpPool();
			return client;			
		}
	}
	
	private void returnToPool(EslClient client) {
		synchronized(allocationMap) {
			if (allocationMap.containsKey(client)) {
				if (client.get().canSend())
					allocationMap.put(client, null);
				else {
					allocationMap.remove(client);
					try {client.get().cancelEventSubscriptions();}catch(Exception e){}
					try {client.get().close();}catch(Exception e){}					
					LOG.warn("Client is disconnected. Removed from pool");
				}
				dumpPool();
			} else {
				LOG.error("Could not find this client in pool!");
			}
		}
	}
	
	public static void execute(String api) throws MetaException {
		execute(api, "");
	}
	
	public static void execute(String api, String value) throws MetaException {
		execute(new EslApi(api, value));
	}
	
	public static void execute(EslApi... commands) throws MetaException {
		if (instance == null)
			return;
		EslClient client = getClient();
		client.execute(true, commands);
		client.returnToPool();
	}
	public static EslResult execute(EslApi command) {
		return execute(command, false);
	}

	public static EslResult execute(EslApi command, boolean silent) {
		if (instance == null)
			return null;
		EslClient client = null;
		try {
			client = getClient();
			client.execute(command, silent);
			return client.getLastResult();
		} catch(Exception e) {
			LOG.error("", e);
			return null;
		} finally {
			try {client.returnToPool();} catch(Exception e) {client = null;}
		}
	}
	
	public static int size() {
		if (instance == null)
			return 0;
		return instance.allocationMap.size();
	}
	
	private void dumpPool() {
		if (!LOG.isTraceEnabled())
			return;
		int inUse = 0;
		for (Map.Entry<EslClient, Long> entry : allocationMap.entrySet())
			if (entry.getValue() != null)
				inUse++;
		LOG.trace("EslPool: {}/{} clients allocated", inUse, allocationMap.size());		
	}
	
	public static void shutdown() {
		if (instance == null)
			return;
		for (EslClient client : instance.allocationMap.keySet()) {
			client.shutdown();
		}
		instance.allocationMap.clear();
		instance = null;
		LOG.info("EslPool shutdown");
	}

//	DEBUG:	
//	public static void main(String args[]) throws MetaException {
//		final int max = 10000;
//		
//		EslPool.createInstance();
//		
//		Runnable x = new Runnable() {
//
//			@Override
//			public void run() {
//				int counter = 0;
//				while (++counter < max) {
//					EslClient client = null;
//					try {
//						client = EslPool.getClient();
//						assert(client.results.isEmpty());
//						client.execute(new EslApi("callcenter_config", "queue count agents 24 'Available (On Demand)' 'Waiting'"), true);
//						Integer agentsFree = Integer.parseInt(client.getLastResult().getFirst());
//						client.execute(new EslApi("callcenter_config", "queue count agents 24 'Available' 'Waiting'"), true);
//						agentsFree += Integer.parseInt(client.getLastResult().getFirst());
//
////						System.out.println("Agents free: " + agentsFree);
//					} catch (Exception e) {
//						e.printStackTrace();
//						System.exit(0);
//					} finally {
//						try {client.returnToPool();} catch (Exception e) {client = null;}
//					}					
//				}
//			}			
//		};
//		Thread t1 = new Thread(x);
//		Thread t2 = new Thread(x);
//		Thread t3 = new Thread(x);
//		
//		t1.start();
//		t2.start();
//		t3.start();
//		
//		int counter = 0;
//		while(++counter < max) {
//			EslPool.execute(new EslApi("callcenter_config", "agent list"), true);
//		}
//	}
}