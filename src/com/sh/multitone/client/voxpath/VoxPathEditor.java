package com.sh.multitone.client.voxpath;

import com.extjs.gxt.ui.client.Style.ButtonScale;
import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.Style.IconAlign;
import com.extjs.gxt.ui.client.Style.Scroll;
import com.extjs.gxt.ui.client.event.BaseEvent;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.MenuEvent;
import com.extjs.gxt.ui.client.event.MessageBoxEvent;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.util.IconHelper;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.MessageBox;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.button.ToggleButton;
import com.extjs.gxt.ui.client.widget.menu.Menu;
import com.extjs.gxt.ui.client.widget.menu.MenuItem;
import com.extjs.gxt.ui.client.widget.toolbar.SeparatorToolItem;
import com.extjs.gxt.ui.client.widget.toolbar.ToolBar;
import com.google.gwt.event.logical.shared.HasValueChangeHandlers;
import com.google.gwt.event.logical.shared.ValueChangeEvent;
import com.google.gwt.event.logical.shared.ValueChangeHandler;
import com.google.gwt.event.shared.EventBus;
import com.google.gwt.event.shared.GwtEvent;
import com.google.gwt.event.shared.HandlerRegistration;
import com.google.gwt.event.shared.SimpleEventBus;
import com.google.gwt.user.client.Command;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.client.draw2d.Canvas;
import com.sh.multitone.client.draw2d.ShapeDblClickEvent;
import com.sh.multitone.client.draw2d.ShapeDblClickedEventHandler;
import com.sh.multitone.client.draw2d.ShapeRenamedEvent;
import com.sh.multitone.client.draw2d.ShapeRenamedEventHandler;
import com.sh.multitone.client.voxpath.editors.AcdDialog;
import com.sh.multitone.client.voxpath.editors.AppStateDialog;
import com.sh.multitone.client.voxpath.editors.MultiDigitDialog;
import com.sh.multitone.client.voxpath.editors.PlayMessageDialog;
import com.sh.multitone.client.voxpath.editors.RecordMessageDialog;
import com.sh.multitone.client.voxpath.editors.ScriptDialog;
import com.sh.multitone.client.voxpath.editors.TimeCheckDialog;
import com.sh.multitone.client.voxpath.editors.TransferDialog;
import com.sh.multitone.client.voxpath.editors.VoiceMenuDialog;
import com.sh.multitone.shared.voxpath.Acd;
import com.sh.multitone.shared.voxpath.App;
import com.sh.multitone.shared.voxpath.AppState;
import com.sh.multitone.shared.voxpath.AppState.StateTypes;
import com.sh.multitone.shared.voxpath.MultiDigit;
import com.sh.multitone.shared.voxpath.PlayMessage;
import com.sh.multitone.shared.voxpath.RecordMessage;
import com.sh.multitone.shared.voxpath.Script;
import com.sh.multitone.shared.voxpath.Start;
import com.sh.multitone.shared.voxpath.TimeCheck;
import com.sh.multitone.shared.voxpath.Transfer;
import com.sh.multitone.shared.voxpath.VoiceMenu;

public class VoxPathEditor extends ContentPanel implements ShapeDblClickedEventHandler, ShapeRenamedEventHandler, HasValueChangeHandlers<App> {
	private ToolBar bar = new ToolBar();
	private Canvas canvas = new Canvas();
	private EventBus bus = new SimpleEventBus();
	private App app;

	private static String msgPath;
	
