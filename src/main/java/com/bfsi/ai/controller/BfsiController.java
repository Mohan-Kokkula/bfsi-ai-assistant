package com.bfsi.ai.controller;

import com.bfsi.ai.model.BfsiModels;
import com.bfsi.ai.model.BfsiModels.*;
import com.bfsi.ai.model.ChatSession;
import com.bfsi.ai.model.ChatSessionRepository;
import com.bfsi.ai.rag.DocumentIngestionService;
import com.bfsi.ai.service.BfsiChatService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * BFSI AI Assistant REST Controller.
 *
 * <p>Exposes endpoints for:
 * <ul>
 *   <li>POST /api/v1/chat          - Main AI chat endpoint</li>
 *   <li>GET  /api/v1/chat/stats    - Session token usage stats</li>
 *   <li>POST /api/v1/documents     - Ingest new BFSI documents into RAG</li>
 *   <li>GET  /api/v1/health        - Health check</li>
 * </ul>
 *
 * @author Mohan Kokkula
 */
@Slf4j
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "BFSI AI Assistant", description = "AI-powered Banking & Financial Services chatbot with RAG + Function Calling")
public class BfsiController {

    private final BfsiChatService chatService;
    private final DocumentIngestionService ingestionService;
    private final ChatSessionRepository sessionRepository;

    // ─────────────────────────────────────────────────────────────
    // Chat Endpoint
    // ─────────────────────────────────────────────────────────────

    @PostMapping("/chat")
    @Operation(
        summary = "Chat with BFSI AI Assistant",
        description = """
            Send a message to the BFSI AI assistant. The assistant will:
            1. Retrieve relevant policy documents via RAG (Vector Search)
            2. Use LLM Function Calling to fetch real-time account/loan/fraud data
            3. Generate a contextual, grounded response
            
            Supported query types:
            - Account balance, transaction history, credit score
            - Loan eligibility, interest rates, EMI calculations
            - Fixed deposit rates, savings account features
            - KYC requirements, document checklist
            - Fraud alerts, security guidance
            - Investment advice (with compliance disclaimer)
            """
    )
    public ResponseEntity<ApiResponse<BfsiModels.ChatResponse>> chat(
            @Valid @RequestBody ChatRequest request) {

        log.info("Incoming chat request | session={} | mode={}", request.getSessionId(), request.getMode());

        BfsiModels.ChatResponse response = chatService.chat(request);

        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    // ─────────────────────────────────────────────────────────────
    // Session Stats (for monitoring cost per session)
    // ─────────────────────────────────────────────────────────────

    @GetMapping("/chat/stats/{sessionId}")
    @Operation(
        summary = "Get session token usage and cost statistics",
        description = "Returns token consumption and estimated cost for a given session. Used for cost monitoring."
    )
    public ResponseEntity<ApiResponse<BfsiChatService.SessionStats>> getSessionStats(
            @Parameter(description = "Session ID returned from chat endpoint")
            @PathVariable String sessionId) {

        return ResponseEntity.ok(ApiResponse.ok(chatService.getSessionStats(sessionId)));
    }

    // ─────────────────────────────────────────────────────────────
    // Document Ingestion Endpoint
    // ─────────────────────────────────────────────────────────────

    @PostMapping("/documents")
    @Operation(
        summary = "Ingest a new BFSI document into the RAG knowledge base",
        description = """
            Adds a new document to the vector store for RAG retrieval.
            Use this to add new policy documents, product FAQs, or compliance updates
            that the AI assistant should know about.
            
            The document will be:
            1. Split into chunks (based on configured chunk size)
            2. Embedded via OpenAI text-embedding-3-small
            3. Stored in PGVector for semantic retrieval
            """
    )
    public ResponseEntity<ApiResponse<IngestResponse>> ingestDocument(
            @RequestBody IngestRequest request) {

        log.info("Document ingestion request: {} [category: {}]",
                request.getDocumentName(), request.getCategory());

        IngestResponse response = ingestionService.ingestDocument(request);

        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    // ─────────────────────────────────────────────────────────────
    // Chat History (from H2)
    // ─────────────────────────────────────────────────────────────

    @GetMapping("/chat/history/{sessionId}")
    @Operation(summary = "Get chat history for a session from H2 database")
    public ResponseEntity<ApiResponse<java.util.List<ChatSession>>> getChatHistory(
            @PathVariable String sessionId) {
        return ResponseEntity.ok(ApiResponse.ok(
                sessionRepository.findBySessionIdOrderByCreatedAtDesc(sessionId)));
    }

    @GetMapping("/chat/history/customer/{customerId}")
    @Operation(summary = "Get all chat sessions for a customer from H2 database")
    public ResponseEntity<ApiResponse<java.util.List<ChatSession>>> getCustomerHistory(
            @PathVariable String customerId) {
        return ResponseEntity.ok(ApiResponse.ok(
                sessionRepository.findByCustomerIdOrderByCreatedAtDesc(customerId)));
    }

    // ─────────────────────────────────────────────────────────────
    // Health Check
    // ─────────────────────────────────────────────────────────────

    @GetMapping("/health")
    @Operation(summary = "Health check endpoint")
    public ResponseEntity<ApiResponse<String>> health() {
        return ResponseEntity.ok(ApiResponse.ok("BFSI AI Assistant is running. Visit /swagger-ui.html to explore the API."));
    }

    // ─────────────────────────────────────────────────────────────
    // Exception Handler
    // ─────────────────────────────────────────────────────────────

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleException(Exception e) {
        log.error("Unhandled exception: {}", e.getMessage(), e);
        return ResponseEntity.internalServerError()
                .body(ApiResponse.error("An unexpected error occurred. Please try again.", "INTERNAL_ERROR"));
    }
}
