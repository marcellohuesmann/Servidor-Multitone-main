package com.sh.multitone.client.interfaces.spectralink;

import gwtupload.client.BaseUploadStatus;
import gwtupload.client.IFileInput.FileInputType;
import gwtupload.client.IUploadStatus.Status;
import gwtupload.client.IUploader;
import gwtupload.client.IUploader.OnFinishUploaderHandler;
import gwtupload.client.IUploader.OnStartUploaderHandler;
import gwtupload.client.SingleUploader;

import java.util.ArrayList;
import java.util.List;

import com.extjs.gxt.ui.client.Style.Orientation;
import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.FieldEvent;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.Label;
import com.extjs.gxt.ui.client.widget.MessageBox;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.form.CheckBox;
import com.extjs.gxt.ui.client.widget.form.Field;
import com.extjs.gxt.ui.client.widget.form.FieldSet;
import com.extjs.gxt.ui.client.widget.form.FormPanel;
import com.extjs.gxt.ui.client.widget.form.Radio;
import com.extjs.gxt.ui.client.widget.form.RadioGroup;
import com.extjs.gxt.ui.client.widget.form.SimpleComboBox;
import com.extjs.gxt.ui.client.widget.form.TextField;
import com.extjs.gxt.ui.client.widget.form.Validator;
import com.extjs.gxt.ui.client.widget.form.ComboBox.TriggerAction;
import com.extjs.gxt.ui.client.widget.grid.ColumnConfig;
import com.extjs.gxt.ui.client.widget.grid.ColumnModel;
import com.extjs.gxt.ui.client.widget.grid.Grid;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.extjs.gxt.ui.client.widget.layout.FlowLayout;
import com.extjs.gxt.ui.client.widget.layout.FormLayout;
import com.extjs.gxt.ui.client.widget.layout.RowData;
import com.extjs.gxt.ui.client.widget.layout.RowLayout;
import com.google.gwt.core.client.Scheduler;
import com.google.gwt.core.client.Scheduler.ScheduledCommand;
import com.google.gwt.user.client.Command;
import com.google.gwt.user.client.Window;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.google.gwt.user.client.ui.PushButton;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.MetaException;

public class ImportHandsetsDialog extends Dialog {
	public boolean changed;
	
