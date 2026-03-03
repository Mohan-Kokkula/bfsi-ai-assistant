package com.bfsi.ai.tools;

import com.bfsi.ai.model.BfsiModels.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * LLM Function Calling Tools for Loan Operations.
 *
 * <p>Handles loan eligibility checks, EMI calculations,
 * and loan product recommendations for BFSI customers.
 *
 * @author Mohan Kokkula
 */
@Slf4j
@Component
public class LoanTools {

    /**
     * Called by LLM when customer asks: "Am I eligible for a home loan?"
     * or "Can I get a personal loan of 5 lakhs?"
     */
    @Tool(description = """
            Checks loan eligibility for a customer for a specific loan type and amount.
            Use when customer asks about loan eligibility, whether they can get a loan,
            or what loan amount they qualify for.
            Loan types: HOME_LOAN, PERSONAL_LOAN, CAR_LOAN, EDUCATION_LOAN, BUSINESS_LOAN.
            Amount should be in INR.
            """)
    public LoanEligibility checkLoanEligibility(
            @ToolParam(description = "Customer ID") String customerId,
            @ToolParam(description = "Loan type: HOME_LOAN, PERSONAL_LOAN, CAR_LOAN, EDUCATION_LOAN, BUSINESS_LOAN") String loanType,
            @ToolParam(description = "Requested loan amount in INR") double requestedAmount) {

        log.info("[TOOL CALL] checkLoanEligibility: customer={}, type={}, amount={}",
                customerId, loanType, requestedAmount);

        // Simulate eligibility logic based on loan type
        return switch (loanType.toUpperCase()) {
            case "HOME_LOAN" -> LoanEligibility.builder()
                    .customerId(customerId)
                    .loanType("Home Loan")
                    .requestedAmount(requestedAmount)
                    .eligible(requestedAmount <= 5000000)
                    .maxEligibleAmount(5000000.0)
                    .interestRate(8.75)
                    .tenureMonths(240)       // 20 years
                    .emiAmount(calculateEmi(requestedAmount, 8.75, 240))
                    .requiredDocuments(List.of(
                            "Aadhaar Card", "PAN Card", "Last 6 months salary slips",
                            "Last 2 years ITR", "Property documents", "Bank statements (12 months)"
                    ))
                    .build();

            case "PERSONAL_LOAN" -> LoanEligibility.builder()
                    .customerId(customerId)
                    .loanType("Personal Loan")
                    .requestedAmount(requestedAmount)
                    .eligible(requestedAmount <= 1500000)
                    .maxEligibleAmount(1500000.0)
                    .interestRate(12.50)
                    .tenureMonths(60)         // 5 years
                    .emiAmount(calculateEmi(requestedAmount, 12.50, 60))
                    .requiredDocuments(List.of(
                            "Aadhaar Card", "PAN Card",
                            "Last 3 months salary slips", "Last 6 months bank statements"
                    ))
                    .build();

            case "CAR_LOAN" -> LoanEligibility.builder()
                    .customerId(customerId)
                    .loanType("Car Loan")
                    .requestedAmount(requestedAmount)
                    .eligible(requestedAmount <= 2000000)
                    .maxEligibleAmount(2000000.0)
                    .interestRate(9.25)
                    .tenureMonths(84)         // 7 years
                    .emiAmount(calculateEmi(requestedAmount, 9.25, 84))
                    .requiredDocuments(List.of(
                            "Aadhaar Card", "PAN Card", "Income proof",
                            "Vehicle proforma invoice"
                    ))
                    .build();

            case "EDUCATION_LOAN" -> LoanEligibility.builder()
                    .customerId(customerId)
                    .loanType("Education Loan")
                    .requestedAmount(requestedAmount)
                    .eligible(true)           // Education loans have relaxed eligibility
                    .maxEligibleAmount(2500000.0)
                    .interestRate(10.50)
                    .tenureMonths(120)        // 10 years
                    .emiAmount(calculateEmi(requestedAmount, 10.50, 120))
                    .requiredDocuments(List.of(
                            "Aadhaar Card", "PAN Card", "Admission letter",
                            "Course fee structure", "Parent/Guardian income proof"
                    ))
                    .build();

            default -> LoanEligibility.builder()
                    .customerId(customerId)
                    .loanType(loanType)
                    .eligible(false)
                    .rejectionReason("Loan type not recognized. Please contact branch.")
                    .build();
        };
    }

    /**
     * Called by LLM when customer asks: "What are current home loan interest rates?"
     * or "Compare loan products"
     */
    @Tool(description = """
            Returns current interest rates and key details for all BFSI loan products.
            Use when customer asks about interest rates, loan features, or wants to
            compare different loan options. Returns live rate information.
            """)
    public List<Map<String, Object>> getAllLoanProducts() {

        log.info("[TOOL CALL] getAllLoanProducts - fetching current rates");

        return List.of(
                Map.of(
                        "productName", "Home Loan",
                        "interestRate", "8.75% - 9.50% p.a.",
                        "maxAmount", "₹5 Crore",
                        "maxTenure", "30 years",
                        "processingFee", "0.50% of loan amount",
                        "specialFeature", "Balance transfer available. Top-up loan after 12 EMIs."
                ),
                Map.of(
                        "productName", "Personal Loan",
                        "interestRate", "12.50% - 18.00% p.a.",
                        "maxAmount", "₹15 Lakh",
                        "maxTenure", "5 years",
                        "processingFee", "2% of loan amount",
                        "specialFeature", "Instant approval in 2 hours. No collateral required."
                ),
                Map.of(
                        "productName", "Car Loan",
                        "interestRate", "9.25% - 11.00% p.a.",
                        "maxAmount", "₹20 Lakh (up to 90% of vehicle value)",
                        "maxTenure", "7 years",
                        "processingFee", "1% of loan amount",
                        "specialFeature", "Covers new and used vehicles (up to 5 years old)."
                ),
                Map.of(
                        "productName", "Education Loan",
                        "interestRate", "10.50% - 13.00% p.a.",
                        "maxAmount", "₹25 Lakh (India) / ₹75 Lakh (Abroad)",
                        "maxTenure", "15 years",
                        "processingFee", "Nil for loans up to ₹4 Lakh",
                        "specialFeature", "Moratorium period during course + 6 months. Tax benefit under Sec 80E."
                ),
                Map.of(
                        "productName", "Business Loan",
                        "interestRate", "14.00% - 20.00% p.a.",
                        "maxAmount", "₹50 Lakh",
                        "maxTenure", "5 years",
                        "processingFee", "2-3% of loan amount",
                        "specialFeature", "MSME-registered businesses get 1% rate concession."
                )
        );
    }

    // ─────────────────────────────────────────────────────────────
    // Private utility: EMI calculation
    // EMI = P * r * (1+r)^n / ((1+r)^n - 1)
    // ─────────────────────────────────────────────────────────────

    private double calculateEmi(double principal, double annualRate, int tenureMonths) {
        double monthlyRate = annualRate / (12 * 100);
        double power = Math.pow(1 + monthlyRate, tenureMonths);
        return Math.round((principal * monthlyRate * power) / (power - 1));
    }
}
