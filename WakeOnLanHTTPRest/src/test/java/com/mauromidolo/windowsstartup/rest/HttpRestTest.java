package com.mauromidolo.windowsstartup.rest;

import com.mauromidolo.windowsstartup.wakeonlan.Manager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class HttpRestTest {

    private static final String PASSWORD = "PASSWORD";
    private static final String OK = "{\"Status\":\"OK\"}";

    @Mock
    private Manager manager;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new HttpRest(manager)).build();
    }

    @Test
    void shouldReturnStatus() throws Exception {
        mockMvc.perform(get("/command/status"))
                .andExpect(status().isOk())
                .andExpect(content().json(OK, true));
        verifyNoInteractions(manager);
    }

    @Test
    void shouldStartConfiguredComputer() throws Exception {
        mockMvc.perform(get("/command/start/{password}", PASSWORD))
                .andExpect(status().isOk())
                .andExpect(content().json(OK, true));
        verify(manager).sendWakeOnLanPackage(PASSWORD);
    }

    @Test
    void shouldStartGivenComputer() throws Exception {
        mockMvc.perform(get("/command/start/{password}/{mac}", PASSWORD, "00:11:22:33:44:55"))
                .andExpect(status().isOk())
                .andExpect(content().json(OK, true));
        verify(manager).sendWakeOnLanPackage(PASSWORD, "00:11:22:33:44:55");
    }

    @Test
    void shouldReturnBadRequestForInvalidMacAddress() throws Exception {
        doThrow(new IllegalArgumentException("Invalid MAC address"))
                .when(manager).sendWakeOnLanPackage(PASSWORD, "invalid");

        mockMvc.perform(get("/command/start/{password}/{mac}", PASSWORD, "invalid"))
                .andExpect(status().isBadRequest())
                .andExpect(content().json("{\"Status\":\"KO\",\"Error\":\"Invalid MAC address\"}", true));
    }
}
