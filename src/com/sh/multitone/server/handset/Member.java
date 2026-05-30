package com.sh.multitone.server.handset;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.extjs.gxt.ui.client.data.BaseModel;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;
import com.sh.multitone.server.daemons.EventsDaemon.EventItem;
import com.sh.multitone.server.daemons.HandsetEventsDaemon.HandsetEvent;
import com.sh.multitone.server.daemons.TransportsDaemon.Transport;
import com.sh.multitone.server.handset.HandsetTaskUserObject.HandsetTaskNotification;
import com.sh.multitone.server.spectralink.Spectralink;
import com.sh.multitone.server.spectralink.SpectralinkRequest;
import com.sh.multitone.server.util.DbUtils;
import com.sh.multitone.server.util.Tools;
import com.sh.multitone.shared.MetaException;
import com.sh.multitone.shared.StaffMember;
import com.sh.multitone.shared.TransportRequest;
import com.sh.multitone.shared.task.HandsetScreen;
import com.sh.multitone.shared.task.HandsetTaskAction.CallModes;
import com.sh.multitone.shared.task.HandsetTaskAction.MemberStatus;
import com.sh.multitone.shared.task.HandsetTaskAction.ResponseModes;

public class Member {
	private static final Logger LOG = LoggerFactory.getLogger(Member.class.getName());
	
	private HandsetTask parent;
	private Handset handset;
	private SupervisorInfo startTimeout; 
	private SupervisorInfo finishTimeout;
	private SupervisorInfo finishEarly; 
	private Step current;
	private int dbId;
	private int reject;
	private int timeout;
	private int outOfRange;
	private long lastTimeout;
	
	private List<Step> steps = new ArrayList<Step>();
	
	public Member(HandsetTask parent, Handset spectralinkHandset, Set<HandsetScreen> handsetScreens) {
		this.parent = parent;
		this.handset = spectralinkHandset;
		for (HandsetScreen s : handsetScreens) {
			steps.add(new Step(this, s));				
		}
		startTimeout = new SupervisorInfo();
		finishTimeout = new SupervisorInfo();
		finishEarly = new SupervisorInfo();
		current = steps.get(0);
		dbId = createDbEvent();
	}
	
