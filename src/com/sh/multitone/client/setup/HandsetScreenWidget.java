package com.sh.multitone.client.setup;

import java.util.ArrayList;
import java.util.List;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.Style.SelectionMode;
import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.event.BaseEvent;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.ComponentEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.SelectionChangedEvent;
import com.extjs.gxt.ui.client.event.SelectionChangedListener;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.event.SliderEvent;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.ListView;
import com.extjs.gxt.ui.client.widget.ListViewSelectionModel;
import com.extjs.gxt.ui.client.widget.Slider;
import com.extjs.gxt.ui.client.widget.Window;
import com.extjs.gxt.ui.client.widget.button.ToggleButton;
import com.extjs.gxt.ui.client.widget.form.ComboBox;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.extjs.gxt.ui.client.widget.layout.VBoxLayout;
import com.extjs.gxt.ui.client.widget.layout.VBoxLayout.VBoxLayoutAlign;
import com.extjs.gxt.ui.client.widget.layout.VBoxLayoutData;
import com.google.gwt.core.client.GWT;
import com.google.gwt.core.client.Scheduler;
import com.google.gwt.event.dom.client.ChangeEvent;
import com.google.gwt.event.dom.client.ChangeHandler;
import com.google.gwt.event.dom.client.ClickEvent;
import com.google.gwt.event.dom.client.ClickHandler;
import com.google.gwt.event.dom.client.HasClickHandlers;
import com.google.gwt.event.logical.shared.ValueChangeEvent;
import com.google.gwt.event.logical.shared.ValueChangeHandler;
import com.google.gwt.event.shared.HandlerRegistration;
import com.google.gwt.user.client.Command;
import com.google.gwt.user.client.Element;
import com.google.gwt.user.client.ui.CheckBox;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.Image;
import com.google.gwt.user.client.ui.Label;
import com.google.gwt.user.client.ui.TextBox;
import com.google.gwt.user.client.ui.UIObject;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.KeyValueModel;
import com.sh.multitone.shared.task.HandsetScreen;

@SuppressWarnings("deprecation")
public class HandsetScreenWidget extends FlowPanel {

	public interface ScreenEditListener {
		public void requestTest(HandsetScreenWidget wmsf);
	}

	public enum DisplayModes {
		BLACK_WHITE(0x01,"black", "white"),
		BLACK_RED(0x02,"black", "red"),
		BLACK_YELLOW(0x03,"black", "yellow"),
		BLACK_BLUE(0x04,"black", "blue"),
		BLACK_GREY(0x05,"black", "grey"),
		BLACK_GREEN(0x06,"black", "#00ff00"),
		WHITE_BLACK(0x07,"white", "black"),
		WHITE_RED(0x08,"white", "red"),
		WHITE_YELLOW(0x09,"white", "yellow"),
		WHITE_BLUE(0x0A,"white", "blue"),
		WHITE_GREY(0x0B,"white", "grey"),
		WHITE_GREEN(0x0C,"white", "#00ff00");
		public final int nibble;
		public final String color;
		public final String background;
		DisplayModes(int nibble, String color, String background) {
			this.nibble = nibble;
			this.color = color;
			this.background = background;
		}
		public static List<ModelData> getModels() {
			List<ModelData> models = new ArrayList<ModelData>();
			for (DisplayModes dm : values()) {
				BaseModel m = new BaseModel();
				m.set("nibble", dm.nibble);
				m.set("color", dm.color);
				m.set("background", dm.background);
				models.add(m);
			}
			return models;
		}

		public static DisplayModes fromNibble(int color) {
			for (DisplayModes dm : values()) {
				if (dm.nibble == color) return dm;
			}
			return null;
		}
	}

	public static final int _ALERT_TONE1 = 0x1;
	public static final int _ALERT_TONE2 = 0x2;
	public static final int _ALERT_TONE3 = 0x3;
	public static final int _ALERT_TONE4 = 0x4;
	public static final int _ALERT_TONE5 = 0x5;
	public static final int _ALERT_TONE6 = 0x6;
	public static final int _ALERT_TONE7 = 0x7;
	public static final int _ALERT_TONE8 = 0x8;
	public static final int _ALERT_TONE9 = 0x9;
	public static final int _ALERT_VIBRATE = 0xb;
	
