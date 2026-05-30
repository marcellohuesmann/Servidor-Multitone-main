package com.sh.multitone.client.setup;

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
import com.sh.multitone.shared.StaffMember.StaffDevices;

public class StaffImportDialog extends Dialog {
	public boolean changed;
	
	private class MyUploadStatus extends BaseUploadStatus {
		@Override
		public void setError(String error) {
			setStatus(Status.ERROR);
			error = error.replaceAll("\\\\n", "<br>");
			error = error.substring(error.indexOf(':')+1).trim();
			Tools.handleException("Erro ao enviar arquivo", new MetaException(error));
		}				
	}
		
	public StaffImportDialog() {
		setHeadingText("Importar dados da equipe");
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
		uploader.setServletPath(uploader.getServletPath() + "?type=import_staff");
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

		final CheckBox chkDeletePreviousData = Tools.createCheckBox(null, "Excluir dados existentes");
		fieldSetOptions.add(chkDeletePreviousData);

		final CheckBox chkSkipFirstLine = Tools.createCheckBox(null, "Ignorar primeira linha");
		fieldSetOptions.add(chkSkipFirstLine);

		final CheckBox chkIgnoreDuplicates = Tools.createCheckBox(null, "Ignorar registros duplicados");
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

		
		final List<SimpleComboBox<String>> cbos = new ArrayList<SimpleComboBox<String>>();

		final SimpleComboBox<String> cboNameColumn = Tools.createComboBox("Coluna 'Nome'", null, false);
		final SimpleComboBox<String> cboRemarksColumn = Tools.createComboBox("Coluna 'Observações'", null, true);
		cboRemarksColumn.setEmptyText("Não importar");
		cbos.add(cboNameColumn);
		cbos.add(cboRemarksColumn);
				
		final List<StaffDevices> staffDevices = new ArrayList<StaffDevices>();
		final List<String> columns = new ArrayList<String>();
		for (StaffDevices sd : StaffDevices.values()) {
			switch (sd) {
			case CARD:
				if (!Multitone.session.isRfid()) continue;
				columns.add(sd.desc);
				break;
			case PAGER:
				if (!Multitone.session.isTapTransmitter()) continue;
				columns.add(sd.desc);
				break;
			case REGISTRATION:
				if (!Multitone.session.hasHandset() && !Multitone.session.isFreeswitch()) continue;
				columns.add(sd.desc);
				break;
			default:
				continue;			
			}
			staffDevices.add(sd);
		}
		
		for (StaffDevices sd : staffDevices) {
			SimpleComboBox<String> cbo = Tools.createStringComboBox("Coluna '" + sd.desc + "'", null, true);
			cbo.setEmptyText("Não importar");
			if (columns.size() == 1) {
				cbo.setAllowBlank(false);
				cbo.setEmptyText(null);
			}			
			cbo.setData("sd", sd);
			cbos.add(cbo);
		}
		
		fieldSetOptions.setEnabled(false);
		form.add(fieldSetOptions);

		final FieldSet fieldSetImport = new FieldSet();
		FormLayout layout2 = new FormLayout();
		layout2.setLabelWidth(160);
		layout2.setDefaultWidth(150);
		fieldSetImport.setLayout(layout2);
		fieldSetImport.setHeadingHtml("Importar");
		final TextField<String> txtPassword = Tools.createTextField(null, "Senha", false, true);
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
				for (SimpleComboBox<String> cbo : cbos) {
					if (cbo == field)
						continue;
					if (field.getRawValue().equals(cbo.getRawValue())) {
						fieldSetImport.setEnabled(false);
						return "As colunas não podem ser iguais";
					}
				}

				Scheduler.get().scheduleDeferred(new ScheduledCommand() {					
					@Override
					public void execute() {
						for (SimpleComboBox<String> cbo : cbos) {
							if (cbo == field) continue;
							if (cbo.getErrorMessage() != null) cbo.validate(false);
						}
					}
				});

				boolean combosFine = true;
				for (SimpleComboBox<String> cbo : cbos) {
					if (cbo.getErrorMessage() != null) {
						combosFine = false;
						break;
					}
				}		
				fieldSetImport.setEnabled(combosFine);

				return null;
			}
		};
		
		for (SimpleComboBox<String> c : cbos) {
			c.setValidator(validator);
			fieldSetOptions.add(c);
		}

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
				Multitone.svc.previewImportStaffMembers(radioUtf.getValue() ? "UTF-8" : "ISO-8859-1", chkSkipFirstLine.getValue(), new AsyncCallback<List<List<String>>>() {						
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
						for (SimpleComboBox<String> c : cbos) {
							c.removeAll();
							if (c.getAllowBlank()) {
								c.add("Não importar");
								c.setRawValue("Não importar");
							}
							c.add(comboColumnsModel);
						}

						Scheduler.get().scheduleDeferred(new ScheduledCommand() {							
							@Override
							public void execute() {
								for (SimpleComboBox<String> c : cbos) {
									c.validate(false);
								}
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
				if (txtPassword.getValue().isEmpty()) return;				
				int regCol = -1;
				int pagerCol = -1;
				int cardCol = -1;
				int count = 0;
				for (SimpleComboBox<String> c : cbos) {
					StaffDevices sd = c.getData("sd");
					String v = c.getSimpleValue();
					if (sd == null) continue;
					switch (sd) {
					case CARD:
						if (v != null && !v.isEmpty()) count++;
						cardCol = c.getSelectedIndex() == -1 ? -1 : c.getSelectedIndex();
						if (c.getAllowBlank()) cardCol--;
						break;
					case PAGER:
						if (v != null && !v.isEmpty()) count++;
						pagerCol = c.getSelectedIndex() == -1 ? -1 : c.getSelectedIndex();
						if (c.getAllowBlank()) pagerCol--;
						break;
					case REGISTRATION:
						if (v != null && !v.isEmpty()) count++;
						regCol = c.getSelectedIndex() == -1 ? -1 : c.getSelectedIndex();
						if (c.getAllowBlank()) regCol--;
						break;
					default:
						break;					
					}
				}
				
				if (count == 0) {
					MessageBox.info("Não é possível importar", "Selecione ao menos uma das colunas: " + 
							columns.toString().replaceAll("\\[|\\]", "") , null);
					return;
				}
				
				btnImport.setEnabled(false);
				Multitone.svc.importStaffMembers(chkDeletePreviousData.getValue(), 
						chkSkipFirstLine.getValue(),
						chkIgnoreDuplicates.getValue(),
						encodings.getValue().equals(radioUtf) ? "UTF-8" : "ISO-8859-1",
								cboNameColumn.getSelectedIndex(),
								cboRemarksColumn.getSelectedIndex() == - 1 ? -1 : cboRemarksColumn.getSelectedIndex() - 1,
								regCol,
								cardCol,
								pagerCol,
								Tools.md5(txtPassword.getValue()), new AsyncCallback<String>() {

					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Importar", caught);
						btnImport.setEnabled(true);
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