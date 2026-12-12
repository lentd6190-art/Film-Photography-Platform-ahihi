package com.lentd6190art.fpp.booking.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;
import java.util.Date;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class JwtAuthenticationFilterTest {

        private static final String TEST_SECRET = Base64.getEncoder().encodeToString(
                        "booking-service-test-secret-key-32-bytes-minimum"
                                        .getBytes(StandardCharsets.UTF_8));

        private static final String OTHER_SECRET = Base64.getEncoder().encodeToString(
                        "another-test-secret-key-32-bytes-minimum"
                                        .getBytes(StandardCharsets.UTF_8));

        private JwtAuthenticationFilter filter;
        private SecretKey testSecretKey;
        private SecretKey otherSecretKey;

        @BeforeEach
        void setUp() {
                JwtService jwtService = new JwtService(TEST_SECRET);
                filter = new JwtAuthenticationFilter(jwtService);

                testSecretKey = Keys.hmacShaKeyFor(
                                Base64.getDecoder().decode(TEST_SECRET));

                otherSecretKey = Keys.hmacShaKeyFor(
                                Base64.getDecoder().decode(OTHER_SECRET));

                SecurityContextHolder.clearContext();
        }

        @AfterEach
        void tearDown() {
                SecurityContextHolder.clearContext();
        }

        @Test
        void doFilter_shouldAuthenticatePhotographer_whenTokenIsValid()
                        throws Exception {

                UUID userId = UUID.randomUUID();
                String token = createToken(
                                userId.toString(),
                                List.of("PHOTOGRAPHER"),
                                testSecretKey);

                executeFilter(token);

                Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

                assertThat(authentication).isNotNull();
                assertThat(authentication.getPrincipal())
                                .isEqualTo(userId.toString());
                assertThat(authentication.getAuthorities())
                                .extracting("authority")
                                .containsExactly("ROLE_PHOTOGRAPHER");
                assertThat(authentication.isAuthenticated()).isTrue();
        }

        @Test
        void doFilter_shouldAssignProviderRole_whenTokenContainsProviderRole()
                        throws Exception {

                String token = createToken(
                                UUID.randomUUID().toString(),
                                List.of("SERVICE_PROVIDER"),
                                testSecretKey);

                executeFilter(token);

                Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

                assertThat(authentication).isNotNull();
                assertThat(authentication.getAuthorities())
                                .extracting("authority")
                                .containsExactly("ROLE_SERVICE_PROVIDER");
        }

        @Test
        void doFilter_shouldAttachProviderDetails_whenProviderIdClaimIsValid()
                throws Exception {

        UUID providerId = UUID.randomUUID();

        String token = Jwts.builder()
                .subject(UUID.randomUUID().toString())
                .claim("roles", List.of("SERVICE_PROVIDER"))
                .claim("providerId", providerId.toString())
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(testSecretKey)
                .compact();

        executeFilter(token);

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        assertThat(authentication).isNotNull();
        assertThat(authentication.getDetails())
                .isInstanceOf(ProviderAuthenticationDetails.class);

        ProviderAuthenticationDetails details =
                (ProviderAuthenticationDetails) authentication.getDetails();

        assertThat(details.providerId()).isEqualTo(providerId);
        }

        @Test
        void doFilter_shouldNotAttachProviderDetails_whenPhotographerHasNoProviderId()
                throws Exception {

        String token = createToken(
                UUID.randomUUID().toString(),
                List.of("PHOTOGRAPHER"),
                testSecretKey);

        executeFilter(token);

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        assertThat(authentication).isNotNull();
        assertThat(authentication.getDetails()).isNull();
        }

        @Test
        void doFilter_shouldNotAuthenticate_whenSubjectIsMissing()
                        throws Exception {

                String token = createToken(
                                null,
                                List.of("PHOTOGRAPHER"),
                                testSecretKey);

                executeFilter(token);

                assertThat(SecurityContextHolder.getContext().getAuthentication())
                                .isNull();
        }

        @Test
        void doFilter_shouldNotAuthenticate_whenSubjectIsNotUuid()
                        throws Exception {

                String token = createToken(
                                "invalid-user-id",
                                List.of("PHOTOGRAPHER"),
                                testSecretKey);

                executeFilter(token);

                assertThat(SecurityContextHolder.getContext().getAuthentication())
                                .isNull();
        }

        @Test
        void doFilter_shouldNotAuthenticate_whenRolesClaimIsMissing()
                        throws Exception {

                String token = createTokenWithoutRoles(
                                UUID.randomUUID().toString(),
                                testSecretKey);

                executeFilter(token);

                assertThat(SecurityContextHolder.getContext().getAuthentication())
                                .isNull();
        }

        @Test
        void doFilter_shouldNotAuthenticate_whenRolesClaimIsNotCollection()
                        throws Exception {

                String token = createToken(
                                UUID.randomUUID().toString(),
                                "PHOTOGRAPHER",
                                testSecretKey);

                executeFilter(token);

                assertThat(SecurityContextHolder.getContext().getAuthentication())
                                .isNull();
        }

        @Test
        void doFilter_shouldNotAuthenticate_whenRoleValueIsInvalid()
                        throws Exception {

                String token = createToken(
                                UUID.randomUUID().toString(),
                                Arrays.asList("PHOTOGRAPHER", 123),
                                testSecretKey);

                executeFilter(token);

                assertThat(SecurityContextHolder.getContext().getAuthentication())
                                .isNull();
        }

        @Test
        void doFilter_shouldClearContext_whenTokenSignatureIsInvalid()
                        throws Exception {

                String token = createToken(
                                UUID.randomUUID().toString(),
                                List.of("PHOTOGRAPHER"),
                                otherSecretKey);

                executeFilter(token);

                assertThat(SecurityContextHolder.getContext().getAuthentication())
                                .isNull();
        }

        @Test
        void doFilter_shouldContinueWithoutAuthentication_whenBearerTokenIsMissing()
                        throws Exception {

                FilterChain chain = mock(FilterChain.class);

                MockHttpServletRequest request = new MockHttpServletRequest();
                MockHttpServletResponse response = new MockHttpServletResponse();

                filter.doFilter(request, response, chain);

                assertThat(SecurityContextHolder.getContext().getAuthentication())
                                .isNull();

                verify(chain).doFilter(request, response);
        }

        @Test
        void doFilter_shouldNotOverwriteExistingAuthentication()
                        throws Exception {

                Authentication existingAuthentication = UsernamePasswordAuthenticationToken.authenticated(
                                "existing-user",
                                null,
                                List.of(new SimpleGrantedAuthority("ROLE_ADMINISTRATOR")));

                SecurityContextHolder.getContext()
                                .setAuthentication(existingAuthentication);

                String token = createToken(
                                UUID.randomUUID().toString(),
                                List.of("PHOTOGRAPHER"),
                                testSecretKey);

                executeFilter(token);

                assertThat(SecurityContextHolder.getContext().getAuthentication())
                                .isSameAs(existingAuthentication);
        }

        private void executeFilter(String token) throws Exception {
                FilterChain chain = mock(FilterChain.class);

                MockHttpServletRequest request = new MockHttpServletRequest();
                request.addHeader("Authorization", "Bearer " + token);

                MockHttpServletResponse response = new MockHttpServletResponse();

                filter.doFilter(request, response, chain);

                verify(chain).doFilter(request, response);
        }

        private String createToken(
                        String subject,
                        Object roles,
                        SecretKey signingKey) {
                var builder = Jwts.builder();

                if (subject != null) {
                        builder.subject(subject);
                }

                if (roles != null) {
                        builder.claim("roles", roles);
                }

                return builder
                                .issuedAt(new Date())
                                .expiration(new Date(System.currentTimeMillis() + 60_000))
                                .signWith(signingKey)
                                .compact();
        }

        private String createTokenWithoutRoles(
                        String subject,
                        SecretKey signingKey) {
                return Jwts.builder()
                                .subject(subject)
                                .issuedAt(new Date())
                                .expiration(new Date(System.currentTimeMillis() + 60_000))
                                .signWith(signingKey)
                                .compact();
        }
}