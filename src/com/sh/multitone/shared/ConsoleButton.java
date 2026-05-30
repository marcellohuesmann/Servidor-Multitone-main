package com.sh.multitone.shared;

import java.io.Serializable;

import com.extjs.gxt.ui.client.data.BaseTreeModel;
import com.extjs.gxt.ui.client.data.ModelData;

public class ConsoleButton implements Serializable {
	private static final long serialVersionUID = 1L;
	
	private String label;
	private String value;
	private int roomId;
	private int bedId;
	
	public ConsoleButton() { }
	
	public ConsoleButton(ConsoleButton other) {
		label = other.label;
		value = other.value;
		roomId = other.roomId;
		bedId = other.bedId;
	}
	
	public String getLabel() { return label; }
	public void setLabel(String label) { this.label = label; }
	public String getValue() { return value; }
	public void setValue(String value) { this.value = value; }
	public int getRoomId() { return roomId; }
	public void setRoomId(int roomId) { this.roomId = roomId; }
	public int getBedId() { return bedId; }
	public void setBedId(int bedId) { this.bedId = bedId; }
	public void setModel(ModelData m) {
		Integer id = m.get("id");		
		if (id == null) return;
		
		if ("r".equals(m.get("type"))) {
			value = getDialString(m, false);
			if (value == null) return;
			label = getLabel(m, false);
			roomId = id;
			bedId = 0;
		} else if ("".equals(m.get("type"))) {
			value = getDialString(m, true);
			if (value == null) return;
			label = getLabel(m, true);
			bedId = id;
			roomId = 0;
		}
	}
	public boolean isValid() { return value != null && (roomId != 0 || bedId != 0); }
	
	private String getDialString(ModelData m, boolean bed) {
		try { 
			BaseTreeModel btm = (BaseTreeModel) m;
			if (bed) {
				return btm.getParent().getParent().get("r5_ext") + "*" + 
						btm.getParent().get("r5_ext") + "*" + 
						btm.get("r5_ext");
			} else {
				return  
						btm.getParent().get("r5_ext") + "*" + 
						btm.get("r5_ext");
			}
		} catch (Exception e) { return null; }
	}

	private String getLabel(ModelData m, boolean bed) {
		try { 
			BaseTreeModel btm = (BaseTreeModel) m;
			if (bed) {
				return btm.getParent().get("name") + ":" + 
						btm.get("name");
			} else {
				return btm.get("name");
			}
		} catch (Exception e) { return null; }
	}

	private String getLocation(ModelData m, boolean bed) {
		try { 
			BaseTreeModel btm = (BaseTreeModel) m;
			if (bed) {
				return 	btm.getParent().getParent().getParent().get("name") + "-" +
						btm.getParent().getParent().get("name") + "-" +
						btm.getParent().get("name") + ":" + 
						btm.get("name");
			} else {
				return btm.getParent().getParent().get("name") + "-" +
						btm.getParent().get("name") + "-" +
						btm.get("name");
			}
		} catch (Exception e) { return null; }
	}

	private ModelData findModel(BaseTreeModel locations, String type, int id) {
		for (ModelData building : locations.getChildren()) {
			String t = building.get("type");
			if (t == null) continue;
			if (type.equals(t)) {
				Integer i = building.get("id");
				if (i == null) continue;
				if (id == i) return building;
			} else if (building instanceof BaseTreeModel) {
				ModelData child = findModel((BaseTreeModel) building, type, id);
				if (child != null) return child;
			}
		}
		return null;
	}
	
	public String getLocation(BaseTreeModel locations) {
		ModelData model = null;
		if (roomId != 0) {
			if (null != (model = findModel(locations, "r", roomId))) {
				return getLocation(model, false);
			}
		} else if (bedId != 0) {
			if (null != (model = findModel(locations, "", bedId))) {
				return getLocation(model, true);
			}
		}
		return null;
	}

	public void clear() {
		roomId = bedId = 0;
		value = label = null;
	}
}
