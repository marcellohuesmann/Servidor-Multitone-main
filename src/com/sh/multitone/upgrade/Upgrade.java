package com.sh.multitone.upgrade;

import java.lang.reflect.Type;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.Collator;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.sh.multitone.server.util.DbUtils;
import com.sh.multitone.server.util.Tools;
import com.sh.multitone.shared.MetaException;
import com.sh.multitone.shared.task.Action;
import com.sh.multitone.shared.task.Action.ActionTypes;
import com.sh.multitone.shared.task.HandsetMessageAction;
import com.sh.multitone.shared.task.HandsetScreen;
import com.sh.multitone.shared.task.HandsetTaskAction;
import com.sh.multitone.shared.task.HandsetTaskAction.CallModes;
import com.sh.multitone.shared.task.HandsetTaskSupervisor.Checks;
import com.sh.multitone.shared.task.PagerRecipient;
import com.sh.multitone.shared.task.PagerTaskAction;
import com.sh.multitone.shared.task.SupervisorNotification;
import com.sh.multitone.shared.task.Task;
import com.sh.multitone.shared.task.Task.RaulandCancelModes;
import com.sh.multitone.shared.task.Task.ScriptTriggers;
import com.sh.multitone.shared.task.Task.StepModes;
import com.sh.multitone.shared.task.Task.TaskSteps;
import com.sh.multitone.upgrade.oldstruct.Msf;
import com.sh.multitone.upgrade.oldstruct.MsfSetup;
import com.sh.multitone.upgrade.oldstruct.MsfSetup.ResponseModes;
import com.sh.multitone.upgrade.oldstruct.MsfStep;
import com.sh.multitone.upgrade.oldstruct.TapRule;
import com.sh.multitone.upgrade.oldstruct.TapStep;

/*
 * GOAL: create `tasks` based on old version then populate: `bed_event_tasks`
 */
public class Upgrade {
	private final static Logger LOG = LoggerFactory.getLogger(Upgrade.class.getName());
	public static void main(String[] args) throws SQLException {
		String dbname = (args.length == 0) ? "multitone_server" : args[0];
		Connection con = null;
		
		try {
			LOG.debug("Starting upgrade [{}]", dbname);

			con = Tools.getStaticCon("localhost", 3306, dbname, "multitone_user", "multitone");

			new Upgrade(con);
			
			LOG.debug("Finishing upgrade");			
		} catch (Exception e) {
			LOG.error("Upgrade" ,e);
			System.exit(1);
		} finally {
			DbUtils.closeQuietly(con);
		}		
	}

	private Connection con = null;
	private Upgrade(Connection con) throws MetaException, SQLException {
		try {
			this.con = con;
			
			runBeforeUpgradeStoredProcedure();
			
			upgrade();
						
			runAfterUpgradeStoredProcedure();
			
		} finally {
			
		}
	}

	private void runBeforeUpgradeStoredProcedure() throws SQLException {
		CallableStatement cs = null;
		try {
			cs = con.prepareCall("{ CALL BeforeUpgrade() }");
			cs.execute();
		} finally {
			DbUtils.closeQuietly(cs);
		}
	}

	private void runAfterUpgradeStoredProcedure() throws SQLException {		
		CallableStatement cs = null;
		try {
			cs = con.prepareCall("{ CALL AfterUpgrade() }");
			cs.execute();
		} finally {
			DbUtils.closeQuietly(cs);
		}
	}
	
	private class OldData {
		final int oldId;
		final ActionTypes oldAction;
		final String oldLabel;
		final List<Action> createActions = new ArrayList<Action>();
		final List<Action> finishActions = new ArrayList<Action>();
		RaulandCancelModes cancelMode = null;
		String startScript = null;
		String acceptScript = null;
		OldData(int oldId, String typeLabel) throws SQLException {
			this.oldId = oldId;
			String[] args = typeLabel.split("\\:");
			this.oldAction = "R".equals(args[0]) ? ActionTypes.SL_TASK : ActionTypes.PAGER;
			this.oldLabel = args[1];
			if (this.oldAction == ActionTypes.SL_TASK) {
				upgradeMsfSetup();
			} else if (this.oldAction == ActionTypes.PAGER) {
				upgradeTapSetup();
			} else {
				throw new UnsupportedOperationException(typeLabel);
			}
		}
		
