package com.lentd6190art.fpp.community.article;

import com.lentd6190art.fpp.community.common.enums.ContentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ArticleRepository extends JpaRepository<Article, UUID> {

    Page<Article> findByStatus(ContentStatus status, Pageable pageable);

    Page<Article> findByAuthorId(UUID authorId, Pageable pageable);

    Page<Article> findByAuthorIdAndStatus(
            UUID authorId,
            ContentStatus status,
            Pageable pageable);

    Page<Article> findByCategory_Id(
            UUID categoryId,
            Pageable pageable);

    Page<Article> findByStatusAndCategory_Id(
            ContentStatus status,
            UUID categoryId,
            Pageable pageable);
}