package com.sh.multitone.client.setup;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.form.ComboBox;
import com.extjs.gxt.ui.client.widget.form.ComboBox.TriggerAction;
import com.extjs.gxt.ui.client.widget.form.FormPanel;
import com.extjs.gxt.ui.client.widget.layout.FormData;
import com.extjs.gxt.ui.client.widget.menu.AdapterMenuItem;
import com.extjs.gxt.ui.client.widget.menu.Menu;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.client.setup.BedsTreeWidget.BedSelectionListener;
import com.sh.multitone.shared.Bed;
import com.sh.multitone.shared.EventType;
import com.sh.multitone.shared.HandsetRecord;
import com.sh.multitone.shared.KeyValueModel;
import com.sh.multitone.shared.SimulData;
import com.sh.multitone.shared.TreeFolder;

public class HandsetTestDialog extends Dialog {
	
	private class BedButton extends Button {
		private Bed bed;
		private String emptyText;
		public BedButton(String text) {
			super(text);
			emptyText = text;
			setStyleAttribute("margin", "0 0 5px 0");
		}

		public void setBed(Bed bed) {
			final Menu menu = new Menu();
			BedsTreeWidget tb = new BedsTreeWidget(simulData.beds, bed == null ? null : bed.getIdBed(), new BedSelectionListener() {					
				@Override
				public void bedSelected(int id, String bed) {					
					setBedId(id);
					menu.hide();
				}
			});
			final AdapterMenuItem ami = new AdapterMenuItem(tb);
			ami.setNeedsIndent(false);
			menu.add(ami);

			setMenu(menu);
			setBedId(bed == null ? null : bed.getIdBed());						
		}

		private void setBedId(Integer id) {		
			if (id == null) {
				setText(emptyText);
				bed = null;
			} else {
				for (int i = 0; i < simulData.beds.getChildCount(); i++) {
					TreeFolder building = (TreeFolder) simulData.beds.getChildren().get(i);
					for (int x = 0; x < building.getChildCount(); x++) {
						TreeFolder wing = (TreeFolder) building.getChildren().get(x);
						for (int y = 0; y < wing.getChildCount(); y++) {
							TreeFolder leaf = (TreeFolder) wing.getChildren().get(y);
							if (leaf.get("id").equals(id)) {
								setText(leaf.getParent().get("name") + "/" + leaf.get("name"));
								bed = new Bed();
								bed.setIdBed(id);
								bed.setBuilding((String) leaf.get("building"));
								bed.setWing((String) leaf.get("wing"));
								bed.setRoom((String) leaf.get("room"));
								bed.setBed((String) leaf.get("bed"));
								bed.setBeds((Integer) leaf.get("beds"));
								return;
							}
						}
					}
				}
				setText("");
			}
		}

		public Bed getBed() { return bed; }
	}
	
	private BedButton btnBeds; 
	private BedButton btnBeds2; 
	
	private ComboBox<EventType> cboEvents;
	private ComboBox<KeyValueModel> cboTransportTypes;
	private ComboBox<KeyValueModel> cboTransportReasons;
	private SimulData simulData;
	private ListStore<EventType> storeEvents;
	private ListStore<KeyValueModel> storeTransportTypes;			
	private ListStore<KeyValueModel> storeTransportReasons;			
	public boolean ok;

	public static Bed simulBed;
	public static Bed simulBed2;
	public static EventType simulEventType;
	public static HandsetRecord simulHandset;
	public static KeyValueModel transportReason;
	public static KeyValueModel transportType;
	
	public enum HandsetTestTypes { EVENT, ALARM, TRANSPORT }
	
