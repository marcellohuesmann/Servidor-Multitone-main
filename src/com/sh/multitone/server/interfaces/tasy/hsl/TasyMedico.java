package com.sh.multitone.server.interfaces.tasy.hsl;

import java.io.Serializable;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class TasyMedico implements Serializable {
	private static final long serialVersionUID = 1L;
	public String nome_medico;
    public boolean principal;
	public int getId() {
		Pattern p = Pattern.compile(".*\\(CRM (\\d+).*");
		Matcher m = p.matcher(nome_medico);
		if (m.matches()) {
			return Integer.parseInt(m.group(1));
		}
		return 0;
	}	
}
