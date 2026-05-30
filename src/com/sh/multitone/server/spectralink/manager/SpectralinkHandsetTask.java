package com.sh.multitone.server.spectralink.manager;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Date;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;

import org.mozilla.javascript.Context;
import org.mozilla.javascript.ImporterTopLevel;
import org.mozilla.javascript.ScriptableObject;
import org.mozilla.javascript.tools.shell.Global;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.extjs.gxt.ui.client.data.BaseModel;
import com.google.gwt.thirdparty.guava.common.base.Objects;
import com.sh.multitone.server.daemons.EventsDaemon;
import com.sh.multitone.server.daemons.HandsetEventsDaemon;
import com.sh.multitone.server.daemons.EventsDaemon.EventItem;
import com.sh.multitone.server.daemons.HandsetEventsDaemon.HandsetEvent;
import com.sh.multitone.server.daemons.TransportsDaemon;
import com.sh.multitone.server.daemons.TransportsDaemon.Transport;
import com.sh.multitone.server.handset.HandsetTask;
import com.sh.multitone.server.handset.Member;
import com.sh.multitone.server.handset.Step;
import com.sh.multitone.server.handset.SupervisorInfo;
import com.sh.multitone.server.handset.HandsetTaskUserObject.HandsetTaskEventListener;
import com.sh.multitone.server.spectralink.Spectralink;
import com.sh.multitone.server.surgery.SurgicalCenterDaemon;
import com.sh.multitone.server.util.Config;
import com.sh.multitone.server.util.DbUtils;
import com.sh.multitone.server.util.Tools;
import com.sh.multitone.shared.HandsetRecord;
import com.sh.multitone.shared.MetaException;
import com.sh.multitone.shared.StaffGroup.StaffGroupTypes;
import com.sh.multitone.shared.StaffMember;
import com.sh.multitone.shared.task.HandsetScreen;
import com.sh.multitone.shared.task.HandsetTaskAction;
import com.sh.multitone.shared.task.HandsetTaskAction.CallModes;
import com.sh.multitone.shared.task.HandsetTaskAction.MemberStatus;
import com.sh.multitone.shared.task.HandsetTaskAction.ResponseModes;
import com.sh.multitone.shared.task.HandsetTaskAction.ScriptHooks;
import com.sh.multitone.shared.task.HandsetTaskSupervisor.Checks;
import com.sh.multitone.shared.task.SupervisorNotification;

public class SpectralinkHandsetTask implements HandsetTask {
	private static final Logger LOG = LoggerFactory.getLogger(SpectralinkHandsetTask.class.getName());

	private final SpectralinkTaskManager HTM = SpectralinkTaskManager.getInstance();

	private int id;
	private int priority;
	private long t0;
	private long t1;
	private boolean markedForDeletion;
	private SupervisorInfo acceptTimeout;
	private SupervisorInfo totalRejection;
	private SupervisorInfo noAgent;
	private Map<String, Member> members = new LinkedHashMap<String, Member>();
	private HandsetTaskAction setup;
	private Object user;
	private long finishTimer;
	private List<String> deleteList = new ArrayList<String>();
	// private boolean queueSorted;
	private HandsetTaskEventListener listener;
	private int totalCyclicMembers = -1;

	public SpectralinkHandsetTask(Object user, HandsetTaskAction setup, HandsetTaskEventListener listener) {
		this.listener = listener;
		this.user = user;
		this.setup = setup;
		this.priority = setup.getPriority();
		setT0(System.currentTimeMillis());

		for (HandsetScreen s : setup.getAllScreens()) {
			formatText(s);
		}
		formatText(setup.getFinishedScreen());
		formatText(setup.getDiscardedScreen());

		for (Checks sp : Checks.values()) {
			SupervisorNotification n = setup.getSupervisor().getNotification(sp);
			formatText(n.getScreen());
		}

		acceptTimeout = new SupervisorInfo();
		totalRejection = new SupervisorInfo();
		noAgent = new SupervisorInfo();

		if (0 == (id = restorePending())) {
			id = HTM.getNextMsfId();
		}
	}

	private int restorePending() {
		try {
			if (user instanceof EventItem) {
				if (((EventItem) user).isRestored()) {
					return restoreEvent((EventItem) user);
				} else {
					return 0;
				}
			} else if (user instanceof Transport) {
				if (((Transport) user).isRestored()) {
					return restoreTransport((Transport) user);
				} else {
					return 0;
				}
			} else {
				return 0;
			}
		} catch (Exception e) {
			LOG.error("restorePending", e);
			return 0;
		}
	}