	public enum AlertTones {
		ALERT_TONE1(_ALERT_TONE1, "Toque 1"),
		ALERT_TONE2(_ALERT_TONE2, "Toque 2"),
		ALERT_TONE3(_ALERT_TONE3, "Toque 3"),
		ALERT_TONE4(_ALERT_TONE4, "Toque 4"),
		ALERT_TONE5(_ALERT_TONE5, "Toque 5"),
		ALERT_TONE6(_ALERT_TONE6, "Toque 6"),
		ALERT_TONE7(_ALERT_TONE7, "Toque 7"),
		ALERT_TONE8(_ALERT_TONE8, "Toque 8"),
		ALERT_TONE9(_ALERT_TONE9, "Toque 9"),
		ALERT_VIBRATE(_ALERT_VIBRATE, "Alarme");
//		ALERT_KEY(Spectralink.ALERT_KEY, "Click"),
//		ALERT_BEEP(Spectralink.ALERT_BEEP, "Bip"),
//		ALERT_ACCEPT(Spectralink.ALERT_ACCEPT, "OK"),
//		ALERT_ERROR(Spectralink.ALERT_ERROR, "Erro");

		final int tone;
		final String desc;
		AlertTones(int tone, String desc) { this.tone = tone; this.desc = desc; }

		public static List<KeyValueModel> getModels() {
			List<KeyValueModel> models = new ArrayList<KeyValueModel>();
			for (AlertTones t: values()) {
				models.add(new KeyValueModel(t.tone, t.desc));
			}
			return models;
		}

		public static AlertTones fromTone(int tone) {
			for (AlertTones t : values()) {
				if (t.tone == tone) return t;
			}
			return null;
		}

	}
	
	private class AlertSetup extends Window {
		public AlertSetup(final HandsetScreen HandsetScreen) {
			 addStyleName("headerless-border");
			setBodyBorder(false);			
			setBorders(false);
			setClosable(false);
			setAutoHide(true);
			setModal(true);
			setResizable(false);
			setMinWidth(60);
			setAutoWidth(true);
			setHeight(HandsetScreenWidget.this.getOffsetHeight());			
			VBoxLayout layout = new VBoxLayout(VBoxLayoutAlign.CENTER);
			setLayout(layout);

			ListStore<KeyValueModel> toneStore = new ListStore<KeyValueModel>();
			toneStore.add(AlertTones.getModels());
			final ComboBox<KeyValueModel> tones = Tools.createComboBox(null, null, false, toneStore);
			tones.setValue(toneStore.findModel("id", HandsetScreen.getAlertTone()));
			tones.addSelectionChangedListener(new SelectionChangedListener<KeyValueModel>() {
				@Override
				public void selectionChanged(SelectionChangedEvent<KeyValueModel> se) {
					HandsetScreen.setAlertTone(se.getSelectedItem().getKey());
				}
			});
			
			final Listener<BaseEvent> listener = new Listener<BaseEvent>() {
				@Override
				public void handleEvent(BaseEvent be) {
					if (be.getType().equals(Events.Expand)) {
						setAutoHide(false);
					} else if (be.getType().equals(Events.Collapse)){
						setAutoHide(true);
					}  
				}				
			};			
			tones.addListener(Events.Expand, listener);
			tones.addListener(Events.Collapse, listener);
			tones.setWidth(70);
			
			final Slider volume = new Slider() {
				@Override
				protected String onFormatValue(int value) {
					return value == 0 ? "Silencioso" : (int) (value / 10. * 100) + "%";
				}
				@Override
				protected void onBlur(ComponentEvent ce) {
					super.onBlur(ce);
					AlertSetup.this.focus();
					setAutoHide(true);
				}
			};
			volume.setVertical(true);
			volume.setMinValue(0);
			volume.setMaxValue(10);			
			volume.setIncrement(1);
			volume.setValue(Math.min(HandsetScreen.getAlertVolume(), 10), false);
			volume.addListener(Events.Change, new Listener<SliderEvent>() {
				@Override
				public void handleEvent(SliderEvent be) {
					HandsetScreen.setAlertVolume(volume.getValue());
				}
			});
			// FIXME: slider screws up window's autohide
			
			final ToggleButton vibrate = new ToggleButton("Vibrar");
			vibrate.toggle(HandsetScreen.isVibrate());
			vibrate.setWidth("100%");
			vibrate.addSelectionListener(new SelectionListener<ButtonEvent>() {				
				@Override
				public void componentSelected(ButtonEvent ce) {
					HandsetScreen.setVibrate(vibrate.isPressed());
				}
			});

			VBoxLayoutData data = new VBoxLayoutData(0, 0, 3, 0);
			add(tones, data);
			data = new VBoxLayoutData(0, 0, 3, 0);
			data.setFlex(1);
			add(volume, data);
			add(vibrate);
		}
	}

