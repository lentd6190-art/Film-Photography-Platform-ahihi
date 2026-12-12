package com.lentd6190art.fpp.community.article;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ContentTagRepository extends JpaRepository<ContentTag, UUID> {

    Optional<ContentTag> findByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCase(String name);
}