	@SuppressWarnings("resource")
	private int restoreTransport(Transport transport) {
		Connection con = null;
		PreparedStatement ps = null;
		ResultSet r = null;
		int msfId = 0;

		try {
			con = Tools.getCon();
			ps = con.prepareStatement("SELECT * FROM msf_log WHERE id_transport=?");
			ps.setInt(1, transport.getIdEvent());
			r = ps.executeQuery();
			while (r.next()) {
				int handsetId = r.getInt("id_handset");
				SpectralinkHandset spectralinkHandset = null;
				for (SpectralinkHandset h : HTM.getHandsetMap().values()) {
					if (h.getHandsetId() == handsetId) {
						spectralinkHandset = h;
						break;
					}
				}
				if (spectralinkHandset == null) {
					throw new MetaException(String.format("RESTORE: INVALID HANDSET [%d]", handsetId));
				}
				int staffMemberId = r.getInt("id_staff_member");
				Integer agentId = spectralinkHandset.getStaffMember() == null ? null
						: spectralinkHandset.getStaffMember().getIdStaff();
				if (new Integer(staffMemberId).compareTo(agentId) != 0) {
					throw new MetaException(String.format("RESTORE: INVALID STAFF MEMBER [%s]", agentId + ""));
				}

				msfId = r.getInt("id_msf");

				Member m = new Member(this, spectralinkHandset, setup.getInteractionScreens());
				long lastT1 = 0;
				for (int state : Arrays.asList(Spectralink.SL_ACCEPT, Spectralink.SL_START, Spectralink.SL_FINISH)) {
					int i;
					Step s;
					switch (state) {
						case Spectralink.SL_ACCEPT:
							i = 0;
							break;
						case Spectralink.SL_START:
							i = 1;
							break;
						default:
							i = 2;
					}
					s = m.getStep(state);

					Long t0 = (Long) r.getObject(String.format("s%d_t0", i));
					Long t1 = (Long) r.getObject(String.format("s%d_t1", i));
					if (t0 != null || t1 != null) {
						if (s == null) {
							LOG.error("RESTORE: CAN'T RESTORE INEXISTENT STEP [{}]", state);
						}
						if (t0 != null)
							s.setT0(t0);
						if (t1 != null)
							s.setT1(t1);
						s.setStart(s.getT0());
					}
					if (s.getT1() != 0)
						lastT1 = s.getT1();
				}

				ResponseModes mode = setup.getResponseModes();
				MemberStatus ms = MemberStatus.fromId(r.getInt("id_msf_state"));
				switch (ms) {
					case CONFIRMED: {
						if (mode.hasResponse(Spectralink.SL_ACCEPT)) {
							m.getStep(Spectralink.SL_ACCEPT).setResponse(Spectralink.R_ACCEPT);
						}
						HandsetScreen screen = setup.getInteractionScreen(Spectralink.SL_ACCEPT);
						HandsetScreen next = screen.getScreen(Spectralink.SL_ACCEPT);

						if (next.getResponses() == 0) {
							m.setStep(screen);
						} else {
							m.setStep(next);
							m.getCurrent().setStart(lastT1 == 0 ? System.currentTimeMillis() : lastT1);
							if (next.hasResponse(Spectralink.SL_START) && setup.getStartDelaySecs() != 0) {
								Spectralink.getInstance().sendDelete(Spectralink.PRIORITY_HIGH, 0, msfId,
										m.getHandset().getAddress());
							} else if (next.hasResponse(Spectralink.SL_FINISH) && setup.getFinishDelaySecs() != 0) {
								Spectralink.getInstance().sendDelete(Spectralink.PRIORITY_HIGH, 0, msfId,
										m.getHandset().getAddress());
							}
						}
					}
						break;
					case STARTED: {
						if (mode.hasResponse(Spectralink.SL_ACCEPT)) {
							m.getStep(Spectralink.SL_ACCEPT).setResponse(Spectralink.R_ACCEPT);
						}
						if (mode.hasResponse(Spectralink.SL_START)) {
							m.getStep(Spectralink.SL_START).setResponse(Spectralink.R_START);
						}
						HandsetScreen screen = setup.getInteractionScreen(Spectralink.SL_START);
						HandsetScreen next = screen.getScreen(Spectralink.SL_START);

						if (next.getResponses() == 0) {
							m.setStep(screen);
						} else {
							m.setStep(next);
							m.getCurrent().setStart(lastT1 == 0 ? System.currentTimeMillis() : lastT1);
							if (next.hasResponse(Spectralink.SL_FINISH) && setup.getFinishDelaySecs() != 0) {
								Spectralink.getInstance().sendDelete(Spectralink.PRIORITY_HIGH, 0, msfId,
										m.getHandset().getAddress());
							}
						}
					}
						break;
					case FINISHED: {
						if (mode.hasResponse(Spectralink.SL_ACCEPT)) {
							m.getStep(Spectralink.SL_ACCEPT).setResponse(Spectralink.R_ACCEPT);
						}
						if (mode.hasResponse(Spectralink.SL_START)) {
							m.getStep(Spectralink.SL_START).setResponse(Spectralink.R_START);
						}
						if (mode.hasResponse(Spectralink.SL_FINISH)) {
							m.getStep(Spectralink.SL_FINISH).setResponse(Spectralink.R_FINISH);
						}
						HandsetScreen screen = setup.getInteractionScreen(Spectralink.SL_FINISH);
						m.setStep(screen);
					}
						break;
					case DISCARDED:
						if (mode.hasResponse(Spectralink.SL_ACCEPT)) {
							m.getStep(Spectralink.SL_ACCEPT).setResponse(Spectralink.R_DELETE);
							LOG.debug("RESTORE {}: t0=" + m.getStep(Spectralink.SL_ACCEPT),
									m.getStep(Spectralink.SL_ACCEPT).getT0());
						}
						break;
					case REJECTED:
						if (mode.hasResponse(Spectralink.SL_ACCEPT)) {
							m.getStep(Spectralink.SL_ACCEPT).setResponse(Spectralink.R_REJECT);
						}
						break;
					case UNKNOWN:
						Step accept = m.getStep(Spectralink.SL_ACCEPT);
						Step start = m.getStep(Spectralink.SL_START);
						Step finish = m.getStep(Spectralink.SL_FINISH);
						if (accept != null) {
							if (accept.getT1() == 0) {
								accept.setResponse(Spectralink.R_NONE);
								accept.setStart(transport.getT1());
								if (accept.getT0() != 0) {
									HandsetScreen screen = setup.getInteractionScreen(Spectralink.SL_ACCEPT);
									m.setStep(screen);
								}
							} else {
								accept.setResponse(Spectralink.R_ACCEPT);
							}
						}
						if (start != null) {
							LOG.debug("RESTORE: start.t1={}", start.getT1());
							if (start.getT1() == 0) {
								start.setResponse(Spectralink.R_NONE);
								start.setStart(accept != null ? accept.getT1() : transport.getT1());
								if (start.getT0() != 0) {
									HandsetScreen screen = setup.getInteractionScreen(Spectralink.SL_START);
									m.setStep(screen);
								}
							} else {
								start.setResponse(Spectralink.R_START);
							}
						}
						if (finish != null) {
							LOG.debug("RESTORE: finish.t1={}", finish.getT1());
							if (finish.getT1() == 0) {
								finish.setResponse(Spectralink.R_NONE);
								if (start == null && accept == null) {
									finish.setStart(transport.getT1());
								} else if (start != null) {
									finish.setStart(start.getT1());
								} else {
									finish.setStart(accept.getT1());
								}
								if (finish.getT0() != 0) {
									HandsetScreen screen = setup.getInteractionScreen(Spectralink.SL_FINISH);
									m.setStep(screen);
								}
							} else {
								finish.setResponse(Spectralink.R_FINISH);
							}
						}
						break;
					default:
						break;

				}
				members.put(spectralinkHandset.getAddress(), m);
			}

			return msfId;

		} catch (Exception e) {
			LOG.error("restorePending", e);
			return 0;
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}

	}

