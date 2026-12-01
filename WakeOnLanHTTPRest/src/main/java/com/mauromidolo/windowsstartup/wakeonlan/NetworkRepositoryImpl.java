package com.mauromidolo.windowsstartup.wakeonlan;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.InterfaceAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

@Repository
public class NetworkRepositoryImpl implements NetworkRepository {

    private static final Logger LOGGER = LoggerFactory.getLogger(NetworkRepositoryImpl.class);

    private final int port;

    public NetworkRepositoryImpl(@Value("${wol.port:9}") int port) {
        this.port = port;
    }

    @Override
    public void sendMagicPacket(MacAddress macAddress, InetAddress broadcastAddress) throws IOException {
        byte[] payload = macAddress.toMagicPacket();
        DatagramPacket packet = new DatagramPacket(payload, payload.length, broadcastAddress, port);
        try (DatagramSocket socket = new DatagramSocket()) {
            socket.setBroadcast(true);
            socket.send(packet);
        }
    }

    @Override
    public List<InetAddress> getBroadcastAddresses() {
        try {
            return Collections.list(NetworkInterface.getNetworkInterfaces()).stream()
                    .filter(NetworkRepositoryImpl::isActiveAndNotLoopback)
                    .flatMap(networkInterface -> networkInterface.getInterfaceAddresses().stream())
                    .map(InterfaceAddress::getBroadcast)
                    .filter(Objects::nonNull)
                    .distinct()
                    .toList();
        } catch (SocketException e) {
            LOGGER.error("Unable to list the network interfaces", e);
            return List.of();
        }
    }

    private static boolean isActiveAndNotLoopback(NetworkInterface networkInterface) {
        try {
            return networkInterface.isUp() && !networkInterface.isLoopback();
        } catch (SocketException e) {
            return false;
        }
    }
}
