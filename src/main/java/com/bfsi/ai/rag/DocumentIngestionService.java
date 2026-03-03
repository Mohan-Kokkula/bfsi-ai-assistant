package com.bfsi.ai.rag;

import com.bfsi.ai.config.BfsiProperties;
import com.bfsi.ai.model.BfsiModels.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.transformer.splitter.TextSplitter;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * RAG Document Ingestion Service.
 *
 * <p>On startup: loads 6 BFSI knowledge-base documents, chunks them,
 * generates OpenAI embeddings, and stores in the VectorStore (SimpleVectorStore locally).
 *
 * <p>Also exposes a runtime API (POST /api/v1/documents) to add new documents
 * without restarting the application.
 *
 * @author Mohan Kokkula
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DocumentIngestionService {

    private final VectorStore vectorStore;
    private final BfsiProperties bfsiProperties;

    // ─────────────────────────────────────────────────────────────
    // Startup Ingestion
    // ─────────────────────────────────────────────────────────────

    @EventListener(ApplicationReadyEvent.class)
    public void ingestOnStartup() {
        log.info("=== BFSI RAG: Starting knowledge base ingestion ===");
        try {
            List<Document> docs   = buildKnowledgeBase();
            List<Document> chunks = splitDocuments(docs);
            vectorStore.add(chunks);
            log.info("=== BFSI RAG: Ingested {} chunks from {} documents ===",
                    chunks.size(), docs.size());
        } catch (Exception e) {
            // Non-fatal: app still starts, RAG just won't have documents
            log.error("RAG ingestion failed: {}. App will start without knowledge base.", e.getMessage(), e);
        }
    }

    // ─────────────────────────────────────────────────────────────
    // Runtime Document Ingestion via API
    // ─────────────────────────────────────────────────────────────

    public IngestResponse ingestDocument(IngestRequest request) {
        log.info("Runtime ingest: {} [{}]", request.getDocumentName(), request.getCategory());

        Map<String, Object> metadata = Map.of(
                "documentName", request.getDocumentName(),
                "category",     request.getCategory(),
                "source",       "API",
                "ingestedAt",   java.time.LocalDateTime.now().toString()
        );

        List<Document> chunks = splitDocuments(List.of(
                new Document(request.getContent(), metadata)
        ));
        vectorStore.add(chunks);

        return IngestResponse.builder()
                .status("SUCCESS")
                .chunksCreated(chunks.size())
                .documentId(UUID.randomUUID().toString())
                .message(String.format("'%s' ingested into %d chunks",
                        request.getDocumentName(), chunks.size()))
                .build();
    }

    // ─────────────────────────────────────────────────────────────
    // Document Splitting
    // ─────────────────────────────────────────────────────────────

    private List<Document> splitDocuments(List<Document> docs) {
        // TokenTextSplitter(defaultChunkSize, minChunkSizeChars, minChunkLengthToEmbed,
        //                   maxNumChunks, keepSeparator)
        TextSplitter splitter = new TokenTextSplitter(
                bfsiProperties.getRag().getChunkSize(),  // 800
                bfsiProperties.getRag().getChunkOverlap(), // 100 (used as minChunkSize)
                5,
                10000,
                true
        );
        return splitter.apply(docs);
    }

    // ─────────────────────────────────────────────────────────────
    // BFSI Knowledge Base
    // In production: load from S3 / GCS / internal document store
    // ─────────────────────────────────────────────────────────────

    private List<Document> buildKnowledgeBase() {
        return List.of(

            new Document("""
                HOME LOAN POLICY - SecureBank India (2024)

                ELIGIBILITY:
                - Age: 21 years min | 70 years max at loan maturity
                - Min income: Rs.3,00,000 p.a. (salaried) | Rs.5,00,000 (self-employed)
                - Min CIBIL score: 700 (750+ gets preferential rates)
                - Employment: 2 years at current employer, 3 years total experience
                - Max amount: Rs.5 Crore (metro) | Rs.3 Crore (non-metro)
                - LTV: 90% up to Rs.30L | 80% for Rs.30L-75L | 75% above Rs.75L

                INTEREST RATES (Floating, linked to RBI Repo Rate):
                - Salaried CIBIL 750+: 8.75% - 9.00% p.a.
                - Salaried CIBIL 700-749: 9.00% - 9.50% p.a.
                - Self-employed CIBIL 750+: 9.00% - 9.25% p.a.
                - Women borrowers: 0.05% concession

                TENURE: 5 to 30 years
                PROCESSING FEE: 0.50% + GST (non-refundable)
                PREPAYMENT: No charges for floating rate loans (RBI mandate)

                REQUIRED DOCUMENTS:
                1. Aadhaar Card + PAN Card
                2. Last 6 months salary slips
                3. Last 2 years ITR + Form 16
                4. 12 months bank statements
                5. Property documents: sale agreement, approved plan, NOC

                PROCESSING TIME: 7-10 working days
                """,
                Map.of("category", "LOAN_POLICY", "product", "HOME_LOAN")),

            new Document("""
                PERSONAL LOAN POLICY - SecureBank India (2024)

                ELIGIBILITY:
                - Age: 21-58 years
                - Min net salary: Rs.25,000/month (metro) | Rs.20,000 (non-metro)
                - Min CIBIL: 720
                - Employment: Salaried, minimum 1 year at current employer

                LOAN DETAILS:
                - Amount: Rs.50,000 to Rs.15,00,000
                - Tenure: 12 to 60 months
                - Rate: 12.50% to 18.00% p.a.
                - Processing fee: 2% + GST
                - Approval time: 2-4 hours (digital)
                - Disbursement: Same day

                SPECIAL OFFERS:
                - Existing customers with good history: 0.50% rate reduction
                - Digital application: processing fee waived up to Rs.5,000
                - Salary account holders: pre-approved offers available

                PREPAYMENT: 4% penalty if closed before 12 months
                BOUNCE CHARGES: Rs.500 + GST per bounce
                """,
                Map.of("category", "LOAN_POLICY", "product", "PERSONAL_LOAN")),

            new Document("""
                FIXED DEPOSIT INTEREST RATES - SecureBank India
                Effective: December 2024

                GENERAL PUBLIC RATES:
                7-14 days:       4.50% p.a.
                15-29 days:      4.75% p.a.
                30-45 days:      5.25% p.a.
                46-90 days:      5.75% p.a.
                91-180 days:     6.25% p.a.
                181 days-1 year: 6.75% p.a.
                1-2 years:       7.25% p.a.
                2-3 years:       7.50% p.a.
                3-5 years:       7.25% p.a.
                5-10 years:      7.00% p.a.

                SENIOR CITIZENS: Additional 0.50% on all tenures
                SUPER SENIOR (80+): Additional 0.75% on all tenures

                TAX SAVER FD:
                - 5-year lock-in | Rate: 7.25% (general) | 7.75% (senior)
                - Deduction: Up to Rs.1,50,000 under Section 80C
                - Cannot be withdrawn or pledged before maturity

                PREMATURE WITHDRAWAL: Allowed after 7 days | 1% penalty on applicable rate
                TDS: 10% if annual interest > Rs.40,000 (Rs.50,000 for seniors)
                AUTO-RENEWAL: Available at prevailing rates
                """,
                Map.of("category", "PRODUCT_INFO", "product", "FIXED_DEPOSIT")),

            new Document("""
                SAVINGS ACCOUNT FEATURES - SecureBank India (2024)

                BASIC SAVINGS (Zero Balance):
                - Min balance: NIL
                - Interest: 3.50% p.a. on daily balance
                - Free ATM: 5/month (home) + 3/month (other banks)
                - Debit card: RuPay Classic

                PLUS SAVINGS:
                - Min AQB: Rs.10,000 (urban) | Rs.5,000 (rural)
                - Non-maintenance charges: Rs.200 + GST per quarter
                - Interest: 4.00% p.a.
                - Free ATM: Unlimited (home) + 5/month (other banks)
                - Debit card: Visa Platinum with Rs.2 Lakh accidental insurance

                PREMIUM SAVINGS:
                - Min AQB: Rs.1,00,000
                - Interest: 4.50% p.a.
                - Free ATM: Unlimited all banks
                - Priority banking access
                - Free RTGS/NEFT/IMPS unlimited

                TRANSFER CHARGES (Plus Account):
                IMPS: Free up to Rs.1,000 | Rs.5 + GST above
                NEFT: Free online | Rs.2-5 at branch
                RTGS: Rs.20-45 at branch only (minimum Rs.2 Lakh)
                """,
                Map.of("category", "PRODUCT_INFO", "product", "SAVINGS_ACCOUNT")),

            new Document("""
                FRAUD PREVENTION GUIDELINES - SecureBank India

                COMMON BFSI FRAUD TYPES:

                1. PHISHING:
                   - Fake emails/SMS requesting OTP or credentials
                   - SecureBank NEVER asks for OTP/PIN/password via call/email/SMS
                   - Verify sender email ends with @securebank.in

                2. VISHING (Voice Phishing):
                   - Fraudsters posing as bank officials
                   - Bank officials NEVER ask for full card number, CVV, or OTP
                   - Disconnect and call 1800-XXX-XXXX to verify

                3. UPI FRAUD:
                   - UPI COLLECT request = You are PAYING (not receiving)
                   - Never enter UPI PIN to receive money

                4. CARD SKIMMING:
                   - Cover keypad when entering PIN at ATMs
                   - Enable card controls via mobile app

                REPORTING FRAUD:
                - Immediate: Call 1800-XXX-XXXX (24x7 toll-free)
                - Online: www.securebank.in/report-fraud
                - Police: cybercrime.gov.in

                RBI LIABILITY POLICY:
                Zero liability if fraud reported within 3 working days and not customer's fault.
                Maximum liability Rs.5,000-25,000 depending on account type.
                """,
                Map.of("category", "COMPLIANCE", "product", "SECURITY")),

            new Document("""
                KYC POLICY - SecureBank India
                As per RBI Master Direction 2016

                REQUIRED DOCUMENTS (Individual Customers):

                Identity Proof (any one):
                1. Aadhaar Card (preferred - enables eKYC and Video KYC)
                2. Passport
                3. Voter's Identity Card
                4. Driving License
                5. NREGA Job Card

                Address Proof (if different from ID):
                - Utility bills (not older than 3 months)
                - Bank/post office statement
                - Letter from gazetted officer

                MANDATORY: PAN Card for all accounts. Form 60 if PAN unavailable.
                PHOTO: Recent passport-size photograph required.

                VIDEO KYC (V-CIP): Available for online account opening.
                Original documents must be shown during video call.

                KYC UPDATE FREQUENCY:
                - High Risk: Every 2 years
                - Medium Risk: Every 8 years
                - Low Risk: Every 10 years

                CONSEQUENCES OF NON-COMPLIANCE:
                - Account operations restricted
                - Transactions above Rs.50,000 blocked
                - Account may be frozen until KYC is updated
                """,
                Map.of("category", "COMPLIANCE", "product", "KYC"))
        );
    }
}
