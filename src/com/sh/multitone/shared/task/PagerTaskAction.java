package com.sh.multitone.shared.task;

import java.util.ArrayList;
import java.util.List;

public class PagerTaskAction extends Action {
	private static final long serialVersionUID = 1L;
	private String format = "$e $rb";
	private List<PagerRecipient> recipients = new ArrayList<PagerRecipient>();

	public PagerTaskAction() { super(ActionTypes.PAGER); }
	public void setFormat(String format) { this.format = format; }
	public String getFormat() { return format; }
	public List<PagerRecipient> getRecipients() { return recipients; }
}
