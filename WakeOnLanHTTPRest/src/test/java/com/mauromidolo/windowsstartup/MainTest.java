package com.mauromidolo.windowsstartup;

import com.mauromidolo.windowsstartup.wakeonlan.MacAddress;
import com.mauromidolo.windowsstartup.wakeonlan.NetworkRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.mockito.MockedStatic;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.net.InetAddress;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {"mac.address=00-11-22-33-44-55", "security.password=IntegrationTest"})
class MainTest {

    @Autowired
    private WebApplicationContext context;

    @MockitoBean
    private NetworkRepository networkRepository;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    void shouldWireTheApplicationAndWakeUpTheConfiguredComputer() throws Exception {
        InetAddress broadcast = InetAddress.getByName("192.168.1.255");
        when(networkRepository.getBroadcastAddresses()).thenReturn(List.of(broadcast));

        mockMvc.perform(get("/command/status")).andExpect(status().isOk());
        mockMvc.perform(get("/command/start/{password}", "IntegrationTest")).andExpect(status().isOk());

        verify(networkRepository).sendMagicPacket(MacAddress.parse("00:11:22:33:44:55"), broadcast);
    }

    @Test
    void shouldNotWakeUpWithWrongPassword() throws Exception {
        mockMvc.perform(get("/command/start/{password}", "wrong")).andExpect(status().isOk());
        mockMvc.perform(get("/command/start/{password}/{mac}", "wrong", "AA:BB:CC:DD:EE:FF")).andExpect(status().isOk());
        mockMvc.perform(get("/command/start/{password}/{mac}", "wrong", "AA:BB")).andExpect(status().isBadRequest());

        verify(networkRepository, never()).sendMagicPacket(any(), any());
    }

    @Test
    void mainShouldStartTheSpringApplication() {
        String[] args = {"--server.port=9090"};
        try (MockedStatic<SpringApplication> springApplication = mockStatic(SpringApplication.class)) {
            Main.main(args);

            springApplication.verify(() -> SpringApplication.run(Main.class, args));
        }
    }
}
