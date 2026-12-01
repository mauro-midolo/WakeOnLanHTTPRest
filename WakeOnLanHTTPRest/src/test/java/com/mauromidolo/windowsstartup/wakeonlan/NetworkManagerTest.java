package com.mauromidolo.windowsstartup.wakeonlan;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.IOException;
import java.net.InetAddress;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NetworkManagerTest {

    private static final String PASSWORD = "S3cret!";
    private static final String MAC_ADDRESS = "00-11-22-33-44-55";
    private static final String OTHER_MAC_ADDRESS = "AA:BB:CC:DD:EE:FF";
    private static final InetAddress BROADCAST_1 = address(192, 168, 0, 255);
    private static final InetAddress BROADCAST_2 = address(10, 0, 0, 255);

    @Mock
    private NetworkRepository networkRepository;

    @Test
    void shouldWakeUpConfiguredComputerOnEveryNetwork() throws IOException {
        when(networkRepository.getBroadcastAddresses()).thenReturn(List.of(BROADCAST_1, BROADCAST_2));

        manager(MAC_ADDRESS, PASSWORD).sendWakeOnLanPackage(PASSWORD);

        verify(networkRepository).sendMagicPacket(MacAddress.parse(MAC_ADDRESS), BROADCAST_1);
        verify(networkRepository).sendMagicPacket(MacAddress.parse(MAC_ADDRESS), BROADCAST_2);
    }

    @Test
    void shouldWakeUpGivenComputer() throws IOException {
        when(networkRepository.getBroadcastAddresses()).thenReturn(List.of(BROADCAST_1));

        manager(MAC_ADDRESS, PASSWORD).sendWakeOnLanPackage(PASSWORD, OTHER_MAC_ADDRESS);

        verify(networkRepository).sendMagicPacket(MacAddress.parse(OTHER_MAC_ADDRESS), BROADCAST_1);
    }

    @Test
    void shouldIgnoreRequestWithWrongPassword() {
        manager(MAC_ADDRESS, PASSWORD).sendWakeOnLanPackage("wrong");
        manager(MAC_ADDRESS, PASSWORD).sendWakeOnLanPackage("wrong", OTHER_MAC_ADDRESS);
        manager(MAC_ADDRESS, PASSWORD).sendWakeOnLanPackage(null, OTHER_MAC_ADDRESS);
        manager(MAC_ADDRESS, PASSWORD).sendWakeOnLanPackage("", OTHER_MAC_ADDRESS);
        manager(MAC_ADDRESS, PASSWORD).sendWakeOnLanPackage(PASSWORD + "x", OTHER_MAC_ADDRESS);
        manager(MAC_ADDRESS, PASSWORD).sendWakeOnLanPackage(PASSWORD.substring(1), OTHER_MAC_ADDRESS);
        manager(MAC_ADDRESS, PASSWORD).sendWakeOnLanPackage(PASSWORD.toLowerCase(), OTHER_MAC_ADDRESS);

        verifyNoInteractions(networkRepository);
    }

    @Test
    void shouldRejectEveryRequestIfPasswordIsNotConfigured() {
        manager(MAC_ADDRESS, "").sendWakeOnLanPackage("");
        manager(MAC_ADDRESS, null).sendWakeOnLanPackage(null);
        manager(MAC_ADDRESS, " ").sendWakeOnLanPackage("anything", OTHER_MAC_ADDRESS);

        verifyNoInteractions(networkRepository);
    }

    @Test
    void shouldIgnoreRequestIfConfiguredMacAddressIsMissingOrInvalid() {
        manager("", PASSWORD).sendWakeOnLanPackage(PASSWORD);
        manager(null, PASSWORD).sendWakeOnLanPackage(PASSWORD);
        manager("not-a-mac", PASSWORD).sendWakeOnLanPackage(PASSWORD);

        verifyNoInteractions(networkRepository);
    }

    @Test
    void shouldRejectInvalidMacAddressBeforeCheckingPassword() {
        NetworkManager manager = manager(MAC_ADDRESS, PASSWORD);

        assertThatThrownBy(() -> manager.sendWakeOnLanPackage(PASSWORD, "00-0*-00"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> manager.sendWakeOnLanPackage("wrong", "00-0*-00"))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(networkRepository);
    }

    @Test
    void shouldContinueWithOtherNetworksIfSendingFails() throws IOException {
        when(networkRepository.getBroadcastAddresses()).thenReturn(List.of(BROADCAST_1, BROADCAST_2));
        doThrow(new IOException("network unreachable"))
                .when(networkRepository).sendMagicPacket(any(), any());

        manager(MAC_ADDRESS, PASSWORD).sendWakeOnLanPackage(PASSWORD);

        verify(networkRepository).sendMagicPacket(MacAddress.parse(MAC_ADDRESS), BROADCAST_2);
    }

    @Test
    void shouldNotFailWithoutBroadcastAddresses() {
        when(networkRepository.getBroadcastAddresses()).thenReturn(List.of());

        manager(MAC_ADDRESS, NetworkManager.DEFAULT_PASSWORD).sendWakeOnLanPackage(NetworkManager.DEFAULT_PASSWORD);

        verify(networkRepository).getBroadcastAddresses();
    }

    private NetworkManager manager(String macAddress, String password) {
        return new NetworkManager(networkRepository, macAddress, password);
    }

    private static InetAddress address(int... octets) {
        try {
            byte[] bytes = new byte[octets.length];
            for (int i = 0; i < octets.length; i++) {
                bytes[i] = (byte) octets[i];
            }
            return InetAddress.getByAddress(bytes);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