	private class DisplaySetup extends Dialog {
		private int icon;
		private int color;
		public DisplaySetup(final HandsetScreen HandsetScreen) {
			setHeadingHtml("Selecione o tipo de exibição");
			setBodyBorder(false);			
			setBorders(false);
			setAutoHide(true);
			setModal(true);
			setResizable(false);
			setWidth(450);
			setHeight(400);
			setLayout(new FitLayout());
			setButtonAlign(HorizontalAlignment.CENTER);
			setHideOnButtonClick(true);
			setButtons(Dialog.OKCANCEL);
			final ListStore<ModelData> store = new ListStore<ModelData>();
			store.add(DisplayModes.getModels());

			store.add(new KeyValueModel(0x01, "msf_01.png"));
			store.add(new KeyValueModel(0x02, "msf_02.png"));
			store.add(new KeyValueModel(0x03, "msf_03.png"));
			store.add(new KeyValueModel(0x04, "msf_04.png"));
			store.add(new KeyValueModel(0x05, "msf_05.png"));
			store.add(new KeyValueModel(0x06, "msf_06.png"));
			store.add(new KeyValueModel(0x07, "msf_07.png"));
			store.add(new KeyValueModel(0x08, "msf_08.png"));
			store.add(new KeyValueModel(0x09, "msf_09.png"));
			store.add(new KeyValueModel(0x0a, "msf_0a.png"));
			store.add(new KeyValueModel(0x0b, "msf_0b.png"));
			store.add(new KeyValueModel(0x0c, "msf_0c.png"));
			store.add(new KeyValueModel(0x0d, "msf_0d.png"));
			store.add(new KeyValueModel(0x0e, "msf_0e.png"));
			store.add(new KeyValueModel(0x0f, "msf_0f.png"));
			store.add(new KeyValueModel(0x10, "msf_10.png"));
			store.add(new KeyValueModel(0x11, "msf_11.png"));
			store.add(new KeyValueModel(0x12, "msf_12.png"));
			store.add(new KeyValueModel(0x13, "msf_13.png"));

			store.add(new KeyValueModel(0x40, "msf_40.png"));
			store.add(new KeyValueModel(0x41, "msf_41.png"));
			store.add(new KeyValueModel(0x42, "msf_42.png"));
			store.add(new KeyValueModel(0x43, "msf_43.png"));
			store.add(new KeyValueModel(0x44, "msf_44.png"));
			store.add(new KeyValueModel(0x45, "msf_45.png"));

			store.add(new KeyValueModel(0x60, "msf_60.png"));
			store.add(new KeyValueModel(0x61, "msf_61.png"));
			store.add(new KeyValueModel(0x62, "msf_62.png"));
			store.add(new KeyValueModel(0x63, "msf_63.png"));
			store.add(new KeyValueModel(0x64, "msf_64.png"));
			store.add(new KeyValueModel(0x65, "msf_65.png"));
			store.add(new KeyValueModel(0x66, "msf_66.png"));
			store.add(new KeyValueModel(0x67, "msf_67.png"));
			store.add(new KeyValueModel(0x68, "msf_68.png"));
			store.add(new KeyValueModel(0x69, "msf_69.png"));
			store.add(new KeyValueModel(0x6a, "msf_6a.png"));
			store.add(new KeyValueModel(0x6b, "msf_6b.png"));
			store.add(new KeyValueModel(0x6c, "msf_6c.png"));

			store.add(new KeyValueModel(0x80, "msf_80.png"));
			store.add(new KeyValueModel(0x81, "msf_81.png"));

			final ListView<ModelData> view = new ListView<ModelData>();			
			view.setStore(store);
			view.setTemplate(getTemplate(GWT.getHostPageBaseURL()));
			view.setItemSelector("div.thumb-wrap");
			final ListViewSelectionModel<ModelData> sm = new ListViewSelectionModel<ModelData>();
			sm.setSelectionMode(SelectionMode.SINGLE);
			sm.addSelectionChangedListener(new SelectionChangedListener<ModelData>() {				
				@Override
				public void selectionChanged(SelectionChangedEvent<ModelData> se) {
					ModelData model = se.getSelectedItem();
					if (model == null) return;
					if (model instanceof KeyValueModel) {
						icon = (Integer) model.get("id");
						color = 0;
					} else {
						icon = 0;
						color = (Integer) model.get("nibble");
					}					
				}
			});
			view.setSelectionModel(sm);
			view.addListener(Events.Render, new Listener<ComponentEvent>() {
				@Override
				public void handleEvent(ComponentEvent be) {
					ModelData current = store.findModel("id", HandsetScreen.getIcon());
					if (current == null) current = store.findModel("nibble", HandsetScreen.getColor());
					if (current != null) sm.select(false, current);
					Scheduler.get().scheduleDeferred(new Command() {

						@Override
						public void execute() {
							ModelData model = sm.getSelectedItem();
							if (model == null) return;
							Element e = view.getElement(store.indexOf(model));
							view.getElement().setScrollTop(e.getOffsetTop());
						}
					});
				}
			});

			add(view);			
		}

