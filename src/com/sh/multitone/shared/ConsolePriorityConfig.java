package com.sh.multitone.shared;

import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.store.ListStore;

public class ConsolePriorityConfig {
	
	public enum LedColors {
		RED("Vermelho"), GREEN("Verde"), ORANGE("Laranja");
		public final String desc;
		LedColors(String desc) { this.desc = desc; }
	}
	public enum LedModes {
		ON("Aceso"),
		OFF("Apagado"),
		SLOWFLASH("Pisca lento"),
		FASTFLASH("Pisca rápido");
		public final String desc;
		LedModes(String desc) { this.desc = desc; }
	}
	
	private String sound;
	private LedColors lineColor = LedColors.GREEN;
	private LedModes lineLed = LedModes.OFF;
	private LedModes powerLed = LedModes.OFF;
	private int updateInterval = 5;
	
	public ConsolePriorityConfig(String config) {
		String[] args = config.split(",");
		if (args.length != 5) return;
		
		try {
			sound = args[0].isEmpty() ? null : args[0];
			lineColor = args[1].isEmpty() ? null : LedColors.valueOf(args[1]);
			lineLed = args[2].isEmpty() ? null : LedModes.valueOf(args[2]);
			powerLed = args[3].isEmpty() ? null : LedModes.valueOf(args[3]);
			updateInterval = args[4].isEmpty() ? 0 : Integer.parseInt(args[4]);
		} catch (Exception e) { }
	}
	
	public String getSound() { return sound; }
	public void setSound(String sound) { this.sound = sound; }
	public LedColors getLineColor() { return lineColor; }
	public void setLineColor(LedColors lineColor) { this.lineColor = lineColor; }
	public LedModes getLineLed() { return lineLed; }
	public void setLineLed(LedModes lineLed) { this.lineLed = lineLed; }
	public LedModes getPowerLed() { return powerLed; }
	public void setPowerLed(LedModes powerLed) { this.powerLed = powerLed; }
	public int getUpdateInterval() { return updateInterval; }
	public void setUpdateInterval(int updateInterval) { this.updateInterval = updateInterval; }
	public boolean isValid() {
		return lineColor != null && lineLed != null && powerLed != null;
	}
	public ModelData toModel(int priority, ListStore<KeyValueModel> audioStore) {
		BaseModel m = new BaseModel();
		m.set("index", priority);
		m.set("priority", priority == 0 ? "N/A" : priority + "");
		KeyValueModel audio = audioStore.findModel("value", sound); 
		m.set("sound", audio == null ? null : audio.getKey());
		m.set("line_color", lineColor == null ? null : lineColor.ordinal());
		m.set("line_led", lineLed == null ? null : lineLed.ordinal());
		m.set("power_led", powerLed == null ? null : powerLed.ordinal());
		m.set("update_interval", updateInterval);
		m.set("cp", this);

		return m;
	}
	
	public void fromModel(ModelData m, ListStore<KeyValueModel> audioStore) {
		KeyValueModel kvm = audioStore.findModel("id", m.get("sound"));
		sound = kvm == null ? null : kvm.getKey() == null ? null : kvm.getValue();
		Integer i = m.get("line_color");
		lineColor = i == null ? null : LedColors.values()[i];
		i = m.get("line_led");
		lineLed = i == null ? null : LedModes.values()[i];
		i = m.get("power_led");
		powerLed = i == null ? null : LedModes.values()[i];
		updateInterval = m.get("update_interval");
	}
	public String toSettings() {
		return (sound == null ? "" : sound) + "," + lineColor + "," + lineLed + "," + powerLed +"," + updateInterval;
	}
}
