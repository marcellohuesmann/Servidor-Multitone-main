package com.sh.multitone.client;

import java.util.List;
import java.util.Map;

import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.data.BaseTreeModel;
import com.extjs.gxt.ui.client.data.FilterPagingLoadConfig;
import com.extjs.gxt.ui.client.data.ListLoadConfig;
import com.extjs.gxt.ui.client.data.ListLoadResult;
import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.data.PagingLoadConfig;
import com.extjs.gxt.ui.client.data.PagingLoadResult;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.shared.Asset;
import com.sh.multitone.shared.Badge;
import com.sh.multitone.shared.Bed;
import com.sh.multitone.shared.BedSetupData;
import com.sh.multitone.shared.BedTask;
import com.sh.multitone.shared.BroadcastGroup;
import com.sh.multitone.shared.CategorySeriesData;
import com.sh.multitone.shared.CentrakMonitor;
import com.sh.multitone.shared.CentrakTagControl;
import com.sh.multitone.shared.ConsoleCategory;
import com.sh.multitone.shared.ConsoleInterface;
import com.sh.multitone.shared.EventCategory;
import com.sh.multitone.shared.EventData;
import com.sh.multitone.shared.EventType;
import com.sh.multitone.shared.ExportSettings;
import com.sh.multitone.shared.ExportSettings.ExportFormat;
import com.sh.multitone.shared.ExportSettings.ExportTypes;
import com.sh.multitone.shared.FilterData;
import com.sh.multitone.shared.GraphFilter;
import com.sh.multitone.shared.HandsetAlarmSetup;
import com.sh.multitone.shared.HandsetRecord;
import com.sh.multitone.shared.HandsetSensors;
import com.sh.multitone.shared.KeyValueModel;
import com.sh.multitone.shared.LoggerRecord;
import com.sh.multitone.shared.LoggerRecord.LogLevel;
import com.sh.multitone.shared.MarqueeControllerInterface;
import com.sh.multitone.shared.MarqueeInterface;
import com.sh.multitone.shared.MsfStateReason;
import com.sh.multitone.shared.MvMonitor;
import com.sh.multitone.shared.Preferences;
import com.sh.multitone.shared.Reader;
import com.sh.multitone.shared.ReaderInterface;
import com.sh.multitone.shared.RecordChange;
import com.sh.multitone.shared.Session;
import com.sh.multitone.shared.SimulData;
import com.sh.multitone.shared.StaffGroup;
import com.sh.multitone.shared.StaffGroup.StaffGroupTypes;
import com.sh.multitone.shared.StaffMember;
import com.sh.multitone.shared.StaffMember.StaffDevices;
import com.sh.multitone.shared.Surgery;
import com.sh.multitone.shared.SurgeryConfig;
import com.sh.multitone.shared.SurgeryMap;
import com.sh.multitone.shared.SurgeryMap.SurgeryMapStates;
import com.sh.multitone.shared.SurgeryMap.SurgeryRoomStates;
import com.sh.multitone.shared.SurgeryNotification;
import com.sh.multitone.shared.SurgeryRoomInfo;
import com.sh.multitone.shared.SurgeryStep.SurgerySteps;
import com.sh.multitone.shared.SurgicalCenter;
import com.sh.multitone.shared.SystemMonitor;
import com.sh.multitone.shared.TapPagingTerminalInterface;
import com.sh.multitone.shared.TapRemoteEntryInterface;
import com.sh.multitone.shared.TextApplication;
import com.sh.multitone.shared.TextCall;
import com.sh.multitone.shared.TransportRequest;
import com.sh.multitone.shared.TransportRequestData;
import com.sh.multitone.shared.TransportRequestData.TransportDataTypes;
import com.sh.multitone.shared.TransportSetup;
import com.sh.multitone.shared.TreeFolder;
import com.sh.multitone.shared.User;
import com.sh.multitone.shared.User.UserChildTables;
import com.sh.multitone.shared.task.HandsetScreen;
import com.sh.multitone.shared.task.HandsetTaskAction;
import com.sh.multitone.shared.task.Task;

/**
 * The async counterpart of <code>BackendService</code>.
 */
