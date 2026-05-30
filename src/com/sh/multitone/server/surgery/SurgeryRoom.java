package com.sh.multitone.server.surgery;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.sh.multitone.server.util.DateUtils;
import com.sh.multitone.shared.DateInterval;
import com.sh.multitone.shared.EventData;
import com.sh.multitone.shared.EventType.EventSources;
import com.sh.multitone.shared.MetaException;
import com.sh.multitone.shared.Surgery;
import com.sh.multitone.shared.Surgery.SurgeryStates;
import com.sh.multitone.shared.SurgeryConfig;
import com.sh.multitone.shared.SurgeryMap;
import com.sh.multitone.shared.SurgeryMap.SurgeryRoomStates;
import com.sh.multitone.shared.SurgeryMilestone;
import com.sh.multitone.shared.SurgeryMilestone.SurgeryMilestoneStates;
import com.sh.multitone.shared.SurgeryNotification;
import com.sh.multitone.shared.SurgeryNotification.NotificationTypes;
import com.sh.multitone.shared.SurgeryStep;
import com.sh.multitone.shared.SurgeryStep.SurgerySteps;

public class SurgeryRoom {
	private static final Logger LOG = LoggerFactory.getLogger(SurgeryRoom.class.getName());
	
	private int id;
	private String name;
	private SurgeryRoomStates state = SurgeryRoomStates.IDLE;
	private SurgeryMap currentMap;
	private Surgery current;
	private Surgery next;
	private List<Surgery> surgeries = new ArrayList<Surgery>();
	private List<SurgeryNotification> notifications = new ArrayList<SurgeryNotification>();

	public int getId() { return id; }
	public String getName() { return name; }
	public SurgeryRoomStates getState() { return state; }
	public Surgery getCurrent() { return current; }
	public Surgery getNext() { return next; }
	public void setId(int id) { this.id = id; }
	public void setName(String name) { this.name = name; }
	public void setState(SurgeryRoomStates state) { this.state = state; }
	public void setCurrent(Surgery current) { this.current = current; }
	public void setNext(Surgery next) { this.next = next; }
	public List<SurgeryNotification> getNotifications() { return notifications; }
	 
	public void setSurgeryMap(SurgeryMap current) {
		if (current != currentMap) {
			currentMap = current;
			reloadSurgeries();
		}
	}
	
	public void reloadSurgeries() {
		LOG.info("[{}] RELOADING SURGERIES", name);
		surgeries.clear();
		if (current != null) {
			removeNotifications(current, null, null);
			current = null;
		}
		if (next != null) {
			removeNotifications(next, null, null);
			next = null;
		}
		state = SurgeryRoomStates.IDLE;
		loadSurgeries(currentMap);
		sortSurgeries();
		processSurgeries();
	}
	
	private void sortSurgeries() {
		surgeries.sort(new Comparator<Surgery>() {
			@Override
			public int compare(Surgery o1, Surgery o2) {
				return o1.getCurrentInterval().getStartDate().compareTo(o2.getCurrentInterval().getStartDate());
			}
		});
	}	

	private void loadSurgeries(SurgeryMap map) {
		if (map == null) return;
		for (Surgery surgery : map.getSurgeries()) {
			if (surgery.getMvId() == 302170) {
				LOG.trace(surgery.toString());
			}
			if (surgery.getBedId() != id) continue;
			prepareSurgeryMilestones(surgery);
			surgeries.add(surgery);
			surgery.setDelayState(SurgeryMilestoneStates.IDLE);
			surgery.setStartDelay(0);
			surgery.setDelay(0);
			surgery.setFinalDelay(0);
			if (surgery.getState() != SurgeryStates.EXECUTED) {
//				DateInterval current = surgery.getCurrentInterval();
//				DateInterval setup = surgery.getSetupInterval();
//				if (!current.getStartDate().equals(setup.getStartDate())) {
//					long currentStart = DateUtils.getFromIsoString(current.getStartDate()).getTimeInMillis();
//					long setupStart = DateUtils.getFromIsoString(setup.getStartDate()).getTimeInMillis();
//					int delay =  (int) (currentStart-setupStart) / 1000;
//					if (delay != surgery.getDelay()) {
//						LOG.info("[{}] [{}] ADJUSTING START DELAY TO {}'", name, surgery, delay/60);
//						surgery.setDelay(delay);
//					}
//				}
//				if (!current.getEndDate().equals(setup.getEndDate())) {
//					long currentEnd = DateUtils.getFromIsoString(current.getEndDate()).getTimeInMillis();
//					long setupEnd = DateUtils.getFromIsoString(setup.getEndDate()).getTimeInMillis();
//					int delay = (int) (currentEnd - setupEnd) / 1000;
//					if (delay != surgery.getEndDelay()) {
//						LOG.info("[{}] [{}] ADJUSTING END DELAY TO {}'", name, surgery, delay/60);
//						surgery.setEndDelay(delay);
//					}
//				}
				SurgeryStep patientArrival = surgery.getStep(SurgerySteps.PATIENT_ARRIVAL);
				// FIXME: VALIDATE THIS NEW TYPE = NULL CHECK
				if (patientArrival.getFinish().isSet() && patientArrival.getFinish().getType() != null) {
					long setupStart = DateUtils.getFromIsoString(surgery.getSetupInterval().getStartDate()).getTimeInMillis();
					long surgeryStart = DateUtils.getFromIsoString(patientArrival.getFinish().getDate()).getTimeInMillis();
					int startDelay = (int) (surgeryStart - setupStart) / 1000;
					LOG.info("[{}] START DELAY SET {}'", name, startDelay/60);
					surgery.setStartDelay(startDelay);
				} 
				
				SurgeryStep patientExit = surgery.getStep(SurgerySteps.PATIENT_EXIT);
				if (patientExit.getFinish().isSet()) {
					long setupEnd = DateUtils.getFromIsoString(surgery.getSetupInterval().getEndDate()).getTimeInMillis();
					long surgeryEnd = DateUtils.getFromIsoString(patientExit.getFinish().getDate()).getTimeInMillis();
					int delay = (int) (surgeryEnd - setupEnd) / 1000;
					LOG.info("[{}] FINAL DELAY SET {}'", name, delay/60);
					surgery.setFinalDelay(delay);
					surgery.setDelay(0);
				} 
			}
			applyDelays(surgery);
			for (SurgerySteps s : SurgerySteps.values()) {
				surgery.getStep(s).getMilestone().setState(SurgeryMilestoneStates.IDLE);
			}
			// TODO: update milestones states
		}
	}
	