	@SuppressWarnings("resource")
	private int restoreEvent(EventItem event) {
		Connection con = null;
		PreparedStatement ps = null;
		ResultSet r = null;
		int msfId = 0;

		try {
			con = Tools.getCon();
			ps = con.prepareStatement("SELECT * FROM msf_log WHERE id_event=?");
			ps.setInt(1, event.getIdEvent());
			r = ps.executeQuery();
			while (r.next()) {
				int handsetId = r.getInt("id_handset");
				SpectralinkHandset spectralinkHandset = null;
				for (SpectralinkHandset h : HTM.getHandsetMap().values()) {
					if (h.getHandsetId() == handsetId) {
						spectralinkHandset = h;
						break;
					}
				}
				if (spectralinkHandset == null) {
					throw new MetaException(String.format("RESTORE: INVALID HANDSET [%d]", handsetId));
				}
				int staffMemberId = r.getInt("id_staff_member");
				Integer agentId = spectralinkHandset.getStaffMember() == null ? null
						: spectralinkHandset.getStaffMember().getIdStaff();
				if (new Integer(staffMemberId).compareTo(agentId) != 0) {
					throw new MetaException(String.format("RESTORE: INVALID STAFF MEMBER [%s]", agentId + ""));
				}

				msfId = r.getInt("id_msf");

				Member m = new Member(this, spectralinkHandset, setup.getInteractionScreens());
				long lastT1 = 0;
				for (int state : Arrays.asList(Spectralink.SL_ACCEPT, Spectralink.SL_START, Spectralink.SL_FINISH)) {
					int i;
					Step s;
					switch (state) {
						case Spectralink.SL_ACCEPT:
							i = 0;
							break;
						case Spectralink.SL_START:
							i = 1;
							break;
						default:
							i = 2;
					}
					s = m.getStep(state);

					Long t0 = (Long) r.getObject(String.format("s%d_t0", i));
					Long t1 = (Long) r.getObject(String.format("s%d_t1", i));
					if (t0 != null || t1 != null) {
						if (s == null) {
							LOG.error("RESTORE: CAN'T RESTORE INEXISTENT STEP [{}]", state);
						}
						if (t0 != null)
							s.setT0(t0);
						if (t1 != null)
							s.setT1(t1);
						s.setStart(s.getT0());
					}
					if (s.getT1() != 0)
						lastT1 = s.getT1();
				}

				ResponseModes mode = setup.getResponseModes();
				MemberStatus ms = MemberStatus.fromId(r.getInt("id_msf_state"));
				switch (ms) {
					case CONFIRMED: {
						if (mode.hasResponse(Spectralink.SL_ACCEPT)) {
							m.getStep(Spectralink.SL_ACCEPT).setResponse(Spectralink.R_ACCEPT);
						}
						HandsetScreen screen = setup.getInteractionScreen(Spectralink.SL_ACCEPT);
						HandsetScreen next = screen.getScreen(Spectralink.SL_ACCEPT);

						if (next.getResponses() == 0) {
							m.setStep(screen);
						} else {
							m.setStep(next);
							m.getCurrent().setStart(lastT1 == 0 ? System.currentTimeMillis() : lastT1);
							if (next.hasResponse(Spectralink.SL_START) && setup.getStartDelaySecs() != 0) {
								Spectralink.getInstance().sendDelete(Spectralink.PRIORITY_HIGH, 0, msfId,
										m.getHandset().getAddress());
							} else if (next.hasResponse(Spectralink.SL_FINISH) && setup.getFinishDelaySecs() != 0) {
								Spectralink.getInstance().sendDelete(Spectralink.PRIORITY_HIGH, 0, msfId,
										m.getHandset().getAddress());
							}
						}
					}
						break;
					case STARTED: {
						if (mode.hasResponse(Spectralink.SL_ACCEPT)) {
							m.getStep(Spectralink.SL_ACCEPT).setResponse(Spectralink.R_ACCEPT);
						}
						if (mode.hasResponse(Spectralink.SL_START)) {
							m.getStep(Spectralink.SL_START).setResponse(Spectralink.R_START);
						}
						HandsetScreen screen = setup.getInteractionScreen(Spectralink.SL_START);
						HandsetScreen next = screen.getScreen(Spectralink.SL_START);

						if (next.getResponses() == 0) {
							m.setStep(screen);
						} else {
							m.setStep(next);
							m.getCurrent().setStart(lastT1 == 0 ? System.currentTimeMillis() : lastT1);
							if (next.hasResponse(Spectralink.SL_FINISH) && setup.getFinishDelaySecs() != 0) {
								Spectralink.getInstance().sendDelete(Spectralink.PRIORITY_HIGH, 0, msfId,
										m.getHandset().getAddress());
							}
						}
					}
						break;
					case FINISHED: {
						if (mode.hasResponse(Spectralink.SL_ACCEPT)) {
							m.getStep(Spectralink.SL_ACCEPT).setResponse(Spectralink.R_ACCEPT);
						}
						if (mode.hasResponse(Spectralink.SL_START)) {
							m.getStep(Spectralink.SL_START).setResponse(Spectralink.R_START);
						}
						if (mode.hasResponse(Spectralink.SL_FINISH)) {
							m.getStep(Spectralink.SL_FINISH).setResponse(Spectralink.R_FINISH);
						}
						HandsetScreen screen = setup.getInteractionScreen(Spectralink.SL_FINISH);
						m.setStep(screen);
					}
						break;
					case DISCARDED:
						if (mode.hasResponse(Spectralink.SL_ACCEPT)) {
							m.getStep(Spectralink.SL_ACCEPT).setResponse(Spectralink.R_DELETE);
						}
						break;
					case REJECTED:
						if (mode.hasResponse(Spectralink.SL_ACCEPT)) {
							m.getStep(Spectralink.SL_ACCEPT).setResponse(Spectralink.R_REJECT);
						}
						break;
					case UNKNOWN:
						Step accept = m.getStep(Spectralink.SL_ACCEPT);
						Step start = m.getStep(Spectralink.SL_START);
						Step finish = m.getStep(Spectralink.SL_FINISH);
						if (accept != null) {
							if (accept.getT1() == 0) {
								accept.setResponse(Spectralink.R_NONE);
								accept.setStart(event.getT0());
								if (accept.getT0() != 0) {
									HandsetScreen screen = setup.getInteractionScreen(Spectralink.SL_ACCEPT);
									m.setStep(screen);
								}
							} else {
								accept.setResponse(Spectralink.R_ACCEPT);
							}
						}
						if (start != null) {
							if (start.getT1() == 0) {
								start.setResponse(Spectralink.R_NONE);
								start.setStart(accept != null ? accept.getT1() : event.getT0());
								if (start.getT0() != 0) {
									HandsetScreen screen = setup.getInteractionScreen(Spectralink.SL_START);
									m.setStep(screen);
								}
							} else {
								start.setResponse(Spectralink.R_START);
							}
						}
						if (finish != null) {
							if (finish.getT1() == 0) {
								finish.setResponse(Spectralink.R_NONE);
								if (start == null && accept == null) {
									finish.setStart(event.getT0());
								} else if (start != null) {
									finish.setStart(start.getT1());
								} else {
									finish.setStart(accept.getT1());
								}
								if (finish.getT0() != 0) {
									HandsetScreen screen = setup.getInteractionScreen(Spectralink.SL_FINISH);
									m.setStep(screen);
								}
							} else {
								finish.setResponse(Spectralink.R_FINISH);
							}
						}
						break;
					default:
						break;
				}
				members.put(spectralinkHandset.getAddress(), m);
			}

			return msfId;

		} catch (Exception e) {
			LOG.error("restorePending", e);
			return 0;
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}

	}

