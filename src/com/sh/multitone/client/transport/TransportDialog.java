package com.sh.multitone.client.transport;

import java.util.Date;

import com.extjs.gxt.ui.client.GXT;
import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.core.XTemplate;
import com.extjs.gxt.ui.client.data.BasePagingLoadConfig;
import com.extjs.gxt.ui.client.data.BasePagingLoader;
import com.extjs.gxt.ui.client.data.ListLoadResult;
import com.extjs.gxt.ui.client.data.LoadEvent;
import com.extjs.gxt.ui.client.data.Loader;
import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.data.PagingLoadConfig;
import com.extjs.gxt.ui.client.data.PagingLoadResult;
import com.extjs.gxt.ui.client.data.PagingLoader;
import com.extjs.gxt.ui.client.data.RpcProxy;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.SelectionChangedEvent;
import com.extjs.gxt.ui.client.event.SelectionChangedListener;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.store.Store;
import com.extjs.gxt.ui.client.store.StoreFilter;
import com.extjs.gxt.ui.client.widget.CheckBoxListView;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.MessageBox;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.form.ComboBox;
import com.extjs.gxt.ui.client.widget.form.ComboBox.TriggerAction;
import com.extjs.gxt.ui.client.widget.form.DateField;
import com.extjs.gxt.ui.client.widget.form.Field;
import com.extjs.gxt.ui.client.widget.form.FormPanel;
import com.extjs.gxt.ui.client.widget.form.Radio;
import com.extjs.gxt.ui.client.widget.form.RadioGroup;
import com.extjs.gxt.ui.client.widget.form.SimpleComboBox;
import com.extjs.gxt.ui.client.widget.form.SpinnerField;
import com.extjs.gxt.ui.client.widget.form.TextField;
import com.extjs.gxt.ui.client.widget.form.Validator;
import com.extjs.gxt.ui.client.widget.layout.FormData;
import com.extjs.gxt.ui.client.widget.toolbar.PagingToolBar;
import com.google.gwt.core.client.GWT;
import com.google.gwt.i18n.client.DateTimeFormat;
import com.google.gwt.user.client.Command;
import com.google.gwt.user.client.History;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.HandsetRecord;
import com.sh.multitone.shared.KeyValueModel;
import com.sh.multitone.shared.Preferences;
import com.sh.multitone.shared.Preferences.UserTransportPreferences;
import com.sh.multitone.shared.TransportRequest;
import com.sh.multitone.shared.TransportRequestData;
import com.sh.multitone.shared.TransportSetup;
import com.sh.multitone.shared.TreeFolder;
import com.sh.multitone.shared.User.UserRights;
import com.sh.multitone.shared.task.HandsetTaskAction;

public class TransportDialog extends Dialog {
	private TransportRequest transportRequest;
	private Integer newTransportId;
	private HandsetTaskAction taskSetup;

