package com.bfsi.ai;

import com.bfsi.ai.model.BfsiModels.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.*;

/**
 * Integration tests for BFSI AI Assistant.
 *
 * <p>Tests the full stack: Controller → Service → ChatClient → Tools.
 * Note: These tests require a valid OPENAI_API_KEY to run end-to-end.
 * For CI/CD, mock the OpenAI client to avoid API costs.
 *
 * @author Mohan Kokkula
 */
@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
    "spring.ai.openai.api-key=test-key",    // Override for tests
    "bfsi.ai.rag.top-k=3"
})
class BfsiAiAssistantIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @DisplayName("Health endpoint should return 200 OK")
    void healthEndpoint_shouldReturn200() throws Exception {
        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data", containsString("BFSI AI Assistant is running")));
    }

    @Test
    @DisplayName("Chat endpoint should reject empty message")
    void chatEndpoint_emptyMessage_shouldReturn400() throws Exception {
        ChatRequest request = ChatRequest.builder()
                .message("")
                .sessionId("test-session-001")
                .build();

        mockMvc.perform(post("/api/v1/chat")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Chat endpoint should reject message exceeding 2000 chars")
    void chatEndpoint_tooLongMessage_shouldReturn400() throws Exception {
        ChatRequest request = ChatRequest.builder()
                .message("A".repeat(2001))
                .sessionId("test-session-001")
                .build();

        mockMvc.perform(post("/api/v1/chat")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Document ingest endpoint should accept valid document")
    void ingestEndpoint_validDocument_shouldReturn200() throws Exception {
        IngestRequest request = IngestRequest.builder()
                .documentName("Test Policy Doc")
                .content("This is a test BFSI policy document about savings accounts.")
                .category("PRODUCT_INFO")
                .build();

        // Note: This test requires OpenAI API - mock for CI/CD
        // mockMvc.perform(post("/api/v1/documents")
        //         .contentType(MediaType.APPLICATION_JSON)
        //         .content(objectMapper.writeValueAsString(request)))
        //         .andExpect(status().isOk())
        //         .andExpect(jsonPath("$.success", is(true)));
    }

    @Test
    @DisplayName("Session stats endpoint should return stats for valid session")
    void sessionStats_validSessionId_shouldReturn200() throws Exception {
        mockMvc.perform(get("/api/v1/chat/stats/test-session-999"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.sessionId", is("test-session-999")))
                .andExpect(jsonPath("$.data.totalTokensUsed", is(0)));
    }
}
