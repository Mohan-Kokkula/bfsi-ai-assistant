package com.bfsi.ai.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Strongly-typed configuration properties for the BFSI AI Assistant.
 * Bound from application.yml under the 'bfsi.ai' prefix.
 */
@Data
@ConfigurationProperties(prefix = "bfsi.ai")
public class BfsiProperties {

    private Rag rag = new Rag();
    private String systemPrompt;
    private Cost cost = new Cost();

    @Data
    public static class Rag {
        private int chunkSize = 800;
        private int chunkOverlap = 100;
        private int topK = 5;
        private double similarityThreshold = 0.70;
        private String documentsPath = "classpath:documents/";
    }

    @Data
    public static class Cost {
        private int maxTokensPerSession = 10000;
        private double alertThresholdUsd = 0.50;

        /** Approximate cost per 1K tokens for gpt-4o-mini (USD) */
        private static final double COST_PER_1K_TOKENS = 0.00015;

        public double calculateCost(int totalTokens) {
            return (totalTokens / 1000.0) * COST_PER_1K_TOKENS;
        }
    }
}