	public VoxPathEditor() {
		
		addStyleName("framed-whitebg");
		setHeadingHtml("Selecione uma aplicação");
		setFrame(true);
		setScrollMode(Scroll.AUTO);			
		
		canvas.addShapeDblClickedHandler(this);
		canvas.addShapeRenamedHandler(this);		
		add(canvas);
		bar.setAlignment(HorizontalAlignment.CENTER);

		final Button btnSave = createToolbarButton("Salvar", "save.png");
		final Button btnProp = createToolbarButton("Propriedades", "properties.png");
		final Button btnVariables = createToolbarButton("Variáveis", "variables.png");
		final Button btnSchedule = createToolbarButton("Horários", "schedule.png");
		btnSchedule.setVisible(false);
		final ToggleButton btnGrid = new ToggleButton("Alinhar ao grid", IconHelper.create("voxpath/snap-to-grid.png", 32, 32));
		btnGrid.toggle(true);
		btnGrid.setIconAlign(IconAlign.TOP);
		btnGrid.setScale(ButtonScale.LARGE);
		
		final Menu menuZoom = new Menu();
		final MenuItem zoomIn = new MenuItem();
		zoomIn.setText("Zoom +");
		zoomIn.setIcon(IconHelper.create("voxpath/zoom_in.png", 16, 16));
		final MenuItem zoomOut = new MenuItem();
		zoomOut.setText("Zoom -");
		zoomOut.setIcon(IconHelper.create("voxpath/zoom_out.png", 16, 16));
		final MenuItem zoomReset = new MenuItem();
		zoomReset.setText("Zoom 1:1");
		zoomReset.setIcon(IconHelper.create("voxpath/zoom_reset.png", 16, 16));		
		SelectionListener<MenuEvent> zoomListener = new SelectionListener<MenuEvent>() {
			@Override
			public void componentSelected(MenuEvent ce) {
				if (ce.getItem() == zoomIn) {
					canvas.zoomIn();
				} else if (ce.getItem() == zoomOut) {
					canvas.zoomOut();
				} else if (ce.getItem() == zoomReset) {
					canvas.zoomReset();
				}
			}
		};
		zoomIn.addSelectionListener(zoomListener);
		zoomOut.addSelectionListener(zoomListener);
		zoomReset.addSelectionListener(zoomListener);
		
		menuZoom.add(zoomIn);
		menuZoom.add(zoomOut);
		menuZoom.add(zoomReset);		
		Button btnZoom = createToolbarButton("Zoom", "zoom.png");
		btnZoom.setMenu(menuZoom);
		
		SelectionListener<ButtonEvent> listener = new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(ButtonEvent ce) {
				if (ce.getSource() == btnGrid) {
					canvas.setSnapToGrid(btnGrid.isPressed());
				} else if (ce.getSource() == btnSave) {
					saveAndExecuteCommand(ce.getButton(), null);
				} else if (ce.getSource() == btnProp) {
					final AppDialog d = new AppDialog(app);
					if (!VoxPathPanel.readOnly) {
						d.getButtonById(Dialog.OK).addSelectionListener(new SelectionListener<ButtonEvent>() {
							@Override
							public void componentSelected(ButtonEvent ce) {
								app.setHangupScript(d.getHangupScript());
								app.setHangupScriptEnabled(d.isHangupScriptEnabled());
								app.setMessagePath(d.getPath());
								app.setName(d.getAppName());
								setHeadingHtml(app.getName());
							}
						});
					}
					d.show();
				} else if (ce.getSource() == btnVariables) {
					final VariablesDialog d = new VariablesDialog(app);
					if (!VoxPathPanel.readOnly) {
						d.getButtonById(Dialog.OK).addSelectionListener(new SelectionListener<ButtonEvent>() {						
							@Override
							public void componentSelected(ButtonEvent ce) {
								app.getVars().clear();
								app.getVars().putAll(d.getVars());
							}
						});
					}
					d.show();
				} else if (ce.getSource() == btnSchedule) {
					final ScheduleDialog d = new ScheduleDialog();
					d.show();
				}
			}
		};

		btnSave.addSelectionListener(listener);
		btnProp.addSelectionListener(listener);
		btnVariables.addSelectionListener(listener);
		btnSchedule.addSelectionListener(listener);
		btnGrid.addSelectionListener(listener);
		
