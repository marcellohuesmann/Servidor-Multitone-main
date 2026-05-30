package com.sh.multitone.client.interfaces.spectralink;

import java.util.List;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.MessageBox;
import com.extjs.gxt.ui.client.widget.ProgressBar;
import com.extjs.gxt.ui.client.widget.form.TextArea;
import com.google.gwt.core.client.Scheduler;
import com.google.gwt.core.client.Scheduler.ScheduledCommand;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.BroadcastGroup;
import com.sh.multitone.shared.HandsetRecord;

public class UpdateGroupsDialog extends Dialog {
	private List<HandsetRecord> handsets;
	private List<BroadcastGroup> groups;
	private ProgressBar pbar = new ProgressBar();
	private TextArea text = new TextArea();
	private int index = 0;
	private boolean cancel = false;
	private int intErrors = 0;
	public UpdateGroupsDialog(List<HandsetRecord> extensions, List<BroadcastGroup> groups) {
		this.handsets = extensions;
		this.groups = groups;
		setHeadingText("Atualizar grupos");
		setModal(true);
		setClosable(false);
		setButtonAlign(HorizontalAlignment.CENTER);
		setButtons(Dialog.CANCEL);
		setHideOnButtonClick(true);
		getButtonById(Dialog.CANCEL).addSelectionListener(new SelectionListener<ButtonEvent>() {			
			@Override
			public void componentSelected(ButtonEvent ce) {
				cancel = true;
			}
		});
		text.setReadOnly(true);
		text.setWidth("100%");
		text.setHeight("100%");
		add(text);
		add(pbar);
		
		setSize(300,300);
		
		Scheduler.get().scheduleDeferred(new ScheduledCommand() {			
			@Override
			public void execute() {
				text.setHeight(text.getOffsetHeight() - pbar.getHeight());
				nextHandset();
			}
		});
	}
	
	private void addProgressText(String s) {
		String oldText = text.getValue();
		if (oldText == null)
			oldText = "";
		text.setValue(oldText + s);
		text.getElement().setScrollTop(text.getElement().getScrollHeight());
	}
	
	private void reportResult(String message) {
		if (!message.startsWith("OK"))
			intErrors++;
		addProgressText(message + "\n");
		index++;
		double percent = (double) index / handsets.size();
		pbar.updateProgress(percent, (int) (percent * 100) + "% concluído");
	}
	
	private void nextHandset() {
		if (cancel)
			return;
		else if (index == handsets.size()) {
			addProgressText("Concluído.");
			setButtons(Dialog.CLOSE);
			if (intErrors > 0) {
				MessageBox.alert("Atualizar grupos", (intErrors == 1 ? 
						"1 ramal móvel não foi atualizado" :
						intErrors + " ramais móveis não foram atualizados") +
							" com os grupos selecionados.<br>" +
						"Certifique-se que os ramais estão na área de cobertura.<br>" + 
						"Em alguns modelos, a configuração de grupos de broadcast só é possível através do software: " +
						"<a target=\"blank\" href=\"http://support.spectralink.com/search/node/Spectralink%20Handset%20Management\">Spectralink Handset Management</a>.", null);
			}
			return;
		}
		HandsetRecord handset = handsets.get(index);	
		addProgressText("Atualizando: " + handset.getAddress() + "...\t");		
		Multitone.svc.updateGroup(handsets.get(index), groups, new AsyncCallback<String>() {
			@Override
			public void onFailure(Throwable caught) {
				String message = Tools.handleExceptionSilent("Atualizar grupos", caught);				
				if (message != null) {
					reportResult(message);
					nextHandset();
				}
			}

			@Override
			public void onSuccess(String result) {
				reportResult(result);
				nextHandset();
			}
		});
	}
	
} 