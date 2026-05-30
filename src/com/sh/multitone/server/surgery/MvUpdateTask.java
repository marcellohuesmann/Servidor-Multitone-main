package com.sh.multitone.server.surgery;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.KeyManagementException;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.cert.X509Certificate;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.concurrent.Callable;

import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.sh.multitone.server.util.Config;
import com.sh.multitone.server.util.DateUtils;
import com.sh.multitone.server.util.DbUtils;
import com.sh.multitone.server.util.Tools;
import com.sh.multitone.shared.MetaException;
import com.sh.multitone.shared.Surgery;
import com.sh.multitone.shared.SurgeryStep.SurgerySteps;

public class MvUpdateTask implements Callable<Void> {	
	private static final Logger LOG = LoggerFactory.getLogger(MvUpdateTask.class.getName());
	public enum MvUpdateTasks {
		TRANSFER, METRICS, AR_EXIT, CHECKOUT
	}
	
	@SuppressWarnings("unused")
	private static class Auth {
		String username;
		String password;
	}
	
	private static class AuthResult {
		String status;
		String id_token;
	}
		
	@SuppressWarnings("unused")
	private static class Metrics {
		int cd_aviso_cirurgia;
		String dt_realizacao;
		String dt_inicio_anestesia;
		String dt_inicio_cirurgia;
		String dt_fim_cirurgia;
		String dt_fim_anestesia;
		String dt_saida_sal_cir;
		String dt_inicio_limpeza;
		String dt_fim_limpeza;
		String cd_usuario;
		String unidade;
	}
	
	private static class MetricsEnvelope {
		List<Metrics> Dados = new ArrayList<>();
		public MetricsEnvelope(String hospital, String hisUser) {
			Metrics metrics = new Metrics();
			metrics.unidade = hospital;
			metrics.cd_usuario = hisUser;
			Dados.add(metrics);
		}
	}
	
	@SuppressWarnings("unused")
	private static class Checkout {
		int cd_aviso_cirurgia;
		String local_transferencia_pos_alta;
		String dt_saida_rpa_cc;
		String cd_usuario;
		String unidade;
	}
	
	private static class CheckoutEnvelope {
		List<Checkout> Dados = new ArrayList<>();
		public CheckoutEnvelope(String hospital, String hisUser) {
			Checkout checkout = new Checkout();
			checkout.unidade = hospital;
			checkout.cd_usuario = hisUser;
			Dados.add(checkout);
		}
	}
	
	@SuppressWarnings("unused")
	private static class ArExit extends Checkout {
		String dt_entrada_rpa;
		int cd_setor_rpa;
	}
		
	@SuppressWarnings("unused")
	private static class Transfer {
		int cd_atendimento;
		int cd_aviso_cirurgia;
		String dt_chamada_transf;
		String dt_centro_cirurgico;
		String cd_usuario;
		String unidade;
	}
	
	private static class TransferEnvelope {
		List<Transfer> Dados = new ArrayList<>();
		public TransferEnvelope(String hospital, String hisUser) {
			Transfer transfer = new Transfer();
			transfer.unidade = hospital;
			transfer.cd_usuario = hisUser;
			Dados.add(transfer);
		}
	}
	
	private static class ArExitEnvelope {
		List<ArExit> Dados = new ArrayList<>();
		public ArExitEnvelope(String hospital, String hisUser) {
			ArExit arExit = new ArExit();
			arExit.unidade = hospital;
			arExit.cd_usuario = hisUser;
			arExit.local_transferencia_pos_alta = "R";
			Dados.add(arExit);
		}
	}
	
	
	@SuppressWarnings("unused")
	private static class Result {
		int cd_aviso_cirurgia;
		String message;
	}
	
	@SuppressWarnings("unused")
	private static class ResultEnvelope {
		List<Result> Dados = new ArrayList<>();		
	}
	
	private String apiUrl;
	private String apiKey;
	private String username;
	private String password;
	private String hisUser;
	private String hospital;
	private boolean strictSsl;
	private Gson gson = new GsonBuilder().serializeNulls().create();
	private SimpleDateFormat BR_FORMAT = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss");
	private SimpleDateFormat ISO_FORMAT = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss");
	private Surgery surgery;
	private MvUpdateTasks task;		
	private String checkoutCode;	// CHECKOUT
	private String arExitTime;      // AR_EXIT
	private int arHisId;            // AR_EXIT
	private String transportTime;   // TRANSFER
	private int hisId;				// TRANSFER
	private MvUpdateTask() {
		apiUrl = Config.get("surgery.mv.ws");
		apiKey = Config.get("surgery.mv.key");
		username = Config.get("surgery.mv.username");
		password = Config.get("surgery.mv.password");
		hisUser = Config.get("surgery.mv.hisuser");
		hospital = Config.get("surgery.mv.hospital");
		strictSsl = "true".equals(Config.get("surgery.mv.strictSsl"));		
	}
	
