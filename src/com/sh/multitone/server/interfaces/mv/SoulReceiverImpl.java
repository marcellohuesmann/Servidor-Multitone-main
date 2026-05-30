package com.sh.multitone.server.interfaces.mv;

import java.text.Normalizer;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.jws.WebService;
import javax.xml.ws.BindingProvider;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import webservicePadrao.core.jintegra.mv.com.br.Webservice;
import webservicePadrao.core.jintegra.mv.com.br.WebservicePadraoLocator;

import com.mycila.xmltool.CallBack;
import com.mycila.xmltool.XMLDoc;
import com.mycila.xmltool.XMLTag;
import com.sh.multitone.server.SystemBootstrap;
import com.sh.multitone.server.daemons.EventsDaemon;
import com.sh.multitone.server.daemons.InterfacesDaemon;
import com.sh.multitone.server.interfaces.chn.Multitone;
import com.sh.multitone.server.interfaces.chn.UnidacMultitone;
import com.sh.multitone.server.util.Config;
import com.sh.multitone.server.util.Tools;
import com.sh.multitone.shared.Bed;
import com.sh.multitone.shared.MetaException;
import com.sh.multitone.shared.MvExchange;
import com.sh.multitone.shared.MvIntegration;
import com.sh.multitone.shared.MvIntegration.IntegrationCommandTypes;
import com.sh.multitone.shared.MvMonitor;
import com.sh.multitone.shared.MvIntegration.IntegrationTypes;
import com.sh.multitone.shared.MvIntegration.MvCleaningTypes;	
import com.sh.multitone.shared.MvIntegration.MvStatusTypes;
import com.sh.multitone.shared.MvIntegration.Operation;

@WebService(endpointInterface = "com.sh.multitone.server.interfaces.mv.SoulReceiver")
public class SoulReceiverImpl implements SoulReceiver {
	private static final Logger LOG = LoggerFactory.getLogger(SoulReceiverImpl.class.getName());
	private static final int MAX_HISTORY = 25;
	public static List<MvExchange> rx = new ArrayList<MvExchange>();
	public static List<MvExchange> tx = new ArrayList<MvExchange>();