public interface BackendServiceAsync {
	void login(String usuario, String md5, AsyncCallback<User> callback);

	void getSession(AsyncCallback<Session> callback);

	void logout(AsyncCallback<Void> callback);

	void changePwd(String md5Old, String md5New, AsyncCallback<Void> callback);

	void getUsers(ListLoadConfig config, AsyncCallback<ListLoadResult<User>> callback);

	void deleteUser(int id, AsyncCallback<Void> callback);

	void updateUsers(List<RecordChange> modifiedRecords, AsyncCallback<Void> callback);

	void createUser(User user, AsyncCallback<Integer> callback);

	void updateUserChildTable(int userId, List<Integer> list,
			UserChildTables tableData, AsyncCallback<Void> callback);

	void getSettings(AsyncCallback<BaseModel> callback);

	void setSettings(BaseModel settings, AsyncCallback<Void> asyncCallback);

	void getSetting(String key, AsyncCallback<String> callback);

	void testEmail(BaseModel settings, BaseModel test,
			AsyncCallback<Void> callback);

	void getEvents(int hours, List<Integer> filters, FilterPagingLoadConfig loadConfig,
			AsyncCallback<PagingLoadResult<ModelData>> asyncCallback);

	void getAlarms(int hours, List<Integer> filters, FilterPagingLoadConfig loadConfig,
			AsyncCallback<PagingLoadResult<ModelData>> asyncCallback);

	void downloadLogs(AsyncCallback<String> callback);

	void getLoggers(AsyncCallback<ListLoadResult<LoggerRecord>> callback);

	void updateLoggers(Map<String, LogLevel> modified,
			AsyncCallback<Void> callback);

	void deleteWing(int id, AsyncCallback<Void> callback);

	void deleteRoom(int id, AsyncCallback<Void> callback);

	void deleteBed(int id, AsyncCallback<Void> callback);

	void getEventTypes(ListLoadConfig config,
			AsyncCallback<ListLoadResult<EventType>> callback);

	void deleteEventType(int id, AsyncCallback<Void> callback);

	void updateEventTypes(List<RecordChange> modifiedRecords,
			AsyncCallback<Void> callback);

	void createEventType(EventType iface, AsyncCallback<Integer> callback);

	void testPage(String msg, AsyncCallback<Void> callback);

	void getEventList(AsyncCallback<List<BaseModel>> asyncCallback);

	void getSetupData(List<String> keys,
			AsyncCallback<Map<String, List<? extends BaseModel>>> callback);

	void getAllBeds(List<Integer> eventTypesFilter, FilterPagingLoadConfig loadConfig,
			AsyncCallback<PagingLoadResult<ModelData>> asyncCallback);

	<L extends ListLoadConfig> void getPdf(L config, ExportTypes export,
			AsyncCallback<String> callback);

	void getTsv(ListLoadConfig config, ExportTypes export, ExportFormat format,
			AsyncCallback<String> callback);

	void getActivityVolumeSeries(GraphFilter filter,
			AsyncCallback<ListLoadResult<ModelData>> asyncCallback);

	void getAttendancePerformanceSeries(GraphFilter filter,
			AsyncCallback<Map<Integer, List<ModelData>>> callback);

	void getHourlyActivitySeries(GraphFilter filter,
			AsyncCallback<List<Integer>> callback);

	void getSimulData(AsyncCallback<SimulData> callback);

	void simulTapEvent(int idBed, String eventType, boolean cancel,
			AsyncCallback<Void> callback);

	void getGraphTsv(ExportSettings settings, AsyncCallback<String> callback);

	void createTapPagingTerminalInterface(TapPagingTerminalInterface iface,
			AsyncCallback<Void> callback);

	void updateTapPagingTerminalInterface(TapPagingTerminalInterface iface,
			AsyncCallback<Void> callback);

	void updateTapRemoteEntryInterface(TapRemoteEntryInterface iface,
			AsyncCallback<Void> callback);

	void deleteTapPagingTerminalInterface(int id, AsyncCallback<Void> callback);

	void getCommPorts(AsyncCallback<List<String>> callback);

	void getInterfaceStatus(AsyncCallback<SystemMonitor> callback);

