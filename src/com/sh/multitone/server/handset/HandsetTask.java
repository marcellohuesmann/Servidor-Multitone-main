package com.sh.multitone.server.handset;

import java.util.List;
import java.util.Map;

import com.extjs.gxt.ui.client.data.BaseModel;
import com.sh.multitone.server.handset.HandsetTaskUserObject.HandsetTaskEventListener;
import com.sh.multitone.shared.task.HandsetTaskAction;

public interface HandsetTask {

	Object getUser();

	BaseModel toModel();

	void handsetsUpdated();

	void reconfigure(Object user, HandsetTaskAction hta);

	int getId();

	HandsetTaskAction getSetup();

	void setMarkedForDeletion(boolean b);

	Map<String, Member> getMembers();

	HandsetTaskEventListener getListener();
	
	int confirmed();
	long getFinishTimer();

	void setFinishTimer(long currentTimeMillis);

	int getPriority();

	List<String> getDeleteList();

	int finished();
	
	boolean checkDone();

	long getT0();

	boolean isMarkedForDeletion();

	int refreshMembers();

	SupervisorInfo getNoAgent();

	Member getIdlest();

	int getTotalCyclicMembers();

	void setTotalCyclicMembers(int size);

	int rejected();

	SupervisorInfo getTotalRejection();

	SupervisorInfo getAcceptTimeout();

	int getIdEvent();

	int started();

}
