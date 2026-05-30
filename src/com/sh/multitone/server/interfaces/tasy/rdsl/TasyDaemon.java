package com.sh.multitone.server.interfaces.tasy.rdsl;

import java.io.IOException;
import java.io.StringReader;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.Types;
import java.text.SimpleDateFormat;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.data.ModelData;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.sh.multitone.server.daemons.AlarmsDaemon;
import com.sh.multitone.server.util.AlarmConnectionEmail;
import com.sh.multitone.server.util.Config;
import com.sh.multitone.server.util.DbUtils;
import com.sh.multitone.server.util.Tools;
import com.sh.multitone.shared.Alarm.AlarmTypes;

public class TasyDaemon implements Runnable {
	private static final Logger LOG = LoggerFactory.getLogger(TasyDaemon.class.getName());
	private static final int POLL_INTERVAL = 100;
	private static final int LAST_ACTIVITY_THRESHOLD = 15000;
	private static final int HEALTH_CHECK_INTERVAL = 5000;
	private static final int CLEANUP_INTERVAL = 5 * 60 * 1000;
	private static final int MAX_HISTORY = 50;
	private static final int STAT_PATIENT = 0;
	private static final int STAT_MOVEMENT = 1;
	private static final SimpleDateFormat SDF_SRC = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSX");
	private static final SimpleDateFormat SDF_BD = new SimpleDateFormat("dd/MM/yyyy");
	private static final SimpleDateFormat SDF_STATS = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss");
	private static final Gson gson = new GsonBuilder().setPrettyPrinting().create();
	private static final JsonParser jp = new JsonParser();

	private class TasyStats {
		public long totalCount;
		public long processedCount;
		public long discardedCount;
		public long lastMessage;
		public List<String> history = new ArrayList<String>();
	}

	private long lastCleanup;
	private long lastHealthCheck;
	private long lastActivity;
	private int errors;
	private boolean healthy;
	private AlarmConnectionEmail alarmConfig;
	private boolean running;
	private Thread thread;
	private Properties props;
	private Consumer<String, String> consumer;
	private TasyStats[] stats = new TasyStats[2];
	private int locationId;
	private int unusedPatientDeleteInterval;