	void getBroadcastGroups(ListLoadConfig loadConfig,
			AsyncCallback<ListLoadResult<BroadcastGroup>> asyncCallback);

	void createBroadcastGroup(BroadcastGroup newEventType,
			AsyncCallback<Integer> asyncCallback);

	void deleteBroadcastGroup(int id, AsyncCallback<Void> asyncCallback);

	void updateBroadcastGroups(List<RecordChange> changes,
			AsyncCallback<Void> asyncCallback);

	void getHandsets(FilterPagingLoadConfig loadConfig,
			AsyncCallback<PagingLoadResult<HandsetRecord>> asyncCallback);

	void updateHandset(List<RecordChange> changes,
			AsyncCallback<Void> asyncCallback);

	void createHandset(HandsetRecord newHandset,
			AsyncCallback<Integer> asyncCallback);

	void deleteHandset(int id, AsyncCallback<Void> asyncCallback);

	void updateGroup(HandsetRecord handset, List<BroadcastGroup> groups,
			AsyncCallback<String> asyncCallback);

	void getTasks(FilterPagingLoadConfig config,
			AsyncCallback<List<Task>> callback);

	void saveTask(Task group, AsyncCallback<Integer> callback);

	void deleteTask(int id, AsyncCallback<Void> callback);

	void testMsf(Bed simulBed, EventType simulEventType,
			HandsetRecord simulHandset, String format, HandsetScreen msf,
			AsyncCallback<String> asyncCallback);

	void updateBedTasks(List<Integer> beds, List<BedTask> actions, AsyncCallback<Void> asyncCallback);

	void updateSpectralinkInterface(BaseModel iface,
			AsyncCallback<Void> asyncCallback);

	void previewImportHandsets(String encoding, boolean skipFirstLine,
			AsyncCallback<List<List<String>>> callback);

	void importHandsets(boolean deleteBefore, boolean skipFirstLine,
			boolean ignoreDuplicates, String encoding, int addressCol,
			int nameCol, String md5Pwd, AsyncCallback<String> callback);

	void getMsfLog(FilterPagingLoadConfig loadConfig,
			AsyncCallback<PagingLoadResult<ModelData>> asyncCallback);

	void getTapLog(FilterPagingLoadConfig config,
			AsyncCallback<PagingLoadResult<ModelData>> callback);

	void tapTest(String address, String message, AsyncCallback<Void> callback);

	void deleteHandsetAlarmSetup(int handsetAlarmSetupId,
			AsyncCallback<Void> asyncCallback);

	void getHandsetAlarmSetupList(AsyncCallback<List<HandsetAlarmSetup>> asyncCallback);

	void saveHandsetAlarmSetup(HandsetAlarmSetup setup,
			AsyncCallback<Integer> asyncCallback);

	void getHandsetLog(FilterPagingLoadConfig config,
			AsyncCallback<PagingLoadResult<ModelData>> callback);

	void cancelEvent(int id, String reason, String md5Pwd,
			AsyncCallback<Void> callback);

	void testBroadcast(int idBroadcastGroup, String text,
			AsyncCallback<String> callback);

	void sendMvData(Map<String, String> map, 
			AsyncCallback<Void> asyncCallback);

	void getMvData(AsyncCallback<MvMonitor> asyncCallback);

	void getEventCategories(ListLoadConfig loadConfig, AsyncCallback<ListLoadResult<EventCategory>> asyncCallback);
 
	void updateEventCategories(List<RecordChange> changes, AsyncCallback<Void> asyncCallback);

	void createEventCategory(EventCategory newEventCategory,
			AsyncCallback<Integer> asyncCallback);

	void deleteEventCategory(int id, AsyncCallback<Void> callback);

	void getFilterData(AsyncCallback<FilterData> callback);

	void deleteBuilding(int id, AsyncCallback<Void> asyncCallback);

	void getWings(List<Integer> buildingIds,
			AsyncCallback<List<KeyValueModel>> asyncCallback);

	void getCleaningAvg(GraphFilter filter,
			AsyncCallback<List<ModelData>> asyncCallback);