	public void reconfigure(Object user, HandsetTaskAction setup) {
		this.user = user;
		this.setup = setup;
		this.priority = setup.getPriority();

		for (HandsetScreen s : setup.getAllScreens()) {
			formatText(s);
		}
		formatText(setup.getFinishedScreen());
		formatText(setup.getDiscardedScreen());

		for (Checks sp : Checks.values()) {
			SupervisorNotification n = setup.getSupervisor().getNotification(sp);
			formatText(n.getScreen());
		}

		acceptTimeout = new SupervisorInfo();
		totalRejection = new SupervisorInfo();
		noAgent = new SupervisorInfo();

		deleteList.clear();
		members.clear();
	}

	public Object getUser() {
		return user;
	}

	public HandsetTaskEventListener getListener() {
		return listener;
	}

	private void formatText(HandsetScreen msf) {
		if (user instanceof EventItem) {
			EventItem e = (EventItem) user;
			String format = Tools.getLocationEvent(e.getBed(), e.getEventType(), setup.getFormat());
			String text = msf.getText() == null ? "" : msf.getText();
			format = format.replace("$t", text);
			text = e.getBed().getMvIntegration().getPatientName();
			format = format.replace("$n", text == null ? "" : text);
			text = e.getBed().getMvIntegration().getMvId();
			format = format.replace("$i", text == null ? "" : text);
			Date d = e.getBed().getMvIntegration().getPatientBirthDate();
			if (d == null) {
				format = format.replace("$d", "");
			} else {
				SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
				format = format.replace("$d", sdf.format(d));
			}
			msf.setText(format);
		} else if (user instanceof Transport) {
			Transport e = (Transport) user;
			String format = setup.getFormat();
			format = Tools.getTransportLocation(0, e.getBed0(), format);
			format = Tools.getTransportLocation(1, e.getBed1(), format);
			format = format.replace("$i", e.getTransportRequest().getPatientId() + "");
			format = format.replace("$r", e.getTransportReason());
			format = format.replace("$y", e.getTransportType());
			format = format.replace("$n", e.getTransportRequest().getPatientName());
			format = format.replace("$p", e.getTransportRequest().getPriority() + "");
			if (e.getTransportRequest().getPatientBirthDate() == null
					|| e.getTransportRequest().getPatientBirthDate().isEmpty()) {
				format = format.replace("$d", "00/00/0000");
			} else {
				format = format.replace("$d", e.getTransportRequest().getPatientBirthDate());
			}
			String remark = e.getTransportRequest().getRemark();
			if (remark == null)
				remark = "";
			if (e.getTransportRequest().getPrecaution() != null)
				remark = e.getTransportRequest().getPrecaution() + " " + remark;
			if (!remark.isEmpty())
				remark = "(" + remark.trim() + ")";
			format = format.replace("$o", remark);
			String text = msf.getText() == null ? "" : msf.getText();
			format = format.replace("$t", text);
			msf.setText(format);
		} else if (user instanceof HandsetEvent) {
			HandsetEvent e = (HandsetEvent) user;
			String text = msf.getText() == null ? "" : msf.getText();
			String formatted = Tools.getFormattedHandsetAlarmText(setup.getFormat(), e, text);
			msf.setText(formatted);
		}
	}

