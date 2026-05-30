package com.sh.multitone.server.freeswitch;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.sh.multitone.server.freeswitch.EslPool.EslApi;
import com.sh.multitone.server.freeswitch.EslPool.EslResult;
import com.sh.multitone.server.spectralink.Spectralink;
import com.sh.multitone.server.spectralink.SpectralinkRequest.RequestStates;
import com.sh.multitone.server.spectralink.manager.SpectralinkTaskManager;

public class BroadcastRequest {
	private static final Logger LOG = LoggerFactory.getLogger(BroadcastRequest.class.getName());

	private static final int MAX_JOB_TIME = 5 * 60 * 1000;
	private static final int MSF_TO_PENDING_INTERVAL = 5000;
	private static final int RETRY_DELAY = 5000;		

	public enum BroadcastStatus { MSF_PENDING, MSF, PENDING, JOB_PENDING, ERROR, PROGRESS, FINISHED }

	private FreeSwitchController FS = FreeSwitchController.getInstance();

	private Map<String, BroadcastMember> members = new LinkedHashMap<String, BroadcastMember>();
	
	private int id;
	private String sms;
	private String audio;
	public BroadcastRequest(int id, List<String> destinations, String sms, String audio) {
		this.id = id;
		this.sms = sms;
		this.audio = audio;
		for (String d : destinations) {
			members.put(d, new BroadcastMember(d));
		}
	}
	public boolean isFinished() {
		for (BroadcastMember m : members.values()) {
			if (m.getStatus() != BroadcastStatus.FINISHED) {
				return false;
			}
		}
		return true;
	}

	public void step() {
		for (BroadcastMember m : members.values()) {
			switch (m.getStatus()) {
			case MSF_PENDING:
				if (SpectralinkTaskManager.getInstance().isKnown(m.getDestination())) {
					m.setMsfRequest(Spectralink.getInstance().sendMsg(
							Spectralink.PRIORITY_HIGH, 0, 
							Spectralink.SL_DELETE,  
							0, 
							m.getDestination(), 
							Spectralink.MSF_RED, 
							0x90, 
							Spectralink.ALERT_TONE1, 
							false, 
							255, 
							sms, 
							""));
					m.setStatus(BroadcastStatus.MSF);
				} else {
					m.setStatus(BroadcastStatus.PENDING);
				}
				break;
			case MSF:
				if (m.getMsfRequest().getStatus() != RequestStates.FINISHED) continue;
				if (m.getMsfRequest().isClear()) {
					if (System.currentTimeMillis() - m.getMsfRequest().getTimeFinished() >= MSF_TO_PENDING_INTERVAL) {
						m.setStatus(BroadcastStatus.PENDING);
					}
				} else {
					if (System.currentTimeMillis() - m.getMsfRequest().getTimeFinished() >= RETRY_DELAY) {
						m.setStatus(BroadcastStatus.MSF_PENDING);
					}
				}
				break;
			case ERROR:
				if (m.getElapsedState() >= RETRY_DELAY) {
					m.setStatus(BroadcastStatus.PENDING);
					LOG.info("[{}:{}]", id, m);
				}
				break;
			case PENDING:
				int busyRequest = 0;
				if (0 != (busyRequest = FS.isMemberBusy(id, m.getDestination()))) {
					LOG.warn("[{}:{}] MEMBER BUSY @ [{}]", id, m.getDestination(), busyRequest);
					m.setStatus(BroadcastStatus.ERROR);
					LOG.info("[{}:{}]", id, m);
					break;
				}
				try {
					String args = String.format("bcst.js %d %s %s %d", id, m.getDestination(), audio, 3);
					EslResult res = EslPool.execute(new EslApi("jsrun", args));
					m.setStatus(res.isSuccess() ? BroadcastStatus.JOB_PENDING : BroadcastStatus.ERROR);
					LOG.info("[{}:{}]", id, m);
				} catch (Exception e) {
					LOG.error("", e);
				}
				break;
			case PROGRESS:
				if (m.getElapsedState() >= MAX_JOB_TIME) {
					LOG.warn("[{}:{}] MAX JOB TIME REACHED", id, m.getDestination());
					try { EslPool.execute("uuid_kill", m.getUuid()); } catch (Exception e) {}
					m.setStatus(BroadcastStatus.ERROR);
					LOG.info("[{}:{}]", id, m);
				}
				break;
			case JOB_PENDING:
			case FINISHED:
			default:
				break;				
			}
		}

	}

	public void stop() {
		for (BroadcastMember m : members.values()) {
			if (m.getStatus() == BroadcastStatus.PROGRESS) {
				try { EslPool.execute("uuid_kill", m.getUuid()); } catch (Exception e) {}
			}
		}
	}

	public Map<String, BroadcastMember> getMembers() { return members; }
	public int getId() { return id; }
	public String getSms() { return sms; }
}