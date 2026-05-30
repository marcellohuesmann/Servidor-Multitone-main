/*
 * Sencha GXT 2.3.0 - Sencha for GWT
 * Copyright(c) 2007-2013, Sencha, Inc.
 * licensing@sencha.com
 * 
 * http://www.sencha.com/products/gxt/license/
 */
package com.sh.multitone.shared;

import java.io.Serializable;

import com.extjs.gxt.ui.client.data.BaseTreeModel;

public class TreeFolder extends BaseTreeModel implements Serializable {

	private static final long serialVersionUID = 1L;
	private static int ID = 0;

	public TreeFolder() {
		set("id", ID++);
	}

	public TreeFolder(String name) {
		set("id", ID++);
		set("name", name);
	}

	public TreeFolder(String name, BaseTreeModel[] children) {
		this(name);
		for (int i = 0; i < children.length; i++) {
			add(children[i]);
		}
	}

	public Integer getId() {
		return (Integer) get("id");
	}

	public String getName() {
		return (String) get("name");
	}

	public String toString() {
		return getName();
	}

}