		private Integer getStaffGroupId(Integer id) throws SQLException {
			if (id == null) return null;
			
			PreparedStatement ps = null;
			ResultSet r = null;
			try {
				ps = con.prepareStatement("SELECT migrateHandsetGroup(?) AS id_staff_group");
				ps.setInt(1, id);
				LOG.debug(Tools.stripObject(ps));
				r = ps.executeQuery();
				r.next();
				return r.getInt("id_staff_group");
			} finally {
				DbUtils.closeQuietly(null, ps, r);
			}
		}
		

		private void upgradeMsfSetup(Msf msf, HandsetScreen screen) {
			screen.setAlertPattern(msf.getAlertPattern());
			screen.setAlertTone(msf.getAlertTone());
			screen.setAlertVolume(msf.getAlertVolume());
			screen.setColor(msf.getColor());
			screen.setEnabled(true);
			screen.setIcon(msf.getIcon());
			screen.setResponses(msf.getResponses() == 0x80 ? 0 : msf.getResponses());
			screen.setText(msf.getText());
			screen.setVibrate(msf.isVibrate());
		}
		
		@SuppressWarnings("unchecked")
		private void upgradeMsfSetup() throws SQLException {
			PreparedStatement ps = null;
			ResultSet r = null;
			try {
				Gson gson = new Gson();
				ps = con.prepareStatement("SELECT * FROM msf_rrt_setup WHERE id_msf_rrt_setup=?");
				ps.setInt(1, oldId);
				LOG.debug(Tools.stripObject(ps));
				r = ps.executeQuery();
				r.next();
				MsfSetup msf = new MsfSetup();
				msf.setMsfSetupId(r.getInt("id_msf_rrt_setup"));
				msf.setName(r.getString("msf_rrt_setup"));
				msf.setFormat(r.getString("format"));
				msf.setSingleMode(r.getBoolean("single_mode"));
				msf.setIdBroadcastGroup(r.getInt("id_broadcast_group"));
				msf.setResponseModes(ResponseModes.values()[r.getInt("response_mode")]);
				msf.setTransportStartSecs(r.getInt("start_delay"));
				msf.setTransportFinishSecs(r.getInt("finish_delay"));
				msf.setRrtCancel(r.getInt("rauland_mode") != 0);
				msf.setMinMembers((Integer) r.getObject("min_members"));
				msf.setMinFinish((Integer) r.getObject("min_finish"));
				msf.setIdSupervisorGroup((Integer) r.getObject("id_supervisor_group"));
				msf.setRejectResendSecs((Integer) r.getObject("reject_resend_secs"));
				msf.setMaxAcceptSecs((Integer) r.getObject("max_accept_secs"));
				msf.setMaxStartSecs((Integer) r.getObject("max_start_secs"));
				msf.setMaxFinishSecs((Integer) r.getObject("max_finish_secs"));
				msf.setMinFinishSecs((Integer) r.getObject("min_finish_secs"));
				msf.setIdSupportGroup((Integer) r.getObject("id_support_group"));

				String json = r.getString("steps");
				Type listType = new TypeToken<ArrayList<MsfStep>>(){}.getType();
				List<MsfStep> steps = gson.fromJson(json, listType); 
				msf.setSteps(steps);
				json = r.getString("screens");
				Type mapType = new TypeToken<Map<String, Msf>>(){}.getType();
				Map<String, Msf> screenMap = gson.fromJson(json, mapType);
				msf.setScreenMap(screenMap);

				Type propType = new TypeToken<Map<String,Object>>(){}.getType();
				json = r.getString("email_accept_timeout");
				msf.getEmailAcceptTimeout().setProperties((Map<String, Object>) gson.fromJson(json, propType));
				json = r.getString("email_start_timeout");
				msf.getEmailStartTimeout().setProperties((Map<String, Object>) gson.fromJson(json, propType));
				json = r.getString("email_finish_timeout");
				msf.getEmailFinishTimeout().setProperties((Map<String, Object>) gson.fromJson(json, propType));
				json = r.getString("email_finish_early");
				msf.getEmailFinishEarly().setProperties((Map<String, Object>) gson.fromJson(json, propType));
				json = r.getString("email_total_rejection");
				msf.getEmailTotalRejection().setProperties((Map<String, Object>) gson.fromJson(json, propType));
				
				if (msf.isSingleMode()) {
					HandsetMessageAction hma = new HandsetMessageAction();
					hma.setName(oldLabel);
					hma.setFormat(msf.getFormat());
					hma.setGroupId(getStaffGroupId(msf.getIdBroadcastGroup()));
					upgradeMsfSetup(msf.getSingleMsf(), hma.getScreen());						
					createActions.add(hma);
					
					hma = new HandsetMessageAction();
					hma.setName(oldLabel);
					hma.setFormat(msf.getFormat());
					hma.setGroupId(getStaffGroupId(msf.getIdBroadcastGroup()));
					upgradeMsfSetup(msf.getSingleMsfEnd(), hma.getScreen());						
					finishActions.add(hma);
				} else {
					if (msf.isRrtCancel()) {
						cancelMode = RaulandCancelModes.CANCEL_IGNORE;
					}
					HandsetTaskAction hta = new HandsetTaskAction();
					hta.setCallMode(CallModes.ALL);
					hta.setFormat(msf.getFormat());
					hta.setGroupId(getStaffGroupId(msf.getIdBroadcastGroup()));
					hta.setMinFinish(msf.getMinFinish());
					hta.setMinMembers(msf.getMinMembers());
					hta.setName(msf.getName());
					try { hta.setPriority(msf.getPriority()); } catch (NullPointerException e) {} 
					try { hta.setResetRejectedSecs(msf.getRejectResendSecs());} catch (NullPointerException e) {}
					try { hta.setStartDelaySecs(msf.getTransportStartSecs()); } catch (NullPointerException e) {}
					try { hta.setFinishDelaySecs(msf.getTransportFinishSecs()); } catch (NullPointerException e) {}
					
					if (msf.getResponseModes() == ResponseModes.START) {
						hta.setResponseModes(com.sh.multitone.shared.task.HandsetTaskAction.ResponseModes.ACCEPT_REJECT_START);
						startScript = "'FINISH';";
						upgradeMsfSetup(msf.getSteps().get(0).getMsf(), hta.getInitialScreen());						
						upgradeMsfSetup(msf.getSteps().get(0).getEndMsf(), hta.getInitialScreen().getScreen(HandsetScreen.R_REJECT));
						upgradeMsfSetup(msf.getSteps().get(1).getMsf(), hta.getInitialScreen().getScreen(HandsetScreen.R_ACCEPT));
						upgradeMsfSetup(msf.getSteps().get(2).getEndMsf(), hta.getInitialScreen().getScreen(HandsetScreen.R_ACCEPT).getScreen(HandsetScreen.R_START));						
					} else if (msf.getResponseModes() == ResponseModes.FINISH) {
						hta.setResponseModes(com.sh.multitone.shared.task.HandsetTaskAction.ResponseModes.ACCEPT_REJECT_FINISH);
						acceptScript = "'START';";
						upgradeMsfSetup(msf.getSteps().get(0).getMsf(), hta.getInitialScreen());
						upgradeMsfSetup(msf.getSteps().get(0).getEndMsf(), hta.getInitialScreen().getScreen(HandsetScreen.R_REJECT));
						upgradeMsfSetup(msf.getSteps().get(2).getMsf(), hta.getInitialScreen().getScreen(HandsetScreen.R_ACCEPT));
						upgradeMsfSetup(msf.getSteps().get(2).getEndMsf(), hta.getInitialScreen().getScreen(HandsetScreen.R_ACCEPT).getScreen(HandsetScreen.R_FINISH));
					} else {
						upgradeMsfSetup(msf.getSteps().get(0).getMsf(), hta.getInitialScreen());
						upgradeMsfSetup(msf.getSteps().get(0).getEndMsf(), hta.getInitialScreen().getScreen(HandsetScreen.R_REJECT));
						upgradeMsfSetup(msf.getSteps().get(1).getMsf(), hta.getInitialScreen().getScreen(HandsetScreen.R_ACCEPT));
						upgradeMsfSetup(msf.getSteps().get(2).getMsf(), hta.getInitialScreen().getScreen(HandsetScreen.R_ACCEPT).getScreen(HandsetScreen.R_START));
						upgradeMsfSetup(msf.getSteps().get(2).getEndMsf(), hta.getInitialScreen().getScreen(HandsetScreen.R_ACCEPT).getScreen(HandsetScreen.R_START).getScreen(HandsetScreen.R_FINISH));
					}
					if (hta.getStartDelaySecs() == 0) hta.setStartDelaySecs(1);
					if (hta.getFinishDelaySecs() == 0) hta.setFinishDelaySecs(1);
					
					upgradeMsfSetup(msf.getDiscardedMsf(), hta.getDiscardedScreen());
					upgradeMsfSetup(msf.getCancelMsf(), hta.getFinishedScreen());

					if (msf.getIdSupervisorGroup() != null) {
						hta.getSupervisor().setSupervisorGroupId(getStaffGroupId(msf.getIdSupervisorGroup())); 
						try { hta.getSupervisor().setMaxAccept(msf.getMaxAcceptSecs()); } catch (NullPointerException e) {}
						try { hta.getSupervisor().setMaxFinish(msf.getMaxFinishSecs()); } catch (NullPointerException e) {}
						try { hta.getSupervisor().setMaxStart(msf.getMaxStartSecs()); } catch (NullPointerException e) {}
						try { hta.getSupervisor().setMinFinish(msf.getMinFinishSecs()); } catch (NullPointerException e) {}
						
						for (Checks c : Checks.values()) {
							SupervisorNotification sn = hta.getSupervisor().getNotification(c);
							switch (c) {
							case ACCEPT_DELAY:
								upgradeMsfSetup(msf.getAcceptTimeoutMsf(), sn.getScreen());
								sn.getEmail().setProperties(msf.getEmailAcceptTimeout().getProperties());
								break;
							case FINISH_DELAY:
								upgradeMsfSetup(msf.getFinishTimeoutMsf(), sn.getScreen());
								sn.getEmail().setProperties(msf.getEmailFinishTimeout().getProperties());
								break;
							case FINISH_TOO_EARLY:
								upgradeMsfSetup(msf.getFinishEarlyMsf(), sn.getScreen());
								sn.getEmail().setProperties(msf.getEmailFinishEarly().getProperties());
								break;
							case NO_AGENT:
								break;
							case START_DELAY:
								upgradeMsfSetup(msf.getStartTimeoutMsf(), sn.getScreen());
								sn.getEmail().setProperties(msf.getEmailStartTimeout().getProperties());
								break;
							case TOTAL_REJECTION:
								upgradeMsfSetup(msf.getTotalRejectionMsf(), sn.getScreen());
								sn.getEmail().setProperties(msf.getEmailTotalRejection().getProperties());
								break;
							case TRANSPORT_DELAY:
								break;
							default:
								break;						
							}
						}						
					}
					
					createActions.add(hta);

					if (msf.getIdSupportGroup() != null) {
						HandsetMessageAction hma = new HandsetMessageAction();
						hma.setName(msf.getName() + " (Apoio)");
						hma.setFormat(hta.getFormat());
						hma.setGroupId(getStaffGroupId(msf.getIdSupportGroup()));
						upgradeMsfSetup(msf.getSupportTeamMsf(), hma.getScreen());						
						createActions.add(hma);
					}

				}				
			} finally {
				DbUtils.closeQuietly(null, ps, r);
			}
		}