	void getReportFile(ExportTypes type, ExportSettings settings, GraphFilter filter,
			AsyncCallback<String> asyncCallback);

	void generateRegExp(List<String> args, AsyncCallback<String> callback);

	void generateEvent(Integer bedId, Integer idEventType,
			AsyncCallback<Void> asyncCallback);

	void finishEvent(Integer bedId, Integer idEventType,
			AsyncCallback<Void> asyncCallback);

	void getBedSetup(AsyncCallback<BedSetupData> asyncCallback);

	void createBuilding(AsyncCallback<BaseTreeModel> asyncCallback);

	void createWing(int buildingId, AsyncCallback<BaseTreeModel> asyncCallback);
	
	void createRoom(int wingId, AsyncCallback<BaseTreeModel> asyncCallback);
	
	void createBed(int roomId, AsyncCallback<BaseTreeModel> asyncCallback);

	void updateBedSetup(List<RecordChange> modifiedRecords, AsyncCallback<Void> asyncCallback);

	void createReaderInterface(ReaderInterface iface,
			AsyncCallback<Void> callback);

	void updateReaderInterface(ReaderInterface iface,
			AsyncCallback<Void> callback);

	void deleteReaderInterface(int id, AsyncCallback<Void> callback);

	void getReaders(ListLoadConfig config, Integer interfaceId,
			AsyncCallback<ListLoadResult<Reader>> callback);

	void getReaders(AsyncCallback<TreeFolder> callback);

	void deleteReader(int id, AsyncCallback<Void> callback);

	void updateReaders(List<RecordChange> modifiedRecords, AsyncCallback<Void> callback);

	void createReader(Reader user, AsyncCallback<Integer> callback);

	void getBadges(FilterPagingLoadConfig config,
			AsyncCallback<PagingLoadResult<Badge>> callback);

	void deleteBadge(int id, AsyncCallback<Void> callback);

	void updateBadges(List<RecordChange> modifiedRecords,
			AsyncCallback<Void> callback);

	void createBadge(Badge card, AsyncCallback<Integer> callback);

	void importBadges(boolean deleteBefore, boolean skipFirstLine,
			boolean ignoreDuplicates, String encoding, int cardCol,
			int nameCol, String md5Pwd, AsyncCallback<String> callback);

	void getAttendances(FilterPagingLoadConfig loadConfig,
			AsyncCallback<PagingLoadResult<ModelData>> callback);

	void getTextCalls(ListLoadConfig loadConfig, 
			AsyncCallback<ListLoadResult<TextCall>> asyncCallback);

	void createTextCall(TextCall newTextCall,
			AsyncCallback<Integer> asyncCallback);

	void updateTextCalls(List<RecordChange> changes,
			AsyncCallback<Void> asyncCallback);

	void deleteTextCall(int id, AsyncCallback<Void> asyncCallback);

	void doMaintenance(AsyncCallback<Void> callback);

	void simulTapExpression(String expression, AsyncCallback<Void> callback);

	void getTransportRequestData(AsyncCallback<TransportRequestData> asyncCallback);

	void requestTransport(Integer transportId, HandsetTaskAction setup, TransportRequest request, boolean reconfigure, AsyncCallback<Integer> callback);

	void getTransportList(AsyncCallback<List<BaseModel>> asyncCallback);

	void cancelTransport(Integer integer, String reason, String md5, AsyncCallback<Void> asyncCallback);

	void getTransports(int hours, FilterPagingLoadConfig loadConfig,
			AsyncCallback<PagingLoadResult<ModelData>> asyncCallback);

	void getMsfLogTransport(FilterPagingLoadConfig loadConfig,
			AsyncCallback<PagingLoadResult<ModelData>> asyncCallback);

	void getAgents(StaffGroupTypes groupType, Integer staffGroupId, boolean filterPending, 
			AsyncCallback<ListLoadResult<ModelData>> asyncCallback);

	void getTransportGraph(int hours, AsyncCallback<List<Integer>> asyncCallback);

	void updateTransportData(TransportDataTypes type,
			List<RecordChange> changes, AsyncCallback<Void> asyncCallback);

	void createTransportData(TransportDataTypes type, KeyValueModel newItem,
			AsyncCallback<Integer> asyncCallback);