	public HandsetTestDialog(final HandsetTestTypes type) {
		final FormPanel form = new FormPanel();
		form.setBodyBorder(false);
		form.setHeaderVisible(false);
		form.setFieldWidth(150);
		form.setLabelWidth(60);
		
		if (type == HandsetTestTypes.EVENT) {
			btnBeds = new BedButton("Selecione um leito");
			btnBeds.setWidth(200);		

			storeEvents = new ListStore<EventType>();
			cboEvents = new ComboBox<EventType>();
			cboEvents.setFieldLabel("Evento");
			cboEvents.setDisplayField("event_type");
			cboEvents.setStore(storeEvents);
			cboEvents.setForceSelection(true);
			cboEvents.setEditable(false);
			cboEvents.setAllowBlank(false);
			cboEvents.setTriggerAction(TriggerAction.ALL);
			cboEvents.setMessageTarget("tooltip");
			
			form.add(btnBeds, new FormData("-1,-1"));
			form.add(cboEvents);
		} else if (type == HandsetTestTypes.TRANSPORT) {
			btnBeds = new BedButton("Selecione o leito de origem");
			btnBeds.setWidth(200);		

			btnBeds2 = new BedButton("Selecione o leito de destino");
			btnBeds2.setWidth(200);		
			
			storeTransportReasons = new ListStore<KeyValueModel>();
			storeTransportTypes = new ListStore<KeyValueModel>();
			cboTransportReasons = Tools.createComboBox("Motivo", null, false, storeTransportReasons);
			cboTransportTypes = Tools.createComboBox("Tipo", null, false, storeTransportTypes);
			
			form.add(btnBeds, new FormData("-1,-1"));
			form.add(btnBeds2, new FormData("-1,-1"));
			form.add(cboTransportTypes);
			form.add(cboTransportReasons);
		}
		
		final ListStore<HandsetRecord> storeHandsets = new ListStore<HandsetRecord>();
		final ComboBox<HandsetRecord> cboHandsets = new ComboBox<HandsetRecord>();
		cboHandsets.setFieldLabel("Ramal");
		cboHandsets.setDisplayField("display");
		cboHandsets.setStore(storeHandsets);
		cboHandsets.setForceSelection(true);
		cboHandsets.setEditable(false);
		cboHandsets.setAllowBlank(false);
		cboHandsets.setTriggerAction(TriggerAction.ALL);		
		cboHandsets.setMessageTarget("tooltip");
		
		setHeadingText("Teste de mensagem");
		setModal(true);
		setButtons(Dialog.OKCANCEL);
		setHideOnButtonClick(false);
		setWidth(250);
		setButtonAlign(HorizontalAlignment.CENTER);

		form.add(cboHandsets);
		add(form);

		getButtonById(Dialog.OK).addSelectionListener(new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(ButtonEvent ce) {
				if (!form.isValid()) {
					return;
				} else if (type == HandsetTestTypes.EVENT) {
					if (btnBeds.getBed() == null) {
						return;						
					}
					simulBed = btnBeds.getBed();
					simulEventType = cboEvents.getValue();					 
				} else if (type == HandsetTestTypes.TRANSPORT) {
					if (btnBeds.getBed() == null || btnBeds2.getBed() == null) {
						return;						
					}
					simulBed = btnBeds.getBed();
					simulBed2 = btnBeds2.getBed();
					transportReason = cboTransportReasons.getValue();
					transportType = cboTransportTypes.getValue();
				}
				simulHandset = cboHandsets.getValue();
				ok = true;
				hide();
			}
		});
		
		getButtonById(Dialog.CANCEL).addSelectionListener(new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(ButtonEvent ce) {
				hide();
			}		
		});
				
		Multitone.svc.getSimulData(new AsyncCallback<SimulData>() {
			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Teste de MSF - dados de simulação", caught);
			}

			@Override
			public void onSuccess(SimulData result) {
				simulData = result;
				
				for (HandsetRecord r : simulData.handsets) {
					r.set("display", r.getHandset() + " (" + r.getAddress() + ")");
				}
				storeHandsets.add(simulData.handsets);
				cboHandsets.setValue(simulHandset);
				
				if (type == HandsetTestTypes.EVENT) {
					btnBeds.setBed(simulBed);
					storeEvents.add(simulData.events);
					cboEvents.setValue(simulEventType);
				} else if (type == HandsetTestTypes.TRANSPORT) {
					btnBeds.setBed(simulBed);
					btnBeds2.setBed(simulBed2);
					storeTransportReasons.add(simulData.transportReasons);
					cboTransportReasons.setValue(transportReason);
					storeTransportTypes.add(simulData.transportTypes);
					cboTransportTypes.setValue(transportType);
				}								
			}
		});		

	}
		
	public boolean isOk() {return ok;}
}
