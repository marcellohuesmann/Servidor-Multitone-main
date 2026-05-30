package com.sh.multitone.client.centrak;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.extjs.gxt.ui.client.Style.ButtonScale;
import com.extjs.gxt.ui.client.Style.SortDir;
import com.extjs.gxt.ui.client.event.BaseEvent;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.FieldEvent;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.MessageBoxEvent;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.store.Store;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.Info;
import com.extjs.gxt.ui.client.widget.Label;
import com.extjs.gxt.ui.client.widget.LayoutContainer;
import com.extjs.gxt.ui.client.widget.MessageBox;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.button.ToggleButton;
import com.extjs.gxt.ui.client.widget.form.ComboBox;
import com.extjs.gxt.ui.client.widget.form.TextField;
import com.extjs.gxt.ui.client.widget.layout.BoxLayout.BoxLayoutPack;
import com.extjs.gxt.ui.client.widget.layout.CenterLayout;
import com.extjs.gxt.ui.client.widget.layout.HBoxLayout;
import com.extjs.gxt.ui.client.widget.layout.HBoxLayoutData;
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
import com.sh.multitone.client.centrak.CentrakSimplePanel.CheckoutReasons;
import com.sh.multitone.shared.CentrakMonitor.MonitorTypes;
import com.sh.multitone.shared.KeyValueModel;
import com.sh.multitone.shared.Preferences;

public class CentrakSimplePanel2 extends ContentPanel {

	private class ExitSelectionDialog extends Dialog {
		private CheckoutReasons selection;
		private ExitSelectionDialog() {
			setHeadingHtml("Selecione o destino");
			setButtons("");
			setClosable(false);
			setModal(true);
			setWidth(250);
			setHeight(250);
			VBoxLayout layout = new VBoxLayout();
			layout.setVBoxLayoutAlign(VBoxLayoutAlign.STRETCH);
			layout.setPack(BoxLayoutPack.CENTER);
			setLayout(layout);
			SelectionListener<ButtonEvent> selectionListener = new SelectionListener<ButtonEvent>() {

				@Override
				public void componentSelected(ButtonEvent ce) {
					Button b = (Button) ce.getSource();
					selection = b.getData("cr");
					hide();
				}
			};
			VBoxLayoutData ld = new VBoxLayoutData(5, 2, 5, 2);
			for (CheckoutReasons cr : CheckoutReasons.values()) {
				Button b = new Button(cr.desc);
				b.setData("cr", cr);
				b.setScale(ButtonScale.LARGE);
				b.addSelectionListener(selectionListener);
				add(b, ld);
			}
		}
		public CheckoutReasons getSelection() { return selection; }
	}
	
	public interface Images extends ClientBundle {
		@Source("images/tag-location.png")
		ImageResource tagLocation();
	}
	
	private static Images IMAGES = (Images) GWT.create(Images.class);
	private static final int MSG_TIMEOUT = 3000;
	private static final String PROP_KEY = "CENTRAK_GUI";
	private static final String PROP_VALUE_ENTER = "TOTEM_SURGERY_LOCATION";
	private static final String PROP_VALUE_EXIT = "TOTEM_SURGERY_LOCATION_EXIT";
	
	private int monitorEnter;
	private int monitorExit;
	private TextField<String> tagField;
	private Label resultLabel;
	private ToggleButton enterButton;
	private ToggleButton exitButton;
	private CheckoutReasons checkoutReason;
	
