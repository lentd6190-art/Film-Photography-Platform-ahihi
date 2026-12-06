package com.lentd6190art.fpp.booking.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Date;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

        private static final String TEST_SECRET = Base64.getEncoder().encodeToString(
                        "booking-service-test-secret-key-32-bytes-minimum"
                                        .getBytes(StandardCharsets.UTF_8));

        private static final String OTHER_SECRET = Base64.getEncoder().encodeToString(
                        "another-test-secret-key-32-bytes-minimum"
                                        .getBytes(StandardCharsets.UTF_8));

        private JwtService jwtService;
        private SecretKey testSecretKey;
        private SecretKey otherSecretKey;

        @BeforeEach
        void setUp() {
                jwtService = new JwtService(TEST_SECRET);

                testSecretKey = Keys.hmacShaKeyFor(
                                Base64.getDecoder().decode(TEST_SECRET));

                otherSecretKey = Keys.hmacShaKeyFor(
                                Base64.getDecoder().decode(OTHER_SECRET));
        }

        @Test
        void parseToken_shouldReturnClaims_whenTokenIsValid() {
                UUID userId = UUID.randomUUID();

                String token = Jwts.builder()
                                .subject(userId.toString())
                                .claim("roles", List.of("PHOTOGRAPHER"))
                                .issuedAt(new Date())
                                .expiration(new Date(System.currentTimeMillis() + 60_000))
                                .signWith(testSecretKey)
                                .compact();

                Claims claims = jwtService.parseToken(token);

                assertThat(claims.getSubject()).isEqualTo(userId.toString());
                assertThat(claims.get("roles", List.class))
                                .containsExactly("PHOTOGRAPHER");
        }

        @Test
        void parseToken_shouldThrowException_whenSignatureIsInvalid() {
                String token = Jwts.builder()
                                .subject(UUID.randomUUID().toString())
                                .claim("roles", List.of("PHOTOGRAPHER"))
                                .issuedAt(new Date())
                                .expiration(new Date(System.currentTimeMillis() + 60_000))
                                .signWith(otherSecretKey)
                                .compact();

                assertThatThrownBy(() -> jwtService.parseToken(token))
                                .isInstanceOf(RuntimeException.class);
        }

        @Test
        void parseToken_shouldThrowException_whenTokenIsExpired() {
                String token = Jwts.builder()
                                .subject(UUID.randomUUID().toString())
                                .claim("roles", List.of("PHOTOGRAPHER"))
                                .issuedAt(new Date(System.currentTimeMillis() - 120_000))
                                .expiration(new Date(System.currentTimeMillis() - 60_000))
                                .signWith(testSecretKey)
                                .compact();

                assertThatThrownBy(() -> jwtService.parseToken(token))
                                .isInstanceOf(RuntimeException.class);
        }
}