		private void upgradeTapSetup() throws SQLException {
			PreparedStatement ps = null;
			ResultSet r = null;
			try {
				ps = con.prepareStatement("SELECT * FROM view_tap_steps WHERE id_tap_rule=?");
				ps.setInt(1,  oldId);
				LOG.debug(Tools.stripObject(ps));
				r = ps.executeQuery();
				List<TapStep> steps = new ArrayList<TapStep>();
				while (r.next()) {
					TapStep step = new TapStep();
					step.setIdTapStep(r.getInt("id_tap_step"));
					step.setOffset(r.getInt("offset"));
					List<Integer> pagerList = new ArrayList<Integer>();
					String[] pagers = r.getString("pager_list").split(",");
					for (String p : pagers) 
						pagerList.add(Integer.parseInt(p));
					step.setPagerList(pagerList);
					steps.add(step);
				}				
				if (steps.isEmpty()) {
					LOG.warn("Not importing empty pager rule: {}", oldLabel);
					return;
				}
								
				ps.close();
				r.close();
				ps = con.prepareStatement("SELECT * FROM view_tap_rules WHERE id_tap_rule=?");
				ps.setInt(1, oldId);
				LOG.debug(Tools.stripObject(ps));
				r = ps.executeQuery();
				r.next();
				TapRule rule = new TapRule();
				rule.setIdTapRule(r.getInt("id_tap_rule"));
				rule.setTapRule(r.getString("tap_rule"));
				rule.setFormat(r.getString("format"));
				rule.setFormatCancel(r.getString("format_cancel"));
				rule.setSteps(r.getString("steps"));
				rule.set("cancel_pagers", r.getString("cancel_pagers"));
				rule.setStepList(steps);
				
				ps.close();
				r.close();											
				ps = con.prepareStatement("SELECT * FROM tap_cancel_pagers WHERE id_tap_rule=?");
				ps.setInt(1, rule.getIdTapRule());
				LOG.debug(Tools.stripObject(ps));
				r = ps.executeQuery();
				List<Integer> pagerList = new ArrayList<Integer>();
				while (r.next()) {
					pagerList.add(r.getInt("id_staff_member"));
				}
				rule.setCancelList(pagerList);
				ps.close();
				r.close();
				
				PagerTaskAction pta = new PagerTaskAction();
				pta.setName(oldLabel);
				pta.setFormat(rule.getFormat());
				for (TapStep s : rule.getStepList()) {
					PagerRecipient pr = new PagerRecipient();
					pr.setOffset(s.getOffset());
					pr.getPagers().addAll(s.getPagerList());
					pta.getRecipients().add(pr);
				}
				createActions.add(pta);
				
				if (rule.getCancelList().isEmpty()) return;
				
				pta = new PagerTaskAction();
				pta.setName(oldLabel);
				pta.setFormat(rule.getFormatCancel());
				pta.getRecipients().add(new PagerRecipient());
				for (int i : rule.getCancelList()) {
					pta.getRecipients().get(0).getPagers().add(i);
				}
				finishActions.add(pta);
			} finally {
				DbUtils.closeQuietly(null, ps, r);
			}			
		}

	}
	