		if (VoxPathPanel.readOnly) {
			bar.add(btnProp);
			bar.add(btnVariables);
			bar.add(btnSchedule);
		} else {
			bar.add(btnSave);
			bar.add(new SeparatorToolItem());
			bar.add(btnProp);
			bar.add(btnVariables);
			bar.add(btnSchedule);
			bar.add(new SeparatorToolItem());
			for (final StateTypes st : StateTypes.values()) { 
				if (st == StateTypes.START) continue;
				if (st == StateTypes.TIME_CHECK) continue;
				if (st == StateTypes.ACD) continue;
				if (st == StateTypes.TRANSFER) continue;
				Button b = createToolbarButton(st.desc, st.name().toLowerCase() + ".png");
				b.addSelectionListener(new SelectionListener<ButtonEvent>() {				
					@Override
					public void componentSelected(ButtonEvent ce) {
						canvas.addState(st);
					}
				});
				bar.add(b);
			}		
			bar.add(new SeparatorToolItem());
			bar.add(btnGrid);
			bar.add(btnZoom);
		}
		bar.setEnabled(false);
		setTopComponent(bar);		
	}

	private Button createToolbarButton(String text, String icon) {
		Button b = new Button(text, IconHelper.create("voxpath/" + icon, 32, 32));
		b.setIconAlign(IconAlign.TOP);
		b.setScale(ButtonScale.LARGE);
		return b;
	}
	
	private void saveAndExecuteCommand(final Button button, final Command cmd) {
		Multitone.voxpath.saveApplication(canvas.commitChanges(), new AsyncCallback<Integer>() {
			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Falha ao salvar aplicação", caught);
				if (button != null) button.setEnabled(true);
			}

			@Override
			public void onSuccess(Integer result) {
				app.setId(result);
				ValueChangeEvent.fire(VoxPathEditor.this, VoxPathEditor.this.app);				
				if (button != null) button.setEnabled(true);
				if (cmd != null) cmd.execute();
			}
		});
		
	}
	public void load(final App app) {
		final Command loadApplication = new Command() {				
			@Override
			public void execute() {				
				if (app == null) {
					canvas.newDocument();
					setHeadingHtml("Selecione uma aplicação");
					msgPath = "";
				} else {
					if (app.getId() == 0) {
						app.getStates().add(new Start());
					}
					canvas.loadApp(app);
					setHeadingHtml(app.getName());
					msgPath = app.getMessagePath();
				}
				bar.setEnabled(app != null);
				VoxPathEditor.this.app = app;
				if (VoxPathPanel.readOnly) canvas.setReadOnly();
			}
		};
		
		if (this.app == null || app == null || this.app.getId() == app.getId() || VoxPathPanel.readOnly) {
			loadApplication.execute();
			return;
		}
		
		Multitone.voxpath.hasApplicationChanged(canvas.commitChanges(), new AsyncCallback<Boolean>() {
			@Override
			public void onFailure(Throwable caught) {
				Tools.handleException("Erro ao verificar alterações da aplicação", caught);
			}
			
			@Override
			public void onSuccess(Boolean result) {
				if (result == false) {
					loadApplication.execute();
					return;
				}
				MessageBox.confirm(VoxPathEditor.this.app.getName(), "As alterações não foram salvas.<br>Salvar as alterações?", new Listener<MessageBoxEvent>() {						
					@Override
					public void handleEvent(MessageBoxEvent be) {
						if (be.getButtonClicked() == be.getDialog().getButtonById(Dialog.YES)) {
							saveAndExecuteCommand(null, loadApplication);
						} else {
							loadApplication.execute();
						}
					}
				});
			}
			
		});
	}
	
	@Override
	public void onShapeDblClicked(final ShapeDblClickEvent event) {
		final AppState state = event.getState();

		final AppStateDialog d;
		switch (state.getType()) {
		case ACD:
			d = new AcdDialog((Acd) state);
			break;
		case MENU:
			d = new VoiceMenuDialog((VoiceMenu) state);
			break;
		case MESSAGE:
			d = new PlayMessageDialog((PlayMessage) state);
			break;
		case MULTI_DIGIT:
			d = new MultiDigitDialog((MultiDigit) state);
			break;
		case RECORD:
			d = new RecordMessageDialog((RecordMessage) state);
			break;
		case SCRIPT:
			d = new ScriptDialog((Script) state);
			break;
		case TIME_CHECK:
			d = new TimeCheckDialog((TimeCheck) state);
			break;
		case TRANSFER:
			d = new TransferDialog((Transfer) state);
			break;
		default:
			return;
		
		}
		
		d.addListener(Events.Hide, new Listener<BaseEvent>() {
			@Override
			public void handleEvent(BaseEvent be) {
				if (d.hasConnectorsChanged()) canvas.rebuildConnections(state);
			}
		});
		d.show();
	}

	@Override
	public void onShapeRenamed(ShapeRenamedEvent event) {
		String newName = event.getNewName().trim();
		AppState state = event.getState();
		
		if (newName.isEmpty()) {
			MessageBox.alert("Erro ao renomear", "O nome é obrigatório", null);
			state.getShape().setLabel(state.getName());
			return;
		}
		
		for (AppState s : app.getStates()) {
			if (state == s) continue;
			if (newName.equals(s.getName())) {
				MessageBox.alert("Erro ao renomear", "O nome de cada ação deve ser único na aplicação", null);
				state.getShape().setLabel(state.getName());
				return;
			}
		}
		state.setName(newName);
	}

	@Override
	public void fireEvent(GwtEvent<?> event) {
		bus.fireEvent(event);
	}

	@Override
	public HandlerRegistration addValueChangeHandler(ValueChangeHandler<App> handler) {
		return bus.addHandler(ValueChangeEvent.getType(), handler);
	}

	public static String getMsgPath() {
		if (msgPath == null) return "";
		if (!msgPath.endsWith("/")) return msgPath + "/";
		return msgPath;
	}
}
