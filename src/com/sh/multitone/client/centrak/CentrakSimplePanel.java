package com.sh.multitone.client.centrak;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.extjs.gxt.ui.client.Style.ButtonScale;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.FieldEvent;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.SelectionChangedEvent;
import com.extjs.gxt.ui.client.event.SelectionChangedListener;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.Info;
import com.extjs.gxt.ui.client.widget.Label;
import com.extjs.gxt.ui.client.widget.LayoutContainer;
import com.extjs.gxt.ui.client.widget.MessageBox;
import com.extjs.gxt.ui.client.widget.button.ToggleButton;
import com.extjs.gxt.ui.client.widget.form.ComboBox;
import com.extjs.gxt.ui.client.widget.form.NumberField;
import com.extjs.gxt.ui.client.widget.form.TextField;
import com.extjs.gxt.ui.client.widget.layout.BoxLayout.BoxLayoutPack;
import com.extjs.gxt.ui.client.widget.layout.CenterLayout;
import com.extjs.gxt.ui.client.widget.layout.VBoxLayout;
import com.extjs.gxt.ui.client.widget.layout.VBoxLayout.VBoxLayoutAlign;
import com.extjs.gxt.ui.client.widget.layout.VBoxLayoutData;
import com.google.gwt.core.client.GWT;
import com.google.gwt.event.dom.client.KeyCodes;
import com.google.gwt.regexp.shared.MatchResult;
import com.google.gwt.regexp.shared.RegExp;
import com.google.gwt.resources.client.ClientBundle;
import com.google.gwt.resources.client.ImageResource;
import com.google.gwt.user.client.History;
import com.google.gwt.user.client.Timer;
import com.google.gwt.user.client.Window;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.google.gwt.user.client.ui.Image;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.TokenInfo;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.CentrakMonitor.MonitorTypes;
import com.sh.multitone.shared.KeyValueModel;
import com.sh.multitone.shared.StaffMember;
import com.sh.multitone.shared.Surgery;

public class CentrakSimplePanel extends ContentPanel {

	public interface Images extends ClientBundle {
		@Source("images/tag-checkout.png")
		ImageResource tagCheckout();
		@Source("images/tag-patient.png")
		ImageResource tagPatient();
		@Source("images/tag-staff.png")
		ImageResource tagStaff();
	}
	
	public enum TagAssociationPanelTypes { SURGERY, STAFF, CHECKOUT }; 

	private static Images IMAGES = (Images) GWT.create(Images.class);
	private static final int MSG_TIMEOUT = 3000;
	private static final String PROP_KEY = "CENTRAK_GUI";
	private static final String PROP_VALUE_PREFIX = "TOTEM_";
	public enum CheckoutReasons {
		Exit("Saída/Alta unidade", "U"),
		ICU("UTI", "T"), 
		Discharge("Alta", "A"),
		Decease("Óbito", "O");
		final String desc;
		final String code;
		CheckoutReasons(String desc, String code) { this.desc = desc; this.code = code; }
	}
	private TagAssociationPanelTypes type;
	private int monitor;
	private Label title;
	private Image icon;
	private ComboBox<KeyValueModel> readerCombo; 
	private NumberField searchField;
	private Label associationLabel;
	private TextField<String> tagField;
	private Label resultLabel;
	private Surgery surgery;
	private StaffMember agent;
	private boolean tagEnabled;
	private List<ToggleButton> reasons = new ArrayList<ToggleButton>();

