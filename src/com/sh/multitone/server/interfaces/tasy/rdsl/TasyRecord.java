package com.sh.multitone.server.interfaces.tasy.rdsl;

import java.io.Serializable;

import com.google.gson.Gson;

public class TasyRecord implements Serializable {
	
	private static final long serialVersionUID = 1L;

	private long NR_SEQUENCIA;
	private long DT_ATUALIZACAO;
	private int IE_EVENTO;
	private int CD_ESTABELECIMENTO;
	private String DS_JSON;
	private long NR_SEQ_FILA;
	private String json;
	
	public long getNR_SEQUENCIA() { return NR_SEQUENCIA; }
	public long getDT_ATUALIZACAO() { return DT_ATUALIZACAO; }
	public int getIE_EVENTO() { return IE_EVENTO; }
	public int getCD_ESTABELECIMENTO() { return CD_ESTABELECIMENTO; }
	public String getDS_JSON() { return DS_JSON; }
	public long getNR_SEQ_FILA() { return NR_SEQ_FILA; }
	public void setNR_SEQUENCIA(int nR_SEQUENCIA) { NR_SEQUENCIA = nR_SEQUENCIA; }
	public void setDT_ATUALIZACAO(long dT_ATUALIZACAO) { DT_ATUALIZACAO = dT_ATUALIZACAO; }
	public void setIE_EVENTO(int iE_EVENTO) { IE_EVENTO = iE_EVENTO; }
	public void setCD_ESTABELECIMENTO(int cD_ESTABELECIMENTO) { CD_ESTABELECIMENTO = cD_ESTABELECIMENTO; }
	public void setDS_JSON(String dS_JSON) { DS_JSON = dS_JSON; }
	public void setNR_SEQ_FILA(long nR_SEQ_FILA) { NR_SEQ_FILA = nR_SEQ_FILA; }

	public void setJson(String json) { this.json = json; }
	public String getJson() { return json; }
	
	public static TasyRecord fromJson(String json) {
		Gson gson = new Gson();
		TasyRecord r = gson.fromJson(json, TasyRecord.class);
		r.setJson(json);
		return r;
	}
}
