package com.bfsi.ai;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * BFSI AI Assistant - Main Application Entry Point
 *
 * <p>Production-grade AI Banking Assistant powered by Spring AI.
 *
 * <p>Key Features:
 * <ul>
 *   <li>RAG Pipeline - Retrieval Augmented Generation over BFSI documents</li>
 *   <li>LLM Function Calling - Real-time account/loan/fraud data retrieval</li>
 *   <li>PGVector - Vector database for semantic document search</li>
 *   <li>OpenAI GPT-4o-mini - Cost-optimized LLM for financial Q&A</li>
 * </ul>
 *
 * @author Mohan Kokkula
 * @version 1.0.0
 */
@SpringBootApplication
@ConfigurationPropertiesScan
@EnableAsync
public class BfsiAiAssistantApplication {

    public static void main(String[] args) {
        SpringApplication.run(BfsiAiAssistantApplication.class, args);
    }
}
