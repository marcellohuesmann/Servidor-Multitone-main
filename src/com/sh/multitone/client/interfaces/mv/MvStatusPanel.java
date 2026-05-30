package com.sh.multitone.client.interfaces.mv;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.Style.LayoutRegion;
import com.extjs.gxt.ui.client.Style.Scroll;
import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.ComponentEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.util.Margins;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.Html;
import com.extjs.gxt.ui.client.widget.LayoutContainer;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.form.ComboBox;
import com.extjs.gxt.ui.client.widget.form.ComboBox.TriggerAction;
import com.extjs.gxt.ui.client.widget.form.FormPanel;
import com.extjs.gxt.ui.client.widget.form.NumberField;
import com.extjs.gxt.ui.client.widget.form.TextField;
import com.extjs.gxt.ui.client.widget.layout.BorderLayout;
import com.extjs.gxt.ui.client.widget.layout.BorderLayoutData;
import com.google.gwt.safehtml.shared.SafeHtmlUtils;
import com.google.gwt.user.client.Timer;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.client.interfaces.AlarmsGrid;
import com.sh.multitone.shared.Alarm.AlarmTypes;
import com.sh.multitone.shared.MvMonitor;

public class MvStatusPanel extends ContentPanel{
	private Timer timer;
	
	public MvStatusPanel() {		
		setLayout(new BorderLayout());
		setBodyStyle("padding: 5px; background: #fff;");
		setHeaderVisible(false);
		
		final Html htmlRxData = new Html();
		htmlRxData.setStyleName("mv-data");
		final BorderLayoutData westData = new BorderLayoutData(LayoutRegion.WEST, 0.5f);
		westData.setSplit(true);
		westData.setMargins(new Margins(0,5,0,0));
		westData.setMinSize(0);
		westData.setMaxSize(1920);
		add(htmlRxData, westData);
						
		final Html htmlTxData = new Html("");
		htmlTxData.setStyleName("mv-data");

		final FormPanel form = new FormPanel();
		form.setLabelWidth(200);
		form.setHeaderVisible(false);
		form.setButtonAlign(HorizontalAlignment.CENTER);
		form.setScrollMode(Scroll.AUTO);
		
		final NumberField txtUnidade = Tools.createNumericField(null, "Unidade", false, 0, 10000);
		final TextField<String> txtUnidadeDePara = Tools.createTextField(null, "Unidade de/para", true, false);
		final TextField<String> txtDescUnidade = Tools.createTextField(null, "Unidade descrição", true, false);
		final NumberField txtLeito = Tools.createNumericField(null, "Leito", false, 0, 10000);
		final TextField<String> txtLeitoDePara = Tools.createTextField(null, "Leito de/para", true, false);
		final TextField<String> txtDescLeito = Tools.createTextField(null, "Leito descrição", true, false);
		final TextField<String> txtDescLeitoResumido = Tools.createTextField(null, "Leito desc. resumido", true, false);
		final ListStore<ModelData> store = new ListStore<ModelData>();
		final ComboBox<ModelData> cboStatusLeito = new ComboBox<ModelData>();		
		cboStatusLeito.setStore(store);
		cboStatusLeito.setDisplayField("statusLeitoDePara");
		cboStatusLeito.setAllowBlank(false);
		cboStatusLeito.setForceSelection(true);
		cboStatusLeito.setTriggerAction(TriggerAction.ALL);
		cboStatusLeito.setEditable(false);
		cboStatusLeito.setFieldLabel("Leito status");
		cboStatusLeito.setMessageTarget("tooltip");
		final TextField<String> txtRamal = Tools.createTextField(null, "Ramal", false, false);		
		
		form.add(txtUnidade);
		form.add(txtUnidadeDePara);
		form.add(txtDescUnidade);
		form.add(txtLeito);
		form.add(txtLeitoDePara);
		form.add(txtDescLeito);
		form.add(txtDescLeitoResumido);
		form.add(cboStatusLeito);
		form.add(txtRamal);
		form.addButton(new Button("Enviar", new SelectionListener<ButtonEvent>() {			
			@Override
			public void componentSelected(final ButtonEvent ce) {
				if (!form.isValid())
					return;

				Map<String, String> map = new HashMap<String, String>();
				map.put("unidade", txtUnidade.getRawValue());
				map.put("unidadeDePara", txtUnidadeDePara.getRawValue());
				map.put("descUnidade", txtDescUnidade.getRawValue());
				map.put("leito", txtLeito.getRawValue());
				map.put("leitoDePara", txtLeitoDePara.getRawValue());
				map.put("descLeito", txtDescLeito.getRawValue());
				map.put("descLeitoResumido", txtDescLeitoResumido.getRawValue());
				map.put("statusLeito", (String) cboStatusLeito.getValue().get("statusLeito"));
				map.put("statusLeitoDePara", (String) cboStatusLeito.getValue().get("statusLeitoDePara"));
				map.put("ramal", txtRamal.getRawValue());
				
				ce.getButton().setEnabled(false);

				Multitone.svc.sendMvData(map, new AsyncCallback<Void>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Teste MV envio", caught);
						ce.getButton().setEnabled(true);
					}

					@Override
					public void onSuccess(Void result) {
						ce.getButton().setEnabled(true);
					}
				});
			}
		}));
				
		LayoutContainer lc = new LayoutContainer(new BorderLayout());
		lc.setStyleAttribute("background", "#fff");
		BorderLayoutData northData = new BorderLayoutData(LayoutRegion.NORTH, 0.5f);
		northData.setSplit(true);
		northData.setMargins(new Margins(0, 0, 5, 0));
		lc.add(form, northData);
		lc.add(htmlTxData, new BorderLayoutData(LayoutRegion.CENTER));
		
		add(lc, new BorderLayoutData(LayoutRegion.CENTER));
		
		AlarmsGrid alarms = new AlarmsGrid(AlarmTypes.MV_ERROR);		
		BorderLayoutData bottom = new BorderLayoutData(LayoutRegion.SOUTH, .3f);
		bottom.setSplit(true);
		add(alarms, bottom);
		
		timer = new Timer() {			
			@Override
			public void run() {
				Multitone.svc.getMvData(new AsyncCallback<MvMonitor>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Teste MV", caught);
						timer.cancel();
					}

					@Override
					public void onSuccess(MvMonitor result) {
						String html = "";
						for (int i = result.rx.size() - 1; i >= 0; i--) {
							html += "<pre class=\"rx\">" + SafeHtmlUtils.htmlEscape(result.rx.get(i).received) + "</pre>" +
									"<pre>" + SafeHtmlUtils.htmlEscape(result.rx.get(i).sent) + "</pre>";									
						}
						htmlRxData.setHtml(html);
						html = "";
						for (int i = result.tx.size() - 1; i >= 0; i--) {
							html += "<pre>" + SafeHtmlUtils.htmlEscape(result.tx.get(i).sent) + "</pre>" +
									"<pre class=\"rx\">" + SafeHtmlUtils.htmlEscape(result.tx.get(i).received) + "</pre>";																		
						}
						htmlTxData.setHtml(html);
					}
				});
			}
		};
		
		addListener(Events.Detach, new Listener<ComponentEvent>() {
			@Override
			public void handleEvent(ComponentEvent be) {
				timer.cancel();
			}
		});		
		timer.scheduleRepeating(1000);
		
		Multitone.svc.getMvStatusList(new AsyncCallback<List<ModelData>>() {
			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("MV", caught);
			}

			@Override
			public void onSuccess(List<ModelData> result) {
				for (ModelData r : result) {
					store.add(r);
				}				
			}
		});
	}
		
}