	public CentrakSimplePanel(final TagAssociationPanelTypes type, final boolean tagEnabled) {
		this.type = type;
		this.tagEnabled = tagEnabled;
		
		VBoxLayout layout = new VBoxLayout();
		layout.setVBoxLayoutAlign(VBoxLayoutAlign.STRETCH);
		layout.setPack(BoxLayoutPack.CENTER);
		final LayoutContainer lc = new LayoutContainer(layout);
		lc.setStyleName("centrak-totem");
		lc.setSize(300, 600);
		
		final ListStore<KeyValueModel> monitorStore = new ListStore<KeyValueModel>(); 
		title = new Label();
		title.addStyleName("title");
		icon = new Image();
		readerCombo = Tools.createComboBox("Leitor", null, false, monitorStore);
		readerCombo.setEmptyText("SELECIONE O LEITOR");
		searchField = Tools.createNumericField(null, null, true, 1, Integer.MAX_VALUE);
		searchField.addStyleName("bigger");
		associationLabel = new Label("&nbsp;");
		tagField = Tools.createTextField(null, "Tag", true, false);
		tagField.addStyleName("bigger");
		tagField.setEmptyText("TAG");
		tagField.getMessages().setRegexText("Formato de tag inválido");
		tagField.setRegex("^[A-Za-z](\\d+)$|^\\d+[A-Za-z](\\d+)$");
		resultLabel = new Label("&nbsp;");
		
		VBoxLayoutData ld = new VBoxLayoutData(10, 0, 10, 0);
		lc.add(title);
		lc.add(icon);
		lc.add(readerCombo, ld);		
		lc.add(searchField, ld);
		lc.add(associationLabel, ld);
		lc.add(tagField, ld);		 
		lc.add(resultLabel, ld);
				
		switch (type) {
		case CHECKOUT:
			icon.setResource(IMAGES.tagCheckout());
			title.setHtml("BAIXA DE TAGS");
			if (tagEnabled) {
				lc.remove(searchField);
				tagField.focus();
			} else {
				lc.remove(tagField);
				searchField.setEmptyText("ATENDIMENTO");
				searchField.focus();
			}
			SelectionListener<ButtonEvent> selectionListener = new SelectionListener<ButtonEvent>() {
				@Override
				public void componentSelected(ButtonEvent ce) {
					ToggleButton tb = (ToggleButton) ce.getSource();
					if (tb.isPressed()) {
						for (ToggleButton b : reasons) {
							if (b == tb) continue;
							if (b.isPressed()) b.toggle();
						}
						enableForm(true);
						if (tagEnabled) {
							tagField.focus();
						} else {
							searchField.focus();						
						}
					} else {
						enableForm(false);
					}
				}
			};
			if (tagEnabled == false) {
				int index = 2;
				for (CheckoutReasons cr : CheckoutReasons.values()) {
					ToggleButton tb = new ToggleButton(cr.desc);
					tb.setData("cr", cr);
					tb.setScale(ButtonScale.MEDIUM);
					tb.addSelectionListener(selectionListener);
					lc.insert(tb, index++);
					reasons.add(tb);
				}		
				enableForm(false);
			}
			break;
		case STAFF:
			icon.setResource(IMAGES.tagStaff());
			title.setHtml("TAG DE AGENTE");
			searchField.setEmptyText("MATRÍCULA");
			searchField.focus();
			break;
		case SURGERY:
			icon.setResource(IMAGES.tagPatient());
			title.setHtml("TAG DE PACIENTE");
			searchField.setEmptyText("ATENDIMENTO");
			searchField.focus();
			if (!tagEnabled) {
				lc.remove(tagField);
			}
			break;
		default:
			break;	
		}
				
		Listener<FieldEvent> listener = new Listener<FieldEvent>() {
			@Override
			public void handleEvent(FieldEvent be) {
				if (be.getKeyCode() != KeyCodes.KEY_ENTER) return;
				if (be.getSource() == searchField) {
					if (type == TagAssociationPanelTypes.SURGERY) {
						Multitone.svc.getSurgeryByMvAttId(searchField.getValue().intValue(), new AsyncCallback<Surgery>() {
							@Override
							public void onFailure(Throwable caught) {
								Tools.handleException("Falha ao obter aviso", caught);
							}

							@Override
							public void onSuccess(Surgery result) {
								surgery = result;
								if (result == null) {
									showAssociation("AVISO NÃO ENCONTRADO", false);
								} else {
									showAssociation(result.getMvId() + " - " + result.getPatient(), true);
									if (tagEnabled) return;
									Multitone.svc.updateSurgeryTag(surgery, searchField.getValue().intValue(), monitor, false, new AsyncCallback<Integer>() {
										@Override
										public void onFailure(Throwable caught) {
											if (caught.getMessage().startsWith("E:")) {
												showResult(caught.getMessage().substring(2), false);
											} else {
												Tools.handleException("Falha ao associar atendimento ao aviso", caught);
											}
										}

										@Override
										public void onSuccess(Integer result) {
											showResult("ATENDIMENTO ASSOCIADO COM SUCESSO", true);
										}
									});									
								}
							}							
						});
					} else if (type == TagAssociationPanelTypes.STAFF) {
						String value = searchField.getRawValue();
						if (value.length() > 1) {
							String main = value.substring(0, value.length()-1);
							String dv = value.substring(value.length()-1);
							if (Tools.calculaDigitoMod11(main, 1, 9, true).equals(dv)) {
								searchField.setValue(Integer.parseInt(main));
							}
						}
						Multitone.svc.getStaffMemberByRegistration(searchField.getValue().intValue(), new AsyncCallback<StaffMember>() {
							@Override
							public void onFailure(Throwable caught) {
								Tools.handleException("Falha ao obter agente", caught);
							}

							@Override
							public void onSuccess(StaffMember result) {
								agent = result;
								if (result == null) {
									showAssociation("MATRÍCULA NÃO ENCONTRADA", false);
								} else {
									showAssociation(result.getStaff(), true);
								}
							}							
						});
					} else if (type == TagAssociationPanelTypes.CHECKOUT) {
						String code = null;
						if (tagEnabled == false) {
							CheckoutReasons cr = null;
							for (ToggleButton t : reasons) {
								if (t.isPressed()) {
									cr = t.getData("cr");
									break;
								}
							}
							if (cr == null) {
								MessageBox.info("Motivo do checkout", "Por favor informe um motivo para checkout", null);
								return;
							}
							code = cr.code;
						}
						
						Multitone.svc.checkoutTag(searchField.getValue().intValue(), code, new AsyncCallback<String>() {
							@Override
							public void onFailure(Throwable caught) {
								Tools.handleException("Falha ao desassociar atendimento", caught);
							}

							@Override
							public void onSuccess(String result) {
								if (result == null) {
									showAssociation("ATENDIMENTO SEM ASSOCIAÇÃO", false);
								} else {
									associationLabel.removeStyleName("success");
									associationLabel.removeStyleName("failed");
									associationLabel.addStyleName("success");
									associationLabel.setHtml(result);
									showResult("ATENDIMENTO DESASSOCIADO COM SUCESSO", true);
								}
							}
						});
					}
				} else if (be.getSource() == tagField) {
					RegExp pattern = RegExp.compile(tagField.getRegex());
					MatchResult matcher = pattern.exec(tagField.getValue());
					if (matcher == null) return;
					String value = null;
					for (int i = 1; i <= matcher.getGroupCount(); i++) {
						value = matcher.getGroup(i);
						if (value != null) break;
					}
					if (value == null) return; // should never happen
					final int tag = Integer.parseInt(value);
					
					switch (type) {
					case CHECKOUT:
						CheckoutReasons cr = null;
						for (ToggleButton t : reasons) {
							if (t.isPressed()) {
								cr = t.getData("cr");
								break;
							}
						}
						if (cr == null) {
							MessageBox.info("Motivo do checkout", "Por favor informe um motivo para checkout", null);
							return;
						}
						
						Multitone.svc.checkoutTag(tag, cr.code, new AsyncCallback<String>() {
							@Override
							public void onFailure(Throwable caught) {
								Tools.handleException("Falha ao desassociar tag", caught);
							}

							@Override
							public void onSuccess(String result) {
								if (result == null) {
									showAssociation("TAG SEM ASSOCIAÇÃO", false);
								} else {
									associationLabel.removeStyleName("success");
									associationLabel.removeStyleName("failed");
									associationLabel.addStyleName("success");
									associationLabel.setHtml(result);
									showResult("TAG DESASSOCIADA COM SUCESSO", true);
								}
							}
						});
						break;
					case STAFF:
						Multitone.svc.updateStaffMemberTag(agent, tag, monitor, false, new AsyncCallback<StaffMember>() {
							@Override
							public void onFailure(Throwable caught) {
								if (caught.getMessage().startsWith("E:")) {
									showResult(caught.getMessage().substring(2), false);
								} else {
									Tools.handleException("Falha ao associar tag ao aviso", caught);
								}
							}

							@Override
							public void onSuccess(StaffMember result) {
								showResult("TAG ASSOCIADA COM SUCESSO", true);
							}
						});
						break;
					case SURGERY:
						Multitone.svc.updateSurgeryTag(surgery, tag, monitor, false, new AsyncCallback<Integer>() {
							@Override
							public void onFailure(Throwable caught) {
								if (caught.getMessage().startsWith("E:")) {
									showResult(caught.getMessage().substring(2), false);
								} else {
									Tools.handleException("Falha ao associar tag ao aviso", caught);
								}
							}

							@Override
							public void onSuccess(Integer result) {
								showResult("TAG ASSOCIADA COM SUCESSO", true);
							}
						});
						break;
					default:
						break;
						
					}
				}
			}
		};
		
		tagField.addListener(Events.KeyUp, listener);
		searchField.addListener(Events.KeyUp, listener);
		
		final String propName = PROP_VALUE_PREFIX + type.name();
		Multitone.svc.getTagAssociationMonitors(type == TagAssociationPanelTypes.CHECKOUT ?
				Arrays.asList(MonitorTypes.DIM_CHECKOUT.id, MonitorTypes.READER_CHECKOUT.id) :
					Arrays.asList(MonitorTypes.DIM_CHECKIN.id, MonitorTypes.READER_CHECKIN.id), new AsyncCallback<List<KeyValueModel>>() {			
			@Override
			public void onSuccess(List<KeyValueModel> result) {
				monitorStore.add(result);
				
				Integer monitorId = null;
				try { monitorId = Integer.parseInt(Multitone.user.getPreferences().getProperty(PROP_KEY, propName)); } catch (Exception e) { }
				readerCombo.setValue(readerCombo.getStore().findModel("id", monitorId));
				if (readerCombo.getValue() == null) {
					enableForm(false);
//					if (Multitone.user.getUserRights() != UserRights.ADMIN) {
//						resultLabel.removeStyleName("success");
//						resultLabel.removeStyleName("failed");
//						resultLabel.addStyleName("failed");
//						resultLabel.setHtml("NENHUM LEITOR CONFIGURADO");
//					}
				} else {
					TokenInfo ti = new TokenInfo(History.getToken());
					if (!ti.getArgs().containsKey("setup")) {
						lc.remove(readerCombo);
						lc.layout(true);						
					}
					if (type != TagAssociationPanelTypes.CHECKOUT && tagEnabled) enableForm(true);
					clearForm();
					monitor = (int) readerCombo.getValue().get("monitor");					
				}
				readerCombo.addSelectionChangedListener(new SelectionChangedListener<KeyValueModel>() {					
					@Override
					public void selectionChanged(SelectionChangedEvent<KeyValueModel> se) {
						Multitone.user.getPreferences().setProperty(PROP_KEY, propName, readerCombo.getValue().getKey() + "");
						Multitone.svc.updatePreferences(Multitone.user.getPreferences(), new AsyncCallback<Void>() {							
							@Override
							public void onSuccess(Void result) {
								Info.display("Propriedades do usuário", "Leitor preferencial salvo com sucesso");
								Timer timer = new Timer() {									
									@Override
									public void run() {
										Window.Location.reload();
									}
								};
								timer.schedule(MSG_TIMEOUT);
							}
							
							@Override
							public void onFailure(Throwable caught) {
								Tools.handleException("Falha ao atualizar: " + PROP_KEY + "/" + propName, caught);
							}
						});
					}
				});
			}
			
			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Falha ao obter monitores Centrak", caught);
			}		
		});		
				
