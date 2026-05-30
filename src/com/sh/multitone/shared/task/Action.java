package com.sh.multitone.shared.task;

import java.io.Serializable;

import com.extjs.gxt.ui.client.data.BaseModel;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.shared.Session;

public abstract class Action implements Serializable {
	private static final long serialVersionUID = 1L;

	public enum ActionTypes {
		SL_TASK(1, "Ramal móvel - Tarefa"),
		SL_SMS(2, "Ramal móvel - Mensagem"),
		SL_TEXTCALL(3, "Ramal móvel - Chamada de texto"),
		PAGER(4, "Envio de pager"),
		FS_CALL(5, "Chamada"),
		EMAIL(6, "E-mail"),
		RAULAND_EVENT(7, "Gerar evento Rauland");
		public final int id;
		public final String desc;
		ActionTypes(int id, String desc) { this.id = id; this.desc = desc; }

		public static ActionTypes fromId(int id) { 
			for (ActionTypes type : ActionTypes.values()) {
				if (type.id == id) return type;
			}
			return null;
		}
		
		public boolean isAllowed() {
			Session session = Multitone.session;
			switch (this) {
			case PAGER:
				return session.isTapTransmitter();
			case SL_SMS:
			case SL_TASK:
				return session.hasHandset();
			case FS_CALL:
			case EMAIL:
			case RAULAND_EVENT:
			case SL_TEXTCALL:
			default:
				// TODO: implement all above
				return false;
			}
		}
	}
	
	private ActionTypes type;
	private String name;
	private transient Task task;
	
	public Action() { }
	protected Action(ActionTypes type) { this.type = type; }
	public ActionTypes getType() { return type; }
	public void setType(ActionTypes type) { this.type = type; }
	public String getName() { return name; }
	public void setName(String name) { this.name = name; }
	public void setTask(Task task) { this.task = task; }
	public Task getTask() { return task; }
	public BaseModel toModel() { 
		BaseModel m = new BaseModel();
		m.set("type", type);
		m.set("name", name);
		return m;
	}
	
	@SuppressWarnings("unused")
	private HandsetTaskAction forceSerialization1; 
}
