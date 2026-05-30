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
import com.google.gwt.user.client.rpc.RemoteService;
import com.google.gwt.user.client.rpc.RemoteServiceRelativePath;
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
import com.sh.multitone.shared.MetaException;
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
 * The client-side stub for the RPC service.
 */
@RemoteServiceRelativePath("backend")
public interface BackendService extends RemoteService {
	User login(String usuario, String md5) throws MetaException;

	Session getSession() throws MetaException;

	void logout();

	void changePwd(String md5Old, String md5New) throws MetaException;

	ListLoadResult<User> getUsers(ListLoadConfig config) throws MetaException;

	void deleteUser(int id) throws MetaException;

	void updateUsers(List<RecordChange> modifiedRecords) throws MetaException;

	int createUser(User user) throws MetaException;

	void updateUserChildTable(int userId, List<Integer> list,
			UserChildTables tableData) throws MetaException;

	BaseModel getSettings() throws MetaException;
	
	String getSetting(String key) throws MetaException;
	
	void setSettings(BaseModel settings) throws MetaException;

	void testEmail(BaseModel settings, BaseModel test) throws MetaException;

	PagingLoadResult<ModelData> getEvents(int hours, List<Integer> filters,
			FilterPagingLoadConfig loadConfig) throws MetaException;

	PagingLoadResult<ModelData> getAlarms(int hours, List<Integer> filters,
			FilterPagingLoadConfig loadConfig) throws MetaException;

	String downloadLogs() throws MetaException;

	ListLoadResult<LoggerRecord> getLoggers() throws MetaException;

	void updateLoggers(Map<String, LogLevel> modified) throws MetaException;

	void deleteWing(int id) throws MetaException;

	void deleteRoom(int id) throws MetaException;

	void deleteBed(int id) throws MetaException;

	ListLoadResult<EventType> getEventTypes(ListLoadConfig config)
			throws MetaException;

	void deleteEventType(int id) throws MetaException;

	void updateEventTypes(List<RecordChange> modifiedRecords) throws MetaException;

	int createEventType(EventType iface) throws MetaException;

	void testPage(String msg) throws MetaException;

	List<BaseModel> getEventList() throws MetaException;

	Map<String, List<? extends BaseModel>> getSetupData(List<String> keys)
			throws MetaException;

	PagingLoadResult<ModelData> getAllBeds(List<Integer> eventTypesFilter, FilterPagingLoadConfig loadConfig) throws MetaException;

	<L extends ListLoadConfig> String getPdf(L config, ExportTypes export) throws MetaException;

	<L extends ListLoadConfig> String getTsv(L config, ExportTypes export, ExportFormat format) throws MetaException;

	ListLoadResult<ModelData> getActivityVolumeSeries(GraphFilter filter) throws MetaException;

	Map<Integer, List<ModelData>> getAttendancePerformanceSeries(GraphFilter filter) throws MetaException;

	List<Integer> getHourlyActivitySeries(GraphFilter filter) throws MetaException;

	SimulData getSimulData() throws MetaException;

	void simulTapEvent(int idBed, String eventType, boolean cancel) throws MetaException;

	String getGraphTsv(ExportSettings settings) throws MetaException;
	
	void createTapPagingTerminalInterface(TapPagingTerminalInterface iface)
			throws MetaException;

	void updateTapPagingTerminalInterface(TapPagingTerminalInterface iface)
			throws MetaException;

	void deleteTapPagingTerminalInterface(int id) throws MetaException;

	void updateTapRemoteEntryInterface(TapRemoteEntryInterface iface)
			throws MetaException;

	List<String> getCommPorts() throws MetaException;

	SystemMonitor getInterfaceStatus() throws MetaException;

	ListLoadResult<BroadcastGroup> getBroadcastGroups(ListLoadConfig loadConfig) throws MetaException;

	int createBroadcastGroup(BroadcastGroup newEventType) throws MetaException;

	void deleteBroadcastGroup(int id) throws MetaException;

	void updateBroadcastGroups(List<RecordChange> changes) throws MetaException;

	PagingLoadResult<HandsetRecord> getHandsets(FilterPagingLoadConfig loadConfig) throws MetaException;

	void updateHandset(List<RecordChange> changes) throws MetaException;

	int createHandset(HandsetRecord newHandset) throws MetaException;

	void deleteHandset(int id) throws MetaException;

	String updateGroup(HandsetRecord handset, List<BroadcastGroup> groups) throws MetaException;

	List<Task> getTasks(FilterPagingLoadConfig config) throws MetaException;

	int saveTask(Task group) throws MetaException;

