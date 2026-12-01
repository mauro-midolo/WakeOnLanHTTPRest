package com.mauromidolo.windowsstartup.wakeonlan;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MacAddressTest {

    @ParameterizedTest
    @ValueSource(strings = {"00:11:22:aa:BB:ff", "00-11-22-AA-BB-FF", " 00:11:22:AA:BB:FF "})
    void shouldParseValidMacAddresses(String value) {
        MacAddress macAddress = MacAddress.parse(value);

        assertThat(macAddress.toBytes()).containsExactly(0x00, 0x11, 0x22, 0xAA, 0xBB, 0xFF);
        assertThat(macAddress).hasToString("00:11:22:AA:BB:FF");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"-00", "00-00-00-00-00", "00-00-00-00-00-00-00", "00-0*-00-00-00-00",
            "00:11-22:33-44:55", "0011.2233.4455", "001122334455", "000:11:22:33:44:55"})
    void shouldRejectInvalidMacAddresses(String value) {
        assertThat(MacAddress.isValid(value)).isFalse();
        assertThatThrownBy(() -> MacAddress.parse(value)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldBuildMagicPacket() {
        byte[] packet = MacAddress.parse("01:02:03:04:05:06").toMagicPacket();

        assertThat(packet).hasSize(102);
        for (int i = 0; i < 6; i++) {
            assertThat(packet[i]).isEqualTo((byte) 0xff);
        }
        for (int i = 6; i < packet.length; i += 6) {
            assertThat(Arrays.copyOfRange(packet, i, i + 6)).containsExactly(1, 2, 3, 4, 5, 6);
        }
    }

    @Test
    void shouldBeComparable() {
        assertThat(MacAddress.parse("00:11:22:33:44:55"))
                .isEqualTo(MacAddress.parse("00-11-22-33-44-55"))
                .hasSameHashCodeAs(MacAddress.parse("00-11-22-33-44-55"))
                .isNotEqualTo(MacAddress.parse("00:11:22:33:44:56"));
    }

    @Test
    void shouldBeEqualOnlyToMacAddresses() {
        MacAddress macAddress = MacAddress.parse("00:11:22:33:44:55");

        assertThat(macAddress.equals(macAddress)).isTrue();
        assertThat(macAddress.equals("00:11:22:33:44:55")).isFalse();
        assertThat(macAddress.equals(null)).isFalse();
    }

    @Test
    void shouldNotExposeInternalBytes() {
        MacAddress macAddress = MacAddress.parse("00:11:22:33:44:55");

        macAddress.toBytes()[0] = 0x7f;

        assertThat(macAddress.toBytes()[0]).isZero();
    }
}
