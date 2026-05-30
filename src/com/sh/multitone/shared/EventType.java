package com.sh.multitone.shared;

import com.extjs.gxt.ui.client.data.BaseModel;

public class EventType extends BaseModel {
			
	private static final long serialVersionUID = 1L;

	public static final int EVENT_AP = 0;
	public static final int MAX_PRIORITY = 10;
	
	public enum EventSources {
		SYS(0, "Sistema"),
		RAULAND_TAP(1, "Rauland TAP"),
		RAULAND_MC(2, "Rauland MC"),
		API(3, "API"),
		MV(4, "MV"), 
		WEB(5, "WEB"),
		HL7(6, "HL7"),
		SL(7, "SL"), 
		RFID(8, "RFID"),
		RAULAND_SIP(9, "Rauland SIP"),
		CENTRAK(10, "Centrak");
		public final int id;
		public final String desc;
		EventSources(int id, String desc) {this.id=id; this.desc = desc;}
		public boolean isRauland() {  
			return this == RAULAND_MC || this == RAULAND_SIP || this == RAULAND_TAP;
		}
		public static EventSources fromId(int id) {
			for (EventSources s : EventSources.values()) {
				if (s.id == id) return s;
			}
			return null;
		}
	}

	public enum ServiceEvents {
		INTERNACAO(0, "Internação"),
		ALTA_MEDICA(1, "Alta médica"),
		AGUARDANDO_ALTA_ADMINISTRATIVA(2, "Aguardando alta adminsitrativa"),
		ALTA_ADMINISTRATIVA(3, "Alta administrativa"),
		ALTA_HOSPITALAR(4, "Alta hospitalar"),
		PARA_HIGIENIZACAO(5, "Para higienização"),
		AGUARDANDO_LIMPEZA(6, "Aguardando limpeza"),
		LIMPEZA(7, "Limpeza"),		
		AGUARDANDO_POS_LIMPEZA(8, "Aguardando pós-limpeza"),
		POS_LIMPEZA(9, "Pós-limpeza"),
		AGUARDANDO_MANUTENCAO(10, "Aguardando manutenção"),
		MANUTENCAO(11, "Manutenção"),
		TRANSFERENCIA(12, "Transferência"),
		CANCELAMENTO_ALTA_MEDICA(13, "Cancelamento alta médica"),
		CANCELAMENTO_ALTA_HOSPITALAR(14, "Cancelamento alta hospitalar"),
		LIMPO(15, "Limpo"),
		VAGO(16, "Vago"),
		AGUARDANDO_RETORNO_POS_LIMPEZA(17, "Aguardando retorno de pós-limpeza");
		public final int id;
		public final String desc;
		ServiceEvents(int id, String desc) {this.id=id; this.desc = desc;}
	}
	public EventType() { setPreferred(false); }
	
	public void setIdEventType(Integer i) {set("id_event_type",i);}
	public Integer getIdEventType() {return get("id_event_type");}
	public void setEventType(String s) {set("event_type",s);}
	public String getEventType() {return get("event_type");}	
	public void setIdRauland(String s) {set("r4",s);}
	public String getIdRauland() {return get("r4");}
	public void setBackground(String s) {set("background",s);}
	public String getBackground() {return get("background");}
	public void setColor(String s) {set("color",s);}
	public String getColor() {return get("color");}
	public void setPriority(int i) {set("priority",i);}
	public int getPriority() {return get("priority");}
	public void setExtension(String s) {set("extension", s);}
	public String getExtension() {return get("extension");}
	public void setIdMvEvent(Integer id) {set("id_mv_event", id);}
	public Integer getIdServiceEvent() {return get("id_mv_event");}
	public void setIdEventCategory(int i) {set("id_event_category", i);}
	public int getIdEventCategory() {return get("id_event_category");}
	public void setHl7(String s) { set("hl7", s); }
	public String getHl7() {return get("hl7");}
	public void setTimeout(Integer i) { set ("timeout", i);}
	public Integer getTimeout() {return get("timeout");}
	public void setPreferred(boolean b) {set("preferred", b);}
	public boolean getPreferred() {return get("preferred");}
	public void setSmartHospitality(String sh) { set("smart_hospitality", sh); }
	public String getSmartHospitality() { return get("smart_hospitality"); }
	public void setR5kDtmf(String dtmf) { set("r5k_dtmf", dtmf); }
	public String getR5kDtmf() { return get("r5k_dtmf"); }
	
	public ServiceEvents forceSerialization;
	
	public boolean isServiceEvent(ServiceEvents e) {
		Integer i = getIdServiceEvent();
		if ( i == null ) return false;
		return i.equals(e.id);
	}
	
	public boolean isServiceEvent() { return getIdServiceEvent() != null; }
	
	@Override
	public String toString() {return getEventType();}

	
}