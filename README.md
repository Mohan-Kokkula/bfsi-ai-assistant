# 🏦 BFSI AI Assistant — Spring AI Production System

<p align="center">
  <img src="https://img.shields.io/badge/Spring%20Boot-3.3.4-brightgreen?logo=springboot" />
  <img src="https://img.shields.io/badge/Spring%20AI-1.0.0-blue?logo=spring" />
  <img src="https://img.shields.io/badge/Java-21-orange?logo=openjdk" />
  <img src="https://img.shields.io/badge/OpenAI-GPT--4o--mini-purple?logo=openai" />
  <img src="https://img.shields.io/badge/Vector%20DB-PGVector-blue?logo=postgresql" />
  <img src="https://img.shields.io/badge/Domain-BFSI-darkblue" />
</p>

> **Production-grade AI Banking Assistant** built with Spring AI, featuring RAG pipelines, LLM Function Calling, and PGVector. Designed for the BFSI (Banking, Financial Services & Insurance) domain.

---

## 🎯 What This Project Demonstrates

This project showcases **enterprise AI engineering skills** demanded by top MNCs:

| Skill | Implementation |
|-------|---------------|
| **RAG Pipeline** | 6 BFSI policy documents → chunked → embedded → PGVector |
| **LLM Function Calling** | 7 tools: account data, loans, fraud detection, investments |
| **Spring AI** | ChatClient, Advisors, @Tool annotations, VectorStore |
| **Production Patterns** | Cost tracking, compliance flagging, session management |
| **API Design** | RESTful API with Swagger UI, validation, error handling |
| **Monitoring** | Spring Actuator + Prometheus metrics |

---

## 🏗️ Architecture

```
┌─────────────────────────────────────────────────────────────────────────┐
│                        BFSI AI Assistant Architecture                    │
└─────────────────────────────────────────────────────────────────────────┘

Customer Query
     │
     ▼
┌──────────────┐      ┌─────────────────────────────────────────────────┐
│  REST API    │──────▶          Spring AI ChatClient                    │
│  (Port 8080) │      │                                                   │
└──────────────┘      │  ┌─────────────────┐  ┌─────────────────────┐  │
                       │  │  RAG Advisor     │  │  Memory Advisor     │  │
                       │  │                  │  │                     │  │
                       │  │  1. User query   │  │  Conversation       │  │
                       │  │  2. Embed query  │  │  history per        │  │
                       │  │  3. Vector search│  │  session            │  │
                       │  │  4. Inject docs  │  │                     │  │
                       │  └────────┬─────────┘  └─────────────────────┘  │
                       │           │                                        │
                       └───────────┼────────────────────────────────────────┘
                                   │
                       ┌───────────▼───────────┐
                       │   OpenAI GPT-4o-mini   │
                       │   (LLM Reasoning)      │
                       └───────────┬────────────┘
                                   │  Function Calls
                   ┌───────────────┼───────────────────┐
                   ▼               ▼                   ▼
          ┌──────────────┐ ┌─────────────┐ ┌──────────────────┐
          │ AccountTools │ │  LoanTools  │ │ FraudTools       │
          │              │ │             │ │                  │
          │ - Balance    │ │ - Eligibility│ │ - Fraud alerts  │
          │ - Transactions│ │ - Rates     │ │ - Card block    │
          │ - Credit score│ │ - EMI calc  │ │ - Risk scoring  │
          └──────────────┘ └─────────────┘ └──────────────────┘
                   │               │                   │
                   └───────────────┼───────────────────┘
                                   ▼
                    ┌──────────────────────────┐
                    │   Banking Microservices   │
                    │   (Production: Real APIs) │
                    │   (Demo: Mock Data)       │
                    └──────────────────────────┘

Vector Store:
┌────────────────────────────────────────────┐
│           PGVector (PostgreSQL)             │
│  ┌──────────────┐  ┌────────────────────┐  │
│  │ Home Loan    │  │ FD Interest Rates  │  │
│  │ Policy Chunks│  │ Chunks             │  │
│  └──────────────┘  └────────────────────┘  │
│  ┌──────────────┐  ┌────────────────────┐  │
│  │ KYC Policy   │  │ Fraud Guidelines   │  │
│  │ Chunks       │  │ Chunks             │  │
│  └──────────────┘  └────────────────────┘  │
└────────────────────────────────────────────┘
```

