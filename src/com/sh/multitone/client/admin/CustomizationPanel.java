package com.sh.multitone.client.admin;

import gwtupload.client.BaseUploadStatus;
import gwtupload.client.IFileInput.FileInputType;
import gwtupload.client.IUploadStatus.Status;
import gwtupload.client.IUploader;
import gwtupload.client.IUploader.OnFinishUploaderHandler;
import gwtupload.client.SingleUploader;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.binding.FormBinding;
import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.Label;
import com.extjs.gxt.ui.client.widget.MessageBox;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.form.FormPanel;
import com.extjs.gxt.ui.client.widget.form.TextField;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.extjs.gxt.ui.client.widget.toolbar.ToolBar;
import com.google.gwt.core.client.GWT;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.Image;
import com.google.gwt.user.client.ui.PushButton;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.MetaException;

public class CustomizationPanel extends ContentPanel {
	private class MyUploadStatus extends BaseUploadStatus {
		@Override
		public void setError(String error) {
			setStatus(Status.ERROR);
			error = error.replaceAll("\\\\n", "<br>");
			error = error.substring(error.indexOf(':')+1).trim();
			if (null == Tools.handleException("PanelImport::upload", new MetaException(error)))
				return;
			MessageBox.alert("Erro ao enviar arquivo", error, null);
		}				
	}
	
	private FormPanel form;
	public CustomizationPanel() {				
		setLayout(new FitLayout());
		setHeaderVisible(false);
		
		form = new FormPanel();
		form.setBorders(false);
		form.setBodyBorder(false);
		form.setHeaderVisible(false);
		form.setLabelWidth(100);
		add(form);
		
		TextField<String> txtWindowTitle= Tools.createTextField("window.title", "Título", false, false);
		form.add(txtWindowTitle);

		TextField<String> txtCustomTitle = Tools.createTextField("custom.title", "Empresa", false, false);
		form.add(txtCustomTitle);
				
		final TextField<String> txtLogo = new TextField<String>();
		txtLogo.setName("custom.logo");
		txtLogo.setReadOnly(true);
		txtLogo.setFieldLabel("Logotipo");
		form.add(txtLogo);

		final PushButton btnUpload = new PushButton("Selecione o novo logotipo");		
		SingleUploader uploader = new SingleUploader(FileInputType.CUSTOM.with(btnUpload),new MyUploadStatus());
		uploader.setServletPath(uploader.getServletPath() + "?type=logo");
		uploader.setAutoSubmit(true);
		form.add(uploader);

		FlowPanel panel = new FlowPanel();
		panel.setStyleName("logoOuter");
		
		final Image logo = new Image();
		panel.add(logo);
		
		form.add(panel);

		Label lblInfo = new Label();
		lblInfo.setHtml("(Recarregue a página para visualizar as alterações)");
		form.add(lblInfo);

		final FormBinding binding = new FormBinding(form);
		uploader.addOnFinishUploadHandler(new OnFinishUploaderHandler() {				
			@Override
			public void onFinish(IUploader uploader) {
				if (uploader.getStatus() == Status.SUCCESS) { 
					txtLogo.setValue(uploader.getServerMessage().getMessage());
					binding.getModel().set(txtLogo.getName(), txtLogo.getValue());
					logo.setUrl(GWT.getHostPageBaseURL() + "logo/" + txtLogo.getValue());
				}				
			}
		});
		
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
				logo.setUrl(GWT.getHostPageBaseURL() + "logo/" + settings.get("custom.logo"));
			}
		});		
		
		form.isValid();				
	}
}