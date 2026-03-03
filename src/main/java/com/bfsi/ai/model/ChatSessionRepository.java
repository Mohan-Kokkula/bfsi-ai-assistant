package com.bfsi.ai.model;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Spring Data JPA repository for ChatSession — backed by H2 locally.
 */
@Repository
public interface ChatSessionRepository extends JpaRepository<ChatSession, String> {

    List<ChatSession> findBySessionIdOrderByCreatedAtDesc(String sessionId);

    List<ChatSession> findByCustomerIdOrderByCreatedAtDesc(String customerId);

    @Query("SELECT COUNT(c) FROM ChatSession c WHERE c.requiresHumanReview = true")
    long countFlaggedSessions();

    @Query("SELECT COALESCE(SUM(c.tokensUsed), 0) FROM ChatSession c WHERE c.sessionId = :sessionId")
    long totalTokensBySession(String sessionId);
}
