package com.sh.multitone.client.admin;

import com.extjs.gxt.ui.client.binding.FormBinding;
import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.widget.Label;
import com.extjs.gxt.ui.client.widget.LayoutContainer;
import com.extjs.gxt.ui.client.widget.form.Field;
import com.extjs.gxt.ui.client.widget.form.FormPanel;
import com.extjs.gxt.ui.client.widget.form.FormPanel.LabelAlign;
import com.extjs.gxt.ui.client.widget.form.TextField;
import com.extjs.gxt.ui.client.widget.form.Validator;
import com.sh.multitone.client.Tools;

public class GraphPerformanceForm extends SettingsForm {
	private FormPanel form;
	public GraphPerformanceForm(final BaseModel settings) {
		super(settings);
//		setText("Gráfico de performance");
		
		LayoutContainer lc = new LayoutContainer();
		initComponent(lc);
		
		form = new FormPanel();
		form.setBorders(false);
		form.setBodyBorder(false);
		form.setHeaderVisible(false);
		Label title = new Label("Gráfico de performance");
		title.setStyleName("settings-title");
		form.add(title);
		form.setFieldWidth(300);
		form.setLabelAlign(LabelAlign.TOP);
		lc.add(form);

		final TextField<String> txtTimes = new TextField<String>();
		txtTimes.setName("performance.times");
		txtTimes.setAllowBlank(false);
		txtTimes.setFieldLabel("Informe os parâmetros de performance (em segundos e delimitados por vírgulas)");
		form.add(txtTimes);

		final TextField<String> txtFormatted = new TextField<String>();
		txtFormatted.setFieldLabel("Parâmetros de performance formatados (mm:ss)");
		txtFormatted.setReadOnly(true);
		form.add(txtFormatted);
		
		txtTimes.setValidator(new Validator() {			
			@Override
			public String validate(Field<?> field, String value) {
				String formatted = "";
				String[] times = txtTimes.getValue().split(",", -1);
				int last = -1;
				for (String t : times) {
					t = t.trim();
					try {
						int n = Integer.parseInt(t);
						if (n <= 0) {
							txtFormatted.setValue("Os valores devem ser positivos");
							return txtFormatted.getValue();
						} else if (last >= n) {
							txtFormatted.setValue("Os valores devem ser crescentes");
							return txtFormatted.getValue();
						}
						last = n;
						formatted += ", " + Tools.formatElapsedTime((long) n);
					} catch (Exception e) {
						txtFormatted.setValue("Os valores devem ser numéricos");
						return txtFormatted.getValue();
					}
				}
				
				txtFormatted.setValue(formatted.substring(2));
				return null;				
			}
		});
	
		FormBinding binding = new FormBinding(form);
		binding.autoBind();
		binding.bind(settings);
		form.isValid();		
	}
		

	@Override
	public boolean isValid() {
		if (!isRendered())
			return true;

		return form.isValid();
	}
}