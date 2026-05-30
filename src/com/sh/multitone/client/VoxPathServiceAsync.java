package com.sh.multitone.client;

import java.util.List;

import com.extjs.gxt.ui.client.data.BaseTreeModel;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.shared.KeyValueModel;
import com.sh.multitone.shared.voxpath.AcdStateConfig;
import com.sh.multitone.shared.voxpath.App;
import com.sh.multitone.shared.voxpath.Holiday;
import com.sh.multitone.shared.voxpath.HolidayOverwrite;
import com.sh.multitone.shared.voxpath.TimeTable;


/**
 * The async counterpart of <code>GreetingService</code>.
 */
public interface VoxPathServiceAsync {

	void loadApplication(int i, AsyncCallback<App> asyncCallback);
 
	void loadApplications(AsyncCallback<List<KeyValueModel>> asyncCallback);

	void deleteApplication(int id, AsyncCallback<Void> asyncCallback);

	void saveApplication(App app, AsyncCallback<Integer> callback);

	void hasApplicationChanged(App app, AsyncCallback<Boolean> callback);

	void cloneApplication(int id, AsyncCallback<KeyValueModel> asyncCallback);

	void retrieveDirContents(String path, boolean dirOnly, AsyncCallback<BaseTreeModel> callback);

	void retrieveHolidays(AsyncCallback<List<Holiday>> callback);

	void retrieveTimeTables(AsyncCallback<List<TimeTable>> callback);

	void retrieveTimeTableHolidays(int id, AsyncCallback<List<HolidayOverwrite>> callback);

	void createTimeTable(AsyncCallback<TimeTable> callback);

	void createHoliday(AsyncCallback<Holiday> callback);

	void updateTimeTable(TimeTable tt, AsyncCallback<Void> callback);

	void updateHoliday(Holiday h, AsyncCallback<Void> callback);

	void updateTimeTableHoliday(HolidayOverwrite h, AsyncCallback<Void> callback);

	void importHolidays(int year, AsyncCallback<List<Holiday>> callback);

	void deleteTimeTable(int id, AsyncCallback<Void> callback);

	void deleteHoliday(int id, AsyncCallback<Void> callback);

	void getAcdStateConfig(AsyncCallback<AcdStateConfig> callback);
}
