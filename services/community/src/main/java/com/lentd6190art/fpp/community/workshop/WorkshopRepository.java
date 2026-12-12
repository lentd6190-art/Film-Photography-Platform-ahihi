package com.lentd6190art.fpp.community.workshop;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface WorkshopRepository extends JpaRepository<Workshop, UUID> {

    Page<Workshop> findByStatus(WorkshopStatus status, Pageable pageable);

    Page<Workshop> findByStatusAndModerationStatus(
            WorkshopStatus status,
            WorkshopModerationStatus moderationStatus,
            Pageable pageable);

    Page<Workshop> findByOrganizerId(UUID organizerId, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select w from Workshop w where w.id = :id")
    Optional<Workshop> findByIdForUpdate(@Param("id") UUID id);
}