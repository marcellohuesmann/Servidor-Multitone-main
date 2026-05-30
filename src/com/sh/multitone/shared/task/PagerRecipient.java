package com.sh.multitone.shared.task;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.data.ModelData;

public class PagerRecipient implements Serializable {
	private static final long serialVersionUID = 1L;
	
	private int offset;
	private List<Integer> pagers = new ArrayList<Integer>();
	public PagerRecipient() { }
	
	public void setOffset(int offset) { this.offset = offset;}
	public int getOffset() {return offset;}
	public List<Integer> getPagers() {return pagers;}

	public ModelData toModel() {
		BaseModel m = new BaseModel();
		m.set("offset", offset);
		m.set("pagers", pagers);
		m.set("pr", this);
		return m;		
	}
	
	@SuppressWarnings("unchecked")
	public static PagerRecipient fromModel(ModelData m) {
		PagerRecipient pr = new PagerRecipient();		
		pr.setOffset((int) m.get("offset"));
		pr.getPagers().addAll( (List<Integer>) m.get("pagers"));		
		return pr;
	}
}