	void deleteTask(int id) throws MetaException;

	String testMsf(Bed simulBed, EventType simulEventType, HandsetRecord simulHandset, String format, HandsetScreen msf) throws MetaException;

	void updateBedTasks(List<Integer> beds, List<BedTask> actions) throws MetaException;

	void updateSpectralinkInterface(BaseModel iface) throws MetaException;

	List<List<String>> previewImportHandsets(String encoding, boolean skipFirstLine) throws MetaException;

	String importHandsets(boolean deleteBefore, boolean skipFirstLine, boolean ignoreDuplicates, String encoding, int addressCol, int nameCol, String md5Pwd) throws MetaException;

	PagingLoadResult<ModelData> getMsfLog(FilterPagingLoadConfig loadConfig) throws MetaException;

	PagingLoadResult<ModelData> getTapLog(FilterPagingLoadConfig config)
			throws MetaException;

	void tapTest(String address, String message) throws MetaException;

	void deleteHandsetAlarmSetup(int handsetAlarmSetupId) throws MetaException;

	List<HandsetAlarmSetup> getHandsetAlarmSetupList() throws MetaException;

	int saveHandsetAlarmSetup(HandsetAlarmSetup setup) throws MetaException;

	PagingLoadResult<ModelData> getHandsetLog(FilterPagingLoadConfig config)
			throws MetaException;

	void cancelEvent(int id, String reason, String md5Pwd) throws MetaException;

	String testBroadcast(int idBroadcastGroup, String text)
			throws MetaException;

	void sendMvData(Map<String, String> map) throws MetaException;

	MvMonitor getMvData() throws MetaException;

	ListLoadResult<EventCategory> getEventCategories(ListLoadConfig loadConfig)  throws MetaException;

	void updateEventCategories(List<RecordChange> changes)  throws MetaException;

	int createEventCategory(EventCategory newEventCategory) throws MetaException;
	
	void deleteEventCategory(int id) throws MetaException;

	FilterData getFilterData() throws MetaException;

	
	void deleteBuilding(int id) throws MetaException;

	List<KeyValueModel> getWings(List<Integer> buildingIds) throws MetaException;

	List<ModelData> getCleaningAvg(GraphFilter filter) throws MetaException;

	String getReportFile(ExportTypes type, ExportSettings settings, GraphFilter filter) throws MetaException;

	String generateRegExp(List<String> args) throws MetaException;

	void generateEvent(Integer bedId, Integer idEventType) throws MetaException;

	void finishEvent(Integer bedId, Integer idEventType) throws MetaException;

	BedSetupData getBedSetup() throws MetaException;

	BaseTreeModel createBuilding() throws MetaException;

	BaseTreeModel createWing(int buildingId) throws MetaException;

	BaseTreeModel createRoom(int wingId) throws MetaException;

	BaseTreeModel createBed(int roomId) throws MetaException;

	void updateBedSetup(List<RecordChange> modifiedRecords) throws MetaException;

	void createReaderInterface(ReaderInterface iface) throws MetaException;

	void updateReaderInterface(ReaderInterface iface) throws MetaException;

	void deleteReaderInterface(int id) throws MetaException;

	ListLoadResult<Reader> getReaders(ListLoadConfig config, Integer interfaceId) throws MetaException;
	
	TreeFolder getReaders() throws MetaException;

	void deleteReader(int id) throws MetaException;

	void updateReaders(List<RecordChange> modifiedRecords) throws MetaException;

	int createReader(Reader user) throws MetaException;

	PagingLoadResult<Badge> getBadges(FilterPagingLoadConfig config) throws MetaException;

	void deleteBadge(int id) throws MetaException;

	void updateBadges(List<RecordChange> modifiedRecords) throws MetaException;

	int createBadge(Badge card) throws MetaException;
	
	List<List<String>> previewImportBadges(String encoding, boolean skipFirstLine) throws MetaException;

	String importBadges(boolean deleteBefore, boolean skipFirstLine, boolean ignoreDuplicates, String encoding, int cardCol, int nameCol, String md5Pwd) throws MetaException;

	PagingLoadResult<ModelData> getAttendances(FilterPagingLoadConfig loadConfig) throws MetaException;

	ListLoadResult<TextCall> getTextCalls(ListLoadConfig loadConfig) throws MetaException;

	int createTextCall(TextCall newTextCall) throws MetaException;

	void updateTextCalls(List<RecordChange> changes) throws MetaException;

	void deleteTextCall(int id) throws MetaException;

	void doMaintenance() throws MetaException;

	void simulTapExpression(String expression) throws MetaException;