	void deleteTransportData(TransportDataTypes type, int id,
			AsyncCallback<Void> asyncCallback);

	void saveTransportSetup(TransportSetup setup,
			AsyncCallback<Void> asyncCallback);

	void getTransportSetup(AsyncCallback<TransportSetup> asyncCallback);

	void testMsf(Bed bed0, Bed bed1, String transportType,
			String transportReason, HandsetRecord simulHandset,
			Integer priority, String format, String format2, HandsetScreen msf,
			AsyncCallback<String> asyncCallback);

	void getFreeSwitchStatus(AsyncCallback<String> asyncCallback);

	void getMvStatusList(AsyncCallback<List<ModelData>> asyncCallback);

	void createSector(AsyncCallback<KeyValueModel> asyncCallback);

	void deleteSector(int id, AsyncCallback<Void> asyncCallback);

	void updateSectors(List<RecordChange> modifiedRecords,
			AsyncCallback<Void> asyncCallback);

	void getTransportVolumeSeries(GraphFilter filter,
			AsyncCallback<ListLoadResult<ModelData>> callback);

	void getTransportDailySeries(GraphFilter filter,
			AsyncCallback<ListLoadResult<ModelData>> callback);

	void getTransportStatusSeries(GraphFilter filter,
			AsyncCallback<ListLoadResult<ModelData>> asyncCallback);

	void getTransportPerformanceSeries(GraphFilter filter,
			AsyncCallback<ListLoadResult<ModelData>> asyncCallback);

	void getTransportAverageDurationSeries(GraphFilter filter,
			AsyncCallback<ListLoadResult<ModelData>> asyncCallback);

	void getTransportTotalHourlySeries(GraphFilter filter,
			AsyncCallback<List<ModelData>> callback);

	void getTransportSectorHourlySeries(GraphFilter filter,
			AsyncCallback<Map<String, List<ModelData>>> callback);

	void getTransportHandsetSeries(GraphFilter filter,
			AsyncCallback<CategorySeriesData> asyncCallback);

	void getTransportAgentSeries(GraphFilter filter,
			AsyncCallback<CategorySeriesData> asyncCallback);

	void getTransportTotalMonthlySeries(GraphFilter filter,
			AsyncCallback<List<ModelData>> asyncCallback);

	void getPatientIntegration(PagingLoadConfig loadConfig,
			AsyncCallback<PagingLoadResult<ModelData>> asyncCallback);

	void getConfig(List<String> asList,
			AsyncCallback<Map<String, String>> asyncCallback);
	
	void setConfig(String key, String value, AsyncCallback<Void> asyncCallback);

	void createMarqueeControllerInterface(MarqueeControllerInterface iface,
			AsyncCallback<Void> callback);

	void updateMarqueeControllerInterface(MarqueeControllerInterface iface,
			AsyncCallback<Void> callback);

	void deleteMarqueeControllerInterface(int id, AsyncCallback<Void> callback);

	void createConsoleInterface(ConsoleInterface iface,
			AsyncCallback<Void> callback);

	void updateConsoleInterface(ConsoleInterface iface,
			AsyncCallback<Void> callback);

	void deleteConsoleInterface(int id, AsyncCallback<Void> callback);

	void updateConsoleCategories(int consoleId, List<ConsoleCategory> categories,
			AsyncCallback<Void> callback);

	void updateConsoleLocations(int consoleId, List<Integer> locations,
			AsyncCallback<Void> callback);

	void getConsoleAudio(AsyncCallback<List<String>> asyncCallback);

	void getBedSetupR5Ext(AsyncCallback<BaseTreeModel> callback);

	void createMarqueeInterface(MarqueeInterface iface,
			AsyncCallback<Void> callback);

	void updateMarqueeInterface(MarqueeInterface iface,
			AsyncCallback<Void> callback);

	void deleteMarqueeInterface(int id, AsyncCallback<Void> callback);

	void updateMarqueeCategories(int marqueeId, List<Integer> categories,
			AsyncCallback<Void> callback);

	void updateMarqueeLocations(int marqueeId, List<Integer> locations,
			AsyncCallback<Void> callback);

