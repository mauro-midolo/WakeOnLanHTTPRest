package com.mauromidolo.windowsstartup.wakeonlan;

public interface Manager {

    /**
     * Wakes up the computer configured with the {@code mac.address} property.
     */
    void sendWakeOnLanPackage(String password);

    /**
     * Wakes up the computer with the given MAC address.
     *
     * @throws IllegalArgumentException if the MAC address is not valid
     */
    void sendWakeOnLanPackage(String password, String macAddress);
}
