package com.mauromidolo.windowsstartup.wakeonlan;

import java.io.IOException;
import java.net.InetAddress;
import java.util.List;

public interface NetworkRepository {

    /**
     * Sends the Wake-on-LAN magic packet for the given MAC address to the given broadcast address.
     */
    void sendMagicPacket(MacAddress macAddress, InetAddress broadcastAddress) throws IOException;

    /**
     * @return the broadcast addresses of all the active, non-loopback network interfaces
     */
    List<InetAddress> getBroadcastAddresses();
}
