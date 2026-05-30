package com.sh.multitone.shared;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Date;
import java.util.Iterator;
import java.util.List;

import com.sh.multitone.shared.EventType.EventSources;

public class MvIntegration implements Serializable {

	private static final long serialVersionUID = 1L;

	public enum IntegrationTypes {
		MV, UNIDAC
	}

	public enum MvStatusTypes {
		A("Acompanhante"),
		O("Ocup. por paciente"),
		V("Vago"),
		L("Em Limpeza"),
		I("Ocup. por infecção"),
		R("Ocup. por reserva"),
		E("Reforma"),
		M("Manutenção"),
		N("Interditado"),
		C("Interditado por infecção"),
		T("Interditado temporariamente");

		public final String status;

		MvStatusTypes(String status) {
			this.status = status;
		}
	}

	public enum MvCleaningTypes {
		PL("Pós Limpeza"),
		EH("Em Higienização"),
		RO("Rouparia"),
		PH("Para Higienização");

		public final String status;

		MvCleaningTypes(String status) {
			this.status = status;
		}
	}

	public enum IntegrationCommandTypes {
		PL(IntegrationTypes.MV, "Pós Limpeza", "PL"),
		EH(IntegrationTypes.MV, "Em Higienização", "EH"),
		RO(IntegrationTypes.MV, "Rouparia", "RO"),
		PH(IntegrationTypes.MV, "Para Higienização", "PH"),
		V(IntegrationTypes.MV, "Vago", "V"),
		M(IntegrationTypes.MV, "Manutenção/Reforma/Interditado", "M"),
		L0(IntegrationTypes.UNIDAC, "Início de limpeza", "1"),
		L1(IntegrationTypes.UNIDAC, "Fim de limpeza", "2"),
		R0(IntegrationTypes.UNIDAC, "Início de rouparia", "3"),
		R1(IntegrationTypes.UNIDAC, "Fim de rouparia", "4"),
		P0(IntegrationTypes.UNIDAC, "Início de pós limpeza", "5"),
		P1(IntegrationTypes.UNIDAC, "Fim de pós limpeza", "6"),
		R(IntegrationTypes.UNIDAC, "Reforma", "7");

		public final IntegrationTypes integration;
		public final String status;
		public final String code;

		IntegrationCommandTypes(IntegrationTypes integration, String status, String code) {
			this.integration = integration;
			this.status = status;
			this.code = code;
		}
	}

	public enum Operation {
		I("Internação do Paciente", "Interna"),
		AM("Alta Médica", "Alta M"),
		AH("Alta Hospitalar", "Alta Hospitalar"),
		CM("Cancelamento de Alta Médica", "Cancelamento de Alta M"),
		CH("Cancelamento de Alta Hospitalar", "Cancelamento de Alta Hospitalar"),
		TX("Transferência de Leito", "Transfer"),
		L("Em limpeza", "Em limpeza"),
		PL("Em pós-limpeza", "Em pós-limpeza"),
		V("Liberar leito", "Liberar leito");

		public final String oper;
		private final String loose;

		Operation(String oper, String loose) {
			this.oper = oper;
			this.loose = loose;
		}

		public static Operation fromString(String operation) {
			for (Operation o : Operation.values()) {
				if (operation.startsWith(o.loose))
					return o;
			}
			return null;
		}
	};

	public static class IntegrationStep {
		public Operation operation;
		public EventSources source;

		public IntegrationStep(Operation operation, EventSources source) {
			this.operation = operation;
			this.source = source;
		}

		@Override
		public String toString() {
			return "[" + operation + "," + source + "]";
		}
	}

	public MvIntegration() {
		clear();
	}

	private Integer serviceId;

	private Integer building;
	private String lastBed;
	private Operation operation;

	private String patientName;
	private String birthDate; // string version for ipc
	private Date patientBirthDate;

	private String mvId;
	private MvStatusTypes status;
	private MvCleaningTypes cleaningStatus;
	private transient List<IntegrationStep> operations = new ArrayList<IntegrationStep>();

	private String lastMvId;
	private MvStatusTypes lastStatus;
	private MvCleaningTypes lastCleaningStatus;
	private transient List<IntegrationStep> lastOperations = new ArrayList<IntegrationStep>();

	public void clear() {
		serviceId = null;
		patientName = null;
		patientBirthDate = null;
		operation = null;
		building = null;
		lastBed = null;
		if (mvId != null) {
			lastMvId = mvId;
			lastStatus = status;
			lastCleaningStatus = cleaningStatus;
			lastOperations.clear();
			lastOperations.addAll(operations);
		}
		mvId = null;
		status = MvStatusTypes.V;
		cleaningStatus = null;
		operations.clear();
	}

	public void purge() {
		serviceId = null;
		patientName = null;
		patientBirthDate = null;
		operation = null;
		building = null;
		mvId = null;
		status = MvStatusTypes.V;
		cleaningStatus = null;
		operations.clear();

		lastBed = null;
		lastMvId = null;
		lastStatus = null;
		lastCleaningStatus = null;
		lastOperations.clear();
	}

	public void copy(MvIntegration o) {
		serviceId = o.serviceId;
		patientName = o.patientName;
		patientBirthDate = o.patientBirthDate;
		mvId = o.mvId;
		status = o.status;
		cleaningStatus = o.cleaningStatus;
		operation = o.operation;
		building = o.building;
		lastBed = o.lastBed;
	}

	public Integer getServiceId() {
		return serviceId;
	}

	public void setServiceId(Integer serviceId) {
		this.serviceId = serviceId;
	}

