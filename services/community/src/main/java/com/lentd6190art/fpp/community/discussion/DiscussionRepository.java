package com.lentd6190art.fpp.community.discussion;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface DiscussionRepository extends JpaRepository<Discussion, UUID> {

    Page<Discussion> findByStatus(DiscussionStatus status, Pageable pageable);

    Page<Discussion> findByStatusAndCategory_Id(
            DiscussionStatus status, UUID categoryId, Pageable pageable);

    Page<Discussion> findByUserId(UUID userId, Pageable pageable);
}