	private int createDbEvent() {
		Connection con = null;
		PreparedStatement ps = null;
		ResultSet r = null;
		try {
			String userField;
			int idField;
			if (parent.getUser() instanceof EventItem) {
				EventItem e = (EventItem) parent.getUser();
				idField = e.getIdEvent();
				userField = "id_event";
			} else if (parent.getUser() instanceof Transport) {
				Transport e = (Transport) parent.getUser();
				idField = e.getIdEvent();
				userField = "id_transport";
			} else if (parent.getUser() instanceof HandsetEvent) {
				HandsetEvent e = (HandsetEvent) parent.getUser();
				idField = e.getHandsetEventId();
				userField = "id_handset_event";
			} else {
				throw new MetaException("Invalid user object");					
			}

			con = Tools.getCon();
			ps = con.prepareStatement(String.format("SELECT id_msf_log FROM msf_log WHERE %s=? AND id_handset=?", userField));
			int i = 1;
			ps.setInt(i++, idField);
			ps.setInt(i++, handset.getHandsetId());
			LOG.debug(Tools.stripObject(ps));
			r = ps.executeQuery();
			if (r.next()) {
				return r.getInt("id_msf_log");
			} else {
				ps.close();
				r.close();
				ps = con.prepareStatement(String.format("INSERT INTO msf_log "
						+ "(%s, id_msf, id_handset, id_msf_state, id_staff_member, id_staff_group, task) "
						+ "VALUES (?,?,?,?,?,?,?)", userField),
						PreparedStatement.RETURN_GENERATED_KEYS);
				i = 1;
				ps.setInt(i++, idField);
				ps.setInt(i++, parent.getId());
				ps.setInt(i++, handset.getHandsetId());
				ps.setInt(i++, MemberStatus.UNKNOWN.value);
				ps.setObject(i++, (Integer) handset.getLoginId());
				ps.setInt(i++, parent.getSetup().getGroupId());
				ps.setString(i++, parent.getSetup().getName());
				LOG.debug(Tools.stripObject(ps));
				ps.executeUpdate();
				r = ps.getGeneratedKeys();
				r.next();
				return r.getInt(1);
			}
		} catch (Exception e) {
			LOG.error("createDbEvent", e);
			return 0;
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}
	
	// FIXME: s?_t0, s?_t1... missing sl_task name
	void updateDb(Step step) {
		Connection con = null;
		PreparedStatement ps = null;
		try {
			con = Tools.getCon();

			String sql = String.format("UPDATE msf_log SET "
					+ "s%1$d_t0=?,"
					+ "s%1$d_t1=?,"
					+ "s%1$d_reason=?,"
					+ "id_msf_state=?,"
					+ "timeout=?," 
					+ "reject=?,"
					+ "out_of_range=? "
					+ "WHERE id_msf_log=?",
					getStep(step));
			ps = con.prepareStatement(sql);	
			int i = 1;
			ps.setObject(i++, step.getT0() == 0 ? null : step.getT0());
			ps.setObject(i++, step.getT1() == 0 ? null : step.getT1());
			ps.setObject(i++, step.getReason());
			ps.setInt(i++, getStatus().value);
			ps.setInt(i++, timeout);
			ps.setInt(i++, reject);
			ps.setInt(i++, outOfRange);
			ps.setInt(i++, dbId);
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
//			if (getStatus() == MemberStatus.UNKNOWN) throw new MetaException("DEBUG");
		} catch (SQLException | MetaException e) {
			LOG.error("updateDb", e);
		} finally {
			DbUtils.closeQuietly(con, ps, null);
		}
	}

	public void updateLastTask() {
		updateTransportTypeClass();
		
		Connection con = null;
		PreparedStatement ps = null;
		try {
			if (handset.getStaffMember() == null) { 
				LOG.warn("Error setting last task time. No staff member found for [{}]", handset.getAddress());
				return;
			}
			handset.getStaffMember().setLastTask(System.currentTimeMillis());
			con = Tools.getCon();
			ps = con.prepareStatement("UPDATE staff_members SET last_task=?, login_data=? WHERE id_staff_member=?");				
			ps.setLong(1, handset.getStaffMember().getLastTask());
			ps.setString(2, handset.getStaffMember().getLoginData());
			ps.setInt(3, handset.getStaffMember().getIdStaff());
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
		} catch (Exception e) {
			LOG.error("updateLastTask", e);
		} finally {
			DbUtils.closeQuietly(con, ps, null);
		}
		incCalls();
	}

	private void updateTransportTypeClass() {
		if (! (parent.getUser() instanceof Transport)) return;
		Transport t = (Transport) parent.getUser();
		TransportRequest tr = t.getTransportRequest();
		Connection con = null;
		PreparedStatement ps = null;
		ResultSet r = null;
		try {
			con = Tools.getCon();
			ps = con.prepareStatement("SELECT id_transport_type_class "
					+ "FROM transport_types "
					+ "WHERE id_transport_type=?");
			ps.setInt(1, tr.getTransportTypeId());
			LOG.debug(Tools.stripObject(ps));
			r = ps.executeQuery();
			if (!r.next()) return;
			int transportClassId = r.getInt("id_transport_type_class");
			if (transportClassId == 0) return;
			
			JsonElement je = null;
			String loginData = getHandset().getStaffMember().getLoginData();
			if (loginData != null) {
				try { je = new JsonParser().parse(loginData); } catch (JsonSyntaxException jse) { }
			}
			JsonObject json = je == null ? new JsonObject() : (je.isJsonObject() ? je.getAsJsonObject() : new JsonObject());
			JsonObject jttc = json.has("transport_type_classes") ? json.get("transport_type_classes").getAsJsonObject() : new JsonObject();
			if (!json.has("transport_type_classes")) json.add("transport_type_classes", jttc);
			int classCount = jttc.has(transportClassId + "") ? jttc.get(transportClassId + "").getAsInt() : 0;
			classCount ++;
			jttc.addProperty(transportClassId + "", classCount);
			getHandset().getStaffMember().setLoginData(json.toString());
		} catch (Exception e) {
			LOG.error("updateTranportTypeClass", e);
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}

	public void forceStart() throws MetaException {			
		Step accept = getStep(Spectralink.SL_ACCEPT);
		if (accept != null && getStatus() != MemberStatus.CONFIRMED) throw new MetaException("O estado não é válido para início da tarefa");
		Step start = getStep(Spectralink.SL_START);
		if (start == null) throw new MetaException("A configuração da tarefa não permite que seja iniciada");
		long now = System.currentTimeMillis();
		// fake into db the start interaction
		start.reset(Spectralink.R_START, now);
		setCurrent(start);
		updateDb(start);
/*
		Step finish = getStep(Spectralink.SL_FINISH);
		if (finish != null) {
			finish.start = now;
			setCurrent(finish);
		}
*/
		// FIXME: HTM#handsetStart() also calls listener#response
		parent.getListener().response(new HandsetTaskNotification(parent, handset.getAddress(), getStep(), Spectralink.R_START));
	}
	
	public void forceFinish() throws MetaException {
		forceFinish(null);
	}
	
	public void forceFinish(Integer reason) throws MetaException {
		long now = System.currentTimeMillis();
		Step accept = getStep(Spectralink.SL_ACCEPT);
		MemberStatus status = getStatus();
		if (accept != null && status != MemberStatus.CONFIRMED && status != MemberStatus.STARTED) throw new MetaException("O estado não é válido para término da tarefa");
		Step start = getStep(Spectralink.SL_START);
		if (start != null && status != MemberStatus.STARTED) {
			start.reset(Spectralink.R_START, accept.getT1());
			updateDb(start);
		}
		Step finish = getStep(Spectralink.SL_FINISH);
		if (finish == null) throw new MetaException("A configuração da tarefa não permite que seja finalizada");
		finish.setReason(reason);
		finish.reset(Spectralink.R_FINISH, now);
		current = finish;
		updateDb(finish);
		updateLastTask();
		// FIXME: HTM#handsetFinish() also calls listener#response
		parent.getListener().response(new HandsetTaskNotification(parent, handset.getAddress(), getStep(), Spectralink.R_FINISH));
	}		

	public int getStep() { return getStep(current); }
	
	public int getStep(Step step) { 
		if (step.hasResponse(Spectralink.SL_ACCEPT)) {
			return 0;
		} else if (step.hasResponse(Spectralink.SL_START)) {
			return 1;
		} else if (step.hasResponse(Spectralink.SL_FINISH)) {
			return 2;
		} else {
			return -1;
		}
	}
	
	public Step getStep(int response) {
		for (Step s : steps) {
			if ( s.getScreen().hasResponse(response) ) return s;
		}
		return null;
	}
	
	public Step getStep(SpectralinkRequest request) {
		for (Step s : steps) {
			if (s.getRequest() == request) return s;
		}
		return null;
	}

	public int getResponse(int responseMask) {
		Step s = getStep(responseMask);
		return s == null ? Spectralink.R_NONE : s.getResponse();
	}

	public void incReject() {
		int s = getStep();
		if (s >= steps.size()) {
			LOG.error("incReject", "steps.get: {} step: {}", steps.size(), s);
			return;
		}
		reject++;
		updateDb(steps.get(s));
		if (handset != null) {
			StaffMember member = handset.getStaffMember();
			if (member != null) {
				member.setRejections(member.getRejections()+1);
				handset.updateStaffMember();
			}
		}
	}

	public long getLastTimeout() { return lastTimeout; }
	public void resetLastTimeout() { lastTimeout = 0; }
	
	public void incTimeout() {
		int s = getStep();
		if (s >= steps.size()) {
			LOG.error("incTimeout", "steps.get: {} step: {}", steps.size(), s);
			return;
		}
		lastTimeout = System.currentTimeMillis();
		timeout++;
		updateDb(steps.get(s));
		if (handset != null) {
			StaffMember member = handset.getStaffMember();
			if (member != null) {
				member.setTimeouts(member.getTimeouts()+1);
				handset.updateStaffMember();
			}
		}
	}
	
	public void incCalls() {
		if (handset != null) {
			StaffMember member = handset.getStaffMember();
			if (member != null) {
				member.setCalls(member.getCalls()+1);
				handset.updateStaffMember();
			}
		}
	}

	public void incNotInRange() {
		int s = getStep();
		if (s >= steps.size()) {
			LOG.error("incNotInRange", "steps.get: {} step: {}", steps.size(), s);
			return;
		}

		outOfRange++;
		updateDb(steps.get(s));
	}

	public MemberStatus getStatus() {
		ResponseModes mode = parent.getSetup().getResponseModes();
		
		if (getResponse(Spectralink.SL_FINISH) == Spectralink.R_FINISH) {
			return MemberStatus.FINISHED;
		} else if (getResponse(Spectralink.SL_START) == Spectralink.R_START) {
			return mode.hasResponse(Spectralink.SL_FINISH) ? MemberStatus.STARTED : MemberStatus.FINISHED;  
		} else if (mode.hasResponse(Spectralink.SL_ACCEPT)) {
			switch (getResponse(Spectralink.SL_ACCEPT)) {
			case Spectralink.R_DELETE:
				return MemberStatus.DISCARDED;
			case Spectralink.R_REJECT:
				return MemberStatus.REJECTED;
			case Spectralink.R_NONE:
				return MemberStatus.UNKNOWN;
			case Spectralink.R_ACCEPT:
				if (mode.hasResponse(Spectralink.SL_FINISH)) { 
					return mode.hasResponse(Spectralink.SL_START) ? MemberStatus.CONFIRMED : MemberStatus.STARTED;
				} else if (mode.hasResponse(Spectralink.SL_START)) {
					return MemberStatus.CONFIRMED;
				} else {
					return MemberStatus.FINISHED;
				}
			}
		}
		
		return MemberStatus.UNKNOWN;
	}

	public Long getElapsedMilliseconds() {
		long now = System.currentTimeMillis();
		long t = 0;
		switch (getStatus()) {
		case CONFIRMED:
			t = steps.get(0).getT1();
			break;
		case STARTED:
			t = steps.get(1).getT1();
			break;
		case UNKNOWN:
			if (parent.getSetup().getCallMode() == CallModes.CYCLIC) {
				try { t = getHandset().getLastAttempt(); } catch (Exception e) { }
			} else {
				t = steps.get(0).getT0();
			}
			break;
		default:
			return null;			
		}
		if (t == 0) return null;
		return now - t;
	}
	
	String getElapsed() {
		long now = System.currentTimeMillis();
		long t = 0;
		switch (getStatus()) {
		case CONFIRMED:
			t = steps.get(0).getT1();
			break;
		case STARTED:
			t = steps.get(1).getT1();
			break;
		case UNKNOWN:
			if (parent.getSetup().getCallMode() == CallModes.CYCLIC) {
				try { t = getHandset().getLastAttempt(); } catch (Exception e) { }
			} else {
				t = steps.get(0).getT0();
			}
			break;
		default:
			return "";			
		}
		if (t == 0) return "";
		return Tools.formatElapsedTime(now - t);
	}

	public BaseModel toModel() {
		BaseModel m = new BaseModel();			
		m.set("address", handset.getAddress());
		m.set("handset", handset.getHandset());
		m.set("login", handset.getLoginId());
		m.set("staff_member", handset.getStaffMember().getStaff());
		m.set("signal", handset.getSignalErrors() == 0);
		m.set("state", getStatus().name().toLowerCase());
		
		List<BaseModel> list = new ArrayList<BaseModel>();
		int[] responses = {Spectralink.SL_ACCEPT, Spectralink.SL_START, Spectralink.SL_FINISH};
		for (int r : responses) {
			if (parent.getSetup().getResponseModes().hasResponse(r)) {
				list.add(getStep(r).toModel());
			} else {
				BaseModel step = new BaseModel();
				step.set("elapsed", "---");
				list.add(step);
			}
		}
		m.set("steps", list);
		return m;
	}

	public Handset getHandset() { return handset; }
	public HandsetTask getTask() { return parent; }
	public void setHandset(Handset handset) { this.handset = handset; }

	public void setStep(HandsetScreen next) {
		for (Step s : steps) {
			if (s.getScreen() == next) {
				current = s;
				return;
			}
		}
		current = null;
	}

	public Step getCurrent() { return current; }
	public void setCurrent(Step current) { this.current = current; }
	public SupervisorInfo getStartTimeout() { return startTimeout; }
	public SupervisorInfo getFinishTimeout() { return finishTimeout; }
	public SupervisorInfo getFinishEarly() { return finishEarly; }
	public void setStartTimeout(SupervisorInfo startTimeout) { this.startTimeout = startTimeout; }
	public void setFinishTimeout(SupervisorInfo finishTimeout) { this.finishTimeout = finishTimeout; }
	public void setFinishEarly(SupervisorInfo finishEarly) { this.finishEarly = finishEarly; }

	public void resetSteps() {
		for (Step s : steps) {
			if ( (s.getScreen().hasResponse(Spectralink.SL_REJECT))) {
				s.reset(Spectralink.R_REJECT, System.currentTimeMillis());
			} else {
				s.reset(Spectralink.R_NONE, 0);
			}							
		}
		setStep(parent.getSetup().getInitialScreen());
	}	
}
