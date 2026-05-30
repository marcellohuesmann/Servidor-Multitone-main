package com.sh.multitone.upgrade.oldstruct;

import java.util.List;

import com.extjs.gxt.ui.client.data.BaseModel;

public class TapStep extends BaseModel {
	private static final long serialVersionUID = 1L;
	public void setIdTapStep(int i) {set("id_tap_step", i);}
	public int getIdTapStep() {return get("id_tap_step");}
	public void setOffset(int i) {set("offset", i);}
	public int getOffset() {return get("offset");}
	public void setPagerList(List<Integer> list) {set("pager_list", list);}
	public List<Integer> getPagerList() {return get("pager_list");}
	public void setPagerAddresses(List<String> list) {set("pager_addresses", list);}
	public List<String> getPagerAddresses() {return get("pager_addresses");}
}
