package com.sh.multitone.client.surgery;

import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.widget.Composite;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.Label;
import com.extjs.gxt.ui.client.widget.LayoutContainer;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.form.Field;
import com.extjs.gxt.ui.client.widget.form.FormPanel;
import com.extjs.gxt.ui.client.widget.form.TextField;
import com.extjs.gxt.ui.client.widget.form.Validator;
import com.extjs.gxt.ui.client.widget.layout.HBoxLayout;
import com.extjs.gxt.ui.client.widget.layout.HBoxLayout.HBoxLayoutAlign;
import com.extjs.gxt.ui.client.widget.layout.HBoxLayoutData;
import com.google.gwt.core.client.Scheduler;
import com.google.gwt.i18n.client.DateTimeFormat;
import com.google.gwt.user.client.Command;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.DateInterval;

public class TestDialog extends Dialog {

	private static final DateTimeFormat DTF_SOURCE = DateTimeFormat.getFormat("yyyy-MM-dd'T'HH:mm:ss");
	private static final DateTimeFormat DTF_FIELD = DateTimeFormat.getFormat("dd/MM/yyyy HH:mm:ss");

	private class DateIntervalField extends Composite {
		private TextField<String> txtStart;
		private TextField<String> txtEnd;

		public DateIntervalField(DateInterval interval) {
			txtStart = Tools.createTextField(null, "Início", false, false);
			txtEnd = Tools.createTextField(null, "Término", false, false);
			if (interval != null) {
				txtStart.setValue(DTF_FIELD.format(DTF_SOURCE.parse(interval.getStartDate())));
				txtEnd.setValue(DTF_FIELD.format(DTF_SOURCE.parse(interval.getEndDate())));
			}
			txtStart.setWidth(120);
			txtEnd.setWidth(120);
			txtStart.setEmptyText("dd/mm/aaaa hh:mm:ss");
			txtEnd.setEmptyText("dd/mm/aaaa hh:mm:ss");
			txtStart.setAutoValidate(true);
			txtEnd.setAutoValidate(true);
			final Validator validator = new Validator() {				
				@Override
				public String validate(Field<?> field, String value) {
					try {
						if (field == txtStart) {
							DTF_FIELD.parse(value);
							DTF_FIELD.parse(txtEnd.getValue());
						} else {
							DTF_FIELD.parse(txtStart.getValue());
							DTF_FIELD.parse(value);
						}

						final TextField<String> toCheck = field == txtStart ? txtEnd : txtStart;
						Scheduler.get().scheduleDeferred(new Command() {							
							@Override
							public void execute() {
								toCheck.validate();
							}
						});

						return null;
					} catch (Exception e) {
						return e.getMessage();
					}
				}
			};
			txtStart.setValidator(validator);
			txtEnd.setValidator(validator);
			Label arrow = new Label("➡");
			arrow.addStyleName("surgery-dialog-arrow");
			LayoutContainer container = new LayoutContainer();
			HBoxLayout layout = new HBoxLayout();
			HBoxLayoutData data = new HBoxLayoutData();
			data.setFlex(1);
			layout.setHBoxLayoutAlign(HBoxLayoutAlign.MIDDLE);
			container.setLayout(layout);
			container.add(txtStart);			
			container.add(arrow, data);
			container.add(txtEnd);

			initComponent(container);
		}

		public String getStartValue() {
			return DTF_SOURCE.format(DTF_FIELD.parse(txtStart.getValue()));
		}

		public String getEndValue() {
			return DTF_SOURCE.format(DTF_FIELD.parse(txtEnd.getValue()));
		}

	}

	private DateIntervalField dtf0;
	private DateIntervalField dtf1;
	private String selection;

	public TestDialog(DateInterval current, DateInterval cleaning) {
		dtf0 = new DateIntervalField(current);
		dtf1 = new DateIntervalField(cleaning);

		FormPanel form = new FormPanel();
		form.setHeaderVisible(false);
		form.add(dtf0);
		form.add(dtf1);

		setHeadingHtml("TEST");
		setButtons("");
		add(form);

		final Button btn1 = new Button("CURRENT");
		final Button btn2 = new Button("CLEANING");
		final Button btn3 = new Button("BOTH");


		SelectionListener<ButtonEvent> listener = new SelectionListener<ButtonEvent>() {			
			@Override
			public void componentSelected(ButtonEvent ce) {
				selection = ce.getButton().getHtml();
				hide();
			}
		};

		btn1.addSelectionListener(listener);
		btn2.addSelectionListener(listener);
		btn3.addSelectionListener(listener);

		addButton(btn1);
		addButton(btn2);
		addButton(btn3);

	}

	public DateInterval getCurrentInterval() { return new DateInterval(dtf0.getStartValue(), dtf0.getEndValue()); } 
	public DateInterval getCleaningInterval() { return new DateInterval(dtf1.getStartValue(), dtf1.getEndValue()); }
	public String getSelection() { return selection; }

}
