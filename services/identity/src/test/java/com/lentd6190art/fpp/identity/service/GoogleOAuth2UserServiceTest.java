package com.lentd6190art.fpp.identity.service;

import com.lentd6190art.fpp.identity.entity.OAuthAccount;
import com.lentd6190art.fpp.identity.entity.Role;
import com.lentd6190art.fpp.identity.entity.User;
import com.lentd6190art.fpp.identity.repository.OAuthAccountRepository;
import com.lentd6190art.fpp.identity.repository.RoleRepository;
import com.lentd6190art.fpp.identity.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GoogleOAuth2UserServiceTest {

    @Mock
    private OAuthAccountRepository oauthAccountRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private OidcUserService delegate;

    @Mock
    private OidcUserRequest userRequest;

    @Mock
    private ClientRegistration clientRegistration;

    @Mock
    private OidcUser googleUser;

    private GoogleOAuth2UserService service;

    @BeforeEach
    void setUp() {
        service = new GoogleOAuth2UserService(
                oauthAccountRepository,
                userRepository,
                roleRepository,
                passwordEncoder,
                delegate
        );

        when(userRequest.getClientRegistration())
                .thenReturn(clientRegistration);
        when(clientRegistration.getRegistrationId()).thenReturn("google");
    }

    private void mockGoogleProfile(
            String subject,
            String email,
            String name,
            boolean verified
    ) {
        when(delegate.loadUser(userRequest)).thenReturn(googleUser);

        when(googleUser.getAttributes()).thenReturn(Map.of(
                "sub", subject,
                "email", email,
                "name", name,
                "email_verified", verified
        ));
    }

    @Test
    void loadUser_shouldReturnLinkedUserWhenGoogleAccountAlreadyExists() {
        User user = mock(User.class);
        OAuthAccount account = mock(OAuthAccount.class);

        mockGoogleProfile("google-123", "user@example.com", "User", true);

        when(oauthAccountRepository.findByProviderAndProviderSubject(
                "google", "google-123"
        )).thenReturn(Optional.of(account));
        when(account.getUser()).thenReturn(user);
        when(user.isActive()).thenReturn(true);

        OidcUser result = service.loadUser(userRequest);

        assertSame(googleUser, result);
        verify(userRepository, never()).findByEmail(any());
        verify(oauthAccountRepository, never()).save(any());
    }

    @Test
    void loadUser_shouldLinkVerifiedEmailToExistingPlatformUser() {
        User user = mock(User.class);

        mockGoogleProfile(
                "google-456",
                " EXISTING@EXAMPLE.COM ",
                "Existing User",
                true
        );

        when(oauthAccountRepository.findByProviderAndProviderSubject(
                "google", "google-456"
        )).thenReturn(Optional.empty());

        when(userRepository.findByEmail("existing@example.com"))
                .thenReturn(Optional.of(user));
        when(user.isActive()).thenReturn(true);

        OidcUser result = service.loadUser(userRequest);

        assertSame(googleUser, result);
        verify(oauthAccountRepository).save(any(OAuthAccount.class));
        verify(roleRepository, never()).findByName("PHOTOGRAPHER");
    }

    @Test
    void loadUser_shouldCreateNewPhotographerWhenGoogleAccountIsVerified() {
        Role role = mock(Role.class);
        User savedUser = mock(User.class);

        mockGoogleProfile(
                "google-789",
                "new@example.com",
                "New Photographer",
                true
        );

        when(oauthAccountRepository.findByProviderAndProviderSubject(
                "google", "google-789"
        )).thenReturn(Optional.empty());

        when(userRepository.findByEmail("new@example.com"))
                .thenReturn(Optional.empty());
        when(roleRepository.findByName("PHOTOGRAPHER"))
                .thenReturn(Optional.of(role));
        when(passwordEncoder.encode(any()))
                .thenReturn("encoded-random-password");
        when(userRepository.save(any(User.class)))
                .thenReturn(savedUser);
        when(savedUser.isActive()).thenReturn(true);

        OidcUser result = service.loadUser(userRequest);

        assertSame(googleUser, result);

        verify(userRepository).save(argThat(user ->
                user.getEmail().equals("new@example.com")
                        && user.getFullName().equals("New Photographer")
                        && user.getPasswordHash().equals("encoded-random-password")
                        && user.getRoles().contains(role)
        ));

        verify(oauthAccountRepository).save(any(OAuthAccount.class));
    }

    @Test
    void loadUser_shouldRejectUnverifiedEmail() {
        mockGoogleProfile(
                "google-unverified",
                "unverified@example.com",
                "Unverified",
                false
        );

        when(oauthAccountRepository.findByProviderAndProviderSubject(
                "google", "google-unverified"
        )).thenReturn(Optional.empty());

        OAuth2AuthenticationException exception = assertThrows(
                OAuth2AuthenticationException.class,
                () -> service.loadUser(userRequest)
        );

        assertEquals("unverified_email",
                exception.getError().getErrorCode());

        verify(userRepository, never()).save(any());
        verify(oauthAccountRepository, never()).save(any());
    }

    @Test
    void loadUser_shouldRejectDisabledPlatformAccount() {
        User user = mock(User.class);
        OAuthAccount account = mock(OAuthAccount.class);

        mockGoogleProfile(
                "google-disabled",
                "disabled@example.com",
                "Disabled",
                true
        );

        when(oauthAccountRepository.findByProviderAndProviderSubject(
                "google", "google-disabled"
        )).thenReturn(Optional.of(account));
        when(account.getUser()).thenReturn(user);
        when(user.isActive()).thenReturn(false);

        OAuth2AuthenticationException exception = assertThrows(
                OAuth2AuthenticationException.class,
                () -> service.loadUser(userRequest)
        );

        assertEquals("account_disabled",
                exception.getError().getErrorCode());
    }

    @Test
    void loadUser_shouldRejectUnsupportedProvider() {
        when(userRequest.getClientRegistration())
                .thenReturn(clientRegistration);
        when(clientRegistration.getRegistrationId()).thenReturn("facebook");

        OAuth2AuthenticationException exception = assertThrows(
                OAuth2AuthenticationException.class,
                () -> service.loadUser(userRequest)
        );

        assertEquals("unsupported_provider",
                exception.getError().getErrorCode());

        verifyNoInteractions(delegate);
    }
}