	public List<Integer> processSurgeries() {
		Calendar now = Calendar.getInstance();
		for (Surgery surgery : surgeries) {
			if (isSurgeryCurrent(now, surgery)) {
				LOG.trace("[{}] ACTIVE CURRENT [{}] NEW CURRENT [{}]", name, current, surgery);
				if (current != surgery) {
					
					boolean replace = true;

					if (current != null) {
						if (current.getState() != SurgeryStates.EXECUTED) {
							LOG.trace("[{}] CURRENT [{}] STILL PENDING. NOT PROCESSING: [{}]", name, current, surgery);
							replace = false;
						} else {
							removeNotifications(current, null, null);
						}
					}
					
					if (replace) {						
						if (next == surgery) {
							LOG.info("[{}] NEXT SURGERY IS NOW CURRENT", name);
							next = null;
						}
						
						LOG.info("[{}] NEW CURRENT SURGERY: [{}] OLD:[{}]", name, surgery, current);
						prepareSurgeryMilestones(surgery);
						current = surgery;						
					}

				}
			}
			
			if (isSurgeryNext(now, surgery)) {
				LOG.trace("[{}] ACTIVE NEXT [{}] NEW NEXT [{}]", name, next, surgery);
				if (next != surgery) {
					if (next != null) {
						LOG.trace("[{}] NEXT [{}] STILL PENDING. NOT PROCESSING: [{}]", name, next, surgery);
					} else {
						LOG.info("[{}] NEW NEXT SURGERY: [{}] OLD:[{}]", name, surgery, next);
						prepareSurgeryMilestones(surgery);
						next = surgery;									
					}
				}
			}
		}
		if (current == null && next != null) {
			current = next;
//			removeNotifications(next, null, null);
			next = null;
			LOG.info("[{}] NEXT SURGERY IS NOW ACTIVE AS CURRENT", name);
		}
		
		List<Integer> changedIds = new ArrayList<Integer>();
		if (processSurgery(current, false)) {
			changedIds.add(current.getId());
		}
		processRoomState(current);
		if (processSurgery(next, false)) {
			changedIds.add(next.getId());
		}
		
		if (current != null && current.getState() == SurgeryStates.EXECUTED) {
			SurgicalCenterDaemon.getInstance().surgeryFinished(current);
			current = null;
			processRoomState(null);
			LOG.info("[{}] CURRENT SURGERY IS FINISHED. WAITING NEXT", name);
		}
		return changedIds;
	}
	
	private String getMilestoneValue(SurgerySteps step, Surgery surgery, String cfg) {
		try {
			String start = surgery.getSetupInterval().getStartDate();
			String end = surgery.getSetupInterval().getEndDate();
			SurgeryStep patientExit = surgery.getStep(SurgerySteps.PATIENT_EXIT);
			if (step.stage == 4 && patientExit.getFinish().isSet()) {
				end = patientExit.getFinish().getDate();
			}
			Pattern pattern = Pattern.compile("^(I|F)(?:(\\+|\\-)(\\d+))?$");
			Matcher matcher = pattern.matcher(cfg);
			if (matcher.matches()) {
				String ref = matcher.group(1);
				int dir = 1;
				int dur = 0;
				dir = "-".equals(matcher.group(2)) ? -1 : 1;
				if (matcher.group(3) != null) dur = Integer.parseInt(matcher.group(3));
				String date;
				if ("I".equals(ref)) {
					date = start;
				} else {
					date = end;
				}
				Calendar cal = DateUtils.getFromIsoString(date);
				cal.add(Calendar.MINUTE, dir * dur);
				return DateUtils.getIsoDateTime(cal);
			}
			return null;
		} catch (Exception e) {
			LOG.error("getMilestoneValue [{}]: {}", e.getMessage());
			return null;
		}
	}
	public void prepareSurgeryMilestones(Surgery surgery) {
		SurgeryConfig config = SurgicalCenterDaemon.getInstance().getConfig();
		for (SurgerySteps s : SurgerySteps.values()) {
			SurgeryStep step = surgery.getStep(s);			
			String mcfg = config.getMilestone(s);
			if (mcfg == null || mcfg.isEmpty()) continue;			
			try {			
				String[] args = mcfg.split(",");
				SurgeryMilestone milestone = new SurgeryMilestone();
				milestone.getExpected().setStartDate(getMilestoneValue(s, surgery, args[0]));
				milestone.setAlert(getMilestoneValue(s, surgery, args[1]));
				milestone.setAlarm(getMilestoneValue(s, surgery, args[2]));
				milestone.getExpected().setEndDate(getMilestoneValue(s, surgery, args[3]));
				step.setMilestone(milestone);
				LOG.info("[{}] {}: [{}] ALERT: [{}] ALARM: [{}]", name, s,
						DateUtils.getIntervalShort(milestone.getExpected()),
						DateUtils.getTimeShort(milestone.getAlert()),
						DateUtils.getTimeShort(milestone.getAlarm()));
			} catch (Exception e) {
				LOG.error("prepareSurgeryMilestones [{}]: {}", mcfg, e.getMessage());
			}			
		}
	}
	
//	public void adjustSurgeryMilestones(Surgery surgery) {
//		SurgeryConfig config = SurgicalCenterDaemon.getInstance().getConfig();
//		for (SurgerySteps s : SurgerySteps.values()) {
//			SurgeryStep step = surgery.getStep(s);			
//			String mcfg = config.getMilestone(s);
//			if (mcfg == null || mcfg.isEmpty()) continue;			
//			try {
//				DateInterval interval = surgery.getCurrentInterval();
//				String[] args = mcfg.split(",");
//				SurgeryMilestone milestone = step.getMilestone();
//				int rpDelay = step.getStep().stage == 4 ? surgery.getRoomPrepareDelay() : 0;
//				milestone.getExpected().setStartDate(getMilestoneValue(interval, args[0], rpDelay));
//				milestone.setAlert(getMilestoneValue(interval, args[1], rpDelay));
//				milestone.setAlarm(getMilestoneValue(interval, args[2], rpDelay));
//				milestone.getExpected().setEndDate(getMilestoneValue(interval, args[3], rpDelay));
//				LOG.info("[{}] {}: [{}] ALERT: [{}] ALARM: [{}]", name, s,
//						DateUtils.getIntervalShort(milestone.getExpected()),
//						DateUtils.getTimeShort(milestone.getAlert()),
//						DateUtils.getTimeShort(milestone.getAlarm()));
//			} catch (Exception e) {
//				LOG.error("prepareSurgeryMilestones [{}]: {}", mcfg, e.getMessage());
//			}			
//		}
//	}
	
	private boolean isNotificationSent(Surgery surgery, NotificationTypes type, SurgerySteps step) {
		for (SurgeryNotification n : notifications) {
			if (n.getSurgery() == surgery && n.getType() == type && n.getStep() == step) return true;
		}
		return false;
	}
	
	private void removeNotifications(Surgery surgery, NotificationTypes type, SurgerySteps notInTheStep) {
		Iterator<SurgeryNotification> it = notifications.iterator();
		while (it.hasNext()) {
			SurgeryNotification n = it.next();
			if (n.getSurgery() == surgery 
					&& (type == null || n.getType() == type) 
					&& (notInTheStep == null || (n.getStep() != null && n.getStep().id != notInTheStep.id))) {
				it.remove();
				SurgeryAgentSocket.broadcastNotificationRemoved(n);					
			}
		}
	}
	
	private void addNotification(Surgery surgery, NotificationTypes type, SurgerySteps step, String reason) {
		SurgeryNotification notification = new SurgeryNotification();
		notification.setCreateReason(reason);
		notification.setDateCreated(DateUtils.getIsoDateTime(System.currentTimeMillis()));
		notification.setSurgery(surgery);
		notification.setType(type);
		notification.setStep(step);
		notifications.add(notification);
		SurgicalCenterDaemon.getInstance().notifySurgeryAgents(notification);							
	}
	
