package com.sh.multitone.client.voxpath;

import com.extjs.gxt.ui.client.widget.form.Field;
import com.extjs.gxt.ui.client.widget.form.TextField;
import com.extjs.gxt.ui.client.widget.form.Validator;
import com.sh.multitone.shared.voxpath.TimeRange;

public class TimeField extends TextField<String> {
	private TimeRange tr = new TimeRange();
	
	public TimeField() {
		setValidator(new Validator() {			
			@Override
			public String validate(Field<?> field, String value) {
				if (tr.parseTimeRange(getValue())) return null;
				return "Formatos válidos: 9-18, 9:00-18:00 ou 9:00:00-18:00:00";
			}
		});
		setAutoValidate(true);
	}
		
	public TimeRange getTimeRange() { return tr; }
}
