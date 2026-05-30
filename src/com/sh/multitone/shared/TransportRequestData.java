package com.sh.multitone.shared;

import java.io.Serializable;
import java.util.List;

import com.sh.multitone.shared.task.HandsetTaskAction;

public class TransportRequestData implements Serializable {
	 
	public enum TransportDataTypes {
		TRANSPORT_TYPES("Tipo", "transport_types", "id_transport_type", "transport_type"),
		TRANSPORT_REASONS("Motivo", "transport_reasons", "id_transport_reason", "transport_reason"),
		TRANSPORT_PRECAUTIONS("Precauções", "transport_precautions", "id_transport_precaution", "transport_precaution");
		public final String title;
		public final String table;
		public final String id;
		public final String field;
		TransportDataTypes(String title, String table, String id, String field) {
			this.title = title;
			this.table = table;
			this.id = id;
			this.field = field;
		}
		public String getTitle() { return "Transportes - " + title + "s"; }
	}

	private static final long serialVersionUID = 1L;
	public TransportRequestData() {};
	public List<KeyValueModel> transportTypes;
	public List<KeyValueModel> transportClasses;
	public List<KeyValueModel> transportReasons;
	public List<KeyValueModel> transportPrecautions;
	public List<KeyValueModel> transportGroups;
	public List<KeyValueModel> staffMembers;
	public List<HandsetRecord> handsets;
	public TreeFolder beds;
	public HandsetTaskAction setup;
	public boolean requireHisId;
	public boolean priorityFromReason;
	public boolean allowChangePriority;
	public boolean agentsFromType;
	public boolean allowChangeAgents;
	public boolean allowAgentSelect;
	public boolean allowSchedule;
	public TransportDataTypes forceSerialization;
}
