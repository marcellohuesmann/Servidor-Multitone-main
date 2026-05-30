package com.sh.multitone.server.handset;

import java.util.List;

import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.data.ModelData;
import com.sh.multitone.server.SystemBootstrap;
import com.sh.multitone.server.daemons.TransportsDaemon.Transport;
import com.sh.multitone.server.handset.HandsetTaskUserObject.HandsetTaskEventListener;
import com.sh.multitone.server.mobile.MobileTaskManager;
import com.sh.multitone.server.spectralink.manager.SpectralinkTaskManager;
import com.sh.multitone.shared.MetaException;
import com.sh.multitone.shared.StaffGroup.StaffGroupTypes;
import com.sh.multitone.shared.StaffMember;
import com.sh.multitone.shared.task.HandsetMessageAction;
import com.sh.multitone.shared.task.HandsetTaskAction;

public abstract class HandsetTaskManager {
	public static HandsetTaskManager getInstance() {
		if (SystemBootstrap.settings.isSpectralink()) {
			return SpectralinkTaskManager.getInstance();
		} else if (SystemBootstrap.settings.isMobile()) {
			return MobileTaskManager.getInstance();
		} else {
			return null;
		}
	}

	public abstract void addMessage(HandsetMessageAction hma, Object user);

	public abstract HandsetTask addEvent(Object userObject, HandsetTaskAction handsetTaskAction, HandsetTaskEventListener listener);

	public abstract void removeEvent(int id);

	public abstract void changeTaskPriority(int id, int priority);

	public abstract void resetTransport(int idEvent) throws MetaException;

	public abstract List<BaseModel> toModelList(int bedId, Integer surgeryId);

	public abstract void reloadHandsets();

	public abstract List<ModelData> getAgents(StaffGroupTypes groupType, Integer staffGroupId, boolean filterPending);

	public abstract boolean loginHandset(String address, StaffMember staff, Integer... groupIds);

	public abstract boolean logoutHandset(String address);

	public abstract void modifyTransport(int idEvent, Transport event, HandsetTaskAction hta) throws MetaException;

	public abstract boolean isKnown(String destination);
		
	public abstract String cancelAccept(HandsetTask e, String address) throws MetaException;
	
	public abstract String setPause(String address, int minutes) throws MetaException;
}
