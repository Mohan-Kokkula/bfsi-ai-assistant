package com.bfsi.ai.config;

import com.bfsi.ai.tools.AccountTools;
import com.bfsi.ai.tools.FraudDetectionTools;
import com.bfsi.ai.tools.LoanTools;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.QuestionAnswerAdvisor;
import org.springframework.ai.chat.memory.InMemoryChatMemory;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/**
 * Spring AI Configuration.
 *
 * <p>LOCAL DEV (default profile):
 *   Uses SimpleVectorStore — pure Java in-memory, zero dependencies, zero setup.
 *   Just set OPENAI_API_KEY and run: mvn spring-boot:run
 *
 * <p>PRODUCTION (prod profile):
 *   Uses PGVectorStore — requires PostgreSQL + pgvector extension.
 *   Add spring-ai-pgvector-store-spring-boot-starter to pom.xml.
 *   Run: mvn spring-boot:run -Dspring-boot.run.profiles=prod
 *
 * @author Mohan Kokkula
 */
@Configuration
public class SpringAiConfig {

    @Autowired
    private BfsiProperties properties;

    // ─────────────────────────────────────────────────────────────
    // VectorStore — SimpleVectorStore for local dev (no DB needed)
    // Active on all profiles EXCEPT prod.
    // NOTE: SimpleVectorStore data is in-memory only.
    //       Documents are re-ingested fresh on every startup via
    //       DocumentIngestionService @EventListener(ApplicationReadyEvent)
    // ─────────────────────────────────────────────────────────────

    @Bean
    @Profile("!prod")
    public VectorStore simpleVectorStore(EmbeddingModel embeddingModel) {
        return SimpleVectorStore.builder(embeddingModel).build();
    }

    // Production VectorStore (PGVector) is auto-configured by Spring AI
    // when spring-ai-pgvector-store-spring-boot-starter is on the classpath
    // and the prod profile is active. See application.yml prod section.

    // ─────────────────────────────────────────────────────────────
    // Conversation Memory — per session, in-memory
    // Replace with RedisVectorStore in production for distributed deployments
    // ─────────────────────────────────────────────────────────────

    @Bean
    public InMemoryChatMemory chatMemory() {
        return new InMemoryChatMemory();
    }

    // ─────────────────────────────────────────────────────────────
    // ChatClient — the core Spring AI orchestrator
    // Wires: LLM + RAG Advisor + Memory Advisor + Function Calling Tools
    // ─────────────────────────────────────────────────────────────

    @Bean
    public ChatClient bfsiChatClient(
            OpenAiChatModel chatModel,
            VectorStore vectorStore,
            InMemoryChatMemory chatMemory,
            AccountTools accountTools,
            LoanTools loanTools,
            FraudDetectionTools fraudTools) {

        // RAG Advisor: auto-retrieves relevant BFSI docs before each LLM call
        QuestionAnswerAdvisor ragAdvisor = new QuestionAnswerAdvisor(
                vectorStore,
                SearchRequest.builder()
                        .topK(properties.getRag().getTopK())
                        .similarityThreshold(properties.getRag().getSimilarityThreshold())
                        .build()
        );

        // Memory Advisor: injects conversation history per session
        MessageChatMemoryAdvisor memoryAdvisor =
                new MessageChatMemoryAdvisor(chatMemory);

        return ChatClient.builder(chatModel)
                .defaultSystem(properties.getSystemPrompt())
                .defaultAdvisors(ragAdvisor, memoryAdvisor)
                .defaultTools(accountTools, loanTools, fraudTools)
                .build();
    }
}
