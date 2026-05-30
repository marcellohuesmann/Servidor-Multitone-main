package com.sh.multitone.client.transport;

import com.extjs.gxt.ui.client.widget.toolbar.PagingToolBar;

public class ComboPagingToolbar extends PagingToolBar {
	public ComboPagingToolbar(int pageSize) {
		super(pageSize);
		getItem(3).setVisible(false); 	// "Página"
		getItem(9).setVisible(false);	// Separator
		getItem(10).setVisible(false);	// Refresh
		PagingToolBarMessages msgs = getMessages();
		msgs.setDisplayMsg("Exibindo {0}-{1} de {2}");
		msgs.setBeforePageText("P.");
		setMessages(msgs);
	}	
}