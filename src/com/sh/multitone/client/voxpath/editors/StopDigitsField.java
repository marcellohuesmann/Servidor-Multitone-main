package com.sh.multitone.client.voxpath.editors;

import com.extjs.gxt.ui.client.widget.form.Field;
import com.extjs.gxt.ui.client.widget.form.TextField;
import com.extjs.gxt.ui.client.widget.form.Validator;

public class StopDigitsField extends TextField<String> {
	public StopDigitsField() {
		setAllowBlank(true);
		setFieldLabel("Interromper com dígitos");
		setMessageTarget("tooltip");
		setValidator(new Validator() {			
			@Override
			public String validate(Field<?> field, String value) {
				String digits = getValue();
				if (digits == null) return null;
				String valid = "@#*0123456789ABCD";
				for (char c : digits.toCharArray()) {
					if (!valid.contains(c + "")) {
						return "Caracteres válidos: " + valid;
					}
				}
				return null;
			}
		});
	}
	
	@Override
	public String getValue() {
		return super.getValue() == null ? "" : super.getValue();		
	}
}
