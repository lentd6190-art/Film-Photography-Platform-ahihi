package com.lentd6190art.fpp.resource.repository;

import com.lentd6190art.fpp.resource.model.PackageResource;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PackageResourceRepository extends JpaRepository<PackageResource, UUID> {

    List<PackageResource> findAllByServicePackage_IdOrderByCreatedAtAsc(UUID packageId);

    void deleteAllByServicePackage_Id(UUID packageId);
}