	public int started() {
		if (setup.getResponseModes().hasResponse(Spectralink.SL_START)) {
			int c = 0;
			for (Member m : members.values()) {
				switch (m.getResponse(Spectralink.SL_START)) {
					case Spectralink.R_START:
						c++;
				}
			}
			if (c == 0) {
				if (user instanceof EventItem) {
					if (((EventItem) user).getT2() != null)
						c = 1;
				} else if (user instanceof Transport) {
					if (((Transport) user).getT3() != null)
						c = 1;
				}
			}
			return c;
		}
		return 0;
	}

	public int confirmed() {
		if (setup.getResponseModes().hasResponse(Spectralink.SL_ACCEPT)) {
			int c = 0;
			for (Member m : members.values()) {
				switch (m.getResponse(Spectralink.SL_ACCEPT)) {
					case Spectralink.R_ACCEPT:
					case Spectralink.R_CALLBACK:
						c++;
				}
			}
			if (c == 0) {
				if (user instanceof EventItem) {
					if (((EventItem) user).getT1() != null)
						c = 1;
				} else if (user instanceof Transport) {
					if (((Transport) user).getT2() != null)
						c = 1;
				}
			}
			return c;
		}
		return 0;
	}

	public int rejected() {
		if (setup.getResponseModes().hasResponse(Spectralink.SL_REJECT)) {
			int c = 0;
			for (Member m : members.values()) {
				if (m.getResponse(Spectralink.SL_REJECT) == Spectralink.R_REJECT) {
					c++;
				} else {
					// FIXME: maintain this signal errors check for rejected?
					// Handset h = HTM.handsets.get(m.getHandset().getAddress());
					// if (h != null && h.signalErrors > 0) c++;
				}
			}
			return c;
		}
		return 0;
	}

	public int finished() {
		if (setup.getResponseModes().hasResponse(Spectralink.SL_FINISH)) {
			int c = 0;
			for (Member m : members.values()) {
				if (m.getResponse(Spectralink.SL_FINISH) == Spectralink.R_FINISH)
					c++;
			}
			return c;
		} else if (setup.getResponseModes().hasResponse(Spectralink.SL_START)) {
			int c = 0;
			for (Member m : members.values()) {
				if (m.getResponse(Spectralink.SL_START) == Spectralink.R_START)
					c++;
			}
			return c;
		} else if (setup.getResponseModes().hasResponse(Spectralink.SL_ACCEPT)) {
			int c = 0;
			for (Member m : members.values()) {
				if (m.getResponse(Spectralink.SL_ACCEPT) == Spectralink.R_ACCEPT)
					c++;
			}
			return c;
		}
		return 0;
	}

