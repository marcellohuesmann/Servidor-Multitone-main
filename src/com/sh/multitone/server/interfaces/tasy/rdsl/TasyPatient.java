package com.sh.multitone.server.interfaces.tasy.rdsl;

import java.io.Serializable;

import com.google.gson.Gson;

public class TasyPatient implements Serializable {
	private static final long serialVersionUID = 1L;

	/*
	 *  "ds_base": "SP",
  "nm_social": "",
  "nr_prontuario": "140568",
  "ds_email": "claudiofreitass.cf@gmail.com",
  "ds_sexo": "MALE",
  "nr_cpf": "14054802893",
  "nm_pessoa_fisica": "Claudio de Freitas",
  "dt_nascimento": "1973-07-07T00:00:00.000-03:00",
  "nr_telefone_celular": "(11) 971520704",
  "nm_mae": "ALICE DA SILVA DE FREITAS",
  "dt_atualizacao": "2022-03-01T15:00:07.000-03:00",
  "cd_pessoa_fisica": "1091292"
	 */
	private String ds_base;
	private String nm_social;
	private String nr_prontuario;
	private String ds_email;
	private String ds_sexo;
	private String nr_cpf;
	private String nm_pessoa_fisica;
	private String dt_nascimento;
	private String nr_telefone_celular;
	private String nm_mae;
	private String dt_atualizacao;
	private String cd_pessoa_fisica;

	private TasyRecord tasyRecord;
	
	public String getDs_base() { return ds_base; }
	public String getNm_social() { return nm_social; }
	public String getNr_prontuario() { return nr_prontuario; }
	public String getDs_email() { return ds_email; }
	public String getDs_sexo() { return ds_sexo; }
	public String getNr_cpf() { return nr_cpf; }
	public String getNm_pessoa_fisica() { return nm_pessoa_fisica; }
	public String getDt_nascimento() { return dt_nascimento; }
	public String getNr_telefone_celular() { return nr_telefone_celular; }
	public String getNm_mae() { return nm_mae; }
	public String getDt_atualizacao() { return dt_atualizacao; }
	public String getCd_pessoa_fisica() { return cd_pessoa_fisica; }
	public void setDs_base(String ds_base) { this.ds_base = ds_base; }
	public void setNm_social(String nm_social) { this.nm_social = nm_social; }
	public void setNr_prontuario(String nr_prontuario) { this.nr_prontuario = nr_prontuario; }
	public void setDs_email(String ds_email) { this.ds_email = ds_email; }
	public void setDs_sexo(String ds_sexo) { this.ds_sexo = ds_sexo; }
	public void setNr_cpf(String nr_cpf) { this.nr_cpf = nr_cpf; }
	public void setNm_pessoa_fisica(String nm_pessoa_fisica) { this.nm_pessoa_fisica = nm_pessoa_fisica; }
	public void setDt_nascimento(String dt_nascimento) { this.dt_nascimento = dt_nascimento; }
	public void setNr_telefone_celular(String nr_telefone_celular) { this.nr_telefone_celular = nr_telefone_celular; }
	public void setNm_mae(String nm_mae) { this.nm_mae = nm_mae; }
	public void setDt_atualizacao(String dt_atualizacao) { this.dt_atualizacao = dt_atualizacao; }
	public void setCd_pessoa_fisica(String cd_pessoa_fisica) { this.cd_pessoa_fisica = cd_pessoa_fisica; }
	public void setTasyRecord(TasyRecord r) { this.tasyRecord = r; }
	public TasyRecord getTasyRecord() { return tasyRecord; }
	public static TasyPatient fromTasyRecord(TasyRecord r) {
		Gson gson = new Gson();
		TasyPatient p = gson.fromJson(r.getDS_JSON(), TasyPatient.class);
		p.setTasyRecord(r);
		return p;
	}
}
