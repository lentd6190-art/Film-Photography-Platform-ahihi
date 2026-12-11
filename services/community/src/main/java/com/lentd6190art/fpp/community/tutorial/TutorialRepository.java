package com.lentd6190art.fpp.community.tutorial;

import com.lentd6190art.fpp.community.common.enums.ContentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface TutorialRepository extends JpaRepository<Tutorial, UUID> {

    Page<Tutorial> findByStatus(ContentStatus status, Pageable pageable);

    Page<Tutorial> findByAuthorId(UUID authorId, Pageable pageable);

    Page<Tutorial> findByAuthorIdAndStatus(
            UUID authorId,
            ContentStatus status,
            Pageable pageable);

    Page<Tutorial> findByCategory_Id(
            UUID categoryId,
            Pageable pageable);

    Page<Tutorial> findByStatusAndCategory_Id(
            ContentStatus status,
            UUID categoryId,
            Pageable pageable);
}