	private class MyUploadStatus extends BaseUploadStatus {
		@Override
		public void setError(String error) {
			setStatus(Status.ERROR);
			error = error.replaceAll("\\\\n", "<br>");
			error = error.substring(error.indexOf(':')+1).trim();
			if (null == Tools.handleException("Importar ramais", new MetaException(error)))
				return;
			MessageBox.alert("Erro ao enviar arquivo", error, null);
		}				
	}
	public ImportHandsetsDialog() {
		setHeadingText("Importar ramais móveis");
		setModal(true);
		setButtons("");
		setLayout(new FitLayout());
		setSize(Window.getClientWidth() - 60, Window.getClientHeight() - 60);
		
		final ContentPanel cp = new ContentPanel();
		cp.setHeaderVisible(false);
		cp.setLayout(new RowLayout(Orientation.HORIZONTAL));

		FormPanel form = new FormPanel();
		form.setHeaderVisible(false);
		form.setLayout(new FlowLayout());
		
		final FieldSet fieldSetUpload = new FieldSet();
		fieldSetUpload.setHeadingHtml("Enviar arquivo");		
		final Label labelFile = new Label();
		final PushButton btnUpload = new PushButton("Selecione o arquivo delimitado por vírgula ou tabulação a importar");
		
		SingleUploader uploader = new SingleUploader(FileInputType.CUSTOM.with(btnUpload),new MyUploadStatus());
		uploader.setServletPath(uploader.getServletPath() + "?type=import_handsets");
		uploader.setAutoSubmit(true);
		fieldSetUpload.add(labelFile);
		fieldSetUpload.add(uploader);

		form.add(fieldSetUpload);		
		cp.add(form, new RowData(370, 1));

		final FieldSet fieldSetOptions = new FieldSet();		
		fieldSetOptions.setHeadingHtml("Opções de importação");
		FormLayout layout = new FormLayout();  
		layout.setLabelWidth(160);  
		layout.setDefaultWidth(150);
		fieldSetOptions.setLayout(layout);  

		final CheckBox chkDeletePreviousData = new CheckBox();
		chkDeletePreviousData.setBoxLabel("");
		chkDeletePreviousData.setFieldLabel("Excluir ramais existentes");
		fieldSetOptions.add(chkDeletePreviousData);

		final CheckBox chkSkipFirstLine = new CheckBox();
		chkSkipFirstLine.setBoxLabel("");
		chkSkipFirstLine.setFieldLabel("Ignorar primeira linha");
		fieldSetOptions.add(chkSkipFirstLine);

		final CheckBox chkIgnoreDuplicates = new CheckBox();
		chkIgnoreDuplicates.setBoxLabel("");
		chkIgnoreDuplicates.setFieldLabel("Ignorar registros duplicados");
		fieldSetOptions.add(chkIgnoreDuplicates);

		final Radio radioUtf = new Radio();
		radioUtf.setBoxLabel("UTF-8");
		radioUtf.setValue(true);
		final Radio radioLatin = new Radio();
		radioLatin.setBoxLabel("ISO-8859-1");
		final RadioGroup encodings = new RadioGroup();
		encodings.setFieldLabel("Codificação");
		encodings.add(radioUtf);
		encodings.add(radioLatin);
		fieldSetOptions.add(encodings);

		final SimpleComboBox<String> cboAddressColumn = new SimpleComboBox<String>();
		cboAddressColumn.setForceSelection(true);
		cboAddressColumn.setEditable(false);
		cboAddressColumn.setAllowBlank(false);
		cboAddressColumn.setTriggerAction(TriggerAction.ALL);
		cboAddressColumn.setFieldLabel("Coluna 'Ramal'");
		fieldSetOptions.add(cboAddressColumn);

		final SimpleComboBox<String> cboNameColumn = new SimpleComboBox<String>();
		cboNameColumn.setForceSelection(true);
		cboNameColumn.setEditable(false);
		cboNameColumn.setAllowBlank(false);
		cboNameColumn.setTriggerAction(TriggerAction.ALL);
		cboNameColumn.setFieldLabel("Coluna 'Usuário'");		
		fieldSetOptions.add(cboNameColumn);

		fieldSetOptions.setEnabled(false);
		form.add(fieldSetOptions);

		final FieldSet fieldSetImport = new FieldSet();
		FormLayout layout2 = new FormLayout();
		layout2.setLabelWidth(160);
		layout2.setDefaultWidth(150);
		fieldSetImport.setLayout(layout2);
		fieldSetImport.setHeadingHtml("Importar");
		final TextField<String> txtPassword = new TextField<String>();
		txtPassword.setFieldLabel("Senha");
		txtPassword.setPassword(true);
		txtPassword.setAllowBlank(false);
		fieldSetImport.add(txtPassword);
		final Button btnImport = new Button("Importar");
		fieldSetImport.add(btnImport);

		fieldSetImport.setEnabled(false);
		form.add(fieldSetImport);

		ListStore<ModelData> store = new ListStore<ModelData>();		
		ColumnModel cm = new ColumnModel(new ArrayList<ColumnConfig>());
		Grid<ModelData> grid = new Grid<ModelData>(store,cm);
		grid.getView().setEmptyText("Pré-visualização (até 100 registros)");
		cp.add(grid, new RowData(1.0, 1));

		Validator validator = new Validator() {			
			@Override
			public String validate(final Field<?> field, String value) {
				if (cboNameColumn.getRawValue().equals(cboAddressColumn.getRawValue())) {
					fieldSetImport.setEnabled(false);
					return "As colunas não podem ser iguais";
				}

				Scheduler.get().scheduleDeferred(new ScheduledCommand() {					
					@Override
					public void execute() {
						if (field == cboNameColumn) {
							if (!(cboAddressColumn.getErrorMessage() == null))
								cboAddressColumn.validate(false);
						}
						else {
							if (!(cboNameColumn.getErrorMessage() == null))
								cboNameColumn.validate(false);
						}
					}
				});

				if (cboAddressColumn.getErrorMessage() == null && cboNameColumn.getErrorMessage() == null)
					fieldSetImport.setEnabled(true);

				return null;
			}
		};
		cboNameColumn.setValidator(validator);
		cboAddressColumn.setValidator(validator);

		final Command cmdReset = new Command() {
			@Override
			public void execute() {
				labelFile.setHtml("");
				
				ListStore<ModelData> store = new ListStore<ModelData>();		
				ColumnModel cm = new ColumnModel(new ArrayList<ColumnConfig>());
				Grid<ModelData> grid = new Grid<ModelData>(store,cm);
				grid.getView().setEmptyText("Pré-visualização (até 100 registros)");
				cp.remove(cp.getWidget(1));
				cp.add(grid, new RowData(1.0, 1));
				cp.layout();
			}			
		};
		
		final Command cmd = new Command() {			
			@Override
			public void execute() {
				Multitone.svc.previewImportHandsets(radioUtf.getValue() ? "UTF-8" : "ISO-8859-1",
						chkSkipFirstLine.getValue(), new AsyncCallback<List<List<String>>>() {						
					@Override
					public void onSuccess(List<List<String>> result) {
						List<String> columns = result.get(0);
						List<String> comboColumnsModel = new ArrayList<String>();
						List<ColumnConfig> configs = new ArrayList<ColumnConfig>();
						for (int i = 0; i < columns.size(); i++) {
							String cname = "Coluna " + (i+1);
							comboColumnsModel.add(cname);

							configs.add(new ColumnConfig("c" + i, cname, 100));								
						}
						cboAddressColumn.removeAll();
						cboAddressColumn.add(comboColumnsModel);
						cboNameColumn.removeAll();
						cboNameColumn.add(comboColumnsModel);

						Scheduler.get().scheduleDeferred(new ScheduledCommand() {							
							@Override
							public void execute() {
								cboAddressColumn.validate(false);
								cboNameColumn.validate(false);
							}
						});

						fieldSetOptions.setEnabled(true);

						ListStore<ModelData> store = new ListStore<ModelData>();
						for (List<String> data : result) {
							BaseModel bm = new BaseModel();
							int c = 0;
							for (String s : data) {
								bm.set("c" + c++, s.replace("\"", ""));
							}
							store.add(bm);
						}

						Grid<ModelData> grid = new Grid<ModelData>(store, new ColumnModel(configs));
						grid.getView().setForceFit(true);
						grid.setBorders(true);
						grid.setStripeRows(true);
						grid.setColumnLines(true);
						Tools.disallowHideColumns(grid);		

						cp.remove(cp.getWidget(1));
						cp.add(grid, new RowData(1.0, 1));
						cp.layout();

					}

					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Pré-visualização", caught);
						cmdReset.execute();
					}
				});
			}
		};

