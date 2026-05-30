package com.sh.multitone.shared;

import java.util.List;

import com.extjs.gxt.ui.client.data.BaseModel;
import com.extjs.gxt.ui.client.data.ModelData;

public class SystemMonitor extends BaseModel {
	private static final long serialVersionUID = 1L;
	
	public void setTapRemoteEntry(TapRemoteEntryInterface iface) {set("re", iface);}
	public TapRemoteEntryInterface getTapRemoteEntry() {return get("re");}
	public void setPagingTerminalList(List<TapPagingTerminalInterface> list) {set("pt_list", list);}
	public List<TapPagingTerminalInterface> getPagingTerminalList() {return get("pt_list");}
	public void setQueue(List<TapQueue> queue) {set("queue", queue);}
	public List<TapQueue> getQueue() {return get("queue");}
	public void setSpectralink(BaseModel m) {set("spectralink", m);}
	public BaseModel getSpectralink() {return get("spectralink");}
	public void setReaderList(List<ReaderInterface> list) {set("cr_list", list);}
	public List<ReaderInterface> getReaderList() {return get("cr_list");}
	public void setRtlsWebService(BaseModel m) {set("rtls_ws", m);}
	public BaseModel getRtlsWebService() {return get("rtls_ws");}
	public void setRtlsPushServer(BaseModel m) {set("rtls_push", m);}
	public BaseModel getRtlsPushServer() {return get("rtls_push");}
	public void setMarqueeControllerList(List<MarqueeControllerInterface> marqueeList) { set("mc_list", marqueeList); }
	public List<MarqueeControllerInterface> getMarqueeControlleerList() { return get("mc_list"); }
	public void setMarqueeList(List<MarqueeInterface> marqueeList) { set("marquee_list", marqueeList);}
	public List<MarqueeInterface> getMarqueeList() { return get("marquee_list"); }
	public void setConsoleList(List<ConsoleInterface> consoleList) { set("console_list", consoleList); }
	public List<ConsoleInterface> getConsoleList() { return get("console_list"); }
	public void setSmartHospitality(ModelData sh) { set("smart_hospitality", sh); }
	public ModelData getSmartHospitality() { return get("smart_hospitality"); }
	public void setRaulandSip(ModelData rs) { set("rauland_sip", rs); }
	public ModelData getRaulandSip() { return get("rauland_sip"); }
	public void setCentrak(ModelData centrak) { set("centrak", centrak); }
	public ModelData getCentrak() { return get("centrak"); }
	public void setTasy(ModelData tasy) { set ("tasy", tasy); }
	public ModelData getTasy() { return get("tasy"); }
	
}
