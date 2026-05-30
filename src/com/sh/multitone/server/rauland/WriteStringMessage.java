package com.sh.multitone.server.rauland;
import java.io.UnsupportedEncodingException;
import java.nio.ByteBuffer;
import java.util.Arrays;


public class WriteStringMessage extends MarqueeBase {
	public final byte clr;
	public final String color;
	public final String text;
	public WriteStringMessage(ByteBuffer in) throws UnsupportedEncodingException {
		clr = in.get();
		switch (clr) {
		case '1': color = "Red"; break;
		case '2': color = "Green"; break;
		case '3': color = "Amber"; break;
		case '4': color = "Dim red"; break;
		case '5': color = "Dim green"; break;
		case '6': color = "Brown"; break;
		case '7': color = "Orange"; break;
		case '8': color = "Yellow"; break;
		case '9': color = "Rainbow 1"; break;
		case 'A': color = "Rainbow 2"; break;
		case 'B': color = "Color mix"; break;
		case 'C': color = "Autocolor"; break;
		default:
			throw new IllegalArgumentException(String.format("Invalid color code: 0x%x", clr));
		}
		int eotPos = indexOf(EOT, Arrays.copyOfRange(in.array(), in.position(), in.position() + in.remaining()));
		if (eotPos == -1) throw new IllegalArgumentException("No EOT found in buffer");
		
		byte b[] = new byte[eotPos];
		in.get(b);
		text = new String(b, "ISO-8859-1");
		in.get(); // EOT
	}

	@Override
	public String toString() { return String.format("WS: [%s] [%s]", color, text); }	
}
