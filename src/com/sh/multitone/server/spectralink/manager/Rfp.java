package com.sh.multitone.server.spectralink.manager;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.sh.multitone.server.spectralink.Spectralink;
import com.sh.multitone.server.util.DbUtils;
import com.sh.multitone.server.util.Tools;

public class Rfp {
	private static final Logger LOG = LoggerFactory.getLogger(Rfp.class.getName());	

	public Integer rpn = Spectralink.RPN_NULL;
	public Integer rssi = Spectralink.RSSI_NULL;
	public float getRssiPercent() { 
		if (rssi == Spectralink.RSSI_NULL) return 0;
		return (rssi / 128.f) * 100;
	}
	public String getFormatedRssi() {
		return String.format("%02.0f", getRssiPercent()) + "%";
	}
	public String getRpnLabel() {
		if (Spectralink.RPN_NULL.equals(rpn)) return null;
		Connection con = null;
		PreparedStatement ps = null;
		ResultSet r = null;
		try {
			con = Tools.getCon();
			ps = con.prepareStatement("SELECT base_station FROM base_stations WHERE rpn=?");
			ps.setInt(1, rpn);
			r = ps.executeQuery();
			if (r.next()) {
				return r.getString("base_station");
			} else {
				return "#" + rpn;
			}
		} catch (Exception e) {
			LOG.error("setRfp", e);
			return null;
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}
}