package com.lentd6190art.fpp.identity.repository;

import com.lentd6190art.fpp.identity.entity.OAuthAccount;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;

import java.util.Optional;
import java.util.UUID;

public interface OAuthAccountRepository
        extends JpaRepository<OAuthAccount, UUID> {

    @EntityGraph(attributePaths = {"user", "user.roles"})
    Optional<OAuthAccount> findByProviderAndProviderSubject(
            String provider,
            String providerSubject
    );

    Optional<OAuthAccount> findByUserIdAndProvider(
            UUID userId,
            String provider
    );
}
