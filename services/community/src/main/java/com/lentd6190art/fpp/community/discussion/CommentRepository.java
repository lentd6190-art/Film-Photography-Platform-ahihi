package com.lentd6190art.fpp.community.discussion;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CommentRepository extends JpaRepository<Comment, UUID> {

    List<Comment> findByDiscussion_IdOrderByCreatedAtAsc(UUID discussionId);
}