	void previewImportStaffMembers(String encoding, boolean skipFirstLine,
			AsyncCallback<List<List<String>>> callback);

	void importStaffMembers(boolean deleteBefore, boolean skipFirstLine,
			boolean ignoreDuplicates, String encoding, int nameCol, int remCol,
			int regCol, int cardCol, int pagerCol,String md5Pwd,
			AsyncCallback<String> callback);

	void previewImportBadges(String encoding, boolean skipFirstLine,
			AsyncCallback<List<List<String>>> callback);

	void getStaffMembers(FilterPagingLoadConfig config,
			List<StaffDevices> filters, AsyncCallback<PagingLoadResult<StaffMember>> callback);

	void deleteStaffMember(int id, AsyncCallback<Void> callback);

	void updateStaffMember(List<RecordChange> modifiedRecords,
			AsyncCallback<Void> callback);

	void createStaffMember(StaffMember staffMember, AsyncCallback<Integer> callback);

	void getConsoleDialplan(ListLoadConfig loadConfig, int consoleId,
			AsyncCallback<ListLoadResult<ModelData>> asyncCallback);

	void updateConsoleBeds(List<RecordChange> changes,
			AsyncCallback<Void> asyncCallback);

	void updatePreferences(Preferences p, AsyncCallback<Void> callback);

	void getTextApplications(ListLoadConfig config,
			AsyncCallback<ListLoadResult<TextApplication>> callback);

	void createTextApplication(TextApplication ta,
			AsyncCallback<Integer> callback);

	void updateTextApplications(List<RecordChange> changes,
			AsyncCallback<Void> callback);

	void deleteTextApplication(int id, AsyncCallback<Void> callback);

	void getStaffGroups(ListLoadConfig loadConfig,
			AsyncCallback<ListLoadResult<StaffGroup>> asyncCallback);

	void updateStaffGroups(List<RecordChange> changes,
			AsyncCallback<Void> asyncCallback);

	void createStaffGroup(StaffGroup newGroup,
			AsyncCallback<Integer> asyncCallback);

	void deleteStaffGroup(int id, AsyncCallback<Void> asyncCallback);

	void getGroupMembersData(int staffGroupId,
			AsyncCallback<ModelData> asyncCallback);

	void updateGroupMembers(int staffGroupId, List<Integer> list, AsyncCallback<Void> asyncCallback);

	void updateMemberGroups(int staffMemberId, List<Integer> list,
			AsyncCallback<Void> callback);

	void getEventHourlySeries(int hours, String eventTypeFilters, AsyncCallback<Map<String, List<ModelData>>> callback);

	void agentLogin(String address, StaffMember staff, AsyncCallback<Void> asyncCallback);

	void agentLogout(List<String> addresses, AsyncCallback<Void> callback);

	void getTreeEventTypes(AsyncCallback<TreeFolder> callback);

	void getTask(int id, AsyncCallback<Task> callback);

	void resetTransport(int id, AsyncCallback<Void> callback);

	void getSurgicalSuits(ListLoadConfig config,
			AsyncCallback<ListLoadResult<SurgicalCenter>> callback);

	void deleteSurgicalSuit(int id, AsyncCallback<Void> callback);

	void updateSurgicalSuits(List<RecordChange> modifiedRecords,
			AsyncCallback<Void> callback);

	void createSurgicalSuit(SurgicalCenter surgicalCenter,
			AsyncCallback<Integer> callback);
	
	void getSurgeryConfig(AsyncCallback<SurgeryConfig> callback);

	void getSurgeryMap(int y, int m, int d, AsyncCallback<SurgeryMap> callback);

	void saveSurgeryMap(SurgeryMap map, AsyncCallback<Void> callback);

	void synchronizeMap(SurgeryMap map, AsyncCallback<SurgeryMap> callback);

	void setSurgeryMapState(SurgeryMap map, SurgeryMapStates toState,
			AsyncCallback<SurgeryMapStates> asyncCallback);

	void updateSurgeryStep(Surgery surgery, SurgerySteps step, EventData data,
			AsyncCallback<Surgery> callBack);

