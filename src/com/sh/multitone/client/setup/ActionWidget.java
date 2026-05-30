package com.sh.multitone.client.setup;

import com.extjs.gxt.ui.client.event.IconButtonEvent;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.MessageBoxEvent;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.MessageBox;
import com.extjs.gxt.ui.client.widget.button.ToolButton;
import com.extjs.gxt.ui.client.widget.layout.CenterLayout;
import com.google.gwt.event.logical.shared.CloseEvent;
import com.google.gwt.event.logical.shared.CloseHandler;
import com.google.gwt.event.logical.shared.HasCloseHandlers;
import com.google.gwt.event.logical.shared.HasValueChangeHandlers;
import com.google.gwt.event.logical.shared.ValueChangeEvent;
import com.google.gwt.event.logical.shared.ValueChangeHandler;
import com.google.gwt.event.shared.EventBus;
import com.google.gwt.event.shared.GwtEvent;
import com.google.gwt.event.shared.HandlerRegistration;
import com.google.gwt.event.shared.SimpleEventBus;
import com.google.gwt.user.client.ui.Image;
import com.sh.multitone.shared.task.Action;

public class ActionWidget extends ContentPanel implements HasCloseHandlers<Action>, HasValueChangeHandlers<Action> {
	private EventBus bus = new SimpleEventBus();
	private Image img;
	private ToolButton btnDelete;
	public ActionWidget(final Action action) {
		addStyleName("action-widget");
		addStyleName("framed-whitebg");
		addStyleName("small-header");		
		setFrame(true);
		setSize(200,100);
		setLayout(new CenterLayout());
		setHeadingHtml(action.getName());
		
		btnDelete = new ToolButton("x-tool-close");
		btnDelete.setTitle("Excluir");
		final ToolButton btnEdit = new ToolButton("x-tool-gear");
		btnEdit.setTitle("Alterar");
		getHeader().addTool(btnEdit);
		getHeader().addTool(btnDelete);
		img = new Image();
		switch (action.getType()) {
		case EMAIL:
			break;
		case FS_CALL:
			break;
		case PAGER:
			img.setUrl(SetupPanel.images.pagersIcon().getSafeUri());
			break;
		case RAULAND_EVENT:
			break;
		case SL_SMS:
			img.setUrl(SetupPanel.images.messagesIcon().getSafeUri());
			break;
		case SL_TASK:
			img.setUrl(SetupPanel.images.handsetsIcon().getSafeUri());
			break;
		case SL_TEXTCALL:
			break;
		default:
			break;		
		}
		img.setStyleName("action-type-icon");
		add(img);
		
		SelectionListener<IconButtonEvent> listener = new SelectionListener<IconButtonEvent>() {  
			@Override  
			public void componentSelected(IconButtonEvent ce) {
				if (ce.getSource() == btnDelete) {
					MessageBox.confirm("Excluir ação", "Confirma a exclusão da ação selecionada?", new Listener<MessageBoxEvent>() {						
						@Override
						public void handleEvent(MessageBoxEvent be) {
							if (!be.getButtonClicked().getItemId().equals(Dialog.YES)) return;
							CloseEvent.fire(ActionWidget.this, action);
						}
					});
				} else {
					ValueChangeEvent.fire(ActionWidget.this, action);
				}
			}  
		};
		btnDelete.addSelectionListener(listener);
		btnEdit.addSelectionListener(listener);
	}
	
	public void setAllowDelete(boolean allow) {
		btnDelete.setVisible(allow);
	}

	@Override
	public void fireEvent(GwtEvent<?> event) {
	    bus.fireEvent(event);
	}
	
	@Override
	public HandlerRegistration addCloseHandler(CloseHandler<Action> handler) {
		return bus.addHandler(CloseEvent.getType(), handler);
	}

	@Override
	public HandlerRegistration addValueChangeHandler(ValueChangeHandler<Action> handler) {
		return bus.addHandler(ValueChangeEvent.getType(), handler);
	}	
}