	public boolean checkDone() {
		return finished() >= setup.getMinFinish();
		// if (user instanceof EventItem) {
		// EventItem e = (EventItem) user;
		// if (e.isRaulandCancelHandsetTask()) {
		// int done = 0;
		// int rejected = 0;
		// for (Member m : members.values()) {
		// Step s = m.getStep(Spectralink.SL_ACCEPT);
		// if (s != null) {
		// if (s.response == Spectralink.R_NONE) {
		// return false;
		// } else if (s.response == Spectralink.R_REJECT) {
		// rejected++;
		// }
		// } else {
		// s = m.getStep(Spectralink.SL_FINISH);
		// if (s != null && s.response == Spectralink.R_FINISH) {
		// done++;
		// }
		// }
		// }
		// return (done != 0 && done >= confirmed()) || (rejected == members.size());
		// } else {
		// return finished() >= setup.getMinFinish();
		// }
		// } else {
		// return finished() >= setup.getMinFinish();
		// }
	}

	public List<HandsetRecord> getHandsetList() {
		List<HandsetRecord> list = new ArrayList<HandsetRecord>();
		for (Member m : members.values()) {
			list.add(m.getHandset());
		}
		return list;
	}

	public BaseModel toModel() {
		SimpleDateFormat BR_FORMAT = new SimpleDateFormat("MM/dd/yyyy HH:mm:ss");
		long now = System.currentTimeMillis();
		long elapsed = (now - getT0()) / 1000;
		BaseModel m = new BaseModel();
		int confirmed = confirmed();
		int started = started();
		m.set("id", id);
		m.set("name", setup.getName());
		m.set("priority", setup.getPriority());
		m.set("min_members", setup.getMinMembers());
		m.set("min_finish", setup.getMinFinish());
		m.set("confirmed", confirmed);
		m.set("started", started);
		m.set("finished", t1 != 0);
		m.set("transport", user instanceof Transport);
		boolean acceptAlarm = false;
		if (setup.getSupervisor().getMaxAccept() != 0 && confirmed == 0) {
			Long refTime = null;
			if (user instanceof Transport) {
				refTime = ((Transport) user).getT1();
			} else if (user instanceof EventItem) {
				refTime = ((EventItem) user).getT0();
			} else if (user instanceof HandsetEvent) {
				refTime = ((HandsetEvent) user).getT0();
			}
			long acceptElapsed = refTime == null ? elapsed : (System.currentTimeMillis() - refTime) / 1000;
			acceptAlarm = acceptElapsed >= setup.getSupervisor().getMaxAccept();
		}
		boolean startAlarm = false;
		if (setup.getSupervisor().getMaxStart() != 0 && started == 0 && confirmed != 0) {
			Long refTime = null;
			if (user instanceof Transport) {
				refTime = ((Transport) user).getT2();
			} else if (user instanceof EventItem) {
				refTime = ((EventItem) user).getT1();
			} else if (user instanceof HandsetEvent) {
				refTime = ((HandsetEvent) user).getT1();
			}
			long startElapsed = refTime == null ? elapsed : (System.currentTimeMillis() - refTime) / 1000;
			startAlarm = startElapsed >= setup.getSupervisor().getMaxStart();
		}
		boolean finishAlarm = false;
		if (setup.getSupervisor().getMaxFinish() != 0 && started != 0) {
			Long refTime = null;
			if (user instanceof Transport) {
				refTime = ((Transport) user).getT3();
			} else if (user instanceof EventItem) {
				refTime = ((EventItem) user).getT2();
			} else if (user instanceof HandsetEvent) {
				refTime = ((HandsetEvent) user).getT2();
			}
			long finishElapsed = refTime == null ? elapsed : (System.currentTimeMillis() - refTime) / 1000;
			finishAlarm = finishElapsed >= setup.getSupervisor().getMaxFinish();
		}
		m.set("accept_alarm", acceptAlarm);
		m.set("start_alarm", startAlarm);
		m.set("finish_alarm", finishAlarm);
		m.set("alarm", acceptAlarm || startAlarm || finishAlarm);
		if (t1 == 0) {
			m.set("elapsed", elapsed);
		} else {
			m.set("elapsed", (t1 - getT0()) / 1000);
		}
		m.set("t0_date", BR_FORMAT.format(new Date(t0)));
		m.set("elapsed_time", Tools.formatElapsedTime(elapsed * 1000));
		List<BaseModel> list = new ArrayList<BaseModel>();
		for (Member member : members.values()) {
			list.add(member.toModel());
		}
		m.set("members", list);
		return m;
	}

	public int getIdEvent() {
		return id;
	}

