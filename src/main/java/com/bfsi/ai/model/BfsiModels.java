package com.bfsi.ai.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * All DTOs for the BFSI AI Assistant API.
 */
public class BfsiModels {

    // ─────────────────────────────────────────────────────────────
    // Chat Request & Response
    // ─────────────────────────────────────────────────────────────

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ChatRequest {

        @NotBlank(message = "Message cannot be empty")
        @Size(max = 2000, message = "Message too long — max 2000 characters")
        private String message;

        /** Unique session/conversation ID for multi-turn chat */
        private String sessionId;

        /** Optional: Customer ID for personalized responses via function calling */
        private String customerId;

        /** Chat mode: GENERAL | ACCOUNT | LOAN | INVESTMENT */
        @Builder.Default
        private ChatMode mode = ChatMode.GENERAL;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ChatResponse {
        private String answer;
        private String sessionId;
        private List<SourceDocument> sources;       // RAG sources used
        private List<String> toolsUsed;             // Function calls made
        private TokenUsage tokenUsage;              // For cost monitoring
        private LocalDateTime timestamp;
        private boolean requiresHumanReview;        // Flag for compliance
        private String disclaimer;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SourceDocument {
        private String title;
        private String content;
        private double similarityScore;
        private String source;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TokenUsage {
        private int promptTokens;
        private int completionTokens;
        private int totalTokens;
        private double estimatedCostUsd;
    }

    public enum ChatMode {
        GENERAL, ACCOUNT, LOAN, INVESTMENT, FRAUD
    }

    // ─────────────────────────────────────────────────────────────
    // Account Models (used by Function Calling Tools)
    // ─────────────────────────────────────────────────────────────

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class AccountSummary {
        private String customerId;
        private String customerName;
        private String accountNumber;
        private String accountType;
        private Double balance;
        private String currency;
        private String status;
        private String kycStatus;
        private Double creditScore;
        private LocalDateTime lastUpdated;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Transaction {
        private String transactionId;
        private String type;           // CREDIT | DEBIT
        private Double amount;
        private String description;
        private String merchant;
        private LocalDateTime date;
        private String status;
        private boolean flaggedAsSuspicious;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class LoanEligibility {
        private String customerId;
        private String loanType;
        private Double requestedAmount;
        private boolean eligible;
        private Double maxEligibleAmount;
        private Double interestRate;
        private Integer tenureMonths;
        private Double emiAmount;
        private String rejectionReason;
        private List<String> requiredDocuments;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class FraudAlert {
        private String alertId;
        private String customerId;
        private String riskLevel;       // LOW | MEDIUM | HIGH | CRITICAL
        private String description;
        private List<String> suspiciousActivities;
        private String recommendedAction;
        private LocalDateTime detectedAt;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class InvestmentPortfolio {
        private String customerId;
        private Double totalInvested;
        private Double currentValue;
        private Double returns;
        private Double returnsPercent;
        private List<Map<String, Object>> holdings;
        private String riskProfile;     // CONSERVATIVE | MODERATE | AGGRESSIVE
    }

    // ─────────────────────────────────────────────────────────────
    // Document Ingestion Request
    // ─────────────────────────────────────────────────────────────

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class IngestRequest {
        private String documentName;
        private String content;
        private String category;       // LOAN_POLICY | PRODUCT_INFO | COMPLIANCE | FAQ
        private Map<String, String> metadata;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class IngestResponse {
        private String status;
        private int chunksCreated;
        private String documentId;
        private String message;
    }

    // ─────────────────────────────────────────────────────────────
    // API Standard Response Wrapper
    // ─────────────────────────────────────────────────────────────

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ApiResponse<T> {
        private boolean success;
        private String message;
        private T data;
        private String errorCode;
        private LocalDateTime timestamp;

        public static <T> ApiResponse<T> ok(T data) {
            return ApiResponse.<T>builder()
                    .success(true)
                    .data(data)
                    .timestamp(LocalDateTime.now())
                    .build();
        }

        public static <T> ApiResponse<T> error(String message, String errorCode) {
            return ApiResponse.<T>builder()
                    .success(false)
                    .message(message)
                    .errorCode(errorCode)
                    .timestamp(LocalDateTime.now())
                    .build();
        }
    }
}
