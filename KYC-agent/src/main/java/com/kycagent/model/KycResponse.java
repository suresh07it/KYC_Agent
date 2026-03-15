package com.kycagent.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class KycResponse {
    private boolean documentVerified;
    private boolean identityValidated;
    private int riskScore; // 0-100
    private boolean amlCheckPassed;
    private String summary;
    private List<String> alerts;
}
