package com.mauromidolo.windowsstartup.wakeonlan;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

class NetworkRepositoryImplTest {

    @Test
    void shouldSendMagicPacketOnConfiguredPort() throws IOException {
        InetAddress loopback = InetAddress.getLoopbackAddress();
        try (DatagramSocket receiver = new DatagramSocket(0, loopback)) {
            receiver.setSoTimeout(5_000);
            MacAddress macAddress = MacAddress.parse("01:23:45:67:89:AB");

            new NetworkRepositoryImpl(receiver.getLocalPort()).sendMagicPacket(macAddress, loopback);

            DatagramPacket received = new DatagramPacket(new byte[256], 256);
            receiver.receive(received);
            byte[] payload = Arrays.copyOf(received.getData(), received.getLength());
            assertThat(payload).isEqualTo(macAddress.toMagicPacket());
        }
    }

    @Test
    void shouldReturnOnlyNonLoopbackBroadcastAddresses() {
        // The result depends on the machine running the test, so only its consistency is checked
        assertThat(new NetworkRepositoryImpl(9).getBroadcastAddresses())
                .doesNotHaveDuplicates()
                .noneMatch(InetAddress::isLoopbackAddress);
    }
}
