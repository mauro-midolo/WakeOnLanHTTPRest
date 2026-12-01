package com.mauromidolo.windowsstartup.wakeonlan;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.InterfaceAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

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

    @Test
    void shouldReturnBroadcastAddressesOfActiveNonLoopbackInterfaces() throws IOException {
        InetAddress broadcast1 = InetAddress.getByName("192.168.1.255");
        InetAddress broadcast2 = InetAddress.getByName("10.0.0.255");
        NetworkInterface ethernet = networkInterface(true, false, broadcast1, null);
        NetworkInterface wifi = networkInterface(true, false, broadcast2, broadcast1);
        NetworkInterface down = networkInterface(false, false, InetAddress.getByName("172.16.0.255"));
        NetworkInterface loopback = networkInterface(true, true, InetAddress.getByName("127.255.255.255"));
        NetworkInterface broken = mock(NetworkInterface.class);
        when(broken.isUp()).thenThrow(new SocketException("interface removed"));

        List<InetAddress> result = new NetworkRepositoryImpl(9, () -> List.of(ethernet, down, loopback, broken, wifi))
                .getBroadcastAddresses();

        assertThat(result).containsExactly(broadcast1, broadcast2);
    }

    @Test
    void shouldReturnNoAddressesIfInterfacesCannotBeListed() {
        NetworkRepositoryImpl networkRepository = new NetworkRepositoryImpl(9, () -> {
            throw new SocketException("no permission");
        });

        assertThat(networkRepository.getBroadcastAddresses()).isEmpty();
    }

    private static NetworkInterface networkInterface(boolean up, boolean loopback, InetAddress... broadcasts)
            throws SocketException {
        NetworkInterface networkInterface = mock(NetworkInterface.class);
        when(networkInterface.isUp()).thenReturn(up);
        if (up) {
            when(networkInterface.isLoopback()).thenReturn(loopback);
        }
        if (up && !loopback) {
            List<InterfaceAddress> addresses = Arrays.stream(broadcasts).map(broadcast -> {
                InterfaceAddress address = mock(InterfaceAddress.class);
                when(address.getBroadcast()).thenReturn(broadcast);
                return address;
            }).toList();
            when(networkInterface.getInterfaceAddresses()).thenReturn(addresses);
        }
        return networkInterface;
    }
}