	private void removeInvalidNotifications(Surgery surgery) {
		SurgeryStep step = surgery.getCurrentStep();
		if (step == null) {
			removeNotifications(surgery, null, null);
		} else {
			removeNotifications(surgery, null, step.getStep());
		}
	}
	
//	public static Long getLastStage2Finish(Surgery surgery, boolean all) {
//		Long lastFinish = null;
//		for (SurgerySteps s : SurgerySteps.values()) {
//			if (s.stage == 2) {
//				SurgeryStep step = surgery.getStep(s);
//				if (!step.getFinish().isSet()) {
//					if (all) {
//						return null;
//					} else {
//						continue;
//					}
//				}
//				long finish = DateUtils.getFromIsoString(step.getFinish().getDate()).getTimeInMillis(); 
//				if (lastFinish == null || finish > lastFinish) lastFinish = finish;
//			} else if (s.stage > 2) {
//				break;
//			} else {
//				continue;
//			}
//		}
//		return lastFinish;
//	}
	
	private Long getLastStageFinish(Surgery surgery, int stage) {
		Long lastFinish = null;
		for (SurgerySteps s : SurgerySteps.values()) {
			if (s.stage == stage) {
				SurgeryStep step = surgery.getStep(s);
				if (!step.getFinish().isSet()) {
					continue;
				}
				long finish = DateUtils.getFromIsoString(step.getFinish().getDate()).getTimeInMillis(); 
				if (lastFinish == null || finish > lastFinish) lastFinish = finish;
			} else if (s.stage > stage) {
				break;
			} else {
				continue;
			}
		}
		return lastFinish;
	}

	private class SurgeryCheck {
		int delay;
		SurgerySteps step;
		SurgeryMilestoneStates state;
		@Override
		public String toString() {
			return step + " " + state + ": " + delay + " (" + delay/60 + "')";
		}
	}
	
	private SurgeryCheck calculateConfirmedDelay(Surgery surgery) {	
		SurgeryStep step = surgery.getLastControlledFinishedStep();
		if (step == null || step.getStep() == SurgerySteps.PATIENT_EXIT) return null;
		
		long finish = 0;
		/*
		if (step.getStep().stage == 2) {
			Long stage2Finish = getLastStage2Finish(surgery, true);
			if (stage2Finish == null) return null;
			finish = stage2Finish;
		} else {
			finish = DateUtils.getFromIsoString(step.getFinish().getDate()).getTimeInMillis();
		}
		*/
		finish = DateUtils.getFromIsoString(step.getFinish().getDate()).getTimeInMillis();
		
		SurgeryCheck check = new SurgeryCheck();
		check.step = step.getStep();
		
		SurgeryMilestone milestone = step.getMilestone();
		long alertTime = milestone.getAlert() == null ? 0 : DateUtils.getFromIsoString(milestone.getAlert()).getTimeInMillis();
		long alarmTime = milestone.getAlarm() == null ? 0 : DateUtils.getFromIsoString(milestone.getAlarm()).getTimeInMillis();
		long endTime = DateUtils.getFromIsoString(step.getMilestone().getExpected().getEndDate()).getTimeInMillis();
		int elapsedSeconds = 0;
		if (finish > alarmTime && alarmTime >= endTime) {
			elapsedSeconds = (int) (finish - endTime) / 1000;
			if (milestone.getState() != SurgeryMilestoneStates.ALARM) {
				milestone.setState(SurgeryMilestoneStates.ALARM);
				if (!isNotificationSent(surgery, NotificationTypes.DELAY_HIGH, step.getStep())) {
					removeNotifications(surgery, NotificationTypes.DELAY_LOW, null);
					addNotification(surgery, NotificationTypes.DELAY_HIGH, step.getStep(), null);
				}
				LOG.info("[{}] FINISHED MILESTONE [{}] IS NOW DELAY_HIGH {}'", name, step.getStep(), elapsedSeconds/60);
			}
		} else if (finish > alertTime && alertTime >= endTime) {
			elapsedSeconds = (int) (finish - endTime) / 1000;
			if (milestone.getState() != SurgeryMilestoneStates.DELAY) {				
				milestone.setState(SurgeryMilestoneStates.DELAY);
				if (!isNotificationSent(surgery, NotificationTypes.DELAY_LOW, step.getStep())) {
					addNotification(surgery, NotificationTypes.DELAY_LOW, step.getStep(), null);
				}
				LOG.info("[{}] FINISHED MILESTONE [{}] IS NOW DELAY_LOW {}'", name, step.getStep(), elapsedSeconds/60);
			}
		} else if (milestone.getState() != SurgeryMilestoneStates.ON_TIME) {
			removeNotifications(surgery, NotificationTypes.DELAY_LOW, null);
			removeNotifications(surgery, NotificationTypes.DELAY_HIGH, null);
			milestone.setState(SurgeryMilestoneStates.ON_TIME);
			LOG.info("[{}] FINISHED MILESTONE [{}] IS NOW ONTIME {}'", name, step.getStep(), elapsedSeconds/60);
		}
		
		check.state = milestone.getState();
		
		if (elapsedSeconds > 0) {
			int nowElapsed = 0;
			long now = System.currentTimeMillis();			
			if (surgery.getCurrentStep().getStep().stage != 4) {
				DateInterval current = surgery.getCurrentInterval();
				nowElapsed = (int) (now - DateUtils.getFromIsoString(current.getEndDate()).getTimeInMillis()) / 1000; 
			} else {
				SurgeryStep patientExit = surgery.getStep(SurgerySteps.PATIENT_EXIT);
				nowElapsed = (int) (now - DateUtils.getFromIsoString(patientExit.getFinish().getDate()).getTimeInMillis()) / 1000;
			}
			elapsedSeconds = Math.max(elapsedSeconds, nowElapsed);
		}
		check.delay = elapsedSeconds;
		
		return check;		
	}
		
