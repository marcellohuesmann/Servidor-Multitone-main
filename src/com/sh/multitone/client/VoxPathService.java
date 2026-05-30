package com.sh.multitone.client;

import java.util.List;

import com.extjs.gxt.ui.client.data.BaseTreeModel;
import com.google.gwt.user.client.rpc.RemoteService;
import com.google.gwt.user.client.rpc.RemoteServiceRelativePath;
import com.sh.multitone.shared.KeyValueModel;
import com.sh.multitone.shared.MetaException;
import com.sh.multitone.shared.voxpath.AcdStateConfig;
import com.sh.multitone.shared.voxpath.App;
import com.sh.multitone.shared.voxpath.Holiday;
import com.sh.multitone.shared.voxpath.HolidayOverwrite;
import com.sh.multitone.shared.voxpath.TimeTable;

/**
 * The client side stub for the RPC service.
 */
@RemoteServiceRelativePath("voxpath")
public interface VoxPathService extends RemoteService {

	App loadApplication(int i) throws MetaException;

	List<KeyValueModel> loadApplications() throws MetaException;

	void deleteApplication(int id) throws MetaException;

	int saveApplication(App app) throws MetaException;

	boolean hasApplicationChanged(App app) throws MetaException;

	KeyValueModel cloneApplication(int id) throws MetaException;

	BaseTreeModel retrieveDirContents(String path, boolean dirOnly) throws MetaException;

	List<Holiday> retrieveHolidays() throws MetaException;

	List<TimeTable> retrieveTimeTables() throws MetaException;

	List<HolidayOverwrite> retrieveTimeTableHolidays(int id) throws MetaException;

	TimeTable createTimeTable() throws MetaException;

	Holiday createHoliday() throws MetaException;

	void updateTimeTable(TimeTable tt) throws MetaException;

	void updateHoliday(Holiday h) throws MetaException;

	void updateTimeTableHoliday(HolidayOverwrite h) throws MetaException;

	List<Holiday> importHolidays(int year) throws MetaException;

	void deleteTimeTable(int id) throws MetaException;

	void deleteHoliday(int id) throws MetaException;

	AcdStateConfig getAcdStateConfig() throws MetaException;
}
