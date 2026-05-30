package com.sh.multitone.server.mobile;

import java.sql.Connection;
import java.sql.PreparedStatement;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.sh.multitone.server.handset.Handset;
import com.sh.multitone.server.spectralink.Spectralink;
import com.sh.multitone.server.util.DbUtils;
import com.sh.multitone.server.util.Tools;

public class MobileHandset extends Handset {

	private static final long serialVersionUID = 1L;
	private static final Logger LOG = LoggerFactory.getLogger(MobileHandset.class.getName());
	private long lastAttempt;
	private int signalErrors;
	private Boolean charging;
	private Integer rssi;
	private Integer battery;
	
	@Override
	public long getLastAttempt() { return lastAttempt; }

	@Override
	public void setLastAttempt(long lastAttempt) { this.lastAttempt = lastAttempt; }

	@Override
	public int getSignalErrors() { return signalErrors; }

	@Override
	public void handsetLog(LogSrc src, Integer releaseReason, Connection transaction) {
		Connection con = transaction;
		PreparedStatement ps = null;
		try {
			if (transaction == null) con = Tools.getCon();
			
			ps = con.prepareStatement("INSERT INTO handset_log "
					+ "(id_handset, id_handset_log_src, release_reason, id_staff_member, check_time, battery, charging,"
					+ "rpn0,rssi0,rpn1,rssi1,rpn2,rssi2,rpn3,rssi3,rpn4,rssi4) " 
					+ "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)");
			int i = 1;
			ps.setInt(i++, getHandsetId());
			ps.setInt(i++, src.ordinal());
			ps.setObject(i++, releaseReason);
			ps.setObject(i++, getLoginId());
			ps.setLong(i++, System.currentTimeMillis());
			ps.setObject(i++, null);
			ps.setObject(i++, null);
			for (int x = 0; x < Spectralink.RFP_MAX; x++) {
				ps.setObject(i++, null);
				ps.setObject(i++, null);
			}				
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
		} catch (Exception e) {
			LOG.error("handsetLog", e);
		} finally {
			if (transaction == null) {
				DbUtils.closeQuietly(con, ps, null);
			} else {
				DbUtils.closeQuietly(null, ps, null);
			}
		}
	}

	void updateDb() {
		Connection con = null;
		PreparedStatement ps = null;
		try {
			con = Tools.getCon();
			ps = con.prepareStatement("UPDATE handsets SET battery=?, charging=?, rssi0=?, check_time=? "
					+ "WHERE id_handset=?");
			int i = 1;
			ps.setObject(i++, (Integer) battery);
			ps.setObject(i++, (Boolean) charging);
			ps.setObject(i++, (Integer) rssi);
			ps.setLong(i++, System.currentTimeMillis());
			ps.setInt(i++, getHandsetId());
			LOG.debug(Tools.stripObject(ps));
			ps.executeUpdate();
			updateStaffMember();
		} catch (Exception e) {
			LOG.error("updateDb", e);
		} finally {
			DbUtils.closeQuietly(con, ps, null);
		}
	}
	
	public void setConnected(boolean connected) {
		if (connected) {
			signalErrors = 0;	
			updateStats(null, null, null);
		} else {
			signalErrors = 1;
			updateStats(null, null, null);
		}
	}
	
	public void updateStats(Boolean charging, Integer battery, Integer signal) {
		setCharging(charging);
		setBattery(battery);
		setRssi(0, signal);
		this.charging = charging;
		this.battery = battery;
		this.rssi = signal;
		updateDb();
		
	}
	
	@Override
	public Boolean isCharging() { return null; }
}