	TransportRequestData getTransportRequestData() throws MetaException;

	Integer requestTransport(Integer transportId, HandsetTaskAction setup, TransportRequest request, boolean reconfigure) throws MetaException;

	List<BaseModel> getTransportList() throws MetaException;

	void cancelTransport(Integer integer, String reason, String md5) throws MetaException;

	PagingLoadResult<ModelData> getTransports(int hours, FilterPagingLoadConfig loadConfig) throws MetaException;

	PagingLoadResult<ModelData> getMsfLogTransport(FilterPagingLoadConfig loadConfig) throws MetaException;

	ListLoadResult<ModelData> getAgents(StaffGroupTypes groupType, Integer staffGroupId, boolean filterPending) throws MetaException;

	List<Integer> getTransportGraph(int hours) throws MetaException;

	void updateTransportData(TransportDataTypes type, List<RecordChange> changes) throws MetaException;

	int createTransportData(TransportDataTypes type, KeyValueModel newItem) throws MetaException;

	void deleteTransportData(TransportDataTypes type, int id) throws MetaException;

	void saveTransportSetup(TransportSetup setup) throws MetaException;

	TransportSetup getTransportSetup() throws MetaException;

	String testMsf(Bed bed0, Bed bed1, String transportType, String transportReason, HandsetRecord simulHandset, Integer priority, String format, String format2, HandsetScreen msf) throws MetaException;

	String getFreeSwitchStatus() throws MetaException;

	List<ModelData> getMvStatusList() throws MetaException;

	KeyValueModel createSector() throws MetaException;

	void deleteSector(int id) throws MetaException;

	void updateSectors(List<RecordChange> modifiedRecords) throws MetaException;
	
	ListLoadResult<ModelData> getTransportVolumeSeries(GraphFilter filter) throws MetaException;

	ListLoadResult<ModelData> getTransportDailySeries(GraphFilter filter) throws MetaException;

	ListLoadResult<ModelData> getTransportStatusSeries(GraphFilter filter) throws MetaException;

	ListLoadResult<ModelData> getTransportPerformanceSeries(GraphFilter filter) throws MetaException;

	ListLoadResult<ModelData> getTransportAverageDurationSeries(GraphFilter filter) throws MetaException;

	List<ModelData> getTransportTotalHourlySeries(GraphFilter filter) throws MetaException;

	Map<String, List<ModelData>> getTransportSectorHourlySeries(GraphFilter filter) throws MetaException;

	CategorySeriesData getTransportHandsetSeries(GraphFilter filter) throws MetaException;

	CategorySeriesData getTransportAgentSeries(GraphFilter filter) throws MetaException;

	List<ModelData> getTransportTotalMonthlySeries(GraphFilter filter) throws MetaException;

	PagingLoadResult<ModelData> getPatientIntegration(PagingLoadConfig loadConfig) throws MetaException;

	Map<String, String> getConfig(List<String> asList) throws MetaException;
	
	void setConfig(String key, String value) throws MetaException;

	void createMarqueeControllerInterface(MarqueeControllerInterface iface) throws MetaException; 	

	void updateMarqueeControllerInterface(MarqueeControllerInterface iface) throws MetaException;

	void deleteMarqueeControllerInterface(int id) throws MetaException;

	void createConsoleInterface(ConsoleInterface iface) throws MetaException;

	void updateConsoleInterface(ConsoleInterface iface) throws MetaException;

	void deleteConsoleInterface(int id) throws MetaException;

	void updateConsoleCategories(int consoleId, List<ConsoleCategory> categories) throws MetaException;

	void updateConsoleLocations(int consoleId, List<Integer> locations) throws MetaException;

	List<String> getConsoleAudio() throws MetaException;

	BaseTreeModel getBedSetupR5Ext() throws MetaException;

	void createMarqueeInterface(MarqueeInterface iface) throws MetaException;

	void updateMarqueeInterface(MarqueeInterface iface) throws MetaException;

	void deleteMarqueeInterface(int id) throws MetaException;

	void updateMarqueeCategories(int marqueeId, List<Integer> categories) throws MetaException;

	void updateMarqueeLocations(int marqueeId, List<Integer> locations) throws MetaException;

	List<List<String>> previewImportStaffMembers(String encoding, boolean skipFirstLine) throws MetaException;

	String importStaffMembers(boolean deleteBefore, boolean skipFirstLine,
			boolean ignoreDuplicates, String encoding, int nameCol, int remCol,
			int regCol, int cardCol, int pagerCol, String md5Pwd) throws MetaException;

