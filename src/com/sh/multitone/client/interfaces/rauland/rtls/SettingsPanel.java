package com.sh.multitone.client.interfaces.rauland.rtls;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.binding.FormBinding;
import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.form.CheckBox;
import com.extjs.gxt.ui.client.widget.form.FormPanel;
import com.extjs.gxt.ui.client.widget.form.SpinnerField;
import com.extjs.gxt.ui.client.widget.form.TextField;
import com.extjs.gxt.ui.client.widget.layout.FormData;
import com.extjs.gxt.ui.client.widget.toolbar.ToolBar;
import com.google.gwt.core.client.GWT;
import com.google.gwt.i18n.client.NumberFormat;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;

public class SettingsPanel extends ContentPanel {
	private static final String MAX_MSG = "O valor máximo para o campo é ";
	private static final String MIN_MSG = "O valor mínimo para o campo é ";

	public SettingsPanel() {
		setHeaderVisible(false);
		
		final FormPanel form = new FormPanel();
//		form.setLabelAlign(LabelAlign.TOP);
		form.setLabelWidth(250);
		form.setFieldWidth(350);
		form.setBorders(false);
		form.setBodyBorder(false);
		form.setHeaderVisible(false);
		add(form);

		TextField<String> txtWebService = new TextField<String>();
		txtWebService.setValue(GWT.getHostPageBaseURL() + "multitone/rbi");
		txtWebService.setReadOnly(true);
		txtWebService.setFieldLabel("Caminho do Web service");
		form.add(txtWebService);
		
		TextField<String> txtAddress = new TextField<String>();
		txtAddress.setAllowBlank(true);
		txtAddress.setFieldLabel("Endereço IP do servidor Push");
		txtAddress.setEmptyText("Em branco: qualquer IP");
		txtAddress.setName("rbi.address");
		form.add(txtAddress);
		
		SpinnerField spnPort = new SpinnerField();
		spnPort.setIncrement(1);
		spnPort.getPropertyEditor().setType(Integer.class);
		spnPort.getPropertyEditor().setFormat(NumberFormat.getFormat("0"));
		spnPort.setMinValue(1);
		spnPort.setMaxValue(65535);		
		spnPort.getMessages().setMinText(MIN_MSG + 1);
		spnPort.getMessages().setMaxText(MAX_MSG + 65535);
		spnPort.setName("rbi.port");
		spnPort.setAllowBlank(false);
		spnPort.setFieldLabel("Porta TCP/IP do servidor Push");
		form.add(spnPort, new FormData(60,-1));
		
		SpinnerField spnHeartbeatInterval = new SpinnerField();
		spnHeartbeatInterval.setIncrement(1);
		spnHeartbeatInterval.getPropertyEditor().setType(Integer.class);
		spnHeartbeatInterval.getPropertyEditor().setFormat(NumberFormat.getDecimalFormat());
		spnHeartbeatInterval.setMinValue(1);
		spnHeartbeatInterval.setMaxValue(60);
		spnHeartbeatInterval.getMessages().setMinText(MIN_MSG + 1);
		spnHeartbeatInterval.getMessages().setMaxText(MAX_MSG + 60);
		spnHeartbeatInterval.setName("rbi.heartBeatInterval");
		spnHeartbeatInterval.setAllowBlank(false);
		spnHeartbeatInterval.setFieldLabel("Intervalo entre heartbeats (segundos)");
		form.add(spnHeartbeatInterval, new FormData(60,-1));
				
		TextField<String> txtHeartBeatBadge = new TextField<String>();
		txtHeartBeatBadge.setAllowBlank(false);
		txtHeartBeatBadge.setFieldLabel("Badge ID a ser usado como heartbeat");
		txtHeartBeatBadge.setName("rbi.heartBeatBadge");
		form.add(txtHeartBeatBadge);
				
		TextField<String> txtHeartBeatLocation = new TextField<String>();
		txtHeartBeatLocation.setAllowBlank(false);
		txtHeartBeatLocation.setFieldLabel("Aliás a ser usado como heartbeat");
		txtHeartBeatLocation.setName("rbi.heartBeatLocation");
		form.add(txtHeartBeatLocation);

		CheckBox chkUseNameAsBadgeId = new CheckBox();
		chkUseNameAsBadgeId.addStyleName("check-left");
		chkUseNameAsBadgeId.setFieldLabel("Usar nome como Badge ID");
		chkUseNameAsBadgeId.setName("rbi.useNameAsBadgeID");
		form.add(chkUseNameAsBadgeId);

		CheckBox chkUseRaulandCardPool = new CheckBox();
		chkUseRaulandCardPool.addStyleName("check-left");
		chkUseRaulandCardPool.setFieldLabel("Usar pool de identidades Rauland");
		chkUseRaulandCardPool.setName("rbi.useRtlsBadgePool");
		form.add(chkUseRaulandCardPool);
		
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
}