	private SurgeryCheck calculatePendingDelay(Surgery surgery) {	
		SurgeryStep step = surgery.getCurrentControlledStep();
		if (step == null) return null;

		SurgeryMilestone milestone = step.getMilestone();
		long now = System.currentTimeMillis();
		long alertTime = milestone.getAlert() == null ? 0 : DateUtils.getFromIsoString(milestone.getAlert()).getTimeInMillis();
		long alarmTime = milestone.getAlarm() == null ? 0 : DateUtils.getFromIsoString(milestone.getAlarm()).getTimeInMillis();
		long endTime = DateUtils.getFromIsoString(milestone.getExpected().getEndDate()).getTimeInMillis();
		long end = DateUtils.getFromIsoString(surgery.getCurrentInterval().getEndDate()).getTimeInMillis();
		int elapsedSeconds = 0;
		
		SurgeryCheck check = new SurgeryCheck();
		check.step = step.getStep();
		
		if (alarmTime != 0 && now >= alarmTime) {
			if (now > endTime) {
				elapsedSeconds = (int) (now - alarmTime) / 1000;
			} else if (now > end) {
				elapsedSeconds = (int) (now - end) / 1000;
			}
			if (milestone.getState() != SurgeryMilestoneStates.ALARM) {
				milestone.setState(SurgeryMilestoneStates.ALARM);
				if (!isNotificationSent(surgery, NotificationTypes.DELAY_HIGH, step.getStep())) {
					removeNotifications(surgery, NotificationTypes.DELAY_LOW, null);
					addNotification(surgery, NotificationTypes.DELAY_HIGH, step.getStep(), null);
					LOG.info("[{}] PENDING MILESTONE [{}] IS NOW ALARM {}'", name, step.getStep(), elapsedSeconds/60);
				}
			}
		} else if (alertTime != 0 && now >= alertTime) {
			if (now > endTime) {
				elapsedSeconds = (int) (now - alertTime) / 1000;
			} else if (now > end) {
				elapsedSeconds = (int) (now - end) / 1000;
			}
			if (milestone.getState() != SurgeryMilestoneStates.DELAY) {
				milestone.setState(SurgeryMilestoneStates.DELAY);
				if (!isNotificationSent(surgery, NotificationTypes.DELAY_LOW, step.getStep())) {
					addNotification(surgery, NotificationTypes.DELAY_LOW, step.getStep(), null);
					LOG.info("[{}] PENDING MILESTONE [{}] IS NOW DELAY {}'", name, step.getStep(), elapsedSeconds/60);
				}
			}
		} else if (milestone.getState() != SurgeryMilestoneStates.ON_TIME) {
			removeNotifications(surgery, NotificationTypes.DELAY_LOW, null);
			removeNotifications(surgery, NotificationTypes.DELAY_HIGH, null);
			milestone.setState(SurgeryMilestoneStates.ON_TIME);
			LOG.info("[{}] PENDING MILESTONE [{}] IS NOW ONTIME", name, step.getStep());
		} else if (now > end) {
			elapsedSeconds = (int) (now - end) / 1000;
		}

		check.state = milestone.getState();

		if (elapsedSeconds > 0) {
			int nowElapsed = 0;
			if (surgery.getCurrentStep().getStep().stage != 4) {
				DateInterval current = surgery.getCurrentInterval();
				nowElapsed = (int) (now - DateUtils.getFromIsoString(current.getEndDate()).getTimeInMillis()) / 1000; 
			} else {
				SurgeryStep patientExit = surgery.getStep(SurgerySteps.PATIENT_EXIT);
				nowElapsed = (int) (now - DateUtils.getFromIsoString(patientExit.getFinish().getDate()).getTimeInMillis()) / 1000;
			}
			elapsedSeconds = Math.max(elapsedSeconds, nowElapsed);
		}	
		check.delay = elapsedSeconds;		
		return check;
	}
	
	private boolean processSurgery(Surgery surgery, boolean forceApplyDelays) {
		if (surgery == null) return false;
		if (surgery.getState() == SurgeryStates.EXECUTED) return false;
		SurgeryStep step = surgery.getCurrentStep();
		if (step == null) {
			LOG.info("[{}] SURGERY FINISHED: [{}]", name, surgery);
			surgery.setState(SurgeryStates.EXECUTED);			
			SurgeryStep readyStep = surgery.getStep(SurgerySteps.READY);
			surgery.getCurrentInterval().setEndDate(readyStep.getFinish().getDate());
			removeNotifications(surgery, null, null);
			
//			if (next != null && isOverlapped(current, next)) {
//				DateInterval setup = next.getSetupInterval();				
//				long setupStart = DateUtils.getFromIsoString(setup.getStartDate()).getTimeInMillis();
//				long currentStart = DateUtils.getFromIsoString(readyStep.getFinish().getDate()).getTimeInMillis() + 1000; // add 1 second;
//				int delay = (int) (currentStart - setupStart)/1000;
//				
//				LOG.info("[{}] OVERLAPPED NEXT: +{}': {}", name, delay, next);
//
//				Calendar cal = DateUtils.getFromIsoString(setup.getStartDate());
//				cal.add(Calendar.SECOND, delay);
//				setup.setStartDate(DateUtils.getIsoDateTime(cal));
//				cal = DateUtils.getFromIsoString(setup.getEndDate());
//				cal.add(Calendar.SECOND, delay);				
//				setup.setEndDate(DateUtils.getIsoDateTime(cal));
//				
//				DateInterval current = next.getCurrentInterval();
//				current.setStartDate(setup.getStartDate());
//				current.setEndDate(setup.getEndDate());
//				MapUtils.updateSurgery(next);
//				
//				prepareSurgeryMilestones(next);				
//				processSurgery(next, false);
//				
//				SurgeryAgentSocket.broadcastSurgeryChanges(Arrays.asList(next.getId()));
//			}
			
			return true;
		}
		
		switch (step.getStep()) {
		case PATIENT_CHECK:
			if (!isNotificationSent(surgery, NotificationTypes.PATIENT_CHECK, step.getStep())) {
				removeNotifications(surgery, null, step.getStep());
				addNotification(surgery, NotificationTypes.PATIENT_CHECK, step.getStep(), null);
			}
			break;
		case TRANSPORT_REQ:
			if (!isNotificationSent(surgery, NotificationTypes.TRANSPORT_REQUEST, step.getStep())) {
				removeNotifications(surgery, null, step.getStep());
				addNotification(surgery, NotificationTypes.TRANSPORT_REQUEST, step.getStep(), null);
			}
			break;
		default:
			removeNotifications(surgery, NotificationTypes.PATIENT_CHECK, null);
			removeNotifications(surgery, NotificationTypes.TRANSPORT_REQUEST, null);
			break;
		}

		if (name.equals("S04")) {
			LOG.trace(name);
		}

		int changes = 0;
		
		SurgeryCheck confirmed = calculateConfirmedDelay(surgery);
		SurgeryCheck pending = calculatePendingDelay(surgery);
		
		String source = "";
		if (pending != null && pending.state == SurgeryMilestoneStates.ON_TIME && confirmed != null && confirmed.state == SurgeryMilestoneStates.ON_TIME) {
			if (surgery.getDelayState() != SurgeryMilestoneStates.ON_TIME) {		
				surgery.setDelayState(SurgeryMilestoneStates.ON_TIME);
				changes++;
			}
			if (surgery.getDelay()/60 != 0) {
				surgery.setDelay(0);
				changes++;
			} 
		} else if (pending != null && !(pending.state == SurgeryMilestoneStates.ON_TIME && confirmed != null && confirmed.state != SurgeryMilestoneStates.ON_TIME)) {
			if (surgery.getDelayState() != pending.state) {		
				surgery.setDelayState(pending.state);
				changes++;
			}
			if (surgery.getDelay()/60 != pending.delay/60) {
				surgery.setDelay(pending.delay);
				changes++;
			}
			source = "PENDING";
		} else if (confirmed != null) {
			if (surgery.getDelayState() != confirmed.state) {
				surgery.setDelayState(confirmed.state);
				changes++;
			} 
			if (surgery.getDelay()/60 != confirmed.delay/60) {
				surgery.setDelay(confirmed.delay);
				changes++;
			} 
			source = "FINISHED";
		}
		
		if (changes > 0 || forceApplyDelays) {
			applyDelays(surgery);
			LOG.info("[{}] {} MILESTONE [{}] FINAL: {}' DELAY: {}' ({})", name, source, step.getStep(), surgery.getFinalDelay()/60, surgery.getDelay()/60, surgery.getDelayState());
			return true;
		}
		
		return false;
	}