	public CentrakSimplePanel2(final boolean tagEnabled) {
		VBoxLayout layout = new VBoxLayout();
		layout.setVBoxLayoutAlign(VBoxLayoutAlign.STRETCH);
		layout.setPack(BoxLayoutPack.CENTER);
		final LayoutContainer lc = new LayoutContainer(layout);
		lc.setStyleName("centrak-totem");
		lc.setSize(300, 500);
		Label title = new Label();
		title.addStyleName("title");
		Image icon = new Image();
		icon.setResource(IMAGES.tagLocation());
		lc.add(title);
		lc.add(icon);

		final ListStore<KeyValueModel> monitorStore = new ListStore<KeyValueModel>(); 

		try { monitorEnter = Integer.parseInt(Multitone.user.getPreferences().getProperty(PROP_KEY, PROP_VALUE_ENTER)); } catch (Exception e) { }
		try { monitorExit = Integer.parseInt(Multitone.user.getPreferences().getProperty(PROP_KEY, PROP_VALUE_EXIT)); } catch (Exception e) { }
		TokenInfo ti = new TokenInfo(History.getToken());
		if (ti.getArgs().containsKey("setup") || monitorEnter == 0 || monitorExit == 0) {
			title.setHtml("CONFIGURAÇÃO DE LOCALIDADE");
			final ComboBox<KeyValueModel> enterCombo = Tools.createComboBox("Entrada", null, false, monitorStore);
			enterCombo.setEmptyText("Selecione a localidade de entrada");
			final ComboBox<KeyValueModel> exitCombo = Tools.createComboBox("Saída", null, false, monitorStore);
			exitCombo.setEmptyText("Selecione a localidade de saída");
			
			Button save = new Button();
			save.setHtml("Salvar");
			save.addSelectionListener(new SelectionListener<ButtonEvent>() {				
				@Override
				public void componentSelected(ButtonEvent ce) {
					if (enterCombo.getValue() == null || exitCombo.getValue() == null) {
						MessageBox.info("Dados obrigatórios", "Localidade de entrada e saída devem ser especificadas", null);
						return;
					}
					Preferences preferences = Multitone.user.getPreferences();
					preferences.setProperty(PROP_KEY, PROP_VALUE_ENTER, enterCombo.getValue().getKey() + "");
					preferences.setProperty(PROP_KEY, PROP_VALUE_EXIT, exitCombo.getValue().getKey() + "");
					Multitone.svc.updatePreferences(Multitone.user.getPreferences(), new AsyncCallback<Void>() {							
						@Override
						public void onSuccess(Void result) {
							Info.display("Propriedades do usuário", "Localidades salvas com sucesso");
							History.replaceItem(Multitone.TAG_LOCATION_PANEL);
							Window.Location.reload();
						}
						
						@Override
						public void onFailure(Throwable caught) {
							Tools.handleException("Falha ao salvar localidades", caught);
						}
					});
				}
			});
			
			VBoxLayoutData ld = new VBoxLayoutData(10, 0, 10, 0);
			lc.add(enterCombo, ld);
			lc.add(exitCombo, ld);
			lc.add(save);
			
			 
		} else {
			title.setHtml("ATUALIZAÇÃO DE LOCALIDADE");
			
			HBoxLayout hboxLayout = new HBoxLayout();
			hboxLayout.setPack(BoxLayoutPack.CENTER);

			final LayoutContainer lc2 = new LayoutContainer(hboxLayout);
			
			enterButton = new ToggleButton();
			enterButton.setScale(ButtonScale.LARGE);
			exitButton = new ToggleButton();
			exitButton.setScale(ButtonScale.LARGE);
			enterButton.setEnabled(false);
			exitButton.setEnabled(false);
			SelectionListener<ButtonEvent> selectionListener = new SelectionListener<ButtonEvent>() {
				@Override
				public void componentSelected(ButtonEvent ce) {					
					if (ce.getSource().equals(enterButton)) {
						if (enterButton.isPressed() && exitButton.isPressed()) exitButton.toggle();						
					} else {
						if (exitButton.isPressed() && enterButton.isPressed()) enterButton.toggle();
					} 
					if (enterButton.isPressed() || exitButton.isPressed()) {
						enableForm(true);
						tagField.focus();
					} else {
						clearForm();
						enableForm(false);
					}
					if (exitButton.isPressed()) {
						final ExitSelectionDialog d = new ExitSelectionDialog();
						d.addListener(Events.Hide, new Listener<BaseEvent>() {
							@Override
							public void handleEvent(BaseEvent be) {
								checkoutReason = d.getSelection();
								exitButton.setHtml("Saída de paciente:<br><b>" + checkoutReason.desc + "</b>");
								tagField.focus();
							}
						});
						d.show();
					}
					
				}
			};
			enterButton.addSelectionListener(selectionListener);
			exitButton.addSelectionListener(selectionListener);
			exitButton.addListener(Events.Toggle, new Listener<BaseEvent>() {
				@Override
				public void handleEvent(BaseEvent be) {
					if (!exitButton.isPressed()) {
						exitButton.setHtml("Saída de paciente");
					}
				}
			});
			HBoxLayoutData hld = new HBoxLayoutData(0, 5, 0, 5);
			lc2.add(enterButton, hld);
			lc2.add(exitButton, hld);

			monitorStore.addListener(Store.DataChanged, new Listener<BaseEvent>() {
				@Override
				public void handleEvent(BaseEvent be) {
					KeyValueModel enterMonitor = monitorStore.findModel("id", monitorEnter);
					KeyValueModel exitMonitor = monitorStore.findModel("id", monitorExit);
					if (enterMonitor == null || exitMonitor == null) {
						MessageBox.info("Inconsistência na configuração", "Por favor reconfigure as localidades", new Listener<MessageBoxEvent>() {							
							@Override
							public void handleEvent(MessageBoxEvent be) {
								History.replaceItem(Multitone.TAG_LOCATION_PANEL + "?setup=true");
								Window.Location.reload();
							}
						});
						return;
					}					
					enterButton.setHtml("Entrada de paciente:<br><b>" + enterMonitor.getValue() + "</b>");
//					exitButton.setHtml("Saída de paciente:<br><b>" + exitMonitor.getValue() + "</b>");
					exitButton.setHtml("Saída de paciente");
					enterButton.setEnabled(true);
					exitButton.setEnabled(true);
					lc2.layout(true);
					lc.layout(true);
				}
			});
			
			tagField = Tools.createTextField(null, "Tag", true, false);
			tagField.addStyleName("bigger");
			tagField.setEmptyText(tagEnabled ? "TAG" : "ATENDIMENTO");
			tagField.getMessages().setRegexText("Formato de tag inválido");
			if (tagEnabled) {
				tagField.setRegex("^[A-Za-z](\\d+)$|^\\d+[A-Za-z](\\d+)$");
			}
			resultLabel = new Label("&nbsp;");
			
			VBoxLayoutData ld = new VBoxLayoutData(10, 0, 10, 0);
			lc.add(lc2);		
			lc.add(tagField, ld);		 
			lc.add(resultLabel, ld);
									
			Listener<FieldEvent> listener = new Listener<FieldEvent>() {
				@Override
				public void handleEvent(FieldEvent be) {
					if (be.getKeyCode() != KeyCodes.KEY_ENTER) return;

					final int tag;
					if (tagEnabled) {
						RegExp pattern = RegExp.compile(tagField.getRegex());
						MatchResult matcher = pattern.exec(tagField.getValue());
						if (matcher == null) return;
						String value = null;
						for (int i = 1; i <= matcher.getGroupCount(); i++) {
							value = matcher.getGroup(i);
							if (value != null) break;
						}
						if (value == null) return; // should never happen
						tag = Integer.parseInt(value);
					} else {
						if (tagField.getValue() == null) return;
						try {
							tag = Integer.parseInt(tagField.getValue());
						} catch (Exception e) {
							return;
						}
					}
					
					if (enterButton.isPressed()) {
						final KeyValueModel selected = monitorStore.findModel("id", monitorEnter);
						int monitor = selected.get("monitor");
						Multitone.svc.updateSurgeryLocation(tag, monitor, new AsyncCallback<Integer>() {
							@Override
							public void onFailure(Throwable caught) {
								if (caught.getMessage().startsWith("E:")) {
									showResult(caught.getMessage().substring(2), false);
								} else {
									Tools.handleException("Falha ao alterar localidade deste aviso", caught);
								}
							}

							@Override
							public void onSuccess(Integer result) {
								KeyValueModel kvm = monitorStore.findModel("monitor", result);
								if (kvm == null) {
									showResult("Nova localidade: " + selected.getValue(), true);
								} else {
									showResult("Localidade anterior: " + kvm.getValue() + "<br>" +
												"Nova localidade: " + selected.getValue(), true);
								}
							}
						});						
					} else {
						Multitone.svc.checkoutTag(tag, checkoutReason.code, new AsyncCallback<String>() {
							@Override
							public void onFailure(Throwable caught) {
								Tools.handleException("Falha ao desassociar atendimento", caught);
							}
	
							@Override
							public void onSuccess(String result) {
								if (result == null) {
									showResult("ATENDIMENTO SEM ASSOCIAÇÃO", false);
								} else {
									showResult("ATENDIMENTO DESASSOCIADO COM SUCESSO", true);
								}
							}
						});
//						final KeyValueModel selected = monitorStore.findModel("id", monitorExit);
//						int monitor = selected.get("monitor");
//						Multitone.svc.updateSurgeryLocation(tag, monitor, new AsyncCallback<Integer>() {
//							@Override
//							public void onFailure(Throwable caught) {
//								if (caught.getMessage().startsWith("E:")) {
//									showResult(caught.getMessage().substring(2), false);
//								} else {
//									Tools.handleException("Falha ao alterar localidade deste aviso", caught);
//								}
//							}
//
//							@Override
//							public void onSuccess(Integer result) {
//								Multitone.svc.checkoutTag(tag, checkoutReason.code, new AsyncCallback<String>() {
//									@Override
//									public void onFailure(Throwable caught) {
//										Tools.handleException("Falha ao desassociar atendimento", caught);
//									}
//
//									@Override
//									public void onSuccess(String result) {
//										if (result == null) {
//											showResult("ATENDIMENTO SEM ASSOCIAÇÃO", false);
//										} else {
//											showResult("ATENDIMENTO DESASSOCIADO COM SUCESSO", true);
//										}
//									}
//								});
//							}
//						});				
					}
				}
			};
			
			tagField.addListener(Events.KeyUp, listener);
			enableForm(false);
		}
				
		Multitone.svc.getTagAssociationMonitors(Arrays.asList(MonitorTypes.MONITOR.id, MonitorTypes.VIRTUAL_WALL.id), new AsyncCallback<List<KeyValueModel>>() {			
			@Override
			public void onSuccess(List<KeyValueModel> result) {
				Map<String, KeyValueModel> filter = new LinkedHashMap<String, KeyValueModel>();
				for (KeyValueModel kvm : result) filter.put(kvm.getValue(), kvm);
				List<KeyValueModel> list = new ArrayList<KeyValueModel>();
				list.addAll(filter.values());
				monitorStore.add(list);
				monitorStore.sort("value", SortDir.ASC);				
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
					if (exitButton.isPressed()) exitButton.toggle();
					if (enterButton.isPressed()) enterButton.toggle();
				}
			};
			timer.schedule(MSG_TIMEOUT);
		} else {
			tagField.setValue(null);
			tagField.focus();
		}
	}

	private void clearForm() {
		tagField.setValue(null);
		tagField.setEnabled(true);
		resultLabel.setHtml("&nbsp;");
		tagField.focus();
	}
	
	private void enableForm(boolean enabled) {
		tagField.setEnabled(enabled);
	}
}
