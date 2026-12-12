package com.lentd6190art.fpp.community.workshop;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WorkshopRegistrationRepository
                extends JpaRepository<WorkshopRegistration, WorkshopRegistrationId> {

        long countByWorkshopIdAndStatus(
                        UUID workshopId,
                        WorkshopRegistrationStatus status);

        Optional<WorkshopRegistration> findByWorkshopIdAndUserId(
                        UUID workshopId,
                        UUID userId);

        List<WorkshopRegistration> findByUserIdOrderByRegisteredAtDesc(UUID userId);

        List<WorkshopRegistration> findByWorkshopIdOrderByRegisteredAtAsc(UUID workshopId);
}