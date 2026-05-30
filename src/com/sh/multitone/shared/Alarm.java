package com.sh.multitone.shared;

import java.util.Arrays;
import java.util.List;

import com.extjs.gxt.ui.client.Style.SortDir;
import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.store.ListStore;
import com.sh.multitone.client.Multitone;

public class Alarm extends BaseModel {
	
	public enum AlarmTypes {
		IFACE_TAP("tapConnection","Rauland TAP: conexão", true, true, true, "$interface", "$error"),
		IFACE_TRANSMITTER("tapTransmitter","Transmissor TAP: conexão", true, true, true, "$interface", "$error"),
		IFACE_SL("slConnection","Spectralink: conexão", true, true, true, "$interface", "$error"),
		INVALID_TAP("invalidTapMsg", "Rauland TAP: mensagem inválida", true, false, false, "$interface", "$error", "$msg", "$pager"),
		MESSAGE_ERROR("messageNotSent","Transmissor TAP: mensagem não enviada", true, false, false, "$address", "$message", "$source", "$response"),
		HANDSET_BATTERY("handsetBattery","Ramal móvel: bateria", false, false, true, "$address", "$agent"),
		HANDSET_SIGNAL("handsetSignal","Ramal móvel: sinal", false, false, true, "$address", "$agent"),
		TOTAL_REJECTION("totalRejection", "TRM: rejeição total", false, false, false, "$event", "$wing", "$room", "$bed"),
		ACCEPT_TIMEOUT("acceptTimeout", "TRM: atraso para aceite", false, false, false, "$event", "$wing", "$room", "$bed"), 
		START_TIMEOUT("startTimeout", "TRM: atraso para início", false, false, false, "$event", "$wing", "$room", "$bed", "$address", "$agent"), 
		FINISH_TIMEOUT("finishTimeout", "TRM: atraso para finalização", false, false, false, "$event", "$wing", "$room", "$bed", "$address", "$agent"), 
		FINISH_EARLY("finishEarly", "TRM: finalização incorreta", false, false, false, "$event", "$wing", "$room", "$bed", "$address", "$agent"),
		MV_ERROR("mvUpdateFailed", "MV: falha na atualização do leito", true, false, false, "$event", "$wing", "$room", "$bed", "$error"),
		IFACE_RBI("rbiConnection","Rauland RTLS: conexão", true, true, true, "$interface", "$error"), // TODO: RENUM IDS?
		POOL_EXHAUSTED("poolExhausted", "Rauland RTLS: Falha na alocação no pool de identificações", true, false, false, "$card", "$reader"),
		IFACE_READER("readerConnection","RFID: conexão", true, true, true, "$interface", "$error"),
		INVALID_CARD("invalidCard","RFID: cartão inválido", true, false, false, "$cardnum", "$reader"),
		EXIT_TIMEOUT("exitTimeout", "RFID: tempo excedido aguardando saída", true, false, false, "$card", "$reader"),
		DOUBLE_ENTRY("doubleEntry", "RFID: nova entrada sem saída", true, false, false, "$card", "$reader", "$newreader"),
		IFACE_FS("fsConnection", "FreeSWITCH: conexão", true, true, true, "$error"),
		IFACE_MC("mcConnection","Rauland Marquee: conexão", true, true, true, "$interface", "$error"),
		INVALID_MC("invalidMarqueeMsg", "Rauland Marquee: mensagem inválida", true, false, false, "$interface", "$error", "$msg"),
		IFACE_CONSOLE("consoleConnection","Console: conexão", true, true, true, "$interface", "$error"),
		IFACE_MARQUEE("marqueeConnection", "Painel LCD: conexão", true, true, true, "$interface", "$error"),
		TRANSPORT_TIMEOUT("transportTimeout", "Transporte: tempo máximo excedido", false, false, false, "$priority", "$src", "$dst", "$requester", "$type", "$reason", "$date", "$t1", "$t2", "$t3", "$patient", "$patientid", "$elapsed", "$agents"),
		IFACE_SH("shConnection", "Smart Hospitality: servidor UDP", true, false, true, "$error"),
		SH_MESSAGE("shError", "Smart Hospitality: mensagem rejeitada", true, false, false, "$error"),
		NO_AGENT("noAgent", "TRM: tarefa sem agente logado", false, false, false, "$event", "$wing", "$room", "$bed", "$group"),
		INVALID_SIP("invalidSipMsg", "Rauland SIP: mensagem inválida", true, false, false, "$interface", "$error", "$msg"),
		INVALID_CENTRAK_DATA("invalidCentrakData", "Centrak: mensagem inválida", true, false, false, "$data"),
		TAG_OUT_OF_RANGE("tagOutOfRange", "Centrak: tag fora de área", true, false, false, "$data"),
		TASY_ERROR("tasyCheckFailed", "Tasy: falha de conectividade", true, true, true, "$error");
		private String key;
		private String text;
		private boolean preference;
		private boolean connection;
		private boolean restorable;
		private List<String> vars;
		private AlarmTypes(String key, String text, boolean preference, boolean connection, boolean restorable, String... vars) {
			this.key = key; this.text = text; this.preference = preference; this.connection = connection; this.restorable = restorable;
			this.vars = Arrays.asList(vars);
		}
		public String getKey() {return key;}
		public String getText() {return text;}
		public boolean isPreference() {return preference;}
		public boolean isConnection() {return connection;}
		public boolean isRestorable() {return restorable;}
		public int getId() {return ordinal() + 1;}
		public List<String> getVars() {return vars;}
		public static AlarmTypes fromId(int id) {return AlarmTypes.values()[id-1];}
		public static String getVarDesc(String var) {
			if (var.equals("$interface"))
				return "Interface";
			else if (var.equals("$error"))
				return "Msg";
			else if (var.equals("$msg"))
				return "Mensagem TAP";
			else if (var.equals("$pager"))
				return "Pager";
			else if (var.equals("$agent"))
				return "Agente";
			else if (var.equals("$address"))
				return "Ramal";
			else if (var.equals("$event"))
				return "Evento";
			else if (var.equals("$wing"))
				return "Ala";
			else if (var.equals("$room"))
				return "Quarto";
			else if (var.equals("$bed"))
				return "Leito";
			else if (var.equals("$card"))
				return "Dados do cartão";
			else if (var.equals("$reader"))
				return "Leitor";
			else if (var.equals("$newreader"))
				return "Novo leitor";
			else if (var.equals("$cardnum"))
				return "Número do cartão";			
			else if (var.equals("$priority"))
				return "P";
			else if (var.equals("$src"))
				return "De";
			else if (var.equals("$dst"))
				return "Para";
			else if (var.equals("$requester"))
				return "Solicitante";
			else if (var.equals("$type"))
				return "Tipo";
			else if (var.equals("$reason"))
				return "Motivo";
			else if (var.equals("$date"))
				return "Data";
			else if (var.equals("$t1"))
				return "Alocação";
			else if (var.equals("$t2"))
				return "Aceite";
			else if (var.equals("$t3"))
				return "Início";
			else if (var.equals("$patient"))
				return "Paciente";
			else if (var.equals("$patientid"))
				return "Nº atendimento";
			else if (var.equals("$elapsed"))
				return "Tempo decorrido";
			else if (var.equals("$agents"))
				return "Agentes";
			else if (var.equals("$agent"))
				return "Agente";
			else if (var.equals("$group"))
				return "Grupo";
			else if (var.equals("$data"))
				return "Dados";
			else
				return var;
		}
		
