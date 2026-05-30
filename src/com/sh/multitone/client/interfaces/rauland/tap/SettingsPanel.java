package com.sh.multitone.client.interfaces.rauland.tap;

import java.util.ArrayList;
import java.util.List;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.binding.FormBinding;
import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.event.BaseEvent;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.LayoutContainer;
import com.extjs.gxt.ui.client.widget.MessageBox;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.form.AdapterField;
import com.extjs.gxt.ui.client.widget.form.Field;
import com.extjs.gxt.ui.client.widget.form.FieldSet;
import com.extjs.gxt.ui.client.widget.form.FormPanel;
import com.extjs.gxt.ui.client.widget.form.SpinnerField;
import com.extjs.gxt.ui.client.widget.form.TextField;
import com.extjs.gxt.ui.client.widget.form.Validator;
import com.extjs.gxt.ui.client.widget.layout.ColumnLayout;
import com.extjs.gxt.ui.client.widget.layout.FlowData;
import com.extjs.gxt.ui.client.widget.layout.FormData;
import com.extjs.gxt.ui.client.widget.layout.FormLayout;
import com.extjs.gxt.ui.client.widget.toolbar.ToolBar;
import com.google.gwt.i18n.client.NumberFormat;
import com.google.gwt.regexp.shared.MatchResult;
import com.google.gwt.regexp.shared.RegExp;
import com.google.gwt.user.client.Command;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;

public class SettingsPanel extends ContentPanel {
	private static final String MAX_MSG = "O valor máximo para o campo é ";
	private static final String MIN_MSG = "O valor mínimo para o campo é ";