	private class TaskData {		 
		final String oldIds;
		final String oldLabel;
		final List<OldData> oldList = new ArrayList<OldData>();
		final Task task;
		private TaskData(ResultSet r) throws SQLException {
			oldLabel = r.getString("label");
			oldIds = r.getString("ids");
			String[] labels = oldLabel.split("\\+");
			String[] ids = oldIds.split(",");
			for (int i = 0; i < ids.length; i++) {
//				LOG.debug("id[{}]={}", i, ids[i]);
				oldList.add(new OldData(Integer.parseInt(ids[i].substring(1)), labels[i]));
			}
			task = new Task();
			task.setName(oldLabel);
			for (OldData o : oldList) {
				if (o.cancelMode != null) task.setRaulandMode(o.cancelMode);
				if (o.startScript != null) {
					task.setStepMode(TaskSteps.START, StepModes.SCRIPT);
					task.setScript(ScriptTriggers.BEFORE, TaskSteps.START, o.startScript);
				} else if (o.acceptScript != null) {
					task.setStepMode(TaskSteps.ACCEPT, StepModes.SCRIPT);
					task.setScript(ScriptTriggers.BEFORE, TaskSteps.ACCEPT, o.acceptScript);
				}
				for (Action a : o.createActions) {
					task.getActions(TaskSteps.CREATE).add(a);
				}
				for (Action a : o.finishActions) {
					task.getActions(TaskSteps.FINISH).add(a);
				}
			}
			
			ensureUniqueNames(task.getActions(TaskSteps.CREATE));
			ensureUniqueNames(task.getActions(TaskSteps.FINISH));
			saveTask();
		}
		
		
		private void ensureUniqueNames(List<Action> actions) {
			for (Action a : actions) {
				int disambig = 2;
				while (hasDuplicateName(a, actions)) {
					a.setName(a.getName() + (disambig++));
				}
			}
		}

