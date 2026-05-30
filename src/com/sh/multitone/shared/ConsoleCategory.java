package com.sh.multitone.shared;

import java.io.Serializable;

public class ConsoleCategory implements Serializable {
	private static final long serialVersionUID = 1L;
	
	private String category;
	private int categoryId;
	private int timeout;
	
	public ConsoleCategory() { }
	
	public String getCategory() { return category; }
	public void setCategory(String category) { this.category = category; }
	public int getCategoryId() {  return categoryId; }
	public void setCategoryId(int categoryId) {  this.categoryId = categoryId; }
	public int getTimeout() {  return timeout; }
	public void setTimeout(int timeout) { this.timeout = timeout; }
	
}
