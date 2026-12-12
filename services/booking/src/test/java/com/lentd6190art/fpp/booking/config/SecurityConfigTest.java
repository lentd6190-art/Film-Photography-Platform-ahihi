package com.lentd6190art.fpp.booking.config;

import com.lentd6190art.fpp.booking.security.JwtAuthenticationFilter;
import com.lentd6190art.fpp.booking.security.JwtService;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.ResponseEntity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Date;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = SecurityConfigTest.TestController.class)
@Import({
                SecurityConfig.class,
                JwtAuthenticationFilter.class,
                SecurityConfigTest.TestSecurityConfiguration.class,
                SecurityConfigTest.TestController.class
})
class SecurityConfigTest {

        private static final String TEST_SECRET = Base64.getEncoder().encodeToString(
                        "booking-service-test-secret-key-32-bytes-minimum"
                                        .getBytes(StandardCharsets.UTF_8));

        private static final String OTHER_SECRET = Base64.getEncoder().encodeToString(
                        "another-test-secret-key-32-bytes-minimum"
                                        .getBytes(StandardCharsets.UTF_8));

        private static final SecretKey TEST_SECRET_KEY = Keys.hmacShaKeyFor(Base64.getDecoder().decode(TEST_SECRET));

        private static final SecretKey OTHER_SECRET_KEY = Keys.hmacShaKeyFor(Base64.getDecoder().decode(OTHER_SECRET));

        @Autowired
        private MockMvc mockMvc;

        @MockitoBean
        private JwtService jwtService;

        @BeforeEach
        void setUp() {
                when(jwtService.parseToken(anyString()))
                                .thenAnswer(invocation -> {
                                        String token = invocation.getArgument(0);
                                        return Jwts.parser()
                                                        .verifyWith(TEST_SECRET_KEY)
                                                        .build()
                                                        .parseSignedClaims(token)
                                                        .getPayload();
                                });
        }

        @Test
        void healthEndpoint_shouldBeAccessibleWithoutToken() throws Exception {
                mockMvc.perform(get("/actuator/health"))
                                .andExpect(status().isOk());
        }

        @Test
        void reservations_shouldReturnUnauthorized_whenTokenIsMissing()
                        throws Exception {

                mockMvc.perform(get("/api/reservations"))
                                .andExpect(status().isUnauthorized());
        }

        @Test
        void reservations_shouldPassSecurity_whenPhotographerTokenIsValid()
                        throws Exception {

                String token = createToken(
                                UUID.randomUUID().toString(),
                                List.of("PHOTOGRAPHER"),
                                TEST_SECRET_KEY);

                mockMvc.perform(get("/api/reservations")
                                .header("Authorization", "Bearer " + token))
                                .andExpect(status().isOk());
        }

        @Test
        void reservations_shouldReturnForbidden_whenProviderTokenIsUsed()
                        throws Exception {

                String token = createToken(
                                UUID.randomUUID().toString(),
                                List.of("SERVICE_PROVIDER"),
                                TEST_SECRET_KEY);

                mockMvc.perform(get("/api/reservations")
                                .header("Authorization", "Bearer " + token))
                                .andExpect(status().isForbidden());
        }

        @Test
        void reservations_shouldReturnUnauthorized_whenSignatureIsInvalid()
                        throws Exception {

                String token = createToken(
                                UUID.randomUUID().toString(),
                                List.of("PHOTOGRAPHER"),
                                OTHER_SECRET_KEY);

                mockMvc.perform(get("/api/reservations")
                                .header("Authorization", "Bearer " + token))
                                .andExpect(status().isUnauthorized());
        }

        @Test
        void reservations_shouldReturnForbidden_whenUserHasNoPhotographerRole()
                        throws Exception {

                String token = createToken(
                                UUID.randomUUID().toString(),
                                List.of("ADMINISTRATOR"),
                                TEST_SECRET_KEY);

                mockMvc.perform(get("/api/reservations")
                                .header("Authorization", "Bearer " + token))
                                .andExpect(status().isForbidden());
        }

        @Test
        void unknownEndpoint_shouldBeForbidden_whenNoAuthorizationRuleExists()
                        throws Exception {

                String token = createToken(
                                UUID.randomUUID().toString(),
                                List.of("PHOTOGRAPHER"),
                                TEST_SECRET_KEY);

                mockMvc.perform(get("/api/unknown")
                                .header("Authorization", "Bearer " + token))
                                .andExpect(status().isForbidden());
        }

        private String createToken(
                        String subject,
                        List<String> roles,
                        SecretKey signingKey) {
                return Jwts.builder()
                                .subject(subject)
                                .claim("roles", roles)
                                .issuedAt(new Date())
                                .expiration(new Date(System.currentTimeMillis() + 60_000))
                                .signWith(signingKey)
                                .compact();
        }

        /**
         * Enables Spring Security infrastructure for the MVC test slice.
         * This provides HttpSecurity required by SecurityConfig.
         */
        @Configuration
        @EnableWebSecurity
        static class TestSecurityConfiguration {
                @Bean
                FilterRegistrationBean<JwtAuthenticationFilter> jwtAuthenticationFilterRegistration(
                                JwtAuthenticationFilter jwtAuthenticationFilter) {
                        FilterRegistrationBean<JwtAuthenticationFilter> registration = new FilterRegistrationBean<>(
                                        jwtAuthenticationFilter);

                        // JWT filter chỉ chạy bên trong Spring Security filter chain.
                        // Không đăng ký nó thêm một lần như Servlet filter độc lập.
                        registration.setEnabled(false);

                        return registration;
                }
        }

        @RestController
        public static class TestController {

                @GetMapping("/actuator/health")
                public ResponseEntity<String> health() {
                        return ResponseEntity.ok("UP");
                }

                @GetMapping("/api/reservations")
                public ResponseEntity<String> reservations() {
                        return ResponseEntity.ok("Reservations");
                }
        }
}