		public int getSelectedColor() { return color; }
		public int getSelectedIcon() { return icon; }

		private native String getTemplate(String base) /*-{ 
		     return ['<tpl for=".">', 
		     '<div class="thumb-wrap">',
		     '<div class="thumb">',
		     '<tpl if="typeof(value) !== &quot;undefined&quot;">', 
		     	'<img src="' + base + 'sl_icons/{value}">',
		     '</tpl>',  
		     '<tpl if="typeof(background) !== &quot;undefined&quot;">',
		     	'<span style="color: {color}; background: {background};">Sem ícone</span>',
		     '</tpl>',
		      '</div>',
		     '</div>', 
		     '</tpl>', 
		     '<div class="x-clear"></div>'].join(""); 		      
		}-*/;  
	}

	private class ClickableFlowPanel extends FlowPanel implements HasClickHandlers {
		@Override
		public HandlerRegistration addClickHandler(ClickHandler handler) {
			return addDomHandler(handler, ClickEvent.getType());
		}
	}

	private HandsetScreen handsetScreen;
	private Image icon;
	private TextBox text;
	private Label left;
	private Label right;
	private ClickableFlowPanel display;
	private String baseClass;
	private Image sound;
	private Label volume;
	private ScreenEditListener listener;
	private CheckBox enabled;
	
