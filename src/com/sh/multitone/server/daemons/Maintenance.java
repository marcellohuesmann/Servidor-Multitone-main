package com.sh.multitone.server.daemons;

import java.sql.Connection;
import java.sql.Statement;
import java.util.Calendar;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.sh.multitone.server.util.Config;
import com.sh.multitone.server.util.DbUtils;
import com.sh.multitone.server.util.Tools;

public class Maintenance {
	static final Logger LOG = LoggerFactory.getLogger(Maintenance.class.getName());

	public static void doMaintenance() {
		LOG.info("MAINTENANCE TASK STARTED");
		String[] configs = {"events", "transports", "alarms", "handset_log", "handset_events"};
		for (String config : configs) checkMaintenance(config);
		LOG.info("MAINTENANCE TASK FINISHED");
	}
	
	private static void checkMaintenance(String config) {
		try {
			config = "maintenance." + config;
			int days = Integer.parseInt(Config.get(config));
			if (days == 0) {
				LOG.warn("Maintenance disabled: " + config);
				return;
			}
			Calendar cal = Calendar.getInstance();
			cal.add(Calendar.DAY_OF_YEAR, -days);
			long before = cal.getTimeInMillis();
			String table;
			String field;
			String where = null;
			switch (config) {
			case "maintenance.events":
				table = "events";
				field = "t0";
				break;
			case "maintenance.handset_events":
				table = "handset_events";
				field = "t0";
				break;
			case "maintenance.transports":
				table = "transports";
				field = "t0";				
				break;
			case "maintenance.alarms":
				table = "alarms";
				field = "alarm_epoch";
				break;
			case "maintenance.handset_log":
				table = "handset_log";
				field = "check_time";
				where = "id_handset_log_src NOT IN (5,6,7,8,9,10)";
				break;
			default:
				LOG.error("Invalid config supplied: {}", config);
				return;
			}
			tableMaintenance(table, field, where, before);
		} catch (Exception e) {
			LOG.error("Maintenance: " + config, e.getMessage());
		}
	}
	
	private static void tableMaintenance(String table, String field, String where, long before) {
		Connection con = null;
		Statement s = null;
		String q = null;
		try {
			con = Tools.getCon();
			s = con.createStatement();
			q = String.format("DELETE FROM %s WHERE %s<%d%s", table, field, before,
					where == null ? "" : " AND " + where);
			LOG.info(q);
			int affected = s.executeUpdate(q);
			LOG.info("{} records affected", affected);
		} catch (Exception e) {
			LOG.error(q, e);
		} finally {
			DbUtils.closeQuietly(con, s, null);		
		}
	}
}
