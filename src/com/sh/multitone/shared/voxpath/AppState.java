package com.sh.multitone.shared.voxpath;

import java.io.Serializable;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;

import com.sh.multitone.client.draw2d.VoxPathShape;

public class AppState implements Serializable {
	private static final long serialVersionUID = 1L;

	public enum StateTypes {
		START("Início", "P", "#ffffff", "#000000", "M46.2 19.1l-.6-4.9-1.4-11.3-.8-.3c-3.1-1.1-6.2-1.4-9.6-1.1l-1.5.2-1.4.2c-2.4.5-4.8 1.2-7.2 2l-1.7.6c-3.2 1.1-6.5 2.2-9.7 2.7-3.6.6-6.7.4-9.7-.7L.4 5.7l1 7.7 3.4 33.2 2.8-.3L6.4 34c1.8.5 3.5.7 5.4.7.8 0 1.7-.1 2.5-.1v.1l1.5-.2 1.4-.2c2.4-.5 4.8-1.2 7.2-2l1.7-.6c3.2-1.1 6.5-2.2 9.7-2.7 3.6-.6 6.7-.3 9.7.8l2.2.8-1.5-11.5zm-21.1-4.2c.5-.2 1-.3 1.5-.5.1 0 .3-.1.4-.1.5-.1.9-.3 1.4-.4.1 0 .2-.1.3-.1.5-.2 1.1-.3 1.6-.4.1 0 .3-.1.4-.1.4-.1.9-.2 1.3-.3.1 0 .2 0 .2-.1l.7 5.2h-.1l-1.5.3c-.2 0-.3.1-.5.1-.4.1-.9.2-1.3.4-.1 0-.2.1-.3.1-.5.2-1.1.3-1.6.5-.1 0-.3.1-.4.1-.4.1-.8.3-1.3.4-.1 0-.1 0-.2.1l-.4-3.2-.2-2c0 .1 0 0 0 0zm-16 8.8c-.6-.1-1.2-.1-1.7-.2h-.2c-.5-.1-1.1-.2-1.6-.4h-.1l-.6-5c.1-.1.3-.1.6-.1.3.1.6.1.9.2.3 0 .6.1.9.1.3 0 .6.1.9.1H11.1c.3 0 .6 0 .9-.1h.3l.7 5.3h-.1c-.6.1-1.2.1-1.7.1h-.3c-.6.1-1.2 0-1.8 0zM41.5 5l.6 5.1h-.2c-.2-.1-.5-.1-.7-.2-.2 0-.3-.1-.5-.1-.3 0-.6-.1-.8-.1h-.4c-.3 0-.6-.1-.9-.1h-1.2-1.3c-.3 0-.6 0-1 .1h-.4L34 4.3c2.7-.3 5.2 0 7.5.7zM21.3 7.8l.6 5.2c-.5.2-1 .3-1.5.5-.1 0-.3.1-.4.1-.5.2-.9.3-1.4.4-.1 0-.2.1-.3.1-.5.2-1.1.3-1.6.4-.1 0-.3.1-.4.1-.4.1-.9.2-1.3.3-.1 0-.2 0-.2.1l-.7-5.3c2.5-.4 4.8-1.1 7.2-1.9zm-4.5 23.5l-.7-5.3h.1l1.5-.3c.1 0 .3-.1.4-.1.5-.1.9-.2 1.3-.4.1 0 .2-.1.3-.1.5-.2 1.1-.3 1.6-.5.1 0 .3-.1.4-.1.4-.1.9-.3 1.3-.4.1 0 .1 0 .2-.1l.6 5.2c-2.2.8-4.6 1.6-7 2.1zm22.4-5.6c-.8 0-1.7 0-2.5.1l-.7-5.3c.6-.1 1.2-.1 1.8-.1h.3c.6 0 1.2 0 1.8.1.6.1 1.1.1 1.7.2h.2c.5.1 1.1.2 1.6.4h.1l.6 5c-1.5-.2-3.2-.4-4.9-.4z"),
		MESSAGE("Mensagem","P", "#ffffff", "#000000", "M67.849 71.783a2.963 2.963 0 0 0 4.383-.235 33.897 33.897 0 0 0 0-43.095 2.963 2.963 0 0 0-4.383-.236 2.972 2.972 0 0 0-.146 4.008 28.003 28.003 0 0 1 0 35.55 2.972 2.972 0 0 0 .146 4.008z\"/><path d=\"M77.951 81.883a2.934 2.934 0 0 0 4.267-.098 48.14 48.14 0 0 0 .01-63.567 2.934 2.934 0 0 0-4.267-.106l-.007.007a2.947 2.947 0 0 0-.114 4.037 42.243 42.243 0 0 1-.003 55.684 2.947 2.947 0 0 0 .107 4.036zM56.498 5.432L26.994 26.337H9.305a3.512 3.512 0 0 0-3.511 3.511v40.304a3.512 3.512 0 0 0 3.511 3.511h17.689l29.504 20.905a2.327 2.327 0 0 0 3.672-1.899V7.331a2.327 2.327 0 0 0-3.672-1.899z"),
		MENU("Menu de voz","TE", "#ffffff", "#000000", "M9 8a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h3a2 2 0 0 1 2 2v3zM18 8a2 2 0 0 1-2 2h-3a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h3a2 2 0 0 1 2 2v3zM27 8a2 2 0 0 1-2 2h-3a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h3a2 2 0 0 1 2 2v3zM9 17a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2v-3a2 2 0 0 1 2-2h3a2 2 0 0 1 2 2v3zM18 17a2 2 0 0 1-2 2h-3a2 2 0 0 1-2-2v-3a2 2 0 0 1 2-2h3a2 2 0 0 1 2 2v3zM27 17a2 2 0 0 1-2 2h-3a2 2 0 0 1-2-2v-3a2 2 0 0 1 2-2h3a2 2 0 0 1 2 2v3zM9 26a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2v-3a2 2 0 0 1 2-2h3a2 2 0 0 1 2 2v3zM18 26a2 2 0 0 1-2 2h-3a2 2 0 0 1-2-2v-3a2 2 0 0 1 2-2h3a2 2 0 0 1 2 2v3zM27 26a2 2 0 0 1-2 2h-3a2 2 0 0 1-2-2v-3a2 2 0 0 1 2-2h3a2 2 0 0 1 2 2v3z"),
		MULTI_DIGIT("Múltiplos dígitos", "TD", "#ffffff", "#000000", "M11 17c-1.662 0-3 1.338-3 3v18c0 1.662 1.338 3 3 3h42.063c.311-.125.622-.241.937-.344V28c0-4.917 4.083-9 9-9s9 4.083 9 9v6c3.691 0 6.736 2.65 7.625 6.094.132-.01.242-.094.375-.094.948 0 1.85.182 2.688.5A3.005 3.005 0 0 0 84 38V20c0-1.662-1.338-3-3-3H11zm52 6c-2.77 0-5 2.23-5 5v16c-3.444 0-8 2.274-8 7v13c0 10.061 11 12.81 11 19h23c7.04-3.608 8-9.647 8-16V54c0-2.216-1.784-4-4-4s-4 1.784-4 4v-6c0-2.216-1.784-4-4-4s-4 1.784-4 4v-6c0-2.216-1.784-4-4-4s-4 1.784-4 4V28c0-2.77-2.23-5-5-5zm-45 2a4 4 0 1 1 0 8 4 4 0 0 1 0-8zm13 0a4 4 0 1 1 0 8 4 4 0 0 1 0-8zm13 0a4 4 0 1 1 0 8 4 4 0 0 1 0-8z"),
		RECORD("Gravação","GE", "#ffffff", "#000000", "M11 1c-1.179 0-2.229.52-2.961 1.332l5.629 5.629A3.976 3.976 0 0 0 15 5a4 4 0 0 0-4-4zM7 5c0 .136.027.264.04.397L1 12.965 3.035 15l7.568-6.04c.133.013.261.04.397.04.663 0 1.279-.177 1.83-.463L7.463 3.17A3.95 3.95 0 0 0 7 5zm-.677 5.737l-1.06-1.06 1.414-1.414 1.061 1.061-1.415 1.413z"),
		TIME_CHECK("Verificar horário","VIFE", "#ffffff", "#000000", "M25 1C11.7 1 1 11.7 1 25s10.7 24 24 24 24-10.8 24-24C49 11.7 38.3 1 25 1zM6.2 26H4.4c-.6 0-1-.4-1-1 0-.5.4-1 1-1h1.8c.5 0 1 .4 1 1 0 .5-.4 1-1 1zM24 4.4c0-.5.4-1 1-1 .5 0 1 .4 1 1v1.8c0 .5-.4 1-1 1-.5 0-1-.4-1-1V4.4zM12.4 39l-1.3 1.3c-.4.4-1 .4-1.4 0-.4-.4-.4-1 0-1.4l1.3-1.3c.4-.4 1-.4 1.4 0s.4 1 0 1.4zm0-26.6c-.4.4-1 .4-1.4 0l-1.3-1.3c-.4-.4-.4-1 0-1.4.4-.4 1-.4 1.4 0l1.3 1.3c.4.4.4 1 0 1.4zM26 45.6c0 .5-.4 1-1 1-.5 0-1-.4-1-1v-1.8c0-.5.4-1 1-1 .5 0 1 .4 1 1v1.8zM34 34c-.4.4-1 .4-1.4 0l-6.4-6.4c-.4.2-.8.3-1.2.3-1.6 0-2.9-1.3-2.9-2.9 0-1.3.8-2.3 1.9-2.7V11.5c0-.5.4-1 1-1s1 .5 1 1v10.8c1.1.4 1.9 1.5 1.9 2.7 0 .4-.1.8-.3 1.2l6.4 6.4c.4.4.4 1 0 1.4zm6.2 6.2c-.4.4-1 .4-1.4 0L37.6 39c-.4-.4-.4-1 0-1.4.4-.4 1-.4 1.4 0l1.3 1.3c.3.3.3 1-.1 1.3zm0-29.1L39 12.4c-.4.4-1 .4-1.4 0-.4-.4-.4-1 0-1.4l1.3-1.3c.4-.4 1-.4 1.4 0 .3.4.3 1.1-.1 1.4zM43.8 24h1.8c.5 0 1 .4 1 1 0 .5-.4 1-1 1h-1.8c-.5 0-1-.4-1-1 0-.5.4-1 1-1z"),
		ACD("Fila DAC","T", "#ffffff", "#000000", "M28 26.7c6.2 0 11.6 3.2 14.7 8.1 1.2-.2 2.4-.4 3.7-.5-3.6-6.5-10.5-11-18.4-11-10.1 0-18.5 7.2-20.5 16.7-2.5.1-4.4 2.2-4.4 4.7v2.9c0 2.6 2.1 4.7 4.7 4.7s4.7-2.1 4.7-4.7v-2.9c0-1.5-.7-2.7-1.7-3.6 1.4-8.2 8.6-14.4 17.2-14.4zm-8.9 29.4c3-10 11-17.8 20.9-20.6-2.7-3.5-7.1-5.8-12-5.8-8.3 0-15 6.6-15 14.7 0 4.8 2.4 9.1 6.1 11.7zm73.4-16.2c-2-9.5-10.4-16.7-20.5-16.7-8.1 0-15.1 4.6-18.6 11.4 1.2.2 2.3.5 3.4.8 3-5.3 8.7-8.8 15.2-8.8 8.6 0 15.8 6.2 17.3 14.4-1 .9-1.7 2.1-1.7 3.6v2.9c0 2.6 2.1 4.7 4.7 4.7s4.7-2.1 4.7-4.7v-2.9c-.1-2.5-2-4.5-4.5-4.7zm-21-10.6c-5.3 0-9.9 2.7-12.5 6.8 9.1 3.4 16.4 10.9 19 20.6.4.1.7.2 1 .4 4.4-2.6 7.4-7.4 7.4-12.9 0-8.2-6.6-14.9-14.9-14.9zM48.7 45.2c-11 0-20 8.7-20 19.5s8.9 19.5 20 19.5c7.1 0 13.3-3.6 16.9-9.1h-10c-.6 1.2-1.8 2-3.2 2-1.9 0-3.5-1.6-3.5-3.5s1.6-3.5 3.5-3.5c1.3 0 2.4.7 3 1.7h11.9c.9-2.2 1.4-4.6 1.4-7.1 0-10.8-9-19.5-20-19.5zM76 59c-2.6-12.6-13.9-22.1-27.3-22.1S24.1 46.4 21.4 59c-3.3.2-5.9 2.9-5.9 6.2v3.9c0 3.4 2.8 6.2 6.2 6.2s6.2-2.8 6.2-6.2v-3.9c0-1.9-.9-3.6-2.3-4.8 2-10.9 11.6-19.1 23-19.1s21 8.2 23 19.1c-1.4 1.1-2.3 2.8-2.3 4.8v3.9c0 3.4 2.8 6.2 6.2 6.2 3.4 0 6.2-2.8 6.2-6.2v-3.9c.2-3.4-2.4-6-5.7-6.2z"),
		TRANSFER("Transferência","", "#ffffff", "#000000", "M74.25 17.5l-8.75 6.25L71.75 35C73 37.5 78 37.5 78 37.5c3.75 6.25 3.75 18.75 0 25 0 0-5 0-6.25 2.5L65.5 76.25l8.75 6.25c18.75-16.25 18.75-48.75 0-65zm-48.5 0C7 33.75 7 66.25 25.75 82.5l8.75-6.25L28.25 65C27 62.5 22 62.5 22 62.5c-3.75-6.25-3.75-18.75 0-25 0 0 5 0 6.25-2.5l6.25-11.25zm26.75 20V45h-15C35 45 35 45 35 47.5v5c0 2.5 0 2.5 2.5 2.5h15v7.5L66.25 50zm0 0"),
		SCRIPT("Javascript","E", "#ffffff", "#000000", "M4 0C2.9 0 2 .9 2 2v11.5c0 .3-.2.5-.5.5s-.5-.2-.5-.5V11H0v3.094C.1 15.094.9 16 2 16h9c1.1 0 2-.9 2-2V6H3V2.5c0-.3.2-.5.5-.5s.5.2.5.5V5h11V2c0-1.1-.9-2-2-2H4z");
		public final String desc;
		public final String defaultConnections;
		public final String color;
		public final String iconColor;
		public final String iconPath;
		private StateTypes(String desc, String defaultConnections, String color, String iconColor, String iconPath) {
			this.desc=desc; 
			this.defaultConnections=defaultConnections;
			this.color = color;
			this.iconColor = iconColor;
			this.iconPath = iconPath;
		}
		@Override
		public String toString() {return desc;}
		public String getDefaultConnections() {return defaultConnections;}
		public static AppState stateFromType(StateTypes type) {
			switch (type) {
			case ACD:
				return new Acd();
			case MENU:
				return new VoiceMenu();
			case MESSAGE:
				return new PlayMessage();
			case MULTI_DIGIT:
				return new MultiDigit();
			case RECORD:
				return new RecordMessage();
			case SCRIPT:
				return new Script();
			case TIME_CHECK:
				return new TimeCheck();
			case TRANSFER:
				return new Transfer();
			default:
				return null;			
			}
		}		
	}
	private double x = -1;
	private double y = -1;
	private StateTypes type;
	private String name = "";
	LinkedHashMap<String,String> defaultConnections = new LinkedHashMap<String, String>();
	LinkedHashMap<String,String> connections = new LinkedHashMap<String, String>();
	private transient VoxPathShape shape;
	private transient String id;

