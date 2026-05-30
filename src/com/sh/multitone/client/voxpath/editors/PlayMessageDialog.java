package com.sh.multitone.client.voxpath.editors;

import com.sh.multitone.shared.voxpath.PlayMessage;

public class PlayMessageDialog extends AppStateDialog {
	private MessageWidget msg;
	public PlayMessageDialog(PlayMessage state) {
		super(state);
		msg = new MessageWidget(state.getMsg());
		add(msg);
	}

	@Override
	public void commit() {
		msg.commit();
	}

	@Override
	public boolean isValid() {
		return msg.isValid();
	}

}
