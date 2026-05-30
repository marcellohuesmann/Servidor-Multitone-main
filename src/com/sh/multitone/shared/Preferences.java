package com.sh.multitone.shared;

import java.io.Serializable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Preferences implements Serializable {

	public static final String DEFAULT_PRESET = "[Padrão]";

	private static final long serialVersionUID = 1L;
	
	public static final String TRANSPORT_PERMISSIONS = "transport_permissions";	

	public enum UserTransportPreferences {
		FINISH_TRANSPORT("Finalizar transporte"),
		CANCEL_TRANSPORT("Cancelar transporte"),
		SELECT_TRANSPORT_AGENTS("Selecionar agentes de transporte");
		public final String desc;
		UserTransportPreferences(String desc) { this.desc = desc; }		
	}
	
	private Map<String, Map<String, GridSettings>> gridSettings = new HashMap<String, Map<String,GridSettings>>();
	private Map<String,Map<String,List<Integer>>> panelFilters = new HashMap<String, Map<String,List<Integer>>>();
	private Map<String, Map<String, String>> properties = new HashMap<String, Map<String,String>>();
	
	public Preferences() { }
	
	public Map<String, Map<String, GridSettings>> getGridSettingsMap() { return gridSettings; }
	public Map<String, GridSettings> getGridSettings(String grid) {
		Map<String, GridSettings> map = gridSettings.get(grid); 
		if (map == null) {
			map = new HashMap<String, GridSettings>();
			map.put(DEFAULT_PRESET, new GridSettings());
			gridSettings.put(grid, map);
		}
		return map;
	}
	
	public GridSettings getGridSettings(String grid, String preset) {
		Map<String, GridSettings> map = getGridSettings(grid);
		GridSettings gs = map.get(preset);
		if (gs == null) {
			gs = new GridSettings();
			map.put(preset, gs);
		}
		return gs;
	}
	public Map<String,Map<String,List<Integer>>> getPanelFilters() { return panelFilters; }
	public void setPanelFilters(Map<String,Map<String,List<Integer>>> panelFilters) { this.panelFilters = panelFilters; }
	
	public List<Integer> getPanelFilter(String panel, String filter) {
		Map<String, List<Integer>> map = panelFilters.get(panel);
		if (map == null) return null;
		List<Integer> list = map.get("filter");
		if (list == null) return null;
		return list;
	}

	public Map<String, String> getProperties(String prop) {
		Map<String, String> map = properties.get(prop);
		if (map == null) {
			map = new HashMap<String, String>();
			properties.put(prop, map);
		}
		return map;
	}

	public void setProperty(String prop, String key, String value) {
		getProperties(prop).put(key, value);
	}
	
	public String getProperty(String prop, String key) {
		return getProperties(prop).get(key);
	}
	
}