		private boolean hasDuplicateName(Action action, List<Action> actions) {
			final Collator instance = Collator.getInstance();
			instance.setStrength(Collator.NO_DECOMPOSITION);
			for (Action a : actions) {
				if (a == action) continue;
				if (instance.compare(a.getName(), action.getName()) == 0) {
					System.out.println(a.getName() + "==" + action.getName());
					return true;				
				}
			}
			return false;
		}

		private void saveTask() throws SQLException {
			PreparedStatement ps = null;
			ResultSet r = null;

			try {
				Gson gson = new Gson();
				
				if (task.getId() == 0) {
					ps = con.prepareStatement("INSERT INTO tasks "
							+ "(task, remarks, rauland_mode, allow_duplicates,"
							+ "t1_mode, t2_mode, t3_mode, script_map) "
							+ "VALUES (?,?,?,?,?,?,?,?)", Statement.RETURN_GENERATED_KEYS);
				} else {
					ps = con.prepareStatement("UPDATE tasks SET "
							+ "task=?,"
							+ "remarks=?,"
							+ "rauland_mode=?,"
							+ "allow_duplicates=?,"
							+ "t1_mode=?,"
							+ "t2_mode=?,"
							+ "t3_mode=?,"
							+ "script_map=? "
							+ "WHERE id_task=?");
				}
				
				int taskId = task.getId();
				int i = 1;
				ps.setString(i++, task.getName());
				ps.setString(i++, task.getRemarks());
				ps.setInt(i++, task.getRaulandMode().ordinal());
				ps.setBoolean(i++, task.isAllowDuplicates());
				ps.setInt(i++, task.getStepMode(TaskSteps.ACCEPT).id);
				ps.setInt(i++, task.getStepMode(TaskSteps.START).id);
				ps.setInt(i++, task.getStepMode(TaskSteps.FINISH).id);
				ps.setString(i++, gson.toJson(task.getScriptMap()));
				if (taskId != 0) {
					ps.setInt(i++, task.getId());
					LOG.debug(Tools.stripObject(ps));
					ps.executeUpdate();
				} else {
					LOG.debug(Tools.stripObject(ps));
					ps.executeUpdate();
					r = ps.getGeneratedKeys();
					r.next();
					taskId = r.getInt(1);
				}
				
				ps.close();
				ps = con.prepareStatement("DELETE FROM actions WHERE id_task=?");
				ps.setInt(1, taskId);
				LOG.debug(Tools.stripObject(ps));
				ps.executeUpdate();
				ps.close();
				for (TaskSteps s : TaskSteps.values()) {
					for (Action a : task.getActions(s)) {
						ps = con.prepareStatement("INSERT INTO actions (id_task, id_task_step, id_action_type, action, code) VALUES (?,?,?,?,?)");
						i = 1;
						ps.setInt(i++, taskId);
						ps.setInt(i++, s.id);
						ps.setInt(i++, a.getType().id);
						ps.setString(i++, a.getName());
						ps.setString(i++, gson.toJson(a));
						LOG.debug(Tools.stripObject(ps));
						ps.executeUpdate();
						ps.close();
					}
				}
				
				task.setId(taskId);
			} finally {
				DbUtils.closeQuietly(null, ps, r);
			}
		}
	}
	