		uploader.addOnStartUploadHandler(new OnStartUploaderHandler() {			
			@Override
			public void onStart(IUploader uploader) {
				fieldSetOptions.setEnabled(false);
				fieldSetImport.setEnabled(false);
			}
		});

		uploader.addOnFinishUploadHandler(new OnFinishUploaderHandler() {				
			@Override
			public void onFinish(IUploader uploader) {
				if (uploader.getStatus() == Status.SUCCESS) { 
					labelFile.setHtml("Arquivo '" + uploader.getFileInput().getFilenames().get(0) + "' enviado com sucesso (" + uploader.getServerMessage().getMessage().toUpperCase() + ")");
					fieldSetUpload.layout();
					cmd.execute();
				} else if (uploader.getStatus() == Status.ERROR) {
					cmdReset.execute();
				}
					
			}
		});

		encodings.addListener(Events.Change, new Listener<FieldEvent>() {
			@Override
			public void handleEvent(FieldEvent be) {
				cmd.execute();
			}			
		});

		chkSkipFirstLine.addListener(Events.Change, new Listener<FieldEvent>() {
			@Override
			public void handleEvent(FieldEvent be) {
				cmd.execute();
			}			
		});
		
		btnImport.addSelectionListener(new SelectionListener<ButtonEvent>() {			
			@Override
			public void componentSelected(ButtonEvent ce) {
				if (txtPassword.getValue().isEmpty())
					return;
				btnImport.setEnabled(false);
				Multitone.svc.importHandsets(chkDeletePreviousData.getValue(), 
						chkSkipFirstLine.getValue(),
						chkIgnoreDuplicates.getValue(),
						encodings.getValue().equals(radioUtf) ? "UTF-8" : "ISO-8859-1",
								cboAddressColumn.getSelectedIndex(), 
								cboNameColumn.getSelectedIndex(), 
								Tools.md5(txtPassword.getValue()), new AsyncCallback<String>() {

					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Importar", caught);
					}

					@Override
					public void onSuccess(String result) {
						MessageBox.info("Importação concluída", result, null);
						btnImport.setEnabled(true);
						txtPassword.clear();
						changed = true;
					}
				});

			}
		});

		add(cp);		
	}

}