	private void applyDelays(Surgery surgery) {
		if (surgery.getState() == SurgeryStates.EXECUTED) return;		
		DateInterval setup = surgery.getSetupInterval();
		DateInterval current = surgery.getCurrentInterval();
		SurgeryStep step = surgery.getCurrentStep();
		SurgerySteps ss = step.getStep();
		
		current.setStartDate(getDelay(setup.getStartDate(), surgery.getStartDelay()));
		if (ss.stage != 4) {
			current.setEndDate(getDelay(setup.getEndDate(), surgery.getStartDelay() + surgery.getDelay()));
		} else {
			current.setEndDate(getDelay(setup.getEndDate(), surgery.getFinalDelay()));
		}
		
		DateInterval cleaning = surgery.getCleaningInterval();
		Calendar cal = DateUtils.getFromIsoString(current.getEndDate());
		cal.add(Calendar.SECOND, 1);
		cleaning.setStartDate(DateUtils.getIsoDateTime(cal));
		SurgeryConfig config = SurgicalCenterDaemon.getInstance().getConfig();
		int defaultCleaningSeconds = config.getMinGapMinutes() * 60;
		cleaning.setEndDate(DateUtils.getIsoDateTime(cal));
		if (ss.stage == 4) {
			cal.add(Calendar.SECOND, Math.max(defaultCleaningSeconds, surgery.getDelay()) - 1);
			cleaning.setEndDate(DateUtils.getIsoDateTime(cal));
		} else {
			cal.add(Calendar.SECOND, defaultCleaningSeconds - 1);
			cleaning.setEndDate(DateUtils.getIsoDateTime(cal));
		}				
	}
	
	private String getDelay(String date, long delay) {
		Calendar cal = DateUtils.getFromIsoString(date);
		cal.add(Calendar.SECOND, (int) delay);
		long delayed = cal.getTimeInMillis();
		return DateUtils.getIsoDateTime(delayed);
	}
	
	@SuppressWarnings("unused")
	private boolean isOverlapped(Surgery a, Surgery b) {
		if (a != null && b != null) {
			long a0 = DateUtils.getFromIsoString(a.getCurrentInterval().getStartDate()).getTimeInMillis();
			long a1 = DateUtils.getFromIsoString(a.getCurrentInterval().getEndDate()).getTimeInMillis();
			long b0 = DateUtils.getFromIsoString(b.getCurrentInterval().getStartDate()).getTimeInMillis();
			long b1 = DateUtils.getFromIsoString(b.getCurrentInterval().getEndDate()).getTimeInMillis();
			return (a0 >= b0 && a0 <= b1) || 
				   (b0 >= a0 && b0 <= a1);  			
		} else {
			return false;
		}
	}
	
	private boolean isSurgeryNext(Calendar now, Surgery surgery) {
		if (next != null) return false;
		if (surgery == current) return false;
		if (surgery.getState() != SurgeryStates.CONFIGURED) return false;
		SurgeryConfig config = SurgicalCenterDaemon.getInstance().getConfig();
		Calendar realStart = DateUtils.getFromIsoString(surgery.getSetupInterval().getStartDate());
		Calendar nextStart = (Calendar) realStart.clone();
		nextStart.add(Calendar.MINUTE, -config.getNextSurgeryStartMinutes());
		if (now.getTimeInMillis() >= nextStart.getTimeInMillis()) {// && now.getTimeInMillis() < realStart.getTimeInMillis()) {
			return true;
		}
		return false;		
	}
	
	private boolean isSurgeryCurrent(Calendar now, Surgery surgery) {
		if (surgery.getState() == SurgeryStates.EXECUTED) return false;
		Calendar start = DateUtils.getFromIsoString(surgery.getSetupInterval().getStartDate(), false);
		Calendar end = DateUtils.getFromIsoString(surgery.getSetupInterval().getEndDate(), false);
		if (start.compareTo(now) < 0) {
			return true;
		} else if (now.getTimeInMillis() >= start.getTimeInMillis() && now.getTimeInMillis() < end.getTimeInMillis()) {
			return true;
		} 
		return false;		
	}
	
	private void validateNewEventData(Surgery surgery, SurgerySteps before, SurgerySteps after, EventData data) throws MetaException {
		if (before != null) {			
			if (before.id == SurgerySteps.first().id) return;
			for (int i = before.id - 1; i >= SurgerySteps.first().id; i--) {
				SurgerySteps s = SurgerySteps.fromId(i);
				SurgeryStep step = surgery.getStep(s);
				if (step.getFinish().getDate() == null) continue;
				if (s == SurgerySteps.SURGEON_ARRIVAL || s == SurgerySteps.ANESTHETIST_ARRIVAL) continue;
				if (s == SurgerySteps.CLEANING || s == SurgerySteps.PHARMACY) continue;
				
				if (step.getFinish().getDate() != null && step.getFinish().getDate().compareTo(data.getDate()) > 0) {
					if (s.stage == 2 && before.stage == 2) continue;
					if (step.getFinish().getType() == null) continue;
					String msg = "A etapa [" + s.desc + "] possui data posterior à sendo definida em [" + before.desc + "]";
					addNotification(surgery, NotificationTypes.INVALID_WORKFLOW_ACTION, before, msg);
					throw new MetaException(msg);
				}
				
			}
		} else if (after != null) {
			if (after == SurgerySteps.SURGEON_ARRIVAL || after == SurgerySteps.ANESTHETIST_ARRIVAL) return;
			if (after == SurgerySteps.CLEANING || after == SurgerySteps.PHARMACY) return;
			
			if (after.id == SurgerySteps.last().id) return;
			for (int i = after.id + 1; i <= SurgerySteps.last().id; i++) {
				SurgerySteps s = SurgerySteps.fromId(i);
				SurgeryStep step = surgery.getStep(s);
				if (!step.getFinish().isSet()) continue;
				if (s == SurgerySteps.SURGEON_ARRIVAL || s == SurgerySteps.ANESTHETIST_ARRIVAL) continue;
				
				if (step.getFinish().getDate().compareTo(data.getDate()) < 0) {
					if (s.stage == 2 && after.stage == 2) continue;
					String msg = "A etapa [" + s.desc + "] possui data anterior à sendo definida em [" + after.desc + "]";
					addNotification(surgery, NotificationTypes.INVALID_WORKFLOW_ACTION, after, msg);
					throw new MetaException(msg);
				}
			}
		}
	}
	