	@Override
	public String processar(String xml) {
		boolean saveToHistory = false;
		Bed bed = null;
		Operation oper = null;
		try {
			if (!SystemBootstrap.settings.isMv()) {
				return getErrorXml("Interface MV ausente");
			} else if (!"true".equals(Config.get("mv.enabled"))) {
				return getErrorXml("Integração MV desabilitada");
			}
			
			IntegrationTypes type = IntegrationTypes.valueOf(Config.get("mv.type"));
			
			xml = Tools.formatXml(xml);			
			XMLTag doc = XMLDoc.from(xml);
			if (doc.hasTag("//Mensagem/ListaLeitos")) {
				doc.forEach("//Mensagem/ListaLeitos/Leito", new CallBack() {					
					@Override
					public void execute(XMLTag tag) {
						try {
							String leito = getText(tag, "codigo", false);
							Bed bed = InterfacesDaemon.getInstance().getBedByMvId(leito);
							if (bed == null) return;							
							MvStatusTypes ocupacao = MvStatusTypes.valueOf(getText(tag, "ocupacao"));
							MvCleaningTypes processo = null;
							String p = getText(tag, "processo", true);
							if (p != null && !p.isEmpty()) processo = MvCleaningTypes.valueOf(p);
							String nome = getText(tag, "nome", true);
							Date nascimento = getDate(tag, "dataNascimento", 
									type == IntegrationTypes.MV ? "dd/MM/yyyy" : "yyyy-MM-dd HH:mm:ss.S");
							String atendimento = getText(tag, "codigoAtendimento", true);
							MvIntegration integration = new MvIntegration();
							integration.setPatientBirthDate(nascimento);
							integration.setMvId(atendimento);
							integration.setPatientName(nome);
							integration.setStatus(ocupacao);
							integration.setCleaningStatus(processo);
							EventsDaemon.getInstance().eventIntegrationUpdate(integration, bed, tag.hasTag("codigoAtendimento"));
						} catch (Exception e) {
							LOG.error("UpdateBeds: {}", tag);
							LOG.error("UpdateBeds", e);
						}
					}
				});
			} else {
				if (doc.hasTag("//Cabecalho/dataHora")) {
					int deltaMax = Integer.parseInt(Config.get("mv.maxDeltaSecs"));
					if (deltaMax != 0) {
						long timestamp = getDate(doc, "//Cabecalho/dataHora", 
								type == IntegrationTypes.MV ? "dd/MM/yyyy" : "yyyy-MM-dd HH:mm:ss.S").getTime();
						long delta = (System.currentTimeMillis() - timestamp) / 1000;
						if (Math.abs(delta) > deltaMax) {
							return getErrorXml("Data/hora da mensagem de intregração excede o limite de " + deltaMax + "s em " + delta + "s");
						}
					}
				}
				saveToHistory = true;
				
				String leitoAnterior = null;
				if (doc.hasTag("//Mensagem/Atendimento/leitoAnterior")) {
					leitoAnterior = getText(doc, "//Mensagem/Atendimento/leitoAnterior", true);
				}
				String leito = getText(doc, "//Mensagem/Atendimento/leito", false);			
				
				String atendimento = getText(doc, "//Mensagem/Atendimento/codigoAtendimento");
				String nome = getText(doc, "//Mensagem/Atendimento/paciente/nome");
				Date nascimento = getDate(doc, "//Mensagem/Atendimento/paciente/dataNascimento", 
						type == IntegrationTypes.MV ? "dd/MM/yyyy" : "yyyy-MM-dd HH:mm:ss.S");
				
				MvStatusTypes status = MvStatusTypes.valueOf(getText(doc, "//Mensagem/Atendimento/statusLeito"));
				
				oper = null;
				if (type == IntegrationTypes.UNIDAC) {
					String servico = getText(doc, "//Mensagem/Cabecalho/servico");
					for (Operation o : Operation.values()) {
						if (servico.equals(o.oper)) {							
							oper = o;
							break;
						} else if (servico.equals(removeAccent(o))) {
							LOG.trace("[{}] diacritical substituiton match", servico);
							oper = o;
							break;
						} else if (null != (oper = Operation.fromString(servico))) {
							LOG.trace("[{}] loose match", servico);
							break;
						}
					}
				} else {
					boolean altaHospitalar = getText(doc, "//Mensagem/Atendimento/alta").equals("S");
					boolean altaMedica = !getText(doc, "//Mensagem/Atendimento/dataAltaMedica").isEmpty();
					if (leitoAnterior != null) {
						oper = Operation.TX;
					} else if (altaHospitalar) {
						oper = Operation.AH;
					} else if (altaMedica) {
						oper = Operation.AM;
					}
				}
				if (oper == null) throw new MetaException("Não foi possível detectar o tipo de operação");
				
				int unidade = Integer.parseInt(doc.getText("//Mensagem/Atendimento/internacao/unidade"));
							
				boolean integrate = true;				
				bed = InterfacesDaemon.getInstance().getBedByMvId(leito);

				if (oper == Operation.TX) {
					Bed lastBed = InterfacesDaemon.getInstance().getBedByMvId(leitoAnterior);
					if (bed == null && lastBed == null) {
						throw new MetaException(String.format("Leito %d e leito anterior %d não configurados para integração", leito, leitoAnterior));
					} else if (bed == null) {
						// criar evento de transferência no leito anterior apenas 
						LOG.warn("TX: leito {} não foi configurado para integração", leito);
						bed = lastBed;
					} else if (lastBed == null) {
						// marcar internação apenas
						LOG.warn("TX: leito anterior {} não foi configurado para integração", leitoAnterior);
						leitoAnterior = null;
					}
				} else if (bed == null) {
					if ("true".equals(Config.get("mv.autoEmptyOnError")) && oper == Operation.AH && status == MvStatusTypes.L) {
						batchUpdate(type, unidade, leito, null);
						integrate = false;
					} else {
						throw new MetaException(String.format("Leito %d não foi configurado para integração", leito));
					}
				} else {
					// criar evento de transferência no leito anterior
					// marcar internação no leito atual
				}
				
				if (integrate) {
					MvIntegration integration = new MvIntegration();
					integration.setBuilding(unidade);
					integration.setCleaningStatus(status == MvStatusTypes.L ? MvCleaningTypes.PH : null);
					integration.setMvId(atendimento);
					integration.setOperation(oper);
					integration.setPatientBirthDate(nascimento);
					integration.setPatientName(nome);
					integration.setStatus(status);
					integration.setLastBed(leitoAnterior);
					
					EventsDaemon.getInstance().eventIntegration(integration, bed);					
				}
				
//				bed = InterfacesDaemon.getInstance().getBedByMvId(leitoAnterior != null ? leitoAnterior : leito);
//				if (bed == null) {
//					if ("true".equals(Config.get("mv.autoEmptyOnError")) && oper == Operation.AH && status == MvStatusTypes.L) {
//						forceEmpty(type, unidade, leito);
//					} else {
//						throw new MetaException(String.format("Leito %d não foi configurado para integração", leitoAnterior != null ? leitoAnterior : leito));
//					}
//				} else {
//					MvIntegration integration = new MvIntegration();
//					integration.setBuilding(unidade);
//					integration.setCleaningStatus(status == MvStatusTypes.L ? MvCleaningTypes.PH : null);
//					integration.setMvId(atendimento);
//					integration.setOperation(oper);
//					integration.setPatientBirthDate(nascimento);
//					integration.setPatientName(nome);
//					integration.setStatus(status);
//					integration.setLastBed(leitoAnterior);
//					
//					EventsDaemon.getInstance().eventIntegration(integration, bed);
//				}
			}
		
			doc = XMLDoc.newDocument(true).addRoot("Mensagem");
			doc.
			addTag("successo").
			addTag("descricao").addText("OPERAÇÃO REALIZADA COM SUCESSO").gotoParent().
			addTag("codigo").
			gotoRoot();
			 
			String output = Tools.formatXml(doc.toDocument(), "ISO-8859-1");
			
			if (saveToHistory) {
				saveToHistory(rx, xml, output);
				LOG.debug("rcvd: {}", xml);
				LOG.debug("sent: {}", output);
			} else {
				LOG.trace("rcvd: {}", xml);
				LOG.trace("sent: {}", output);
			}
			return output;
		} catch (Exception e) {
			if (e instanceof MetaException) {
				LOG.error("processar: {}", e.getMessage());
			} else {
				LOG.error("processar", e);
			}
			String output = getErrorXml(e.getMessage());
			LOG.error("rcvd: {}", xml);
			LOG.error("sent: {}", output);
			if (saveToHistory) { saveToHistory(rx, xml, output); }
			if (bed == null) EventsDaemon.getInstance().alarmMv(oper == null ? "Integração" : oper.oper, null, e.getMessage());
			
			return output;
		}
	}

