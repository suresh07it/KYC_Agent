package com.kycagent.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class KycRequest {
    private String name;
    private String dob;
    private String address;
    private String documentType; // e.g., Passport, ID Card
    private String documentNumber;
    private String country;
}