	public Member getIdlest() {
		final Map<StaffMember, Member> map = new LinkedHashMap<StaffMember, Member>();
		// if (user instanceof EventItem) {
		// EventItem e = (EventItem) user;
		// if (e.getBed().getRoom().equals("S08")) {
		// LOG.trace("TESTE");
		// }
		// }
		// criar lista de ramais com login
		for (Member m : members.values()) {
			if (m.getStatus() != MemberStatus.DISCARDED)
				continue;
			if (user instanceof Transport) {
				if (!HTM.canSendGroup(StaffGroupTypes.TRANSPORT, null, m.getHandset().getAddress(), this))
					continue;
			} else if (user instanceof EventItem) {
				if (!HTM.canSendGroup(null, setup.getGroupId(), m.getHandset().getAddress(), this))
					continue;
			} else if (user instanceof HandsetEvent) {
				if (!HTM.canSendGroup(null, setup.getGroupId(), m.getHandset().getAddress(), this))
					continue;
			}
			StaffMember s = m.getHandset().getStaffMember();
			if (s == null)
				continue;
			if (m.getLastTimeout() != 0) {
				if ((System.currentTimeMillis() - m.getLastTimeout()) / 1000 < setup.getResetRejectedSecs()) {
					continue;
				}
				LOG.warn("[{}:{}] RESETTING AGENT TIMEOUT", m.getHandset().getAddress(), s.getStaff());
				m.resetLastTimeout();
			}

			String code = setup.getScripts().get(ScriptHooks.SELECT_AGENT.name());
			if (code != null) {
				// ScriptHooks.SELECT_AGENT:
				Context cx = Context.enter();
				try {
					cx.setLanguageVersion(Context.VERSION_1_2);
					ScriptableObject scope = new ImporterTopLevel(cx);
					scope.defineFunctionProperties(new String[] { "defineClass" }, Global.class,
							ScriptableObject.DONTENUM);
					ScriptableObject.putConstProperty(scope, "SC", SurgicalCenterDaemon.getInstance());
					ScriptableObject.putConstProperty(scope, "TASK", this);
					ScriptableObject.putConstProperty(scope, "HANDSET", m.getHandset());
					ScriptableObject.putConstProperty(scope, "MEMBER", s);
					ScriptableObject.putConstProperty(scope, "HTM", SpectralinkTaskManager.getInstance());
					ScriptableObject.putConstProperty(scope, "SL", Spectralink.getInstance());
					ScriptableObject.putConstProperty(scope, "EVENTS", EventsDaemon.getInstance());
					ScriptableObject.putConstProperty(scope, "TRANSPORTS", TransportsDaemon.getInstance());
					ScriptableObject.putConstProperty(scope, "MD", HandsetEventsDaemon.getInstance());
					ScriptableObject.putConstProperty(scope, "LOG", LOG);
					LOG.trace("SCRIPT [{}:{}]: {}", ScriptHooks.SELECT_AGENT, m.getHandset().getAddress(), code);
					cx.evaluateString(scope, Config.get("script.global"), "GLOBALS", 1, null);
					Object result = cx.evaluateString(scope, code, ScriptHooks.SELECT_AGENT.name(), 1, null);
					LOG.trace("RESULT [{}:{}]: {}", ScriptHooks.SELECT_AGENT, m.getHandset().getAddress(), result);
					if (result instanceof Boolean) {
						if (Boolean.TRUE.equals(result)) {
							LOG.trace("[{}:{}]: MEMBER REFUSED", ScriptHooks.SELECT_AGENT, m.getHandset().getAddress());
							continue;
						}
					}
				} catch (Exception e) {
					LOG.error(ScriptHooks.SELECT_AGENT.name(), e);
				} finally {
					Context.exit();
				}
			}
			map.put(s, m);
		}
		// boolean compareLastTask = true;//queueSorted == false;
		List<StaffMember> staffMember = new ArrayList<StaffMember>(map.keySet());
		staffMember.sort(new Comparator<StaffMember>() {
			@Override
			public int compare(StaffMember o1, StaffMember o2) {
				// if (!compareLastTask || o1.getLastTask() == null || o2.getLastTask() == null)
				// {
				// try {
				// Handset h1 = map.get(o1).getHandset();
				// Handset h2 = map.get(o2).getHandset();
				// return Long.compare(h1.getLastAttempt(), h2.getLastAttempt());
				// } catch (Exception e) {
				// LOG.error("sort", e);
				// return 0;
				// }
				// }
				if (o1.getLastTask() == null)
					return -1;
				if (o2.getLastTask() == null)
					return 1;
				return o1.getLastTask().compareTo(o2.getLastTask());
			}
		});
		// if (queueSorted == false) queueSorted = true;
		if (staffMember.isEmpty())
			return null;
		for (StaffMember s : staffMember) {
			Member m = map.get(s);
			// Handset h = m.getHandset();
			// LOG.info("[{}:{}] {}\t{}", m.getHandset().getAddress(), s.getStaff(),
			// getElapsed(s.getLastTask()), getElapsed(h.getLastAttempt()));
			LOG.info("[{}:{}] {}", m.getHandset().getAddress(), s.getStaff(), getElapsed(s.getLastTask()));
		}
		return map.get(staffMember.get(0));
	}

	private String getElapsed(Long l) {
		if (l == null)
			return "NULL";
		return (System.currentTimeMillis() - l) / 1000 + "";
	}