	@Override
	public void run() { 
		LOG.info("Thread started");
		while (running) {
			try {
				props = getKafkaConfig(Config.get("tasy.kafkaConsumerConfig"));
				props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, "org.apache.kafka.common.serialization.StringDeserializer");
				props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, "org.apache.kafka.common.serialization.StringDeserializer");
				consumer = new KafkaConsumer<>(props);	    

				final String patient = Config.get("tasy.kafkaPatientTopic");
				final String movement = Config.get("tasy.kafkaPatientMovementTopic");
				consumer.subscribe(Arrays.asList(patient, movement));
				while (running) {
					final Duration interval = Duration.ofMillis(POLL_INTERVAL);
	
					cleanup();
					healthCheck();
	
					ConsumerRecords<String, String> records = consumer.poll(interval);		
					for (ConsumerRecord<String, String> record : records) {
						String key = record.key();
						String value = record.value();					
						long now = System.currentTimeMillis();
						lastActivity = now;
						alarm(null);
						LOG.info("Consumed topic: {} key: {} value: {}", record.topic(), key, value);
						
						if (record.topic().equals(patient)) {
							stats[STAT_PATIENT].totalCount++;
							stats[STAT_PATIENT].lastMessage = now;
							if (processPatient(value)) {
								stats[STAT_PATIENT].processedCount++;
							} else {
								stats[STAT_PATIENT].discardedCount++;
							}
						} else if (record.topic().equals(movement)) {
							stats[STAT_MOVEMENT].totalCount++;
							stats[STAT_MOVEMENT].lastMessage = now;
							if (processMovement(value)) {
								stats[STAT_MOVEMENT].processedCount++;
							} else {
								stats[STAT_MOVEMENT].discardedCount++;
							}
						} else {
							LOG.error("Unexpected topic: {}", record.topic());
						}												
					}
				}							
			} catch (Exception e) {
				LOG.error("config", e);
				alarm(e);
				try { consumer.close(); } catch (Exception ee) { } finally { consumer = null; }
				try { Thread.sleep(1000); } catch (InterruptedException ie) { }
			} 
		}
		try { if(consumer != null) consumer.close(); } catch (Exception ee) { } finally { consumer = null; }
		LOG.info("Thread finished");
	}

	private void healthCheck() {
		long now = System.currentTimeMillis(); 
		if (lastActivity == 0 || (now - lastActivity > LAST_ACTIVITY_THRESHOLD)) {
			if (now - lastHealthCheck > HEALTH_CHECK_INTERVAL) {
				try {
					LOG.debug("Health check: {}", consumer.listTopics());
					lastActivity = System.currentTimeMillis();
					alarm(null);
				} catch (Exception e) {
					LOG.error("Health check failed: {}", e.getMessage());
					alarm(e);
				} finally {
					lastHealthCheck = System.currentTimeMillis();
				}
			}
		}
	}

	private void cleanup() {
		long now = System.currentTimeMillis(); 
		if (now - lastCleanup > CLEANUP_INTERVAL) {
			Connection con = null;
			CallableStatement cs = null;
			try {
				// `tasyManutencaoPessoaFisica`(hora BIGINT, intervalo BIGINT, OUT excluidas INT)
				con = Tools.getCon();
				cs = con.prepareCall("{CALL tasyManutencaoPessoaFisica(?,?,?)}");
				cs.setLong(1, now);
				cs.setLong(2, unusedPatientDeleteInterval);
				cs.registerOutParameter(3, Types.INTEGER);
				LOG.debug(Tools.stripObject(cs));
				cs.execute();
				int rows = cs.getInt(3);
				LOG.info("Cleanup rows deleted: " + rows);
			} catch (Exception e) {
				LOG.error("cleanup", e);
			} finally {
				lastCleanup = System.currentTimeMillis();
				DbUtils.closeQuietly(con, cs, null);
			}
		}
	}

	private void alarm(Exception e) {
		if (e == null) {
			healthy = true;
			errors = 0;
			if (alarmConfig.lastSentEmail != 0) {
				alarmConfig.lastSentEmail = 0;
				Map<String,String> vars = new HashMap<String,String>();
				vars.put("$error", "Atividade restaurada");
				AlarmsDaemon.getInstance().alarm(alarmConfig, false, vars);
			}
		} else {
			healthy = false;
			long now = System.currentTimeMillis();

			errors++;
			if (errors < alarmConfig.retries) return;

			now = System.currentTimeMillis();
			if (alarmConfig.lastSentEmail != 0) {
				long elapsedHours = (now - alarmConfig.lastSentEmail) / 3600000;
				if (elapsedHours < alarmConfig.repeat) {
					return;
				}
			}

			Map<String,String> vars = new HashMap<String,String>();
			String msg = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
			vars.put("$error", "Falha ao verificar tópicos: " + msg);

			AlarmsDaemon.getInstance().alarm(alarmConfig, true, vars);
			alarmConfig.lastSentEmail = now;	
		}
	}
	
	private boolean processMovement(String json) {
		Connection con = null;
		CallableStatement cs = null;

		try {
			TasyRecord r = TasyRecord.fromJson(json);
			TasyMovement m = TasyMovement.fromTasyRecord(r);		
			if (m.getCd_estabelecimento().contentEquals(locationId + "")) {
				if (m.getDs_tipo_mov().equals("DISCHARGE")) {
					if (!m.isValidDischargeDate()) return false;
				}
				addToHistory(stats[STAT_MOVEMENT].history, r.getDS_JSON());
				// `tasyAtendimento`(nrAtendimento INT, cdQuarto VARCHAR(64), cdPessoaFisica INT, jsonIntegracao VARCHAR(512), OUT warn VARCHAR(512), OUT result VARCHAR(512))
				con = Tools.getCon();
				cs = con.prepareCall("{CALL tasyAtendimento(?,?,?,?,?,?)}");
				int i = 1;
				cs.setLong(i++, Long.parseLong(m.getNr_atendimento()));
				cs.setString(i++, m.getCd_quarto());
				cs.setLong(i++, Long.parseLong(m.getCd_pessoa_fisica()));
				cs.setString(i++, r.getDS_JSON());
				cs.registerOutParameter(i++, Types.VARCHAR);
				cs.registerOutParameter(i++, Types.VARCHAR);				
				LOG.debug(Tools.stripObject(cs));
				cs.execute();
				String warn = cs.getString(5);
				if (warn != null) LOG.warn(warn);
				String result = cs.getString(6);
				if (result != null) LOG.info(result);

				return true;
			}
		} catch (Exception e) {
			LOG.error("processMovement", e);
		} finally {
			DbUtils.closeQuietly(con, cs, null);
		}
		return false;
	}

	private boolean processPatient(String json) {
		Connection con = null;
		CallableStatement cs = null;

		try {
			TasyRecord r = TasyRecord.fromJson(json);
			if (r.getCD_ESTABELECIMENTO() == locationId) {
				TasyPatient p = TasyPatient.fromTasyRecord(r);
				addToHistory(stats[STAT_PATIENT].history, r.getDS_JSON());

				// `tasyPessoaFisica`(cdPessoaFisica INT, nmPessoaFisica VARCHAR(255), dtNascimento VARCHAR(45), dtAtualizacao BIGINT, jsonIntegracao TEXT)
				con = Tools.getCon();
				cs = con.prepareCall("{CALL tasyPessoaFisica(?,?,?,?,?)}");
				int i = 1;
				cs.setLong(i++, Integer.parseInt(p.getCd_pessoa_fisica()));
				cs.setString(i++, p.getNm_pessoa_fisica());
				cs.setString(i++, SDF_BD.format(SDF_SRC.parse(p.getDt_nascimento()).getTime()));
				cs.setLong(i++, SDF_SRC.parse(p.getDt_atualizacao()).getTime());
				cs.setString(i++, r.getDS_JSON());
				LOG.debug(Tools.stripObject(cs));
				cs.execute();			
				return true;
			}		
		} catch (Exception e) {
			LOG.error("processPatient", e);
		} finally {
			DbUtils.closeQuietly(con, cs, null);
		}

		return false;
	}

	private void addToHistory(List<String> history, String json) {
		try {
			JsonElement je = jp.parse(json);
			String prettyJsonString = gson.toJson(je);
			synchronized(history) {
				history.add(prettyJsonString);
				if (history.size() > MAX_HISTORY) history.remove(0);
			}
		} catch (Exception e) {
			LOG.error("addToHistory", e);
		}
	}
	
	private TasyDaemon() {
		alarmConfig = new AlarmConnectionEmail(AlarmTypes.TASY_ERROR);
		stats[STAT_PATIENT] = new TasyStats();
		stats[STAT_MOVEMENT] = new TasyStats();
		lastCleanup = lastHealthCheck = System.currentTimeMillis();
		locationId = Integer.parseInt(Config.get("tasy.locationId"));
		unusedPatientDeleteInterval = Integer.parseInt(Config.get("tasy.unusedPatientDeleteInterval")) * 60 * 60 * 1000;

		running = true;
		thread = new Thread(this);
		thread.setName("TasyKafkaConsumer");
		thread.setDaemon(true);
		thread.start();		
	}

	private void terminate() {
		running = false;
		try {
			thread.join();
		} catch (InterruptedException e) {
			LOG.error("terminate", e);
		}
	}

	private Properties getKafkaConfig(String config) throws IOException {
		String[] toReplace = { "tasy.kafkaBootstrapServer", 
				"tasy.ConfluentUsername",
				"tasy.ConfluentPassword",
		"tasy.kafkaGroupId" };
		for (String key : toReplace) {
			String toFind = "${" + key + "}";
			String value = Config.get(key);
			config = config.replace(toFind, value);
		}

		Properties p = new Properties();
		StringReader sr = new StringReader(config);
		p.load(sr);	
		return p;
	}

	public ModelData getStats() {
		ModelData m = new BaseModel();
		m.set("healthy", running && healthy ? "SIM" : "NÃO");
		m.set("lastActivity", lastActivity == 0 ? "" : SDF_STATS.format(lastActivity));
		m.set("totalCount", stats[STAT_MOVEMENT].totalCount + stats[STAT_PATIENT].totalCount);
		m.set("patientProcessed", stats[STAT_PATIENT].processedCount);
		m.set("patientDiscarded", stats[STAT_PATIENT].discardedCount);
		m.set("patientTotal", stats[STAT_PATIENT].totalCount);
		m.set("patientLastMessage", stats[STAT_PATIENT].lastMessage == 0 ? "" : SDF_STATS.format(stats[STAT_PATIENT].lastMessage));
		List<String> patientHistory = new ArrayList<String>();
		synchronized(stats[STAT_PATIENT].history) {
			patientHistory.addAll(stats[STAT_PATIENT].history);
		}
		m.set("patientHistory", patientHistory);
		m.set("movementProcessed", stats[STAT_MOVEMENT].processedCount);
		m.set("movementDiscarded", stats[STAT_MOVEMENT].discardedCount);
		m.set("movementTotal", stats[STAT_MOVEMENT].totalCount);
		m.set("movementLastMessage", stats[STAT_MOVEMENT].lastMessage == 0 ? "" : SDF_STATS.format(stats[STAT_MOVEMENT].lastMessage));
		List<String> movementHistory = new ArrayList<String>();
		synchronized(stats[STAT_MOVEMENT].history) {
			movementHistory.addAll(stats[STAT_MOVEMENT].history);
		}
		m.set("movementHistory", movementHistory);				
		return m;
	}
	
	// singleton
	private static TasyDaemon daemon;

	public static void createInstance() {
		if (daemon != null) return;
		daemon = new TasyDaemon();
	}
	
	public static TasyDaemon getInstance() { return daemon; }
	
	public static void shutdown() {
		if (daemon == null) return;
		try {
			if (daemon != null) {
				daemon.terminate();
			}
		} catch (Exception e) {
			LOG.error("shutdown" ,e);
		} finally {
			daemon = null;
		}
	}
			
}
