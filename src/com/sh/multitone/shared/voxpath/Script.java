package com.sh.multitone.shared.voxpath;


public class Script extends AppState {
	
	private static final long serialVersionUID = 1L;

	private String code;
	
	public Script() {
		super(StateTypes.SCRIPT);
		code = "";
	}
		
	public void setCode(String s) {code = s;}
	public String getCode() {return code;}
	
}