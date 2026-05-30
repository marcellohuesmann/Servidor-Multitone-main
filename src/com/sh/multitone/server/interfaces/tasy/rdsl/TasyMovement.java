package com.sh.multitone.server.interfaces.tasy.rdsl;

import java.io.Serializable;
import java.text.ParseException;
import java.text.SimpleDateFormat;

import com.google.gson.Gson;

public class TasyMovement implements Serializable {
	private static final long serialVersionUID = 1L;
	private static final SimpleDateFormat SDF_SRC = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSX");
	/*
"ds_setor_atendimento": "13º Andar - Unidade de Internação - VNS",
  "cd_medico_assistente": "2271",
  "dt_entrada": "2022-02-21T08:48:31.000-03:00",
  "cd_medico_associado": "",
  "nr_atendimento": "25125268",
  "cd_quarto": "1306",
  "cd_pessoa_fisica": "4881255",
  "dt_entrada_unidade": "2022-02-21T08:50:32.000-03:00",
  "ds_base": "SP",
  "dt_alta": "",
  "cd_estabelecimento": "74",
  "ds_tipo_mov": "ADMISSION",
  "cd_setor_atendimento": "1839",
  "dt_atualizacao": "2022-02-21T08:50:40.000-03:00",
  "ie_tipo_mov": "A",
  "nr_seq_interno": "8256"
	 */

	private String cd_medico_assistente;
	private String dt_entrada;
	private String cd_medico_associado;
	private String nr_atendimento;
	private String cd_quarto;
	private String cd_pessoa_fisica;
	private String dt_entrada_unidade;
	private String ds_base;
	private String dt_alta;
	private String cd_estabelecimento;
	private String ds_tipo_mov;
	private String cd_setor_atendimento;
	private String dt_atualizacao;
	private String ie_tipo_mov;
	private String nr_seq_interno;
	private TasyRecord tasyRecord;	

	public String getCd_medico_assistente() { return cd_medico_assistente; }
	public String getDt_entrada() { return dt_entrada; }
	public String getCd_medico_associado() { return cd_medico_associado; }
	public String getNr_atendimento() { return nr_atendimento; }
	public String getCd_quarto() { return cd_quarto; }
	public String getCd_pessoa_fisica() { return cd_pessoa_fisica; }
	public String getDt_entrada_unidade() { return dt_entrada_unidade; }
	public String getDs_base() { return ds_base; }
	public String getDt_alta() { return dt_alta; }
	public String getCd_estabelecimento() { return cd_estabelecimento; }
	public String getDs_tipo_mov() { return ds_tipo_mov; }
	public String getCd_setor_atendimento() { return cd_setor_atendimento; }
	public String getDt_atualizacao() { return dt_atualizacao; }
	public String getIe_tipo_mov() { return ie_tipo_mov; }
	public String getNr_seq_interno() { return nr_seq_interno; }
	public void setCd_medico_assistente(String cd_medico_assistente) { this.cd_medico_assistente = cd_medico_assistente; }
	public void setDt_entrada(String dt_entrada) { this.dt_entrada = dt_entrada; }
	public void setCd_medico_associado(String cd_medico_associado) { this.cd_medico_associado = cd_medico_associado; }
	public void setNr_atendimento(String nr_atendimento) { this.nr_atendimento = nr_atendimento; }
	public void setCd_quarto(String cd_quarto) { this.cd_quarto = cd_quarto; }
	public void setCd_pessoa_fisica(String cd_pessoa_fisica) { this.cd_pessoa_fisica = cd_pessoa_fisica; }
	public void setDt_entrada_unidade(String dt_entrada_unidade) { this.dt_entrada_unidade = dt_entrada_unidade; }
	public void setDs_base(String ds_base) { this.ds_base = ds_base; }
	public void setDt_alta(String dt_alta) { this.dt_alta = dt_alta; }
	public void setCd_estabelecimento(String cd_estabelecimento) { this.cd_estabelecimento = cd_estabelecimento; }
	public void setDs_tipo_mov(String ds_tipo_mov) { this.ds_tipo_mov = ds_tipo_mov; }
	public void setCd_setor_atendimento(String cd_setor_atendimento) { this.cd_setor_atendimento = cd_setor_atendimento; }
	public void setDt_atualizacao(String dt_atualizacao) { this.dt_atualizacao = dt_atualizacao; }
	public void setIe_tipo_mov(String ie_tipo_mov) { this.ie_tipo_mov = ie_tipo_mov; }
	public void setNr_seq_interno(String nr_seq_interno) { this.nr_seq_interno = nr_seq_interno; }
	
	public void setTasyRecord(TasyRecord r) { this.tasyRecord = r; }
	public TasyRecord getTasyRecord() { return tasyRecord; }	
	
	public static TasyMovement fromTasyRecord(TasyRecord r) {
		Gson gson = new Gson();
		TasyMovement m = gson.fromJson(r.getDS_JSON(), TasyMovement.class);
		m.setTasyRecord(r);
		return m;
	}
	
	public boolean isValidDischargeDate() {
		try {
			SDF_SRC.parse(dt_alta);
		} catch (Exception e) {
			return false;
		}
		return true;
	}

	public static void main(String[] args) throws ParseException {
		SDF_SRC.parse("2022-02-21T08:48:31.000-03:00");
//		String json = "{\"NR_SEQUENCIA\":3948932474,\"DT_ATUALIZACAO\":1648140334000,\"IE_EVENTO\":\"118\",\"CD_ESTABELECIMENTO\":74,\"DS_JSON\":\"{\\n  \\\"ds_setor_atendimento\\\": \\\"15º Andar - Unidade de Internação - VNS\\\",\\n  \\\"cd_medico_assistente\\\": \\\"2271\\\",\\n  \\\"dt_entrada\\\": \\\"2022-03-07T10:43:28.000-03:00\\\",\\n  \\\"cd_medico_associado\\\": \\\"\\\",\\n  \\\"nr_atendimento\\\": \\\"25125286\\\",\\n  \\\"cd_quarto\\\": \\\"1507\\\",\\n  \\\"cd_pessoa_fisica\\\": \\\"1334122\\\",\\n  \\\"dt_entrada_unidade\\\": \\\"2022-03-24T16:44:54.000-03:00\\\",\\n  \\\"ds_base\\\": \\\"SP\\\",\\n  \\\"dt_alta\\\": \\\"\\\",\\n  \\\"cd_estabelecimento\\\": \\\"74\\\",\\n  \\\"ds_tipo_mov\\\": \\\"TRANSFER\\\",\\n  \\\"cd_setor_atendimento\\\": \\\"1842\\\",\\n  \\\"dt_atualizacao\\\": \\\"2022-03-24T16:45:09.000-03:00\\\",\\n  \\\"ie_tipo_mov\\\": \\\"T\\\",\\n  \\\"nr_seq_interno\\\": \\\"7615\\\"\\n}\",\"NR_SEQ_FILA\":3948932474}";
//		TasyRecord r = TasyRecord.fromJson(json);
//		TasyMovement m = TasyMovement.fromTasyRecord(r);
//		System.out.println(m);
	}

}