	void getCurrentSurgeryMap(int id, AsyncCallback<SurgeryMap> asyncCallback);

	void getSurgeryNotifications(AsyncCallback<List<SurgeryNotification>> callback);

	void getSurgeryNotification(int notificationId,AsyncCallback<SurgeryNotification> callback);

	void getSurgeryRoomStates(
			AsyncCallback<Map<Integer, SurgeryRoomStates>> callback);

	void getSurgeries(List<Integer> surgeriesIds, AsyncCallback<List<Surgery>> asyncCallback);
 
	void removeSurgery(Surgery surgery, boolean cancel, String remarks, AsyncCallback<Void> asyncCallback);

	void enterEditMode(SurgeryMap map, AsyncCallback<Void> asyncCallback);

	void exitEditMode(SurgeryMap map, AsyncCallback<Void> asyncCallback);

	void removeSurgeryNotification(int id, AsyncCallback<Void> asyncCallback);

	void resetSurgeryMap(SurgeryMap map, AsyncCallback<SurgeryMap> asyncCallback);

	void getPatientIntegrationFromSurgery(int surgeryId,
			AsyncCallback<ModelData> callback);

	void getSurgeryTransport(int surgeryId, AsyncCallback<ModelData> callback);

	void surgeryTransportRequested(int id, Integer newTransportId, AsyncCallback<Void> asyncCallback);

	void getSurgeryRoomInfo(
			AsyncCallback<Map<Integer, SurgeryRoomInfo>> asyncCallback);

	void updateSurgeryRoomAgent(int mapId, int roomId, boolean nr, Integer agentId, AsyncCallback<Void> asyncCallback);

	void getSurgeryMonitorData(AsyncCallback<ModelData> callback);

	void updatePatientDelay(int surgeryId, Integer patientDelayId, AsyncCallback<Void> callback);

	void refreshSurgeryData(int id, AsyncCallback<Surgery> asyncCallback);

	void finishHandsetTask(int id, AsyncCallback<Void> asyncCallback);

	void getBaseStations(ListLoadConfig loadConfig,
			AsyncCallback<ListLoadResult<ModelData>> asyncCallback);

	void updateBaseStations(List<RecordChange> changes,
			AsyncCallback<Void> asyncCallback);

	void createBaseStation(ModelData newBaseStation,
			AsyncCallback<Integer> asyncCallback);

	void deleteBaseStation(int id, AsyncCallback<Void> asyncCallback);

	void readHandsetSensors(String address,
			AsyncCallback<HandsetSensors> asyncCallback);

	void writeHandsetSensors(String address, HandsetSensors config,
			AsyncCallback<Void> asyncCallback);

	void getHandsetSensorEvents(FilterPagingLoadConfig config,
			AsyncCallback<PagingLoadResult<ModelData>> asyncCallback);

	void getMsfLogSensors(FilterPagingLoadConfig config,
			AsyncCallback<PagingLoadResult<ModelData>> callback);

	void finishHandsetEvent(int id, AsyncCallback<Void> asyncCallback);

	void saveSurgery(Surgery surgery, AsyncCallback<Void> asyncCallback);

	void getSurgeries(int mapId, AsyncCallback<List<Surgery>> callback);

	void restoreSurgery(int surgeryId, AsyncCallback<Void> asyncCallback);

	void updateBedCentrakMonitors(int bedId, List<Integer> selection,
			AsyncCallback<Void> asyncCallback);

	void getTagAssociationMonitors(List<Integer> monitorTypes, 
			AsyncCallback<List<KeyValueModel>> asyncCallback);

	void updateSurgeryTag(Surgery surgery, int tag, int monitor, boolean force,
			AsyncCallback<Integer> asyncCallback);

	void addTestSurgery(SurgeryMap map, Surgery s, 
			AsyncCallback<Surgery> asyncCallback);

	void removeSurgeryTag(Surgery surgery, int tag, AsyncCallback<Void> callback);

	void getCentrakMonitors(ListLoadConfig loadConfig,
			AsyncCallback<ListLoadResult<CentrakMonitor>> asyncCallback);

	void updateCentrakMonitors(List<RecordChange> changes,
			AsyncCallback<Void> asyncCallback);

