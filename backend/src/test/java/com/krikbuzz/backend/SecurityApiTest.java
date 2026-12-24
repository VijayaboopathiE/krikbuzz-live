package com.krikbuzz.backend;

import com.krikbuzz.backend.config.CorsConfig;
import com.krikbuzz.backend.config.SecurityConfig;
import com.krikbuzz.backend.controller.MatchController;
import com.krikbuzz.backend.dto.BallResponse;
import com.krikbuzz.backend.security.SecurityExceptionHandler;
import com.krikbuzz.backend.service.BallService;
import com.krikbuzz.backend.service.MatchService;
import com.krikbuzz.backend.simulator.BallSimulator;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(MatchController.class)
@Import({
        SecurityConfig.class,
        SecurityExceptionHandler.class,
        CorsConfig.class
})
class SecurityApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtEncoder jwtEncoder;

    @MockitoBean
    private MatchService matchService;

    @MockitoBean
    private BallService ballService;

    @MockitoBean
    private BallSimulator ballSimulator;

    @DynamicPropertySource
    static void testProperties(DynamicPropertyRegistry registry) {

        byte[] bytes = new byte[32];

        new SecureRandom().nextBytes(bytes);

        String key = Base64.getEncoder()
                .encodeToString(bytes);

        registry.add("jwt.secret", () -> key);
    }

    private String generateToken(String role) {

        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject("7")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(3600))
                .claim("role", role)
                .build();

        JwsHeader header = JwsHeader
                .with(MacAlgorithm.HS256)
                .build();

        return jwtEncoder.encode(
                JwtEncoderParameters.from(header, claims)
        ).getTokenValue();
    }

    @Test
    void shouldRejectRequestWithoutToken() throws Exception {

        mockMvc.perform(
                        post("/api/matches/demo/simulate")
                )
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(ballSimulator);
    }

    @Test
    void shouldRejectFanFromAdminApi() throws Exception {

        String token = generateToken("FAN");

        mockMvc.perform(
                        post("/api/matches/demo/simulate")
                                .header("Authorization", "Bearer " + token)
                )
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        verifyNoInteractions(ballSimulator);
    }

    @Test
    void shouldAllowAdminToSimulate() throws Exception {

        String token = generateToken("ADMIN");

        BallResponse ball = new BallResponse();

        ball.setType("ball");
        ball.setMatchId("demo");
        ball.setSeq(1L);

        when(ballSimulator.simulateBall("demo"))
                .thenReturn(ball);

        mockMvc.perform(
                        post("/api/matches/demo/simulate")
                                .header("Authorization", "Bearer " + token)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("ball"))
                .andExpect(jsonPath("$.seq").value(1));

        verify(ballSimulator).simulateBall("demo");
    }

    @Test
    void shouldRejectInvalidToken() throws Exception {

        mockMvc.perform(
                        post("/api/matches/demo/simulate")
                                .header("Authorization", "Bearer invalid-token")
                )
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(ballSimulator);
    }
}