package com.sh.multitone.shared.task;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.extjs.gxt.ui.client.data.BaseModel;

public class HandsetTaskAction extends Action {

	private static final long serialVersionUID = 1L;

	private static final int DEFVOL = 1;

	public enum ScriptHooks {
		SELECT_AGENT("Selecionar agente"),
		RESPONSE_RECEIVED("Resposta recebida");

		public final String desc;

		ScriptHooks(String desc) {
			this.desc = desc;
		}
	}

	public enum CallModes {
		ALL("Chamar todos"), CYCLIC("Agente mais ocioso");

		public final String desc;

		CallModes(String desc) {
			this.desc = desc;
		}
	}

	public enum ResponseModes {
		ACCEPT("Aceitar"),
		ACCEPT_START("Aceitar/Iniciar"),
		ACCEPT_FINISH("Aceitar/Finalizar"),
		ACCEPT_START_FINISH("Aceitar/Iniciar/Finalizar"),
		ACCEPT_REJECT("Aceitar-Rejeitar"),
		ACCEPT_REJECT_START("Aceitar-Rejeitar/Iniciar"),
		ACCEPT_REJECT_FINISH("Aceitar-Rejeitar/Finalizar"),
		ACCEPT_REJECT_START_FINISH("Aceitar-Rejeitar/Iniciar/Finalizar"),
		START("Iniciar"),
		START_FINISH("Iniciar/Finalizar"),
		FINISH("Finalizar");

		public final String desc;
		public final int mask;

		ResponseModes(String desc) {
			this.desc = desc;
			int mask = 0;
			String[] parts = name().split("_");
			for (int i = 0; i < parts.length; i++) {
				String part = parts[i];
				if ("ACCEPT".equals(part)) {
					mask += HandsetScreen.R_ACCEPT;
				} else if ("REJECT".equals(part)) {
					mask += HandsetScreen.R_REJECT;
				} else if ("START".equals(part)) {
					mask += HandsetScreen.R_START;
				} else if ("FINISH".equals(part)) {
					mask += HandsetScreen.R_FINISH;
				}
			}
			this.mask = mask;
		}

		public boolean hasResponse(int response) {
			return (mask & response) == response;
		}
	}

	public enum MemberStatus {
		DISCARDED(-2, "Mínimo atingido"), UNKNOWN(-1, "Aguardando resposta"), REJECTED(0, "Rejeitado"),
		CONFIRMED(1, "Confirmado"), STARTED(2, "Iniciado"), FINISHED(3, "Finalizado");

		public final int value;
		public final String desc;

		MemberStatus(int value, String desc) {
			this.value = value;
			this.desc = desc;
		}

		public static MemberStatus fromId(int id) {
			for (MemberStatus ms : MemberStatus.values()) {
				if (ms.value == id) {
					return ms;
				}
			}
			return null;
		}
	};

	public MemberStatus forceSerialization; // FIXME: proper place

	private HandsetScreen finishedScreen;
	private HandsetScreen discardedScreen;
	private HandsetScreen initialScreen;

	private HandsetTaskSupervisor supervisor = new HandsetTaskSupervisor();
	private Map<String, String> scripts = new LinkedHashMap<String, String>();
	private ResponseModes responseModes;
	private CallModes callMode = CallModes.ALL;

	private String format;
	private int priority;
	private int groupId;
	private int minMembers = 1;
	private int minFinish = 1;
	private int resetRejectedSecs = 30;
	private int startDelaySecs = 60;
	private int finishDelaySecs = 300;
	private List<Integer> rejections;
	private List<Integer> obstacles;
	private boolean cancelAccept;

	public HandsetTaskAction() {
		super(ActionTypes.SL_TASK);

		setFormat("$e $w-$r:$b $t");

		for (ScriptHooks s : ScriptHooks.values())
			scripts.put(s.name(), null);

		finishedScreen = new HandsetScreen("ENCERRADO", 0);
		discardedScreen = new HandsetScreen("MÍNIMO ATINGIDO", 0);

		setResponseModes(ResponseModes.ACCEPT_REJECT_START_FINISH);
	}

	public CallModes getCallMode() {
		return callMode;
	}

	public void setCallMode(CallModes callMode) {
		this.callMode = callMode;
	}

	public ResponseModes getResponseModes() {
		return responseModes;
	}

	public void setResponseModes(ResponseModes responseModes) {
		if (this.responseModes == responseModes)
			return;
		this.responseModes = responseModes;
		buildApp();
	}

	public String getFormat() {
		return format;
	}

	public void setFormat(String format) {
		this.format = format;
	}

	public int getPriority() {
		return priority;
	}

	public void setPriority(int priority) {
		this.priority = priority;
	}

	public int getGroupId() {
		return groupId;
	}

	public void setGroupId(int groupId) {
		this.groupId = groupId;
	}

	public int getMinMembers() {
		return minMembers;
	}

