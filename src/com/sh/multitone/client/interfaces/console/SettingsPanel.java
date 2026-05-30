package com.sh.multitone.client.interfaces.console;

import java.util.ArrayList;
import java.util.List;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.binding.FormBinding;
import com.extjs.gxt.ui.client.binding.SimpleComboBoxFieldBinding;
import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.GridEvent;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.form.FormPanel;
import com.extjs.gxt.ui.client.widget.form.SimpleComboBox;
import com.extjs.gxt.ui.client.widget.form.TextField;
import com.extjs.gxt.ui.client.widget.grid.ColumnConfig;
import com.extjs.gxt.ui.client.widget.grid.ColumnData;
import com.extjs.gxt.ui.client.widget.grid.ColumnModel;
import com.extjs.gxt.ui.client.widget.grid.EditorGrid;
import com.extjs.gxt.ui.client.widget.grid.Grid;
import com.extjs.gxt.ui.client.widget.grid.GridCellRenderer;
import com.extjs.gxt.ui.client.widget.layout.FormData;
import com.extjs.gxt.ui.client.widget.toolbar.ToolBar;
import com.google.gwt.core.client.GWT;
import com.google.gwt.media.client.Audio;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.ConsolePriorityConfig;
import com.sh.multitone.shared.ConsolePriorityConfig.LedColors;
import com.sh.multitone.shared.ConsolePriorityConfig.LedModes;
import com.sh.multitone.shared.KeyValueModel;

public class SettingsPanel extends ContentPanel {
	private Audio audio = Audio.createIfSupported();
	private ListStore<KeyValueModel> audioStore;
	
