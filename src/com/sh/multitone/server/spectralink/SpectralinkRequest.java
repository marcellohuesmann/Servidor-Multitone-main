package com.sh.multitone.server.spectralink;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;

import org.apache.xmlrpc.XmlRpcException;
import org.apache.xmlrpc.client.XmlRpcClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SpectralinkRequest {
	private static final Logger LOG = LoggerFactory.getLogger(SpectralinkRequest.class.getName());

	public enum RequestStates {QUEUED, PENDING, FINISHED} 
	public enum FinishedReasons {FAILED, TIMEDOUT, SUCCEEDED};

	private static final long REQUEST_TIMEOUT = 20000; // FIXME: parameter

	private String request;
	private Object[] params;
	private Integer result;
	private HashMap<String, Object> response;	
	private Integer releaseReason;
	private HashMap<String, Object> matchMap = new LinkedHashMap<String, Object>();
	private String logInfo;
	private String matchType;
	private boolean waitForRelease;
	private long schedule;
	private int priority;
	private long timeCreated;
	private long timeExecuted;
	private long timeFinished;
	private RequestStates status;
	private FinishedReasons finishedReason;
	
	public SpectralinkRequest(String request, Object... params) {
		this.request = request;
		this.params = params;
		timeCreated = System.currentTimeMillis();
		status = RequestStates.QUEUED;
		try {
			switch (request) {
			case "endpoint_heartbeat_res":
				matchMap.put("from", (String) params[0]);
				matchType = request;
				waitForRelease = true;
				logInfo = (String) params[0];
				break;
			case "endpoint_retry_config":
				matchMap.put("from", (String) params[0]);
				matchType = request;
				waitForRelease = true;
				logInfo = (String) params[0];
				break;
			case "endpoint_hardware_extension":
				matchMap.put("element", params[0]);
				matchMap.put("reason", params[1]);
				matchMap.put("from", params[4]);
				matchType = request;
				waitForRelease = true;
				logInfo = (String) params[4];
				break;			
			case "endpoint_call_prompt":
				matchMap.put("call", (Integer) params[0]);
				matchType = request;
				logInfo = params[0].toString();
				break;
			case "endpoint_call_display":
				matchMap.put("call", (Integer) params[0]);
				matchType = request;
				logInfo = params[0].toString();
				break;
			case "endpoint_call_menu":
				matchMap.put("call", (Integer) params[0]);
				matchType = request;
				logInfo = params[0].toString();
				break;
			case "endpoint_call_accept":
				matchMap.put("call", (Integer) params[0]);
				matchType = request;
				logInfo = params[0].toString();
				break;			
			case "endpoint_nv_data":
				matchMap.put("from", (String) params[0]);
				matchType = request;
				waitForRelease = true;
				logInfo = (String) params[0];
				break;
			case "endpoint_sms":
				matchMap.put("from", (String) params[0]);
				matchType = request;
				waitForRelease = true;
				logInfo = (String) params[0];
				break;
			case "endpoint_broadcast":
				matchType = request;
				waitForRelease = false;
				
				StringBuffer sbb = new StringBuffer();				
				if (!params[2].equals("endpoint")) {
					if ("all".equals(params[3])) {
						sbb.append("BCST(ALL),");
					} else {
						sbb.append("BCST(")
							.append(params[3])
							.append(")");
					}
				} else {
					matchMap.put("from", (String) params[3]);
					sbb.append(params[3]);
				}
				logInfo = sbb.toString();
				break;
			case "endpoint_sms_advanced":
				StringBuffer sb = new StringBuffer();				
				if (!params[4].equals("endpoint")) {
					matchType = "endpoint_broadcast";
					if ("all".equals(params[4])) {
						sb.append("BCST(ALL),");
					} else {
						sb.append("BCST(")
							.append(params[5])
							.append("),");
					}
				} else {
					matchMap.put("from", (String) params[5]);
					matchMap.put("messageId", (Integer) params[2]);
					matchType = request;
					waitForRelease = true;
					sb.append(params[5])
						.append(",");
				}
				
				switch ((Integer) params[0]) {
				case Spectralink.MSG_SMS:
					sb.append("MSG_SMS");
					break;
				case Spectralink.MSG_ALARM:
					sb.append("MSG_ALARM");
					break;
				case Spectralink.MSG_QUERY:
					sb.append("MSG_QUERY");
					break;
				case Spectralink.MSG_DELETE:
					sb.append("MSG_DELETE");
					break;
				default:
					sb.append("0x")
						.append(Integer.toHexString((Integer) params[0]));
				}
				sb.append(",0x")
					.append(Integer.toHexString((Integer) params[1]))
					.append(",")
					.append(params[2]);
				
				logInfo = sb.toString();
			}
		} catch (Exception e) {
			LOG.error("SpectralinkRequest", e);
		}
	}

	public void setSchedule(long l) {schedule = l;}
	public long getSchedule() {return schedule;}
	public void setPriority(int p) {priority = p;}
	public int getPriority() {return priority;}
	public long getTimeCreated() { return timeCreated; }
	public long getTimeExecuted() { return timeExecuted; }
	public long getTimeFinished() { return timeFinished; }
	public long getQueueTime() {
		long now = System.currentTimeMillis();
		if (schedule != 0) {
			if (now < schedule)
				return 0;
			return (timeExecuted == 0 ? now : timeExecuted) - schedule;
		} else			
			return (timeExecuted == 0 ? now : timeExecuted) - timeCreated;
	}
	public long getProcessTime() {return timeExecuted == 0 ? 0 : (timeFinished == 0 ? System.currentTimeMillis() : timeFinished) - timeExecuted;}
	public RequestStates getStatus() { return status; }
	public Object[] getParams() {return params;}
	public FinishedReasons getFinishedReason() { return finishedReason; }
	public int getResult() {return result;}
	public int getReleaseReason() { return releaseReason == null ? -1 : releaseReason; }
	public boolean getWaitForRelease() { return waitForRelease; }
	public boolean isBroadcast() {return matchType.equals("endpoint_broadcast");}	
	public boolean isCall() {return matchMap.keySet().contains("call");}
	public Object getMatchValue(String key) {return matchMap.get(key);}
	
	public boolean matches(String key, Object value) {
		return matchMap.get(key) != null && matchMap.get(key).equals(value);
	}
	
	public boolean isClear() {
		return (status == RequestStates.FINISHED && finishedReason == FinishedReasons.SUCCEEDED && releaseReason == 0);
	}
	
	public boolean hasTimedOut() {
		return timeExecuted > 0 && (System.currentTimeMillis() - timeExecuted > REQUEST_TIMEOUT);
	}

	public boolean isResponseEvent(String type, HashMap<String, Object> event) {
		
		if (type.equals(matchType) && response == null) {
			int matches = 0;
			for (String key : matchMap.keySet()) {
				if (matchMap.get(key).equals(event.get(key)))
					matches++;
			}
			if (matches != matchMap.size())
				return false;
			
			response = event;
			
			if (!waitForRelease) {
				if (isBroadcast()) {
					Integer status = (Integer) event.get("status");
					finish(status, FinishedReasons.SUCCEEDED);
				} else {
					finish(0, FinishedReasons.SUCCEEDED);
				}
				return true;
			}
		} else if (waitForRelease && type.equals("endpoint_release")) {
			String from = (String) event.get("from");
			if (matches("from", from)) {
				Integer reason = (Integer) event.get("reason");
				finish(reason, FinishedReasons.SUCCEEDED);
				return true;
			}				
		}
		return false;
	}
	
	public Integer execute(XmlRpcClient client, Integer session) throws XmlRpcException {
		result = spectralinkExecute(Integer.class, client, session, request, getParams()); 
		timeExecuted = System.currentTimeMillis();
		if (isCall()) {
			if (result == 0) {
				status = RequestStates.FINISHED;
				finishedReason = FinishedReasons.SUCCEEDED;
				releaseReason = 0;
			} else {
				status = RequestStates.FINISHED;
				finishedReason = FinishedReasons.FAILED;
				releaseReason = 0;
			}
		} else {
			status = RequestStates.PENDING;
		}
		return result;		
	}
	
	public synchronized HashMap<String, Object> getResponse() {
		while (finishedReason == null) {
			try { wait(); } catch (InterruptedException e) { }
		}
		return response;				
	}
			
	public synchronized void finish(int releaseReason, FinishedReasons finishedReason) {
		timeFinished = System.currentTimeMillis();
		if (response == null) response = new HashMap<String, Object>();
		this.releaseReason = releaseReason;
		this.finishedReason = finishedReason;
		status = RequestStates.FINISHED;
		try {this.notifyAll();} catch (Exception e) { }								
	}
	
	public static <T extends Object> T spectralinkExecute(Class<T> type, XmlRpcClient client, Integer session, String method, Object... parameters) throws XmlRpcException {
		Object response = null;
		
		if (session == null) {
			response = client.execute(method, parameters);
		} else {
			List<Object> parms = new ArrayList<Object>();
			parms.addAll(Arrays.asList(parameters));
			parms.add(0, session);
			long time = System.currentTimeMillis();
			LOG.trace("EXECUTING: [{},{}]", method, parms.toArray());
			response = client.execute(method, parms.toArray());
			LOG.trace("EXECUTED ({}ms): [{},{}]", System.currentTimeMillis() - time, method, parms.toArray());
		}
		if (type.isInstance(response)) {			
			if ( type.isInstance(Integer.class) && (Integer) response != 0) {
				LOG.error("{} XML-RPC error: {}", method, response);
			} 
			return type.cast(response);
		}
		else {
			LOG.error("Method {} expects {}, received {}", method, type.getName(), response.getClass().getName());
			throw new XmlRpcException("Expected " + type.getName());
		}
	}
	
	@Override
	public String toString() {
		StringBuffer sb = new StringBuffer();
		sb.append("[")
			.append(request)
			.append(",")
			.append(logInfo)
			.append(",")
			.append(status);
		if (status == RequestStates.FINISHED) {
			sb.append(" (")
				.append(finishedReason)
				.append(",");
			if (finishedReason == FinishedReasons.FAILED) {
				sb.append(getError());
			} else if (finishedReason == FinishedReasons.SUCCEEDED) {
				sb.append(getError());
			}
			sb.append(")");
		} 
		sb.append("]");
		return sb.toString();
	}

	public String getError() {
		if (finishedReason == null) return "NULL";
		switch (finishedReason) {
		case FAILED:
			return Spectralink.getErrorMessage(result);
		case TIMEDOUT:
			return "TIMEOUT";
		default:
			if (releaseReason == null) return "RC: NULL";
			switch (releaseReason) {
			case 0:
				return "OK";
			case 2:
				return "NO_ANSWER";
			case 3:
				return "USER_NOT_IN_RANGE";
			case 4:
				return "USER_BUSY";
			case 5:
				return "UNKNOWN_USER";
			case 6:
				return "USER_UNKNOWN_REASON";
			case 33:
				return "INCOMPATIBLE_SERVICE";
			case 84:
				return "UNKNOWN_REASON";
			case 239:
				return "IN_CHARGER";
			default:
				return "RC:" + releaseReason;
			}					
		}	
	}
}