	private void upgrade() throws SQLException {
		PreparedStatement ps = null;
		PreparedStatement ps2 = null;
		ResultSet r = null;
		
		Map<String, TaskData> map = new HashMap<String, TaskData>();
		try {			
			ps = con.prepareStatement("SELECT ids,label,COUNT(*) FROM new_actions GROUP BY ids,label");
			LOG.debug(Tools.stripObject(ps));
			r = ps.executeQuery();					
			while (r.next()) {
				TaskData t = new TaskData(r);
				map.put(t.oldIds, t);
			}
			
			ps.close();
			r.close();
			ps = con.prepareStatement("SELECT * from new_actions");
			LOG.debug(Tools.stripObject(ps)); 
			r = ps.executeQuery();
			
			con.setAutoCommit(false);
			ps2 = con.prepareStatement("INSERT INTO bed_event_tasks (id_bed, id_event_type, id_task) VALUES (?, ?, ?)");
			int rows = 0;
			while (r.next()) {
				int i = 1;
				ps2.setInt(i++, r.getInt("id_bed"));
				ps2.setInt(i++, r.getInt("id_event_type"));
				ps2.setInt(i++, map.get(r.getString("ids")).task.getId());
				LOG.trace(Tools.stripObject(ps2));				
				ps2.addBatch();
				rows++;
			}
			LOG.debug("Inserting {} rows in bed_event_tasks", rows);
			ps2.executeBatch();
			con.commit();
			con.setAutoCommit(true);
			
		} finally {
			DbUtils.closeQuietly(null, ps, r);
			DbUtils.closeQuietly(ps2);
		}
	}		
}
