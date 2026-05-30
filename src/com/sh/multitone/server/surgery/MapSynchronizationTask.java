package com.sh.multitone.server.surgery;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.Callable;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.sh.multitone.server.util.Config;
import com.sh.multitone.shared.Surgery;
import com.sh.multitone.shared.SurgeryConfig;
import com.sh.multitone.shared.SurgeryMap;

public class MapSynchronizationTask implements Callable<Void> {
	private static final Logger LOG = LoggerFactory.getLogger(MapSynchronizationTask.class.getName());
	private SurgeryMap map;
	public MapSynchronizationTask(SurgeryMap map) { this.map = map; }
	@Override
	public Void call() throws Exception {
		try {
			LOG.info("MAP SYNCHRONIZATION STARTED");
			
			List<Surgery> addedList = new ArrayList<Surgery>();
			List<Surgery> removedList = new ArrayList<Surgery>();
			
			List<Surgery> local = MapUtils.getLocalSurgeries(map.getId());
			Calendar cal = Calendar.getInstance();
			cal.setTimeInMillis(map.getMapDate());
			List<Surgery> remote = MapUtils.getRemoteSurgeries(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DATE));
			Map<Integer, Boolean> diff = MapUtils.getSurgeriesDiff(local, remote);
			Iterator<Entry<Integer, Boolean>> it = diff.entrySet().iterator();
			while (it.hasNext()) {
				Entry<Integer, Boolean> e = it.next();
				int id = e.getKey();
				boolean add = e.getValue();
				if (add) {
					Surgery surgery = MapUtils.getSurgeryFromMvId(id, remote);
					surgery = MapUtils.createSurgery(map, surgery);
					addedList.add(surgery);
				} else {
					Surgery surgery = MapUtils.getSurgeryFromMvId(id, local);
					Surgery s = SurgicalCenterDaemon.getInstance().getSurgeryById(surgery.getId());
					if (s == null) continue;
					s.setRemoveCounter(s.getRemoveCounter() + 1);
					removedList.add(s);
				}
			}
			if (!addedList.isEmpty()) {
				SurgicalCenterDaemon.getInstance().addSurgeries(map, addedList);
			}
			int removedCount = 0;
			if (!removedList.isEmpty()) {
				SurgeryConfig sc = SurgicalCenterDaemon.getInstance().getSurgeryConfig();
				Iterator<Surgery> i = removedList.iterator();
				while (i.hasNext()) {
					Surgery surgery = i.next();
					if (surgery.getRemoveCounter() >= sc.getMaxSurgeryRemoveCount() ||
							"TASY".equals(Config.get("surgery.mode"))) {
						SurgicalCenterDaemon.getInstance().removeSurgery(map, surgery);
						removedCount++;
					} else {
						LOG.debug("NOT REMOVING YET: {} ({}/{})", surgery.getMvId(), surgery.getRemoveCounter(), sc.getMaxSurgeryRemoveCount());
					}
				}
				SurgicalCenterDaemon.getInstance().resetRemoveCount(map, removedList);
			}
			
			removedCount += SurgicalCenterDaemon.getInstance().checkSurgeriesRemovedTasy(map, remote);
			
			int updatedCount = SurgicalCenterDaemon.getInstance().checkSurgeriesUpdate(map, remote);
			
			LOG.info("MAP SYNCHRONIZATION FINISHED ({} ADDED, {} REMOVED, {} UPDATED)", addedList.size(), removedCount, updatedCount);
			return null;
		} catch (Exception e) {
			LOG.error("MAP SYNCHRONIZATION", e);
			return null;
		} finally {
			SurgicalCenterDaemon.getInstance().synchronizationDone();			
		}
	}

}