	public MvUpdateTask(Surgery surgery) {
		this();
		this.task = MvUpdateTasks.METRICS;
		this.surgery = surgery;		
	}
	
	public MvUpdateTask(Surgery surgery, String checkoutCode) throws MetaException {
		this();
		this.task = MvUpdateTasks.CHECKOUT;
		this.surgery = surgery;
		if (checkoutCode == null) {
			throw new MetaException("No checkout code specified for surgery");
		} 
		this.checkoutCode = checkoutCode;
	}
	
	public MvUpdateTask(Surgery surgery, long arExitTime, int arHisId) throws MetaException {
		this();
		this.task = MvUpdateTasks.AR_EXIT;
		this.surgery = surgery;
		if (surgery.getTagAr() == null) {
			throw new MetaException("No AR enter time specified for surgery");
		} 
		this.arExitTime = arExitTime == 0 ? null : BR_FORMAT.format(new Date(arExitTime));
		this.arHisId = arHisId;
	}

	public MvUpdateTask(Surgery surgery, Integer transportId) throws MetaException {
		this();
		this.task = MvUpdateTasks.TRANSFER;
		this.surgery = surgery;
		if (surgery.getTagCheckin() == null) {
			throw new MetaException("No checkin time informed for surgery");
		}
		try {
			hisId = Integer.parseInt(surgery.getReport().get("id_his"));
		} catch (Exception e) {
			throw new MetaException("No HIS ID specified for surgery");
		}
		if (transportId == null) {
			LOG.warn("No transport requested for surgery: {}", surgery);
			return;
		}

		Connection con = null;
		PreparedStatement ps = null;
		ResultSet r = null;
		try {
			con = Tools.getCon();
			ps = con.prepareStatement("SELECT t0 FROM transports WHERE id_transport=?");
			ps.setInt(1, transportId);
			LOG.debug(Tools.stripObject(ps));
			r = ps.executeQuery();
			r.next();
			long transportTime = r.getLong("t0");
			this.transportTime = BR_FORMAT.format(new Date(transportTime));
		} catch (Exception e) {
			LOG.error("TRANSFER TASK", e);
		} finally {
			DbUtils.closeQuietly(con, ps, r);
		}		
	}

	@Override
	public Void call() throws Exception {
		try {
			String token = getToken();

			if (task == MvUpdateTasks.TRANSFER) {
				TransferEnvelope te = new TransferEnvelope(hospital, hisUser);
				Transfer transfer = te.Dados.get(0);
				transfer.cd_atendimento = hisId;
				transfer.cd_aviso_cirurgia = surgery.getMvId();
				transfer.dt_centro_cirurgico = getBrDate(surgery.getTagCheckin());
				if (transportTime == null) {
					Calendar cal = DateUtils.getFromIsoString(surgery.getTagCheckin());
					cal.add(Calendar.MINUTE, -1);
					transportTime = BR_FORMAT.format(cal.getTime());					
				}
				transfer.dt_chamada_transf = transportTime;
				String body = gson.toJson(te);
				
				getRest("POST", "/v1/transferencia-cc", body, token);							
			} else if (task == MvUpdateTasks.METRICS) {
				for (SurgerySteps step : SurgerySteps.values()) {
					switch (step) {
					case PATIENT_ARRIVAL:
					case ANESTHESIA_START:
					case SURGERY_START:
					case SURGERY_END:
					case ANESTHESIA_END:
					case PATIENT_EXIT:
					//case ROOM_PREPARE:
					case READY:
						if (surgery.getStep(step).getFinish().getDate().isEmpty()) {
							LOG.warn("[{}] Cant't update {} Missing date for step: {}", surgery, task, step);
							return null;
						}
						break;
					default:
						continue;				
					}
				}
				
				
				MetricsEnvelope me = new MetricsEnvelope(hospital, hisUser);
				Metrics metrics = me.Dados.get(0);
				metrics.cd_aviso_cirurgia = surgery.getMvId();
				metrics.dt_realizacao = getBrDate(SurgerySteps.PATIENT_ARRIVAL);
				metrics.dt_inicio_anestesia = getBrDate(SurgerySteps.ANESTHESIA_START);
				metrics.dt_inicio_cirurgia = getBrDate(SurgerySteps.SURGERY_START);
				metrics.dt_fim_cirurgia = getBrDate(SurgerySteps.SURGERY_END);
				metrics.dt_fim_anestesia = getBrDate(SurgerySteps.ANESTHESIA_END);
				metrics.dt_saida_sal_cir = getBrDate(SurgerySteps.PATIENT_EXIT);
				metrics.dt_inicio_limpeza = getFakeRoomPrepare(SurgerySteps.PATIENT_EXIT);
				metrics.dt_fim_limpeza = getBrDate(SurgerySteps.READY);
				String body = gson.toJson(me);
				
				getRest("PUT", "/v1/atualizar-aviso", body, token);
			} else if (task == MvUpdateTasks.AR_EXIT) {
				ArExitEnvelope ce = new ArExitEnvelope(hospital, hisUser);
				ArExit arExit = ce.Dados.get(0);
				arExit.cd_aviso_cirurgia = surgery.getMvId();
				arExit.dt_entrada_rpa = getBrDate(surgery.getTagAr());
				arExit.dt_saida_rpa_cc = arExitTime;
				arExit.cd_setor_rpa = arHisId;
				String body = gson.toJson(ce);
				
				getRest("PUT", "/v1/saida-rpa-cc", body, token);							
			} else if (task == MvUpdateTasks.CHECKOUT) {
				CheckoutEnvelope ce = new CheckoutEnvelope(hospital, hisUser);
				Checkout checkout = ce.Dados.get(0);
				checkout.cd_aviso_cirurgia = surgery.getMvId();
				checkout.dt_saida_rpa_cc = getBrDate(surgery.getTagCheckout());
				checkout.local_transferencia_pos_alta = checkoutCode;
				String body = gson.toJson(ce);
				
				getRest("PUT", "/v1/saida-rpa-cc", body, token);				
			}
		} catch (Exception e) {
			LOG.error(task.name(), e);
		}
	
	return null;
	}
	
