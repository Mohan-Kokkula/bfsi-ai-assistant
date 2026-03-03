package com.bfsi.ai.tools;

import com.bfsi.ai.model.BfsiModels.FraudAlert;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * LLM Function Calling Tools for Fraud Detection & Risk Management.
 *
 * <p>The LLM calls these tools when it detects potential fraud patterns
 * in customer queries or when customers report suspicious activity.
 *
 * <p>In production this would integrate with:
 * - Real-time transaction monitoring engine
 * - ML-based fraud detection models
 * - Risk scoring APIs
 *
 * @author Mohan Kokkula
 */
@Slf4j
@Component
public class FraudDetectionTools {

    /**
     * Called by LLM when:
     * - Customer reports suspicious transaction
     * - LLM detects anomaly patterns in transaction data
     * - Customer asks "Is my account safe?"
     */
    @Tool(description = """
            Checks if there are any active fraud alerts or suspicious activities
            on a customer's account. Use when customer reports suspicious transactions,
            asks about account security, or when transaction data shows anomalies.
            Returns risk level: LOW, MEDIUM, HIGH, or CRITICAL.
            """)
    public FraudAlert checkFraudAlerts(
            @ToolParam(description = "Customer ID to check for fraud alerts") String customerId) {

        log.warn("[TOOL CALL] checkFraudAlerts for customer: {} - SECURITY SENSITIVE", customerId);

        // In production: call real-time fraud detection engine
        // Simulating a HIGH risk alert based on the suspicious transaction we created

        return FraudAlert.builder()
                .alertId("FRAUD-2024-" + customerId + "-001")
                .customerId(customerId)
                .riskLevel("HIGH")
                .description("Unusual large transaction detected from unrecognized merchant/location.")
                .suspiciousActivities(List.of(
                        "₹85,000 transfer to UNKNOWN MERCHANT on " + LocalDateTime.now().minusDays(3).toLocalDate(),
                        "Transaction originated from IP address outside your usual locations",
                        "Transaction time: 02:47 AM (unusual hour for this customer)",
                        "No prior transaction history with this merchant"
                ))
                .recommendedAction("Please verify this transaction immediately. If not authorized, call 1800-XXX-XXXX to freeze your card. We recommend enabling 2FA for large transactions.")
                .detectedAt(LocalDateTime.now().minusDays(3))
                .build();
    }

    /**
     * Called by LLM when customer wants to block their card
     * or after fraud is confirmed.
     */
    @Tool(description = """
            Initiates a card block or account freeze for security reasons.
            Use ONLY when customer explicitly requests to block their card,
            or when CRITICAL fraud risk is detected and customer confirms.
            This is a high-impact irreversible action - always confirm with customer first.
            """)
    public Map<String, Object> initiateCardBlock(
            @ToolParam(description = "Customer ID") String customerId,
            @ToolParam(description = "Reason for blocking: FRAUD_REPORTED, CARD_LOST, CARD_STOLEN, CUSTOMER_REQUEST") String reason,
            @ToolParam(description = "Customer confirmation code received via OTP") String confirmationCode) {

        log.warn("[TOOL CALL] initiateCardBlock: customer={}, reason={}", customerId, reason);

        // In production: validate OTP, call card management API
        if (!"123456".equals(confirmationCode)) {    // Mock OTP validation
            return Map.of(
                    "status", "FAILED",
                    "message", "Invalid confirmation code. Please enter the OTP sent to your registered mobile.",
                    "timestamp", LocalDateTime.now().toString()
            );
        }

        return Map.of(
                "status", "SUCCESS",
                "ticketId", "BLOCK-2024-" + System.currentTimeMillis(),
                "customerId", customerId,
                "action", "CARD_BLOCKED",
                "reason", reason,
                "message", "Your card has been blocked successfully. A new card will be dispatched to your registered address within 5-7 business days.",
                "emergencyContact", "1800-XXX-XXXX (24x7 available)",
                "timestamp", LocalDateTime.now().toString()
        );
    }

    /**
     * Called by LLM when customer asks about investment portfolio risk
     * or wants a risk assessment before investing.
     */
    @Tool(description = """
            Assesses the financial risk profile of a customer for investment advisory.
            Use when customer asks about investments, mutual funds, SIPs, or
            wants to know what investment products suit their risk appetite.
            Returns risk profile: CONSERVATIVE, MODERATE, or AGGRESSIVE.
            """)
    public Map<String, Object> assessInvestmentRisk(
            @ToolParam(description = "Customer ID") String customerId,
            @ToolParam(description = "Investment amount in INR") double amount,
            @ToolParam(description = "Investment horizon in years") int horizonYears) {

        log.info("[TOOL CALL] assessInvestmentRisk: customer={}, amount={}, years={}", customerId, amount, horizonYears);

        String riskProfile = horizonYears >= 7 ? "MODERATE_TO_AGGRESSIVE" :
                horizonYears >= 3 ? "MODERATE" : "CONSERVATIVE";

        return Map.of(
                "customerId", customerId,
                "riskProfile", riskProfile,
                "investmentAmount", amount,
                "horizonYears", horizonYears,
                "recommendedProducts", getRecommendations(riskProfile, amount),
                "expectedReturns", getExpectedReturns(riskProfile),
                "disclaimer", "Investments are subject to market risks. Please read all scheme-related documents carefully before investing.",
                "advisorNote", "For investments above ₹5 Lakh, we recommend a free consultation with our financial advisor."
        );
    }

    private List<Map<String, String>> getRecommendations(String riskProfile, double amount) {
        return switch (riskProfile) {
            case "CONSERVATIVE" -> List.of(
                    Map.of("product", "Fixed Deposit", "allocation", "60%", "expectedReturn", "7.5% p.a."),
                    Map.of("product", "Debt Mutual Fund", "allocation", "30%", "expectedReturn", "8-9% p.a."),
                    Map.of("product", "Liquid Fund", "allocation", "10%", "expectedReturn", "6-7% p.a.")
            );
            case "MODERATE" -> List.of(
                    Map.of("product", "Balanced Mutual Fund", "allocation", "50%", "expectedReturn", "11-13% p.a."),
                    Map.of("product", "Fixed Deposit", "allocation", "30%", "expectedReturn", "7.5% p.a."),
                    Map.of("product", "ELSS (Tax Saving)", "allocation", "20%", "expectedReturn", "12-15% p.a.")
            );
            default -> List.of(
                    Map.of("product", "Equity Mutual Fund (Large Cap)", "allocation", "50%", "expectedReturn", "13-16% p.a."),
                    Map.of("product", "Mid Cap Fund", "allocation", "30%", "expectedReturn", "15-18% p.a."),
                    Map.of("product", "Small Cap Fund", "allocation", "20%", "expectedReturn", "18-22% p.a.")
            );
        };
    }

    private String getExpectedReturns(String riskProfile) {
        return switch (riskProfile) {
            case "CONSERVATIVE" -> "7-8% per annum (low volatility)";
            case "MODERATE" -> "11-13% per annum (medium volatility)";
            default -> "14-18% per annum (high volatility, long-term growth)";
        };
    }
}