	public void updateSurgeryStep(Surgery surgery, SurgerySteps step, EventData eventData) throws MetaException {		
		Surgery controlled = null;
		boolean forceApplyDelays = false;

		// EXECUTED
		if (surgery.getState() == SurgeryStates.EXECUTED) {
			if (eventData.isSet()) { // SET
				controlled = MapUtils.getSurgeryFromMvId(surgery.getMvId(), surgeries);
				if (controlled == null) throw new MetaException("Falha ao localizar a cirurgia");
				validateNewEventData(controlled, step, null, eventData);
				validateNewEventData(controlled, null, step, eventData);
				controlled.getStep(step).setFinish(eventData);
				MapUtils.updateSurgery(controlled);
				SurgeryAgentSocket.broadcastSurgeryChanges(Arrays.asList(controlled.getId()));
				SurgicalCenterDaemon.getInstance().createMvReport(controlled);
				return; 
			} else if (step == SurgerySteps.READY && eventData.getType() == EventSources.WEB) { // RESET
				controlled = MapUtils.getSurgeryFromMvId(surgery.getMvId(), surgeries);
				if (controlled == null) throw new MetaException("Falha ao localizar a cirurgia");
				controlled.getStep(SurgerySteps.READY).setFinish(eventData);
				controlled.setState(SurgeryStates.CONFIGURED);
				controlled.setDelayState(SurgeryMilestoneStates.IDLE);
				controlled.setFinalDelay(0);
				reloadSurgeries();
				processSurgery(controlled, false);
				MapUtils.updateSurgery(controlled);
				SurgeryAgentSocket.broadcastSurgeryChanges(Arrays.asList(controlled.getId()));
				return;				
			}
		}
		List<SurgerySteps> flowExceptions = Arrays.asList(SurgerySteps.PATIENT_CHECK, SurgerySteps.TRANSPORT_REQ, SurgerySteps.SURGEON_ARRIVAL, SurgerySteps.ANESTHETIST_ARRIVAL);
		if (next == null && current == null) {
			if (eventData.isSet() && flowExceptions.contains(step)) {
				if (eventData.getDate().isEmpty()) {
					eventData.setDate(DateUtils.getIsoDateTime(System.currentTimeMillis()));
				} 
				controlled = MapUtils.getSurgeryFromMvId(surgery.getMvId(), surgeries);
				if (controlled == null) throw new MetaException("Falha ao localizar a cirurgia");
				validateNewEventData(controlled, step, null, eventData);
				validateNewEventData(controlled, null, step, eventData);
				controlled.getStep(step).setFinish(eventData);
				MapUtils.updateSurgery(controlled);
				SurgeryAgentSocket.broadcastSurgeryChanges(Arrays.asList(controlled.getId()));
				return;
			} 
			String msg = "Nenhuma cirurgia está sendo controlada na sala " + name;
			addNotification(surgery, NotificationTypes.INVALID_WORKFLOW_ACTION, step, msg);
			throw new MetaException(msg);
		} else if (next != null && next.getId() == surgery.getId()) {
			controlled = next;
		} else if (current != null && current.getId() == surgery.getId()) {
			controlled = current;
		} else {
			
			if (eventData.isSet() && flowExceptions.contains(step)) {
				if (eventData.getDate().isEmpty()) {
					eventData.setDate(DateUtils.getIsoDateTime(System.currentTimeMillis()));
				} 
				controlled = MapUtils.getSurgeryFromMvId(surgery.getMvId(), surgeries);
				if (controlled == null) throw new MetaException("Falha ao localizar a cirurgia");
				validateNewEventData(controlled, step, null, eventData);
				validateNewEventData(controlled, null, step, eventData);
				controlled.getStep(step).setFinish(eventData);
				MapUtils.updateSurgery(controlled);
				SurgeryAgentSocket.broadcastSurgeryChanges(Arrays.asList(controlled.getId()));
				return;
			}

			String msg = "A alteração solicitada não pôde ser realizada. Não há controle da cirurgia [" + surgery.getMvId() + "] na sala " + name + " no momento";
			addNotification(null, NotificationTypes.INVALID_WORKFLOW_ACTION, step, msg);
			throw new MetaException(msg);
		}
				
		SurgeryStep originalPendingStep = controlled.getCurrentStep();
		SurgerySteps originalStep = null;
		if (originalPendingStep != null) {
			originalStep = originalPendingStep.getStep();			
		} else {
			String msg = "Não foi possível alterar a etapa da cirurgia [" + surgery.getMvId() + "] na sala " + name + ". A cirurgia foi encerrada";
			addNotification(surgery, NotificationTypes.INVALID_WORKFLOW_ACTION, step, msg);
			throw new MetaException(msg);
		}

		if (!eventData.isSet()) {
			eventData.setType(null);
			eventData.setData(null);
			// STEP: RESET
			int stageEmpty = 0;
			for (SurgerySteps s : SurgerySteps.values()) {
				if (step.stage == 2 && s.stage == 2 && step.id != s.id) {
					if (!controlled.getStep(s).getFinish().isSet()) {
						stageEmpty++;
					}
				}
				if (s.id >= step.id) {
					if (step.stage == 2) {
						if (step.id == s.id) {
							controlled.getStep(s).setFinish(eventData);
							controlled.getStep(s).getMilestone().setState(SurgeryMilestoneStates.IDLE);
							stageEmpty++;
						} else if (s.stage != 2 && stageEmpty != 0) {
							controlled.getStep(s).setFinish(eventData);
							controlled.getStep(s).getMilestone().setState(SurgeryMilestoneStates.IDLE);							
						}
					} else {
						controlled.getStep(s).setFinish(eventData);
						controlled.getStep(s).getMilestone().setState(SurgeryMilestoneStates.IDLE);
					}
				}
			}
			
			// FIXME: VALIDATE THIS NEW BLOCK (REMOVE ALL TYPE=NULL DATES SET UPWARDS)
			if (step.id != 1) {
				for (int stepIndex = (step.id - 1)-1; stepIndex >= 0; stepIndex--) {
					SurgerySteps s = SurgerySteps.values()[stepIndex];
					if (controlled.getStep(s).getFinish().isSet() && controlled.getStep(s).getFinish().getType() == null) {
						controlled.getStep(s).setFinish(eventData);
						controlled.getStep(s).getMilestone().setState(SurgeryMilestoneStates.IDLE);
					} else {
						break;
					}
				}
			}
			controlled.setDelay(0);
			controlled.setFinalDelay(0);
			prepareSurgeryMilestones(controlled);
			// STAGE 2: EMPTY
			if (!controlled.getStep(SurgerySteps.PATIENT_ARRIVAL).getFinish().isSet()) {
				controlled.setStartDelay(0);
				prepareSurgeryMilestones(controlled);
			}
			forceApplyDelays = true;
		} else { // STEP: SET
			// DOUBLE CHECK INFORMED DATE
			if (!eventData.getDate().isEmpty()) {
				LOG.debug("Validating date: {}", eventData.getDate());
				if (DateUtils.getFromIsoString(eventData.getDate(), false).getTimeInMillis() < 0) {
					// NEGATIVE EPOCH
					LOG.warn("[{}] would result in a negative epoch", eventData.getDate());
					throw new MetaException("Verifique a data digitada e tente novamente");
				} else if (DateUtils.getFromIsoString(eventData.getDate(), false).getTimeInMillis() > System.currentTimeMillis()) {
					LOG.warn("[{}] can't set a future step time", eventData.getDate());
					throw new MetaException("A data informada não pode ser posterior à data atual do sistema");
				} else {
					// ENSURE 4 DIGIT YEAR
					int year = DateUtils.getFromIsoString(eventData.getDate()).get(Calendar.YEAR);
					if ((""+year).length() != 4) {
						LOG.warn("[{}] not a valid year", eventData.getDate());
						throw new MetaException("Verifique a data digitada e tente novamente");
					}
				}
			}
			
			// STAFF TERMINAL: CHECK VALID EVENT
			if (eventData.getType() != EventSources.WEB && !controlled.getStep(SurgerySteps.PATIENT_ARRIVAL).getFinish().isSet()) {
				if (step.stage == 2) {
					// ALLOW STAGE 2 BEFORE SURGERY ONLY DURING THE CONFIGURED LIMIT
					long now = System.currentTimeMillis();
					long min = SurgicalCenterDaemon.getInstance().getConfig().getStage2PreSurgeryMinutes();
					long stage2Limit = DateUtils.getFromIsoString(controlled.getCurrentInterval().getStartDate()).getTimeInMillis() -
							min * (60*1000);
					if (now < stage2Limit) {
						if (step != SurgerySteps.ANESTHETIST_ARRIVAL && step != SurgerySteps.SURGEON_ARRIVAL) {
							String msg = String.format("Ação só é permitida a partir de %d' antes da cirurgia", min);  
							addNotification(surgery, NotificationTypes.INVALID_WORKFLOW_ACTION, step, msg);
							throw new MetaException(msg);
						}
					}
				} else {
					if (!controlled.getStep(SurgerySteps.PATIENT_ARRIVAL).getFinish().isSet()) {
						// STAGE 3+ ATTEMPT WITHOUT STAGE 2 COMPLETE
						String msg = String.format("Paciente não está na sala");  
						addNotification(surgery, NotificationTypes.INVALID_WORKFLOW_ACTION, step, msg);
						throw new MetaException(msg);
					}
				}
			}
			// STAFF TERMINAL: LIMIT READY EVENT ONLY WITH ANY OF STAGE 3 STEPS SET
			if (eventData.getType() != EventSources.WEB && getLastStageFinish(controlled, 3) == null && step == SurgerySteps.READY) {
				String msg = String.format("Sala pronta recebido sem nenhuma etapa de cirurgia");  
				addNotification(surgery, NotificationTypes.INVALID_WORKFLOW_ACTION, step, msg);
				throw new MetaException(msg);
			}
			// WEB: ATTEMPT TO CONTROL NEXT SURGERY WHILE THE CURRENT ONE IS PENDING
			if (controlled == next && step.stage >= 2 && eventData.getType() == EventSources.WEB) {
				String msg = String.format("A cirurgia anterior ainda está ativa");  
				addNotification(surgery, NotificationTypes.INVALID_WORKFLOW_ACTION, step, msg);
				throw new MetaException(msg);
			}
			// STAFF TERMINAL: STAGE 2 EVENT MUST BE CONSIDERED ON THE NEXT SURGERY
			if (next != null && controlled == current && step == SurgerySteps.PATIENT_ARRIVAL && eventData.getType() != EventSources.WEB && getLastStageFinish(current, 4) != null) {				
				Calendar time = DateUtils.getFromIsoString(eventData.getDate());
				time.add(Calendar.SECOND, -1);
				EventData ed = new EventData(eventData.getType(), eventData.getData(), DateUtils.getIsoDateTime(time));
				// FINISH CURRENT SURGERY
				updateSurgeryStep(current, SurgerySteps.READY, ed);
				controlled = next;
			}
			
			if (eventData.getDate().isEmpty()) {
				eventData.setDate(DateUtils.getIsoDateTime(System.currentTimeMillis()));
			} 
			
			validateNewEventData(controlled, step, null, eventData);
			validateNewEventData(controlled, null, step, eventData);
			
			// FIXME: we need this block again...
			// STAGE 2: ADJUST CURRENT START TIME
			if (step == SurgerySteps.PATIENT_ARRIVAL) {
				long realStart = DateUtils.getFromIsoString(eventData.getDate()).getTimeInMillis();
				long start = DateUtils.getFromIsoString(controlled.getSetupInterval().getStartDate()).getTimeInMillis();
				int startDelay = (int) (realStart - start) / 1000;
				controlled.setStartDelay(startDelay);
				forceApplyDelays = true;
				LOG.info("[{}] START DELAY SET: {}'", name, controlled.getStartDelay()/60);
			}
			
			// STAGE 4: ADJUST END TIME
			boolean adjustEndTime = false;
			if ((step == SurgerySteps.PATIENT_EXIT || step.stage == 4) && getLastStageFinish(controlled, 4) == null) {
				adjustEndTime = true;
			}
			
			if (step == SurgerySteps.SURGEON_ARRIVAL || 
					step == SurgerySteps.ANESTHETIST_ARRIVAL ||
					step == SurgerySteps.CLEANING || 
					step == SurgerySteps.PHARMACY) {
				controlled.getStep(step).setFinish(eventData);
			} else {
				for (SurgerySteps s : SurgerySteps.values()) {
					if (s.id <= step.id) {
						EventData currentData = controlled.getStep(s).getFinish();
						if (step.stage == 2) {						
							if (step.id == s.id) {
								controlled.getStep(s).setFinish(eventData);
							} else if (s.stage != 2 && (!controlled.getStep(s).getFinish().isSet() || controlled.getStep(s).getFinish().getType() == null)) {
								EventData ed = new EventData(null, eventData.getData(), eventData.getDate());
								controlled.getStep(s).setFinish(ed);
							}
						} else if (s.id == step.id) {
							controlled.getStep(s).setFinish(eventData);
						} else if (!currentData.isSet()) {
							EventData ed = new EventData(null, eventData.getData(), eventData.getDate());
							controlled.getStep(s).setFinish(ed);
						} 
					}
				}			
			}

			if (adjustEndTime) {
				SurgeryStep patientExit = controlled.getStep(SurgerySteps.PATIENT_EXIT);
				if (patientExit.getFinish().isSet()) {
					long setupEnd = DateUtils.getFromIsoString(controlled.getSetupInterval().getEndDate()).getTimeInMillis();
					long surgeryEnd = DateUtils.getFromIsoString(patientExit.getFinish().getDate()).getTimeInMillis();
					int delay = (int) (surgeryEnd - setupEnd) / 1000;
					LOG.info("[{}] FINAL DELAY SET {}'", name, delay/60);
					controlled.setFinalDelay(delay);
					controlled.setDelay(0);
					forceApplyDelays = true;
					prepareSurgeryMilestones(controlled);
				}
			}
		}		
			
		SurgeryStep pendingStep = controlled.getCurrentStep();
		if (pendingStep != null && originalStep != null) {
			SurgerySteps currentStep = pendingStep.getStep();
			if (originalStep != currentStep && originalStep.id > currentStep.id) {
				addNotification(controlled, NotificationTypes.BACKWARD_WORKFLOW_ACTION, step, 
						String.format("Nova etapa [%s] é anterior a etapa [%s] anteriormente ativa", 
						currentStep.desc, originalStep.desc));
			}
		}
		
		removeInvalidNotifications(controlled);
		processSurgery(controlled, forceApplyDelays);
		MapUtils.updateSurgery(controlled);
		SurgeryAgentSocket.broadcastSurgeryChanges(Arrays.asList(controlled.getId()));
		processRoomState(controlled);
	}

