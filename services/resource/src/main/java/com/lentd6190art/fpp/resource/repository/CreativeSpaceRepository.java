
package com.lentd6190art.fpp.resource.repository;

import com.lentd6190art.fpp.resource.model.CreativeSpace;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface CreativeSpaceRepository extends JpaRepository<CreativeSpace, UUID> {

    // Provider: lấy danh sách phòng do chính mình tạo
    Page<CreativeSpace> findAllByProviderId(UUID providerId, Pageable pageable);

    Optional<CreativeSpace> findByIdAndProviderId(UUID id, UUID providerId);

    // Photographer: lấy danh sách phòng đang ACTIVE
    Page<CreativeSpace> findAllByStatus(String status, Pageable pageable);
}
