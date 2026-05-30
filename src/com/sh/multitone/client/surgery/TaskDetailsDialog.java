package com.sh.multitone.client.surgery;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.core.XTemplate;
import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.util.Util;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.toolbar.ToolBar;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.User.UserRights;

public class TaskDetailsDialog extends Dialog {
	private XTemplate tpl;  
	private int id;
	public TaskDetailsDialog(ModelData modelData) {
		this.id = (Integer) modelData.get("id");
		setHeadingHtml(modelData.get("room") + " ⇨ " + modelData.get("name"));
		setButtons("");
		setAutoWidth(true);
		setAutoHeight(true);
		tpl = XTemplate.create(getTemplate());
		update(modelData);
		
		final Button cancelButton = new Button("Finalizar tarefa");
		cancelButton.addSelectionListener(new SelectionListener<ButtonEvent>() {			
			@Override
			public void componentSelected(ButtonEvent ce) {
				cancelButton.setEnabled(false);
				Multitone.svc.finishHandsetTask(id, new AsyncCallback<Void>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Falha ao finalizar tarefa", caught);
					}

					@Override
					public void onSuccess(Void result) {
						hide();
					}
				});
			}
		});
		ToolBar bar = new ToolBar();
		bar.setAlignment(HorizontalAlignment.CENTER);
		bar.add(cancelButton);
		if (Multitone.user.getUserRights() == UserRights.ADMIN) {
			setBottomComponent(bar);
		}
	}

	public void update(ModelData model) {
		removeAll();
		addText(tpl.applyTemplate(Util.getJsObject(model, 6))); 
		layout();	
	}			

	public int getTaskId() {
		return id;
	}

	private native String getTemplate() /*-{ 
    return [
	'<div class="monitem event">',
	    '<div class="montitle">',
		    '<span>Data:</span>',
		    '<span class="right">{t0_date}</span>',    
	    '</div>',
	    '<div class="moninner">',
		    '<table>',
		    	'<tr class="{[values.finished ? "finished" : "pending"]}">',
		    		'<th>Agente</td>',
		    		'<th>Ramal</td>',
		    		'<th>{confirmed}/{min_members}</td>',
		    		'<th class="center">Aceite</td>',
		    		'<th class="center">Atendimento</td>',
		    		'<th class="center">Finalização</td>',
		    	'</tr>',
			    '<tpl for="members">',
				    '<tr class="{[xindex % 2 === 0 ? "even" : "odd"]} {state}">',
				    	'<td>{staff_member}</td>',
					    '<td>{address}</td>',
					    '<tpl if="signal == false">',
					    '<td><img class="bullet" src="bullet-offline.png"/></td>',
					    '</tpl>',
					    '<tpl if="signal == true">',
					    '<td><img class="bullet" src="bullet-{state}.png"/></td>',
					    '</tpl>',
					    '<tpl for="steps">',
					    	'<td class="center">{elapsed}</td>',
					    '</tpl>',
				    '</tr>',
			    '</tpl>',
		    '</table>',
	    '</div>',
	    '<div class="montitle">',
		    '<span>Tempo:</span>',
		    '<span class="right">{elapsed_time}</span>',    
	    '</div>',
    '</div>', 		
    '<div class="x-clear"></div>'].join(""); 
  }-*/;
}