package com.sh.multitone.server.interfaces.tasy.hsl;

import java.io.Serializable;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;

import com.sh.multitone.server.util.DateUtils;

public class TasyCirurgia implements Serializable {
	public enum StatusCirurgia { NORMAL, PREVISTA, RESERVADA, EXECUTADA, CANCELADA }
	
	private static final long serialVersionUID = 1L;
	public String nr_sequencia;
	public String cd_pessoa_fisica;
	public String nm_paciente;
	public String dt_nascimento_pac;
	public String qt_idade_paciente;
	public String hr_inicio;
	public String nr_minuto_duracao;
	public String ds_cirurgia;
	public String anestesia;
	public String status_cirurgia;
	public String nm_convenio;
	public String nr_atendimento;
	public List<TasyMedico> medicos;
	public List<TasyAlergia> alergias;
	public String cd_unidade_basica;
	public int nr_seq_sala_cir;
	public int getSurgeryId() { return Integer.parseInt(nr_sequencia); }
	public int getMainSurgeonId() { 
		for (TasyMedico tm : medicos) {
			if (tm.principal) {
				return tm.getId();
			}
		}
		return 0;
	}
	public String getMainSurgeon() {
		for (TasyMedico tm : medicos) {
			if (tm.principal) {
				return tm.nome_medico;
			}
		}
		return null;
	}
	
	public String getSurgery() {
		if (ds_cirurgia == null) {
			if (StatusCirurgia.RESERVADA.name().equals(status_cirurgia.toUpperCase())) return "RESERVADA";
			return "NÃO DEFINIDA";
		}
		return ds_cirurgia;
	}
	
	public String getBirthDate() {
		try {
			SimpleDateFormat DTF = new SimpleDateFormat("yyyy-MM-dd");
			SimpleDateFormat DTF_BR = new SimpleDateFormat("dd/MM/yyyy");
			return DTF_BR.format(DTF.parse(dt_nascimento_pac));
		} catch (Exception e) {
			return dt_nascimento_pac;
		}
	}
	
	public String getStartDate() throws ParseException {
		SimpleDateFormat ISO_FORMAT = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss");
		SimpleDateFormat DTF = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
		return ISO_FORMAT.format(DTF.parse(hr_inicio));
	}
	
	public String getEndDate() throws ParseException {
		Calendar c = DateUtils.getFromIsoString(getStartDate());
		c.add(Calendar.MINUTE, Integer.parseInt(nr_minuto_duracao));
		return DateUtils.getIsoDateTime(c);
	}
}
