package com.sh.multitone.shared;

import java.io.Serializable;

public class ExportSettings extends GraphFilter implements Serializable {

	public enum ExportTypes {
		USERS("Usuários", "usuarios"),
		INTERFACES("Interfaces", "interfaces"),
		HANDSETS("Ramais móveis", "ramais_moveis"),
		GROUPS("Grupos", "grupos"),
		EVENT_CATEGORIES("Categoria de eventos", "categoria_eventos"),
		EVENT_TYPES("Tipos de eventos", "tipos_eventos"),
		BEDS("Leitos", "leitos"),
		EVENTS("Eventos", "eventos"),
		HANDSET_EVENTS("Homem caído", "homem_caido"),
		HANDSET_EVENT_ATTENDANCES("Atendimentos homem caído", "atendimentos_homem_caido"),
		HANDSET_ATTENDANCES("Eventos /ramal móvel", "eventos_ramais"),
		CARD_ATTENDANCES("Atendimentos via cartão", "atendimentos_cartoes"),
		ALARMS("Alarmes", "alarmes"), 
		TAP("TAP", "tap"),
		ACTIVITY_VOLUME("Volume de atividade", "volume_atividade"),
		ATTENDANCE_PERFORMANCE("Performance de atendimento", "performance_atendimento"),
		HOURLY_ACTIVITY("Atividade por período", "atividade_periodo"), 
		HANDSET_LOG("Registro de estado dos ramais", "registro_ramais_moveis"),
		CLEANING_AVG("Registro de limpeza", "registro_limpeza"),
		CLEANING_NOC("Registro de limpeza MV", "registro_limpeza_mv"),
		CLEANING_NOC_AVG("Registro de limpeza MV - Médias", "registro_limpeza_mv_avg"),
		STAFF("Equipe", "equipe"), 
		BADGES("Identificações Rauland", "rauland_rtls_identificacoes"), 
		TRANSPORTS("Transportes", "tranportes"), 
		HANDSET_TRANSPORT_ATTENDANCES("Transportes / ramal móvel", "transportes_ramais"),
		TRANSPORTS_VOLUME("Chamados por setor", "transports_volume"),
		TRANSPORTS_DAILY("Chamados por dia", "transports_daily"), 
		TRANSPORTS_STATUS("Estado dos chamados", "transports_status"),
		TRANSPORTS_HANDSETS("Chamados por ramal móvel", "transports_handsets"),
		TRANSPORTS_AGENTS("Chamados por agentes de transporte", "transports_agents"), 
		TRANSPORTS_PERFORMANCE("Desempenho dos chamados", "transports_performance"),
		TRANSPORTS_AVG_DURATION("Tempo médio de chamados por setor", "transports_avg_duration"),
		TRANSPORTS_SECTOR_HOUR("Chamados por setor por hora", "transports_sector_distribuition"),
		TRANSPORTS_TOTAL_HOUR("Total de chamados por hora", "transports_sector_distribuition"),
		TRANSPORTS_TOTAL_MONTH("Total de chamados últimos 12 meses", "transports_monthly"), 
		ASSETS("Equipamentos", "assets"),
		TAG_TRACKING("Rastreio de tags", "tag_tracking");

		private String header;
		private String fileName;
		private ExportTypes(String header, String fileName) {this.header = header; this.fileName = fileName;}
		public String getHeader() {return header;}
		public String getFileName() {return fileName;}
	}	
	
	public enum ExportFormat { 
		TSV("\t"), 
		CSV(";");
		private String delimiter;
		ExportFormat(String delimiter) {this.delimiter = delimiter;}
		public String getDelimiter() {return delimiter;}
	}
	private static final long serialVersionUID = 1L;

	public ExportSettings() {}	
	public ExportTypes export;
	public ExportFormat format;
}
