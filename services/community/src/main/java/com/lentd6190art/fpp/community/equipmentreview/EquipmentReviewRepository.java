package com.lentd6190art.fpp.community.equipmentreview;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface EquipmentReviewRepository extends JpaRepository<EquipmentReview, UUID> {

    Page<EquipmentReview> findByResourceId(UUID resourceId, Pageable pageable);

    Page<EquipmentReview> findByResourceIdAndStatus(
            UUID resourceId,
            EquipmentReviewStatus status,
            Pageable pageable);

    Page<EquipmentReview> findByUserId(UUID userId, Pageable pageable);

    boolean existsByUserIdAndResourceId(UUID userId, UUID resourceId);
}