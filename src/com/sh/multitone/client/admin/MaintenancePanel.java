package com.sh.multitone.client.admin;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.binding.FormBinding;
import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.Label;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.form.FormPanel;
import com.extjs.gxt.ui.client.widget.form.SpinnerField;
import com.extjs.gxt.ui.client.widget.layout.FormData;
import com.extjs.gxt.ui.client.widget.toolbar.ToolBar;
import com.google.gwt.i18n.client.NumberFormat;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.client.admin.AdminMenu.AdminMenuOptions;
import com.sh.multitone.client.reports.ReportsMenu.ReportsMenuOptions;

public class MaintenancePanel extends ContentPanel {
	private static final String MAX_MSG = "O valor máximo para o campo é ";
	private static final String MIN_MSG = "O valor mínimo para o campo é ";

	public MaintenancePanel() {
		setHeaderVisible(false);
		
		final FormPanel form = new FormPanel();
		form.setLabelWidth(250);
		form.setFieldWidth(250);
		form.setBorders(false);
		form.setBodyBorder(false);
		form.setHeaderVisible(false);
		form.setButtonAlign(HorizontalAlignment.LEFT);
		add(form);
		
		form.add(getSpinnerField("Horário para manutenção das tabelas", "maintenance.time", 0, 23), new FormData(60,-1));
		Label title = new Label("Dias para armazenamento dos registros (0=manutenção desabilitada)");
		title.setStyleName("settings-title");
		form.add(title);
		form.add(getSpinnerField(ReportsMenuOptions.EVENTS.desc, "maintenance.events", 0, 5*365), new FormData(60,-1));
		if (Multitone.session.hasHandset()) {
			form.add(getSpinnerField(ReportsMenuOptions.TRANSPORTS.desc, "maintenance.transports", 0, 5*365), new FormData(60,-1));
		}
		if (AdminMenuOptions.ALARMS.isAllowed(Multitone.user.getUserRights())) {
			form.add(getSpinnerField(AdminMenuOptions.ALARMS.desc, "maintenance.alarms", 0, 5*365), new FormData(60,-1));
		}
		if (Multitone.session.hasHandset()) {
			form.add(getSpinnerField(ReportsMenuOptions.HANDSET_LOG.desc, "maintenance.handset_log", 0, 5*365), new FormData(60,-1));
		}

		if (Multitone.session.isSpectralink()) {
			form.add(getSpinnerField(ReportsMenuOptions.HANDSET_SENSOR_EVENTS.desc, "maintenance.handset_events", 0, 5*365), new FormData(60,-1));
		}
				
		final FormBinding binding = new FormBinding(form);
		Button btnSave = new Button("Salvar configurações", new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(final ButtonEvent ce) {
				if (!form.isValid()) {
					return;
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
		
		Button maintenance = new Button("Executar agora", new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(final ButtonEvent ce) {
				ce.getButton().setEnabled(false);
				Multitone.svc.doMaintenance(new AsyncCallback<Void>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Manutenção", caught);
						ce.getButton().setEnabled(true);
					}

					@Override
					public void onSuccess(Void arg0) {
						ce.getButton().setEnabled(true);
						
					}
				});
			}
		});
		form.addButton(maintenance);
		
		Multitone.svc.getSettings(new AsyncCallback<BaseModel>() {
			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Falha ao obter configurações", caught);
			}

			@Override
			public void onSuccess(BaseModel settings) {
				binding.autoBind();
				binding.bind(settings);
				form.isValid();		
			}
		});
	}
	
	private SpinnerField getSpinnerField(String label, String name, int min, int max) {
		SpinnerField spinner = new SpinnerField();
		spinner.setIncrement(1);
		spinner.getPropertyEditor().setType(Integer.class);
		spinner.getPropertyEditor().setFormat(NumberFormat.getFormat("0"));
		spinner.setMinValue(min);
		spinner.setMaxValue(max);		
		spinner.getMessages().setMinText(MIN_MSG + min);
		spinner.getMessages().setMaxText(MAX_MSG + max);
		spinner.setName(name);
		spinner.setAllowBlank(false);
		spinner.setFieldLabel(label);
		return spinner;
	}
}