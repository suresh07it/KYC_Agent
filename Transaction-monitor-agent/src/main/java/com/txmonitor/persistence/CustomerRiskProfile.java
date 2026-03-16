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
@Table(name = "customer_risk_profile")
public class CustomerRiskProfile {
    @Id
    @Column(name = "customer_id", nullable = false)
    private String customerId;

    @Column(name = "risk_score", nullable = false)
    private int riskScore;

    @Column(name = "risk_tier", nullable = false)
    private String riskTier;

    @Column(name = "aml_passed", nullable = false)
    private boolean amlPassed;

    @Column(name = "document_verified", nullable = false)
    private boolean documentVerified;

    @Column(name = "identity_validated", nullable = false)
    private boolean identityValidated;

    @Column(name = "summary", columnDefinition = "TEXT")
    private String summary;

    @Column(name = "alerts_json", columnDefinition = "TEXT")
    private String alertsJson;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}

