package com.txmonitor.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransactionResponse {
    private String transactionId;
    private String customerId;
    private String decision;
    private int customerRiskScore;
    private int transactionRiskScore;
    private int finalRiskScore;
    private String summary;
    private List<String> alerts;
}