	public SettingsPanel() {
		setHeaderVisible(false);
		
		List<ColumnConfig> configs = new ArrayList<ColumnConfig>();
		ColumnConfig column = new ColumnConfig("priority", "Prioridade", 50);
		configs.add(column);
		
		final ListStore<KeyValueModel> colorsStore = new ListStore<KeyValueModel>();
		for (LedColors lc : LedColors.values()) {
			colorsStore.add(new KeyValueModel(lc.ordinal(), lc.desc));
		}
		column = Tools.createComboEditorColumn("line_color", "Cor LED linha", 80, false, colorsStore);
		configs.add(column);
		
		final ListStore<KeyValueModel> ledsStore = new ListStore<KeyValueModel>();
		for (LedModes lm : LedModes.values()) {
			ledsStore.add(new KeyValueModel(lm.ordinal(), lm.desc));
		}
		column = Tools.createComboEditorColumn("line_led", "Modo LED linha", 80, false, ledsStore);
		configs.add(column);

		column = Tools.createComboEditorColumn("power_led", "Modo LED principal", 80, false, ledsStore);
		configs.add(column);
		
		final ListStore<KeyValueModel> intervalStore = new ListStore<KeyValueModel>();
		for (int i = 0; i <= 60; i+=5) {
			intervalStore.add(new KeyValueModel(i, i + ""));
		}
		column = Tools.createComboEditorColumn("update_interval", "Atualização (s)", 60, false, intervalStore);
		configs.add(column);
		
		audioStore = new ListStore<KeyValueModel>();
		column = Tools.createComboEditorColumn("sound", "Áudio", 80, false, audioStore);
		configs.add(column);

		column = new ColumnConfig("play", 40);
		column.setRenderer(new GridCellRenderer<ModelData>() {
			@Override
			public Object render(ModelData model, String property,
					ColumnData config, int rowIndex, int colIndex,
					ListStore<ModelData> store, Grid<ModelData> grid) {
				if (model.get("sound") == null || audio == null)
					return null;
				return "<a href=\"#\" onclick=\"playConsoleAudio(" + model.get("sound") + "); return false;\">" +
					getImage("test.png", "Reproduzir")+ "</a>";
			}
		});
		configs.add(column);
		
		for (ColumnConfig c : configs) c.setAlignment(HorizontalAlignment.CENTER);
		
		ColumnModel cm = new ColumnModel(configs);
		
		final ListStore<ModelData> store = new ListStore<ModelData>();
		final EditorGrid<ModelData> grid = new EditorGrid<ModelData>(store, cm);
		grid.disableTextSelection(false);
		grid.getView().setForceFit(true);
		grid.getView().setEmptyText("Não há dados a exibir");
		grid.setBorders(true);
		grid.setStripeRows(true);
		grid.setColumnLines(true);
		grid.setAutoExpandColumn("sound");
//		grid.setSize(640, 250);
		grid.setAutoWidth(true);
		grid.setHeight(250);
		Tools.disallowHideColumns(grid);		
		
		grid.addListener(Events.AfterEdit, new Listener<GridEvent<ModelData>>() {
			@Override
			public void handleEvent(GridEvent<ModelData> be) {
				store.commitChanges();
			}
		});		
		
		final TextField<String> txtSipServer = Tools.createTextField("console.sip_server", "Servidor SIP padrão", false, false);
		final TextField<String> txtXmlServer = Tools.createTextField("console.web_server", "Servidor WEB padrão", false, false);
//		final SimpleComboBox<Integer> eventsLine = Tools.createIntegerComboBox("Eventos (botões verticais)", "console.events_line", false);
//		for (int i = 0; i <=10 ;i++) eventsLine.add(i);
		final SimpleComboBox<Integer> eventsSoftKey = Tools.createIntegerComboBox("Eventos (botões horizontais)", "console.events_softkey", false);
		for (int i = 0; i <=4 ;i++) eventsSoftKey.add(i);
		
		final FormPanel form = new FormPanel();
		form.setBorders(false);
		form.setBodyBorder(false);
		form.setHeaderVisible(false);
		form.setLabelWidth(180);
		final FormBinding binding = new FormBinding(form);

		form.add(txtSipServer, new FormData(200, -1));
		form.add(txtXmlServer, new FormData(200, -1));
//		form.add(eventsLine, new FormData(50, -1));
		form.add(eventsSoftKey, new FormData(50, -1));
		form.add(grid, new FormData(-1, -1));
				
		Button btnSave = new Button("Salvar configurações", new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(final ButtonEvent ce) {
				if (!form.isValid()) {
					return;
				} else {
					for (ModelData m : store.getModels()) {
						ConsolePriorityConfig cp = m.get("cp");
						cp.fromModel(m, audioStore);
						if (!cp.isValid()) return;						
						binding.getModel().set("console.priority." + m.get("index"), cp.toSettings());
					}		
				}
				
				ce.getButton().setEnabled(false);
				Multitone.svc.setSettings((BaseModel) binding.getModel(), new AsyncCallback<Void>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Falha ao salvar configurações", caught);
						ce.getButton().setEnabled(true);
					}

					@Override
					public void onSuccess(Void arg0) {
						ce.getButton().setEnabled(true);						
					}
				});
			}
		});
		ToolBar bar = new ToolBar();
		bar.setAlignment(HorizontalAlignment.CENTER);
		bar.add(btnSave);
		setBottomComponent(bar);

		add(form);
		
		Multitone.svc.getConsoleAudio(new AsyncCallback<List<String>>() {

			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Falha ao obter configurações", caught);
			}

			@Override
			public void onSuccess(List<String> result) {								
				for (String a : result) {
					int index = result.indexOf(a);
					audioStore.add(new KeyValueModel(index == 0 ? null : index, a));
				}
				
				Multitone.svc.getSettings(new AsyncCallback<BaseModel>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Falha ao obter configurações", caught);
					}

					@Override
					public void onSuccess(BaseModel settings) {
						binding.autoBind();
						binding.bind(settings);
//						binding.addFieldBinding(new SimpleComboBoxFieldBinding(eventsLine, "console.events_line"));
						binding.addFieldBinding(new SimpleComboBoxFieldBinding(eventsSoftKey, "console.events_softkey"));
						form.isValid();
						
						for (int i = 0; i <=9; i++) {
							ConsolePriorityConfig cp = new ConsolePriorityConfig( (String) settings.get("console.priority." + i));
							BaseModel m = (BaseModel) cp.toModel(i, audioStore);
							store.add(m);
						}
					}
				});				
			}
			
		});
		
	}
	
	public void playConsoleAudio(int index) {
		ModelData a = audioStore.findModel("id", index);
		if (a == null || audio == null) return;
		audio.pause();	
		audio.setSrc("yealink/audio/" + a.get("value") + ".mp3");
		audio.play();
	}
	
	private String getImage(String file, String text) {
		StringBuffer img = new StringBuffer();
		img.append("<span class=\"vcenter-helper\"></span>")
		.append("<img style=\"width: 11px; height: 11px;\" src=\"")
		.append(GWT.getHostPageBaseURL())
		.append(file)
		.append("\" alt=\"")
		.append(text)
		.append("\" title=\"")
		.append(text)
		.append("\" />");

		return img.toString();
	}
}