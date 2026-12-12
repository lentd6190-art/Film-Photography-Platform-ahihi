package com.lentd6190art.fpp.identity.service;

import com.lentd6190art.fpp.identity.entity.OAuthAccount;
import com.lentd6190art.fpp.identity.entity.Role;
import com.lentd6190art.fpp.identity.entity.User;
import com.lentd6190art.fpp.identity.repository.OAuthAccountRepository;
import com.lentd6190art.fpp.identity.repository.RoleRepository;
import com.lentd6190art.fpp.identity.repository.UserRepository;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.Locale;
import java.util.Map;

@Service
public class GoogleOAuth2UserService
        implements OAuth2UserService<OidcUserRequest, OidcUser> {

    private static final String PROVIDER = "google";
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final OAuthAccountRepository oauthAccountRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final OidcUserService delegate;

    @org.springframework.beans.factory.annotation.Autowired
    public GoogleOAuth2UserService(
            OAuthAccountRepository oauthAccountRepository,
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder
    ) {
        this(
                oauthAccountRepository,
                userRepository,
                roleRepository,
                passwordEncoder,
                new OidcUserService()
        );
    }

    GoogleOAuth2UserService(
            OAuthAccountRepository oauthAccountRepository,
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            OidcUserService delegate
    ) {
        this.oauthAccountRepository = oauthAccountRepository;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.delegate = delegate;
    }

    @Override
    @Transactional
    public OidcUser loadUser(OidcUserRequest userRequest)
            throws OAuth2AuthenticationException {

        if (!PROVIDER.equals(
                userRequest.getClientRegistration().getRegistrationId())) {
            throw oauthError(
                    "unsupported_provider",
                    "Unsupported OAuth provider"
            );
        }

        OidcUser googleUser;

        try {
            googleUser = delegate.loadUser(userRequest);
        } catch (AuthenticationException exception) {
            throw exception;
        }

        Map<String, Object> attributes = googleUser.getAttributes();

        String subject = attributeAsString(attributes, "sub");
        String email = attributeAsString(attributes, "email");
        String fullName = attributeAsString(attributes, "name");
        boolean emailVerified =
                Boolean.TRUE.equals(attributes.get("email_verified"));

        if (subject == null || subject.isBlank()
                || email == null || email.isBlank()) {
            throw oauthError(
                    "invalid_google_profile",
                    "Google account is missing required identity information"
            );
        }

        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);

        User user = oauthAccountRepository
                .findByProviderAndProviderSubject(PROVIDER, subject)
                .map(OAuthAccount::getUser)
                .orElseGet(() -> findOrCreateUser(
                        normalizedEmail,
                        fullName,
                        subject,
                        emailVerified
                ));

        if (!user.isActive()) {
            throw oauthError(
                    "account_disabled",
                    "This platform account is disabled"
            );
        }

        return googleUser;
    }

    private User findOrCreateUser(
            String email,
            String fullName,
            String subject,
            boolean emailVerified
    ) {
        if (!emailVerified) {
            throw oauthError(
                    "unverified_email",
                    "Google email must be verified"
            );
        }

        User user = userRepository.findByEmail(email)
                .orElseGet(() -> createUser(email, fullName));

        oauthAccountRepository.save(
                new OAuthAccount(user, PROVIDER, subject)
        );

        return user;
    }

    private User createUser(String email, String fullName) {
        Role photographerRole = roleRepository
                .findByName("PHOTOGRAPHER")
                .orElseThrow(() -> oauthError(
                        "default_role_missing",
                        "Default PHOTOGRAPHER role is not configured"
                ));

        User user = new User();
        user.setEmail(email);

        String fallbackName = email.substring(0, email.indexOf('@'));

        user.setFullName(
                fullName == null || fullName.isBlank()
                        ? fallbackName
                        : fullName.trim()
        );

        user.setPasswordHash(
                passwordEncoder.encode(generateRandomPassword())
        );
        user.getRoles().add(photographerRole);

        return userRepository.save(user);
    }

    private String generateRandomPassword() {
        byte[] randomBytes = new byte[48];
        SECURE_RANDOM.nextBytes(randomBytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(randomBytes);
    }

    private String attributeAsString(
            Map<String, Object> attributes,
            String key
    ) {
        Object value = attributes.get(key);
        return value instanceof String string ? string : null;
    }

    private OAuth2AuthenticationException oauthError(
            String code,
            String description
    ) {
        return new OAuth2AuthenticationException(
                new OAuth2Error(code, description, null),
                description
        );
    }
}
