package com.txmonitor.service;

import com.txmonitor.model.TransactionRequest;
import com.txmonitor.model.TransactionResponse;
import com.txmonitor.persistence.CustomerRiskProfile;
import com.txmonitor.persistence.CustomerRiskProfileRepository;
import com.txmonitor.persistence.TransactionDecision;
import com.txmonitor.persistence.TransactionDecisionRepository;
import com.txmonitor.persistence.TransactionEvent;
import com.txmonitor.persistence.TransactionEventRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class TransactionMonitoringService {

    private final CustomerRiskProfileRepository customerRiskProfileRepository;
    private final TransactionEventRepository transactionEventRepository;
    private final TransactionDecisionRepository transactionDecisionRepository;

    public TransactionMonitoringService(
            CustomerRiskProfileRepository customerRiskProfileRepository,
            TransactionEventRepository transactionEventRepository,
            TransactionDecisionRepository transactionDecisionRepository
    ) {
        this.customerRiskProfileRepository = customerRiskProfileRepository;
        this.transactionEventRepository = transactionEventRepository;
        this.transactionDecisionRepository = transactionDecisionRepository;
    }

    public TransactionResponse monitor(TransactionRequest request) {
        String customerId = request.getCustomerId();
        if (customerId == null || customerId.isBlank()) {
            customerId = "UNKNOWN";
        }

        CustomerRiskProfile profile = customerRiskProfileRepository.findById(customerId).orElse(null);
        int customerRiskScore = profile != null ? profile.getRiskScore() : 50;

        int transactionRiskScore = transactionRiskScore(request, profile);
        int finalRiskScore = Math.max(customerRiskScore, transactionRiskScore);

        List<String> alerts = new ArrayList<>();
        if (profile == null) alerts.add("Missing KYC risk profile");
        if (request.getAmount() != null && request.getAmount().compareTo(new BigDecimal("10000")) >= 0) alerts.add("High amount");
        if (profile != null && !profile.isAmlPassed()) alerts.add("KYC AML failed");

        String decision = decision(finalRiskScore);
        String summary = "Decision=" + decision + ", finalRiskScore=" + finalRiskScore;

        transactionEventRepository.save(TransactionEvent.builder()
                .transactionId(safeId(request.getTransactionId()))
                .customerId(customerId)
                .amount(request.getAmount() == null ? BigDecimal.ZERO : request.getAmount())
                .currency(request.getCurrency())
                .merchant(request.getMerchant())
                .channel(request.getChannel())
                .createdAt(Instant.now())
                .build());

        String alertsJson;
        try {
            alertsJson = new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(alerts);
        } catch (Exception e) {
            alertsJson = "[]";
        }

        transactionDecisionRepository.save(TransactionDecision.builder()
                .decisionId(UUID.randomUUID().toString())
                .transactionId(safeId(request.getTransactionId()))
                .customerId(customerId)
                .decision(decision)
                .customerRiskScore(customerRiskScore)
                .transactionRiskScore(transactionRiskScore)
                .finalRiskScore(finalRiskScore)
                .summary(summary)
                .alertsJson(alertsJson)
                .createdAt(Instant.now())
                .build());

        return TransactionResponse.builder()
                .transactionId(safeId(request.getTransactionId()))
                .customerId(customerId)
                .decision(decision)
                .customerRiskScore(customerRiskScore)
                .transactionRiskScore(transactionRiskScore)
                .finalRiskScore(finalRiskScore)
                .summary(summary)
                .alerts(alerts)
                .build();
    }

    private int transactionRiskScore(TransactionRequest request, CustomerRiskProfile profile) {
        int risk = 10;

        if (request.getAmount() != null) {
            if (request.getAmount().compareTo(new BigDecimal("5000")) >= 0) risk += 20;
            if (request.getAmount().compareTo(new BigDecimal("10000")) >= 0) risk += 40;
        }

        if (request.getChannel() != null && request.getChannel().equalsIgnoreCase("CRYPTO")) {
            risk += 30;
        }

        if (profile != null && "HIGH".equalsIgnoreCase(profile.getRiskTier())) {
            risk += 20;
        }

        return Math.min(100, risk);
    }

    private String decision(int finalRiskScore) {
        if (finalRiskScore >= 80) return "BLOCK";
        if (finalRiskScore >= 50) return "REVIEW";
        return "APPROVE";
    }

    private String safeId(String id) {
        if (id == null || id.isBlank()) {
            return UUID.randomUUID().toString();
        }
        return id;
    }
}

