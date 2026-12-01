package com.mauromidolo.windowsstartup.rest;

import com.mauromidolo.windowsstartup.wakeonlan.Manager;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/command")
public class HttpRest {

    static final Map<String, String> SUCCESS = Map.of("Status", "OK");
    static final Map<String, String> INVALID_MAC_ADDRESS = Map.of("Status", "KO", "Error", "Invalid MAC address");

    private final Manager networkManager;

    public HttpRest(Manager networkManager) {
        this.networkManager = networkManager;
    }

    /**
     * For security reasons the response is always OK, even when the password is wrong.
     */
    @GetMapping("/start/{password}")
    public ResponseEntity<Map<String, String>> startComputer(@PathVariable("password") String password) {
        networkManager.sendWakeOnLanPackage(password);
        return ResponseEntity.ok(SUCCESS);
    }

    /**
     * For security reasons the response is always OK, even when the password is wrong.
     * A malformed MAC address is answered with 400 Bad Request.
     */
    @GetMapping("/start/{password}/{macAddress}")
    public ResponseEntity<Map<String, String>> startComputer(@PathVariable("password") String password,
                                                             @PathVariable("macAddress") String macAddress) {
        networkManager.sendWakeOnLanPackage(password, macAddress);
        return ResponseEntity.ok(SUCCESS);
    }

    @GetMapping("/status")
    public ResponseEntity<Map<String, String>> checkServer() {
        return ResponseEntity.ok(SUCCESS);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> handleInvalidMacAddress() {
        return ResponseEntity.badRequest().body(INVALID_MAC_ADDRESS);
    }
}
