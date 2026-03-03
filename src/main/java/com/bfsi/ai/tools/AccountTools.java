package com.bfsi.ai.tools;

import com.bfsi.ai.model.BfsiModels.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * LLM Function Calling Tools for Account Operations.
 *
 * <p>These methods are automatically called by the LLM when it determines
 * that real-time account data is needed to answer a customer query.
 *
 * <p>In production, these would call real banking APIs / microservices.
 * Here they return realistic mock data to demonstrate the pattern.
 *
 * @author Mohan Kokkula
 */
@Slf4j
@Component
public class AccountTools {

    /**
     * Called by LLM when customer asks: "What is my account balance?"
     * or "Show me my account details"
     */
    @Tool(description = """
            Retrieves the current account summary for a bank customer.
            Use this when the customer asks about their account balance,
            account status, KYC status, or credit score.
            Returns account number, balance, account type, credit score.
            """)
    public AccountSummary getAccountSummary(
            @ToolParam(description = "The unique customer ID (e.g. CUST001)") String customerId) {

        log.info("[TOOL CALL] getAccountSummary for customer: {}", customerId);

        // In production: call Account Microservice REST API
        // return accountServiceClient.getAccountSummary(customerId);

        return AccountSummary.builder()
                .customerId(customerId)
                .customerName("Rajesh Kumar")
                .accountNumber("SBIN0" + customerId.substring(4))
                .accountType("Savings Account")
                .balance(125750.50)
                .currency("INR")
                .status("ACTIVE")
                .kycStatus("VERIFIED")
                .creditScore(748.0)
                .lastUpdated(LocalDateTime.now())
                .build();
    }

    /**
     * Called by LLM when customer asks: "Show my recent transactions"
     * or "Did I receive a payment?" or "Check suspicious transactions"
     */
    @Tool(description = """
            Retrieves the last N transactions for a customer's account.
            Use when customer asks about transaction history, recent payments,
            received amounts, or wants to verify a specific transaction.
            """)
    public List<Transaction> getRecentTransactions(
            @ToolParam(description = "Customer ID") String customerId,
            @ToolParam(description = "Number of transactions to retrieve (default 5, max 20)") int count) {

        log.info("[TOOL CALL] getRecentTransactions for customer: {}, count: {}", customerId, count);

        return List.of(
                Transaction.builder()
                        .transactionId("TXN20241201001")
                        .type("CREDIT")
                        .amount(50000.00)
                        .description("Salary Credit")
                        .merchant("INFOSYS LTD")
                        .date(LocalDateTime.now().minusDays(1))
                        .status("SUCCESS")
                        .flaggedAsSuspicious(false)
                        .build(),
                Transaction.builder()
                        .transactionId("TXN20241201002")
                        .type("DEBIT")
                        .amount(12500.00)
                        .description("Home Loan EMI")
                        .merchant("HDFC BANK LOAN")
                        .date(LocalDateTime.now().minusDays(2))
                        .status("SUCCESS")
                        .flaggedAsSuspicious(false)
                        .build(),
                Transaction.builder()
                        .transactionId("TXN20241130003")
                        .type("DEBIT")
                        .amount(85000.00)
                        .description("Large Transfer - Unusual location")
                        .merchant("UNKNOWN MERCHANT")
                        .date(LocalDateTime.now().minusDays(3))
                        .status("SUCCESS")
                        .flaggedAsSuspicious(true)    // ← Fraud detection flag
                        .build(),
                Transaction.builder()
                        .transactionId("TXN20241130004")
                        .type("DEBIT")
                        .amount(2300.00)
                        .description("Grocery Shopping")
                        .merchant("DMART HYDERABAD")
                        .date(LocalDateTime.now().minusDays(4))
                        .status("SUCCESS")
                        .flaggedAsSuspicious(false)
                        .build(),
                Transaction.builder()
                        .transactionId("TXN20241129005")
                        .type("CREDIT")
                        .amount(5000.00)
                        .description("UPI Transfer Received")
                        .merchant("GOOGLE PAY")
                        .date(LocalDateTime.now().minusDays(5))
                        .status("SUCCESS")
                        .flaggedAsSuspicious(false)
                        .build()
        );
    }

    /**
     * Called by LLM when customer asks about their credit score
     * or creditworthiness for a loan.
     */
    @Tool(description = """
            Retrieves the customer's current CIBIL credit score and credit report summary.
            Use when customer asks about credit score, loan eligibility check,
            or wants to understand their creditworthiness.
            Score range: 300-900. Above 750 is considered excellent.
            """)
    public Map<String, Object> getCreditScore(
            @ToolParam(description = "Customer ID") String customerId) {

        log.info("[TOOL CALL] getCreditScore for customer: {}", customerId);

        return Map.of(
                "customerId", customerId,
                "cibilScore", 748,
                "scoreRating", "GOOD",
                "scoreDescription", "Score of 748 is considered Good. Eligible for most loan products.",
                "activeLoans", 1,
                "totalCreditLimit", 500000,
                "creditUtilization", "23%",
                "paymentHistoryScore", "Excellent - 0 missed payments in last 24 months",
                "reportDate", LocalDateTime.now().toString(),
                "improvementTips", List.of(
                        "Maintain credit utilization below 30%",
                        "Avoid multiple loan applications in short span",
                        "Continue timely EMI payments"
                )
        );
    }
}