	private static int debugCounter = 1;
	private final boolean urlDebug = History.getToken().contains("debug=true");
	private static Integer lastGroupId = null;
	public TransportDialog(final Integer transportId, final Integer surgeryId, final TransportRequest tr, final boolean reconfigure) {
		if (tr == null) {
			setHeadingHtml("Novo transporte");
		} else if (reconfigure) {
			setHeadingHtml("Alterar transporte");
		} else {
			setHeadingHtml("Distribuir transporte");
		}
		
		final TextField<String> txtRequesterName = Tools.createTextField(null, "Solicitante", false, false);
		final ComboBox<ModelData> cboPatientId = createCombo("Nº Atendimento", "id_mv");
		cboPatientId.setRegex("\\d+");
		cboPatientId.getMessages().setRegexText("Este campo deve ser numérico");
		final ComboBox<ModelData> cboPatientName = createCombo("Paciente", "patient_name");
		final TextField<String> txtSocialName = Tools.createTextField(null, "Nome social", true, false);
		final DateField dtPatientBirthDate = new DateField();
		dtPatientBirthDate.setFieldLabel("Data nascimento");
		dtPatientBirthDate.getMessages().setInvalidText("Data deve estar no formato DD/MM/YYYY");
		dtPatientBirthDate.setMessageTarget("tooltip");
		dtPatientBirthDate.getPropertyEditor().setFormat(DateTimeFormat.getFormat("dd/MM/y"));
		
		final ListStore<KeyValueModel> transportTypesStore = new ListStore<KeyValueModel>();
		final ComboBox<KeyValueModel> cboTransportType = Tools.createComboBox("Tipo", null, false, transportTypesStore);
		final SimpleComboBox<Integer> cboPriority = Tools.createComboBox("Prioridade", null, false, 1, TransportSetup.MAX_PRIORITY);
		cboPriority.setVisible(false);
		final SpinnerField numTransporters = Tools.createSpinnerField(null, "Nº agentes", 1, 5, false);
		numTransporters.setVisible(false);
		
		final ListStore<KeyValueModel> transportReasonsStore = new ListStore<KeyValueModel>();
		final ComboBox<KeyValueModel> cboTransportReason = Tools.createComboBox("Motivo", null, false, transportReasonsStore);
		
		final ListStore<KeyValueModel> transportPrecautionsStore = new ListStore<KeyValueModel>();
		final ComboBox<KeyValueModel> cboTransportPrecaution = Tools.createComboBox("Precaução", null, true, transportPrecautionsStore);
//		cboTransportPrecaution.setEmptyText("N/A");
		cboTransportPrecaution.setForceSelection(false);
		cboTransportPrecaution.setEditable(true);

		final TextField<String> txtRemark = Tools.createTextField(null, "Obervação", true, false);
		txtRemark.setMaxLength(15);
		final ListStore<ModelData> locationStore0 = new ListStore<ModelData>();
		final ListStore<ModelData> locationStore1 = new ListStore<ModelData>();
		final ComboBox<ModelData> bed0 = new ComboBox<ModelData>();
		bed0.setFieldLabel("Origem");
		bed0.setStore(locationStore0);
		bed0.setDisplayField("name");
		bed0.setTriggerAction(TriggerAction.ALL);
		bed0.setForceSelection(true);
		bed0.setAutoValidate(true);
		bed0.setAllowBlank(false);
		bed0.setMessageTarget("tooltip");
		bed0.setEmptyText("Selecione um leito");
		SelectionChangedListener<ModelData> comboListener = new SelectionChangedListener<ModelData>() {  
			@Override  
			public void selectionChanged(SelectionChangedEvent<ModelData> se) {
				ModelData model = se.getSelectedItem();				
				if (model != null) {
					cboPatientId.setRawValue((String)model.get("id_mv"));
					cboPatientId.clearInvalid();
					cboPatientName.setRawValue((String)model.get("patient_name"));
					cboPatientName.clearInvalid();
					txtSocialName.setRawValue((String) model.get("patient_social_name"));
					
					try {
						Date date = DateTimeFormat.getFormat("dd/MM/yyyy").parse((String) model.get("birth_date"));
						dtPatientBirthDate.setValue(date);						
					} catch (Exception e) {
						dtPatientBirthDate.setValue(null);
					}
					ModelData bed = locationStore0.findModel("id", model.get("id_bed"));
					if (bed != null) {
						bed0.setValue(bed);
					}
				}
			}
		};  
		cboPatientId.addSelectionChangedListener(comboListener);
		cboPatientName.addSelectionChangedListener(comboListener);
		final ComboBox<ModelData> bed1 = new ComboBox<ModelData>();
		bed1.setFieldLabel("Destino");
		bed1.setStore(locationStore1);
		bed1.setDisplayField("name");
		bed1.setTriggerAction(TriggerAction.ALL);
		bed1.setForceSelection(true);
		bed1.setAutoValidate(true);
		bed1.setEmptyText("Selecione um leito");
		bed1.setAllowBlank(false);
		bed1.setMessageTarget("tooltip");
				
		final RadioGroup rg = new RadioGroup();
		rg.setFieldLabel("Distribuição");
		final Radio all = new Radio();
		final Radio queue = new Radio();
		rg.add(queue);
		rg.add(all);
		queue.setBoxLabel("Ociosidade");
		all.setBoxLabel("Todos");
		queue.setValue(true); // default
		
		final ListStore<KeyValueModel> transportGroupsStore = new ListStore<KeyValueModel>();
		final ComboBox<KeyValueModel> cboGroups = Tools.createComboBox("Grupo", null, false, transportGroupsStore);
		cboGroups.setEmptyText("Selecione um grupo");
		cboGroups.setValue(cboGroups.getStore().findModel("id", null));
						
		final ListStore<ModelData> handsetsStore = new ListStore<ModelData>();		
		final CheckBoxListView<ModelData> view = new CheckBoxListView<ModelData>();
		
		final Command groupChanged = new Command() {			
			@Override
			public void execute() {			
				for (ModelData m : view.getChecked()) {
					view.setChecked(m, false);
				}
				view.setEnabled(cboGroups.getValue() != null && cboGroups.getValue().getKey() == null);
				handsetsStore.filter("group");
				rg.setEnabled(cboGroups.getValue() != null && cboGroups.getValue().getKey() != null);
			}
		};
		
		view.setStore(handsetsStore);  
		String spacing = GXT.isIE && !GXT.isStrict ? "0" : "3";
	    view.setTemplate(XTemplate.create("<tpl for=\".\"><div class='x-view-item x-view-item-check'><table cellspacing='"
	          + spacing
	          + "' cellpadding=0><tr><td><input class=\"x-view-item-checkbox\" type=\"checkbox\" /></td><td><td>{address}"
	          + "-{handset}</td></tr></table></div></tpl>"));
		view.setHeight(150);		

		handsetsStore.addFilter(new StoreFilter<ModelData>() {			
			@Override
			public boolean select(Store<ModelData> store, ModelData parent, ModelData item, String property) {
				if (!property.equals("group")) return true;
				if (cboGroups.getValue() == null) return false;
				if (cboGroups.getValue().getKey() == null) return true;
				Integer idGroup = cboGroups.getValue().getKey();
				if (idGroup == null) return true;
				HandsetRecord r = (HandsetRecord) item;
				return r.isMember(idGroup);				
			}
		});
		
				
		cboGroups.addSelectionChangedListener(new SelectionChangedListener<KeyValueModel>() {
			@Override
			public void selectionChanged(SelectionChangedEvent<KeyValueModel> se) {
				groupChanged.execute();
				lastGroupId = cboGroups.getValue().getKey();
			}
		});
				
		final DateTimeFormat DTF_OUT = DateTimeFormat.getFormat("yyyy-MM-dd'T'HH:mm:ss");
		final DateTimeFormat DTF_IN = DateTimeFormat.getFormat("dd/MM/yyyy HH:mm");
		final TextField<String> txtSchedule = Tools.createTextField(null, "Agendamento", true, false);
		txtSchedule.setEmptyText("DD/MM/AAAA HH:MM");
		txtSchedule.setValidator(new Validator() {			
			@Override
			public String validate(Field<?> field, String value) {
				if (value == null) return null;
				try {
					DTF_IN.parse(value);
					return null;
				} catch (Exception e) {
					return "Formato de agendamento incorreto";
				}
			}
		});
		
		final boolean requestOnly = Multitone.user.getUserRights() == UserRights.TRANSPORT_REQ;
		
		final FormPanel form = new FormPanel();
		form.setLabelWidth(105);
		form.setHeaderVisible(false);
		form.add(txtRequesterName);
		form.add(cboPatientId);
		form.add(cboPatientName);
		form.add(txtSocialName);
		form.add(dtPatientBirthDate);
		form.add(bed0);
		form.add(bed1);
		form.add(cboTransportType);
		form.add(numTransporters, new FormData(50, -1));
		form.add(cboTransportPrecaution);
		form.add(cboTransportReason);
		form.add(cboPriority, new FormData(50, -1));
		form.add(txtRemark);
		if (!requestOnly) form.add(cboGroups);
		if (!requestOnly) form.add(view);
		
		setButtons(Dialog.OKCANCEL);
		final Button btnOk = getButtonById(Dialog.OK);
		final Button btnCancel = getButtonById(Dialog.CANCEL);
		SelectionListener<ButtonEvent> listener = new SelectionListener<ButtonEvent>() {

			@Override
			public void componentSelected(ButtonEvent ce) {
				if (ce.getButton() == btnCancel) {
					hide();
					return;
				}
				if (!form.isValid()) return;
				if (!requestOnly && cboGroups.getValue().getKey() == null && view.getChecked().isEmpty()) {
					MessageBox.info("Erro de preenchimento", "Selecione os transportadores", null);
					return;
				}
				if (bed0.getValue().equals(bed1.getValue())) {
					MessageBox.info("Erro de preenchimento", "Localidades de origem e destino devem ser distintas", null);
					return;
				}
				final TransportRequest transportRequest = new TransportRequest();
				transportRequest.setBedId0((Integer) bed0.getValue().get("id"));
				transportRequest.setBedId1((Integer) bed1.getValue().get("id"));
				transportRequest.setPatientBirthDate(dtPatientBirthDate.getRawValue());
				transportRequest.setPatientId(cboPatientId.getRawValue());
				transportRequest.setPatientName(cboPatientName.getRawValue());
				transportRequest.setPatientSocialName(txtSocialName.getRawValue());
				transportRequest.setRequesterName(txtRequesterName.getValue());
				transportRequest.setRemark(txtRemark.getValue());
				transportRequest.setTransportReasonId(cboTransportReason.getValue().getKey());
				transportRequest.setPriority(cboPriority.getSimpleValue());
//				transportRequest.setPriority((Integer) cboTransportReason.getValue().get("priority"));
				transportRequest.setPrecaution(cboTransportPrecaution.getRawValue());
				transportRequest.setTransportTypeId(cboTransportType.getValue().getKey());
				transportRequest.setSurgeryId(tr == null ? surgeryId : tr.getSurgeryId());
				if (txtSchedule.getValue() != null) {
					transportRequest.setT0IsoDate(DTF_OUT.format(DTF_IN.parse(txtSchedule.getValue())));
				}

				if (!requestOnly) {
					if (view.getChecked().size() > 0) {
						for (ModelData m : view.getChecked()) {
							transportRequest.getAgentList().add((Integer) m.get("id_staff_member"));
						}
						transportRequest.setNumTransporters(view.getChecked().size());
						transportRequest.setStaffGroupId(null);
					} else {
						transportRequest.setStaffGroupId(cboGroups.getValue().getKey());
						transportRequest.setNumTransporters(numTransporters.getValue().intValue());
					}
				} else if (numTransporters.getValue() != null) {
					transportRequest.setNumTransporters(numTransporters.getValue().intValue());
				}
				btnOk.setEnabled(false);
						
				Multitone.svc.requestTransport(transportId, taskSetup, transportRequest, reconfigure, new AsyncCallback<Integer>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Falha ao solicitar transporte", caught);
						btnOk.setEnabled(true);
					}

					@Override
					public void onSuccess(Integer result) {
						TransportDialog.this.transportRequest = transportRequest;
						TransportDialog.this.newTransportId = result;
						hide();
						debugCounter++;
					}
				});					
			}
		};
		btnOk.addSelectionListener(listener);
		btnCancel.addSelectionListener(listener);
		setAutoWidth(true);
		setButtonAlign(HorizontalAlignment.CENTER);
		setResizable(false);
		setClosable(true);
		setModal(true);
		add(form);
		
		Multitone.svc.getTransportRequestData(new AsyncCallback<TransportRequestData>() {
			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Transporte - dados de configuração", caught);
			}

			@Override
			public void onSuccess(TransportRequestData result) {
				if (result.allowAgentSelect && hasPermission(UserTransportPreferences.SELECT_TRANSPORT_AGENTS)) {
					result.transportGroups.add(0, new KeyValueModel(null, "Selecione transportador"));
				}
				transportPrecautionsStore.add(result.transportPrecautions);
				transportTypesStore.add(result.transportTypes);
				transportReasonsStore.add(result.transportReasons);
				transportGroupsStore.add(result.transportGroups);
				StoreFilter<KeyValueModel> enabledFilter = new StoreFilter<KeyValueModel>() {
					@Override
					public boolean select(Store<KeyValueModel> store,
							KeyValueModel parent, KeyValueModel item,
							String property) {
						return item.get("enabled");
					}				
				};
				transportPrecautionsStore.addFilter(enabledFilter);
				transportTypesStore.addFilter(enabledFilter);
				transportReasonsStore.addFilter(enabledFilter);
				transportGroupsStore.addFilter(new StoreFilter<KeyValueModel>() {
					@Override
					public boolean select(Store<KeyValueModel> store,
							KeyValueModel parent, KeyValueModel item,
							String property) {
						GWT.log(item.getValue() + " " + Multitone.user.getIdStaffGroups().toString());
						if(!Multitone.user.getIdStaffGroups().isEmpty() && item.getKey() != null && !item.getKey().equals(0)) {
							boolean found = false;
							for (Integer groupId : Multitone.user.getIdStaffGroups()) {
								if (item.getKey().equals(groupId)) {
									found = true;
									break;
								}
							}
							GWT.log("found: "+ found);
							if (!found) return false;
						}					 else {
							GWT.log("skipped");
						}

						return !item.getValue().contains("TRANSPORTE[");
					}
				});				
				transportGroupsStore.filter("remove_tmp");
				
				if (result.agentsFromType) {
					cboTransportType.addSelectionChangedListener(new SelectionChangedListener<KeyValueModel>() {
						@Override
						public void selectionChanged(SelectionChangedEvent<KeyValueModel> se) {
							numTransporters.setValue((int) cboTransportType.getValue().get("min_members"));							
						}
					});
				} else {
					numTransporters.setValue(1);
				}
				if (result.priorityFromReason) {
					cboTransportReason.addSelectionChangedListener(new SelectionChangedListener<KeyValueModel>() {
						@Override
						public void selectionChanged(SelectionChangedEvent<KeyValueModel> se) {
							cboPriority.setSimpleValue((int) cboTransportReason.getValue().get("priority"));							
						}
					});
				} else {
					cboPriority.setSimpleValue(1);
				}
				cboPriority.setVisible(result.allowChangePriority);
				numTransporters.setVisible(result.allowChangeAgents);
				
				for (int i = 0; i < result.beds.getChildCount(); i++) {
					TreeFolder building = (TreeFolder) result.beds.getChild(i);
					for (int x = 0; x < building.getChildCount(); x++) {
						TreeFolder wing = (TreeFolder) building.getChild(x);
						for (ModelData bed : wing.getChildren()) {
							if (Multitone.user.getIdLocations().isEmpty() || Multitone.user.getIdLocations().contains((Integer) bed.get("id"))) {
								locationStore0.add(bed);
								locationStore1.add(bed);
							}
						}
					}
				}

				ListStore<KeyValueModel> loginsStore = new ListStore<KeyValueModel>();
				loginsStore.add(result.staffMembers);
				for (HandsetRecord h : result.handsets) {
					KeyValueModel login = loginsStore.findModel("id", h.getLoginId());
					if (login == null) continue;
					h.setHandset(login.getValue());
				}
				handsetsStore.add(result.handsets);
				groupChanged.execute();
				if (transportGroupsStore.getModels().size() == 1) {
					cboGroups.setValue(transportGroupsStore.getModels().get(0));
				} else {
					cboGroups.setValue(cboGroups.getStore().findModel("id", lastGroupId));
				}
				cboPatientId.setAllowBlank(!result.requireHisId);
				cboPatientId.setVisible(result.requireHisId);
				taskSetup = result.setup;
				
				if (tr != null) {
					txtRequesterName.setValue(tr.getRequesterName());
					cboPatientId.setRawValue(tr.getPatientId());
					cboPatientName.setRawValue(tr.getPatientName());
					txtSocialName.setRawValue(tr.getPatientSocialName());
					try {
						Date d = DateTimeFormat.getFormat("dd/MM/yyyy").parse(tr.getPatientBirthDate());
						dtPatientBirthDate.setValue(d);
					} catch (Exception e) {}
					cboTransportType.setValue(cboTransportType.getStore().findModel("id", tr.getTransportTypeId()));
					cboTransportReason.setValue(cboTransportReason.getStore().findModel("id", tr.getTransportReasonId()));
					cboPriority.setSimpleValue(tr.getPriority());
					numTransporters.setValue(tr.getNumTransporters() != null ? tr.getNumTransporters() : 1);
					txtRemark.setValue(tr.getRemark());
					bed0.setValue(locationStore0.findModel("id", tr.getBedId0()));
					bed1.setValue(locationStore1.findModel("id", tr.getBedId1()));
					cboTransportPrecaution.setRawValue(tr.getPrecaution());
					Field<?> fields[] = {txtRequesterName, cboPatientId, cboPatientName, txtSocialName, dtPatientBirthDate, cboTransportType, cboPriority, numTransporters, cboTransportPrecaution, cboTransportReason, txtRemark, bed0, bed1};
					for (Field<?> f : fields) f.setReadOnly(reconfigure == false);
				} else if (urlDebug || Multitone.superDevModeIndicator.isSuperDevMode()) {
					cboPriority.setSimpleValue(1);
					numTransporters.setValue(1);
					txtRequesterName.setValue(debugCounter + "");
					cboPatientId.setRawValue(debugCounter + "");
					cboPatientName.setRawValue(debugCounter + "");					
					for (KeyValueModel kvm : transportTypesStore.getModels()) {
						if ((boolean) kvm.get("enabled")) {
							cboTransportType.setValue(kvm);
							break;
						}
					}
					for (KeyValueModel kvm : transportReasonsStore.getModels()) {
						if ((boolean) kvm.get("enabled")) {
							cboTransportReason.setValue(kvm);
							break;
						}
					}
					bed0.setValue(locationStore0.getAt(0));
					bed1.setValue(locationStore1.getAt(1));
				}
				
				if (result.allowSchedule && transportId == null && !requestOnly) {
					form.insert(txtSchedule, form.indexOf(txtRemark));
					layout(true);
				}
				if (surgeryId != null && tr == null) {
					Multitone.svc.getPatientIntegrationFromSurgery(surgeryId, new AsyncCallback<ModelData>() {
						@Override
						public void onFailure(Throwable caught) {
							Tools.handleException("Falha ao obter nº de atendimento", caught);
						}

						@Override
						public void onSuccess(ModelData result) {
							cboPatientId.setValue(result);
						}
					});		
				}
			}
		});
	}
	
	private ComboBox<ModelData> createCombo(final String label, final String queryField) {
		RpcProxy<ListLoadResult<ModelData>> proxy = new RpcProxy<ListLoadResult<ModelData>>() {
			@Override
			public void load(Object loadConfig, final AsyncCallback<ListLoadResult<ModelData>> callback) {
				Multitone.svc.getPatientIntegration((PagingLoadConfig) loadConfig, new AsyncCallback<PagingLoadResult<ModelData>>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Falha ao localizar paciente", caught);
						callback.onFailure(caught);
					}

					@Override
					public void onSuccess(PagingLoadResult<ModelData> result) {
						callback.onSuccess(result);
					}	
				});
			}
		};

		final PagingLoader<PagingLoadResult<ModelData>> loader = new BasePagingLoader<PagingLoadResult<ModelData>>(proxy) {
			@Override
			protected Object newLoadConfig() {
				BasePagingLoadConfig config = new BasePagingLoadConfig();
				return config;
			}			
		};

		loader.addListener(Loader.BeforeLoad, new Listener<LoadEvent>() {  
			public void handleEvent(LoadEvent be) {  
				be.<ModelData> getConfig().set("start", be.<ModelData> getConfig().get("offset"));
				be.<ModelData> getConfig().set("queryField", queryField);
			}  
		});  

		ListStore<ModelData> store = new ListStore<ModelData>(loader); 

		final ComboBox<ModelData> combo = new ComboBox<ModelData>() {
			@Override
			protected PagingToolBar createPagingToolBar(int pageSize) {
				return new ComboPagingToolbar(pageSize);
			}
		};  
		combo.setFieldLabel(label);
		combo.setAllowBlank(false);
		combo.setAutoValidate(true);
		combo.setDisplayField(queryField);  
		combo.setItemSelector("div.patient-result");  
		combo.setTemplate(getPatientTemplate());  
		combo.setStore(store);  
		combo.setHideTrigger(true);
		combo.setMinChars(1);
		combo.getMessages().setLoadingText("Carregando...");
		combo.setMessageTarget("tooltip");
		return combo;
	}
	
	public TransportRequest getTransportRequest() { return transportRequest; }
	public Integer getNewTransportId() { return newTransportId; }
	
	private boolean hasPermission(UserTransportPreferences key) {
		if (Multitone.user.getUserRights() == UserRights.ADMIN) return true;
		String value = Multitone.user.getPreferences().getProperty(Preferences.TRANSPORT_PERMISSIONS, key.name().toLowerCase());
		return value == null || "true".equals(value);
	}

	public native static String getPatientTemplate() /*-{ 
	 return ['<tpl for=".">', 
	 '<div class="patient-result">',
	 	'<p class="patient">{patient_name}</p>',
	 	'<span class="id">{id_mv}</span>',
	 	'<span class="date">{birth_date}</span>',
	 '</div>',
	 '</tpl>', 
	 '<div class="x-clear"></div>'].join(""); 		      
	}-*/;	
}
