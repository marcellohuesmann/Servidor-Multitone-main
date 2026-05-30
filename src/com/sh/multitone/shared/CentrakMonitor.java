package com.sh.multitone.shared;

import com.extjs.gxt.ui.client.data.BaseModel;

public class CentrakMonitor extends BaseModel {
			
	private static final long serialVersionUID = 1L;
	
	public enum MonitorTypes {
		MONITOR(1, "Monitor"),
		VIRTUAL_WALL(2, "Virtual wall"),
		DIM_CHECKIN(3, "DIM cadastro"),
		DIM_CHECKOUT(4, "DIM baixa"),
		READER_CHECKIN(6, "Leitor cadastro"),
		READER_CHECKOUT(7, "Leitor baixa");
		public final int id;
		public final String desc;
		MonitorTypes(int id, String desc) {this.id=id; this.desc = desc;}
		public static MonitorTypes fromId(int id) {
			for (MonitorTypes s : MonitorTypes.values()) {
				if (s.id == id) return s;
			}
			return null;
		}
	}

	public CentrakMonitor() { setOutOfRange(false); }
	
	public void setCentrakMonitorId(Integer i) {set("id_centrak_monitor",i);}
	public Integer getCentrakMonitorId() {return get("id_centrak_monitor");}
	public void setCentrakMonitor(String s) {set("centrak_monitor",s);}
	public String getCentrakMonitor() {return get("centrak_monitor");}	
	public void setCentrakMonitorTypeId(int i) {set("id_centrak_monitor_type", i);}
	public int getCentrakMonitorTypeId() {return get("id_centrak_monitor_type");}
	public MonitorTypes getMonitorType() { return MonitorTypes.fromId(getCentrakMonitorTypeId()); }
	public void setMonitor(int i) {set("monitor", i);}
	public int getMonitor() {return get("monitor");}
	public void setBed(Bed bed) { set("bed", bed); }
	public Bed getBed() { return get("bed"); }
	public void setData(String location) { set("data", location); }
	public String getData() { return get("data"); }
	public void setOutOfRange(boolean outOfRange) { set("out_of_range", outOfRange); }
	public boolean isOutOfRange() { return get("out_of_range"); }
	public void setLbi(Boolean b) { set("lbi", b); }
	public Boolean getLbi() { return get("lbi"); }
	public void setLastRead(Long l) { set("last_read", l); }
	public Long getLastRead() { return get("last_read"); }
	
	@Override
	public String toString() {return getCentrakMonitor() + " (" + getMonitor() + ")"; }
	
}