	private void processRoomState(Surgery surgery) {
		if (surgery == null) {
			if (state != SurgeryRoomStates.IDLE) {
				LOG.info("[{}] ROOM STATE TRANSITION: [{}] > [{}]", name, state, SurgeryRoomStates.IDLE);
				state = SurgeryRoomStates.IDLE;
				SurgeryAgentSocket.broadcastRoomStateChanged();
			}
			return;
		}

		if (next == surgery) {
			LOG.debug("[{}] NEXT DOES NOT CHANGE THE ROOM STATE", name);
			return;
		} else if (current != surgery) {
			LOG.warn("[{}] UNKNOWN SURGERY. CURRENT: [{}] SURGERY: [{}]", name, current, surgery);
			return;
		}
		SurgeryRoomStates newState = null;
		SurgeryStep step = surgery.getCurrentStep(); 
		if (step == null) {
			newState = SurgeryRoomStates.IDLE;
		} else {
			SurgerySteps current = step.getStep();
			if (current.id == 1) {
				newState = SurgeryRoomStates.IDLE;
			} else {
				switch (SurgerySteps.fromId(current.id-1)) {
				case PATIENT_ARRIVAL:
				case ANESTHETIST_ARRIVAL:
				case SURGEON_ARRIVAL:
					newState = SurgeryRoomStates.SURGERY;
					break;
				case READY:
				case CLEANING:
				case PHARMACY:
				case ROOM_PREPARE:
					newState = SurgeryRoomStates.PREPARATION;
					break;
				case ANESTHESIA_END:
				case ANESTHESIA_START:
				case PATIENT_EXIT:
				case SURGERY_END:
				case SURGERY_START:
				case TIMEOUT:
					newState = SurgeryRoomStates.SURGERY;
					break;
				case PATIENT_CHECK:
				case TRANSPORT_REQ:
				default:
					newState = SurgeryRoomStates.IDLE;
					break;			
				}
			}
		}
		if (newState != null && state != newState) {
			LOG.info("[{}] ROOM STATE TRANSITION: [{}] > [{}]", name, state, newState);
			state = newState;
			SurgeryAgentSocket.broadcastRoomStateChanged();
		}
	}
	