	public int refreshMembers() {
		Connection con = null;
		PreparedStatement ps = null;
		ResultSet r = null;
		int count = 0;
		try {
			con = Tools.getCon();
			ps = con.prepareStatement("SELECT id_handset, address, handset, b.staff_member FROM handsets a " +
					"INNER JOIN staff_members b ON a.id_staff_member=b.id_staff_member " +
					"INNER JOIN staff_member_groups c ON a.id_staff_member=c.id_staff_member " +
					"WHERE c.id_staff_group=?");
			ps.setInt(1, setup.getGroupId());
			r = ps.executeQuery();

			while (r.next()) {
				count++;
				String address = r.getString("address");
				String agent = r.getString("staff_member");
				if (members.containsKey(address))
					continue;
				SpectralinkHandset spectralinkHandset = HTM.getHandsetMap().get(address);
				if (spectralinkHandset == null)
					continue;
				String code = setup.getScripts().get(ScriptHooks.SELECT_AGENT.name());
				if (code != null) {
					// ScriptHooks.SELECT_AGENT:
					Context cx = Context.enter();
					try {
						cx.setLanguageVersion(Context.VERSION_1_2);
						ScriptableObject scope = new ImporterTopLevel(cx);
						scope.defineFunctionProperties(new String[] { "defineClass" }, Global.class,
								ScriptableObject.DONTENUM);
						ScriptableObject.putConstProperty(scope, "SC", SurgicalCenterDaemon.getInstance());
						ScriptableObject.putConstProperty(scope, "TASK", this);
						ScriptableObject.putConstProperty(scope, "HANDSET", spectralinkHandset);
						ScriptableObject.putConstProperty(scope, "MEMBER", spectralinkHandset.getStaffMember());
						ScriptableObject.putConstProperty(scope, "HTM", SpectralinkTaskManager.getInstance());
						ScriptableObject.putConstProperty(scope, "SL", Spectralink.getInstance());
						ScriptableObject.putConstProperty(scope, "EVENTS", EventsDaemon.getInstance());
						ScriptableObject.putConstProperty(scope, "TRANSPORTS", TransportsDaemon.getInstance());
						ScriptableObject.putConstProperty(scope, "MD", HandsetEventsDaemon.getInstance());
						ScriptableObject.putConstProperty(scope, "LOG", LOG);
						LOG.trace("SCRIPT [{}:{}]: {}", ScriptHooks.SELECT_AGENT, spectralinkHandset.getAddress(),
								code);
						cx.evaluateString(scope, Config.get("script.global"), "GLOBALS", 1, null);
						Object result = cx.evaluateString(scope, code, ScriptHooks.SELECT_AGENT.name(), 1, null);
						LOG.trace("RESULT [{}:{}]: {}", ScriptHooks.SELECT_AGENT, spectralinkHandset.getAddress(),
								result);
						if (result instanceof Boolean) {
							if (Boolean.TRUE.equals(result)) {
								LOG.trace("[{}:{}]: MEMBER REFUSED", ScriptHooks.SELECT_AGENT,
										spectralinkHandset.getAddress());
								continue;
							}
						}
					} catch (Exception e) {
						LOG.error(ScriptHooks.SELECT_AGENT.name(), e);
					} finally {
						Context.exit();
					}
				}

				Member m = new Member(this, spectralinkHandset, setup.getInteractionScreens());

				if (setup.getCallMode() == CallModes.CYCLIC) {
					if (setup.getResponseModes().hasResponse(Spectralink.SL_ACCEPT))
						m.getStep(Spectralink.SL_ACCEPT).reset(Spectralink.R_DELETE);
				}
				members.put(address, m);
				LOG.info("[{}:{}:{}] NEW MEMBER: [{}:{}]", setup.getName(), setup.getGroupId(), id,
						m.getHandset().getAddress(), agent);
			}
			return count;
		} catch (Exception e) {
			LOG.error("", e);
			return 0;
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}
	}

	public void handsetsUpdated() {
		try {
			Iterator<Entry<String, Member>> it = members.entrySet().iterator();
			while (it.hasNext()) {
				Member m = it.next().getValue();
				for (SpectralinkHandset h : HTM.getHandsetMap().values()) {
					if (h.getHandsetId() == m.getHandset().getHandsetId()) {
						if (h.getLoginId() != null && Objects.equal(h.getLoginId(), m.getHandset().getLoginId())) {
							m.setHandset(h);
						} else {
							LOG.warn("[{}:{}] MEMBER REMOVED [{}]/[{}]", m.getHandset().getAddress(), m.getStatus(),
									h.getLoginId(), m.getHandset().getLoginId());
							it.remove();
						}
						break;
					}
				}
			}
		} catch (Exception e) {
			LOG.error("handsetsUpdated", e);
		}
	}

	public int getId() {
		return id;
	}

	public int getPriority() {
		return priority;
	}

	public long getT0() {
		return t0;
	}

	public void setT0(long t0) {
		this.t0 = t0;
	}

	public boolean isMarkedForDeletion() {
		return markedForDeletion;
	}

	public void setMarkedForDeletion(boolean markedForDeletion) {
		this.markedForDeletion = markedForDeletion;
	}

	public SupervisorInfo getAcceptTimeout() {
		return acceptTimeout;
	}

	public SupervisorInfo getTotalRejection() {
		return totalRejection;
	}

	public SupervisorInfo getNoAgent() {
		return noAgent;
	}

	public Map<String, Member> getMembers() {
		return members;
	}

	public HandsetTaskAction getSetup() {
		return setup;
	}

	public long getFinishTimer() {
		return finishTimer;
	}

	public void setFinishTimer(long finishTimer) {
		this.finishTimer = finishTimer;
	}

	public List<String> getDeleteList() {
		return deleteList;
	}

	public int getTotalCyclicMembers() {
		return totalCyclicMembers;
	}

	public void setTotalCyclicMembers(int totalCyclicMembers) {
		this.totalCyclicMembers = totalCyclicMembers;
	}

	@Override
	public String toString() {
		return setup.getName() + ":" + setup.getPriority();
	}

}