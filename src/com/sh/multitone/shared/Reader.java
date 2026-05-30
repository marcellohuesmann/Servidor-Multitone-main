package com.sh.multitone.shared;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.extjs.gxt.ui.client.data.BaseModel;

public class Reader extends BaseModel {
	
	private static final long serialVersionUID = 1L;
	
	public Reader() {setCards(new ArrayList<Card>());}
	public void setIdReader(int i) {set("id_reader",i);}
	public Integer getIdReader() {return get("id_reader");}	
	public void setIdInterface(int i) {set("id_interface",i);}
	public Integer getIdInterface() {return get("id_interface");}
	public void setAddress(int i) {set("address",i);}
	public Integer getAddress() {return get("address");}
	public void setReader(String s) {set("reader",s);}
	public String getReader() {return get("reader");}
	public void setRauland(String s) {set("rauland", s);}
	public String getRauland() {return get("rauland");}
	public List<String> getRaulandArray() {
		String rauland = getRauland();
		if (rauland == null) return new ArrayList<String>();
		return Arrays.asList(rauland.split(","));
	}
	public void setCards(List<Card> l) {set("cards",l);}
	public List<Card> getCards() {return get("cards");}
	@Override
	public String toString() {return getReader();}
	
}