	public HandsetScreenWidget(final HandsetScreen handsetScreen, final ScreenEditListener listener) {
		this.handsetScreen = handsetScreen;		
		setStyleName("msf");
		
		display = new ClickableFlowPanel();
		display.setTitle("Alterar exibição");
		baseClass = "display" + (listener == null ? "" : " editable");
		display.setStyleName(baseClass);
		add(display);

		icon = new Image();
		icon.setStyleName("icon");
		display.add(icon);

		sound = new Image();
		sound.setStyleName("sound");
		volume = new Label();
		volume.setStyleName("volume noselect");
		display.add(sound);
		final FlowPanel volumeContainer = new FlowPanel();
		volumeContainer.setStyleName("volume-container");
		volumeContainer.add(volume);
		display.add(volumeContainer);		
		if (listener != null) {
			sound.addStyleName("editable");
			sound.addClickHandler(new ClickHandler() {				
				@Override
				public void onClick(ClickEvent event) {
					AlertSetup alertSetup = new AlertSetup(handsetScreen);
					UIObject relative = HandsetScreenWidget.this;
					alertSetup.setPosition(relative.getAbsoluteLeft() + relative.getOffsetWidth(), relative.getAbsoluteTop());
					alertSetup.addListener(Events.Hide, new Listener<ComponentEvent>() {
						@Override
						public void handleEvent(ComponentEvent be) {
							render();							
						}						
					});
					alertSetup.show();
					event.stopPropagation();
				}
			});

			final Image test = new Image("test.png");
			test.setStyleName("test");
			test.setTitle("Testar");
			test.addClickHandler(new ClickHandler() {				
				@Override
				public void onClick(ClickEvent event) {
					listener.requestTest(HandsetScreenWidget.this);
					event.stopPropagation();
				}
			});
			display.add(test);

			display.addClickHandler(new ClickHandler() {				
				@Override
				public void onClick(ClickEvent event) {
					final DisplaySetup displaySetup = new DisplaySetup(handsetScreen);
					displaySetup.getButtonById(Dialog.OK).addSelectionListener(new SelectionListener<ButtonEvent>() {
						@Override
						public void componentSelected(ButtonEvent ce) {
							handsetScreen.setIcon(displaySetup.getSelectedIcon());
							handsetScreen.setColor(displaySetup.getSelectedColor());
							render();
						}
					});
					displaySetup.show();
				}
			});
			
			

		}

		text = new TextBox();
		text.setTitle("Alterar texto");
		text.setStyleName("text");
		text.addClickHandler(new ClickHandler() {			
			@Override
			public void onClick(ClickEvent event) {
				event.stopPropagation();
			}
		});
		text.addChangeHandler(new ChangeHandler() {			
			@Override
			public void onChange(ChangeEvent arg0) {
				handsetScreen.setText(text.getValue());
			}
		});
		text.setReadOnly(listener == null);
		display.add(text);

		Image buttons = new Image("sl_icons/msf_buttons.png");
		buttons.setStyleName("buttons");
		display.add(buttons);

		left = new Label();
		left.setStyleName("left");
		display.add(left);

		right = new Label();
		right.setStyleName("right");
		display.add(right);

		enabled = new CheckBox();
		enabled.addClickHandler(new ClickHandler() {			
			@Override
			public void onClick(ClickEvent event) {
				event.stopPropagation();
			}
		});
		enabled.addValueChangeHandler(new ValueChangeHandler<Boolean>() {			
			@Override
			public void onValueChange(ValueChangeEvent<Boolean> event) {
				handsetScreen.setEnabled(event.getValue());
				enabled.setTitle(event.getValue() ? "Mensagem habilitada" : "Mensagem desabilitada");
			}
		});
		display.add(enabled);
		enabled.setTitle(handsetScreen.isEnabled() ? "Mensagem habilitada" : "Mensagem desabilitada");
		enabled.setVisible(handsetScreen.getResponses() == 0);
				
		render();
	}


	public void render() {
		if (handsetScreen.getIcon() != 0) {
			String hex = Integer.toHexString(handsetScreen.getIcon());
			if (hex.length() == 1) hex = "0" + hex;
			icon.setUrl("sl_icons/msf_" + hex + ".png");
			display.setStyleName(baseClass + " icon");
		} else {
			DisplayModes dm = DisplayModes.fromNibble(handsetScreen.getColor());
			display.setStyleName(baseClass + " no-icon " + dm.name().toLowerCase());
		}
		sound.setUrl("sl_icons/" + 
				(handsetScreen.getAlertVolume() == 0 ? "nosound" : "sound") +
				(handsetScreen.isVibrate() ? "-vibrate" : "") +
				".png");
		int vol = Math.min(handsetScreen.getAlertVolume(), 10);
		int percent = (int) (vol/10.*100);
		String tooltip = AlertTones.fromTone(handsetScreen.getAlertTone()).desc + "\n" +
				(handsetScreen.getAlertVolume() == 0 ? "Silencioso\n" : percent + "%\n") +
				(handsetScreen.isVibrate() ? "Vibrar" : "");					
		sound.setTitle(tooltip);
		volume.setText(handsetScreen.getAlertVolume() == 0 ? "" : percent + "");
		text.setText(handsetScreen.getText());
		
		if (handsetScreen.getResponses() == HandsetScreen.R_ACCEPT + HandsetScreen.R_REJECT) {
			left.setText("Aceito");
			right.setText("Rejeitado");
		} else {
			right.setText("Sair");
			switch (handsetScreen.getResponses()) {
			case HandsetScreen.R_ACCEPT:
				left.setText("Aceito");
				break;
			case HandsetScreen.R_START:
				left.setText("Iniciado");
				break;
			case HandsetScreen.R_FINISH:
				left.setText("Feito");
				break;
			default:
				left.setText("Apagar");
				break;
			}
		}
		enabled.setValue(handsetScreen.isEnabled());
	}

	public HandsetScreen getScreen() {return handsetScreen;}
	
	public ScreenEditListener getListener() { return listener; }

	public void setCheckboxVisible(boolean visible) { enabled.setVisible(visible); } 

}