package com.lentd6190art.fpp.community.search;

import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class SearchService {

    private static final String CONTENT_CTE = """
            WITH content AS (
                SELECT
                    a.id,
                    'ARTICLE' AS content_type,
                    a.title,
                    COALESCE(a.description, '') AS description,
                    COALESCE(a.content, '') AS content_body,
                    CONCAT_WS(' ', a.title, a.description, a.content) AS searchable_text,
                    a.author_id,
                    a.category_id,
                    c.name AS category_name,
                    ARRAY(
                    SELECT ct.name
                    FROM article_tags at
                    JOIN content_tags ct ON ct.id = at.tag_id
                    WHERE at.article_id = a.id
                    ORDER BY ct.name
                ) AS tags_json,
                    ARRAY(
                        SELECT at.tag_id
                        FROM article_tags at
                        WHERE at.article_id = a.id
                    ) AS tag_ids,
                    a.created_at,
                    a.updated_at,
                    NULL::smallint AS rating
                FROM articles a
                LEFT JOIN content_categories c ON c.id = a.category_id
                WHERE a.status = 'PUBLISHED'

                UNION ALL

                SELECT
                    t.id,
                    CASE
                        WHEN t.content_type = 'DARKROOM_TECHNIQUE'
                        THEN 'DARKROOM_TECHNIQUE'
                        ELSE 'TUTORIAL'
                    END AS content_type,
                    t.title,
                    COALESCE(t.description, '') AS description,
                    COALESCE(t.content, '') AS content_body,
                    CONCAT_WS(' ', t.title, t.description, t.content) AS searchable_text,
                    t.author_id,
                    t.category_id,
                    c.name AS category_name,
                    ARRAY(
                    SELECT ct.name
                    FROM tutorial_tags tt
                    JOIN content_tags ct ON ct.id = tt.tag_id
                    WHERE tt.tutorial_id = t.id
                    ORDER BY ct.name
                ) AS tags_json,
                    ARRAY(
                        SELECT tt.tag_id
                        FROM tutorial_tags tt
                        WHERE tt.tutorial_id = t.id
                    ) AS tag_ids,
                    t.created_at,
                    t.updated_at,
                    NULL::smallint AS rating
                FROM tutorials t
                LEFT JOIN content_categories c ON c.id = t.category_id
                WHERE t.status = 'PUBLISHED'

                UNION ALL

                SELECT
                    d.id,
                    'DISCUSSION' AS content_type,
                    d.title,
                    COALESCE(d.content, '') AS description,
                    COALESCE(d.content, '') AS content_body,
                    CONCAT_WS(' ', d.title, d.content) AS searchable_text,
                    d.user_id AS author_id,
                    d.category_id,
                    c.name AS category_name,
                    ARRAY(
                    SELECT ct.name
                    FROM discussion_tags dt
                    JOIN content_tags ct ON ct.id = dt.tag_id
                    WHERE dt.discussion_id = d.id
                    ORDER BY ct.name
                ) AS tags_json,
                    ARRAY(
                        SELECT dt.tag_id
                        FROM discussion_tags dt
                        WHERE dt.discussion_id = d.id
                    ) AS tag_ids,
                    d.created_at,
                    d.updated_at,
                    NULL::smallint AS rating
                FROM discussions d
                LEFT JOIN content_categories c ON c.id = d.category_id
                WHERE d.status = 'PUBLISHED'

                UNION ALL

                SELECT
                    w.id,
                    'WORKSHOP' AS content_type,
                    w.title,
                    COALESCE(w.description, '') AS description,
                    COALESCE(w.description, '') AS content_body,
                    CONCAT_WS(' ', w.title, w.description, w.instructor, w.location) AS searchable_text,
                    w.organizer_id AS author_id,
                    w.category_id,
                    c.name AS category_name,
                    ARRAY(
                    SELECT ct.name
                    FROM workshop_tags wt
                    JOIN content_tags ct ON ct.id = wt.tag_id
                    WHERE wt.workshop_id = w.id
                    ORDER BY ct.name
                ) AS tags_json,
                    ARRAY(
                        SELECT wt.tag_id
                        FROM workshop_tags wt
                        WHERE wt.workshop_id = w.id
                    ) AS tag_ids,
                    w.created_at,
                    w.updated_at,
                    NULL::smallint AS rating
                FROM workshops w
                LEFT JOIN content_categories c ON c.id = w.category_id
                WHERE w.moderation_status = 'PUBLISHED'
                  AND w.status = 'SCHEDULED'

                UNION ALL

                SELECT
                    er.id,
                    'EQUIPMENT_REVIEW' AS content_type,
                    'Equipment review' AS title,
                    COALESCE(er.comment, '') AS description,
                    COALESCE(er.comment, '') AS content_body,
                    CONCAT_WS(' ', er.comment, er.resource_id::text) AS searchable_text,
                    er.user_id AS author_id,
                    NULL::uuid AS category_id,
                    NULL::varchar AS category_name,
                    ARRAY[]::text[] AS tags_json,
                    ARRAY[]::uuid[] AS tag_ids,
                    er.created_at,
                    er.updated_at,
                    er.rating
                FROM equipment_reviews er
                WHERE er.status = 'PUBLISHED'
            )
            """;

    private static final String FILTERS = """
            WHERE (
                CAST(:keyword AS text) IS NULL
                OR LOWER(searchable_text) LIKE CONCAT('%', LOWER(CAST(:keyword AS text)), '%')
            )
              AND (CAST(:categoryId AS uuid) IS NULL OR category_id = CAST(:categoryId AS uuid))
              AND (CAST(:tagId AS uuid) IS NULL OR CAST(:tagId AS uuid) = ANY(tag_ids))
              AND (CAST(:authorId AS uuid) IS NULL OR author_id = CAST(:authorId AS uuid))
              AND (CAST(:contentType AS text) IS NULL OR content_type = CAST(:contentType AS text))
            """;

    private final EntityManager entityManager;

    public SearchService(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    public Page<SearchResult> search(
            String keyword,
            UUID categoryId,
            UUID tagId,
            SearchContentType contentType,
            UUID authorId,
            Pageable pageable) {

        String normalizedKeyword = keyword == null || keyword.isBlank()
                ? null
                : keyword.trim();

        Query dataQuery = entityManager.createNativeQuery(
                CONTENT_CTE
                        + " SELECT id, content_type, title, description, author_id, category_id, "
                        + "category_name, tags_json, created_at, updated_at, rating "
                        + "FROM content "
                        + FILTERS
                        + " ORDER BY created_at DESC, id ASC");

        bindFilters(dataQuery, normalizedKeyword, categoryId, tagId, contentType, authorId);

        dataQuery.setFirstResult(Math.toIntExact(pageable.getOffset()));
        dataQuery.setMaxResults(pageable.getPageSize());

        @SuppressWarnings("unchecked")
        List<Object[]> rows = dataQuery.getResultList();

        Query countQuery = entityManager.createNativeQuery(
                CONTENT_CTE + " SELECT COUNT(*) FROM content " + FILTERS);

        bindFilters(countQuery, normalizedKeyword, categoryId, tagId, contentType, authorId);

        long total = ((Number) countQuery.getSingleResult()).longValue();

        List<SearchResult> results = rows.stream()
                .map(this::toSearchResult)
                .toList();

        return new PageImpl<>(results, pageable, total);
    }


    public Page<KnowledgeBaseResult> getKnowledgeBase(
            String keyword,
            UUID categoryId,
            UUID tagId,
            SearchContentType contentType,
            Pageable pageable) {

        String normalizedKeyword = keyword == null || keyword.isBlank()
                ? null
                : keyword.trim();

        Query dataQuery = entityManager.createNativeQuery(
                CONTENT_CTE
                        + " SELECT id, content_type, title, description, content_body, "
                        + "author_id, category_id, category_name, tags_json, "
                        + "created_at, updated_at, rating "
                        + "FROM content "
                        + FILTERS
                        + " ORDER BY created_at DESC, id ASC");

        bindFilters(dataQuery, normalizedKeyword, categoryId, tagId, contentType, null);

        dataQuery.setFirstResult(Math.toIntExact(pageable.getOffset()));
        dataQuery.setMaxResults(pageable.getPageSize());

        @SuppressWarnings("unchecked")
        List<Object[]> rows = dataQuery.getResultList();

        Query countQuery = entityManager.createNativeQuery(
                CONTENT_CTE + " SELECT COUNT(*) FROM content " + FILTERS);

        bindFilters(countQuery, normalizedKeyword, categoryId, tagId, contentType, null);

        long total = ((Number) countQuery.getSingleResult()).longValue();

        List<KnowledgeBaseResult> results = rows.stream()
                .map(this::toKnowledgeBaseResult)
                .toList();

        return new PageImpl<>(results, pageable, total);
    }

    private KnowledgeBaseResult toKnowledgeBaseResult(Object[] row) {
        return new KnowledgeBaseResult(
                (UUID) row[0],
                (String) row[1],
                (String) row[2],
                (String) row[3],
                (String) row[4],
                (UUID) row[5],
                (UUID) row[6],
                (String) row[7],
                parseTags(row[8]),
                toInstant(row[9]),
                toInstant(row[10]),
                row[11] == null ? null : ((Number) row[11]).shortValue()
        );
    }
    private void bindFilters(
            Query query,
            String keyword,
            UUID categoryId,
            UUID tagId,
            SearchContentType contentType,
            UUID authorId) {

        query.setParameter("keyword", keyword);
        query.setParameter("categoryId", categoryId);
        query.setParameter("tagId", tagId);
        query.setParameter("contentType", contentType == null ? null : contentType.name());
        query.setParameter("authorId", authorId);
    }

    private SearchResult toSearchResult(Object[] row) {
        return new SearchResult(
                (UUID) row[0],
                (String) row[1],
                (String) row[2],
                (String) row[3],
                (UUID) row[4],
                (UUID) row[5],
                (String) row[6],
                parseTags(row[7]),
                toInstant(row[8]),
                toInstant(row[9]),
                row[10] == null ? null : ((Number) row[10]).shortValue()
        );
    }

    private List<String> parseTags(Object value) {
        if (value == null) {
            return List.of();
        }

        try {
            Object arrayValue = value instanceof java.sql.Array sqlArray
                    ? sqlArray.getArray()
                    : value;

            if (arrayValue instanceof String[] strings) {
                return List.of(strings);
            }

            if (arrayValue instanceof Object[] objects) {
                return java.util.Arrays.stream(objects)
                        .map(String::valueOf)
                        .toList();
            }

            throw new IllegalStateException(
                    "Unsupported tags SQL array type: " + arrayValue.getClass().getName());
        } catch (java.sql.SQLException exception) {
            throw new IllegalStateException("Unable to read search result tags", exception);
        }
    }

    private Instant toInstant(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Instant instant) {
            return instant;
        }
        if (value instanceof Timestamp timestamp) {
            return timestamp.toInstant();
        }
        if (value instanceof OffsetDateTime offsetDateTime) {
            return offsetDateTime.toInstant();
        }
        if (value instanceof LocalDateTime localDateTime) {
            return localDateTime.toInstant(ZoneOffset.UTC);
        }
        throw new IllegalStateException("Unsupported timestamp type: " + value.getClass().getName());
    }
}