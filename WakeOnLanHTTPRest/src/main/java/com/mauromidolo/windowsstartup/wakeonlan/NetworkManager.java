package com.mauromidolo.windowsstartup.wakeonlan;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.List;

@Service
public class NetworkManager implements Manager {

    static final String DEFAULT_PASSWORD = "MyPassword";

    private static final Logger LOGGER = LoggerFactory.getLogger(NetworkManager.class);

    private final NetworkRepository networkRepository;
    private final String defaultMacAddress;
    private final byte[] passwordDigest;

    public NetworkManager(NetworkRepository networkRepository,
                          @Value("${mac.address:}") String defaultMacAddress,
                          @Value("${security.password:}") String securityPassword) {
        this.networkRepository = networkRepository;
        this.defaultMacAddress = defaultMacAddress == null ? "" : defaultMacAddress.trim();
        this.passwordDigest = isBlank(securityPassword) ? null : sha256(securityPassword);
        logConfigurationProblems(securityPassword);
    }

    @Override
    public void sendWakeOnLanPackage(String password) {
        if (!MacAddress.isValid(defaultMacAddress)) {
            LOGGER.warn("Wake-on-LAN request ignored: 'mac.address' is missing or not valid in server.properties");
            return;
        }
        sendWakeOnLanPackage(password, defaultMacAddress);
    }

    @Override
    public void sendWakeOnLanPackage(String password, String macAddress) {
        // The MAC address is validated before the password, so that the outcome
        // of a request with an invalid MAC address does not reveal anything about the password.
        MacAddress target = MacAddress.parse(macAddress);
        if (!isPasswordValid(password)) {
            LOGGER.warn("Wake-on-LAN request rejected: wrong or missing password");
            return;
        }
        List<InetAddress> broadcastAddresses = networkRepository.getBroadcastAddresses();
        if (broadcastAddresses.isEmpty()) {
            LOGGER.warn("Wake-on-LAN request for {} not sent: no active network interface with a broadcast address", target);
            return;
        }
        for (InetAddress broadcastAddress : broadcastAddresses) {
            try {
                networkRepository.sendMagicPacket(target, broadcastAddress);
                LOGGER.info("Magic packet for {} sent to {}", target, broadcastAddress.getHostAddress());
            } catch (IOException e) {
                LOGGER.error("Unable to send the magic packet for {} to {}", target, broadcastAddress.getHostAddress(), e);
            }
        }
    }

    private boolean isPasswordValid(String password) {
        if (passwordDigest == null || isBlank(password)) {
            return false;
        }
        // Constant-time comparison of fixed-length digests: no timing information about the stored password
        return MessageDigest.isEqual(passwordDigest, sha256(password));
    }

    private void logConfigurationProblems(String securityPassword) {
        if (passwordDigest == null) {
            LOGGER.error("'security.password' is not set: every Wake-on-LAN request will be rejected");
        } else if (DEFAULT_PASSWORD.equals(securityPassword)) {
            LOGGER.warn("'security.password' is still the default one: change it in server.properties");
        }
        if (!defaultMacAddress.isEmpty() && !MacAddress.isValid(defaultMacAddress)) {
            LOGGER.error("'mac.address' is not a valid MAC address: {}", defaultMacAddress);
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static byte[] sha256(String value) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }
}
