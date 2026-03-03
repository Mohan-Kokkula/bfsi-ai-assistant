package com.bfsi.ai.service;

import com.bfsi.ai.config.BfsiProperties;
import com.bfsi.ai.model.BfsiModels;
import com.bfsi.ai.model.BfsiModels.*;
import com.bfsi.ai.model.ChatSession;
import com.bfsi.ai.model.ChatSessionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.metadata.ChatResponseMetadata;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * BFSI AI Chat Service — Core Orchestration Layer.
 *
 * <p>Coordinates:
 * - RAG retrieval (via QuestionAnswerAdvisor in SpringAiConfig)
 * - LLM Function Calling (AccountTools, LoanTools, FraudDetectionTools)
 * - Conversation memory (per-session)
 * - Token cost tracking
 * - Compliance flagging for human review
 *
 * @author Mohan Kokkula
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BfsiChatService {

    private final ChatClient bfsiChatClient;
    private final BfsiProperties bfsiProperties;
    private final ChatSessionRepository sessionRepository;

    // Token usage tracker: sessionId -> totalTokensUsed
    private final ConcurrentHashMap<String, Integer> sessionTokens = new ConcurrentHashMap<>();

    // ─────────────────────────────────────────────────────────────────
    // Main Chat Method
    // ─────────────────────────────────────────────────────────────────

    public BfsiModels.ChatResponse chat(ChatRequest request) {
        String sessionId = resolveSessionId(request.getSessionId());

        log.info("[CHAT] session={} | customer={} | mode={} | msg={}",
                sessionId, request.getCustomerId(), request.getMode(),
                truncate(request.getMessage(), 80));

        // Guard: session token budget
        if (isOverBudget(sessionId)) {
            log.warn("[BUDGET] Session {} exceeded token limit", sessionId);
            return errorResponse(sessionId,
                    "Session token limit reached. Please start a new conversation or visit our branch.");
        }

        try {
            String enrichedMessage = buildEnrichedMessage(request);

            // Spring AI call — RAG + Function Calling happen transparently via advisors & tools
            org.springframework.ai.chat.model.ChatResponse aiResponse = bfsiChatClient
                    .prompt()
                    .user(enrichedMessage)
                    .advisors(adv -> adv.param(
                            MessageChatMemoryAdvisor.CHAT_MEMORY_CONVERSATION_ID_KEY, sessionId))
                    .call()
                    .chatResponse();

            String answer      = aiResponse.getResult().getOutput().toString();
            ChatResponseMetadata meta = aiResponse.getMetadata();

            int tokens = trackTokens(sessionId, meta);
            boolean needsReview = flagForReview(request, answer);

            if (needsReview) {
                log.warn("[COMPLIANCE] Session {} flagged for human review", sessionId);
            }

            BfsiModels.ChatResponse response = BfsiModels.ChatResponse.builder()
                    .answer(answer)
                    .sessionId(sessionId)
                    .tokenUsage(TokenUsage.builder()
                            .promptTokens(promptTokens(meta))
                            .completionTokens(completionTokens(meta))
                            .totalTokens(tokens)
                            .estimatedCostUsd(bfsiProperties.getCost().calculateCost(tokens))
                            .build())
                    .requiresHumanReview(needsReview)
                    .disclaimer(investmentDisclaimer(request.getMode()))
                    .timestamp(LocalDateTime.now())
                    .build();

            // Persist to H2 for audit trail and history
            saveToH2(sessionId, request, answer, tokens,
                    bfsiProperties.getCost().calculateCost(tokens), needsReview);

            return response;

        } catch (Exception e) {
            log.error("[ERROR] session={} error={}", sessionId, e.getMessage(), e);
            return errorResponse(sessionId,
                    "I'm experiencing a technical issue. Please try again or call 1800-XXX-XXXX.");
        }
    }

    // ─────────────────────────────────────────────────────────────────
    // H2 Persistence
    // ─────────────────────────────────────────────────────────────────

    private void saveToH2(String sessionId, ChatRequest request, String answer,
                           int tokens, double cost, boolean flagged) {
        try {
            sessionRepository.save(ChatSession.builder()
                    .sessionId(sessionId)
                    .customerId(request.getCustomerId())
                    .mode(request.getMode() != null ? request.getMode().name() : "GENERAL")
                    .userMessage(truncate(request.getMessage(), 2000))
                    .aiResponse(truncate(answer, 5000))
                    .tokensUsed(tokens)
                    .estimatedCostUsd(cost)
                    .requiresHumanReview(flagged)
                    .build());
        } catch (Exception e) {
            log.warn("[H2] Failed to persist session {}: {}", sessionId, e.getMessage());
        }
    }

    // ─────────────────────────────────────────────────────────────────
    // Session Stats (for monitoring endpoint)
    // ─────────────────────────────────────────────────────────────────

    public SessionStats getSessionStats(String sessionId) {
        int used = sessionTokens.getOrDefault(sessionId, 0);
        return SessionStats.builder()
                .sessionId(sessionId)
                .totalTokensUsed(used)
                .estimatedCostUsd(bfsiProperties.getCost().calculateCost(used))
                .remainingTokenBudget(bfsiProperties.getCost().getMaxTokensPerSession() - used)
                .build();
    }

    // ─────────────────────────────────────────────────────────────────
    // Private Helpers
    // ─────────────────────────────────────────────────────────────────

    /** Prepend customer ID and mode so tools know which customer's data to fetch */
    private String buildEnrichedMessage(ChatRequest request) {
        StringBuilder sb = new StringBuilder();
        if (hasText(request.getCustomerId())) {
            sb.append("[Customer ID: ").append(request.getCustomerId()).append("] ");
        }
        if (request.getMode() != null && request.getMode() != ChatMode.GENERAL) {
            sb.append("[Context: ").append(request.getMode()).append("] ");
        }
        sb.append(request.getMessage());
        return sb.toString();
    }

    /** Flag conversations that need human compliance review */
    private boolean flagForReview(ChatRequest request, String answer) {
        String msg = request.getMessage().toLowerCase();
        String ans = answer.toLowerCase();
        return (msg.contains("transfer") && msg.contains("lakh"))
                || (msg.contains("fraud") && msg.contains("report"))
                || msg.contains("legal action")
                || msg.contains("complaint")
                || ans.contains("critical risk")
                || request.getMode() == ChatMode.FRAUD;
    }

    private String investmentDisclaimer(ChatMode mode) {
        if (mode == ChatMode.INVESTMENT) {
            return "Disclaimer: Investments are subject to market risks. "
                    + "Past performance is not indicative of future returns. "
                    + "Please read all scheme-related documents carefully. "
                    + "Consider consulting a SEBI-registered investment advisor.";
        }
        return null;
    }

    private int trackTokens(String sessionId, ChatResponseMetadata meta) {
        int total = totalTokens(meta);
        sessionTokens.merge(sessionId, total, Integer::sum);
        int sessionTotal = sessionTokens.get(sessionId);
        double cost = bfsiProperties.getCost().calculateCost(sessionTotal);
        if (cost > bfsiProperties.getCost().getAlertThresholdUsd()) {
            log.warn("[COST ALERT] session={} cost=${}", sessionId, String.format("%.4f", cost));
        }
        return total;
    }

    private boolean isOverBudget(String sessionId) {
        return sessionTokens.getOrDefault(sessionId, 0)
                >= bfsiProperties.getCost().getMaxTokensPerSession();
    }

    private String resolveSessionId(String id) {
        return hasText(id) ? id : UUID.randomUUID().toString();
    }

    private boolean hasText(String s) {
        return s != null && !s.isBlank();
    }

    private String truncate(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max) + "...";
    }

    // ── Token extraction helpers (safe — returns 0 if metadata missing) ──

    private int totalTokens(ChatResponseMetadata meta) {
        try { return meta != null && meta.getUsage() != null
                ? meta.getUsage().getTotalTokens().intValue() : 0;
        } catch (Exception e) { return 0; }
    }

    private int promptTokens(ChatResponseMetadata meta) {
        try { return meta != null && meta.getUsage() != null
                ? meta.getUsage().getPromptTokens().intValue() : 0;
        } catch (Exception e) { return 0; }
    }

    private int completionTokens(ChatResponseMetadata meta) {
        try { return meta != null && meta.getUsage() != null
                ? meta.getUsage().getCompletionTokens() : 0;
        } catch (Exception e) { return 0; }
    }

    private BfsiModels.ChatResponse errorResponse(String sessionId, String message) {
        return BfsiModels.ChatResponse.builder()
                .answer(message)
                .sessionId(sessionId)
                .timestamp(LocalDateTime.now())
                .requiresHumanReview(true)
                .build();
    }

    // ─────────────────────────────────────────────────────────────────
    // H2 Persistence
    // ─────────────────────────────────────────────────────────────────

    /*private void saveToH2(String sessionId, ChatRequest request, String answer,
                           int tokens, double cost, boolean flagged) {
        try {
            sessionRepository.save(ChatSession.builder()
                    .sessionId(sessionId)
                    .customerId(request.getCustomerId())
                    .mode(request.getMode() != null ? request.getMode().name() : "GENERAL")
                    .userMessage(truncate(request.getMessage(), 2000))
                    .aiResponse(truncate(answer, 5000))
                    .tokensUsed(tokens)
                    .estimatedCostUsd(cost)
                    .requiresHumanReview(flagged)
                    .build());
        } catch (Exception e) {
            log.warn("[H2] Failed to persist session {}: {}", sessionId, e.getMessage());
        }
    }*/

    // ─────────────────────────────────────────────────────────────────
    // Session Stats DTO
    // ─────────────────────────────────────────────────────────────────

    @lombok.Data
    @lombok.Builder
    public static class SessionStats {
        private String sessionId;
        private int totalTokensUsed;
        private double estimatedCostUsd;
        private int remainingTokenBudget;
    }
}
