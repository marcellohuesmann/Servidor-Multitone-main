package com.sh.multitone.shared;

import java.io.Serializable;

public class GridColumns implements Serializable {
	
	private static final long serialVersionUID = 1L;

	private String id;
	private int index;
	private boolean hidden;
	public GridColumns() { }
	public String getId() { return id; }
	public void setId(String id) { this.id = id; }
	public int getIndex() { return index; }
	public void setIndex(int index) { this.index = index; }
	public boolean isHidden() { return hidden; }
	public void setHidden(boolean hidden) { this.hidden = hidden; }
}