	public static void batchUpdate(IntegrationTypes integration, Integer unidade, String leito, MvCleaningTypes upTo) {		
		LOG.info("forceEmpty: [{}]", leito);
		List<IntegrationCommandTypes> cmds =
				integration == IntegrationTypes.UNIDAC ? 
				Arrays.asList(IntegrationCommandTypes.L0, IntegrationCommandTypes.L1, IntegrationCommandTypes.P0, IntegrationCommandTypes.P1) :
				Arrays.asList(IntegrationCommandTypes.EH, IntegrationCommandTypes.PL, IntegrationCommandTypes.V);
		Map<String, String> map = new LinkedHashMap<String, String>();
		try {
			for (IntegrationCommandTypes cmd : cmds) {
				String[] tags = {"unidade", "unidadeDePara", "descUnidade", "leito", "leitoDePara", "descLeito", "descLeitoResumido", "statusLeito", "statusLeitoDePara", "ramal"};
				for (String t : tags) {
					switch (t) {
					case "unidade":						
						map.put(t, unidade == null ? "0" : unidade + "");
						break;
					case "leito":
						map.put(t, leito + "");
						break;
					case "statusLeito":					
						map.put(t, cmd.code);
						break;
					case "statusLeitoDePara":					
						map.put(t, cmd.status);
						break;
					case "ramal":
						map.put(t, "0000");
						break;
					default:
						map.put(t, "");
					}				
				}
				String result = sendIntegrationData(map);
				XMLTag doc = XMLDoc.from(result);
				if (!doc.hasTag("//Mensagem/sucesso")) {
					LOG.error(doc.toString());
					break;
				}
				
				boolean stop = false;
				if (upTo != null) {
					switch (upTo) {
					case EH:
						stop = integration == IntegrationTypes.UNIDAC ? (cmd == IntegrationCommandTypes.L0) : (cmd == IntegrationCommandTypes.EH);
						break;
					case PL:
						stop = integration == IntegrationTypes.UNIDAC ? (cmd == IntegrationCommandTypes.P0) : (cmd == IntegrationCommandTypes.PL);
						break;
					default:
						break;					
					}
				}				
				if (stop) break;
			}
		} catch (Exception e) {
			LOG.error("batchUpdate", e);
		}
	}

	private String removeAccent(Operation o) {
		String oper = Normalizer.normalize(o.oper, Normalizer.Form.NFD);
		oper = oper.replaceAll("\\p{InCombiningDiacriticalMarks}+", "?");
		oper = oper.replaceAll("[a-z]\\?", "?");
		return oper;
	}
	
	private static String getErrorXml(String message) {
		if ("true".equals(Config.get("mv.ignoreErrors"))) {
			XMLTag doc = XMLDoc.newDocument(true).addRoot("Mensagem");
			doc.
			addTag("successo").
			addTag("descricao").addText("OPERAÇÃO REALIZADA COM SUCESSO").gotoParent().
			addTag("codigo").
			gotoRoot();
			return Tools.formatXml(doc.toDocument(), "ISO-8859-1");
		} else {
			XMLTag doc = XMLDoc.newDocument(true).addRoot("Mensagem");
			doc.
			addTag("motivoErro").
			addTag("descricao").addText(message);
			return Tools.formatXml(doc.toDocument(), "ISO-8859-1");
		}
	}
	