	PagingLoadResult<StaffMember> getStaffMembers(FilterPagingLoadConfig config, List<StaffDevices> filters) throws MetaException;

	void deleteStaffMember(int id) throws MetaException;

	void updateStaffMember(List<RecordChange> modifiedRecords) throws MetaException;

	int createStaffMember(StaffMember staffMember) throws MetaException;

	ListLoadResult<ModelData> getConsoleDialplan(ListLoadConfig loadConfig, int consoleId) throws MetaException;

	void updateConsoleBeds(List<RecordChange> changes) throws MetaException;

	void updatePreferences(Preferences p) throws MetaException;

	ListLoadResult<TextApplication> getTextApplications(ListLoadConfig config) throws MetaException;

	int createTextApplication(TextApplication ta) throws MetaException; 
	
	void updateTextApplications(List<RecordChange> changes) throws MetaException;

	void deleteTextApplication(int id) throws MetaException;

	ListLoadResult<StaffGroup> getStaffGroups(ListLoadConfig loadConfig) throws MetaException;

	void updateStaffGroups(List<RecordChange> changes) throws MetaException;

	int createStaffGroup(StaffGroup newGroup) throws MetaException;

	void deleteStaffGroup(int id) throws MetaException;

	ModelData getGroupMembersData(int staffGroupId) throws MetaException;

	void updateGroupMembers(int staffGroupId, List<Integer> list) throws MetaException;

	void updateMemberGroups(int staffMemberId, List<Integer> list) throws MetaException;

	Map<String, List<ModelData>> getEventHourlySeries(int hours, String eventTypeFilters) throws MetaException;

	void agentLogin(String address, StaffMember staff) throws MetaException;
	
	void agentLogout(List<String> addresses) throws MetaException;

	TreeFolder getTreeEventTypes() throws MetaException;

	Task getTask(int id) throws MetaException;

	void resetTransport(int id) throws MetaException;

	ListLoadResult<SurgicalCenter> getSurgicalSuits(ListLoadConfig config) throws MetaException;

	void deleteSurgicalSuit(int id) throws MetaException;

	void updateSurgicalSuits(List<RecordChange> modifiedRecords) throws MetaException;

	int createSurgicalSuit(SurgicalCenter surgicalCenter) throws MetaException;

	SurgeryConfig getSurgeryConfig() throws MetaException;

	SurgeryMap getSurgeryMap(int y, int m, int d) throws MetaException;

	void saveSurgeryMap(SurgeryMap map) throws MetaException;

	SurgeryMap synchronizeMap(SurgeryMap map) throws MetaException;

	SurgeryMapStates setSurgeryMapState(SurgeryMap map, SurgeryMapStates toState) throws MetaException;

	List<SurgeryNotification> getSurgeryNotifications() throws MetaException;

	SurgeryNotification getSurgeryNotification(int notificationId) throws MetaException;

	Surgery updateSurgeryStep(Surgery surgery, SurgerySteps step, EventData data) throws MetaException;

	SurgeryMap getCurrentSurgeryMap(int id) throws MetaException;

	Map<Integer, SurgeryRoomStates> getSurgeryRoomStates() throws MetaException;

	List<Surgery> getSurgeries(List<Integer> surgeriesIds) throws MetaException;

	void removeSurgery(Surgery surgery, boolean cancel, String remarks) throws MetaException;

	void enterEditMode(SurgeryMap map) throws MetaException;

	void exitEditMode(SurgeryMap map) throws MetaException;

	void removeSurgeryNotification(int id) throws MetaException;

	SurgeryMap resetSurgeryMap(SurgeryMap map) throws MetaException;

	ModelData getPatientIntegrationFromSurgery(int surgeryId) throws MetaException;

	ModelData getSurgeryTransport(int surgeryId) throws MetaException;

	void surgeryTransportRequested(int id, Integer newTransportId) throws MetaException;

	Map<Integer, SurgeryRoomInfo> getSurgeryRoomInfo() throws MetaException;

	void updateSurgeryRoomAgent(int mapId, int roomId, boolean nr, Integer agentId) throws MetaException;

	ModelData getSurgeryMonitorData() throws MetaException;

	void updatePatientDelay(int surgeryId, Integer patientDelayId) throws MetaException;

	Surgery refreshSurgeryData(int id) throws MetaException;

	void finishHandsetTask(int id) throws MetaException;

	ListLoadResult<ModelData> getBaseStations(ListLoadConfig loadConfig) throws MetaException;;

	void updateBaseStations(List<RecordChange> changes) throws MetaException;;

	int createBaseStation(ModelData newBaseStation) throws MetaException;;