	void createCentrakMonitor(CentrakMonitor newCentrakMonitor,
			AsyncCallback<Integer> asyncCallback);

	void deleteCentrakMonitor(int id, AsyncCallback<Void> asyncCallback);

	void getActiveCentrakTags(AsyncCallback<List<ModelData>> asyncCallback);

	void getAssets(FilterPagingLoadConfig loadConfig,
			AsyncCallback<PagingLoadResult<Asset>> asyncCallback);

	void createAsset(Asset newAsset, AsyncCallback<Integer> asyncCallback);

	void deleteAsset(int id, AsyncCallback<Void> asyncCallback);

	void updateAssetTag(Asset asset, int tag, int monitor, boolean force,
			AsyncCallback<Asset> callback);

	void removeAssetTag(int assetId, int tag, AsyncCallback<Void> callback);

	void updateStaffMemberTag(StaffMember agent, int tag, int monitor,
			boolean force, AsyncCallback<StaffMember> callback);

	void removeStaffMemberTag(int staffMemberId, int tag,
			AsyncCallback<Void> callback);

	void updateAssets(List<RecordChange> changes, AsyncCallback<Void> asyncCallback);

	void getSessions(AsyncCallback<ListLoadResult<User>> asyncCallback);

	void getCentrakTrackingData(int surgeryId, int staffId, int assetId,
			int time, AsyncCallback<ListLoadResult<ModelData>> callback);

	void getSurgeryByMvId(int mvId, AsyncCallback<Surgery> callback);

	void getStaffMemberByRegistration(int registration,
			AsyncCallback<StaffMember> callback);

	void checkoutTag(int tag, String code, AsyncCallback<String> callback);

	void getCentrakTrackingReport(FilterPagingLoadConfig config, AsyncCallback<PagingLoadResult<ModelData>> asyncCallback);

	void getSurgeryByMvAttId(int attId, AsyncCallback<Surgery> callback);

	void getCleaningNoc(FilterPagingLoadConfig loadConfig, AsyncCallback<PagingLoadResult<ModelData>> asyncCallback);

	void getCleaningNocAvg(FilterPagingLoadConfig loadConfig, AsyncCallback<PagingLoadResult<ModelData>> asyncCallback);

	void updateSurgeryLocation(int tag, int monitor, AsyncCallback<Integer> asyncCallback);

	void createCentrakTagControl(CentrakTagControl tc,
			AsyncCallback<CentrakTagControl> callback);

	void deleteCentrakTagControl(int id, AsyncCallback<Void> callback);

	void getCentrakTagControl(ListLoadConfig config,
			AsyncCallback<ListLoadResult<CentrakTagControl>> callback);

	void updateCentrakTagControl(List<RecordChange> changes,
			AsyncCallback<Void> callback);

	void getSurgeonsMonitorData(AsyncCallback<List<ModelData>> callback);

	void getWebAgentEvents(String extension,
			AsyncCallback<List<BaseModel>> asyncCallback);

	void updateWebAgent(String extension, int eventId, String command, AsyncCallback<Void> asyncCallback);

	void updateUserPreferences(int userId, Preferences pref,
			AsyncCallback<Void> callback);

	void getCompanionMonitorData(AsyncCallback<List<ModelData>> asyncCallback);
	
	void deleteKeyValueModelRecord(String table, String idField, int id, AsyncCallback<Void> asyncCallback);

	void updateKeyValueModelTable(String table, String idField, List<RecordChange> modifiedRecords, AsyncCallback<Void> asyncCallback);

	void createKeyValueModelRecord(String table, String valueField, KeyValueModel data, AsyncCallback<Integer> asyncCallback);	

	void getMsfStateReasons(ListLoadConfig config, AsyncCallback<ListLoadResult<MsfStateReason>> asyncCallback);

	void deleteMsfStateReason(int id, AsyncCallback<Void> asyncCallback);

	void updateMsfStateReason(List<RecordChange> modifiedRecords, AsyncCallback<Void> asyncCallback);

	void createMsfStateReason(MsfStateReason reason, AsyncCallback<Integer> asyncCallback);
}