		public static ListStore<KeyValueModel> toListStore() {
			ListStore<KeyValueModel> store = new ListStore<KeyValueModel>();
			for (AlarmTypes t : AlarmTypes.values()) {
				if (!t.isAllowed()) continue;
				store.add(new KeyValueModel(t.getId(), t.getText()));
			}
			store.sort("value", SortDir.ASC);
			return store;
		}
		
		public boolean isAllowed() {
			switch (this) {
			case DOUBLE_ENTRY:
			case EXIT_TIMEOUT:
			case IFACE_READER:
			case INVALID_CARD:
				return Multitone.session.isRfid();			
			case IFACE_TAP:
			case INVALID_TAP:
				return Multitone.session.isRaulandTap();
			case IFACE_MC:
			case INVALID_MC:
				return Multitone.session.isRaulandMarquee();
			case IFACE_TRANSMITTER:
			case MESSAGE_ERROR:
				return Multitone.session.isTapTransmitter();
			case MV_ERROR:
				return Multitone.session.isMv();
			case POOL_EXHAUSTED:
			case IFACE_RBI:
				return Multitone.session.isRaulandRtls();
			case ACCEPT_TIMEOUT:
			case FINISH_EARLY:
			case FINISH_TIMEOUT:
			case HANDSET_BATTERY:
			case HANDSET_SIGNAL:
			case IFACE_SL:
			case START_TIMEOUT:
			case TOTAL_REJECTION:
			case TRANSPORT_TIMEOUT:
			case NO_AGENT:
				return Multitone.session.hasHandset();
			case IFACE_FS:
				return Multitone.session.isFreeswitch();
			case IFACE_CONSOLE:
				return Multitone.session.isYealink();
			case IFACE_MARQUEE:
				return Multitone.session.isMarquee();
			case IFACE_SH:
			case SH_MESSAGE:
				return Multitone.session.isSmartHospitality();
			case INVALID_SIP:
				return Multitone.session.isRaulandSip();
			case INVALID_CENTRAK_DATA:
			case TAG_OUT_OF_RANGE:
				return Multitone.session.isCentrak();
			case TASY_ERROR:
				return Multitone.session.isTasy();
			default:
				return false;
			}
		}
	}
	
	private static final long serialVersionUID = 1L;

	public Alarm() {}	
	public AlarmTypes forceSerialization;
	public void setIdAlarm(Integer i) {set("id_alarm",i);}
	public Integer getIdAlarm() {return get("id_alarm");}
	public void setAlarmEpoch(long l) {set("alarm_epoch",l);}
	public Long getAlarmEpoch() {return get("alarm_epoch");}
	public void setIdAlarmType(Integer i) {set("id_alarm_type",i);}
	public Integer getIdAlarmType() {return get("id_alarm_type");}
	public void setAlarmData(String s) {set("alarm_data",s);}
	public String getAlarmData() {return get("alarm_data");}
	public void setEmailResult(String s) {set("email_result",s);}
	public String getEmailResult() {return get("email_result");}	
	
//	public static void main(String[] args) {
//		for (AlarmTypes a : AlarmTypes.values())
//		System.out.println(String.format("UPDATE alarm_types SET alarm_type='%s' WHERE id_alarm_type=%d;", a.text, a.getId()));
//	}
}
