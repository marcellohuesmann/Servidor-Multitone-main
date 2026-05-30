package com.sh.multitone.server.rauland;
import java.nio.ByteBuffer;
import java.util.Arrays;

import com.sh.multitone.server.util.HexDump;


public class UnsupportedMessage extends MarqueeBase {
	final String hexDump;
	public UnsupportedMessage(ByteBuffer in) {
		int eotPos = indexOf(EOT, Arrays.copyOfRange(in.array(), in.position(), in.position() + in.remaining()));
		if (eotPos == -1) throw new IllegalArgumentException("No EOT found in buffer");
		byte b[] = new byte[eotPos + 1];
		in.get(b);
		hexDump = new HexDump.Line(0, b).getLn(b.length);
	}
	
	@Override
	public String toString() { return String.format("UNSUPPORTED: %s", hexDump); }

}