	public AppState() { }
	
	public AppState(StateTypes type) {
		this.type = type;
		for (char ch: type.getDefaultConnections().toCharArray()) {
			defaultConnections.put(String.valueOf(ch), "");
		}
		name = type.desc;
	}

	public void setX(double d) {x = d;}
	public double getX() {return x;}
	public void setY(double d) {y = d;}
	public double getY() {return y;}
	public StateTypes getType() {return type;}
	public void setName(String s) {name = s;}
	public String getName() {return name;}
	public String getId() { return id; }

	public Map<String,String> getConnections() {return connections;}
	public Map<String,String> getDefaultConnections() {return defaultConnections;}
	public Map<String,String> getAllConnections() {
		Map<String,String> all = new LinkedHashMap<String, String>();
		all.putAll(defaultConnections);
		all.putAll(connections);		
		return all;
	}
	public int getAllConnectionSize() { return defaultConnections.size() + connections.size(); } 
	public Entry<String, String> getEntry(int index){
		Map<String, String> all = getAllConnections();
        Iterator<Entry<String, String>> iterator = all.entrySet().iterator();
        int i = 0;
        while(iterator.hasNext()){
            Entry<String, String> entry = iterator.next();
            if(i == index){
                return entry;
            }
            i++;
        }
        return null;
    }
	public void connect(String key, String value) {
		if (defaultConnections.containsKey(key)) {
			defaultConnections.put(key, value);
		} else if (connections.containsKey(key)) {
			connections.put(key, value);
		}
	}
	
	public VoxPathShape getShape() {return shape;}
	public void createShape() { shape = VoxPathShape.create(this); }
	public void update() {
		name = shape.getLabel();
		id = name;
		x = shape.getX();
		y = shape.getY();

		for (int i = 0; i < shape.getConnections().length(); i++) {
			String connection = shape.getConnections().get(i);
			try {
				Entry<String, String> entry = getEntry(i);
				connect(entry.getKey(), connection == null ? "" : connection);
			} catch(Exception e) { }
		}
	}
}