package com.mauromidolo.windowsstartup.wakeonlan;

import java.util.Arrays;
import java.util.HexFormat;
import java.util.regex.Pattern;

/**
 * Immutable, validated MAC address (e.g. {@code 00:11:22:33:44:55} or {@code 00-11-22-33-44-55}).
 */
public final class MacAddress {

    private static final Pattern MAC_PATTERN = Pattern.compile("^\\p{XDigit}{2}([:-])\\p{XDigit}{2}(\\1\\p{XDigit}{2}){4}$");
    private static final int LENGTH = 6;

    private final byte[] bytes;

    private MacAddress(byte[] bytes) {
        this.bytes = bytes;
    }

    /**
     * @throws IllegalArgumentException if the value is not a valid MAC address
     */
    public static MacAddress parse(String value) {
        if (!isValid(value)) {
            throw new IllegalArgumentException("Invalid MAC address: " + value);
        }
        String[] groups = value.trim().split("[:-]");
        byte[] bytes = new byte[LENGTH];
        for (int i = 0; i < LENGTH; i++) {
            bytes[i] = (byte) HexFormat.fromHexDigits(groups[i]);
        }
        return new MacAddress(bytes);
    }

    public static boolean isValid(String value) {
        return value != null && MAC_PATTERN.matcher(value.trim()).matches();
    }

    public byte[] toBytes() {
        return bytes.clone();
    }

    /**
     * Builds the Wake-on-LAN magic packet: 6 bytes of 0xFF followed by 16 repetitions of the MAC address.
     */
    public byte[] toMagicPacket() {
        byte[] packet = new byte[LENGTH + 16 * LENGTH];
        Arrays.fill(packet, 0, LENGTH, (byte) 0xff);
        for (int i = LENGTH; i < packet.length; i += LENGTH) {
            System.arraycopy(bytes, 0, packet, i, LENGTH);
        }
        return packet;
    }

    @Override
    public boolean equals(Object o) {
        return this == o || (o instanceof MacAddress other && Arrays.equals(bytes, other.bytes));
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(bytes);
    }

    @Override
    public String toString() {
        return HexFormat.ofDelimiter(":").withUpperCase().formatHex(bytes);
    }
}