---

## 🚀 Quick Start

### Prerequisites
- Java 21+
- Maven 3.9+
- OpenAI API key ([get one here](https://platform.openai.com/api-keys))
- Docker (optional, for PostgreSQL + PGVector)

### 1. Clone & Configure

```bash
git clone https://github.com/mohan-kokkula/bfsi-ai-assistant.git
cd bfsi-ai-assistant

# Set your OpenAI API key
export OPENAI_API_KEY=sk-your-key-here
```

### 2. Run (Local Dev — No Database Needed)

```bash
mvn spring-boot:run
```

The app starts with **in-memory vector store** (SimpleVectorStore) — no PostgreSQL needed for local testing.

### 3. Run with PostgreSQL + PGVector (Production Mode)

```bash
# Start PostgreSQL with PGVector extension
docker run -d \
  --name pgvector-bfsi \
  -e POSTGRES_DB=bfsidb \
  -e POSTGRES_USER=bfsi_user \
  -e POSTGRES_PASSWORD=bfsi_pass \
  -p 5432:5432 \
  pgvector/pgvector:pg16

# Run with prod profile
mvn spring-boot:run -Dspring-boot.run.profiles=prod \
  -Dspring-boot.run.arguments="
    --DB_URL=jdbc:postgresql://localhost:5432/bfsidb
    --DB_USERNAME=bfsi_user
    --DB_PASSWORD=bfsi_pass
    --PGVECTOR_ENABLED=true"
```

### 4. Test the API

Open **Swagger UI**: http://localhost:8080/swagger-ui.html

---

## 💬 Example Queries

### 1. Home Loan Inquiry (RAG + Function Calling)
```bash
curl -X POST http://localhost:8080/api/v1/chat \
  -H "Content-Type: application/json" \
  -d '{
    "message": "Am I eligible for a home loan of 50 lakhs? My credit score is 748.",
    "sessionId": "session-001",
    "customerId": "CUST001",
    "mode": "LOAN"
  }'
```

**What happens internally:**
1. RAG retrieves Home Loan Policy chunks from vector store
2. LLM calls `checkLoanEligibility(CUST001, HOME_LOAN, 5000000)`
3. LLM synthesizes policy docs + real-time eligibility data
4. Returns grounded, accurate response with EMI calculation

### 2. Account Balance Query (Function Calling)
```bash
curl -X POST http://localhost:8080/api/v1/chat \
  -H "Content-Type: application/json" \
  -d '{
    "message": "What is my current account balance and show my last 3 transactions?",
    "sessionId": "session-001",
    "customerId": "CUST001",
    "mode": "ACCOUNT"
  }'
```

### 3. Fraud Detection (Function Calling + Compliance Flag)
```bash
curl -X POST http://localhost:8080/api/v1/chat \
  -H "Content-Type: application/json" \
  -d '{
    "message": "I noticed a suspicious transaction of 85000 rupees I did not make. Please check.",
    "sessionId": "session-001",
    "customerId": "CUST001",
    "mode": "FRAUD"
  }'
```

### 4. FD Interest Rates (RAG Only)
```bash
curl -X POST http://localhost:8080/api/v1/chat \
  -H "Content-Type: application/json" \
  -d '{
    "message": "What are the current fixed deposit interest rates for 2 years? I am a senior citizen.",
    "sessionId": "session-002"
  }'
```

### 5. Investment Advice (Function Calling + Disclaimer)
```bash
curl -X POST http://localhost:8080/api/v1/chat \
  -H "Content-Type: application/json" \
  -d '{
    "message": "I want to invest 2 lakhs for 5 years. What do you recommend based on my risk profile?",
    "sessionId": "session-003",
    "customerId": "CUST001",
    "mode": "INVESTMENT"
  }'
```

---

## 📁 Project Structure

```
bfsi-ai-assistant/
├── src/main/java/com/bfsi/ai/
│   ├── BfsiAiAssistantApplication.java    # Entry point
│   ├── config/
│   │   ├── SpringAiConfig.java            # ChatClient + VectorStore + Advisors
│   │   └── BfsiProperties.java            # Type-safe config properties
│   ├── controller/
│   │   └── BfsiController.java            # REST API endpoints
│   ├── service/
│   │   └── BfsiChatService.java           # Core orchestration + cost tracking
│   ├── tools/                             # LLM Function Calling Tools
│   │   ├── AccountTools.java              # Balance, transactions, credit score
│   │   ├── LoanTools.java                 # Eligibility, rates, EMI calculator
│   │   └── FraudDetectionTools.java       # Fraud alerts, card block, risk
│   ├── rag/
│   │   └── DocumentIngestionService.java  # RAG document loading + chunking
│   └── model/
│       └── BfsiModels.java                # All DTOs and models
├── src/main/resources/
│   ├── application.yml                    # All configuration (dev + prod profiles)
│   └── documents/                         # BFSI policy documents for RAG
└── src/test/
    └── BfsiAiAssistantIntegrationTest.java
```

---

## ⚙️ Key Spring AI Concepts Used

### 1. RAG with QuestionAnswerAdvisor
```java
QuestionAnswerAdvisor ragAdvisor = new QuestionAnswerAdvisor(
    vectorStore,
    SearchRequest.defaults().withTopK(5).withSimilarityThreshold(0.70)
);
```

### 2. LLM Function Calling with @Tool
```java
@Tool(description = "Retrieves account balance for a customer")
public AccountSummary getAccountSummary(
    @ToolParam(description = "Customer ID") String customerId) {
    // Called automatically by LLM when needed
}
```

### 3. Multi-turn Memory
```java
// Session-scoped conversation memory
advisor -> advisor.param(
    MessageChatMemoryAdvisor.CHAT_MEMORY_CONVERSATION_ID_KEY, sessionId)
```

### 4. Document Ingestion + Chunking
```java
TokenTextSplitter splitter = new TokenTextSplitter(chunkSize, chunkOverlap, ...);
List<Document> chunks = splitter.apply(documents);
vectorStore.add(chunks);
```

---

## 🔧 Configuration Reference

| Property | Default | Description |
|----------|---------|-------------|
| `spring.ai.openai.api-key` | required | OpenAI API key |
| `spring.ai.openai.chat.options.model` | `gpt-4o-mini` | LLM model |
| `bfsi.ai.rag.top-k` | `5` | Documents retrieved per query |
| `bfsi.ai.rag.similarity-threshold` | `0.70` | Minimum similarity score |
| `bfsi.ai.rag.chunk-size` | `800` | Characters per chunk |
| `bfsi.ai.cost.max-tokens-per-session` | `10000` | Token budget per session |

---

## 📊 Monitoring

Spring Actuator endpoints available at:
- `GET /actuator/health` — Application health
- `GET /actuator/metrics` — All metrics
- `GET /actuator/prometheus` — Prometheus scrape endpoint

---

## 🔐 Production Considerations

- [ ] Replace mock tool implementations with real banking API calls
- [ ] Add JWT/OAuth2 authentication for API endpoints
- [ ] Implement rate limiting (Bucket4j or Spring's RateLimiter)
- [ ] Add audit logging for all financial data access
- [ ] Enable PGVector with proper indexes for production scale
- [ ] Add Redis for distributed session memory (replace InMemoryChatMemory)
- [ ] Configure prompt injection defense
- [ ] Set up Grafana dashboards for token cost monitoring

---

## 👨‍💻 Author

**Mohan Kokkula**  
Senior AI Engineer | Spring AI | RAG | LLM Function Calling | Fintech Domain  
[LinkedIn](https://linkedin.com/in/mohan-kokkula-198a13334) | Hyderabad, India

---

## 📄 License

MIT License — free to use, modify, and distribute.

---

> *Built to demonstrate production-grade Spring AI capabilities in the BFSI domain.*
> *This project is a portfolio piece — financial data shown is mock/demo data only.*
