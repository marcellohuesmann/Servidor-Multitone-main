package com.sh.multitone.shared.voxpath;

import java.io.Serializable;

import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.data.ModelData;

public class MessageItem implements Serializable {
	private static final long serialVersionUID = 1L;

	public enum MessageType {
		FILE("Arquivo"),
		LOCALSTREAM("Espera"),
		DATE("Data"),
		TIME("Hora"),
		MONEY("Moeda"),
		NUMBER_M("Número (M)"),
		NUMBER_F("Número (F)");
		
		private final String typeDesc;
		private MessageType(String desc) {
			typeDesc = desc;			
		}
		
		@Override
		public String toString() {return typeDesc;}
		public static MessageType fromDesc(String s) {
			for (MessageType mt : values())
				if (mt.toString().equals(s))
					return mt;
			return null;
		}
	};
	
	private MessageType type = null;
	private String value = null;

	
	public MessageItem() {
		type = MessageType.FILE;
		value = "";
	}
	
	public MessageItem(MessageType type, String value) {
		this.type = type;
		this.value = value;
	}
	
	public void setType(MessageType t) {type = t;}
	public MessageType getType() {return type;}
	public void setValue(String s) {value=s;}
	public String getValue() {return value;}
	
	public ModelData toModel() {
		BaseModel m = new BaseModel();
		m.set("type", type.ordinal());
		m.set("value", value);
		return m;
	}
	
	public void fromModel(ModelData m) {
		type = MessageType.values()[(Integer) m.get("type")];
		value = m.get("value");
	}
	
}