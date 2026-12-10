package com.lentd6190art.fpp.resource.repository;

import com.lentd6190art.fpp.resource.model.ServicePackage;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ServicePackageRepository extends JpaRepository<ServicePackage, UUID> {

    Page<ServicePackage> findAllByProviderId(UUID providerId, Pageable pageable);

    Optional<ServicePackage> findByIdAndProviderId(UUID id, UUID providerId);
}