	private String getBrDate(String isoDate) throws ParseException {		
		return BR_FORMAT.format(ISO_FORMAT.parse(isoDate));
	}
	
	private String getFakeRoomPrepare(SurgerySteps step) throws ParseException {		
		String date = surgery.getStep(step).getFinish().getDate();
		Calendar c = DateUtils.getFromIsoString(date);
		c.add(Calendar.MINUTE, 1);
		return BR_FORMAT.format(c.getTime());
	}
	
	private String getBrDate(SurgerySteps step) throws ParseException {		
		String date = surgery.getStep(step).getFinish().getDate();
		return BR_FORMAT.format(ISO_FORMAT.parse(date));
	}
	
	private String getToken() throws KeyManagementException, NoSuchAlgorithmException, IOException, MetaException {
		Auth auth = new Auth();
		auth.username = username;
		auth.password = password;
		String body = gson.toJson(auth);
		String json = getRest("PUT", "/v1/authentication", body, null);
		AuthResult result = gson.fromJson(json, AuthResult.class);
		if ("success".equals(result.status)) {
			return result.id_token;
		}
		throw new SecurityException("Invalid credentials");
	}
	
	private String getRest(String method, String path, String body, String token) throws IOException, MetaException, NoSuchAlgorithmException, KeyManagementException {		
		long startTime = System.currentTimeMillis();
		HttpURLConnection con = null;
		try {			 	        
			if (apiUrl.endsWith("/")) {
				apiUrl = apiUrl.substring(0, apiUrl.length()-1);
			}		
			URL url = new URL(apiUrl + path);			
			con = (HttpURLConnection) url.openConnection();
			
			if (apiUrl.startsWith("https") && !strictSsl) {
				SSLContext context = SSLContext.getInstance("TLSv1.2");
				TrustManager[] trustManager = new TrustManager[] {
				    new X509TrustManager() {
				       public X509Certificate[] getAcceptedIssuers() {
				           return new X509Certificate[0];
				       }
				       public void checkClientTrusted(X509Certificate[] certificate, String str) {}
				       public void checkServerTrusted(X509Certificate[] certificate, String str) {}
				    }
				};
				context.init(null, trustManager, new SecureRandom());

				HttpsURLConnection sslCon = (HttpsURLConnection) con;
				sslCon.setSSLSocketFactory(context.getSocketFactory());				
			}	
			
			con.setRequestMethod(method);
			con.setRequestProperty("Content-Type", "application/json");
			con.setRequestProperty("x-api-key", apiKey);
			if (token != null) {
				con.setRequestProperty("Authorization", token);
			}
			
			LOG.debug("[{}] Querying service. TX: {}", path, body);
			con.setDoOutput(true);
			con.connect();
			
			OutputStream os = con.getOutputStream();
			byte[] input = body.getBytes("utf-8");
			os.write(input, 0, input.length);	
			os.flush();
			os.close();		
			
			String json = getBody(con.getInputStream());
			if (con.getResponseCode() == 200) {				
				LOG.debug("[{}] RX: {}", path, json);
				return json;
			} else {
				LOG.error("[{}] RX: {}", path, json);
				throw new MetaException("[" + path + "] Response code: " + con.getResponseCode());
			}
		} catch (IOException e) {
			try {				
				LOG.error("[{}] RX: {}", path, getBody(con.getErrorStream()));
			} catch (Exception ee) {
				LOG.warn("[{}] Could not retrieve error body information", path);
			}
			throw e;			
		} finally {
			LOG.debug("[{}] Total time ms: {}", path, System.currentTimeMillis() - startTime);
		}
	}
	
	private String getBody(InputStream is) throws IOException {
		StringBuilder sb = new StringBuilder();
		String inputLine;
		BufferedReader in = new BufferedReader(new InputStreamReader(is));			
		while ((inputLine = in.readLine()) != null) sb.append(inputLine);
		in.close();
		return sb.toString();
	}	
}