	private Date getDate(XMLTag doc, String tag, String format) throws ParseException, MetaException {
		SimpleDateFormat sdf = new SimpleDateFormat(format);
		String date = getText(doc, tag, true);
		if (date == null || date.isEmpty()) return null;
		return sdf.parse(date);
	}
	
	private String getText(XMLTag doc, String tag) throws MetaException { 
		return getText(doc, tag, false); 
	}
	
	private String getText(XMLTag doc, String tag, boolean allowNull) throws MetaException {
		if (doc.hasTag(tag)) {
			String text = doc.getText(tag);
			if (!allowNull && (text == null || text.isEmpty())) throw new MetaException(tag + " não pode ser nulo");
			return text;
		} else if (!allowNull) {
			throw new MetaException(tag + " inexistente");
		} else {
			return null;
		}
	}
		
	@SuppressWarnings("unused")
	private Integer getTextAsInteger(XMLTag doc, String tag, boolean allowNull) throws MetaException {
		String text = getText(doc, tag, allowNull);
		if (text == null || text.isEmpty()) return null;
		try {
			return Integer.parseInt(text);
		} catch (NumberFormatException e) {
			throw new MetaException(String.format("%s não é um valor válido para %s", text, tag));
		}
	}
	
	public synchronized static void saveToHistory(List<MvExchange> list, String rcvd, String sent) {
		list.add(new MvExchange(sent, rcvd));
		if (list.size() > MAX_HISTORY) {
			list.remove(0);
		}
	}
	
	public synchronized static MvMonitor getMvMonitor() {
		MvMonitor m = new MvMonitor();
		m.rx = rx;
		m.tx = tx;
		return m;
	}
	
	public static int msgId = 0;
	public static String sendIntegrationData(Map<String, String> map) throws MetaException {
		if (!"true".equals(Config.get("mv.enabled"))) return getErrorXml("Integração MV desabilitada");
		
		if (map.get("leito") == null) { throw new MetaException("MV ID cannot be null"); }
		if (map.get("unidade") == null) { map.put("unidade", "1"); }
		if (++msgId > Integer.MAX_VALUE) msgId = 1;
		String response = null;
		try {
			SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
			XMLTag doc = XMLDoc.newDocument(true).addRoot("Mensagem");
			doc.addTag("Cabecalho")
			.addTag("mensagemID").addText(msgId + "")
			.addTag("versaoXML").addText(Config.get("mv.versaoXML"))
			.addTag("identificacaoCliente").addText(Config.get("mv.identificacaoCliente"))
			.addTag("servico").addText(Config.get("mv.servico"))
			.addTag("dataHora").addText(sdf.format(new Date()))
			.addTag("empresaOrigem").addText(Config.get("mv.empresaOrigem"))
			.addTag("sistemaOrigem").addText(Config.get("mv.sistemaOrigem"))
			.addTag("empresaDestino").addText(Config.get("mv.empresaDestino"))
			.addTag("sistemaDestino").addText(Config.get("mv.sistemaDestino"))
			.addTag("usuario").addText(Config.get("mv.usuario"))
			.addTag("senha").addText(Config.get("mv.senha"))
			.gotoParent()
			.addTag("atualizaLeito");
			for (String k : map.keySet()) {
				doc.addTag(k).addText(map.get(k));
			}
			String output = Tools.formatXml(doc.toDocument(), "ISO-8859-1");
			
			if (IntegrationTypes.UNIDAC.name().equals(Config.get("mv.type"))) {
				Multitone m = new Multitone();
				UnidacMultitone port = m.getUnidacMultitonePort();
				Tools.configureRequestContext((BindingProvider) port, Config.get("mv.ws"));
				LOG.trace("Sending: " + output);
				response = port.importacao(output);
			} else {
				WebservicePadraoLocator locator = new WebservicePadraoLocator();
				locator.setEndpointAddress("WebservicePadrao", Config.get("mv.ws"));
				Webservice ws = locator.getWebservicePadrao();
				response = ws.processar(output);				
			}
			LOG.debug("sent: {}", output);
			response = Tools.formatXml(response);
			LOG.debug("rcvd: {}", response);
			saveToHistory(SoulReceiverImpl.tx, response, output);
			return response;
		} catch (Exception e) {
			LOG.error("rcvd: {}", response);
			LOG.error("sendMvData", e);
			throw new MetaException(e == null ? "Could not send integration data" : e.getMessage());
		}		
	}	
}

	