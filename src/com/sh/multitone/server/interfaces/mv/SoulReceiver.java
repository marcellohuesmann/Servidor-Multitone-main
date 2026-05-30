package com.sh.multitone.server.interfaces.mv;
import javax.jws.HandlerChain;
import javax.jws.WebMethod;
import javax.jws.WebService;

@WebService
@HandlerChain(file="handler-chain.xml")
public interface SoulReceiver { 
	@WebMethod String processar(String xml);
}
