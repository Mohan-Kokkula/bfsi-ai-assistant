package com.bfsi.ai.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

/**
 * H2 Entity: tracks each chat session for audit/logging.
 *
 * <p>Stored in H2 in-memory DB locally.
 * Migrate to PostgreSQL in production (same JPA code works unchanged).
 *
 * Table is auto-created by Hibernate (ddl-auto: create-drop).
 * View at: http://localhost:8080/h2-console
 *
 * @author Mohan Kokkula
 */
@Entity
@Table(name = "chat_sessions")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatSession {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(name = "session_id", nullable = false)
    private String sessionId;

    @Column(name = "customer_id")
    private String customerId;

    @Column(name = "mode")
    private String mode;

    @Column(name = "user_message", length = 2000)
    private String userMessage;

    @Column(name = "ai_response", length = 5000)
    private String aiResponse;

    @Column(name = "tokens_used")
    private Integer tokensUsed;

    @Column(name = "estimated_cost_usd")
    private Double estimatedCostUsd;

    @Column(name = "requires_human_review")
    private Boolean requiresHumanReview;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    public void prePersist() {
        if (createdAt == null) createdAt = LocalDateTime.now();
    }
}
