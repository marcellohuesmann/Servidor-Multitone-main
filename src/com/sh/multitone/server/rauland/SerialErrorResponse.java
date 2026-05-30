package com.sh.multitone.server.rauland;

public class SerialErrorResponse extends MarqueeBase {
	public final byte resp[] = {NUL, NUL, NUL, NUL, NUL, NUL, NUL, NUL, NUL, NUL,
								NUL, NUL, NUL, NUL, NUL, NUL, NUL, NUL, NUL, NUL,
								SOH,
								'0',
								'0', '0',
								STX,
								'E',
								'*',
								0x40, // no error
								EOT};	
}