	public SurgeryNotification getSurgeryNotification(int id) {
		for (SurgeryNotification notification : notifications) {
			if (notification.getId() == id) return notification;
		}
		return null;
	}

	public void surgeryRemoved(Surgery surgery) {
		surgeries.remove(surgery);
		removeNotifications(surgery, null, null);
		addNotification(surgery, NotificationTypes.SURGERY_REMOVED, null, surgery.getState().desc);
		if (current == surgery) {
			current = null;
			processRoomState(null);
		} else if (next == surgery) {
			next = null;
		}
		LOG.debug("[{}] SURGERY REMOVED {}", surgery, this);
	}

	public boolean removeNotification(int id) {
		Iterator<SurgeryNotification> it = notifications.iterator();
		while (it.hasNext()) {
			SurgeryNotification notification = it.next();
			if (notification.getId() == id) {
				it.remove();
				SurgeryAgentSocket.broadcastNotificationRemoved(notification);
				return true;
			}
		}
		return false;
	}

	public void removeSurgery(Surgery surgery) {
		surgeries.remove(surgery);
		removeNotifications(surgery, null, null);
		if (current == surgery) {
			LOG.warn("[{}] CURRENT REMOVED", name);
			current = null;
			processRoomState(null);
		} else if (next == surgery) {
			LOG.warn("[{}] NEXT REMOVED", name);
			next = null;
		}
	}
	
	public void addSurgery(Surgery surgery) {
		surgeries.add(surgery);
	}
	
	@Override
	public String toString() {
		return String.format("[%s] CURRENT: [%s] NEXT: [%s]", name, current, next);
	}

	// retorna a cirurgia que será exibida nesta sala no painel de médicos, ou nulo
	public Surgery getCurrentOrNextForSurgeonsPanel() {
		// se a cirurgia atual existe e ainda não foi definida etapa Saída de Paciente:
		if (current != null && !current.getStep(SurgerySteps.PATIENT_EXIT).getFinish().isSet()) {
			// se está marcada para ser exibida, retorna esta cirurgia
			if (current.isSurgeonPanelReady()) return current;
			// caso contrário não exibe nada
			return null;
		}
		
		// se a próxima cirurgia existe
		if (next != null && next.getState() == SurgeryStates.CONFIGURED) {
			// se está marcada para ser exibida, retorna esta cirurgia
			if (next.isSurgeonPanelReady()) return next;
			// caso contrário não exibe nada
			return null;
		}
		
		long now = System.currentTimeMillis();
		// para cada cirurgia da sala:
		for (Surgery surgery : surgeries) {
			// cirurgia atual e pŕoxima já foram validadas e estado deve ser CONFIGURADO
			if (surgery == current || surgery == next || surgery.getState() != SurgeryStates.CONFIGURED) continue;
			// obter data de início e término da configuração da cirurgia
			long startTime = DateUtils.getFromIsoString(surgery.getSetupInterval().getStartDate()).getTimeInMillis();
			long endTime = DateUtils.getFromIsoString(surgery.getSetupInterval().getEndDate()).getTimeInMillis();
			// verificar se a data no mapa é maior que a corrente OU
			// se a data atual está entre a inicial e final da próxima cirurgia
			if (startTime >= now || (now >= startTime && now <= endTime)) {
				// se a cirurgia está marcada para ser exibida, retorna esta cirurgia 
				if (surgery.isSurgeonPanelReady()) {
					return surgery;
				}
				// caso contrário não exibe nada
				return null;
			}
		}
		// não encontrada cirurgia a ser exibida		
		return null;
	}

	// retorna a cirurgia que será exibida nesta sala no painel de acompanhantes, ou nulo
	public List<Surgery> getCurrentOrNextForCompanionPanel() {
		List<Surgery> list = new ArrayList<Surgery>();
		SurgeryConfig config = SurgicalCenterDaemon.getInstance().getConfig();
		
		// se a cirurgia atual existe e há checkin
		if (current != null && current.getTagCheckin() != null) {
			// retorna esta cirurgia
			list.add(current);
		}
		
		// se a próxima cirurgia existe e há checkin
		if (next != null && next.getTagCheckin() != null) {
			// retorna esta cirurgia
			list.add(next);
		}
		
		long now = System.currentTimeMillis();
		// para cada cirurgia da sala:
		for (Surgery surgery : surgeries) {
			// cirurgia atual e pŕoxima já foram validadas e estado deve ser CONFIGURADO
			if (surgery == current || surgery == next) continue;
			// obter data de início e término da configuração da cirurgia
			long startTime = DateUtils.getFromIsoString(surgery.getCurrentInterval().getStartDate()).getTimeInMillis();
			long endTime = DateUtils.getFromIsoString(surgery.getCurrentInterval().getEndDate()).getTimeInMillis() + config.getCpRetainTime() * 60000;
			// verificar se a data no mapa é maior que a corrente OU
			// se a data atual está entre a inicial e final da próxima cirurgia e há checkin
			if ( (startTime >= now || (now >= startTime && now <= endTime)) && surgery.getTagCheckin() != null) {
				// retorna esta cirurgia 
				list.add(surgery);
			}
		}
		// retornar cirurgias		
		return list;
	}

}
