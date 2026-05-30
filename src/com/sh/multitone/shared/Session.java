package com.sh.multitone.shared;

import java.io.Serializable;

public class Session implements Serializable {

	private static final long serialVersionUID = 1L;
	private boolean raulandTap;
	private boolean raulandMarquee;
	private boolean raulandRtls;
	private boolean raulandSip;
	private boolean mv;
	private boolean spectralink;
	private boolean mobile;
	private boolean hl7;
	private boolean rfid;
	private boolean freeswitch;
	private boolean tapTransmitter;
	private boolean yealink;
	private boolean marquee;
	private boolean smartHospitality;
	private boolean surgicalCenter;
	private boolean centrak;
	
	private boolean tasy;
	
	private User user;
	
	public Session() {}
	public Session(Session other) {
		raulandTap = other.isRaulandTap();
		raulandMarquee = other.isRaulandMarquee();
		raulandRtls = other.isRaulandRtls();
		raulandSip = other.isRaulandSip();
		mv = other.isMv();
		spectralink = other.isSpectralink();
		mobile = other.isMobile();
		hl7 = other.isHl7();
		rfid = other.isRfid();
		freeswitch = other.isFreeswitch();
		tapTransmitter = other.isTapTransmitter();
		yealink = other.isYealink();
		marquee = other.isMarquee();
		smartHospitality = other.isSmartHospitality();
		surgicalCenter = other.isSurgicalCenter();
		centrak = other.isCentrak();
		tasy = other.isTasy();
	}
	
	public boolean isRaulandTap() { return raulandTap; }
	public void setRaulandTap(boolean raulandTap) { this.raulandTap = raulandTap; }
	public boolean isRaulandMarquee() { return raulandMarquee; }
	public void setRaulandMarquee(boolean raulandMarquee) { this.raulandMarquee = raulandMarquee; }
	public boolean isRauland() { return raulandTap || raulandMarquee || raulandSip; }
	public boolean isRaulandRtls() { return raulandRtls; }
	public void setRaulandRtls(boolean raulandRtls) { this.raulandRtls = raulandRtls; }
	public boolean isRaulandSip() { return raulandSip; }
	public void setRaulandSip(boolean raulandSip) { this.raulandSip = raulandSip; }
	public boolean isMv() { return mv; }
	public void setMv(boolean mv) { this.mv = mv; }
	public boolean isSpectralink() { return spectralink; }
	public void setSpectralink(boolean spectralink) { this.spectralink = spectralink; }
	public boolean isMobile() { return mobile; }
	public void setMobile(boolean mobile) { this.mobile = mobile; }
	public boolean isHl7() { return hl7; }
	public void setHl7(boolean hl7) { this.hl7 = hl7; }
	public boolean isRfid() { return rfid; }
	public void setRfid(boolean rfid) { this.rfid = rfid; }
	public boolean isFreeswitch() { return freeswitch; }
	public void setFreeswitch(boolean freeswitch) { this.freeswitch = freeswitch; }
	public boolean isTapTransmitter() { return tapTransmitter; }
	public void setTapTransmitter(boolean tapTransmitter) { this.tapTransmitter = tapTransmitter; }
	public boolean isYealink() { return yealink; }
	public void setYealink(boolean yealink) { this.yealink = yealink; }
	public boolean isMarquee() { return marquee; }
	public void setMarquee(boolean marquee) { this.marquee = marquee; }
	public boolean isSmartHospitality() { return smartHospitality; }
	public void setSmartHospitality(boolean smartHospitality) { this.smartHospitality = smartHospitality; }
	public boolean isSurgicalCenter() { return surgicalCenter; }
	public void setSurgicalCenter(boolean surgicalSuits) { this.surgicalCenter = surgicalSuits; }
	public boolean isCentrak() { return centrak; }
	public void setCentrak(boolean centrak) { this.centrak = centrak; }
	public boolean isTasy() { return tasy; }
	public void setTasy(boolean tasy) { this.tasy = tasy; }
	
	public boolean hasHandset() { return mobile || spectralink; }
	
	public void setUser(User user) {this.user = user;}	
	public User getUser() {return user;}
}