	public Operation getOperation() {
		return operation;
	}

	public void setOperation(Operation operation) {
		this.operation = operation;
	}

	public Integer getBuilding() {
		return building;
	}

	public void setBuilding(Integer building) {
		this.building = building;
	}

	public void setLastBed(String lastBed) {
		this.lastBed = lastBed;
	}

	public String getLastBed() {
		return lastBed;
	}

	public String getPatientName() {
		return patientName;
	}

	public void setPatientName(String patientName) {
		this.patientName = patientName;
	}

	public void setBirthDate(String birthDate) {
		this.birthDate = birthDate;
	}

	public String getBirthDate() {
		return birthDate;
	}

	public Date getPatientBirthDate() {
		return patientBirthDate;
	}

	public void setPatientBirthDate(Date patientBirthDate) {
		this.patientBirthDate = patientBirthDate;
	}

	public String getMvId() {
		return mvId == null ? null : (mvId.isEmpty() ? null : mvId);
	}

	public void setMvId(String mvId) {
		this.mvId = mvId == null ? null : (mvId.isEmpty() ? null : mvId);
	}

	public MvStatusTypes getStatus() {
		return status;
	}

	public void setStatus(MvStatusTypes status) {
		this.status = status;
	}

	public MvCleaningTypes getCleaningStatus() {
		return cleaningStatus;
	}

	public void setCleaningStatus(MvCleaningTypes cleaningStatus) {
		this.cleaningStatus = cleaningStatus;
	}

	public boolean addOperation(Operation o, EventSources s) {
		return addOperation(new IntegrationStep(o, s));
	}

	public boolean addOperation(IntegrationStep is) {
		if (is.operation == Operation.I) {
			operations.clear();
		} /*
			 * else if (findOperation(operations, is.operation, null)) {
			 * return false;
			 * }
			 */
		operations.add(is);
		operation = is.operation;
		return true;
	}

	public void removeOperation(Operation o) {
		Iterator<IntegrationStep> it = operations.iterator();
		while (it.hasNext()) {
			if (it.next().operation.equals(o)) {
				it.remove();
				break;
			}
		}
		if (operations.size() > 0) {
			operation = operations.get(operations.size() - 1).operation;
		} else {
			operation = null;
		}
	}

	public void setLastMvId(String lastMvId) {
		this.lastMvId = lastMvId == null ? null : (lastMvId.isEmpty() ? null : lastMvId);
	}

	public String getLastMvId() {
		return lastMvId == null ? null : (lastMvId.isEmpty() ? null : lastMvId);
	}

	public MvStatusTypes getLastStatus() {
		return lastStatus;
	}

	public void setLastStatus(MvStatusTypes lastStatus) {
		this.lastStatus = lastStatus;
	}

	public MvCleaningTypes getLastCleaningStatus() {
		return lastCleaningStatus;
	}

	public void setLastCleaningStatus(MvCleaningTypes lastCleaningStatus) {
		this.lastCleaningStatus = lastCleaningStatus;
	}

	public boolean previouslyExecuted(String mvId, Operation o, EventSources s) {
		return findOperation(operations, o, s) || ((lastMvId == mvId || (lastMvId != null && lastMvId.equals(mvId)))
				&& findOperation(lastOperations, o, s));
	}

	private boolean findOperation(List<IntegrationStep> list, Operation operation, EventSources source) {
		Iterator<IntegrationStep> it = list.iterator();
		while (it.hasNext()) {
			IntegrationStep is = it.next();
			if (is.operation != operation)
				continue;
			if (source != null && source != is.source)
				continue;
			return true;
		}
		return false;
	}

	public boolean isIntegration() {
		return building != null;
	}

	public String toString() {
		String s = status == null ? "[NULL]"
				: ("[" + status + (cleaningStatus == null ? "" : "(" + cleaningStatus + ")") + "]");
		String ls = lastStatus == null ? "[NULL]"
				: ("[" + lastStatus + (lastCleaningStatus == null ? "" : "(" + lastCleaningStatus + ")") + "]");
		return s + " id: " + serviceId + " mv: " + mvId + " " + operations.toString() + " *" + ls + " mv: " + lastMvId
				+ " " + lastOperations.toString();
	}

	private MvStatusTypes parseStatus(String status) {
		MvStatusTypes s = null;
		try {
			s = MvStatusTypes.valueOf(status);
		} catch (Exception e) {
		}
		return s;
	}

	private MvCleaningTypes parseCleaningStatus(String type) {
		MvCleaningTypes ct = null;
		try {
			ct = MvCleaningTypes.valueOf(type);
		} catch (Exception e) {
		}
		return ct;
	}

	public void setStatus(String status) {
		this.status = parseStatus(status);
	}

	public void setLastStatus(String lastStatus) {
		this.lastStatus = parseStatus(lastStatus);
	}

	public void setCleaningType(String type) {
		this.cleaningStatus = parseCleaningStatus(type);
	}

	public void setLastCleaningType(String type) {
		this.lastCleaningStatus = parseCleaningStatus(type);
	}

	public void setOperations(List<IntegrationStep> list) {
		operations.clear();
		if (list == null)
			return;
		for (IntegrationStep is : list)
			addOperation(is);
	}

	public void setLastOperations(List<IntegrationStep> list) {
		lastOperations.clear();
		if (list == null)
			return;
		lastOperations.addAll(list);
	}

	public List<IntegrationStep> getOperations() {
		return operations;
	}

	public List<IntegrationStep> getLastOperations() {
		return lastOperations;
	}
}
