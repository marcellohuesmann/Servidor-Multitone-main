package com.sh.multitone.server.handset;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.Date;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.sh.multitone.server.util.DateUtils;
import com.sh.multitone.server.util.DbUtils;
import com.sh.multitone.server.util.Tools;
import com.sh.multitone.shared.HandsetRecord;
import com.sh.multitone.shared.StaffGroup;
import com.sh.multitone.shared.StaffMember;

public abstract class Handset extends HandsetRecord {
	private static final long serialVersionUID = 1L;
	private static final Logger LOG = LoggerFactory.getLogger(Handset.class.getName());	
	
	public enum LogSrc {QUERY, ATTACHED, DETACHED, STATUS, RELEASE_REASON, LOGIN, LOGOUT, PAUSE_START, PAUSE_FINISH, SENSOR_ALARM, SENSOR_RESTORE};
	
	private StaffMember staffMember;
	
	public Handset() {
		super();
	}

	@Override
	public void setLoginId(Integer staffMemberId) {
		super.setLoginId(staffMemberId);
		
		if (staffMemberId == null) {
			staffMember = null;
			return;
		}
				
		Connection con = null;
		PreparedStatement ps = null;
		ResultSet r = null;

		try {
			con = Tools.getCon();

			ps = con.prepareStatement("SELECT * FROM staff_members WHERE id_staff_member=?");
			ps.setInt(1, staffMemberId);
			LOG.debug(Tools.stripObject(ps));
			r = ps.executeQuery();
			if (!r.next()) {
				staffMember = null;
				return;
			}			
			staffMember = new StaffMember();
			staffMember.setIdStaff(r.getInt("id_staff_member"));
			staffMember.setRegistration(r.getString("registration"));
			staffMember.setStaff(r.getString("staff_member"));
			staffMember.setCard((Long) r.getObject("card"));
			staffMember.setPager(r.getString("pager"));
			staffMember.setLoginData(r.getString("login_data"));
			staffMember.setDataLabel(r.getString("data_label"));
			staffMember.setLastTask((Long) r.getObject("last_task"));
			staffMember.setTimeouts(r.getInt("timeouts"));
			staffMember.setRejections(r.getInt("rejections"));
			staffMember.setCalls(r.getInt("calls"));
			staffMember.setPauseLimit( (Long) r.getObject("pause_limit"));
			staffMember.setLoginTime( (Long) r.getObject("login_time"));
			staffMember.setHandsetAlarmSetupId((Integer) r.getObject("id_handset_alarm_setup"));
			
			// get group information
			ps.close();
			r.close();									
			ps = con.prepareStatement("SELECT * FROM staff_groups sg "
					+ "INNER JOIN staff_member_groups smg ON sg.id_staff_group=smg.id_staff_group "
					+ "WHERE smg.id_staff_member=?");
			ps.setInt(1, staffMember.getIdStaff());
			LOG.debug(Tools.stripObject(ps));
			
			r = ps.executeQuery();
			while (r.next()) {
				StaffGroup sg = new StaffGroup();
				sg.setIdStaffGroup(r.getInt("id_staff_group"));
				sg.setIdStaffGroupType(r.getInt("id_staff_group_type"));
				sg.setStaffGroup(r.getString("staff_group"));
				staffMember.getStaffGroups().add(sg);
			}

			// get login information
			ps.close();
			r.close();									
			ps = con.prepareStatement("SELECT COUNT(*) AS logins, MIN(check_time) AS first_login " + 
					"FROM handset_log " +
					"WHERE check_time BETWEEN ? and ? " +
					"AND id_staff_member=? " +
					"AND id_handset_log_src = 5");
			int i = 1;				
			ps.setLong(i++, DateUtils.getMidnightEpoch(new Date()));
			ps.setLong(i++, DateUtils.getNextMidnightEpoch());
			ps.setInt(i++, staffMemberId);
			LOG.debug(Tools.stripObject(ps));
			r = ps.executeQuery();
			r.next();
			int logins = r.getInt("logins");
			long checkTime = r.getLong("first_login");
			String firstLogin = DateUtils.getTimeShort(DateUtils.getIsoDateTime(checkTime == 0 ? System.currentTimeMillis() : checkTime));
			
			staffMember.setLogins(logins++);
			staffMember.setFirstLogin(firstLogin);

		} catch (Exception e) {
			LOG.error("setLoginId", e);
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}						
	};
	
	public StaffMember getStaffMember() { return staffMember; }

	public void updateStaffMember() {
		if (staffMember == null) return;

		Connection con = null;
		PreparedStatement ps = null;
		try {
			con = Tools.getCon();
			ps = con.prepareStatement("UPDATE staff_members SET "
					+ "timeouts=?,"
					+ "rejections=?,"
					+ "calls=?,"
					+ "pause_limit=? "
					+ "WHERE id_staff_member=?");
			int i = 1;
			ps.setInt(i++, staffMember.getTimeouts());
			ps.setInt(i++, staffMember.getRejections());
			ps.setInt(i++, staffMember.getCalls());
			ps.setObject(i++, staffMember.getPauseLimit());
			ps.setInt(i++, staffMember.getIdStaff());
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
		} catch (Exception e) {
			LOG.error("updateDb", e);
		} finally {
			DbUtils.closeQuietly(con, ps, null);
		}
		
	}
	
	public abstract long getLastAttempt();
	public abstract void setLastAttempt(long lastAttempt);
	public abstract int getSignalErrors();
	public abstract void handsetLog(LogSrc src, Integer releaseReason, Connection transaction);
	public abstract Boolean isCharging();
}
