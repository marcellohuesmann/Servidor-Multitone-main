package com.sh.multitone.server.spectralink.manager;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.sh.multitone.server.handset.HandsetTask;
import com.sh.multitone.server.handset.MessageItem;
import com.sh.multitone.server.spectralink.Spectralink;
import com.sh.multitone.server.spectralink.SpectralinkRequest;
import com.sh.multitone.server.util.Config;
import com.sh.multitone.shared.task.HandsetScreen;

public class MessageControl {
	private static final Logger LOG = LoggerFactory.getLogger(MessageControl.class.getName());
	private static final int RETRY_DELAY = 30000;
	
	private Map<SpectralinkRequest, MessageItem> messages = new ConcurrentHashMap<SpectralinkRequest, MessageItem>();
	
	private SpectralinkRequest queueMessage(String address, HandsetScreen handsetScreen, HandsetTask spectralinkHandsetTask, int offset) {
		if (address == null) {
			LOG.error("queueMessage: address can not be null");
			return null;
		}
		
		if (SpectralinkTaskManager.getInstance().isInTextCall(address)) {
			
		}
		SpectralinkRequest req = Spectralink.getInstance().sendMsg(
				Spectralink.PRIORITY_NORMAL, 
				offset, 
				handsetScreen.getResponses(), 
				spectralinkHandsetTask == null ? SpectralinkTaskManager.getInstance().getNextMsfId() : spectralinkHandsetTask.getId(), 
				address, 
				handsetScreen.getIcon(), 
				handsetScreen.getColor(), 
				handsetScreen.getAlertTone(), 
				handsetScreen.isVibrate(), 
				handsetScreen.getAlertVolume(), 
				handsetScreen.getText(), 
				"");
		if (offset == 0) {
			LOG.info("MSGCTRL: QUEUED [{}]", req);
		} else {
			LOG.info("MSGCTRL: RETRY [{}]", req);
		}
		return req;
	}
	
	private SpectralinkRequest queueMessage(String address, String text, int alertType, HandsetTask spectralinkHandsetTask, int offset) {
		if (address == null) {
			LOG.error("queueMessage: address can not be null");
			return null;
		}

		SpectralinkRequest req = Spectralink.getInstance().sendSms(
				Spectralink.PRIORITY_NORMAL, 
				offset, address, "", text, alertType);
		if (offset == 0) {
			LOG.info("MSGCTRL: QUEUED [{}]", req);
		} else {
			LOG.info("MSGCTRL: RETRY [{}]", req);
		}
		return req;
	}

	private SpectralinkRequest queueDelete(int priority, String address, int id, int offset, boolean retry) {
		if (address == null) {
			LOG.error("queueDelete: address can not be null");
			return null;
		}

		SpectralinkRequest req = Spectralink.getInstance().sendDelete( 
				priority, 
				offset, id, address);
		if (retry) {
			LOG.info("MSGCTRL: OFFSET [{}] QUEUED [{}]", offset, req);
		} else {
			LOG.info("MSGCTRL: OFFSET [{}] RETRY [{}]", offset, req);
		}
		return req;
	}

	public void addMessage(String address, HandsetScreen handsetScreen, SpectralinkHandsetTask spectralinkHandsetTask, int seconds) {
		SpectralinkRequest req = queueMessage(address, handsetScreen, spectralinkHandsetTask, 0);
		if (req != null) {
			add(req, new MessageItem(address, handsetScreen, spectralinkHandsetTask, seconds));
		}
	}
		
	public void addMessage(String address, String text, int alertType, SpectralinkHandsetTask spectralinkHandsetTask, int seconds) {
		SpectralinkRequest req = queueMessage(address, text, alertType, spectralinkHandsetTask, 0);
		if (req != null) {
			add(req, new MessageItem(address, text, alertType, spectralinkHandsetTask, seconds));
		}
	}
	
	public SpectralinkRequest addDelete(int priority, String address, int id, int seconds, int offset) {
		if (seconds == -1) seconds = Integer.parseInt(Config.get("sl.delete_validity_minutes")) * 60;
		SpectralinkRequest req = queueDelete(priority, address, id, offset, false);
		if (req != null) {
			add(req, new MessageItem(address, id, seconds));
		}
		return req;
	}

	private void add(SpectralinkRequest req, MessageItem mi) {
		messages.put(req, mi);
		LOG.info("MSGCTRL: SIZE={}", messages.size());
	}
	
	private void remove(SpectralinkRequest req) {
		messages.remove(req);
		LOG.info("MSGCTRL: SIZE={}", messages.size());
	}
	
	public boolean responseReceived(SpectralinkRequest req) {			
		MessageItem mc = messages.get(req);
		if (mc == null) return false;
		LOG.debug("MSGCTRL: RESPONSE RECEIVED [{}]", req);
		if (req.isClear()) {
			remove(req);
			LOG.info("MSGCTRL: DELIVERED [{}]", req);
			return false;
		}		
		
		String log = null;
		boolean retry;
		if (mc.getHandsetTask() != null &&
				SpectralinkTaskManager.getInstance().tasks.values().contains(mc.getHandsetTask())) {
			retry = true;
			log = "TASK";
		} else if (mc.getValidity() != 0) {
			retry = System.currentTimeMillis() < mc.getValidity();
			log = "VALIDITY";
		} else {
			retry = false;
			log = "SINGLE";
		}
		
		if (retry) {
			SpectralinkRequest newRequest;
			if (mc.getHandsetScreen() != null) {
				newRequest = queueMessage(mc.getAddress(), mc.getHandsetScreen(), mc.getHandsetTask(), RETRY_DELAY);
			} else if (mc.getText() != null) {
				newRequest = queueMessage(mc.getAddress(), mc.getText(), mc.getAlertType(), mc.getHandsetTask(), RETRY_DELAY);
			} else if (mc.getId() != 0) {
				newRequest = queueDelete(Spectralink.PRIORITY_LOW, mc.getAddress(), mc.getId(), RETRY_DELAY, true);
			} else {
				remove(req);
				LOG.error("MSGCTRL: UNKNOWN MESSAGE TYPE [{}]", req);
				return false;
			}
			remove(req);
			add(newRequest, mc);
			LOG.info("MSGCTRL: RETRYING ({}) [{}]", log, newRequest);						
		} else {
			LOG.info("MSGCTRL: GIVE UP ({}) [{}]", log, req);
			remove(req);
		}
		
		return retry;
	}
			
	public void clear() { 
		messages.clear();
		LOG.info("MSGCTRL: SIZE={}", messages.size());
	}		
}