		setHeaderVisible(false);
		setLayout(new CenterLayout());
		setBodyBorder(false);
		setBorders(false);	
		add(lc);
	}
	
	private void showAssociation(String text, final boolean success) {
		associationLabel.removeStyleName("success");
		associationLabel.removeStyleName("failed");
		associationLabel.addStyleName(success ? "success" : "failed");
		associationLabel.setHtml(text);
		if (success) {
			if (tagEnabled) {
				tagField.setValue(null);
				tagField.setEnabled(true);
				tagField.focus();
			}
		} else {
			Timer timer = new Timer() {										
				@Override
				public void run() {
					clearForm();
				}
			};
			timer.schedule(MSG_TIMEOUT);
		}
	}
	
	private void showResult(String text, final boolean success) {
		resultLabel.removeStyleName("success");
		resultLabel.removeStyleName("failed");
		resultLabel.addStyleName(success ? "success" : "failed");
		resultLabel.setHtml(text);
		if (success) {
			Timer timer = new Timer() {										
				@Override
				public void run() {
					clearForm();
				}
			};
			timer.schedule(MSG_TIMEOUT);
		} else {
			if (tagEnabled) {
				tagField.setValue(null);
				tagField.focus();
			} else {
				searchField.setValue(null);
				searchField.focus();
			}
		}
	}

	private void clearForm() {
		tagField.setValue(null);
		tagField.setEnabled(type == TagAssociationPanelTypes.CHECKOUT);
		searchField.setValue(null);
		associationLabel.setHtml("&nbsp;");
		resultLabel.setHtml("&nbsp;");
		if (type == TagAssociationPanelTypes.CHECKOUT) {
			if (tagEnabled) {
				tagField.focus();
			} else {
				searchField.focus();
			}
		} else {
			searchField.focus();
		}
		agent = null;
		surgery = null;
	}
	
	private void enableForm(boolean enabled) {
		GWT.log("ENABLED: " + enabled);
		tagField.setEnabled(enabled);
		searchField.setEnabled(enabled);
	}
}
