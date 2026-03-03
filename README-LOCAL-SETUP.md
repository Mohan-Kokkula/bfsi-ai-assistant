# 🚀 Local Setup Guide — Run in 3 Steps (No Database Needed)

## Prerequisites
- Java 21+ installed
- Maven 3.9+ installed
- An OpenAI API key (get one at https://platform.openai.com/api-keys)

---

## Step 1 — Set your OpenAI API Key

**Windows (Command Prompt):**
```cmd
set OPENAI_API_KEY=sk-your-key-here
```

**Windows (PowerShell):**
```powershell
$env:OPENAI_API_KEY="sk-your-key-here"
```

**Mac / Linux:**
```bash
export OPENAI_API_KEY=sk-your-key-here
```

---

## Step 2 — Run the Application

```bash
cd bfsi-ai-assistant
mvn spring-boot:run
```

**What happens on startup:**
1. Spring Boot starts on port 8080
2. DocumentIngestionService loads 6 BFSI policy documents
3. OpenAI embeddings are generated for each document chunk
4. Chunks are stored in SimpleVectorStore (pure in-memory, no DB needed)
5. Application is ready ✅

---

## Step 3 — Explore H2 Database Console

After startup, open: **http://localhost:8080/h2-console**

| Field | Value |
|-------|-------|
| JDBC URL | `jdbc:h2:mem:bfsidb` |
| User Name | `sa` |
| Password | *(leave blank)* |

Click **Connect** — you'll see the `CHAT_SESSIONS` table.
Every chat interaction is automatically saved here.

```sql
-- View all chat sessions
SELECT * FROM CHAT_SESSIONS ORDER BY CREATED_AT DESC;

-- View flagged sessions
SELECT * FROM CHAT_SESSIONS WHERE REQUIRES_HUMAN_REVIEW = TRUE;

-- Token usage per session
SELECT SESSION_ID, SUM(TOKENS_USED) as TOTAL_TOKENS FROM CHAT_SESSIONS GROUP BY SESSION_ID;
```

## Step 4 — Test via Swagger UI

Open browser: **http://localhost:8080/swagger-ui.html**

Or use curl:

```bash
# General BFSI query (RAG only)
curl -X POST http://localhost:8080/api/v1/chat \
  -H "Content-Type: application/json" \
  -d '{"message": "What are the home loan interest rates?", "sessionId": "test-001"}'

# Account query (Function Calling)
curl -X POST http://localhost:8080/api/v1/chat \
  -H "Content-Type: application/json" \
  -d '{"message": "What is my account balance?", "customerId": "CUST001", "sessionId": "test-001"}'

# Loan eligibility (Function Calling)
curl -X POST http://localhost:8080/api/v1/chat \
  -H "Content-Type: application/json" \
  -d '{"message": "Am I eligible for a personal loan of 5 lakhs?", "customerId": "CUST001", "sessionId": "test-001", "mode": "LOAN"}'

# Fraud check (Function Calling + Compliance Flag)
curl -X POST http://localhost:8080/api/v1/chat \
  -H "Content-Type: application/json" \
  -d '{"message": "I see a suspicious transaction I did not make. Please check.", "customerId": "CUST001", "sessionId": "test-001", "mode": "FRAUD"}'

# FD rates query (RAG only)
curl -X POST http://localhost:8080/api/v1/chat \
  -H "Content-Type: application/json" \
  -d '{"message": "What is the FD rate for 2 years for senior citizens?", "sessionId": "test-002"}'
```

---

## Architecture (Local Dev Mode)

```
Your Query
    ↓
Spring Boot (port 8080)
    ↓
ChatClient (Spring AI)
    ├── QuestionAnswerAdvisor → SimpleVectorStore (in-memory) → OpenAI Embeddings
    ├── MessageChatMemoryAdvisor → InMemoryChatMemory
    └── Function Calling Tools → AccountTools, LoanTools, FraudDetectionTools
    ↓
OpenAI GPT-4o-mini API
    ↓
JSON Response
```

No PostgreSQL. No Redis. No Docker. Just Java + Maven + OpenAI API key.

---

## Production Mode (with PostgreSQL + PGVector)

```bash
# 1. Start PostgreSQL with pgvector
docker run -d --name pgvector \
  -e POSTGRES_DB=bfsidb \
  -e POSTGRES_USER=bfsi \
  -e POSTGRES_PASSWORD=bfsi123 \
  -p 5432:5432 \
  pgvector/pgvector:pg16

# 2. Add PGVector dependency to pom.xml (instructions in README.md)

# 3. Run with prod profile
mvn spring-boot:run -Dspring-boot.run.profiles=prod
```

---

## Common Errors & Fixes

| Error | Fix |
|-------|-----|
| `Invalid API key` | Check OPENAI_API_KEY environment variable is set correctly |
| `Connection refused openai.com` | Check internet connection / corporate proxy settings |
| `ApplicationContext failed to start` | Check Java version: `java -version` (needs 21+) |
| `Port 8080 in use` | Change port: `mvn spring-boot:run -Dserver.port=9090` |
| `Embedding model error` | Verify OpenAI key has access to text-embedding-3-small |
