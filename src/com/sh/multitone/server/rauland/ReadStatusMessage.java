package com.sh.multitone.server.rauland;
import java.io.UnsupportedEncodingException;
import java.nio.ByteBuffer;


public class ReadStatusMessage extends MarqueeBase {

	public ReadStatusMessage(ByteBuffer in) throws UnsupportedEncodingException {
		byte eot = in.get();
		if (eot != EOT) throw new IllegalArgumentException(String.format("Expected EOT, got 0x%x", eot));
	}
	
	@Override
	public String toString() { return "RS"; }
}