	public void setMinMembers(int minMembers) {
		this.minMembers = minMembers;
	}

	public int getMinFinish() {
		return minFinish;
	}

	public void setMinFinish(int minFinish) {
		this.minFinish = minFinish;
	}

	public int getResetRejectedSecs() {
		return resetRejectedSecs;
	}

	public void setResetRejectedSecs(int resetRejectedSecs) {
		this.resetRejectedSecs = resetRejectedSecs;
	}

	public int getStartDelaySecs() {
		return startDelaySecs;
	};

	public void setStartDelaySecs(int startDelaySecs) {
		this.startDelaySecs = startDelaySecs;
	}

	public int getFinishDelaySecs() {
		return finishDelaySecs;
	}

	public void setFinishDelaySecs(int finishDelaySecs) {
		this.finishDelaySecs = finishDelaySecs;
	}

	public HandsetScreen getInitialScreen() {
		return initialScreen;
	}

	public void setInitialScreen(HandsetScreen handsetScreen) {
		this.initialScreen = handsetScreen;
	}

	public HandsetScreen getFinishedScreen() {
		return finishedScreen;
	}

	public void setFinishedScreen(HandsetScreen handsetScreen) {
		finishedScreen = handsetScreen;
	}

	public HandsetScreen getDiscardedScreen() {
		return discardedScreen;
	}

	public void setDiscardedScreen(HandsetScreen handsetScreen) {
		discardedScreen = handsetScreen;
	}

	public boolean isCancelAccept() {
		return cancelAccept;
	}

	public void setCancelAccept(boolean b) {
		cancelAccept = b;
	}

	public List<Integer> getRejections() {
		return rejections;
	}

	public void setRejections(List<Integer> rejections) {
		this.rejections = rejections;
	}

	public List<Integer> getObstacles() {
		return obstacles;
	}

	public void setObstacles(List<Integer> obstacles) {
		this.obstacles = obstacles;
	}

	public Map<String, String> getScripts() {
		return scripts;
	}

	public HandsetTaskSupervisor getSupervisor() {
		return supervisor;
	}

	private void buildApp() {
		switch (responseModes) {
			case ACCEPT:
				initialScreen = new HandsetScreen("Aceitar?", DEFVOL, HandsetScreen.R_ACCEPT);
				initialScreen.setScreen(HandsetScreen.R_ACCEPT, new HandsetScreen("Aceito"));
				break;
			case ACCEPT_FINISH:
				initialScreen = new HandsetScreen("Aceitar?", DEFVOL, HandsetScreen.R_ACCEPT);
				initialScreen
						.setScreen(HandsetScreen.R_ACCEPT,
								new HandsetScreen("Finalizado?", DEFVOL, HandsetScreen.R_FINISH))
						.setScreen(HandsetScreen.R_FINISH, new HandsetScreen("Finalizado"));
				break;
			case ACCEPT_REJECT:
				initialScreen = new HandsetScreen("Aceitar?");
				initialScreen.setResponses(HandsetScreen.R_ACCEPT + HandsetScreen.R_REJECT);
				initialScreen.setScreen(HandsetScreen.R_ACCEPT, new HandsetScreen("Aceito"));
				initialScreen.setScreen(HandsetScreen.R_REJECT, new HandsetScreen("Rejeitado"));
				break;
			case ACCEPT_REJECT_FINISH:

				initialScreen = new HandsetScreen("Aceitar?", DEFVOL, HandsetScreen.R_ACCEPT + HandsetScreen.R_REJECT);
				initialScreen.setScreen(HandsetScreen.R_REJECT, new HandsetScreen("Rejeitado"));
				initialScreen
						.setScreen(HandsetScreen.R_ACCEPT,
								new HandsetScreen("Finalizado?", DEFVOL, HandsetScreen.R_FINISH))
						.setScreen(HandsetScreen.R_FINISH, new HandsetScreen("Concluído"));
				break;
			case ACCEPT_REJECT_START:
				initialScreen = new HandsetScreen("Aceitar?", DEFVOL, HandsetScreen.R_ACCEPT + HandsetScreen.R_REJECT);
				initialScreen.setScreen(HandsetScreen.R_REJECT, new HandsetScreen("Rejeitado"));
				initialScreen
						.setScreen(HandsetScreen.R_ACCEPT,
								new HandsetScreen("Iniciado?", DEFVOL, HandsetScreen.R_START))
						.setScreen(HandsetScreen.R_START, new HandsetScreen("Concluído"));
				break;
			case ACCEPT_START:
				initialScreen = new HandsetScreen("Aceitar?", DEFVOL, HandsetScreen.R_ACCEPT);
				initialScreen
						.setScreen(HandsetScreen.R_ACCEPT,
								new HandsetScreen("Iniciado?", DEFVOL, HandsetScreen.R_START))
						.setScreen(HandsetScreen.R_START, new HandsetScreen("Iniciado"));
				break;
			case FINISH:
				initialScreen = new HandsetScreen("Finalizado?", DEFVOL, HandsetScreen.R_FINISH);
				initialScreen.setScreen(HandsetScreen.R_FINISH, new HandsetScreen("Finalizado"));
				break;
			case ACCEPT_REJECT_START_FINISH:
				initialScreen = new HandsetScreen("Aceitar?", DEFVOL, HandsetScreen.R_ACCEPT + HandsetScreen.R_REJECT);
				initialScreen.setScreen(HandsetScreen.R_REJECT, new HandsetScreen("Rejeitado"));
				initialScreen
						.setScreen(HandsetScreen.R_ACCEPT,
								new HandsetScreen("Iniciado?", DEFVOL, HandsetScreen.R_START))
						.setScreen(HandsetScreen.R_START,
								new HandsetScreen("Finalizado?", DEFVOL, HandsetScreen.R_FINISH))
						.setScreen(HandsetScreen.R_FINISH, new HandsetScreen("Concluído"));
				break;
			case START:
				initialScreen = new HandsetScreen("Iniciado?", DEFVOL, HandsetScreen.R_START);
				initialScreen.setScreen(HandsetScreen.R_START, new HandsetScreen("Iniciado"));
				break;
			case ACCEPT_START_FINISH:
				initialScreen = new HandsetScreen("Aceitar?", DEFVOL, HandsetScreen.R_ACCEPT);
				initialScreen
						.setScreen(HandsetScreen.R_ACCEPT,
								new HandsetScreen("Iniciado?", DEFVOL, HandsetScreen.R_START))
						.setScreen(HandsetScreen.R_START,
								new HandsetScreen("Finalizado?", DEFVOL, HandsetScreen.R_FINISH))
						.setScreen(HandsetScreen.R_FINISH, new HandsetScreen("Concluído"));
				break;
			case START_FINISH:
				initialScreen = new HandsetScreen("Iniciar?", DEFVOL, HandsetScreen.R_START);
				initialScreen
						.setScreen(HandsetScreen.R_START,
								new HandsetScreen("Finalizado?", DEFVOL, HandsetScreen.R_FINISH))
						.setScreen(HandsetScreen.R_FINISH, new HandsetScreen("Concluído"));
				break;
			default:
				break;
		}
	}