	public SettingsPanel() {
		setHeaderVisible(false);
		
		final FormPanel form = new FormPanel();
		form.setBorders(false);
		form.setBodyBorder(false);
		form.setHeaderVisible(false);
		form.setLabelWidth(350);
		final FormBinding binding = new FormBinding(form);

		SpinnerField spnDelay = new SpinnerField();
		spnDelay.setIncrement(1);
		spnDelay.getPropertyEditor().setType(Integer.class);
		spnDelay.getPropertyEditor().setFormat(NumberFormat.getDecimalFormat());
		spnDelay.setMinValue(0);
		spnDelay.setMaxValue(30);
		spnDelay.getMessages().setMinText(MIN_MSG + 0);
		spnDelay.getMessages().setMaxText(MAX_MSG + 30);
		spnDelay.setName("tap.delay");
		spnDelay.setAllowBlank(false);
		spnDelay.setFieldLabel("Atraso para início do evento (segundos). 0=desabilitado");
		form.add(spnDelay, new FormData(50, -1));

		final TextField<String> txtPattern = new TextField<String>();
		txtPattern.setName("tap.pattern");
		txtPattern.setAllowBlank(false);
		txtPattern.setFieldLabel("Expressão regular TAP");
		form.add(txtPattern, new FormData("100%"));
				
		final Button rxWings = new Button("Alas");
		final Button rxWingsRooms = new Button("Alas/quartos");
		final Button rxWingsRoomsBeds = new Button("Alas/quartos/leitos");
		final Button rxWingsBeds = new Button("Alas/leitos");
		
		SelectionListener<ButtonEvent> listener = new SelectionListener<ButtonEvent>() {
			
			@Override
			public void componentSelected(final ButtonEvent ce) {
				List<String> args = new ArrayList<String>();
				args.add("wings");
				if (ce.getButton().equals(rxWingsRooms)) {
					args.add("rooms");
				} else if (ce.getButton().equals(rxWingsRoomsBeds)) {
					args.add("rooms");
					args.add("beds");
				} else if (ce.getButton().equals(rxWingsBeds)) {
					args.add("beds");
				}
				ce.getButton().setEnabled(false);
				Multitone.svc.generateRegExp(args, new AsyncCallback<String>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Falha ao gerar expressão regular", caught);
						ce.getButton().setEnabled(true);
					}

					@Override
					public void onSuccess(String result) {
						txtPattern.setValue(result);
						binding.getModel().set(txtPattern.getName(), result);						
						ce.getButton().setEnabled(true);
					}
				});
			}
		};
		
		LayoutContainer lc = new LayoutContainer(new ColumnLayout());
		lc.add(rxWings);
		lc.add(rxWingsRooms);
		lc.add(rxWingsRoomsBeds);
		lc.add(rxWingsBeds);
		AdapterField af = new AdapterField(lc);
		af.setFieldLabel("Gerar expressão regular");
		form.add(af, new FormData(400, -1));	
		
		final TextField<String> txtCancelPattern = Tools.createRegExpTextField("tap.cancelPattern", "Expressão regular para evento de cancelamento", false);
		form.add(txtCancelPattern);
		
		final Button testRegExp = new Button("Testar expressão regular contra os leitos e eventos cadastrados", new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(final ButtonEvent ce) {
				ce.getButton().setEnabled(false);
				Multitone.svc.simulTapExpression(txtPattern.getValue(), new AsyncCallback<Void>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Teste de expressão regular", caught);
						ce.getButton().setEnabled(true);
					}

					@Override
					public void onSuccess(Void arg0) {
						MessageBox.info("Teste de expressão regular", "Simulações executadas com sucesso", null);
						ce.getButton().setEnabled(true);
					}
				});
			}
		}); 
		form.add(testRegExp);
		
		rxWings.addSelectionListener(listener);
		rxWingsRooms.addSelectionListener(listener);
		rxWingsRoomsBeds.addSelectionListener(listener);
		rxWingsBeds.addSelectionListener(listener);		
		
		FieldSet fieldSetTest = new FieldSet();
		FormLayout layout = new FormLayout();
		fieldSetTest.setLayout(layout);
		fieldSetTest.setHeadingHtml("Teste");
		
		final TextField<String> txtPage = new TextField<String>();
		txtPage.setFieldLabel("Mensagem TAP");
		txtPage.setAllowBlank(false);
		fieldSetTest.add(txtPage);
		
		final TextField<String> txtWing = new TextField<String>();
		txtWing.setFieldLabel("Ala");
		txtWing.setReadOnly(true);
		fieldSetTest.add(txtWing);
		
		final TextField<String> txtRoom = new TextField<String>();
		txtRoom.setFieldLabel("Quarto");
		txtRoom.setReadOnly(true);
		fieldSetTest.add(txtRoom);

		final TextField<String> txtBed = new TextField<String>();
		txtBed.setFieldLabel("Leito");
		txtBed.setReadOnly(true);
		fieldSetTest.add(txtBed);
		
		final TextField<String> txtEvent = new TextField<String>();
		txtEvent.setFieldLabel("Evento");
		txtEvent.setReadOnly(true);
		fieldSetTest.add(txtEvent);
		
		final Button btnTest = new Button("Enviar mensagem TAP", new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(final ButtonEvent ce) {
				if (txtEvent.getValue().isEmpty())
					return;
				
				ce.getButton().setEnabled(false);
								
				Multitone.svc.testPage(txtPage.getValue(), new AsyncCallback<Void>() {					
					@Override
					public void onSuccess(Void result) {
						ce.getButton().setEnabled(true);
					}
					
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Enviar mensagem TAP", caught);
						ce.getButton().setEnabled(true);
					}
				});
			}			
		});
		
		fieldSetTest.add(btnTest);

		final Command cmd = new Command() {			
			@Override
			public void execute() {
				try {
					RegExp pattern = RegExp.compile(txtPattern.getValue());
					MatchResult result = pattern.exec(txtPage.getValue());
					if (result == null) {
						txtWing.setValue("Inválido");
						txtRoom.setValue("Inválido");
						txtBed.setValue("Inválido");
						txtEvent.setValue("Inválido");
						btnTest.setEnabled(false);
						
					} else if (result.getGroupCount() != 5) {
						txtWing.setValue("Inválido");
						txtRoom.setValue("Inválido");
						txtBed.setValue("Inválido");
						txtEvent.setValue("Inválido");
						btnTest.setEnabled(false);
						
						MessageBox.alert("Teste de expressão regular", "A expressão regular deve gerar 4 grupos de captura, na ordem: Ala, Quarto, Leito, Evento", null);
					} else {
						txtWing.setValue(result.getGroup(1));
						txtRoom.setValue(result.getGroup(2));
						txtBed.setValue(result.getGroup(3));
						txtEvent.setValue(result.getGroup(4));
						btnTest.setEnabled(true);
					}
					
				} catch (Exception e) {
					MessageBox.alert("Teste de expressão regular", "Não é uma expressão regular válida", null);
					btnTest.setEnabled(false);
				}
			}
		};
		txtPattern.setValidator(new Validator() {			
			@Override
			public String validate(Field<?> field, String value) {
				try {
					RegExp.compile(txtPattern.getValue());
					cmd.execute();
					return null;
				} catch (Exception e) {
					return "Não é uma expressão regular válida";
				}
			}
		});
		
		txtPage.addListener(Events.Change, new Listener<BaseEvent>() {
			@Override
			public void handleEvent(BaseEvent be) {
				cmd.execute();
			}
		});
		txtPage.addListener(Events.KeyUp, new Listener<BaseEvent>() {
			@Override
			public void handleEvent(BaseEvent be) {
				cmd.execute();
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

		add(form);
		add(fieldSetTest, new FlowData(10));
		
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