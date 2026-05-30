package com.sh.multitone.shared;
import com.extjs.gxt.ui.client.data.BaseModel;

public class Building extends BaseModel {
	private static final long serialVersionUID = 1L;

	public enum BedSetup {
		ROOT("root", null, null, null, null, null, null),
		BUILDING("b", "buildings", "id_building", "building", "unidade", "a", "building.png"),
		WING("w", "wings", "id_wing", "wing", "ala", "a", "wing.png"),
		ROOM("r", "rooms", "id_room", "room", "quarto", "o", "room.png"),
		BED("", "beds", "id_bed", "bed", "leito", "o", "bed.png");
		public final String type;
		public final String table;
		public final String pk;
		public final String field;
		public final String label;
		public final String gender;
		public final String icon;
		BedSetup(String type, String table, String pk, String field, String label, String gender, String icon) {
			this.type = type;
			this.table = table;
			this.pk = pk;
			this.field = field;
			this.label = label;
			this.gender = gender;
			this.icon = icon;
		}
		public static BedSetup fromType(String type) {
			for (BedSetup bs : values()) {
				if (bs.type.equals(type)) {
					return bs;
				}
			}
			return null;
		}
	}
	
	public void setIdBuilding(int i) {set("id_building", i);}
	public int getIdBuilding() {return get("id_building");}
	public void setBuilding(String s) {set("building", s);}
	public String getBuilding() {return get("building");}
	public void setWingsCount(int i) {set("wings_count", i);}
	public int getWingsCount() {return get("wings_count");}
	public int getRoomsCount() {return get("rooms_count");}
	public void setRoomsCount(int i) {set("rooms_count", i);}
	public int getBedsCount() {return get("beds_count");}
	public void setBedsCount(int i) {set("beds_count", i);}
	
}
