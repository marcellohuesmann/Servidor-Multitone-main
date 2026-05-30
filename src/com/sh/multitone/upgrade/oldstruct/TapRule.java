package com.sh.multitone.upgrade.oldstruct;

import java.util.List;

import com.extjs.gxt.ui.client.data.BaseModel;

public class TapRule extends BaseModel {
	private static final long serialVersionUID = 1L;
	public void setIdTapRule(int i) {set("id_tap_rule", i);}
	public int getIdTapRule() {return get("id_tap_rule");}
	public void setTapRule(String s) {set("tap_rule",s);}
	public String getTapRule() {return get("tap_rule");}	
	public void setFormat(String s) {set("format",s);}
	public String getFormat() {return get("format");}
	public void setFormatCancel(String s) {set("format_cancel",s);}
	public String getFormatCancel() {return get("format_cancel");}
	public void setSteps(String s) {set("steps",s);}
	public String getSteps() {return get("steps");}
	public void setStepList(List<TapStep> list) {set("step_list", list);}
	public List<TapStep> getStepList() {return get("step_list");}
	public void setCancelList(List<Integer> list) {set("cancel_list", list);}
	public List<Integer> getCancelList() {return get("cancel_list");}
	public void setCancelAddresses(List<String> list) {set("cancel_addresses", list);}
	public List<String> getCancelAddresses() {return get("cancel_addresses");}
}