	private List<HandsetScreen> getScreens(HandsetScreen s, List<Integer> masks) {
		List<HandsetScreen> handsetScreens = new ArrayList<HandsetScreen>();
		if (masks.contains(s.getResponses()))
			handsetScreens.add(s);

		for (int m : masks) {
			HandsetScreen sub = s.getScreen(m);
			if (sub == null || !masks.contains(sub.getResponses()))
				continue;
			handsetScreens.add(sub);
			handsetScreens.addAll(getScreens(sub, masks));
		}
		return handsetScreens;
	}

	public Set<HandsetScreen> getAllScreens() {
		List<Integer> masks = Arrays.asList(HandsetScreen.R_ACCEPT, HandsetScreen.R_ACCEPT + HandsetScreen.R_REJECT,
				HandsetScreen.R_REJECT, HandsetScreen.R_START, HandsetScreen.R_FINISH, 0);
		Set<HandsetScreen> set = new LinkedHashSet<HandsetScreen>();
		set.addAll(getScreens(initialScreen, masks));
		return set;
	}

	public Set<HandsetScreen> getInteractionScreens() {
		List<Integer> masks = Arrays.asList(HandsetScreen.R_ACCEPT, HandsetScreen.R_ACCEPT + HandsetScreen.R_REJECT,
				HandsetScreen.R_REJECT, HandsetScreen.R_START, HandsetScreen.R_FINISH);
		Set<HandsetScreen> set = new LinkedHashSet<HandsetScreen>();
		set.addAll(getScreens(initialScreen, masks));
		return set;
	}

	public HandsetScreen getInteractionScreen(int mask) {
		for (HandsetScreen s : getInteractionScreens()) {
			if (s.hasResponse(mask))
				return s;
		}
		return null;
	}

	@Override
	public BaseModel toModel() {
		BaseModel m = super.toModel();
		m.set("ta", this);
		return m;
	}

	public static void main(String[] args) {
		HandsetTaskAction a = new HandsetTaskAction();
		// a.setResponseModes(ResponseModes.ACCEPT_REJECT_FINISH);
		// List<Integer> masks = Arrays.asList(HandsetScreen.R_ACCEPT,
		// HandsetScreen.R_ACCEPT + HandsetScreen.R_REJECT, HandsetScreen.R_REJECT,
		// HandsetScreen.R_START, HandsetScreen.R_FINISH);
		// for (HandsetScreen s : a.getScreens(a.getInitialScreen(), masks)) {
		// System.out.println(s.getText());
		// }
		for (HandsetScreen s : a.getInteractionScreens()) {
			System.out.println(s.getText());
		}

	}

}
