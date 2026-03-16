package com.txmonitor.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "transaction_decision")
public class TransactionDecision {
    @Id
    @Column(name = "decision_id", nullable = false)
    private String decisionId;

    @Column(name = "transaction_id", nullable = false)
    private String transactionId;

    @Column(name = "customer_id", nullable = false)
    private String customerId;

    @Column(name = "decision", nullable = false)
    private String decision;

    @Column(name = "customer_risk_score", nullable = false)
    private int customerRiskScore;

    @Column(name = "transaction_risk_score", nullable = false)
    private int transactionRiskScore;

    @Column(name = "final_risk_score", nullable = false)
    private int finalRiskScore;

    @Column(name = "summary", columnDefinition = "TEXT")
    private String summary;

    @Column(name = "alerts_json", columnDefinition = "TEXT")
    private String alertsJson;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
}

