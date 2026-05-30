package com.sh.multitone.shared;

import com.extjs.gxt.ui.client.data.BaseModel;

public class Asset extends BaseModel {
	private static final long serialVersionUID = 1L;

	public Asset() { setTagId(0); setTag(0); }
	
	public void setAssetId(int id) { set("id_asset", id); }
	public int getAssetId() { return get("id_asset"); }
	public void setAsset(String asset) { set("asset", asset); }
	public String getAsset() { return get("asset"); }
	public void setCode(String code) { set("code", code); }
	public String getCode() { return get("code"); }
	public void setRemarks(String desc) { set("remarks", desc); }
	public String getRemarks() { return get("remarks"); }
	public void setTagId(int tagId) { set("centrak_tag_id", tagId); }
	public int getTagId() { return get("centrak_tag_id"); }
	public void setTag(int tag) { set("tag", tag); }
	public int getTag() { return get("tag"); }
	public void setLocation(String location) { set("location", location); }
	public String getLocation() { return get("location"); }
}