	void deleteBaseStation(int id) throws MetaException;

	HandsetSensors readHandsetSensors(String address) throws MetaException;

	void writeHandsetSensors(String address, HandsetSensors config) throws MetaException;

	PagingLoadResult<ModelData> getHandsetSensorEvents(FilterPagingLoadConfig loadConfig) throws MetaException;

	PagingLoadResult<ModelData> getMsfLogSensors(FilterPagingLoadConfig config) throws MetaException;

	void finishHandsetEvent(int id) throws MetaException;

	void saveSurgery(Surgery surgery) throws MetaException;

	List<Surgery> getSurgeries(int mapId) throws MetaException;

	void restoreSurgery(int surgeryId) throws MetaException;

	void updateBedCentrakMonitors(int bedId, List<Integer> selection) throws MetaException;

	List<KeyValueModel> getTagAssociationMonitors(List<Integer> monitorTypes) throws MetaException;

	int updateSurgeryTag(Surgery surgery, int tag, int monitor, boolean force) throws MetaException;

	Surgery addTestSurgery(SurgeryMap map, Surgery s) throws MetaException;

	void removeSurgeryTag(Surgery surgery, int tag) throws MetaException;

	int createCentrakMonitor(CentrakMonitor newCentrakMonitor) throws MetaException;

	void deleteCentrakMonitor(int id) throws MetaException;

	ListLoadResult<CentrakMonitor> getCentrakMonitors(ListLoadConfig loadConfig) throws MetaException;

	void updateCentrakMonitors(List<RecordChange> changes) throws MetaException;

	List<ModelData> getActiveCentrakTags() throws MetaException;

	PagingLoadResult<Asset> getAssets(FilterPagingLoadConfig loadConfig) throws MetaException;

	int createAsset(Asset newAsset) throws MetaException;

	void updateAssets(List<RecordChange> changes) throws MetaException; 

	void deleteAsset(int id) throws MetaException;

	Asset updateAssetTag(Asset asset, int tag, int monitor, boolean force) throws MetaException;

	void removeAssetTag(int assetId, int tag) throws MetaException;

	StaffMember updateStaffMemberTag(StaffMember agent, int tag, int monitor, boolean force) throws MetaException;

	void removeStaffMemberTag(int staffMemberId, int tag) throws MetaException;

	ListLoadResult<User> getSessions() throws MetaException;

	ListLoadResult<ModelData> getCentrakTrackingData(int surgeryId, int staffId, int assetId, int time) throws MetaException;

	Surgery getSurgeryByMvId(int mvId) throws MetaException;

	StaffMember getStaffMemberByRegistration(int registration)
			throws MetaException;

	String checkoutTag(int tag, String code) throws MetaException;

	PagingLoadResult<ModelData> getCentrakTrackingReport(FilterPagingLoadConfig config) throws MetaException;

	Surgery getSurgeryByMvAttId(int attId) throws MetaException;

	PagingLoadResult<ModelData> getCleaningNoc(FilterPagingLoadConfig loadConfig) throws MetaException;

	PagingLoadResult<ModelData> getCleaningNocAvg(FilterPagingLoadConfig loadConfig) throws MetaException;

	int updateSurgeryLocation(int tag, int monitor) throws MetaException;

	CentrakTagControl createCentrakTagControl(CentrakTagControl tc) throws MetaException;

	void deleteCentrakTagControl(int id) throws MetaException;

	ListLoadResult<CentrakTagControl> getCentrakTagControl(ListLoadConfig config) throws MetaException;
 
	void updateCentrakTagControl(List<RecordChange> changes) throws MetaException;

	List<ModelData> getSurgeonsMonitorData() throws MetaException;

	List<BaseModel> getWebAgentEvents(String extension) throws MetaException;

	void updateWebAgent(String extension, int eventId, String command) throws MetaException;

	void updateUserPreferences(int userId, Preferences pref) throws MetaException;

	List<ModelData> getCompanionMonitorData() throws MetaException;

	void deleteKeyValueModelRecord(String table, String idField, int id) throws MetaException;

	void updateKeyValueModelTable(String table, String idField, List<RecordChange> modifiedRecords)
			throws MetaException;

	int createKeyValueModelRecord(String table, String valueField, KeyValueModel data) throws MetaException;

	ListLoadResult<MsfStateReason> getMsfStateReasons(ListLoadConfig config) throws MetaException;

	void deleteMsfStateReason(int id) throws MetaException;

	void updateMsfStateReason(List<RecordChange> modifiedRecords) throws MetaException;

	int createMsfStateReason(MsfStateReason reason) throws MetaException;
}
