package com.sh.multitone.server.rauland;

public class MarqueeBase {
	public static final byte NUL = 0x0;
	public static final byte SOH = 0x1;
	public static final byte STX = 0x2;
	public static final byte EOT = 0x4;	
	protected int indexOf(byte b, byte[] array) {
		for (int i = 0; i < array.length; i++) {
			if (array[i] == b) return i;
		}
		return -1;
	}

}
